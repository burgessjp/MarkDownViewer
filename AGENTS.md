# AGENTS.md

Android Markdown 阅读器（Kotlin + Compose，单模块 MVVM，包名 `com.peng.markdownviewer`）。功能介绍、构建入门、已知限制见 [README.md](README.md)；UI token 规格见 [docs/design-system.md](docs/design-system.md)。本文件只记**代码里看不出来的约束与坑**。

## 命令

```bash
./gradlew assembleDebug               # Debug APK
./gradlew test                        # 单元测试
./gradlew test --tests "...TestClass" # 单个测试类
```

构建需根目录 `local.properties`（`sdk.dir=…`；Release 签名四键见 README 构建节）。

## 构建硬约束

- AGP 9.1.0 内置 Kotlin——不要 apply `org.jetbrains.kotlin.android` 插件（冲突）。
- Room + KSP 依赖 `gradle.properties` 的 `android.disallowKotlinSourceSets=false`，勿删。
- 图片加载是 **coil2**（`io.coil-kt:coil-compose`），不是 coil3，勿顺手升级。
- 全局已排除 `annotations-java5`，勿移除。
- 依赖版本统一走 `gradle/libs.versions.toml`。

## 双渲染引擎（改 HTML 模式必读）

原生 Compose 为默认引擎；HTML 模式（WebView）补数学公式 / 内嵌 HTML / Mermaid 缺口。规格：`openspec/changes/add-html-render-mode/`。

- 文档进 WebView 前必须过 `HtmlSanitizer`；`HtmlSanitizerTest` 锁定 XSS 向量，改完必须保测试绿。
- JS 桥调用必须 `bridge[fn].apply(bridge, args)` 绑定 this（`apply(null)` 被静默拒绝，曾致桥全断）；滚动只能 `window.scrollTo` 绝对坐标（`scrollIntoView`/`scrollBy` 不可靠）。
- 虚拟域 `https://mdview.local/` 拦截 assets 时要剥 URL 的 `assets/` 段；响应带 `Cache-Control: no-cache`，失败显式 404 + no-store。
- 数学公式靠 GFM 自带 `$`/`$$` 解析，不要再写定界符扫描；含 CJK 的行内 span 需还原为 `$...$` 纯文本。
- 长图导出与 node 级精确搜索为原生专属，HTML 模式置灰，不补齐。

## 原生渲染

- 懒渲染阈值 8,000 字符（`LAZY_RENDER_THRESHOLD_CHARS`）；懒渲染必须提供全部 MMR CompositionLocals，否则崩溃。
- 阅读进度双坐标系：全页渲染存 px，懒渲染存 node index（`HistoryEntity.scrollPosition`）；`Int.MAX_VALUE` = 未测量，不保存。
- MMR 不渲染段落内独立图片——已在 `paragraph` 组件拦截改用 coil2；文本流内联图片原生不渲染，是固有限制。
- 中文全文搜索靠 Kotlin 侧 `indexOf`（FTS4 仅作存储，unicode61 不分词 CJK），勿改成 SQL LIKE。

## 数据与 UI

- 文件夹库：SAF 树根不可达时**不清空**索引；resume 重扫有 10s 节流。
- UI token 唯一真源是 `ui/theme/`（`Color.kt`/`Type.kt`/`SurfaceChrome.kt`）；组件层禁止裸 hex、禁止引 Primitive 层；改 token 先改代码，再同步 design-system.md。
- 浮层（胶囊底栏、菜单、面板）统一走 `SurfaceChrome` 的 `FloatingGlassSurface`，勿另写毛玻璃。
- 独立阅读主题已于 2026-11-08 移除，DataStore 旧键 `reading_theme` 不再读取，勿加回。
