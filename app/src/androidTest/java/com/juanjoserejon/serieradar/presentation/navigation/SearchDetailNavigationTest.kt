package com.juanjoserejon.serieradar.presentation.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.juanjoserejon.serieradar.MainActivity
import com.juanjoserejon.serieradar.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchDetailNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun givenSameTitleMatches_whenOpeningDetailAndGoingBack_thenShowsCorrectShowAndRestoresSearch() {
        // Given
        val query = "The Office"
        val searchField = composeRule.onNode(hasSetTextAction())
        val selectedResult = hasText("2005") and hasClickAction()
        val premiereDate = composeRule.activity.getString(R.string.detail_premiered, "2005-03-24")
        val back = composeRule.activity.getString(R.string.detail_back)

        // When
        searchField.performTextInput(query)
        waitForNode(selectedResult)
        composeRule.onNodeWithText("2001").assertIsDisplayed()
        composeRule.onNode(selectedResult).performClick()

        // Then
        waitForNode(hasText(premiereDate))
        composeRule.onNodeWithText(premiereDate).assertIsDisplayed()

        // When
        composeRule.onNodeWithContentDescription(back).performClick()

        // Then
        waitForNode(hasSetTextAction())
        searchField.assertTextContains(query)
        composeRule.onNodeWithText("2001").assertIsDisplayed()
        composeRule.onNode(selectedResult).assertIsDisplayed()
    }

    private fun waitForNode(
        matcher: SemanticsMatcher,
    ) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
