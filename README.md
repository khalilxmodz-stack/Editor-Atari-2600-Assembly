# KIX Atari Studio

An Android-first Atari 2600 6502 Assembly IDE.

## Integrated engines

- **DASM assembler:** upstream DASM C sources are compiled with the Android NDK for `armeabi-v7a` and `arm64-v8a`. The Kotlin editor calls DASM through JNI. `BUILD + RUN` writes a real ROM binary and listing to the app's private storage.
- **Stella 2014 / Libretro:** the Stella core is cross-compiled for both Android ABIs and loaded by a small Libretro frontend through JNI.
- **Video:** the frontend accepts the Stella 0RGB1555, RGB565 and XRGB8888 pixel formats and displays frames in the app.
- **Audio:** Libretro PCM samples are streamed to Android `AudioTrack`.
- **Controls:** on-screen left/right/up/down and fire controls are forwarded to the Libretro joypad API.
- **Atari register map:** `app/src/main/assets/includes/vcs.h` contains KIX's TIA and RIOT register definitions for Assembly source files.

## CI verification

The GitHub Actions workflow does more than compile the APK:

1. Builds Stella for ARMv7 and ARM64.
2. Builds DASM and assembles `examples/hello-atari.asm`.
3. Verifies that the resulting cartridge is exactly 4096 bytes.
4. Loads that ROM into the Stella Libretro core on the CI host and verifies that video frames and audio samples are produced.
5. Builds the Android debug APK and uploads it as `KIX-Atari-Studio-debug`.

The latest successful build and APK artifact are available in [GitHub Actions](https://github.com/khalilxmodz-stack/Editor-Atari-2600-Assembly/actions).

## Current limitations

- The ROM has been executed in the Stella core in CI, and the Android APK builds for both ABIs. The APK still needs installation and hands-on testing on a physical Android device to validate device-specific rendering, sound and touch behavior.
- ROM file import/export, project management, save states, pause and configurable controls are not implemented yet.

## Build

Pushes to `main` and manual workflow dispatch run the Android build. Download the `KIX-Atari-Studio-debug` artifact from the successful workflow run.

## Licenses

DASM and Stella are GPL-2.0 projects. Their license texts are included in `third_party/licenses/`.
