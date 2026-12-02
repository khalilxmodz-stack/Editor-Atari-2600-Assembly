package com.kix.atari

import android.os.Bundle
import java.io.File

class GameActivity : MainActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showGameScreen()
        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        if (romPath.isNullOrBlank()) {
            log("No ROM was passed to the Atari screen.")
            return
        }
        startEmulator(File(romPath))
    }
}
