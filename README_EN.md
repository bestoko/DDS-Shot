[中文](README.md) | **English**

# DDS Shot

Tap the AI key on your **ANBERNIC RG DDS** for a screenshot. Hold it for two seconds to save the last 30 seconds. Standard Shizuku shell privileges are enough. Enable shortcuts and instant replay after granting access. No root, KeyPatch or LSPosed required.

[Download the signed APK (standard edition)](https://github.com/bestoko/DDS-Shot/releases/latest) · [Setup](#setup) · [Quality tests in Chinese](tests/grid/README.md)

> [!TIP]
> **[DDS Shot Enhanced](https://github.com/bestoko/DDS-Shot/blob/codex/dds-shot-enhanced/README_EN.md) requires KernelSU for its enhanced features.** It keeps emulators such as Eden Duo in focus during screenshots to prevent pauses. Its replay allowlist also recognizes common emulators automatically.
>
> See the [RG-DDS-Root guide](https://github.com/bestoko/RG-DDS-Root) to set up KernelSU. To keep using Shizuku, follow the standard edition instructions on this page.
>
> Before switching, turn off AI key shortcuts and instant replay in the standard edition. [Download the Enhanced APK and module ZIP from the same release](https://github.com/bestoko/DDS-Shot/releases/tag/enhanced-v2.1.1). Install the APK, install the ZIP through KernelSU, then reboot the handheld. Open Enhanced and check that it shows **KSU** before enabling shortcuts.

> [!IMPORTANT]
> Instant replay is off by default. While enabled, it also buffers the selected screens and supported media audio outside games. Review both screens before sharing and turn replay off in **Video** when finished.

## SeedlessDS on the RG DDS

Both examples come from the same walk through town. The screenshot uses the white shell. The animated preview shows a short excerpt of the stacked replay without a shell.

| Screenshot · White shell | Replay · Stacked screens |
| :---: | :---: |
| [![Dual-screen gameplay in the white shell](docs/demo/seedless-white.png)](docs/demo/seedless-white.png) | [![Walking through town with both screens visible](docs/demo/seedless-replay.gif)](https://github.com/bestoko/DDS-Shot/releases/download/v2.0.4/SeedlessDS-dual.mp4) |
| [Full PNG · 2048 × 2160](docs/demo/seedless-white.png) | [Full replay with audio · 1200 × 1440](https://github.com/bestoko/DDS-Shot/releases/download/v2.0.4/SeedlessDS-dual.mp4) |

- **Screenshot** — Select **Both**, enable **Also save a framed dual-screen image** and choose **White**. By default, tapping the AI key saves both originals and the composite.
- **Replay** — In **Video**, enable instant replay, select **Stacked** and turn off the shell. Wait for 30 seconds of gameplay, then save. The default is a two-second hold. If that opens the stock menu, assign **Save replay** to **Tap** under **Global**, as we did for this recording.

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
2. Open ANBERNIC’s built-in handheld settings app. Go to **Control → Custom Key → AI Key** and select **DDS Shot**. On this firmware, **AI Key** is the short-press binding. Go back and check that **DDS Shot** appears on the right, as shown below.

   ![RG DDS upper screen showing AI Key mapped to DDS Shot under Control and Custom Key](docs/demo/ai-key-en.png)

3. Open **DDS Shot settings → Global**, enable **AI key shortcuts** and allow notifications when prompted. Keep the stock F12 key code and avoid competing long-press actions. Launching the app through the stock binding can briefly interrupt game focus.
4. To save the last 30 seconds, enable **Instant replay** under **Video**. Replay is off by default. It buffers the selected screens even outside games and pauses on lock. Turn it off here when finished.
5. Tap for a screenshot or hold for 2 seconds to save a replay. Each gesture can capture, save a replay or do nothing. Use the wheel in Global to select 1 to 5 whole seconds. Older fractional values are rounded to the nearest second, with a minimum of 1. The Video tab also has a manual save button.
6. PNG files go to `Pictures/DDSShot`. H.264 videos with AAC stereo playback audio target 30 fps in `Movies/DDSShot`. Choose upper (default), lower, separate files or stacked video. Stacked video supports three shell colors independent of screenshot settings.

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
