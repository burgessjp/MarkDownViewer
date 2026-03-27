# Font Switching Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add global font switching (Serif / Sans-Serif / Monospace) persisted via DataStore.

**Architecture:** New `AppFont` enum in data layer with UI-layer extension properties. Flows through DataStore → Repository → ViewModel → Theme/Screens. Same pattern as existing `FontSize`.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, DataStore, MMR

---

## File Map

| File | Action | Responsibility |
|------|--------|---------------|
| `data/ThemePreferenceRepository.kt` | Modify | Add `AppFont` enum, `appFontFlow`, `setAppFont()` |
| `viewmodel/ThemeViewModel.kt` | Modify | Add `appFont` StateFlow, `setAppFont()` |
| `ui/theme/Type.kt` | Modify | Remove `SerifFontFamily`, convert `AppTypography` to function, add `AppFont` extension properties |
| `ui/theme/Theme.kt` | Modify | Read `appFont` from ViewModel, pass to `appTypography()` |
| `ui/theme/MarkdownTheme.kt` | Modify | Add `fontFamily` parameter, replace all `SerifFontFamily` references |
| `ui/component/MarkdownContent.kt` | Modify | Read `appFont`, pass `fontFamily` to `appMarkdownTypography()` |
| `ui/screen/ViewerScreen.kt` | Modify | Read `appFont`, apply typeface to PlainText AndroidView |
| `ui/screen/SettingsScreen.kt` | Modify | Add font selector UI |

---

## Chunk 1: Data + ViewModel Layer

