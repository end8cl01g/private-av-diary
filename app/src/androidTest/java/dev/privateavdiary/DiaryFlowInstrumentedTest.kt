package dev.privateavdiary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiaryFlowInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun createFavoriteSearchArchiveAndClipTabs() {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("addEntryButton").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("storyTray").assertIsDisplayed()
        composeRule.onNodeWithTag("addEntryButton").performClick()
        composeRule.onNodeWithTag("titleInput").performTextInput("E2E 私人日記")
        composeRule.onNodeWithTag("noteInput").performTextInput("離線保存測試")
        composeRule.onNodeWithTag("saveEntryButton").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("E2E 私人日記").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("E2E 私人日記").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("timelineList").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("珍藏").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("已珍藏 · 只有你看到").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("searchTab").performClick()
        composeRule.onNodeWithTag("searchInput").performTextInput("E2E")
        composeRule.onNodeWithTag("searchGrid").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("已珍藏").assertIsDisplayed()

        composeRule.onNodeWithTag("archiveTab").performClick()
        composeRule.onNodeWithTag("archiveGrid").assertIsDisplayed()

        composeRule.onNodeWithTag("clipsTab").performClick()
        composeRule.onNodeWithTag("clipsPager").assertIsDisplayed()

        composeRule.onNodeWithTag("homeTab").performClick()
        composeRule.onNodeWithTag("timelineList").assertIsDisplayed()
    }
}
