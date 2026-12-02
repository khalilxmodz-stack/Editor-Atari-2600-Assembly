# KIX Atari Studio

Android-first Atari 2600 6502 Assembly IDE.

## Implemented
- Native Android landscape source editor.
- DASM 2.20.11 upstream C sources compiled for Android ARMv7 and ARM64 with the Android NDK.
- BUILD ROM invokes DASM through JNI and writes a real Atari 2600 binary ROM and listing to the app's private files directory.
- Build failures are displayed in the console.

## In progress
- Stella/Libretro core integration and a real framebuffer/audio frontend.
- ROM import/export, joystick mapping, pause/reset and project management.

## Build
Pushes to `main` and manual workflow dispatch build a debug APK through GitHub Actions. The artifact is named `KIX-Atari-Studio-debug`.

DASM is GPL-2.0. The build fetches upstream DASM at pinned commit `45fa6482594af347152a97d684fd01bc0060bf1a`.
