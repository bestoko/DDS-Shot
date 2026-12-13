[中文](README.md) | **English**

# DDS-Shot

A dual-screen screenshot tool for the **ANBERNIC RG DDS**. Tap DDS-Shot to save both original screens and a composite with a console frame.

> [!IMPORTANT]
> Capture requires [Shizuku](https://shizuku.rikka.app/) authorization. Files go into the shared Pictures folder. Check both screens for private information before sharing.

## Features

- ✅ Capture the upper screen, lower screen or both
- ✅ Keep native resolution and optionally save a separate 2048 × 2160 PNG with a transparent background
- ✅ Choose White, Black or Blue. All frames retain the symbol on the gray button above and left of ABXY
- ✅ Automatic display detection, persistent settings, Simplified Chinese and English
- ✅ Local processing without network access or broad storage permissions

## On-device screenshots

These images were captured on an RG DDS. Select any image to view the full 2048 × 2160 PNG.

| Glacier White | Phantom Blue | Basalt Black |
| :---: | :---: | :---: |
| [![RG DDS · Glacier White](docs/screenshots/white.png)](docs/screenshots/white.png) | [![RG DDS · Phantom Blue](docs/screenshots/blue.png)](docs/screenshots/blue.png) | [![RG DDS · Basalt Black](docs/screenshots/black.png)](docs/screenshots/black.png) |

## Compatibility

| Item | Support |
| --- | --- |
| Tested | ANBERNIC RG DDS running Android 16 with Shizuku-DDS |
| Minimum | Android 11 (API 30). Other firmware versions and stock Shizuku remain untested |
| Upper / lower display | 1200 × 720 / 960 × 720 in landscape |
| Package | `io.github.bestoko.ddsshot` |

## Prerequisites

1. Install and [start Shizuku](https://shizuku.rikka.app/guide/setup/). Check that the service is running.
2. Wake the displays you want to capture and keep them in landscape.

## Installation

1. Download and install `DDS-Shot-v1.3.apk` from [Releases](https://github.com/bestoko/DDS-Shot/releases/latest).
2. Tap **DDS-Shot** and grant access in Shizuku. The first capture starts automatically.

## Usage

- **DDS-Shot** moves to the background and waits about half a second before capture. Wait for the save confirmation.
- **Background capture on RG DDS** Enable the AI button switch in Shot settings and keep Shizuku running. Disable the system app launch while retaining F12. On the tested firmware with KEY_AI_REMAP unset, record the previous value before using `adb shell settings put system KEY_AI_MODEL 1`. Other firmware may differ. The foreground service listens for short presses, skips locked screens and restarts after boot.
- **Capture feedback** A short chime plays after all files are saved. It follows media volume and is enabled by default. Turn it off in Shot settings. The success toast is always requested. Allow notifications on Android 13 or later so the system can display it in the background.
- **Restore launcher mode** Turn off background capture and assign the short press to DDS-Shot under Settings → Input → Custom buttons. Launching an activity can pause emulation.
- Open **Shot settings** from the launcher or long-press the capture icon. The defaults are Both, framed output enabled and White.
- Open your gallery or `Pictures/DDSShot/`. Files from one capture share a timestamp.

| Mode | Output |
| --- | --- |
| Upper or Lower | One original ending in `_top.png` or `_bottom.png` |
| Both | Two originals |
| Both with frame | Two originals and a composite named after the frame color |

## How it works

A Shizuku UserService matches physical display IDs by resolution using `dumpsys display` and runs `screencap -p -d` for each screen. Captures run concurrently and can differ by a few frames. The app reads PNG data through pipes, composites in sRGB and saves through MediaStore.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Capture stops working after a reboot | Check the Shizuku service and confirm DDS-Shot is authorized |
| Only two files appear | Select Both, enable the frame and wait for the composite to finish |
| Capture fails | Check screen power, landscape orientation and free storage. Include your firmware version and mode in reports |
| Black areas | Test on the home screen. Android may block capture of protected content |

## Source layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/io/github/bestoko/ddsshot/Main.java` | Launcher, settings, composition and storage |
| `app/src/main/java/io/github/bestoko/ddsshot/AiKeyService.java` | AI key listener and restart handling |
| `app/src/main/res/raw/capture_ok.wav` | Original capture confirmation chime |
| `app/src/main/java/io/github/bestoko/ddsshot/CaptureService.java` | Display detection and capture |
| `app/src/main/aidl/` | Shizuku service interface |
| `app/src/main/assets/` | Frame and button artwork |
| `tests/verify.py` | Screen pixel and button detail checks for all three frames |

Use JDK 21, Android SDK 36 and Build Tools 35.0.0. Run `./gradlew assembleDebug` from the project root or `.\gradlew.bat assembleDebug` on Windows. Find the debug APK in `app/build/outputs/apk/debug/`. Sign your own release builds separately.

To test composition, capture all three colors and copy the results and originals into one folder. Install Pillow and run `python tests/verify.py <folder>`.

## Acknowledgments

- [Shizuku](https://github.com/RikkaApps/Shizuku) and [Shizuku API](https://github.com/RikkaApps/Shizuku-API) provide authorization and service APIs.
- [DualCap](https://github.com/Maditer/DualCap) and the [dual-screen wallpaper tool](https://sf1110074.github.io/dual-screen-wallpaper/) inspired the design.

## License

The code is licensed under [MIT](LICENSE). The frames use enhanced and recolored RG DDS product artwork. The button comes from a product image detail. Product images, trademarks and logos belong to their respective owners and are excluded from the code license. This project is independent of ANBERNIC.
