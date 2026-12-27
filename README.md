**中文** | [English](README_EN.md)

# DDS Shot Enhanced 增强模块

RG DDS 增强版，独立包名 `io.github.bestoko.ddsshot.enhanced`。保留普通版的双屏截图和即时回录，新增 KernelSU 服务、游戏焦点保护和录屏节能选项。普通版见 [main](https://github.com/bestoko/DDS-Shot/tree/main)。以下 SeedlessDS 演示来自普通版。

## 安装与使用

[下载增强版 2.1.1 的 APK 和 KernelSU 模块](https://github.com/bestoko/DDS-Shot/releases/tag/enhanced-v2.1.1)。从开发版升级时，请同时更新这两个文件并重启掌机。

1. 先关闭普通版的 AI 键快捷操作和回录。两个应用可同时安装，请只让一个应用监听按键。
2. 安装已签名的增强版 APK，在 KernelSU 中安装与它配套的 ZIP 并重启。ZIP 内记录了 APK 的 SHA-256，每次更换 APK 都要重新配对。仅安装自己信任的构建，配对代码会以 root 权限运行。
3. 打开增强版设置，允许通知，开启 AI 键快捷操作。确认状态栏显示 KSU。没有增强服务时可授权 Shizuku 作为备用。此分支不自动安装主线更新。
4. 在掌机设置的「输入 → 自定义按键」里将 AI 键短按绑定 DDS Shot Enhanced，随后关闭再开启快捷操作。保留手柄 F12 键值。已绑定普通版的用户可沿用原来的映射。
5. 默认短按截图，长按两秒保存回放。回录默认关闭，需要时在录屏页开启。图片和视频分别保存在 Pictures/DDSShot 和 Movies/DDSShot。

### 防止游戏暂停

原厂启动应用会使 Eden Duo 收到暂停事件。防失焦模式只在原厂动作绑定到 DDS Shot 或增强版时生效，监听期间把 KEY_AI_MODEL 从 2 临时改成 1，直接监听手柄事件。关闭快捷操作后恢复原动作。如果异常退出后按键没有恢复，请在掌机设置中重新指定按键。切回普通版前先关闭增强版快捷操作和回录，卸载模块并重启。

- 极速截图需要将短按设为截图、长按设为无操作。按下即触发。保留长按时，短按在松键时触发。
- 按键成功提示默认关闭，避免上次提示消失前阻塞连拍。声音可单独设置。
- 原始画面的单屏或双屏分开模式可选直通编码。无新帧时可降低提交频率。带壳双屏可选择保存时再合成，导出较慢且需要二次编码。
- 白名单默认关闭。开启后进入「录屏 → 选择回录应用」，按名称或包名搜索，点选应用后保存。常见模拟器及其 Debug、Dev、商店版等默认勾选，各版本可单独取消。已有手动名单会保留，点「恢复推荐」并保存即可切换到自动推荐。约每 1.5 秒检查前台，离开时停止并清空缓存。切换间隔可能录到其他应用，分享前请检查。

### 构建与验证

签名后运行 `python enhanced/package.py path/to/Enhanced.apk`，在 APK 旁生成同名 ZIP。仅限主用户。此次使用 Android 16 RG DDS 手动启动模块脚本验证，未验证重启加载或其他固件。

在 Eden Duo 正在运行的安全场景中，开启双屏截图和防失焦，使用已授权 root 的 ADB 运行 `python tests/eden_focus.py`。脚本向已核对的手柄设备注入五次 F12 短按并保存截图。实测五次均成功，未出现模拟器暂停事件。即时回录关闭时，取图耗时 78、16、19、18、20 毫秒。延迟加壳的 30.07 秒无声视频导出约 12 秒。未进行电池续航测试。

## SeedlessDS 实机演示

在 RG DDS 上运行 SeedlessDS，角色在城镇内走动。左侧是 DDS Shot 保存的冰川白合成图，右侧是同一场景下的无壳回放节选。

| 截图 · 冰川白 | 回放 · 双屏拼接 |
| :---: | :---: |
| [![带冰川白外壳的上下屏游戏截图](docs/demo/seedless-white.png)](docs/demo/seedless-white.png) | [![角色在城镇中走动的上下屏回放节选](docs/demo/seedless-replay.gif)](https://github.com/bestoko/DDS-Shot/releases/download/v2.0.4/SeedlessDS-dual.mp4) |
| [查看原图 · 2048 × 2160](docs/demo/seedless-white.png) | [下载完整有声回放 · 1200 × 1440](https://github.com/bestoko/DDS-Shot/releases/download/v2.0.4/SeedlessDS-dual.mp4) |

- **截图**　选择「上下双屏」，开启「额外保存带壳双屏图」，选择「冰川白」。默认短按 AI 键，保留两张原图和一张合成图。
- **回放**　在「录屏」开启即时回录，选择「双屏拼接」，关闭「带壳拼接」。等缓存满 30 秒后保存。默认长按 2 秒，若与原厂菜单冲突，可像本次演示一样在「全局设置」将短按改为「保存回放」。

## 功能

- ✅ 最近 30 秒回放，支持上屏、下屏、双屏分开和双屏拼接，可选游戏内声
- ✅ 自定义短按和长按，阈值 1–5 秒，截图与回放分别设置外壳和提示音
- ✅ 单独截主屏、副屏，或同时截取上下两屏
- ✅ 保留原始分辨率，带壳图额外保存为 2048 × 2160 透明背景 PNG
- ✅ 可选冰川白、玄武黑、幻影蓝，三种外壳都保留了 ABXY 左上方灰色键的图案
- ✅ 自动识别双屏，自动保存设置，支持简体中文和英文
- ✅ 截图与回录均在本地处理，无需全盘存储权限。

## 实机截图

以下三张图均由 RG DDS 实机生成。点击图片可查看 2048 × 2160 原图。

| 冰川白 | 幻影蓝 | 玄武黑 |
| :---: | :---: | :---: |
| [![RG DDS · 冰川白](docs/screenshots/white.png)](docs/screenshots/white.png) | [![RG DDS · 幻影蓝](docs/screenshots/blue.png)](docs/screenshots/blue.png) | [![RG DDS · 玄武黑](docs/screenshots/black.png)](docs/screenshots/black.png) |

## 源码结构

| 路径 | 用途 |
| --- | --- |
| `app/src/main/java/io/github/bestoko/ddsshot/Main.java` | 截图入口、设置、合成与保存 |
| `app/src/main/java/io/github/bestoko/ddsshot/AiKeyService.java` | AI 键后台监听及重启恢复 |
| `app/src/main/res/raw/capture_ok.wav` | 原创截图成功提示音 |
| `app/src/main/java/io/github/bestoko/ddsshot/CaptureService.java` | 屏幕识别与截图 |
| `ShotSettings.java` | Material 3 设置 |
| `MirrorService.java` | Shizuku 屏幕镜像与 F12 事件 |
| `Replay.java` | EGL 拼接、硬件编码、循环缓存与 MP4 导出 |
| `app/src/main/aidl/` | 应用与 Shizuku 服务的通信接口 |
| `app/src/main/assets/` | 外壳和按键素材 |
| `tests/verify.py` | 检查三种合成图的屏幕像素和按键细节 |

使用 JDK 21、Android SDK 36 和 Build Tools 35.0.0。在仓库根目录运行 `./gradlew assembleDebug`，Windows 使用 `.\gradlew.bat assembleDebug`。调试包位于 `app/build/outputs/apk/debug/`。自行构建的 Release 包需自行签名。

要验证合成效果，分别拍摄三种颜色，保留原图，将文件复制到电脑同一目录。安装 Pillow 后运行 `python tests/verify.py <截图目录>`。

## 致谢

- [Shizuku](https://github.com/RikkaApps/Shizuku) 和 [Shizuku API](https://github.com/RikkaApps/Shizuku-API) 提供授权和服务接口。
- [DualCap](https://github.com/Maditer/DualCap) 和 [双屏壁纸工具](https://sf1110074.github.io/dual-screen-wallpaper/) 提供设计参考。

## 许可证

代码采用 [MIT](LICENSE) 许可证。外壳基于 RG DDS 产品图增强和调色，按键取自产品图局部。产品图、商标及标识的权利归各自权利人所有，未纳入代码的 MIT 授权。本项目与 ANBERNIC 无隶属关系。
