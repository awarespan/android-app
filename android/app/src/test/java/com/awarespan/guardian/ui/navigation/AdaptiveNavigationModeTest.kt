package com.awarespan.guardian.ui.navigation

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveNavigationModeTest {
    @Test fun compactWindowUsesBottomNavigation() {
        assertEquals(AdaptiveNavigationMode.COMPACT, adaptiveNavigationModeForWidth(599.dp))
        assertEquals(AdaptiveNavigationMode.COMPACT, adaptiveNavigationModeForWidth(320.dp))
    }
    @Test fun mediumWindowUsesNavigationRail() {
        assertEquals(AdaptiveNavigationMode.MEDIUM, adaptiveNavigationModeForWidth(600.dp))
        assertEquals(AdaptiveNavigationMode.MEDIUM, adaptiveNavigationModeForWidth(839.dp))
    }
    @Test fun expandedWindowUsesPersistentSidebar() {
        assertEquals(AdaptiveNavigationMode.EXPANDED, adaptiveNavigationModeForWidth(840.dp))
        assertEquals(AdaptiveNavigationMode.EXPANDED, adaptiveNavigationModeForWidth(1200.dp))
    }
}
