package com.ogtshadow.voidwisplauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object LauncherColors {
    val background = Color(0xFF000000)
    val panelBackground = background.copy(alpha = 0.85f)
    val transparent = Color.Transparent
    val surface = Color(0xFF0D0D0D)
    val textPrimary = Color(0xFFEAEAEA)
    val textSecondary = Color(0xFF9E9E9E)
    val textMuted = Color(0xFF787878)
    val divider = Color(0xFF222222)
    val error = Color(0xFFFF6B7A)
}

object LauncherSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

object LauncherDimensions {
    val expandedHeaderHeight = 176.dp
    val collapsedHeaderHeight = 84.dp
    val thumbZoneHeight = 112.dp
    val searchPullThreshold = 72.dp
    val backgroundGridStep = 56.dp
    val menuCornerRadius = 12.dp
    val dialogCornerRadius = 24.dp
    val letterRailWidth = 48.dp
    val letterBubbleSize = 40.dp
    val letterBubbleOffset = 32.dp
    val dockHeight = 112.dp
    val dockPlacementHeight = 148.dp
    val dockPageIndicatorHeight = 24.dp
    val dockPageIndicatorTouchHeight = 48.dp
    val dockPageIndicatorSize = 6.dp
    val dockPageIndicatorSpacing = 6.dp
    val dockSlotSize = 64.dp
    val dockIconSize = 48.dp
    // Intentionally below the normal touch-target size for a denser list. Applies to every row
    // inside the app/search-results list (apps, launcher actions), nothing outside it.
    val appListCompactRowMinHeight = 36.dp
    val dockSlotDialogMaxHeight = 360.dp
    val appSelectionDialogMaxHeight = 420.dp
    val searchUnderline = 1.dp
    val searchUnderlineFocused = 2.dp
    val dividerThickness = 1.dp
    // Keeps one long past query from filling the whole suggestions row.
    val searchSuggestionMaxWidth = 160.dp
    val iconStroke = 1.5.dp
    val iconSize = 24.dp
    val weatherWidgetIconSize = 12.dp
    // Keeps the icons of the daily forecast in one column, whatever the temperatures.
    val weatherDayTemperaturesMinWidth = 72.dp
    // Same deliberate exception as the widget weather icon: tiny icons in the search category rail.
    val categoryRailIconSize = 12.dp
    val categoryRailActiveMarkerWidth = 2.dp
    val minimumTouchTarget = 48.dp
    const val headerWindowWidthFraction = 0.6f
    const val headerWindowCenterHeightFraction = 0.15f
    const val headerDateZoneFraction = 0.5f
    const val appWindowWidthFraction = 0.9f
    const val appWindowInitialHeightFraction = 0.5f
    const val appWindowCollapsedScale = 0.8f
    const val oledPixelShift = 2
    const val orbitCount = 5
    const val orbitCenterXFraction = 0.82f
    const val orbitCenterYFraction = 0.28f
    const val orbitBaseRadiusFraction = 0.12f
    const val orbitLineOffsetFraction = 0.65f
}

object LauncherTypography {
    private val systemSans = FontFamily.SansSerif

    val clock = TextStyle(
        fontFamily = systemSans,
        fontSize = 80.sp,
        lineHeight = 88.sp,
        fontWeight = FontWeight.ExtraLight,
        fontFeatureSettings = "tnum"
    )
    val title = TextStyle(
        fontFamily = systemSans,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Light
    )
    val appName = TextStyle(
        fontFamily = systemSans,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Light
    )
    val body = TextStyle(
        fontFamily = systemSans,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal
    )
    val label = TextStyle(
        fontFamily = systemSans,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    )

    /** [label] z cyframi o stałej szerokości — temperatura w widgecie nie „skacze” przy zmianie. */
    val labelTabular = label.copy(fontFeatureSettings = "tnum")
}

object LauncherMotion {
    const val fastMillis = 100
    const val normalMillis = 220
    const val slowMillis = 320
    const val letterIndexHideMillis = 650L
    const val oledPixelShiftIntervalMillis = 5 * 60 * 1000L
}
