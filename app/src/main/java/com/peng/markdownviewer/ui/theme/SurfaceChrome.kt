package com.peng.markdownviewer.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

@Immutable
data class AppChromeConfig(
    val isDark: Boolean = false,
    val pureBlack: Boolean = false,
    val floatingGlass: Boolean = true,
)

val LocalAppChromeConfig = compositionLocalOf { AppChromeConfig() }

/** 统一的弹簧动效与强调缓动规格（对标 120Hz 临界阻尼 / 轻弹性）。 */
object AppMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)

    fun <T> springStandard() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> springSnappy() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> springBouncy() = spring<T>(
        dampingRatio = 0.66f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> springPop() = spring<T>(
        dampingRatio = 0.52f,
        stiffness = Spring.StiffnessMediumLow,
    )
}

/** 轻量触觉反馈分级辅助（使用系统原生细粒度常量，避免僵硬震动）。 */
object AppHaptics {
    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun click(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun longPress(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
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
 * 支持 focused 聚焦态：描边平滑点亮为主色并微加粗，阴影柔顺抬升。
 */
@Composable
fun FloatingGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AppShapes.Pill,
    shadowElevation: Dp = 6.dp,
    focused: Boolean = false,
    content: @Composable () -> Unit,
) {
    val chrome = LocalAppChromeConfig.current
    val useTranslucent = chrome.floatingGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val containerColor by animateColorAsState(
        targetValue = if (useTranslucent) {
            val alpha = when {
                focused -> if (chrome.isDark) 0.96f else 0.99f
                chrome.isDark -> 0.92f
                else -> 0.95f
            }
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = alpha)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(180),
        label = "glassBg",
    )

    val idleBorder = if (useTranslucent) {
        if (chrome.isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        }
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (chrome.isDark) 0.78f else 0.55f)
        } else {
            idleBorder
        },
        animationSpec = tween(200),
        label = "glassBorderColor",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (focused) 1.5.dp else 0.75.dp,
        animationSpec = AppMotion.springSnappy(),
        label = "glassBorderWidth",
    )

    val animatedElevation by animateDpAsState(
        targetValue = if (focused) shadowElevation + 4.dp else shadowElevation,
        animationSpec = AppMotion.springStandard(),
        label = "glassElevation",
    )

    val shadowTint = if (chrome.isDark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        Color.Black.copy(alpha = if (focused) 0.22f else 0.16f)
    }

    Surface(
        modifier = modifier.shadow(
            elevation = animatedElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowTint,
            spotColor = shadowTint,
        ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(borderWidth, borderColor),
        content = content,
    )
}

/** Apple / FlClash 风格按压回弹反馈。 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.94f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = AppMotion.springBouncy(),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** 悬浮胶囊内圆形图标按钮：按压微缩 + 柔和圆形高亮底色 + 轻触觉。 */
@Composable
fun DockIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 42.dp,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(120),
        label = "dockBtnBg",
    )

    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, targetScale = 0.88f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) {
                AppHaptics.tick(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 收藏星标按钮：点击果冻弹跳 + 颜色渐变 + 轻触觉，供文档库与查看器复用。 */
@Composable
fun AnimatedFavoriteButton(
    isFavorited: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    buttonSize: Dp = 42.dp,
    inactiveTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val popScale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(isFavorited) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (isFavorited) {
            popScale.snapTo(0.72f)
            popScale.animateTo(1.22f, animationSpec = AppMotion.springPop())
            popScale.animateTo(1f, animationSpec = AppMotion.springSnappy())
        } else {
            popScale.snapTo(0.86f)
            popScale.animateTo(1f, animationSpec = AppMotion.springSnappy())
        }
    }

    val tint by animateColorAsState(
        targetValue = if (isFavorited) MaterialTheme.colorScheme.tertiary else inactiveTint,
        animationSpec = tween(220),
        label = "favTint",
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(120),
        label = "favBg",
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .pressScale(interaction, targetScale = 0.88f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) {
                AppHaptics.click(view)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFavorited) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = if (isFavorited) "取消收藏" else "收藏",
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                },
        )
    }
}
