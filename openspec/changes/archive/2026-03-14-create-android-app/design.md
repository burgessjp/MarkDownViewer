## Context

全新 Android 项目，从零开始搭建一个轻量级 Markdown 查看器。项目无历史代码包袱，技术栈为 Kotlin + Jetpack Compose + Material Design 3。目标用户是需要在手机上快速查看 Markdown 文件的开发者和技术人员，UI 风格参考 Telegram —— 简洁、现代、对年轻人友好。

## Goals / Non-Goals

**Goals:**
- 提供完整、高质量的 Markdown 渲染，尤其是代码块（语法高亮、行号、复制）和表格（横向滚动、斑马纹）
- Telegram 风格的简洁现代 UI，支持浅色/深色模式无缝切换
- 轻量化：启动快、内存占用低、APK 体积小
- 支持通过系统文件管理器、分享菜单打开 `.md` 文件

**Non-Goals:**
- 不做 Markdown 编辑器（纯查看器）
- 不做云同步、账号系统
- 不做文件管理器（依赖系统文件管理器）
- 不支持 Markdown 扩展语法（如 Mermaid 图表、数学公式），首期聚焦标准语法

## Decisions

### 1. Markdown 解析方案：Markwon

**选择**: [Markwon](https://github.com/noties/markwon) 库
**理由**: Markwon 是 Android 平台最成熟的原生 Markdown 渲染库，基于 CommonMark 规范，支持插件化扩展。相比 WebView 方案，Markwon 直接渲染为原生 Android Spannable，性能更好、内存更低、交互体验更原生。
**备选方案**:
- WebView + markdown-it：渲染效果好但性能差、内存高、与原生 UI 割裂
- 自行解析 + Compose 渲染：工作量巨大，短期不现实

### 2. UI 框架：Jetpack Compose + Material 3

**选择**: 纯 Compose 实现，使用 Material 3 设计系统
**理由**: Compose 是 Google 推荐的现代 UI 框架，声明式 UI 开发效率高。Material 3 提供了完整的动态主题和深色模式支持。Telegram 风格可通过自定义 ColorScheme 实现。
**备选方案**:
- 传统 XML + View：开发效率低，主题切换实现复杂

### 3. Markwon 与 Compose 的集成方式

**选择**: 使用 `AndroidView` 包装 `TextView` 来承载 Markwon 渲染结果
**理由**: Markwon 输出为 `Spanned` 文本，原生运行在 `TextView` 上。Compose 目前没有原生支持 `Spanned` 的组件，`AndroidView` 是官方推荐的桥接方式，性能开销可忽略。
**备选方案**:
- 纯 Compose 自定义渲染：需要重新实现所有 Markdown 元素的 Compose 版本，代价过高

### 4. 代码块语法高亮

**选择**: Markwon 的 `syntax-highlight` 插件 + Prism4j
**理由**: Markwon 官方提供语法高亮插件，基于 Prism4j，支持主流编程语言。与 Markwon 无缝集成，适配深色/浅色主题。
**备选方案**:
- highlight.js (WebView)：需要 WebView 容器，不适合原生方案

### 5. 项目架构

**选择**: 单 Module、MVVM 架构
**理由**: 轻量级应用不需要多模块，MVVM 是 Android 标准架构模式，配合 Compose 的 State 管理简洁高效。
**结构**:
```
app/
├── ui/           # Compose UI 组件、主题、屏幕
├── markdown/     # Markwon 配置、自定义插件
├── data/         # 文件读取、偏好设置
└── viewmodel/    # ViewModel 层
```

### 6. 主题系统

**选择**: Material 3 动态主题 + 自定义 Telegram 风格 ColorScheme
**理由**: Material 3 内置完善的深色模式支持。通过自定义 `lightColorScheme` / `darkColorScheme`，使用 Telegram 的蓝白色调（浅色模式：白底 + #2AABEE 强调色；深色模式：深灰底 + 淡蓝强调色）。用户可手动切换或跟随系统。

### 7. 文件处理

**选择**: Intent Filter + ContentResolver
**理由**: 通过 `AndroidManifest.xml` 注册 `.md` 文件类型的 Intent Filter，支持从文件管理器和分享菜单打开文件。使用 `ContentResolver` 读取文件内容，兼容 SAF（Storage Access Framework）。

## Risks / Trade-offs

- **Markwon 维护状态** → Markwon 最近更新较少，但功能稳定成熟，短期内无替代风险。若长期不更新，可考虑 fork 维护。
- **AndroidView 桥接性能** → 大型 Markdown 文件渲染时 `AndroidView` 可能出现卡顿 → 可通过分段渲染或懒加载优化。
- **表格横向滚动** → Markwon 默认表格不支持横向滚动 → 需要自定义 `TablePlugin`，用 `HorizontalScrollView` 包装表格视图。
- **语法高亮语言覆盖** → Prism4j 支持的语言有限 → 对于不支持的语言，回退为无高亮的代码块显示。
