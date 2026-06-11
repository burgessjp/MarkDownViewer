package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class FloatingAction(
    val icon: @Composable () -> Unit,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun FloatingActionBar(
    actions: List<FloatingAction>,
    modifier: Modifier = Modifier,
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isSurfaceDark = surfaceColor.red + surfaceColor.green + surfaceColor.blue < 1.5f

    val barBackgroundColor = if (isSurfaceDark) {
        Color(0xFF1C1C1E).copy(alpha = 0.85f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val dividerColor = if (isSurfaceDark) {
        Color.White.copy(alpha = 0.1f)
    } else {
        Color.Black.copy(alpha = 0.1f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(RoundedCornerShape(26.dp))
            .background(barBackgroundColor)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEachIndexed { index, action ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .background(dividerColor)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp, 44.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = action.onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.size(18.dp)) {
                                action.icon()
                            }
                        }
                        Text(
                            text = action.label,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 10.sp,
                        )
                    }
                }
            }
        }
    }
}
