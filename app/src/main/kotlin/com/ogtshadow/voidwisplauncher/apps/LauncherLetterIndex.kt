package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherMotion
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

@Composable
fun LauncherLetterIndex(
    frequentApps: List<LauncherApp>,
    otherApps: List<LauncherApp>,
    otherExpanded: Boolean,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val positions = remember(frequentApps, otherApps, otherExpanded) {
        letterIndexPositions(
            frequentLetters = frequentApps.map(LauncherApp::sectionLetter),
            otherLetters = otherApps.map(LauncherApp::sectionLetter),
            otherExpanded = otherExpanded
        )
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var activeY by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableIntStateOf(0) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var hideJob by remember { mutableStateOf<Job?>(null) }
    val visiblePositions = remember(positions, railHeightPx, density) {
        val paddingPx = with(density) { LauncherSpacing.s.toPx() }
        val labelHeightPx = with(density) { LauncherTypography.label.lineHeight.toPx() }
        val capacity = ((railHeightPx - 2 * paddingPx) / labelHeightPx)
            .toInt().coerceIn(0, positions.size)
        when {
            capacity == 0 -> emptyList()
            capacity == 1 -> positions.take(1)
            else -> List(capacity) { index ->
                positions[index * (positions.size - 1) / (capacity - 1)]
            }
        }
    }

    Box(
        modifier = modifier
            .width(LauncherDimensions.letterRailWidth)
            .fillMaxHeight()
            .onSizeChanged { railHeightPx = it.height }
            .pointerInput(positions) {
                var lastAppIndex = -1

                fun selectAt(y: Float) {
                    if (positions.isEmpty() || size.height == 0) return

                    val boundedY = y.coerceIn(0f, size.height.toFloat())
                    val selectedIndex = (
                        boundedY / size.height * positions.size
                        ).toInt().coerceIn(0, positions.lastIndex)
                    val selected = positions[selectedIndex]
                    activeLetter = selected.letter
                    activeY = boundedY

                    if (selected.itemIndex != lastAppIndex) {
                        lastAppIndex = selected.itemIndex
                        scrollJob?.cancel()
                        scrollJob = scope.launch {
                            listState.scrollToItem(selected.itemIndex)
                        }
                    }
                }

                detectDragGestures(
                    onDragStart = { position ->
                        hideJob?.cancel()
                        lastAppIndex = -1
                        selectAt(position.y)
                    },
                    onDragEnd = {
                        hideJob = scope.launch {
                            delay(LauncherMotion.letterIndexHideMillis)
                            activeLetter = null
                        }
                    },
                    onDragCancel = {
                        hideJob = scope.launch {
                            delay(LauncherMotion.letterIndexHideMillis)
                            activeLetter = null
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        selectAt(change.position.y)
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = LauncherSpacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            visiblePositions.forEach { position ->
                Text(
                    text = position.letter,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    style = LauncherTypography.label
                )
            }
        }

        activeLetter?.let { letter ->
            Box(
                modifier = Modifier
                    .offset {
                        val bubbleSizePx = with(density) {
                            LauncherDimensions.letterBubbleSize.roundToPx()
                        }
                        val y = (activeY - bubbleSizePx / 2f)
                            .coerceIn(0f, (railHeightPx - bubbleSizePx).coerceAtLeast(0).toFloat())
                        IntOffset(
                            x = with(density) { LauncherDimensions.letterBubbleOffset.roundToPx() },
                            y = y.roundToInt()
                        )
                    }
                    .size(LauncherDimensions.letterBubbleSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(
                        width = LauncherDimensions.dividerThickness,
                        color = LauncherColors.divider,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = LauncherTypography.body
                )
            }
        }
    }
}
