# Markdown Viewer

轻量级 Android Markdown 查看器，使用原生渲染，无 WebView。

## 功能

- **Markdown 渲染** — 基于 multiplatform-markdown-renderer (MMR)，纯 Compose 原生渲染，支持表格、代码高亮、引用块等
- **多格式支持** — Markdown (.md)、PDF（手势缩放平移）、TXT 文件查看
- **代码高亮** — dev.snipme:highlights 语法高亮（Atom 主题）
- **文件打开** — 系统文件选择器 + 外部应用分享（支持微信等）
- **文档库** — 历史记录管理，支持搜索、排序（时间/名称/大小）、收藏、标签分类
- **标签系统** — 预设标签（工作/学习/技术/笔记/参考）+ 自定义标签，支持颜色选择
- **图片分享** — 将渲染内容保存为图片或分享给其他应用
- **目录导航** — 自动提取 Markdown 标题生成目录，快速跳转
- **主题切换** — 浅色 / 深色 / 跟随系统，状态栏图标颜色自动适配
- **字体设置** — 5 档大小可调 + 多种字体可选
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

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 架构

单模块 MVVM 架构，包名 `com.peng.markdownviewer`：

```
data/          — Repository 层（文件读取、主题偏好、图片分享、历史记录）
data/db/       — Room 数据库（历史记录 MD5 去重、标签、收藏）
viewmodel/     — ViewModel（MarkdownViewModel、ThemeViewModel、HistoryViewModel、LibraryViewModel）
ui/screen/     — 页面（首页、查看器、文档库、设置）
ui/component/  — 组件（MarkdownContent、PdfView、GlassTopAppBar）
ui/theme/      — 主题配置（Telegram 风格，状态栏适配，MMR 自定义主题）
```

## License

MIT
