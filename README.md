# Markdown Viewer

轻量级 Android Markdown 阅读器，Material 3 原生设计，纯 Compose 渲染，无 WebView。

[![Build](https://github.com/burgessjp/MarkDownViewer/actions/workflows/build.yml/badge.svg)](https://github.com/burgessjp/MarkDownViewer/actions/workflows/build.yml)
[![Release](https://github.com/burgessjp/MarkDownViewer/actions/workflows/release.yml/badge.svg)](https://github.com/burgessjp/MarkDownViewer/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.10-7F52FF.svg)](https://kotlinlang.org)
[![minSdk](https://img.shields.io/badge/minSDK-26%20(Android%208.0)-green.svg)](https://developer.android.com/about/versions/oreo)
[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg)](https://www.android.com)

## 下载

[![Release](https://img.shields.io/github/v/release/burgessjp/MarkDownViewer?label=最新版本)](https://github.com/burgessjp/MarkDownViewer/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/burgessjp/MarkDownViewer/total?label=APK%20下载量)](https://github.com/burgessjp/MarkDownViewer/releases/latest)

从 [Releases](https://github.com/burgessjp/MarkDownViewer/releases/latest) 页面下载最新 APK，或从 [Actions](https://github.com/burgessjp/MarkDownViewer/actions/workflows/build.yml) 获取最新 Debug 构建。

## 为什么用它

- **纯 Compose 原生渲染** — 不依赖 WebView，基于 multiplatform-markdown-renderer，渲染流畅、可定制。
- **Material 3 原生设计** — 浅色 / 深色 / 跟随系统，沉浸式阅读，状态栏图标随主题自动适配。
- **长文档友好** — >48K 字符文档节点级懒渲染，大文件滚动不卡。
- **离线优先** — 文档库本地索引、全文搜索（中文兼容）、阅读进度自动恢复。

## 截图

| 文档库 | 查看器 | 阅读主题（墨黑） | 设置 |
|:---:|:---:|:---:|:---:|
| ![文档库](docs/screenshots/01-library.png) | ![查看器](docs/screenshots/02-viewer.png) | ![阅读主题](docs/screenshots/03-reading-theme.png) | ![设置](docs/screenshots/05-settings.png) |

## 功能

- **Markdown 渲染** — 基于 multiplatform-markdown-renderer (MMR)，纯 Compose 原生渲染，支持表格、代码高亮、引用块等
- **长文档懒渲染** — >48K 字符文档单次解析 + 节点级懒加载，大文件流畅滚动，目录/进度照常工作
- **多格式支持** — Markdown (.md)、PDF（捏合缩放 + 双击放大、页码指示、跳页）、TXT 文件查看
- **沉浸式阅读** — 顶栏/底栏/状态栏随滚动自动隐藏；阅读进度细线指示，重新打开自动回到上次位置
- **阅读主题** — 白纸 / 暖纸 / 雾灰 / 墨黑四款阅读面配色，导出长图与 HTML 同步生效
- **页内搜索** — 文档内查找，匹配计数、上/下一条跳转，TXT 命中高亮
- **图片查看** — Markdown 独立图片渲染（本地 + 网络），点击全屏捏合缩放
- **代码高亮** — dev.snipme:highlights 语法高亮（Atom 主题）
- **文件打开** — 系统文件选择器 + 外部应用分享（支持微信等）
- **文档库** — 全文搜索（文件名 + 内容，中文兼容）、内容摘要预览、时间分组、排序、收藏
- **文件夹库** — SAF 挂载任意文件夹，自动索引其中 Markdown/TXT，全库搜索直达未打开过的文件
- **继续阅读** — 文档库顶部卡片直达上次阅读位置
- **批量管理** — 长按进入多选模式：批量收藏、分享（多文件）、删除
- **导出分享** — 导出长图（Markdown/TXT 均可）、导出 HTML、导出 PDF（系统打印框架）；分享原文件
- **目录导航** — 自动提取 Markdown 标题生成目录，快速跳转
- **阅读设置** — 查看器内快捷面板（主题/阅读主题/字号/字体即时生效）+ 设置页完整选项
- **主题切换** — Material 3 浅色 / 深色 / 跟随系统，状态栏图标颜色自动适配
- **持续集成** — GitHub Actions 自动构建，APK 产物可下载

## 技术栈

| 组件 | 版本 |
|------|------|
| Kotlin | 2.1.10 |
| Jetpack Compose | BOM 2026.03.00 |
| Material 3 | — |
| multiplatform-markdown-renderer | 0.39.2 |
| Room | 2.7.1 |
| AGP | 9.1.0 |
| minSdk | 26 (Android 8.0) |
| targetSdk | 36 |

## 构建

首次构建需在仓库根目录创建 `local.properties`，指向你的 Android SDK：

```properties
sdk.dir=/path/to/Android/sdk
```

然后：

```bash
# Debug APK
./gradlew assembleDebug

# Release APK（需自行配置签名密钥）
./gradlew assembleRelease

# 运行单元测试
./gradlew test
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 架构

单模块 MVVM 架构，包名 `com.peng.markdownviewer`：

```
app/src/main/java/com/peng/markdownviewer/
├── data/            — Repository 层
│   ├── db/          — Room 数据库（HistoryEntity、HistoryFtsEntity、FolderEntity.kt 内含 Folder/LibraryFile/LibraryFts）
├── viewmodel/       — ViewModel（Markdown / Theme / History / Library）
└── ui/
    ├── screen/      — 页面（LibraryScreen 文档库、ViewerScreen 查看器、SettingsScreen 设置）
    ├── component/   — 组件（MarkdownContent、LazyMarkdownContent、PdfView、ImageViewerDialog、ReadingSettings…）
    ├── util/        — 工具（离屏长图 ComposeCapture、PDF 导出、文本搜索、时间分组）
    ├── theme/       — Material 3 主题（#007AFF seed）+ 阅读主题（白纸/暖纸/雾灰/墨黑）
    └── icon/        — AppIcons（Material Symbols 矢量路径）
```

数据层：`FileRepository`（ContentResolver + MD5）、`ThemePreferenceRepository`（DataStore）、`ShareRepository`（分享 / 批量复制）、`HistoryRepository`（Room + MD5 去重 + FTS）、`ExportRepository`（intellij-markdown HTML）、`FolderRepository`（SAF 文件夹挂载 + 增量扫描）。

## 已知限制

- 代码块暂不支持行号显示（受 multiplatform-markdown-renderer 限制）。
- Markdown 全页渲染模式下，页内搜索跳转为近似定位（最近的前一个标题）；懒渲染模式下为精确定位。
- 超大文档（~300KB）首次打开需 10-15s 解析（解析后缓存）；文本流中的内联图片不渲染，仅独立图片可渲染。

## 致谢

本项目基于以下优秀的开源组件构建（按用途归类）：

### 核心渲染与解析

| 库 | 用途 | License |
|---|---|---|
| [multiplatform-markdown-renderer](https://github.com/mikepenz/multiplatform-markdown-renderer) | 纯 Compose Markdown 渲染 | Apache-2.0 |
| [intellij-markdown](https://github.com/JetBrains/markdown) (org.jetbrains:markdown) | Markdown AST 解析 / HTML 导出 | Apache-2.0 |
| [Highlights](https://github.com/SnipMeDev/Highlights) | Kotlin Multiplatform 语法高亮 | Apache-2.0 |

### AndroidX / Jetpack

| 库 | 用途 | License |
|---|---|---|
| [Jetpack Compose](https://developer.android.com/jetpack/compose) + [Material 3](https://m3.material.io/) | 声明式 UI 框架与设计系统 | Apache-2.0 |
| [Activity-Compose](https://developer.android.com/jetpack/androidx/releases/activity) | Compose 集成 | Apache-2.0 |
| [Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) + [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) | 生命周期与状态管理 | Apache-2.0 |
| [Navigation-Compose](https://developer.android.com/guide/navigation/navigation-compose) | 页面导航 | Apache-2.0 |
| [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) | 偏好持久化 | Apache-2.0 |
| [Core KTX](https://developer.android.com/kotlin/ktx/extensions) | Kotlin 扩展 | Apache-2.0 |
| [Browser](https://developer.android.com/jetpack/androidx/releases/browser) | Chrome Custom Tabs 链接打开 | Apache-2.0 |

### 数据与媒体

| 库 | 用途 | License |
|---|---|---|
| [Room](https://developer.android.com/jetpack/androidx/releases/room) | SQLite 抽象层 + FTS 全文索引 | Apache-2.0 |
| [Coil](https://github.com/coil-kt/coil) | 图片加载（独立图片渲染 / 缩放查看） | Apache-2.0 |

### 构建工具链

| 库 | 用途 | License |
|---|---|---|
| [Android Gradle Plugin](https://developer.android.com/build) (AGP) | Android 构建 | Apache-2.0 |
| [Kotlin](https://kotlinlang.org) + [Compose Compiler Plugin](https://android.googlesource.com/platform/external/kotlin-native/) | 语言与 Compose 编译 | Apache-2.0 |
| [KSP](https://github.com/google/ksp) | Kotlin Symbol Processing（Room 注解处理） | Apache-2.0 |

### 测试

| 库 | 用途 | License |
|---|---|---|
| [JUnit 4](https://github.com/junit-team/junit4) | 单元测试框架 | EPL-1.0 |
| [MockK](https://github.com/mockk/mockk) | Kotlin Mock 框架 | Apache-2.0 |
| [kotlinx-coroutines-test](https://github.com/Kotlin/kotlinx.coroutines) | 协程测试工具 | Apache-2.0 |
| [Turbine](https://github.com/cashapp/turbine) | Flow 测试工具 | Apache-2.0 |

> 上述 License 信息基于各项目官方声明。本项目自身遵循 [MIT License](LICENSE) 发布。

## 贡献

欢迎提 Issue 和 Pull Request。请先阅读 [贡献指南](CONTRIBUTING.md) 和 [行为准则](CODE_OF_CONDUCT.md)。

## License

本项目基于 [MIT License](LICENSE) 开源，版权所有 © 2026 _SOLID。
