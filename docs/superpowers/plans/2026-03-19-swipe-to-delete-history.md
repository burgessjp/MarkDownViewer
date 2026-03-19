# 历史记录滑动删除 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the X delete button on history items with swipe-to-reveal delete button using AnchoredDraggable.

**Architecture:** Single-file change to `HistoryScreen.kt`. Wrap each `HistoryItem` in a `SwipeableHistoryItem` composable that uses `AnchoredDraggable` to manage horizontal drag, revealing a red delete button underneath. Track which item is currently expanded to auto-close others.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Compose Foundation AnchoredDraggable API

---

## File Structure

- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`
  - Add `SwipeableHistoryItem` composable (swipe wrapper with AnchoredDraggable)
  - Add `DeleteBackground` composable (red background with trash icon)
  - Modify `HistoryItem` to remove `onDelete` param and X button
  - Modify `HistoryScreen` LazyColumn to use `SwipeableHistoryItem` with AnimatedVisibility

No new files needed.

---

## Chunk 1: Implementation

### Task 1: Add DragAnchors enum and SwipeableHistoryItem composable

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`

- [ ] **Step 1: Add required imports to HistoryScreen.kt**

Add these imports at the top of the file:

```kotlin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
```

- [ ] **Step 2: Add DragAnchors enum**

Add above the `HistoryScreen` function:

```kotlin
private enum class DragAnchors { Start, End }
```

- [ ] **Step 3: Add DeleteBackground composable**

Add after the `DragAnchors` enum:

```kotlin
@Composable
private fun DeleteBackground(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0xFFE53935))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除",
                tint = Color.White
            )
            Text(
                text = "删除",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
```

- [ ] **Step 4: Add SwipeableHistoryItem composable**

Add after `DeleteBackground`:

```kotlin
@Composable
private fun SwipeableHistoryItem(
    record: HistoryRecord,
    onClick: () -> Unit,
    onDelete: (String) -> Unit,
    expandedUri: String?,
    onExpandedChange: (String?) -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    val density = LocalDensity.current
    val actionSizePx = with(density) { 72.dp.toPx() }
    val scope = rememberCoroutineScope()

    val anchoredDraggableState = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.Start,
            anchors = DraggableAnchors {
                DragAnchors.Start at 0f
                DragAnchors.End at -actionSizePx
            },
            positionalThreshold = { distance -> distance * 0.5f },
            velocityThreshold = { with(density) { 125.dp.toPx() } },
            snapAnimationSpec = tween(),
            decayAnimationSpec = exponentialDecay()
        )
    }

    // Auto-close when another item is expanded
    LaunchedEffect(expandedUri) {
        if (expandedUri != record.uri && anchoredDraggableState.currentValue == DragAnchors.End) {
            anchoredDraggableState.animateTo(DragAnchors.Start)
        }
    }

    // Notify parent when this item expands or closes
    LaunchedEffect(anchoredDraggableState.currentValue) {
        when (anchoredDraggableState.currentValue) {
            DragAnchors.End -> onExpandedChange(record.uri)
            DragAnchors.Start -> if (expandedUri == record.uri) onExpandedChange(null)
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = shrinkVertically(animationSpec = tween(300))
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Background: delete button, right-aligned
            DeleteBackground(
                onClick = {
                    visible = false
                    scope.launch {
                        delay(300)
                        onDelete(record.uri)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(72.dp)
                    .fillMaxHeight()
            )

            // Foreground: history item + divider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(anchoredDraggableState.requireOffset().roundToInt(), 0) }
                    .anchoredDraggable(anchoredDraggableState, Orientation.Horizontal)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable {
                        if (anchoredDraggableState.currentValue == DragAnchors.End) {
                            scope.launch { anchoredDraggableState.animateTo(DragAnchors.Start) }
                        } else {
                            onClick()
                        }
                    }
            ) {
                HistoryItem(record = record)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
```

- [ ] **Step 5: Commit new composables**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat: add SwipeableHistoryItem with AnchoredDraggable"
```

---

### Task 2: Modify HistoryItem to remove delete button

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt:133-174`

- [ ] **Step 1: Update HistoryItem signature and remove X button**

Replace the entire `HistoryItem` composable with:

```kotlin
@Composable
private fun HistoryItem(
    record: HistoryRecord
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = DateUtils.getRelativeTimeSpanString(
                    record.timestamp,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
                ).toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "refactor: remove delete button from HistoryItem"
```

---

### Task 3: Wire up SwipeableHistoryItem in LazyColumn

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt:114-128`

- [ ] **Step 1: Add expandedUri state and replace LazyColumn items block**

In `HistoryScreen`, add state before the `Scaffold`:

```kotlin
var expandedUri by remember { mutableStateOf<String?>(null) }
```

Replace the `LazyColumn` block (lines 115-128) with:

```kotlin
LazyColumn(
    modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
) {
    items(historyRecords, key = { it.uri }) { record ->
        SwipeableHistoryItem(
            record = record,
            onClick = { onOpenRecord(record) },
            onDelete = onDeleteRecord,
            expandedUri = expandedUri,
            onExpandedChange = { expandedUri = it }
        )
    }
}
```

- [ ] **Step 2: Remove unused import for `Icons.Default.Close`**

Remove this import line:

```kotlin
import androidx.compose.material.icons.filled.Close
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat: wire SwipeableHistoryItem into LazyColumn with auto-close"
```

---

### Task 4: Build and verify

- [ ] **Step 1: Build the project**

```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Fix any compilation errors if needed**

- [ ] **Step 3: Final commit if any fixes were made**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "fix: resolve compilation issues in swipe-to-delete"
```
