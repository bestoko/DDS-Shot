**中文** | [English](README_EN.md)

# DDS-Shot

为 **ANBERNIC RG DDS** 设计的双屏截图工具。点一下「DDS 截图」，就能保存上下屏原图和一张带掌机外壳的合成图。

> [!IMPORTANT]
> 截图需要 [Shizuku](https://shizuku.rikka.app/zh-hans/) 授权。截图保存在本机公共图片目录，分享前请检查两块屏幕有没有私人信息。

## 功能

- ✅ 单独截主屏、副屏，或同时截取上下两屏
- ✅ 保留原始分辨率，带壳图额外保存为 2048 × 2160 透明背景 PNG
- ✅ 可选冰川白、玄武黑、幻影蓝，三种外壳都保留了 ABXY 左上方灰色键的图案
- ✅ 自动识别双屏，自动保存设置，支持简体中文和英文
- ✅ 本地合成，无需联网或申请全盘存储权限

## 实机截图

以下三张图均由 RG DDS 实机生成。点击图片可查看 2048 × 2160 原图。

| 冰川白 | 幻影蓝 | 玄武黑 |
| :---: | :---: | :---: |
| [![RG DDS · 冰川白](docs/screenshots/white.png)](docs/screenshots/white.png) | [![RG DDS · 幻影蓝](docs/screenshots/blue.png)](docs/screenshots/blue.png) | [![RG DDS · 玄武黑](docs/screenshots/black.png)](docs/screenshots/black.png) |

## 兼容性

| 项目 | 支持情况 |
| --- | --- |
| 实测设备 | ANBERNIC RG DDS，Android 16，Shizuku-DDS |
| 最低系统 | Android 11（API 30），其他固件和标准版 Shizuku 尚未实测 |
| 主屏 / 副屏 | 1200 × 720 / 960 × 720，横屏 |
| 包名 | `io.github.bestoko.ddsshot` |

## 前置条件

1. 安装并启动 [Shizuku](https://shizuku.rikka.app/zh-hans/guide/setup/)，确认服务正在运行。
2. 点亮要截取的屏幕，并保持横屏。

## 安装

1. 从 [Releases](https://github.com/bestoko/DDS-Shot/releases/latest) 下载并安装 `DDS-Shot-v1.3.apk`。
2. 点「DDS 截图」，在 Shizuku 弹窗中授权。授权后会自动拍摄一次。

## 用法

- **DDS 截图** 直接拍摄。应用退到后台约半秒后开始截图，等待保存完成提示。
- **AI 键后台截图（RG DDS）** 在「截图设置」里开启同名开关。保持 Shizuku 运行，系统短按 AI 键应保留 F12 并关闭启动应用。当前测试固件可用 `adb shell settings put system KEY_AI_MODEL 1`（KEY_AI_REMAP 未配置）。先记录原值，其他固件的选项可能不同。短按会按当前配置保存图片，无需切出游戏。锁屏时不处理。后台监听使用 Android 前台服务，重启后自动恢复。
- **截图反馈** 所有图片保存成功后显示提示并播放一声短音。提示音默认开启，可在「截图设置」关闭，音量跟随媒体音量。成功提示没有关闭开关。Android 13 及以上请允许通知，否则系统可能拦截后台 Toast。
- **恢复原来的启动方式** 关闭后台截图开关，在「设置 → 输入 → 自定义按键」把 AI 键短按重新绑定为「DDS 截图」。启动应用可能暂停模拟器。
- **截图设置** 可从应用列表或长按截图图标进入。默认选中上下双屏、带壳和冰川白。
- 在相册或 `Pictures/DDSShot/` 查看结果。同一组文件共用时间戳。

| 模式 | 保存内容 |
| --- | --- |
| 仅主屏或仅副屏 | 一张原图，文件名以 `_top.png` 或 `_bottom.png` 结尾 |
| 上下双屏 | 两张原图 |
| 上下双屏 + 带壳 | 两张原图和一张以配色命名的合成图 |

## 工作原理

Shizuku UserService 通过 `dumpsys display` 按分辨率查找物理屏幕 ID，再分别调用 `screencap -p -d`。两路截图并发执行，画面可能相差几帧。应用通过管道读取 PNG，在本地以 sRGB 合成，再写入 MediaStore。

## 排障

| 现象 | 处理方法 |
| --- | --- |
| 重启后无法截图 | 检查 Shizuku 服务及「已授权应用」中的 DDS 截图 |
| 只有两张原图 | 确认选择上下双屏并打开带壳选项，等待合成完成 |
| 提示截图失败 | 确认两屏已亮、保持横屏且存储空间足够。反馈问题时请附固件版本和截图模式 |
| 部分画面全黑 | 先在桌面测试。受系统保护的画面可能无法截取 |

## 源码结构

| 路径 | 用途 |
| --- | --- |
| `app/src/main/java/io/github/bestoko/ddsshot/Main.java` | 截图入口、设置、合成与保存 |
| `app/src/main/java/io/github/bestoko/ddsshot/AiKeyService.java` | AI 键后台监听及重启恢复 |
| `app/src/main/res/raw/capture_ok.wav` | 原创截图成功提示音 |
| `app/src/main/java/io/github/bestoko/ddsshot/CaptureService.java` | 屏幕识别与截图 |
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
