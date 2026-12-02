package com.kix.atari

import android.app.Activity
import android.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher
import android.text.Spannable
import android.text.style.ForegroundColorSpan
import android.widget.SeekBar
import android.content.Intent
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.widget.FrameLayout
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.view.Gravity
import android.view.MotionEvent
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

open class MainActivity : Activity() {
    protected lateinit var console: TextView
    protected lateinit var video: ImageView
    protected val frameHandler = Handler(Looper.getMainLooper())
    protected var emulatorRunning = false
    private var nativeSessionActive = false
    private var audioTrack: AudioTrack? = null
    private var frameBitmap: Bitmap? = null
    private lateinit var editor: EditText
    private var fontSize=13
    private var themeIndex=0
    private val themeNames=arrayOf("KIX Dark","VS Code Dark","Matrix Green","Retro Purple","Light")
    private val themes=arrayOf(intArrayOf(20,28,41,225,232,242),intArrayOf(30,30,30,212,212,212),intArrayOf(0,24,24,190,235,215),intArrayOf(35,20,38,245,225,245),intArrayOf(245,242,230,45,48,55))
    private fun themeColor(i:Int,bg:Boolean):Int { val t=themes[themeIndex]; return if(bg) Color.rgb(t[0],t[1],t[2]) else Color.rgb(t[3],t[4],t[5]) }

    private val sample = """; KIX Atari Studio - frame-timed color and TIA audio demo
        processor 6502
        include "vcs.h"

        ORG __DOLLAR__F000
Reset:
    sei
    cld
    ldx #__DOLLAR__FF
    txs
    lda #__DOLLAR__00
    sta AUDV0
Frame:
    lda #__DOLLAR__02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #__DOLLAR__00
    sta VSYNC
    ldx #__DOLLAR__22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #__DOLLAR__00
    sta VBLANK
    ldx #__DOLLAR__C0
VisibleLine:
    txa
    and #__DOLLAR__0E
    ora #__DOLLAR__40
    sta COLUBK
    sta WSYNC
    dex
    bne VisibleLine
    lda #__DOLLAR__02
    sta VBLANK
    ldx #__DOLLAR__1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG __DOLLAR__FFFC
        .word Reset
        .word Reset
""".replace("__DOLLAR__", 36.toChar().toString())


    private external fun assembleNative(input: String, output: String, listing: String, includeDir: String): Int
    private external fun stellaStart(corePath: String, romPath: String, systemPath: String): Boolean
    private external fun stellaFrame(): IntArray?
    private external fun stellaAudio(): ShortArray
    private external fun stellaAudioRate(): Int
    private external fun stellaSetInput(id: Int, pressed: Boolean)
    private external fun stellaReset()
    private external fun stellaStop()

