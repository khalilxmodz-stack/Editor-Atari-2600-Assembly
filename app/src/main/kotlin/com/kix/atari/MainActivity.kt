package com.kix.atari

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var console: TextView
    private lateinit var video: TextView

    private val sample = """; KIX Atari Studio - DASM 6502
processor 6502
ORG ${'$'}F000
Reset:
    sei
    cld
    ldx #$00
    txs
    lda #$46
    sta $09
MainLoop:
    jmp MainLoop
ORG ${'$'}FFFC
.word Reset
.word Reset
"""

    private external fun assembleNative(input: String, output: String, listing: String, includeDir: String): Int

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { System.loadLibrary("dasmbridge") } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "DASM native library unavailable", e)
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
        toolbar.addView(button("BUILD ROM") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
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
        video = label("ATARI 2600 OUTPUT\n\nStella core not connected yet.", 14,
            Color.rgb(100, 220, 150)).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(label("DASM BUILD CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 28))
        console = label("DASM native assembler loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 120))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD ROM runs the native DASM assembler and writes a real ROM binary.")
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
                        video.text = "ROM BUILT\n" + output.length() + " bytes\nStella core pending"
                        log("DASM assembly successful.\nROM: " + output.absolutePath +
                            "\nSize: " + output.length() + " bytes\nListing: " + listing.exists())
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

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
    sei
    cld
    ldx #$00
    txs
    lda #$46
    sta $09
MainLoop:
    jmp MainLoop
ORG $FFFC
.word Reset
.word Reset
"""

    private external fun assembleNative(input: String, output: String, listing: String, includeDir: String): Int

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { System.loadLibrary("dasmbridge") } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "DASM native library unavailable", e)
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
        toolbar.addView(button("BUILD ROM") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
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
        video = label("ATARI 2600 OUTPUT\n\nStella core not connected yet.", 14,
            Color.rgb(100, 220, 150)).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(label("DASM BUILD CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 28))
        console = label("DASM native assembler loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 120))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD ROM runs the native DASM assembler and writes a real ROM binary.")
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
                        video.text = "ROM BUILT\n" + output.length() + " bytes\nStella core pending"
                        log("DASM assembly successful.\nROM: " + output.absolutePath +
                            "\nSize: " + output.length() + " bytes\nListing: " + listing.exists())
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

    private fun log(message: String) { console.text = message }
}
}FFFC
.word Reset
.word Reset
"""

    private external fun assembleNative(input: String, output: String, listing: String, includeDir: String): Int

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { System.loadLibrary("dasmbridge") } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "DASM native library unavailable", e)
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
        toolbar.addView(button("BUILD ROM") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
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
        video = label("ATARI 2600 OUTPUT\n\nStella core not connected yet.", 14,
            Color.rgb(100, 220, 150)).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(label("DASM BUILD CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 28))
        console = label("DASM native assembler loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 120))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD ROM runs the native DASM assembler and writes a real ROM binary.")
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
                        video.text = "ROM BUILT\n" + output.length() + " bytes\nStella core pending"
                        log("DASM assembly successful.\nROM: " + output.absolutePath +
                            "\nSize: " + output.length() + " bytes\nListing: " + listing.exists())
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

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
    sei
    cld
    ldx #$00
    txs
    lda #$46
    sta $09
MainLoop:
    jmp MainLoop
ORG $FFFC
.word Reset
.word Reset
"""

    private external fun assembleNative(input: String, output: String, listing: String, includeDir: String): Int

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { System.loadLibrary("dasmbridge") } catch (e: UnsatisfiedLinkError) {
            android.util.Log.e("KIX", "DASM native library unavailable", e)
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
        toolbar.addView(button("BUILD ROM") { buildRom() })
        toolbar.addView(button("SAMPLE") { editor.setText(sample); log("Sample source loaded.") })
        toolbar.addView(button("CLEAR") { editor.setText("") })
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
        video = label("ATARI 2600 OUTPUT\n\nStella core not connected yet.", 14,
            Color.rgb(100, 220, 150)).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        right.addView(video, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(label("DASM BUILD CONSOLE", 12, Color.rgb(100, 210, 255)),
            LinearLayout.LayoutParams(-1, 28))
        console = label("DASM native assembler loading…", 11, Color.LTGRAY).apply {
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 120))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        log("Ready. BUILD ROM runs the native DASM assembler and writes a real ROM binary.")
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
                        video.text = "ROM BUILT\n" + output.length() + " bytes\nStella core pending"
                        log("DASM assembly successful.\nROM: " + output.absolutePath +
                            "\nSize: " + output.length() + " bytes\nListing: " + listing.exists())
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

    private fun log(message: String) { console.text = message }
}
