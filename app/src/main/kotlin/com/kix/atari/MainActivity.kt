package com.kix.atari

import android.app.Activity
import android.content.Intent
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

    private val sample = """; KIX Atari Studio - frame-timed color and TIA audio demo
        processor 6502
        include "vcs.h"

        ORG __DOLLAR__F000
Reset:
    sei
    cld
    ldx #__DOLLAR__FF
    txs
    lda #__DOLLAR__04
    sta AUDC0
    lda #__DOLLAR__10
    sta AUDF0
    lda #__DOLLAR__08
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
    lda #__DOLLAR__46
    sta COLUBK
    ldx #__DOLLAR__C0
VisibleLine:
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}F000
Reset:
    sei
    cld
    ldx #${'FF
    txs
    lda #\${'$'}04
    sta AUDC0
    lda #\${'$'}10
    sta AUDF0
    lda #\${'$'}08
    sta AUDV0
Frame:
    lda #\${'$'}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #\${'$'}00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}FF
    txs
    lda #${'04
    sta AUDC0
    lda #\${'$'}10
    sta AUDF0
    lda #\${'$'}08
    sta AUDV0
Frame:
    lda #\${'$'}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #\${'$'}00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}04
    sta AUDC0
    lda #${'10
    sta AUDF0
    lda #\${'$'}08
    sta AUDV0
Frame:
    lda #\${'$'}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #\${'$'}00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}10
    sta AUDF0
    lda #${'08
    sta AUDV0
Frame:
    lda #\${'$'}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #\${'$'}00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}08
    sta AUDV0
Frame:
    lda #${'02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #\${'$'}00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #${'00
    sta VSYNC
    ldx #\${'$'}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}00
    sta VSYNC
    ldx #${'22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #\${'$'}00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #${'00
    sta VBLANK
    lda #\${'$'}46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}00
    sta VBLANK
    lda #${'46
    sta COLUBK
    ldx #\${'$'}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}46
    sta COLUBK
    ldx #${'C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #\${'$'}02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #${'02
    sta VBLANK
    ldx #\${'$'}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}02
    sta VBLANK
    ldx #${'1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG \${'$'}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame
        ORG ${'FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
}FFFC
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
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO     /     6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            isSingleLine = false
        }
        body.addView(ScrollView(this).apply { addView(editor) }, LinearLayout.LayoutParams(0, -1, 7f))

        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(12, 0, 0, 0)
        }
        side.addView(actionButton("BUILD + RUN", Color.rgb(0, 135, 190)) { buildRom() },
            LinearLayout.LayoutParams(-1, 58))
        side.addView(actionButton("LOAD SAMPLE", Color.rgb(42, 58, 78)) {
            editor.setText(sample)
            log("Sample source loaded.")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(actionButton("CLEAR EDITOR", Color.rgb(42, 58, 78)) {
            editor.setText("")
        }, LinearLayout.LayoutParams(-1, 48))
        side.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 34))
        console = TextView(this).apply {
            text = "Ready. Write 6502 Assembly, then press BUILD + RUN."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(9, 9, 9, 9)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        side.addView(ScrollView(this).apply { addView(console) }, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(side, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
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
        top.addView(actionButton("BACK TO EDITOR", Color.rgb(42, 58, 78)) { finish() },
            LinearLayout.LayoutParams(-2, 42))
        top.addView(TextView(this).apply {
            text = "  ATARI 2600  /  STELLA"
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, 42, 1f))
        top.addView(actionButton("RESET", Color.rgb(42, 58, 78)) {
            try { stellaReset() } catch (e: Throwable) { log("RESET ERROR: " + e.message) }
        }, LinearLayout.LayoutParams(-2, 42))
        root.addView(top, LinearLayout.LayoutParams(-1, 44))

        val playArea = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        video = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Atari 2600 game screen"
        }
        playArea.addView(video, LinearLayout.LayoutParams(0, -1, 7f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 4, 4, 4)
        }
        val dpad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val upRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        upRow.addView(controlButton("UP", RETRO_UP))
        val middleRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        middleRow.addView(controlButton("LEFT", RETRO_LEFT))
        middleRow.addView(controlButton("DOWN", RETRO_DOWN))
        middleRow.addView(controlButton("RIGHT", RETRO_RIGHT))
        dpad.addView(upRow, LinearLayout.LayoutParams(-1, 58))
        dpad.addView(middleRow, LinearLayout.LayoutParams(-1, 58))
        controls.addView(dpad)
        controls.addView(controlButton("FIRE", RETRO_B, 94, 68), LinearLayout.LayoutParams(-1, 76))
        playArea.addView(controls, LinearLayout.LayoutParams(0, -1, 3f))
        root.addView(playArea, LinearLayout.LayoutParams(-1, 0, 1f))

        console = TextView(this).apply {
            text = "Starting Stella…"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(5, 3, 5, 3)
        }
        root.addView(console, LinearLayout.LayoutParams(-1, 24))
        setContentView(root)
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
