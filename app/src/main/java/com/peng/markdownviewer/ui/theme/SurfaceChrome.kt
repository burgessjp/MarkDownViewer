package com.peng.markdownviewer.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppChromeConfig(
    val isDark: Boolean = false,
    val pureBlack: Boolean = false,
    val floatingGlass: Boolean = true,
)

val LocalAppChromeConfig = compositionLocalOf { AppChromeConfig() }

/** 统一的弹簧动效规格（对标 120Hz 临界阻尼 / 轻弹性）。 */
object AppMotion {
    fun <T> springStandard() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> springSnappy() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> springBouncy() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium,
    )
}

/** 统一大圆角规格。 */
object AppShapes {
    val Card = RoundedCornerShape(22.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val FloatingSheet = RoundedCornerShape(28.dp)
    val Pill = RoundedCornerShape(50)
}

/**
 * 悬浮毛玻璃表面：用于文档库底部 Dock、查看器悬浮胶囊与浮层。
 * 开启毛玻璃时使用轻半透明表面 + 细高光边 + 弥散阴影；
 * 关闭时降级为高不透明度浮层底 + hairline 描边，保持长文滚动零额外 GPU 负担。
 */
@Composable
fun FloatingGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AppShapes.Pill,
    shadowElevation: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    val chrome = LocalAppChromeConfig.current
    val useTranslucent = chrome.floatingGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val containerColor = if (useTranslucent) {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (chrome.isDark) 0.92f else 0.95f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val borderColor = if (useTranslucent) {
        if (chrome.isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        }
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val shadowTint = if (chrome.isDark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        Color.Black.copy(alpha = 0.16f)
    }

    Surface(
        modifier = modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowTint,
            spotColor = shadowTint,
        ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(0.75.dp, borderColor),
        content = content,
    )
}

/** Apple 风格按压微缩弹簧反馈。 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.965f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = AppMotion.springSnappy(),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
