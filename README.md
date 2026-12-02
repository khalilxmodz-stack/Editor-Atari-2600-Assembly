# KIX Atari Studio

<p align="center">
  <img src="icon.png" alt="KIX Atari Studio app icon" width="160">
</p>

<h1 align="center">KIX Atari Studio</h1>

<p align="center">
  <strong>Atari 2600 · 6502 Assembly IDE for Android</strong><br>
  Write Assembly, build real Atari ROMs, and run them with the integrated Stella emulator.
</p>

<p align="center">
  <img src="preview.png" alt="KIX Atari Studio preview" width="820">
</p>

<p align="center">
  <em>Develop • Learn • Play</em>
</p>

## About

**KIX Atari Studio** is an Android-first development environment for creating homebrew software and learning low-level programming for the Atari 2600. It combines a Kotlin-based code editor, the DASM assembler, and the Stella emulator through a native Android interface.

The goal is to make classic 6502/6507-era Atari development accessible from an Android device.

## Features

- **6502 Assembly editor** — write and edit Atari Assembly source code directly in the app.
- **DASM assembler** — uses the real DASM assembler, compiled from its C sources for Android.
- **Build + Run workflow** — assemble source code into a cartridge ROM and launch it in the integrated emulator.
- **Built-in Stella / Libretro core** — run the generated Atari 2600 ROM without leaving the app.
- **Video rendering** — handles Stella's 0RGB1555, RGB565, and XRGB8888 pixel formats.
- **Audio output** — streams emulator PCM audio through Android's `AudioTrack`.
- **Touch controls** — on-screen directional controls and a fire button are forwarded to the Libretro joypad API.
- **Atari hardware definitions** — includes TIA and RIOT register definitions in `vcs.h`.
- **ARM support** — native libraries are built for `armeabi-v7a` and `arm64-v8a`.

## Technology

| Component | Implementation |
|---|---|
| Android application | Kotlin |
| Native integration | JNI + Android NDK |
| Assembler | DASM |
| Emulator core | Stella 2014 / Libretro |
| Audio | Android AudioTrack |
| Supported Android ABIs | ARMv7 and ARM64 |

## How it works

1. Write your Atari 2600 Assembly source in the editor.
2. Press **BUILD + RUN**.
3. The app calls DASM through JNI to assemble the source.
4. DASM produces a ROM binary and listing in the app's private storage.
5. The integrated Stella Libretro core loads the ROM.
6. Video, audio, and touch controls are handled by the Android frontend.

## Continuous Integration

The GitHub Actions workflow verifies the native components and Android application:

1. Builds Stella for ARMv7 and ARM64.
2. Builds DASM and assembles `examples/hello-atari.asm`.
3. Checks that the generated cartridge is exactly 4096 bytes.
4. Runs the ROM in the Stella Libretro core on the CI host and checks that video frames and audio samples are produced.
5. Builds the Android debug APK and uploads it as the **KIX-Atari-Studio-debug** artifact.

[**View builds and download the APK from GitHub Actions**](https://github.com/khalilxmodz-stack/Editor-Atari-2600-Assembly/actions)

## Current status

The CI workflow validates the ROM assembly, emulator execution, audio/video output, and Android APK build. However, the APK still needs hands-on testing on a physical Android device to confirm device-specific rendering, sound, and touch behavior.

The following features are not implemented yet:

- Importing and exporting ROM files through the app UI
- Project management
- Save states
- Pause and resume controls
- Configurable touch controls

## Build

Pushes to the `main` branch and manual workflow dispatch trigger the Android build.

To get the latest debug APK:

1. Open the [Actions page](https://github.com/khalilxmodz-stack/Editor-Atari-2600-Assembly/actions).
2. Select a successful workflow run.
3. Download the `KIX-Atari-Studio-debug` artifact.

## Third-party licenses

This project includes DASM and Stella components. Both are GPL-2.0 projects; their license texts are available in `third_party/licenses/`.

## Developer

**Main developer:** Khalil Xmodz  
**GitHub:** [@khalilxmodz-stack](https://github.com/khalilxmodz-stack)

---

<p align="center">
  <strong>KIX Atari Studio — Bring Atari 2600 Assembly development to Android.</strong>
</p>
