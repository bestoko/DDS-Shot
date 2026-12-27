**中文** | [English](README_EN.md)

# DDS Shot

在 **ANBERNIC RG DDS** 上，短按 AI 键截图，长按 2 秒保存刚刚发生的 30 秒。支持 Shizuku 普通 Shell 模式，无需 Root、KeyPatch 或 LSPosed。首次使用需授权并开启快捷操作和即时回录。

[下载普通版签名 APK](https://github.com/bestoko/DDS-Shot/releases/latest) · [安装与使用](#安装与使用) · [画质实测](tests/grid/README.md)

> [!TIP]
> **切换到 [DDS Shot Enhanced 增强版](https://github.com/bestoko/DDS-Shot/tree/codex/dds-shot-enhanced) 需要 KernelSU。** 增强版可在截图时保持模拟器焦点，减少 Eden Duo 等模拟器因失焦而暂停的情况，还支持自动识别常见模拟器的回录白名单。
>
> 尚未安装 KernelSU？请先查看 [RG-DDS-Root 教程](https://github.com/bestoko/RG-DDS-Root)。如果打算继续使用 Shizuku，按本页说明安装普通版即可。
>
> 切换前请关闭普通版的 AI 键快捷操作和即时回录，再[下载同一版本的增强版 APK 和模块 ZIP](https://github.com/bestoko/DDS-Shot/releases/tag/enhanced-v2.1.1)。安装 APK 后，在 KernelSU 中安装 ZIP 并重启掌机。打开增强版，确认状态显示 **KSU**，再开启快捷操作。

> [!IMPORTANT]
> 即时回录默认关闭。开启后，即使离开游戏，缓存也会继续记录所选屏幕和允许采集的媒体声音。分享前请检查两屏内容，用完可在「录屏」关闭回录。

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
- ✅ 截图与回录均在本地处理，无需全盘存储权限。仅手动检查更新或下载时连接 GitHub。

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

## 安装与使用

1. 安装签名 APK，旧版用户可直接覆盖。点 **DDS Shot** 授予 Shizuku 权限并截图。无线调试用户重启掌机后需要重新启动 Shizuku。
2. 打开 ANBERNIC 自带的 **掌机设置**，进入 **输入 → 自定义按键 → AI键（短按）**，选择 **DDS Shot**。返回后，确认这一行右侧显示 **DDS Shot**，如下图所示。

   ![RG DDS 上屏实拍，掌机设置的输入页中，AI键（短按）已映射到 DDS Shot](docs/demo/ai-key-zh.png)

3. 打开 **DDS Shot设置 → 全局设置**，开启 **AI 键快捷操作**，按提示允许通知。保留原厂 F12 键值，避免其他工具同时接管长按。原厂启动应用的动作可能让游戏短暂失去焦点。
4. 如需保存最近 30 秒，在 **录屏** 页开启 **即时回录**。回录默认关闭，开启后持续缓存所选屏幕，包括游戏外的内容。锁屏时暂停，用完可在此关闭。
5. 默认短按截图，按满 2 秒保存回放。两项动作均可改为截图、保存回放或无操作。在「全局设置」滚动选择 1 至 5 秒，默认 2 秒。旧版半秒设置升级后取最近整数，最低 1 秒。也可以直接点录屏页的「保存回放」。
6. 截图默认保存两张原图和冰川白合成图至 `Pictures/DDSShot`。可关闭提示音。视频保存在 `Movies/DDSShot`，H.264 视频和 AAC 双声道游戏内声，目标 30 fps。默认仅上屏，可选仅下屏、上下屏分别保存或上下拼接。拼接可选三款外壳，颜色独立设置。

右上角 English / 中文 按钮可切换语言。修改后自动保存。「全局设置 → 恢复默认设置」会关闭回录及快捷操作、清空未保存的缓存并恢复系统语言，已保存文件不受影响。

在「录屏 → 画质优化」选择预处理方式。默认「自适应」检测水平和垂直方向的重复纹理，减轻彩纹与扫描线干扰。「增强」还检查斜向纹理，适合点阵和强扫描线，GPU 开销最高，可能柔化细节。「原始画面」跳过预处理，适合不使用滤镜或性能紧张的游戏。三档均使用 H.264 有损编码，截图和外壳不参与滤波。切换档位会重置回录缓存。详见[真机测试](tests/grid/README.md)。

录屏页可分别关闭游戏和媒体声音、回放保存成功提示音。只捕获允许录制的播放内容，不使用麦克风。声音采集不可用时仍保存无声视频。按满阈值时提示正在生成，写入完成后提示保存结果。双屏分开时两份 MP4 都有相同的音轨。验证完整有声视频可用 python tests/verify_video.py --audio --full 文件名.mp4。

回录只在缓存就绪后可用，未满 30 秒时保存已有内容。为保证首帧可解码，完整回放可能多出约 1 秒。切换录屏布局、锁屏、重启服务都会清空缓存。使用前请确认屏幕没有敏感内容。

### 截图文件

| 模式 | 保存内容 |
| --- | --- |
| 仅主屏或仅副屏 | 一张原图，文件名以 `_top.png` 或 `_bottom.png` 结尾 |
| 上下双屏 | 两张原图 |
| 上下双屏 + 带壳 | 两张原图和一张以配色命名的合成图 |

## 工作原理

AI 键优先复用 Shizuku 服务并发获取两屏画面，兼容路径使用 screencap。两屏可能相差几帧。PNG 无损编码与写入并行执行。按下时取消 DDS Shot 的保存提示，有提示时会等待退出动画结束。

在全局设置右侧的「关于」页可查询 GitHub 最新正式版。确认下载后应用校验 APK 包名、版本和签名，再交给系统安装程序确认。

## 排障

检查更新超时或被 GitHub 限流时，请稍后重试。也可从 [Releases](https://github.com/bestoko/DDS-Shot/releases) 手动下载安装。仅在使用应用内安装时按系统提示允许此来源安装。

| 现象 | 处理方法 |
| --- | --- |
| 重启后无法截图 | 检查 Shizuku 服务及「已授权应用」中的 DDS Shot |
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
