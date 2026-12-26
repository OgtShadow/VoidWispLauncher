package com.ogtshadow.voidwisplauncher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.search.SearchSectionPosition
import com.ogtshadow.voidwisplauncher.search.activeSearchSection
import com.ogtshadow.voidwisplauncher.search.categoryRailIndexAt
import com.ogtshadow.voidwisplauncher.search.iconResource
import com.ogtshadow.voidwisplauncher.search.labelResource
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherColors
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherSpacing
import kotlinx.coroutines.launch

/**
 * Pasek kategorii wyników w miejscu indeksu liter (docs/done/SEARCH_CATEGORY_RAIL.md).
 *
 * Lista wyników jest odwrócona, więc pierwsza sekcja to najniższa ikona — przy polu i kciuku.
 * Dotknięcie albo przeciągnięcie przewija listę do początku sekcji.
 */
@Composable
fun SearchCategoryRail(
    positions: List<SearchSectionPosition>,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    // Czytane w derivedStateOf: przewijanie przelicza tylko pasek i tylko przy zmianie sekcji.
    val activeSection by remember(positions, listState) {
        derivedStateOf { activeSearchSection(listState.firstVisibleItemIndex, positions) }
    }

    fun scrollTo(position: SearchSectionPosition) {
        scope.launch { listState.scrollToItem(position.itemIndex) }
    }

    Column(
        modifier = modifier
            .width(LauncherDimensions.letterRailWidth)
            .fillMaxHeight()
            .padding(vertical = LauncherSpacing.s)
            .pointerInput(positions) {
                val itemHeightPx = LauncherDimensions.minimumTouchTarget.toPx()
                // Palec nad ostatnią ikoną dalej trzyma ostatnią sekcję.
                fun positionAt(y: Float): SearchSectionPosition? {
                    val index = categoryRailIndexAt(
                        y, size.height.toFloat(), positions.size, itemHeightPx
                    )
                    return if (index == null) positions.lastOrNull() else positions[index]
                }

                var lastScrolled: SearchSectionPosition? = null
                fun selectAt(y: Float) {
                    val position = positionAt(y) ?: return
                    if (position != lastScrolled) {
                        lastScrolled = position
                        scrollTo(position)
                    }
                }

                detectDragGestures(
                    onDragStart = { offset ->
                        lastScrolled = null
                        selectAt(offset.y)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        selectAt(change.position.y)
                    }
                )
            }
            .pointerInput(positions) {
                val itemHeightPx = LauncherDimensions.minimumTouchTarget.toPx()
                detectTapGestures { offset ->
                    // Dotknięcie nad ostatnią ikoną nic nie robi — tam nie ma żadnej sekcji.
                    categoryRailIndexAt(
                        offset.y, size.height.toFloat(), positions.size, itemHeightPx
                    )?.let { index -> scrollTo(positions[index]) }
                }
            },
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        positions.asReversed().forEach { position ->
            val label = stringResource(position.section.labelResource)
            val description = stringResource(R.string.search_section_jump, label)
            CategoryRailItem(
                position = position,
                isActive = position.section == activeSection,
                // Gdy ikony się nie mieszczą (klawiatura, mały ekran), dzielą wysokość po równo.
                modifier = Modifier.weight(1f, fill = false).semantics {
                    contentDescription = description
                    role = Role.Button
                    onClick {
                        scrollTo(position)
                        true
                    }
                }
            )
        }
    }
}

@Composable
private fun CategoryRailItem(
    position: SearchSectionPosition,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = if (isActive) LauncherColors.textPrimary else LauncherColors.textSecondary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(LauncherDimensions.minimumTouchTarget),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LauncherSpacing.xs)
        ) {
            // Po obu stronach ten sam odstęp, żeby ikona nie przesuwała się przy zmianie stanu.
            Spacer(Modifier.width(LauncherDimensions.categoryRailActiveMarkerWidth))
            Icon(
                painter = painterResource(position.section.iconResource),
                contentDescription = null,
                modifier = Modifier.size(LauncherDimensions.categoryRailIconSize),
                tint = tint
            )
            // Stan nie może wynikać z samego koloru — aktywna sekcja ma też kreskę obok ikony.
            Box(
                modifier = Modifier
                    .width(LauncherDimensions.categoryRailActiveMarkerWidth)
                    .height(LauncherDimensions.categoryRailIconSize)
                    .background(if (isActive) LauncherColors.textPrimary else LauncherColors.transparent)
            )
        }
    }
}
