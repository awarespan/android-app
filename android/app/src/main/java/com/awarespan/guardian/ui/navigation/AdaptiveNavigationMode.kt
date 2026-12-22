package com.awarespan.guardian.ui.navigation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Navigation presentation follows the available app window, not the physical device category. */
enum class AdaptiveNavigationMode { COMPACT, MEDIUM, EXPANDED }

fun adaptiveNavigationModeForWidth(width: Dp): AdaptiveNavigationMode = when {
    width < 600.dp -> AdaptiveNavigationMode.COMPACT
    width < 840.dp -> AdaptiveNavigationMode.MEDIUM
    else -> AdaptiveNavigationMode.EXPANDED
}
