package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

private enum class SwipeAnchor { Closed, Open }

// 卡片右侧删除键宽度
private val DeleteWidth = 80.dp

/**
 * 左滑露出右侧红色"删除"键的单键滑动行。点击删除键触发 [onDelete]。
 *
 * 关键点 1：前景层 modifier 链中 `.offset` 必须放在 `.background` **之前**。
 * Modifier 按链顺序由外向内层层包裹——若 background 写在 offset 之前，填充
 * 会铺满整行且不随滑动平移，Open 态下依然盖住右侧 80dp 的红色删除键，
 * 表现为"按钮能点但看不见"。
 *
 * 关键点 2：圆角渗红的根治。外层 IosGroupedCard 用 RoundedCornerShape(10.dp) 裁剪整张卡片。
 * 若红色背景用 `matchParentSize().background(error)` 铺满整行，红色会延伸到卡片矩形的最外圈，
 * 圆角弧线（弧线与直角之间的新月形）处的红色既不会被前景覆盖、也不会被卡片 clip 裁掉，
 * 抗锯齿混出淡粉细线——给红色或前景再加相同半径的 clip 无效，两个独立 clip 节点的抗锯齿
 * 弧线无法逐像素对齐。
 *
 * 解法：红色用 `drawBehind` **只绘制右侧 [DeleteWidth] 的矩形**，且在该矩形外缩进圆角半径、
 * 上下/左侧各 1px 留出安全余量后再填充。这样卡片圆角弧线区域根本没有红色像素参与绘制，
 * 父 clip 抗锯齿混色只是「前景卡片色 × 页面背景」，彻底无红边。红色通过 matchParentSize
 * 撑满整行高度，删除键上下铺满 item。
 *
 * 注意：不能在 composition 期间读 `state.requireOffset()`（首帧 NaN 会崩）；本实现只在
 * `.offset { }` 的 place 阶段 lambda 里读取，安全。
 */
@Composable
fun SwipeToDeleteRow(
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val deleteWidthPx = with(density) { DeleteWidth.toPx() }
    val errorColor = MaterialTheme.colorScheme.error
    // foundation 1.10.5 的 AnchoredDraggableState 公共构造函数不再接收
    // positionalThreshold/velocityThreshold/snapAnimationSpec 等参数（decay 相关 API
    // 已不可用）。阈值由 AnchoredDraggableNode 内部用 AnchoredDraggableDefaults 兜底。
    val state = remember { AnchoredDraggableState<SwipeAnchor>(SwipeAnchor.Closed) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged {
                state.updateAnchors(
                    DraggableAnchors {
                        SwipeAnchor.Closed at 0f
                        SwipeAnchor.Open at -deleteWidthPx
                    },
                    SwipeAnchor.Closed,
                )
            },
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        // 背景：仅当前景发生偏移（offset < 0）时才在右侧 DeleteWidth 区域填充红色，
        // 且向内缩进 1px 安全余量避开卡片圆角弧线。关闭态不画红色，圆角处底层是前景
        // 卡片色，父 clip 抗锯齿混色不含红，彻底杜绝渗红边；红色也避开右上/右下圆角。
        // drawBehind 的 lambda 在 draw 阶段执行，可安全读取 state.offset（非 require，
        // 首帧 NaN 时判断为不画红）。整层 matchParentSize 撑满行高，删除键上下铺满。
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    if (state.offset < 0f && !state.offset.isNaN()) {
                        redDeleteBackground(deleteWidthPx, errorColor)
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .width(DeleteWidth)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onDelete,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onError,
                    )
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError,
                    )
                }
            }
        }
        // 前景：跟随滑动。必须有不透明背景，否则关闭态会透出底层红色删除区。
        // .offset 必须在 .background 之前：这样填充才会随偏移一起平移，
        // 关闭态盖住红色、Open 态让出右侧删除键。
        // fillMaxWidth 参与测量、撑开整行高度；不自带 clip，圆角由外层 IosGroupedCard 统一裁剪。
        // 背景色取 surfaceContainerLow（卡片底色），消除圆角处色差。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(x = state.requireOffset().toInt(), y = 0) }
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .anchoredDraggable(state, Orientation.Horizontal),
        ) {
            content()
        }
    }
}

/** 缩进 1px 安全余量后填充右侧红色删除区，避开卡片圆角弧线。 */
private fun DrawScope.redDeleteBackground(deleteWidthPx: Float, color: androidx.compose.ui.graphics.Color) {
    val safe = 1f
    val right = size.width
    val left = right - deleteWidthPx
    drawRect(
        color = color,
        topLeft = Offset(x = left + safe, y = safe),
        size = Size(width = deleteWidthPx - safe * 2, height = size.height - safe * 2),
    )
}