    private val frameTicker = object : Runnable {
        override fun run() {
            if (!emulatorRunning) return
            try {
                val frame = stellaFrame()
                if (frame != null && frame.size > 2) {
                    val width = frame[0]
                    val height = frame[1]
                    if (width in 1..640 && height in 1..400 && frame.size == 2 + width * height) {
                        var bitmap = frameBitmap
                        if (bitmap == null || bitmap.width != width || bitmap.height != height) {
                            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            frameBitmap = bitmap
                            video.setImageBitmap(bitmap)
                        }
                        bitmap.setPixels(frame, 2, width, 0, 0, width, height)
                        video.invalidate()
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA ERROR: " + e.javaClass.simpleName + ": " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        loadNativeEngines()
        if (this::class.java == MainActivity::class.java) showEditorScreen()
    }

    private fun loadNativeEngines() {
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Could not load native engines", e)
        }
    }

    private fun showEditorScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply { text="KIX ATARI STUDIO / 6502"; textSize=15f; typeface=Typeface.MONOSPACE; setTextColor(Color.rgb(100,210,255)); gravity=Gravity.CENTER_VERTICAL },LinearLayout.LayoutParams(0,44,1f))
        header.addView(actionButton("GUIDE",Color.rgb(35,90,105)){showGuide()},LinearLayout.LayoutParams(72,40))
        header.addView(actionButton("SETTINGS",Color.rgb(55,65,85)){showSettings()},LinearLayout.LayoutParams(88,40))
        root.addView(header,LinearLayout.LayoutParams(-1,46))

        editor = EditText(this).apply {
            setText(sample)
            setTextColor(themeColor(0,false))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(themeColor(0,true))
            typeface = Typeface.MONOSPACE
            textSize = fontSize.toFloat()
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
            isSingleLine = false
        }
        editor.addTextChangedListener(object:TextWatcher { override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){}; override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){}; override fun afterTextChanged(e:Editable?){ if(e!=null) highlight(e) } })
        root.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(-1, 0, 1f))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        actions.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(0, 52, 1.4f).apply { setMargins(2, 5, 2, 5) })
        actions.addView(actionButton("SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Color-bar sample loaded. Audio is muted by default.")
        }, LinearLayout.LayoutParams(0, 52, 1f).apply { setMargins(2, 5, 2, 5) })
        actions.addView(actionButton("CLEAR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(0, 52, 0.8f).apply { setMargins(2, 5, 2, 5) })
        root.addView(actions, LinearLayout.LayoutParams(-1, 58))

        root.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 24))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 6, 8, 6)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        root.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 86))
        setContentView(root)
    }

    protected fun showGameScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 6, 8, 6)
            setBackgroundColor(Color.BLACK)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(actionButton("BACK", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(TextView(this).apply {
            text = "ATARI 2600"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, 42, 1.5f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(0, 42, 1f))
        root.addView(top, LinearLayout.LayoutParams(-1, 46))

        val screenFrame = FrameLayout(this)
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 CRT display"
        }
        screenFrame.addView(video, FrameLayout.LayoutParams(-1, -1))
        screenFrame.addView(CrtOverlayView(this), FrameLayout.LayoutParams(-1, -1))
        root.addView(screenFrame, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(4, 2, 4, 2)
        }
        controls.addView(JoystickView(this),
            LinearLayout.LayoutParams(0, 168, 1.5f).apply {
                gravity = Gravity.CENTER
                setMargins(4, 2, 8, 2)
            })
        controls.addView(FireCircle(this),
            LinearLayout.LayoutParams(112, 112).apply {
                gravity = Gravity.CENTER
                setMargins(8, 2, 12, 2)
            })
        root.addView(controls, LinearLayout.LayoutParams(-1, 176))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(5, 2, 5, 2)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
    }

    private inner class CrtOverlayView(context: Context) : View(context) {
        private val scanlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 0, 0, 0)
            strokeWidth = 1.2f
        }
        private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(85, 120, 190, 210)
        }
        private val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            // Dark horizontal phosphor gaps: classic CRT scanlines.
            var y = 1f
            while (y < h) {
                canvas.drawLine(0f, y, w, y, scanlinePaint)
                y += 2.5f
            }

            // Darken the corners to imitate the curved glass of a CRT tube.
            vignettePaint.shader = RadialGradient(
                w / 2f, h / 2f, maxOf(w, h) * 0.72f,
                intArrayOf(Color.argb(0,0,0,0),Color.argb(30,0,0,0),Color.argb(115,0,0,0),Color.argb(200,0,0,0)),
                floatArrayOf(0.35f,0.68f,0.9f,1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, vignettePaint)
            vignettePaint.shader = null

            val inset = 2f
            canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), 16f, 16f, glassPaint)
        }
    }


    private inner class FireCircle(c:Context):View(c) {
        private val p=Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c:Canvas) { val x=width/2f; val y=height/2f; val r=minOf(width,height)*.40f; p.color=Color.rgb(65,10,10); c.drawCircle(x,y+4,r+2,p); p.color=Color.rgb(205,25,30); c.drawCircle(x,y,r,p); p.color=Color.rgb(245,75,70); c.drawCircle(x,y-r*.12f,r*.78f,p); p.color=Color.WHITE; p.textSize=15f; p.typeface=Typeface.DEFAULT_BOLD; p.textAlign=Paint.Align.CENTER; c.drawText("FIRE",x,y+5,p) }
        override fun onTouchEvent(e:MotionEvent):Boolean { when(e.actionMasked){MotionEvent.ACTION_DOWN->{stellaSetInput(RETRO_B,true);return true}; MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{stellaSetInput(RETRO_B,false);performClick();return true}};return true }
        override fun performClick():Boolean { super.performClick();return true }
    }

    private fun highlight(e:Editable) {
        val colors=intArrayOf(Color.rgb(86,170,255),Color.rgb(115,190,135),Color.rgb(220,170,95),Color.rgb(190,145,255),Color.rgb(120,130,145))
        e.getSpans(0,e.length,ForegroundColorSpan::class.java).forEach{e.removeSpan(it)}
        fun mark(r:Regex,c:Int){r.findAll(e).forEach{e.setSpan(ForegroundColorSpan(c),it.range.first,it.range.last+1,Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)}}
        mark(Regex(""";[^\n]*"""),colors[4])
        mark(Regex(""""[^"]*""""),colors[2])
        mark(Regex("""(?m)^\s*[A-Za-z_][A-Za-z0-9_]*:"""),colors[0])
        mark(Regex("""(?i)\b(ADC|AND|ASL|BCC|BCS|BEQ|BIT|BMI|BNE|BPL|BRK|BVC|BVS|CLC|CLD|CLI|CLV|CMP|CPX|CPY|DEC|DEX|DEY|EOR|INC|INX|INY|JMP|JSR|LDA|LDX|LDY|LSR|NOP|ORA|PHA|PHP|PLA|PLP|ROL|ROR|RTI|RTS|SBC|SEC|SED|SEI|STA|STX|STY|TAX|TAY|TSX|TXA|TXS|TYA)\b"""),colors[0])
        mark(Regex("""(?i)\b(processor|include|org|rorg|rend|byte|word|ds|dc|equ|set|macro|endm|if|else|endif)\b|\.[A-Za-z]+"""),colors[3])
        mark(Regex("""#?\$[0-9A-Fa-f]+|#%[01]+|#-?[0-9]+|\b[0-9]+\b"""),colors[1])
    }

    private fun showSettings() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,10,22,4)}
        val label=TextView(this).apply{text="Font size: "+fontSize+"sp"}
        box.addView(label)
        box.addView(SeekBar(this).apply{max=20;progress=fontSize-8;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(b:SeekBar?,v:Int,user:Boolean){fontSize=v+8;label.text="Font size: "+fontSize+"sp";if(::editor.isInitialized)editor.textSize=fontSize.toFloat()}
            override fun onStartTrackingTouch(b:SeekBar?){}
            override fun onStopTrackingTouch(b:SeekBar?){}
        })})
        box.addView(actionButton("EDITOR STYLE: "+themeNames[themeIndex],Color.rgb(45,75,100)){AlertDialog.Builder(this).setTitle("Editor theme").setSingleChoiceItems(themeNames,themeIndex){d,n->themeIndex=n;if(::editor.isInitialized){editor.setBackgroundColor(themeColor(0,true));editor.setTextColor(themeColor(0,false));highlight(editor.text)};d.dismiss()}.setNegativeButton("CANCEL",null).show()},LinearLayout.LayoutParams(-1,48))
        box.addView(actionButton("ABOUT",Color.rgb(45,75,100)){showAbout()},LinearLayout.LayoutParams(-1,48))
        AlertDialog.Builder(this).setTitle("SETTINGS").setView(box).setPositiveButton("DONE",null).show()
    }

    private fun showAbout() {
        val url="https://github.com/khalilxmodz-stack/Editor-Atari-2600-Assembly"
        AlertDialog.Builder(this).setTitle("ABOUT KIX ATARI STUDIO").setMessage("6502 Assembly IDE for Atari 2600\n\nDev main BY KHALILXMODZ\n\nGitHub repository:\n"+url)
            .setNeutralButton("OPEN GITHUB"){_,_->startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)))}
            .setPositiveButton("CLOSE",null).show()
    }

    private fun showGuide() {
        val guide="""
ATARI 2600 + 6502 ASSEMBLY GUIDE

PROGRAM STRUCTURE
processor 6502       Select MOS 6502 CPU
include "vcs.h"      Include Atari TIA/RIOT register labels
ORG ${'000            Place code in a 4 KB cartridge example
Label:               Named address for branch/jump
.byte $00            Emit a byte; .word Label emits 16-bit address
.ds 10               Reserve bytes in DASM
; comment            Comment to end of line

ADDRESSING MODES
Immediate LDA #$2A   Load literal value
Zero page LDA $80    Read RAM address in zero page
Absolute LDA $F000   Read full 16-bit address
Indexed LDA $80,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}F000            Place code in a 4 KB cartridge example
Label:               Named address for branch/jump
.byte ${'0            Emit a byte; .word Label emits 16-bit address
.ds 10               Reserve bytes in DASM
; comment            Comment to end of line

ADDRESSING MODES
Immediate LDA #$2A   Load literal value
Zero page LDA $80    Read RAM address in zero page
Absolute LDA $F000   Read full 16-bit address
Indexed LDA $80,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}00            Emit a byte; .word Label emits 16-bit address
.ds 10               Reserve bytes in DASM
; comment            Comment to end of line

ADDRESSING MODES
Immediate LDA #${'A   Load literal value
Zero page LDA $80    Read RAM address in zero page
Absolute LDA $F000   Read full 16-bit address
Indexed LDA $80,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}2A   Load literal value
Zero page LDA ${'0    Read RAM address in zero page
Absolute LDA $F000   Read full 16-bit address
Indexed LDA $80,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}80    Read RAM address in zero page
Absolute LDA ${'000   Read full 16-bit address
Indexed LDA $80,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}F000   Read full 16-bit address
Indexed LDA ${'0,X    Add X/Y index to address
Indirect JMP ($FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}80,X    Add X/Y index to address
Indirect JMP (${'FFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at $80-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}FFFC) Jump via pointer
Relative BNE Loop    Branch relative to nearby code
Accumulator ASL A    Operate directly on A

CPU REGISTERS / FLAGS
A accumulator; X,Y index registers; SP stack pointer.
N negative, V overflow, B break, D decimal, I IRQ disable,
Z zero, C carry. LDA/LDX/LDY load; STA/STX/STY store.
TAX/TAY/TXA/TYA transfer; TSX/TXS stack transfer.
PHA/PHP push; PLA/PLP pull. INX/INY/DEX/DEY modify indexes.

6502 INSTRUCTIONS
ADC add with carry; AND bitwise AND; ASL shift left.
BCC/BCS branch on carry; BEQ/BNE branch on zero; BIT test bits.
BMI/BPL branch on negative; BVC/BVS branch on overflow.
BRK software interrupt. CLC/CLD/CLI/CLV clear flags.
CMP/CPX/CPY compare; DEC/INC modify memory.
DEX/DEY/INX/INY modify index registers.
EOR exclusive OR; JMP jump; JSR call; RTS return; RTI interrupt return.
LDA/LDX/LDY load; STA/STX/STY store; LSR shift right; NOP no operation.
ORA bitwise OR; PHA/PHP push; PLA/PLP pull; ROL/ROR rotate.
SBC subtract with carry; SEC/SED/SEI set flags.
TAX/TAY/TSX/TXA/TXS/TYA transfer registers.

TIA VIDEO / SOUND REGISTERS
VSYNC frame sync; VBLANK blanking; WSYNC wait for scanline end.
RSYNC reset horizontal sync; COLUBK background; COLUPF playfield.
COLUP0/COLUP1 player colors; CTRLPF playfield options.
PF0/PF1/PF2 playfield bitmap; GRP0/GRP1 player graphics.
ENAM0/ENAM1 missiles; ENABL ball; NUSIZ0/NUSIZ1 size/copies.
RESP0/RESP1 player horizontal position; REFP0/REFP1 reflection.
AUDC0/AUDC1 sound control; AUDF0/AUDF1 frequency; AUDV0/AUDV1 volume.
INPT0..INPT5 input pins.

RIOT / MEMORY
The console has 128 bytes of RAM at ${'0-$FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}80-${'F (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at $FFFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}FF (mirrored).
TIA controls graphics/audio; RIOT handles switches, joystick and timer.
SWCHA joystick directions; SWCHB console switches; INTIM timer.
Timer presets: TIM1T, TIM8T, TIM64T, TIM1024T.
Cartridge banks vary: F8=8KB, F6=16KB, F4=32KB, etc.

VIDEO TIMING
NTSC is normally 262 scanlines/frame; PAL 312.
One scanline is 76 CPU cycles. WSYNC aligns code to scanline.
Frame: VSYNC, VBLANK, visible picture, overscan.
No framebuffer: TIA output is generated by timed register writes.
Cycle timing is essential for stable graphics.

DASM TIPS
Initialize stack/flags; keep branch targets in range.
Use WSYNC for line timing and place reset vectors at ${'FFC/$FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
}FFFC/${'FFE.
Choose ROM size and bank-switching scheme to match cartridge.
}FFFE.
Choose ROM size and bank-switching scheme to match cartridge.
"""
        val body=TextView(this).apply{text=guide.trimIndent();textSize=13f;typeface=Typeface.MONOSPACE;setTextColor(Color.rgb(220,230,240));setPadding(18,14,18,14)}
        AlertDialog.Builder(this).setTitle("ATARI 2600 GUIDE").setView(ScrollView(this).apply{addView(body)}).setPositiveButton("CLOSE",null).show()
    }

    private inner class JoystickView(context: Context) : View(context) {
        private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.rgb(105, 115, 130)
        }
        private val stickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 45, 42)
        }
        private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 75, 65)
        }
        private var stickX = 0f
        private var stickY = 0f
        private var activeMask = 0

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.37f
            basePaint.color = Color.rgb(35, 42, 54)
            canvas.drawCircle(cx, cy, radius + 13f, basePaint)
            ringPaint.color = Color.rgb(100, 112, 128)
            canvas.drawCircle(cx, cy, radius + 13f, ringPaint)
            basePaint.color = Color.rgb(20, 25, 34)
            canvas.drawCircle(cx, cy, radius * 0.72f, basePaint)
            canvas.drawCircle(cx + stickX * radius * 0.62f, cy + stickY * radius * 0.62f,
                radius * 0.36f, stickPaint)
            canvas.drawCircle(cx + stickX * radius * 0.62f, cy + stickY * radius * 0.62f,
                radius * 0.25f, capPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val cx = width / 2f
                    val cy = height / 2f
                    val radius = minOf(width, height) * 0.37f
                    val dx = (event.x - cx) / radius
                    val dy = (event.y - cy) / radius
                    val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                    val scale = if (distance > 1f) 1f / distance else 1f
                    stickX = dx * scale
                    stickY = dy * scale
                    var nextMask = 0
                    if (stickY < -0.28f) nextMask = nextMask or (1 shl RETRO_UP)
                    if (stickY > 0.28f) nextMask = nextMask or (1 shl RETRO_DOWN)
                    if (stickX < -0.28f) nextMask = nextMask or (1 shl RETRO_LEFT)
                    if (stickX > 0.28f) nextMask = nextMask or (1 shl RETRO_RIGHT)
                    updateDirections(nextMask)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stickX = 0f
                    stickY = 0f
                    updateDirections(0)
                    invalidate()
                    performClick()
                    return true
                }
            }
            return true
        }

        private fun updateDirections(nextMask: Int) {
            val changed = activeMask xor nextMask
            for (id in intArrayOf(RETRO_UP, RETRO_DOWN, RETRO_LEFT, RETRO_RIGHT)) {
                if ((changed and (1 shl id)) != 0) {
                    try { stellaSetInput(id, (nextMask and (1 shl id)) != 0) }
                    catch (e: Throwable) { log("JOYSTICK ERROR: " + e.message) }
                }
            }
            activeMask = nextMask
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    private fun actionButton(title: String, color: Int, action: () -> Unit) = Button(this).apply {
        text = title
        textSize = 11f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(color)
        setOnClickListener { action() }
    }

    private fun controlButton(title: String, id: Int, width: Int = 64, height: Int = 54) = Button(this).apply {
        text = title
        textSize = 10f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(44, 54, 70))
        setOnTouchListener { _, event ->
            try {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL ->
                        stellaSetInput(id, false)
                }
            } catch (e: Throwable) {
                log("INPUT ERROR: " + e.message)
            }
            true
        }
        layoutParams = LinearLayout.LayoutParams(width, height).apply { setMargins(3, 3, 3, 3) }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) {
            log("ERROR: Assembly source is empty.")
            return
        }
        log("Building ROM with DASM…")
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { input ->
                    File(includes, "vcs.h").outputStream().use { output -> input.copyTo(output) }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath, listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM OK: " + output.length() + " bytes. Opening Atari screen…")
                        startActivity(Intent(this, GameActivity::class.java).putExtra(EXTRA_ROM_PATH, output.absolutePath))
                    } else {
                        val details = if (listing.exists()) listing.readText().takeLast(3500) else "DASM did not create a listing."
                        log("DASM ERROR (code " + result + ")\n" + details)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread {
                    log("BUILD ERROR: " + e.javaClass.simpleName + ": " + e.message)
                    android.util.Log.e("KIX", "DASM build failed", e)
                }
            }
        }.start()
    }

    protected fun startEmulator(rom: File) {
        stopEmulator()
        if (!rom.exists() || rom.length() < 2048L) {
            log("ROM file is missing or too small.")
            return
        }
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("Stella core is missing: " + core.absolutePath)
            return
        }
        val loaded = try {
            stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath)
        } catch (e: Throwable) {
            log("STELLA LOAD ERROR: " + e.javaClass.simpleName + ": " + e.message)
            android.util.Log.e("KIX", "Stella failed to start", e)
            false
        }
        if (!loaded) {
            log("Stella could not load this ROM. See Android log KIX for details.")
            return
        }
        nativeSessionActive = true
        try {
            val rate = stellaAudioRate().coerceIn(8000, 96000)
            val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val bufferBytes = if (minBuffer > 0) maxOf(minBuffer, rate / 2) else rate
            audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT, bufferBytes, AudioTrack.MODE_STREAM).also { track ->
                if (track.state == AudioTrack.STATE_INITIALIZED) track.play()
                else throw IllegalStateException("Android AudioTrack initialization failed")
            }
            emulatorRunning = true
            frameHandler.post(frameTicker)
            log("RUNNING — Stella video and audio active.")
        } catch (e: Throwable) {
            log("AUDIO/VIDEO START ERROR: " + e.javaClass.simpleName + ": " + e.message)
            stopEmulator()
        }
    }

    protected fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        audioTrack?.let { track ->
            try { track.pause(); track.flush(); track.release() } catch (_: Throwable) {}
        }
        audioTrack = null
        frameBitmap = null
        if (::video.isInitialized) video.setImageDrawable(null)
        if (nativeSessionActive) {
            try { stellaStop() } catch (e: Throwable) {
                android.util.Log.e("KIX", "Stella shutdown failed", e)
            }
            nativeSessionActive = false
        }
    }

    protected fun log(message: String) {
        if (::console.isInitialized) console.text = message
        android.util.Log.i("KIX", message)
    }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ROM_PATH = "com.kix.atari.ROM_PATH"
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
