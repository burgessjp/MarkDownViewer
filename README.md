# Markdown Viewer

轻量级 Android Markdown 查看器，使用原生渲染，无 WebView。

## 功能

- **Markdown 渲染** — 基于 Markwon，原生 Spannable 渲染，支持表格、代码高亮、引用块等
- **多格式支持** — Markdown (.md)、PDF、TXT、HTML 文件查看
- **代码高亮** — Prism4j 语法高亮，带行号和背景色
- **文件打开** — 系统文件选择器 + 外部应用分享（支持微信等）
- **历史记录** — 自动记录已查看文件，支持重新打开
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
| Markwon | 4.6.2 |
| Prism4j | 2.0.0 |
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
data/          — Repository 层（文件读取、主题偏好、历史记录、图片分享）
viewmodel/     — ViewModel（MarkdownViewModel、ThemeViewModel、HistoryViewModel）
ui/screen/     — 页面（首页、查看、设置、历史）
ui/component/  — 组件（MarkdownView、PdfView）
ui/theme/      — 主题配置
markdown/      — Markwon 插件（代码块、引用块、表格）
```

## License

MIT
