# Markdown Viewer

轻量级 Android Markdown 阅读器，Material 3 原生设计，纯 Compose 渲染，无 WebView。

## 功能

- **Markdown 渲染** — 基于 multiplatform-markdown-renderer (MMR)，纯 Compose 原生渲染，支持表格、代码高亮、引用块等
- **多格式支持** — Markdown (.md)、PDF（捏合缩放 + 双击放大、页码指示、跳页）、TXT 文件查看
- **沉浸式阅读** — 顶栏/底栏随滚动自动隐藏；阅读进度细线指示，重新打开自动回到上次位置
- **页内搜索** — 文档内查找，匹配计数、上/下一条跳转，TXT 命中高亮
- **代码高亮** — dev.snipme:highlights 语法高亮（Atom 主题）
- **文件打开** — 系统文件选择器 + 外部应用分享（支持微信等）
- **文档库** — 全文搜索（文件名 + 内容，中文兼容）、内容摘要预览、时间分组、排序、收藏、标签分类
- **批量管理** — 长按进入多选模式：批量收藏、加标签、分享（多文件）、删除
- **标签系统** — 预设标签（工作/学习/技术/笔记/参考）+ 自定义标签，支持颜色选择
- **导出分享** — 导出长图（Markdown/TXT 均可）、导出 HTML、导出 PDF（系统打印框架）；分享原文件
- **目录导航** — 自动提取 Markdown 标题生成目录，快速跳转
- **阅读设置** — 查看器内快捷面板（主题/字号/字体即时生效）+ 设置页完整选项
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
data/          — Repository 层（文件读取、主题偏好、分享、导出、历史记录）
data/db/       — Room 数据库 v3（MD5 去重、标签、收藏、阅读进度、全文索引）
viewmodel/     — ViewModel（Markdown/Theme/History/Library）
ui/screen/     — 页面（文档库、查看器、设置）
ui/component/  — 组件（MarkdownContent、PdfView、DocumentIcon、ReadingSettings）
ui/util/       — 工具（离屏长图、PDF 导出、文本搜索、时间分组）
ui/theme/      — Material 3 主题（品牌蓝 #007AFF seed，MMR 自定义主题）
```

## License

MIT
