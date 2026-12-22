package com.awarespan.guardian.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.awarespan.guardian.ui.navigation.AwarespanNavDestination.Dashboard
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResponsiveNavigationChromeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactBottomNavigationRendersAndCaptures() {
        composeRule.setContent {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SipBottomNavigationBar(
                    navController = rememberNavController(),
                    selectedDestination = Dashboard,
                )
            }
        }

        composeRule.onNodeWithTag("nav-bottom-bar").assertExists()
        composeRule.onNodeWithText("FEED").assertExists()
        composeRule.waitForIdle()
        captureScreenshot("compact-bottom-bar.png")
    }

    @Test
    fun mediumNavigationRailRendersAndCaptures() {
        composeRule.setContent {
            SipSideNavigation(
                navController = rememberNavController(),
                selectedDestination = Dashboard,
                expanded = false,
            )
        }

        composeRule.onNodeWithTag("nav-rail-medium").assertExists()
        composeRule.onNodeWithText("NODES").assertExists()
        composeRule.waitForIdle()
        captureScreenshot("medium-navigation-rail.png")
    }

    @Test
    fun expandedSidebarRendersAndCaptures() {
        composeRule.setContent {
            SipSideNavigation(
                navController = rememberNavController(),
                selectedDestination = Dashboard,
                expanded = true,
            )
        }

        composeRule.onNodeWithTag("nav-sidebar-expanded").assertExists()
        composeRule.onNodeWithText("AWARESPAN").assertExists()
        composeRule.onNodeWithText("SETTINGS").assertExists()
        composeRule.waitForIdle()
        captureScreenshot("expanded-sidebar.png")
    }

    private fun captureScreenshot(fileName: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val outputDirectory = context.getExternalFilesDir("adaptive-ui-smoke")
            ?: context.filesDir.resolve("adaptive-ui-smoke")
        outputDirectory.mkdirs()

        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(outputDirectory, fileName)).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
