## Why

需要一个轻量级的 Android Markdown 查看器，专注于**渲染质量**和**阅读体验**。现有的 Markdown 应用普遍臃肿或渲染支持不全（尤其是代码块和表格），目标是做一个简洁、现代、对代码和表格友好的纯查看器。

## What Changes

- 从零搭建 Android 应用，使用 Kotlin + Jetpack Compose
- 实现完整的 Markdown 渲染引擎，重点支持：
  - 代码块（语法高亮、行号、一键复制）
  - 表格（响应式布局、横向滚动、斑马纹）
  - 标准 Markdown 元素（标题、列表、引用、链接、图片、分割线、粗体/斜体/删除线等）
- 支持通过文件管理器 / 分享打开 `.md` 文件
- 实现 Telegram 风格的简洁现代 UI
- 支持浅色 / 深色模式切换
- Material Design 3 设计语言

## Capabilities

### New Capabilities
- `markdown-rendering`: Markdown 解析与渲染引擎，涵盖所有标准语法 + 代码块语法高亮 + 表格渲染
- `file-handling`: 文件打开、读取，支持 Intent Filter 接收 `.md` 文件
- `ui-theme`: Telegram 风格 UI 主题系统，含浅色/深色模式切换，Material Design 3
- `app-shell`: 应用主框架、导航结构、设置页面

### Modified Capabilities
<!-- 全新项目，无需修改已有能力 -->

## Impact

- **代码**: 全新 Android 项目，Kotlin + Jetpack Compose 技术栈
- **依赖**:
  - Jetpack Compose (UI)
  - CommonMark / Markwon 或类似库 (Markdown 解析)
  - Material Design 3 组件库
- **目标**: Android 8.0+ (API 26+)，轻量化，APK 体积控制在合理范围