### Task 1: Add AppFont enum and DataStore persistence

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/ThemePreferenceRepository.kt`

- [ ] **Step 1: Add AppFont enum after FontSize enum**

```kotlin
enum class AppFont(val displayName: String) {
    SERIF("衬线"),
    SANS_SERIF("无衬线"),
    MONOSPACE("等宽")
}
```

- [ ] **Step 2: Add fontFamilyKey, appFontFlow, and setAppFont in ThemePreferenceRepository**

Add after `fontSizeKey`:
```kotlin
private val fontFamilyKey = stringPreferencesKey("font_family")
```

Add after `fontSize` flow:
```kotlin
val appFont: Flow<AppFont> = context.dataStore.data.map { prefs ->
    try {
        AppFont.valueOf(prefs[fontFamilyKey] ?: "SERIF")
    } catch (_: IllegalArgumentException) {
        AppFont.SERIF
    }
}
```

Add after `setFontSize`:
```kotlin
suspend fun setAppFont(font: AppFont) {
    context.dataStore.edit { prefs ->
        prefs[fontFamilyKey] = font.name
    }
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/ThemePreferenceRepository.kt
git commit -m "feat(font): add AppFont enum and DataStore persistence"
```

### Task 2: Add appFont to ThemeViewModel

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/ThemeViewModel.kt`

- [ ] **Step 1: Add import for AppFont**

```kotlin
import com.peng.markdownviewer.data.AppFont
```

- [ ] **Step 2: Add appFont StateFlow after fontSize**

```kotlin
val appFont = repository.appFont.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = AppFont.SERIF
)
```

- [ ] **Step 3: Add setAppFont method after setFontSize**

```kotlin
fun setAppFont(font: AppFont) {
    viewModelScope.launch {
        repository.setAppFont(font)
    }
}
```

- [ ] **Step 4: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/ThemeViewModel.kt
git commit -m "feat(font): add appFont StateFlow to ThemeViewModel"
```

## Chunk 2: UI Theme Layer

### Task 3: Convert Type.kt — remove SerifFontFamily, make typography a function, add extensions

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/Type.kt`

- [ ] **Step 1: Add imports and AppFont extension properties**

Add at top after existing imports:
```kotlin
import android.graphics.Typeface
import com.peng.markdownviewer.data.AppFont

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

- [ ] **Step 2: Remove SerifFontFamily val and convert AppTypography to function**

Remove:
```kotlin
val SerifFontFamily = FontFamily.Serif

val AppTypography = Typography(
```

Replace with:
```kotlin
fun appTypography(fontFamily: FontFamily = FontFamily.Serif) = Typography(
```

Then replace all `fontFamily = SerifFontFamily` with `fontFamily = fontFamily` inside the function body (12 occurrences in all TextStyle definitions).

- [ ] **Step 3: Build — expect errors in Theme.kt and MarkdownTheme.kt**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: Compilation errors (Theme.kt references `AppTypography` val, MarkdownTheme.kt references `SerifFontFamily`)

- [ ] **Step 4: Commit (WIP, fixes in next tasks)**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/Type.kt
git commit -m "feat(font): convert AppTypography to function with fontFamily parameter"
```

### Task 4: Update Theme.kt to use appTypography function

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/Theme.kt`

- [ ] **Step 1: Add import for AppFont and fontFamily extension**

```kotlin
import com.peng.markdownviewer.data.AppFont
```

- [ ] **Step 2: Collect appFont from ViewModel and pass to appTypography**

In `AppTheme`, after `val themeMode by themeViewModel.themeMode.collectAsState()`, add:
```kotlin
val appFont by themeViewModel.appFont.collectAsState()
```

Change:
```kotlin
typography = AppTypography,
```
to:
```kotlin
typography = appTypography(appFont.fontFamily),
```

- [ ] **Step 3: Build — may still fail due to MarkdownTheme.kt**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/Theme.kt
git commit -m "feat(font): wire appFont into AppTheme typography"
```

### Task 5: Update MarkdownTheme.kt — add fontFamily parameter, remove SerifFontFamily

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt`

- [ ] **Step 1: Add fontFamily parameter to appMarkdownTypography**

Change signature from:
```kotlin
fun appMarkdownTypography(baseFontSize: TextUnit = 16.sp): MarkdownTypography {
```
to:
```kotlin
fun appMarkdownTypography(baseFontSize: TextUnit = 16.sp, fontFamily: FontFamily = FontFamily.Serif): MarkdownTypography {
```

- [ ] **Step 2: Replace all SerifFontFamily references with fontFamily parameter**

Replace all 10 occurrences of `fontFamily = SerifFontFamily` with `fontFamily = fontFamily` in h1-h6, text, paragraph, quote, ordered, bullet, list. Keep `code` and `inlineCode` as `FontFamily.Monospace`.

- [ ] **Step 3: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt
git commit -m "feat(font): add fontFamily parameter to appMarkdownTypography"
```

## Chunk 3: Screen Layer

### Task 6: Update MarkdownContent.kt to pass fontFamily

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt`

- [ ] **Step 1: Import AppFont and fontFamily extension**

```kotlin
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.ui.theme.fontFamily
```

- [ ] **Step 2: Collect appFont from ThemeViewModel**

After `val fontSize by themeViewModel.fontSize.collectAsState()`, add:
```kotlin
val appFont by themeViewModel.appFont.collectAsState()
```

- [ ] **Step 3: Pass fontFamily to appMarkdownTypography**

Change:
```kotlin
typography = appMarkdownTypography(baseFontSize = fontSize.markdownSp.sp),
```
to:
```kotlin
typography = appMarkdownTypography(baseFontSize = fontSize.markdownSp.sp, fontFamily = appFont.fontFamily),
```

- [ ] **Step 4: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt
git commit -m "feat(font): pass appFont to Markdown typography"
```

### Task 7: Update ViewerScreen.kt PlainText typeface

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Import AppFont and typeface extension**

```kotlin
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.ui.theme.typeface
```

- [ ] **Step 2: Collect appFont from ThemeViewModel**

After `val fontSize by themeViewModel.fontSize.collectAsState()` (line 104), add:
```kotlin
val appFont by themeViewModel.appFont.collectAsState()
```

- [ ] **Step 3: Update PlainText AndroidView factory and update lambdas**

In `factory` (line 384), change:
```kotlin
typeface = Typeface.MONOSPACE
```
to:
```kotlin
typeface = appFont.typeface
```

In `update` (after line 396), add:
```kotlin
textView.typeface = appFont.typeface
```

- [ ] **Step 4: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat(font): apply appFont typeface to PlainText view"
```

### Task 8: Add font selector to SettingsScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt`

- [ ] **Step 1: Add import for AppFont**

```kotlin
import com.peng.markdownviewer.data.AppFont
```

- [ ] **Step 2: Collect appFont state**

After `val fontSize by themeViewModel.fontSize.collectAsState()` (line 46), add:
```kotlin
val appFont by themeViewModel.appFont.collectAsState()
```

- [ ] **Step 3: Add font selector UI after the font size section**

After the existing `SingleChoiceSegmentedButtonRow` block (after line 113), add:

```kotlin
Spacer(modifier = Modifier.height(24.dp))

SectionHeader("字体")

SingleChoiceSegmentedButtonRow(
    modifier = Modifier.fillMaxWidth()
) {
    AppFont.entries.forEachIndexed { index, font ->
        SegmentedButton(
            selected = appFont == font,
            onClick = { themeViewModel.setAppFont(font) },
            shape = SegmentedButtonDefaults.itemShape(
                index = index,
                count = AppFont.entries.size
            )
        ) {
            Text(font.displayName)
        }
    }
}
```

- [ ] **Step 4: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt
git commit -m "feat(font): add font selector to SettingsScreen"
```

### Task 9: Final build verification and push

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Push all commits**

```bash
git push
```
