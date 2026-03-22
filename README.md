# Markdown Viewer

轻量级 Android Markdown 查看器，使用原生渲染，无 WebView。

## 功能

- **Markdown 渲染** — 基于 multiplatform-markdown-renderer (MMR)，纯 Compose 原生渲染，支持表格、代码高亮、引用块等
- **多格式支持** — Markdown (.md)、PDF、TXT、HTML 文件查看
- **代码高亮** — dev.snipme:highlights 语法高亮（Atom 主题）
- **文件打开** — 系统文件选择器 + 外部应用分享（支持微信等）
- **历史记录** — Room 数据库存储，MD5 内容去重，无条数限制，支持滑动删除和清空
- **图片分享** — 将渲染内容保存为图片或分享给其他应用
- **文字复制** — 长按选择复制文字内容
- **主题切换** — 浅色 / 深色 / 跟随系统
- **字体大小** — 5 档可调（小 / 偏小 / 默认 / 偏大 / 大）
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
data/          — Repository 层（文件读取、主题偏好、图片分享）
data/db/       — Room 数据库（历史记录，MD5 内容去重）
viewmodel/     — ViewModel（MarkdownViewModel、ThemeViewModel、HistoryViewModel）
ui/screen/     — 页面（首页、查看、设置、历史）
ui/component/  — 组件（MarkdownContent、PdfView）
ui/theme/      — 主题配置（Telegram 风格，MMR 自定义主题）
```

## License

MIT
