[中文](README.md) | **English**

# DDS Shot

Tap the AI key on your **ANBERNIC RG DDS** for a screenshot. Hold it for two seconds to save the last 30 seconds. Standard Shizuku shell privileges are enough. Enable shortcuts and instant replay after granting access. No root, KeyPatch or LSPosed required.

[Download the signed APK](https://github.com/bestoko/DDS-Shot/releases/latest) · [Setup](#setup) · [Quality tests in Chinese](tests/grid/README.md)

> [!IMPORTANT]
> Instant replay is off by default. While enabled, it also buffers the selected screens and supported media audio outside games. Review both screens before sharing and turn replay off in **Video** when finished.

## On-device walkthroughs

### Screenshot · Capture the upper display only

Choose **Screenshot → Upper**, open **About** and tap the AI key. DDS Shot saves [one native 1200 × 720 PNG](docs/demo/en-upper.png). The lower screen stays out of the image.

![Selecting Upper, opening About and saving one screenshot on the RG DDS](docs/demo/en-shot.gif)

### Replay · Save without a key binding

With instant replay enabled, choose **Video → Upper**. Once the buffer reaches **30 / 30 s**, scroll down and tap **Save replay**. The confirmation shows where to find the MP4.

![Saving an upper-screen replay from the Video tab on the RG DDS](docs/demo/en-video.gif)

[Download the actual upper-screen replay (MP4, 1200 × 720, 31 seconds)](https://github.com/bestoko/DDS-Shot/releases/download/v2.0.4/demo-en_top.mp4)

The GIFs show the upper display during setup and capture. A test tool sent the AI key’s F12 event for the screenshot. The MP4 comes from DDS Shot’s rolling buffer. Audio was removed for publication without re-encoding the video.

## Features

- ✅ Replay up to the last 30 seconds on either screen, separately or stacked, with optional playback audio
- ✅ Assign tap and hold actions, select a 1–5 second threshold and customize shells and chimes independently
- ✅ Capture the upper screen, lower screen or both
- ✅ Keep native resolution and optionally save a separate 2048 × 2160 PNG with a transparent background
- ✅ Choose White, Black or Blue. All frames retain the symbol on the gray button above and left of ABXY
- ✅ Automatic display detection, persistent settings, Simplified Chinese and English
- ✅ Capture and replay work locally without broad storage permissions. Only manual update checks and downloads contact GitHub.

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

## Setup

1. Install the signed APK over the previous release. Tap **DDS Shot** to grant Shizuku access and capture a screenshot. Restart Shizuku after reboot if using wireless debugging.
2. In **DDS Shot settings → Video**, enable instant replay and allow notifications. Replay is opt-in and continuously buffers visible content, including other apps. It pauses on lock. Turn it off when finished.
3. Enable AI key shortcuts under **Global**. Retain F12. The stock launch binding to DDS Shot also works but can briefly interrupt game focus. Avoid competing long-press assignments.
4. Tap for a screenshot or hold for 2 seconds to save a replay. Each gesture can capture, save a replay or do nothing. Use the wheel in Global to select 1 to 5 whole seconds. Older fractional values are rounded to the nearest second, with a minimum of 1. The Video tab also has a manual save button.
5. PNG files go to `Pictures/DDSShot`. H.264 videos with AAC stereo playback audio target 30 fps in `Movies/DDSShot`. Choose upper (default), lower, separate files or stacked video. Stacked video supports three shell colors independent of screenshot settings.

Switch between English and 中文 in the header. Settings are saved automatically. Global → Restore defaults disables replay and shortcuts, discards unsaved footage and follows the system language. Existing files are kept.

In Video → Quality, Adaptive (default) checks both axes for repeating grids and reduces color bands and scanline artifacts. Enhanced adds diagonal detection for dot masks and pronounced scanlines at higher GPU cost and may soften fine detail. Original skips filtering for clean sources or limited GPU headroom. All modes use lossy H.264. Screenshots and shell artwork are unaffected. Changing quality resets the replay buffer. See [device tests](tests/grid/README.md).

Playback capture and the save chime can be toggled separately. Supported media and games are captured without microphone input. If playback capture is unavailable the clip is saved silently. Both separate files include the same audio.

A partial buffer saves only available footage. Keyframe alignment can add about one second to a full clip. Changing the layout, locking the screen or restarting the service resets the buffer.

### Screenshot files

| Mode | Output |
| --- | --- |
| Upper or Lower | One original ending in `_top.png` or `_bottom.png` |
| Both | Two originals |
| Both with frame | Two originals and a composite named after the frame color |

## How it works

AI shortcuts reuse the Shizuku service for concurrent screen capture with a screencap fallback. Screens may differ by a few frames. Lossless PNG encoding and saving run in parallel. Key down dismisses DDS Shot feedback and capture waits for any exit animation.

Use About next to Global to check the latest stable GitHub release. After download confirmation, DDS Shot validates package identity, version and signing certificates before opening the system installer.

## Troubleshooting

If GitHub times out or rate-limits an update check, retry later or download from [Releases](https://github.com/bestoko/DDS-Shot/releases). Permission to install from this source is only needed for in-app installation.

| Symptom | What to check |
| --- | --- |
| Capture stops working after a reboot | Check the Shizuku service and confirm DDS Shot is authorized |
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
| `ShotSettings.java` | Material 3 settings |
| `MirrorService.java` | Shizuku mirroring and F12 input |
| `Replay.java` | EGL, AVC buffer and MP4 export |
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
