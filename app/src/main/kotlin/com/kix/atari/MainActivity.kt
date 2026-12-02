package com.kix.atari

import android.app.Activity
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

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var console: TextView
    private lateinit var video: ImageView
    private val frameHandler = Handler(Looper.getMainLooper())
    private var emulatorRunning = false
    private var audioTrack: AudioTrack? = null

    private val sample = """; KIX Atari Studio - frame-timed color and TIA audio demo
        processor 6502
        include "vcs.h"

        ORG ${'$'}F000
Reset:
    sei
    cld
    ldx #${'$'}FF
    txs
    lda #${'$'}04
    sta AUDC0
    lda #${'$'}10
    sta AUDF0
    lda #${'$'}08
    sta AUDV0
Frame:
    lda #${'$'}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'$'}00
    sta VSYNC
    ldx #${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #${'$'}00
    sta VBLANK
    lda #${'$'}46
    sta COLUBK
    ldx #${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'$'}02
    sta VBLANK
    ldx #${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG ${'$'}FFFC
        .word Reset
        .word Reset
"""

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
                    if (width in 1..640 && height in 1..400 && frame.size >= 2 + width * height) {
                        val pixels = frame.copyOfRange(2, 2 + width * height)
                        video.setImageBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888))
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA RUNTIME ERROR: " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Native engine library unavailable", e)
        }
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(label("KIX ATARI STUDIO / 6502 ASSEMBLY", 17, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 42))
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(button("BUILD + RUN") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
        toolbar.addView(button("RESET") { if (emulatorRunning) stellaReset() })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 48))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editor = EditText(this).apply {
            setText(sample)
            setTextColor(Color.rgb(225, 232, 242))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(20, 28, 41))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
        }
        content.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(0, -1, 6f))
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Atari 2600 Stella video output"
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addControl(controls, "LEFT", RETRO_LEFT)
        addControl(controls, "UP", RETRO_UP)
        addControl(controls, "DOWN", RETRO_DOWN)
        addControl(controls, "RIGHT", RETRO_RIGHT)
        addControl(controls, "FIRE", RETRO_B)
        right.addView(controls, LinearLayout.LayoutParams(-1, 42))
        right.addView(label("STELLA / DASM CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 26))
        console = label("DASM and Stella native engines loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 104))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD + RUN assembles with DASM, then loads the ROM in Stella.")
    }

    private fun addControl(parent: LinearLayout, title: String, id: Int) {
        val control = Button(this).apply {
            text = title
            textSize = 8f
            isAllCaps = false
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stellaSetInput(id, false)
                }
                true
            }
        }
        parent.addView(control, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        typeface = Typeface.MONOSPACE
        setTextColor(color)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) { log("ERROR: source is empty."); return }
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { inputStream ->
                    File(includes, "vcs.h").outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath,
                    listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM assembled ROM: " + output.length() + " bytes. Starting Stella…")
                        startEmulator(output)
                    } else {
                        val detail = if (listing.exists()) listing.readText().takeLast(5000)
                            else "No listing generated."
                        log("DASM failed (exit=" + result + ").\n" + detail)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread { log("BUILD ERROR: " + e.message) }
            }
        }.start()
    }

    private fun startEmulator(rom: File) {
        stopEmulator()
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("ROM built successfully, but Stella core is missing from this APK.")
            return
        }
        val loaded = try { stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath) }
            catch (e: Throwable) { log("Stella load error: " + e.message); false }
        if (!loaded) {
            log("ROM built, but Stella could not load it. Check ROM format and core logs.")
            return
        }
        val rate = stellaAudioRate().coerceIn(8000, 96000)
        val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 4)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM).also { it.play() }
        emulatorRunning = true
        frameHandler.post(frameTicker)
        log("DASM ROM loaded in Stella. Video and audio emulation running at " + rate + " Hz.")
    }

    private fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        try { stellaStop() } catch (_: Throwable) {}
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    private fun log(message: String) { console.text = message }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
}04
    sta AUDC0
    lda #${'
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'$'}00
    sta VSYNC
Frame:
    lda #${'$'}00
    sta VBLANK
    lda #${'$'}46
    sta COLUBK
    ldx #${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'$'}02
    sta VBLANK
    sta WSYNC
    jmp Frame
        ORG ${'$'}FFFC
        .word Reset
        .word Reset
