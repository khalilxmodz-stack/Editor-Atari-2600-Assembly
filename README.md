# KIX Atari Studio

Android-first 6502 Assembly editor for Atari 2600 development.

## Current prototype
- Native landscape Android editor.
- Atari 2600 / 6502 starter source template.
- Basic source checks and build console.
- GitHub Actions debug APK workflow.

## Roadmap
1. Integrate DASM and generate valid Atari 2600 ROM files.
2. Integrate a compatible Stella/Libretro Atari 2600 emulator core.
3. Add real video/audio emulation, joystick input, pause/reset and ROM loading.
4. Add syntax highlighting, autocomplete and project/file management.

**Status:** This is the initial editor foundation. RUN / CHECK currently performs basic source checks only; it does not yet assemble a ROM or emulate Atari hardware.

## Build
Pushes to `main` and manual workflow dispatch build a debug APK. The APK is uploaded as the `KIX-Atari-Studio-debug` artifact.
