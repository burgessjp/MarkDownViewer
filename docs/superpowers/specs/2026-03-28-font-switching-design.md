# 字体切换功能设计

## 概述

支持全局字体切换，提供 Serif（衬线）、Sans-Serif（无衬线）、Monospace（等宽）三种系统字体选项。切换影响所有 UI 文本和 Markdown 正文渲染，代码块始终保持 Monospace。

## 数据层

### AppFont 枚举

在 `ThemePreferenceRepository.kt` 中新增，与现有 `ThemeMode`/`FontSize` 风格一致，只携带基本值和显示名：

```kotlin
enum class AppFont(val displayName: String) {
    SERIF("衬线"),
    SANS_SERIF("无衬线"),
    MONOSPACE("等宽")
}
```

UI 层类型映射放在 `Type.kt` 中通过扩展属性提供：

```kotlin
val AppFont.fontFamily: FontFamily get() = when (this) {
    AppFont.SERIF -> FontFamily.Serif
    AppFont.SANS_SERIF -> FontFamily.SansSerif
    AppFont.MONOSPACE -> FontFamily.Monospace
}

val AppFont.typeface: Typeface get() = when (this) {
    AppFont.SERIF -> Typeface.SERIF
    AppFont.SANS_SERIF -> Typeface.SANS_SERIF
    AppFont.MONOSPACE -> Typeface.MONOSPACE
}
```

### DataStore 持久化

新增 preference key `font_family`，存储枚举 name（`"SERIF"` / `"SANS_SERIF"` / `"MONOSPACE"`）。默认值 `SERIF`，与当前行为一致。

在 `ThemePreferenceRepository` 中新增：
- `val appFontFlow: Flow<AppFont>` — 读取，使用 try-catch 包裹 `AppFont.valueOf()` 并 fallback 到 `SERIF`（与现有 fontSize 的防御性解析一致）
- `suspend fun setAppFont(font: AppFont)` — 写入

## ViewModel 层

`ThemeViewModel` 新增：
- `val appFont: StateFlow<AppFont>` — 从 repository 读取，WhileSubscribed 共享策略，`initialValue = AppFont.SERIF`
- `fun setAppFont(font: AppFont)` — 写入 repository

## UI 层

### Type.kt

- 移除 `SerifFontFamily` val（不再需要）
- 将 `AppTypography` 从固定值改为函数：

```kotlin
fun appTypography(fontFamily: FontFamily = FontFamily.Serif): Typography
```

内部所有 TextStyle 的 `fontFamily` 改为参数传入。
- 新增 `AppFont.fontFamily` 和 `AppFont.typeface` 扩展属性（见数据层）。

### Theme.kt

`AppTheme` composable 从 `ThemeViewModel` 读取 `appFont`，调用 `appTypography(appFont.fontFamily)` 构建 Typography，传给 `MaterialTheme`。

### MarkdownTheme.kt

`appMarkdownTypography()` 新增 `fontFamily` 参数（默认 `FontFamily.Serif`）。所有当前引用 `SerifFontFamily` 的正文样式（h1-h6、text、paragraph、quote、list 等）改为使用该参数。代码块（code / inlineCode）保持 `FontFamily.Monospace` 不变。

调用方（ViewerScreen 中的 Markdown 渲染）需传入当前 `appFont.fontFamily`。

### ViewerScreen.kt

- PlainText 的 AndroidView：在 `factory` 和 `update` lambda 中都设置 `textView.typeface = appFont.typeface`，确保运行时切换生效。
- Markdown 渲染：将 `appFont.fontFamily` 传入 `appMarkdownTypography()`。
- 原始源码视图（Raw Source）保持 `FontFamily.Monospace` 不变。

### SettingsScreen.kt

在"字号"设置项下方新增"字体"设置项，使用 `SingleChoiceSegmentedButtonRow`，3 个按钮对应 `AppFont.entries`，显示各自的 `displayName`。

## 不变的部分

- 代码块（code fence / inline code）始终 Monospace
- 原始源码视图始终 Monospace
- 默认字体保持 Serif
- 字号设置不受影响

## 涉及文件

| 文件 | 变更 |
|------|------|
| `ThemePreferenceRepository.kt` | 新增 AppFont 枚举、appFontFlow、setAppFont |
| `ThemeViewModel.kt` | 新增 appFont StateFlow、setAppFont 方法 |
| `Type.kt` | 移除 SerifFontFamily，AppTypography 改为函数，新增 AppFont 扩展属性 |
| `Theme.kt` | AppTheme 读取 appFont 并传入 typography |
| `MarkdownTheme.kt` | appMarkdownTypography 新增 fontFamily 参数，替换所有 SerifFontFamily 引用 |
| `ViewerScreen.kt` | PlainText typeface 动态化（factory + update），Markdown 传入 fontFamily |
| `SettingsScreen.kt` | 新增字体选择 UI |