"""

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
                    if (width in 1..640 && height in 1..400 && frame.size >= 2 + width * height) {
                        val pixels = frame.copyOfRange(2, 2 + width * height)
                        video.setImageBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888))
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA RUNTIME ERROR: " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Native engine library unavailable", e)
        }
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(label("KIX ATARI STUDIO / 6502 ASSEMBLY", 17, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 42))
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(button("BUILD + RUN") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
        toolbar.addView(button("RESET") { if (emulatorRunning) stellaReset() })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 48))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editor = EditText(this).apply {
            setText(sample)
            setTextColor(Color.rgb(225, 232, 242))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(20, 28, 41))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
        }
        content.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(0, -1, 6f))
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Atari 2600 Stella video output"
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addControl(controls, "LEFT", RETRO_LEFT)
        addControl(controls, "UP", RETRO_UP)
        addControl(controls, "DOWN", RETRO_DOWN)
        addControl(controls, "RIGHT", RETRO_RIGHT)
        addControl(controls, "FIRE", RETRO_B)
        right.addView(controls, LinearLayout.LayoutParams(-1, 42))
        right.addView(label("STELLA / DASM CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 26))
        console = label("DASM and Stella native engines loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 104))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD + RUN assembles with DASM, then loads the ROM in Stella.")
    }

    private fun addControl(parent: LinearLayout, title: String, id: Int) {
        val control = Button(this).apply {
            text = title
            textSize = 8f
            isAllCaps = false
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stellaSetInput(id, false)
                }
                true
            }
        }
        parent.addView(control, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        typeface = Typeface.MONOSPACE
        setTextColor(color)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) { log("ERROR: source is empty."); return }
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { inputStream ->
                    File(includes, "vcs.h").outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath,
                    listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM assembled ROM: " + output.length() + " bytes. Starting Stella…")
                        startEmulator(output)
                    } else {
                        val detail = if (listing.exists()) listing.readText().takeLast(5000)
                            else "No listing generated."
                        log("DASM failed (exit=" + result + ").\n" + detail)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread { log("BUILD ERROR: " + e.message) }
            }
        }.start()
    }

    private fun startEmulator(rom: File) {
        stopEmulator()
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("ROM built successfully, but Stella core is missing from this APK.")
            return
        }
        val loaded = try { stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath) }
            catch (e: Throwable) { log("Stella load error: " + e.message); false }
        if (!loaded) {
            log("ROM built, but Stella could not load it. Check ROM format and core logs.")
            return
        }
        val rate = stellaAudioRate().coerceIn(8000, 96000)
        val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 4)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM).also { it.play() }
        emulatorRunning = true
        frameHandler.post(frameTicker)
        log("DASM ROM loaded in Stella. Video and audio emulation running at " + rate + " Hz.")
    }

    private fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        try { stellaStop() } catch (_: Throwable) {}
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    private fun log(message: String) { console.text = message }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
}10
    sta AUDF0
    lda #${'
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'$'}00
    sta VSYNC
Frame:
    lda #${'$'}00
    sta VBLANK
    lda #${'$'}46
    sta COLUBK
    ldx #${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'$'}02
    sta VBLANK
    sta WSYNC
    jmp Frame
        ORG ${'$'}FFFC
        .word Reset
        .word Reset
"""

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
                    if (width in 1..640 && height in 1..400 && frame.size >= 2 + width * height) {
                        val pixels = frame.copyOfRange(2, 2 + width * height)
                        video.setImageBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888))
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA RUNTIME ERROR: " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Native engine library unavailable", e)
        }
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(label("KIX ATARI STUDIO / 6502 ASSEMBLY", 17, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 42))
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(button("BUILD + RUN") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
        toolbar.addView(button("RESET") { if (emulatorRunning) stellaReset() })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 48))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editor = EditText(this).apply {
            setText(sample)
            setTextColor(Color.rgb(225, 232, 242))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(20, 28, 41))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
        }
        content.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(0, -1, 6f))
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Atari 2600 Stella video output"
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addControl(controls, "LEFT", RETRO_LEFT)
        addControl(controls, "UP", RETRO_UP)
        addControl(controls, "DOWN", RETRO_DOWN)
        addControl(controls, "RIGHT", RETRO_RIGHT)
        addControl(controls, "FIRE", RETRO_B)
        right.addView(controls, LinearLayout.LayoutParams(-1, 42))
        right.addView(label("STELLA / DASM CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 26))
        console = label("DASM and Stella native engines loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 104))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD + RUN assembles with DASM, then loads the ROM in Stella.")
    }

    private fun addControl(parent: LinearLayout, title: String, id: Int) {
        val control = Button(this).apply {
            text = title
            textSize = 8f
            isAllCaps = false
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stellaSetInput(id, false)
                }
                true
            }
        }
        parent.addView(control, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        typeface = Typeface.MONOSPACE
        setTextColor(color)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) { log("ERROR: source is empty."); return }
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { inputStream ->
                    File(includes, "vcs.h").outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath,
                    listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM assembled ROM: " + output.length() + " bytes. Starting Stella…")
                        startEmulator(output)
                    } else {
                        val detail = if (listing.exists()) listing.readText().takeLast(5000)
                            else "No listing generated."
                        log("DASM failed (exit=" + result + ").\n" + detail)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread { log("BUILD ERROR: " + e.message) }
            }
        }.start()
    }

    private fun startEmulator(rom: File) {
        stopEmulator()
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("ROM built successfully, but Stella core is missing from this APK.")
            return
        }
        val loaded = try { stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath) }
            catch (e: Throwable) { log("Stella load error: " + e.message); false }
        if (!loaded) {
            log("ROM built, but Stella could not load it. Check ROM format and core logs.")
            return
        }
        val rate = stellaAudioRate().coerceIn(8000, 96000)
        val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 4)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM).also { it.play() }
        emulatorRunning = true
        frameHandler.post(frameTicker)
        log("DASM ROM loaded in Stella. Video and audio emulation running at " + rate + " Hz.")
    }

    private fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        try { stellaStop() } catch (_: Throwable) {}
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    private fun log(message: String) { console.text = message }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
}08
    sta AUDV0
    lda #${'
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'$'}00
    sta VSYNC
