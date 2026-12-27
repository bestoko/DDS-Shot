[中文](README.md) | **English**

# DDS Shot Enhanced

Enhanced RG DDS build with its own package `io.github.bestoko.ddsshot.enhanced`. It adds a KernelSU service, focus protection and replay options. The regular Shizuku edition is on [main](https://github.com/bestoko/DDS-Shot/tree/main). The SeedlessDS examples below come from the regular edition.

## Setup

[Download the Enhanced 2.1.1 APK and KernelSU module](https://github.com/bestoko/DDS-Shot/releases/tag/enhanced-v2.1.1). When upgrading from a development build, update both files and reboot.

1. Turn off shortcuts and replay in the regular edition. Both apps can coexist, but only one should listen to the key.
2. Install the signed Enhanced APK and matching ZIP in KernelSU, then reboot. Every APK needs a new ZIP containing its SHA-256. Only use trusted builds because the paired code runs as root.
3. Open Enhanced settings, allow notifications and enable shortcuts. Check for KSU in the status label. Shizuku is available as a fallback. Mainline updates are disabled.
4. In handheld settings under Control → Custom Key, bind the AI key tap to DDS Shot Enhanced, then toggle shortcuts off and on. Keep the F12 mapping. An existing DDS Shot assignment also works.
5. Tap to capture or hold for two seconds to save a replay. Enable replay in Video first. Photos go to Pictures/DDSShot and videos to Movies/DDSShot.

### Keep the game focused

The stock launcher can pause Eden Duo. When the key is assigned to either edition, focus protection temporarily switches KEY_AI_MODEL from 2 to 1 and handles gamepad events directly. Turning off shortcuts restores the mapping. Reassign it manually if needed after a crash. To switch back, disable Enhanced shortcuts and replay, remove the module and reboot.

- Instant capture fires on key down when Tap is Screenshot and Hold is Off. Otherwise a tap fires on release.
- Success toasts are off by default to avoid delaying the next capture. Sound is independent.
- Direct encoding supports raw single and separate outputs. Idle frame reduction skips redundant submissions. Deferred framing saves a smaller buffer and re-encodes on export, adding time and possible quality loss.
- Under Video, enable filtering and open **Choose replay apps**. Search by name or package, tap apps and save. Common emulators including Debug, Dev and store builds are selected by default. You can deselect each build independently. Existing manual lists are retained until you tap **Reset** and save. The foreground check runs about every 1.5 seconds. Leaving a selected game clears the buffer. Transitions may include other apps.

### Build and verification

After signing, run `python enhanced/package.py path/to/Enhanced.apk` to create the matching ZIP beside the APK. Primary user only. The script was started manually on an Android 16 RG DDS. Boot loading and other firmware remain untested.

With Eden Duo running in a safe scene, dual capture and focus protection enabled, use root-authorized ADB and run `python tests/eden_focus.py`. It injects five F12 taps into the verified gamepad and saves screenshots. All five succeeded without an emulator pause event. Pixel acquisition took 78, 16, 19, 18 and 20 ms with replay off. A silent 30.07-second deferred export took about 12 seconds. Battery life has not been measured.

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
- ✅ Capture and replay work locally without broad storage permissions.

## On-device screenshots

These images were captured on an RG DDS. Select any image to view the full 2048 × 2160 PNG.

| Glacier White | Phantom Blue | Basalt Black |
| :---: | :---: | :---: |
| [![RG DDS · Glacier White](docs/screenshots/white.png)](docs/screenshots/white.png) | [![RG DDS · Phantom Blue](docs/screenshots/blue.png)](docs/screenshots/blue.png) | [![RG DDS · Basalt Black](docs/screenshots/black.png)](docs/screenshots/black.png) |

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
