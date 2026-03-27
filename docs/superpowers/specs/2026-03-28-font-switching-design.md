# 字体切换功能设计

## 概述

支持全局字体切换，提供 Serif（衬线）、Sans-Serif（无衬线）、Monospace（等宽）三种系统字体选项。切换影响所有 UI 文本和 Markdown 正文渲染，代码块始终保持 Monospace。

## 数据层

### AppFont 枚举

在 `ThemePreferenceRepository.kt` 中新增：

```kotlin
enum class AppFont(val fontFamily: FontFamily, val typeface: Typeface, val displayName: String) {
    SERIF(FontFamily.Serif, Typeface.SERIF, "衬线"),
    SANS_SERIF(FontFamily.SansSerif, Typeface.SANS_SERIF, "无衬线"),
    MONOSPACE(FontFamily.Monospace, Typeface.MONOSPACE, "等宽")
}
```

每个枚举值携带：
- `fontFamily` — Compose 使用
- `typeface` — AndroidView（PlainText）使用
- `displayName` — SettingsScreen 展示用

### DataStore 持久化

新增 preference key `font_family`，存储枚举 name（`"SERIF"` / `"SANS_SERIF"` / `"MONOSPACE"`）。默认值 `SERIF`，与当前行为一致。

在 `ThemePreferenceRepository` 中新增：
- `val appFontFlow: Flow<AppFont>` — 读取
- `suspend fun setAppFont(font: AppFont)` — 写入

## ViewModel 层

`ThemeViewModel` 新增：
- `val appFont: StateFlow<AppFont>` — 从 repository 读取，WhileSubscribed 共享策略（与现有 themeMode/fontSize 一致）
- `fun setAppFont(font: AppFont)` — 写入 repository

## UI 层

### Type.kt

将 `AppTypography` 从固定值改为函数：

```kotlin
fun appTypography(fontFamily: FontFamily = FontFamily.Serif): Typography
```

内部所有 TextStyle 的 `fontFamily` 改为参数传入。

### Theme.kt

`AppTheme` composable 从 `ThemeViewModel` 读取 `appFont`，调用 `appTypography(appFont.fontFamily)` 构建 Typography，传给 `MaterialTheme`。

### MarkdownTheme.kt

`appMarkdownTypography()` 新增 `fontFamily` 参数（默认 `FontFamily.Serif`），正文相关样式使用该参数。代码块（code / inlineCode）保持 `FontFamily.Monospace` 不变。

### ViewerScreen.kt

PlainText 渲染区的 `Typeface.MONOSPACE` 改为根据 `appFont.typeface` 动态选择。

### SettingsScreen.kt

在"字号"设置项下方新增"字体"设置项，使用 `SingleChoiceSegmentedButtonRow`，3 个按钮对应 `AppFont.entries`，显示各自的 `displayName`。

## 不变的部分

- 代码块（code fence / inline code）始终 Monospace
- 默认字体保持 Serif
- 字号设置不受影响

## 涉及文件

| 文件 | 变更 |
|------|------|
| `ThemePreferenceRepository.kt` | 新增 AppFont 枚举、appFontFlow、setAppFont |
| `ThemeViewModel.kt` | 新增 appFont StateFlow、setAppFont 方法 |
| `Type.kt` | AppTypography 改为函数，接受 fontFamily 参数 |
| `Theme.kt` | AppTheme 读取 appFont 并传入 typography |
| `MarkdownTheme.kt` | appMarkdownTypography 新增 fontFamily 参数 |
| `ViewerScreen.kt` | PlainText typeface 动态化 |
| `SettingsScreen.kt` | 新增字体选择 UI |
