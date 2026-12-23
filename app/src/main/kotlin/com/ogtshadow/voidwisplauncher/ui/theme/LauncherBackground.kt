package com.ogtshadow.voidwisplauncher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ogtshadow.voidwisplauncher.settings.LauncherBackgroundPattern

@Composable
fun LauncherBackground(
    pattern: LauncherBackgroundPattern,
    modifier: Modifier = Modifier
) {
    val lineColor = LauncherColors.divider

    Canvas(modifier = modifier.fillMaxSize()) {
        val strokeWidth = LauncherDimensions.dividerThickness.toPx()
        when (pattern) {
            LauncherBackgroundPattern.MINIMAL -> Unit

            LauncherBackgroundPattern.GRID -> {
                val step = LauncherDimensions.backgroundGridStep.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = lineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = strokeWidth
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                    y += step
                }
            }

            LauncherBackgroundPattern.ORBITS -> {
                val center = Offset(
                    size.width * LauncherDimensions.orbitCenterXFraction,
                    size.height * LauncherDimensions.orbitCenterYFraction
                )
                val baseRadius = size.minDimension * LauncherDimensions.orbitBaseRadiusFraction
                repeat(LauncherDimensions.orbitCount) { index ->
                    drawCircle(
                        color = lineColor,
                        radius = baseRadius * (index + 1),
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )
                }
                drawLine(
                    color = lineColor,
                    start = Offset(
                        0f,
                        center.y + baseRadius * LauncherDimensions.orbitLineOffsetFraction
                    ),
                    end = Offset(
                        size.width,
                        center.y - baseRadius * LauncherDimensions.orbitLineOffsetFraction
                    ),
                    strokeWidth = strokeWidth
                )
            }
        }
    }
}