Frame:
    lda #${'$'}00
    sta VBLANK
    lda #${'$'}46
    sta COLUBK
    ldx #${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'$'}02
    sta VBLANK
    sta WSYNC
    jmp Frame
        ORG ${'$'}FFFC
        .word Reset
        .word Reset
"""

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
                    if (width in 1..640 && height in 1..400 && frame.size >= 2 + width * height) {
                        val pixels = frame.copyOfRange(2, 2 + width * height)
                        video.setImageBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888))
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA RUNTIME ERROR: " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Native engine library unavailable", e)
        }
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(label("KIX ATARI STUDIO / 6502 ASSEMBLY", 17, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 42))
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(button("BUILD + RUN") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
        toolbar.addView(button("RESET") { if (emulatorRunning) stellaReset() })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 48))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editor = EditText(this).apply {
            setText(sample)
            setTextColor(Color.rgb(225, 232, 242))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(20, 28, 41))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
        }
        content.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(0, -1, 6f))
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Atari 2600 Stella video output"
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addControl(controls, "LEFT", RETRO_LEFT)
        addControl(controls, "UP", RETRO_UP)
        addControl(controls, "DOWN", RETRO_DOWN)
        addControl(controls, "RIGHT", RETRO_RIGHT)
        addControl(controls, "FIRE", RETRO_B)
        right.addView(controls, LinearLayout.LayoutParams(-1, 42))
        right.addView(label("STELLA / DASM CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 26))
        console = label("DASM and Stella native engines loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 104))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD + RUN assembles with DASM, then loads the ROM in Stella.")
    }

    private fun addControl(parent: LinearLayout, title: String, id: Int) {
        val control = Button(this).apply {
            text = title
            textSize = 8f
            isAllCaps = false
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stellaSetInput(id, false)
                }
                true
            }
        }
        parent.addView(control, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        typeface = Typeface.MONOSPACE
        setTextColor(color)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) { log("ERROR: source is empty."); return }
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { inputStream ->
                    File(includes, "vcs.h").outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath,
                    listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM assembled ROM: " + output.length() + " bytes. Starting Stella…")
                        startEmulator(output)
                    } else {
                        val detail = if (listing.exists()) listing.readText().takeLast(5000)
                            else "No listing generated."
                        log("DASM failed (exit=" + result + ").\n" + detail)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread { log("BUILD ERROR: " + e.message) }
            }
        }.start()
    }

    private fun startEmulator(rom: File) {
        stopEmulator()
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("ROM built successfully, but Stella core is missing from this APK.")
            return
        }
        val loaded = try { stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath) }
            catch (e: Throwable) { log("Stella load error: " + e.message); false }
        if (!loaded) {
            log("ROM built, but Stella could not load it. Check ROM format and core logs.")
            return
        }
        val rate = stellaAudioRate().coerceIn(8000, 96000)
        val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 4)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM).also { it.play() }
        emulatorRunning = true
        frameHandler.post(frameTicker)
        log("DASM ROM loaded in Stella. Video and audio emulation running at " + rate + " Hz.")
    }

    private fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        try { stellaStop() } catch (_: Throwable) {}
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    private fun log(message: String) { console.text = message }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'$'}00
    sta VSYNC
Frame:
    lda #${'$'}00
    sta VBLANK
    lda #${'$'}46
    sta COLUBK
    ldx #${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'$'}02
    sta VBLANK
    sta WSYNC
    jmp Frame
        ORG ${'$'}FFFC
        .word Reset
        .word Reset
"""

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
                    if (width in 1..640 && height in 1..400 && frame.size >= 2 + width * height) {
                        val pixels = frame.copyOfRange(2, 2 + width * height)
                        video.setImageBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888))
                    }
                }
                val audio = stellaAudio()
                if (audio.isNotEmpty()) audioTrack?.write(audio, 0, audio.size, AudioTrack.WRITE_NON_BLOCKING)
            } catch (e: Throwable) {
                log("STELLA RUNTIME ERROR: " + e.message)
                stopEmulator()
                return
            }
            frameHandler.postDelayed(this, 16)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("dasmbridge")
            System.loadLibrary("stella_frontend")
        } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "Native engine library unavailable", e)
        }
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(label("KIX ATARI STUDIO / 6502 ASSEMBLY", 17, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 42))
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(button("BUILD + RUN") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
        toolbar.addView(button("RESET") { if (emulatorRunning) stellaReset() })
        root.addView(toolbar, LinearLayout.LayoutParams(-1, 48))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editor = EditText(this).apply {
            setText(sample)
            setTextColor(Color.rgb(225, 232, 242))
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(20, 28, 41))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            setPadding(12, 12, 12, 12)
            setHorizontallyScrolling(true)
        }
        content.addView(ScrollView(this).apply { addView(editor) },
            LinearLayout.LayoutParams(0, -1, 6f))
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Atari 2600 Stella video output"
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addControl(controls, "LEFT", RETRO_LEFT)
        addControl(controls, "UP", RETRO_UP)
        addControl(controls, "DOWN", RETRO_DOWN)
        addControl(controls, "RIGHT", RETRO_RIGHT)
        addControl(controls, "FIRE", RETRO_B)
        right.addView(controls, LinearLayout.LayoutParams(-1, 42))
        right.addView(label("STELLA / DASM CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 26))
        console = label("DASM and Stella native engines loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 104))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD + RUN assembles with DASM, then loads the ROM in Stella.")
    }

    private fun addControl(parent: LinearLayout, title: String, id: Int) {
        val control = Button(this).apply {
            text = title
            textSize = 8f
            isAllCaps = false
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> stellaSetInput(id, true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stellaSetInput(id, false)
                }
                true
            }
        }
        parent.addView(control, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        typeface = Typeface.MONOSPACE
        setTextColor(color)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buildRom() {
        val source = editor.text.toString()
        if (source.isBlank()) { log("ERROR: source is empty."); return }
        Thread {
            try {
                val work = File(filesDir, "dasm-work").apply { mkdirs() }
                val includes = File(work, "includes").apply { mkdirs() }
                assets.open("includes/vcs.h").use { inputStream ->
                    File(includes, "vcs.h").outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val input = File(work, "main.asm")
                val output = File(work, "game.bin")
                val listing = File(work, "game.lst")
                input.writeText(source)
                output.delete()
                listing.delete()
                val result = assembleNative(input.absolutePath, output.absolutePath,
                    listing.absolutePath, includes.absolutePath)
                runOnUiThread {
                    if (result == 0 && output.exists() && output.length() in 2048L..65536L) {
                        log("DASM assembled ROM: " + output.length() + " bytes. Starting Stella…")
                        startEmulator(output)
                    } else {
                        val detail = if (listing.exists()) listing.readText().takeLast(5000)
                            else "No listing generated."
                        log("DASM failed (exit=" + result + ").\n" + detail)
                    }
                }
            } catch (e: Throwable) {
                runOnUiThread { log("BUILD ERROR: " + e.message) }
            }
        }.start()
    }

    private fun startEmulator(rom: File) {
        stopEmulator()
        val core = File(applicationInfo.nativeLibraryDir, "libstella2014_libretro.so")
        if (!core.exists()) {
            log("ROM built successfully, but Stella core is missing from this APK.")
            return
        }
        val loaded = try { stellaStart(core.absolutePath, rom.absolutePath, filesDir.absolutePath) }
            catch (e: Throwable) { log("Stella load error: " + e.message); false }
        if (!loaded) {
            log("ROM built, but Stella could not load it. Check ROM format and core logs.")
            return
        }
        val rate = stellaAudioRate().coerceIn(8000, 96000)
        val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 4)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT, minBuffer, AudioTrack.MODE_STREAM).also { it.play() }
        emulatorRunning = true
        frameHandler.post(frameTicker)
        log("DASM ROM loaded in Stella. Video and audio emulation running at " + rate + " Hz.")
    }

    private fun stopEmulator() {
        emulatorRunning = false
        frameHandler.removeCallbacks(frameTicker)
        try { stellaStop() } catch (_: Throwable) {}
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    private fun log(message: String) { console.text = message }

    override fun onDestroy() {
        stopEmulator()
        super.onDestroy()
    }

    companion object {
        private const val RETRO_B = 0
        private const val RETRO_UP = 4
        private const val RETRO_DOWN = 5
        private const val RETRO_LEFT = 6
        private const val RETRO_RIGHT = 7
    }
}
