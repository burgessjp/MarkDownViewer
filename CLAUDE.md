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

- `data/` — Repository：`FileRepository`（ContentResolver + MD5）、`ThemePreferenceRepository`（DataStore，含渲染方式）、`ShareRepository`、`HistoryRepository`（Room + MD5 去重 + FTS）、`ExportRepository`（intellij-markdown HTML）、`HtmlRenderRepository`（HTML 渲染模式管线：sanitize → 图片虚拟 URL → MD5 缓存 → CSS 变量文档）、`HtmlSanitizer`（XSS 净化，纯函数）、`FolderRepository`（SAF 文件夹挂载 + diff 扫描）。`TextPreview.kt` 提供共享 `makePreview`。
- `data/db/` — Room：`HistoryEntity`/`HistoryFtsEntity`、`FolderEntity.kt` 内含 `FolderEntity`+`LibraryFileEntity`+`LibraryFtsEntity`。
- `viewmodel/` — `MarkdownViewModel`、`ThemeViewModel`、`HistoryViewModel`、`LibraryViewModel`。
- `ui/screen/` — `LibraryScreen`（文档库 + 继续阅读卡 + SAF 文件夹）、`ViewerScreen`（沉浸式 + 页内搜索 + 目录 + 阅读设置 + 导出 + 渲染模式分流）、`SettingsScreen`。
- `ui/component/` — `MarkdownContent`（全页）、`LazyMarkdownContent`（>48K 字符懒渲染）、`MarkdownPreprocessor`（YAML Frontmatter 与 GitHub Alerts / Callouts）、`HtmlWebViewContent`（HTML 模式 WebView + 虚拟域拦截 + JS 桥）、`PdfView`、`ImageViewerDialog`、`ReadingSettings`、`DocumentIcon`、`TocModels`。
- `ui/util/` — `ComposeCapture`（离屏长图）、`PdfExporter`、`TextSearch`、`DateGrouping`。
- `ui/theme/` — M3 主题（冷白/石墨 token，规则见 [docs/design-system.md](docs/design-system.md)）、`ReadingColors`（阅读面配色，跟随应用主题）、`MarkdownTheme`。
- `ui/icon/` — `AppIcons`（Material Symbols Rounded 矢量路径）。
- `assets/` — `katex/`（0.16.22 离线数学渲染，js+css+20 woff2）、`html_viewer.js`（HTML 模式运行时：公式/搜索/进度/主题/图片桥）。

## 关键设计决策

- **UI 是 Material 3 原生**，使用 Compose 实现；例外：**HTML 渲染模式**（全局可切换的第二渲染引擎，默认原生）下 Markdown 阅读面走 WebView——为覆盖数学公式/内嵌 raw HTML/内联图片这三类原生渲染缺口，规格见 `openspec/changes/add-html-render-mode/`。
- **HTML 模式安全基线**：JS 开（KaTeX 依赖）但 `allowFileAccess/allowContentAccess` 全关；本地图片与 KaTeX 资产经 `shouldInterceptRequest` 从虚拟域 `https://mdview.local/` 提供（无 androidx.webkit 依赖；**assets 路径需剥 URL 的 `assets/` 目录段**）。拦截响应必须带 `Cache-Control: no-cache`、失败响应显式 404+no-store（防 WebView 持久缓存失败结果）。文档进 WebView 前必须过 `HtmlSanitizer`（script/iframe/on\*/伪协议），有 XSS 向量单测锁定。
- **HTML 模式管线**：`ExportRepository` 同款 HtmlGenerator → sanitize → **math span 分流** → 图片重写为 `/img/N` 虚拟 URL（含映射表）→ 按「内容 MD5+文档 URI」缓存正文（cache/html_render，LRU 20）→ 组装文档（CSS 变量主题 + MV_RESTORE 进度分数）。
- **HTML 模式数学公式**：GFM flavour **自带 `$`/`$$` 解析**（输出 `<span class="math" inline="...">`），无需定界符扫描——生成侧把含 CJK 的 inline span 还原为 `$...$` 纯文本（防「$599 和 $799」被 GFM 误判成公式），其余 span 保留；JS 侧 `katex.render` 逐 span 渲染（displayMode 按 inline 属性）。
- **HTML 模式 JS 桥**（assets/html_viewer.js ↔ `NativeBridge`，接口名 `Native`）：**`callNative` 必须 `bridge[fn].apply(bridge, args)` 绑定 this**——`apply(null)` 会被 JavaBridge 拒绝且异常被静默吞（曾致桥上行全断）；搜索/进度/图片点击全靠它。WebView 视口下 `scrollIntoView`/`scrollBy` 可能不生效，**滚动统一用 `window.scrollTo` 绝对坐标**。
- **HTML 模式功能**：页内搜索（JS `<mark>` 高亮 + 桥回传计数，跳过 `.katex`）、图片点击缩放（虚拟 URL→真实 URI→coil 直读）、代码块复制与折行切换、宽表格横向滚动、可选 Mermaid 按需联网渲染、进度恢复（fraction + ResizeObserver 稳定后落位，跨模式按比例近似）、TOC（Kotlin AST 大纲 + DOM 标题序号跳转与滚动高亮同步）、滚动方向驱动顶/底栏自动隐藏、主题/字号/行距 CSS 变量热更新（不 reload）。**长图导出与 node 级精确搜索为原生专属**，HTML 模式置灰。
- **阅读面跟随应用主题**（`ReadingColors` 从 M3 colorScheme 解析）：查看器内容 / TXT / 源码 / 导出图与 chrome 同色；独立阅读主题（白纸/暖纸/雾灰/墨黑）已于 2026-11-08 移除，DataStore 旧键 `reading_theme` 不再读取。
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

- 代码块行号尚未实现（MMR 限制，计划自定义 `codeFence` override）；HTML 模式下代码块也无行号。
- Markdown 全页模式下页内搜索跳转为近似（最近的前一个标题）；懒渲染模式下为精确（node 级）；HTML 模式为文本级精确（公式内不搜索）。
- 超大文档（~300KB）首次打开 MMR 异步解析需 10-15s（解析后缓存）；文本流内联图片原生模式不渲染（仅独立图片渲染）。HTML 模式下两者均可用，但首次生成共用同一解析器（二次打开走 MD5 缓存秒开）。
- HTML 模式图片的 SAF 相对路径解析是尽力而为（路径风格 docId），解析失败显示占位不崩溃。
- 行内公式含 CJK 的内容不会被渲染为公式（生成侧还原为 `$...$` 文本）；公式内文字不参与页内搜索。
