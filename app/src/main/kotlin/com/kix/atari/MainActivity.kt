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

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var console: TextView
    private val sample = """; KIX Atari Studio - 6502 Assembly
        processor 6502
        include "vcs.h"
        org ${'
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #$00
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}F000
Reset:
        sei
        cld
        ldx #${'
        txa
        sta COLUBK
Loop:
        lda #$00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        txa
        sta COLUBK
Loop:
        lda #${'
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org $FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}00
        sta VSYNC
        jmp Loop
        org ${'
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
}FFFC
        .word Reset
        .word Reset
"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 16, 24)
        window.navigationBarColor = Color.rgb(12, 16, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(12, 16, 24))
        }
        root.addView(TextView(this).apply {
            text = "KIX ATARI STUDIO  /  6502 ASSEMBLY"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(100, 210, 255))
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, 42))

        val toolbar = LinearLayout(this)
        toolbar.addView(button("RUN / CHECK") { checkSource() })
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
        right.addView(TextView(this).apply {
            text = "ATARI VIDEO OUTPUT\n\nEmulator core not integrated yet"
            gravity = Gravity.CENTER
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(100, 220, 150))
            setBackgroundColor(Color.BLACK)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(TextView(this).apply {
            text = "BUILD CONSOLE"
            setTextColor(Color.rgb(100, 210, 255))
            setPadding(0, 10, 0, 4)
        })
        console = TextView(this).apply {
            text = "Ready. Edit source and press RUN / CHECK."
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.LTGRAY)
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.rgb(20, 28, 41))
        }
        right.addView(ScrollView(this).apply { addView(console) },
            LinearLayout.LayoutParams(-1, 112))
        content.addView(right, LinearLayout.LayoutParams(0, -1, 4f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 10f
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun checkSource() {
        val lines = editor.text.lines()
        if (editor.text.isBlank()) {
            log("ERROR: source is empty.")
            return
        }
        val errors = mutableListOf<String>()
        lines.forEachIndexed { index, line ->
            val code = line.substringBefore(';').trim()
            if (code.startsWith(".") &&
                code.substringBefore(' ').lowercase() !in setOf(".word", ".byte", ".ds", ".org")) {
                errors += "Line ${index + 1}: unknown directive $code"
            }
        }
        log(if (errors.isEmpty()) {
            "Basic source check passed.\nLines: ${lines.size}\n\nDASM assembly and Stella emulation are the next integration milestone. This prototype does not generate or run a ROM yet."
        } else errors.joinToString("\n"))
    }

    private fun log(message: String) { console.text = message }
}
