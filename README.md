# KIX Atari Studio

<p align="center">
  <img src="icon.png" alt="KIX Atari Studio app icon" width="160">
</p>

<h1 align="center">KIX Atari Studio</h1>

<p align="center">
  <strong>Atari 2600 · 6502 Assembly IDE for Android</strong><br>
  Write 6502 Assembly and build Atari 2600 cartridge ROM files directly on Android.
</p>

<p align="center">
  <img src="preview.png" alt="KIX Atari Studio preview" width="820">
</p>

<p align="center">
  <em>Develop • Learn • Play</em>
</p>

## About

**KIX Atari Studio** is an Android-first development environment for creating homebrew software and learning low-level programming for the Atari 2600. It combines a Kotlin-based code editor with the real DASM assembler through a native Android interface.

The goal is to make classic 6502/6507-era Atari development accessible from an Android device.

## Features

- **6502 Assembly editor** — write and edit Atari Assembly source code directly in the app.
- **DASM assembler** — uses the real DASM assembler, compiled from its C sources for Android.
- **Build workflow** — assemble source code into an Atari 2600 cartridge ROM using DASM.
- **ROM export** — save the generated `.bin` ROM to a location selected through Android's file picker.
- **Build diagnostics** — display DASM errors and the assembler listing in the build console.
- **Atari hardware definitions** — includes TIA and RIOT register definitions in `vcs.h`.
- **ARM support** — native libraries are built for `armeabi-v7a` and `arm64-v8a`.

## Technology

| Component | Implementation |
|---|---|
| Android application | Kotlin |
| Native integration | JNI + Android NDK |
| Assembler | DASM |
| ROM output | Raw Atari 2600 cartridge binary (`.bin`) |
| Supported Android ABIs | ARMv7 and ARM64 |

## How it works

1. Write your Atari 2600 Assembly source in the editor.
2. Press **BUILD**.
3. The app calls DASM through JNI to assemble the source.
4. DASM produces a cartridge ROM binary and listing in the app's private storage.
5. When the build succeeds, choose **EXPORT ROM** and select where to save the `.bin` file.
6. Open the exported ROM in an Atari 2600 emulator such as Stella, or use compatible Atari 2600 hardware.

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

- Importing existing ROM files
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
