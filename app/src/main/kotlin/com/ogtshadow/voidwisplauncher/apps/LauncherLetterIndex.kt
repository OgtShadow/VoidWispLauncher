package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class LetterPosition(
    val letter: String,
    val appIndex: Int
)

@Composable
fun LauncherLetterIndex(
    apps: List<LauncherApp>,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val positions = remember(apps) {
        apps.mapIndexed { index, app -> LetterPosition(app.sectionLetter, index) }
            .distinctBy { it.letter }
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var activeY by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableIntStateOf(0) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var hideJob by remember { mutableStateOf<Job?>(null) }

    Box(
        modifier = modifier
            .width(28.dp)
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

                    if (selected.appIndex != lastAppIndex) {
                        lastAppIndex = selected.appIndex
                        scrollJob?.cancel()
                        scrollJob = scope.launch {
                            listState.scrollToItem(selected.appIndex)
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
                            delay(650)
                            activeLetter = null
                        }
                    },
                    onDragCancel = {
                        hideJob = scope.launch {
                            delay(650)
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
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            positions.forEach { position ->
                Text(
                    text = position.letter,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        activeLetter?.let { letter ->
            Box(
                modifier = Modifier
                    .offset {
                        val bubbleSizePx = with(density) { 40.dp.roundToPx() }
                        val y = (activeY - bubbleSizePx / 2f)
                            .coerceIn(0f, (railHeightPx - bubbleSizePx).coerceAtLeast(0).toFloat())
                        IntOffset(
                            x = with(density) { 32.dp.roundToPx() },
                            y = y.roundToInt()
                        )
                    }
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
