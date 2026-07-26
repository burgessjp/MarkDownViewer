# CLAUDE.md

给 Claude Code / AI 辅助开发用的精简参考。完整功能、构建、架构说明见 [README.md](README.md)。

## 构建命令

```bash
./gradlew assembleDebug                    # Debug APK
./gradlew assembleRelease                  # Release APK（ProGuard + 签名）
./gradlew test                             # 单元测试
./gradlew test --tests "...TestClass"      # 单个测试类
./gradlew clean assembleDebug              # 清理重建
```

首次构建需在根目录创建 `local.properties`：`sdk.dir=/path/to/Android/sdk`。

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 技术栈关键点

- **AGP 9.1.0**，Kotlin 内置——**不要** apply `org.jetbrains.kotlin.android` 插件（冲突）。
- Gradle 9.3.1，JDK 17+，compileSdk/targetSdk 36，minSdk 26。
- Kotlin 2.1.10 + Compose BOM 2026.03.00 + Material 3。
- **multiplatform-markdown-renderer 0.39.2 (MMR)**——纯 Compose 渲染，无 AndroidView 桥。HTML 导出复用其捆绑的 `org.jetbrains:markdown` `HtmlGenerator`。
- 代码高亮 `dev.snipme:highlights`（MMR code 模块，无需 kapt）。
- Room 2.7.1 + KSP 2.1.10-1.0.31，需在 `gradle.properties` 设 `android.disallowKotlinSourceSets=false`。
- 版本目录：`gradle/libs.versions.toml`。
- 测试：JUnit 4 / MockK / Turbine / kotlinx-coroutines-test。
- 浏览图片网络加载用 coil2（`io.coil-kt:coil-compose`）。

## 架构

单模块 MVVM，包名 `com.peng.markdownviewer`。

- `data/` — Repository：`FileRepository`（ContentResolver + MD5）、`ThemePreferenceRepository`（DataStore）、`ShareRepository`、`HistoryRepository`（Room + MD5 去重 + FTS）、`ExportRepository`（intellij-markdown HTML）、`FolderRepository`（SAF 文件夹挂载 + diff 扫描）。`TextPreview.kt` 提供共享 `makePreview`。
- `data/db/` — Room：`HistoryEntity`/`HistoryFtsEntity`、`FolderEntity.kt` 内含 `FolderEntity`+`LibraryFileEntity`+`LibraryFtsEntity`。
- `viewmodel/` — `MarkdownViewModel`、`ThemeViewModel`、`HistoryViewModel`、`LibraryViewModel`。
- `ui/screen/` — `LibraryScreen`（文档库 + 继续阅读卡 + SAF 文件夹）、`ViewerScreen`（沉浸式 + 页内搜索 + 目录 + 阅读设置 + 导出）、`SettingsScreen`。
- `ui/component/` — `MarkdownContent`（全页）、`LazyMarkdownContent`（>48K 字符懒渲染）、`PdfView`、`ImageViewerDialog`、`ReadingSettings`、`DocumentIcon`、`TocModels`。
- `ui/util/` — `ComposeCapture`（离屏长图）、`PdfExporter`、`TextSearch`、`DateGrouping`。
- `ui/theme/` — M3 主题（seed `#007AFF`）、`ReadingTheme`（4 阅读面配色）、`MarkdownTheme`。
- `ui/icon/` — `AppIcons`（Material Symbols Rounded 矢量路径）。

## 关键设计决策

- **UI 是 Material 3 原生**，使用 Compose 实现，不要引入 WebView。
- **阅读主题**（`ReadingTheme`）只重绘阅读面（查看器内容 / TXT / 源码 / 导出图 / HTML），不碰应用 chrome；`PAPER` 跟随应用主题（不覆盖）。
- **阅读进度双坐标系**：全页渲染用 px，懒渲染（>48K）用 node index；均存于 `HistoryEntity.scrollPosition`/`contentLength`；`Int.MAX_VALUE`（未测量）时不保存。
- **懒渲染**：>48K 字符文档用 `rememberMarkdownState`（单次异步解析）+ LazyColumn 遍历顶层 AST 节点；**必须提供所有 MMR CompositionLocals**，否则崩溃。
- **独立图片渲染**：MMR 0.39 的 `NoOpImageTransformer` 不会渲染段落内独立图片，故在 `paragraph` 组件里拦截"独立图片段落"，用 coil2 渲染 + 点击全屏缩放。需要 `INTERNET` 权限（已声明）。文本流内联图片仍只显示为 alt 文本。
- **长图导出**：`captureComposable`（不可见 ComposeView → Choreographer 轮询帧直到测得真实高度 → 无约束测量 → 绘制），上限 8192px。
- **PDF 导出**：HTML → 离屏 WebView → `PrintManager`；HTML 导出经 FileProvider 分享 `text/html`。
- **全文搜索**：FTS4 表作内容存储 + Kotlin 侧 `indexOf` 匹配（SQLite unicode61 把 CJK 当单 token，无法分词）。
- **文件夹库**：SAF `OpenDocumentTree`（可持久化权限），按 mtime+size diff 扫描；树根不可达时**不**清空索引；resume 时 10s 节流重扫。
- **文档库选择模式**：M3 长按 → 上下文顶栏。
- **`onNewIntent` 打开文件**：经 `MarkdownViewModel.requestOpen()` → `fileOpenRequests` → 跳转查看器。
- 全局排除 `annotations-java5`。

## 已知限制

- 代码块行号尚未实现（MMR 限制，计划自定义 `codeFence` override）。
- Markdown 全页模式下页内搜索跳转为近似（最近的前一个标题）；懒渲染模式下为精确（node 级）。
- 超大文档（~300KB）首次打开 MMR 异步解析需 10-15s（解析后缓存）；文本流内联图片不渲染（仅独立图片渲染）。
