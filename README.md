# Markdown Viewer

极简轻量的 Android Markdown 阅读器 —— 正式包仅 ~2.6 MB，默认 Compose 原生渲染，数学公式 / 内嵌 HTML / Mermaid 按需切换 WebView 渲染。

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

- **极致轻量** — 正式包仅 ~2.6 MB，下载快、不占空间，安装即用。
- **原生流畅** — 默认原生渲染，顺滑跟手；仅数学公式、内嵌 HTML 等特殊内容才切换 WebView。
- **长文档友好** — 几十万字的大文件也能流畅翻阅。
- **离线优先** — 不联网也能用，全文搜索、阅读进度自动记住。

## 截图

| 文档库 | 查看器 |
|:---:|:---:|
| ![文档库](docs/screenshots/01-library.png) | ![查看器](docs/screenshots/02-viewer.png) |
| 深色模式 | 设置 |
| ![深色模式](docs/screenshots/03-viewer-dark.png) | ![设置](docs/screenshots/04-settings.png) |

## 功能

- **Markdown 渲染** — 支持表格、代码高亮与一键复制、YAML Frontmatter 折叠、GitHub Alerts 提示框、相对路径本地图片等常见语法，排版美观
- **智能双渲染** — 默认自动分流（常规文档走原生 Compose，检测到数学公式、内嵌 HTML 或开启后的 Mermaid 图表自动切换 WebView + KaTeX），支持查看器内临时切换；KaTeX 已内置可离线渲染，Mermaid 需联网加载 CDN 脚本
- **多格式支持** — Markdown (.md)、TXT，兼顾基础 PDF 打开
- **沉浸式阅读** — 顶栏、悬浮胶囊底栏随滚动自动隐藏（原生与 HTML 模式均支持）；显示阅读进度与预计剩余时间，外部修改文件回前台自动静默刷新
- **页内搜索** — 底部胶囊原地形变为页内搜索条，匹配计数、上下跳转，原生 Markdown / 源码 / TXT / HTML 模式均支持命中高亮
- **文内与跨文档跳转** — 支持 `#标题` 文内锚点跳转，以及挂载文件夹内相对路径 `.md` 互跳与返回栈回退
- **图片查看** — 点击图片全屏查看，支持捏合缩放
- **代码高亮** — 自动识别代码语言着色，清晰易读
- **打开与分享** — 支持从文件管理器打开，也接收微信等应用的分享
- **文档库** — 按时间分组、收藏、排序，文件名 + 内容全文搜索（中文兼容）
- **文件夹库** — 挂载任意文件夹，支持层级目录浏览与全库搜索
- **继续阅读** — 顶部独立状态卡直达上次阅读位置
- **左滑整理** -- 首页条目左滑直接删除记录并支持 Snackbar 无损撤销，右上角齿轮按钮直达设置
- **导出分享** — 导出长图、PDF、复制全文或分享原文件
- **目录导航** — 自动提取标题生成目录，快速跳转章节
- **阅读设置** — 查看器内半透视面板快捷切换字号、字体、行距与保持屏幕常亮，实时预览生效
- **外观定制** — 浅色 / 深色 / OLED 纯黑 / 跟随系统，支持 5 组低彩度种子主题色与 Android 12+ 动态取色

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

# Release APK（R8 混淆 + 资源收缩）
./gradlew assembleRelease

# 运行单元测试
./gradlew test
```

Release 签名优先读环境变量（便于 CI），否则回落到 `local.properties` 中的同名键：

```properties
RELEASE_STORE_FILE=../keystore/release.jks
RELEASE_STORE_PASSWORD=your-store-password
RELEASE_KEY_ALIAS=your-key-alias
RELEASE_KEY_PASSWORD=your-key-password
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 架构

单模块 MVVM 架构，包名 `com.peng.markdownviewer`：

```
app/src/main/java/com/peng/markdownviewer/
├── data/            — Repository 层（含 HTML 渲染管线：HtmlRenderRepository + HtmlSanitizer）
│   ├── db/          — Room 数据库（HistoryEntity、HistoryFtsEntity、FolderEntity.kt 内含 Folder/LibraryFile/LibraryFts）
├── viewmodel/       — ViewModel（Markdown / Theme / History / Library）
└── ui/
    ├── screen/      — 页面（LibraryScreen 文档库、ViewerScreen 查看器、SettingsScreen 设置、LicensesScreen 开源许可）
    ├── component/   — 组件（MarkdownContent、LazyMarkdownContent、HtmlWebViewContent、PdfView、ImageViewerDialog、ReadingSettings…）
    ├── util/        — 工具（离屏长图 ComposeCapture、PDF 导出、文本搜索、时间分组）
    ├── theme/       — Material 3 主题（冷白/石墨/OLED 纯黑 + 种子强调色）+ 浮层材质与动效（SurfaceChrome）
    └── icon/        — AppIcons（Material Symbols 矢量路径）
```

数据层：`FileRepository`（ContentResolver + MD5）、`ThemePreferenceRepository`（DataStore）、`ShareRepository`（分享 / 批量复制）、`HistoryRepository`（Room + MD5 去重 + FTS）、`ExportRepository`（intellij-markdown HTML）、`FolderRepository`（SAF 文件夹挂载 + 增量扫描）、`HtmlRenderRepository` + `HtmlSanitizer`（HTML 模式管线：intellij-markdown 解析 → XSS 净化 → 本地图片虚拟 URL 重写 → 内容 MD5 缓存）。

## 已知限制

- 代码块暂不支持行号显示（受 multiplatform-markdown-renderer 限制）。
- Markdown 全页渲染模式下，页内搜索跳转为近似定位（最近的前一个标题）；懒渲染模式下为精确定位。
- 超大文档（~300KB）首次打开需 10-15s 解析（HTML 模式按内容 MD5 缓存、二次打开免解析；原生模式每次打开需重新解析）；文本流中的内联图片不渲染，仅独立图片可渲染。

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
| [AboutLibraries](https://github.com/mikepenz/AboutLibraries) | 应用内「开源许可」页自动生成 | Apache-2.0 |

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
