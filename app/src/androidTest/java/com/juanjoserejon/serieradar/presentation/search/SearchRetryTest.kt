package com.juanjoserejon.serieradar.presentation.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.juanjoserejon.serieradar.MainActivity
import com.juanjoserejon.serieradar.R
import com.juanjoserejon.serieradar.testing.FakeTvShowRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.android.get

@RunWith(AndroidJUnit4::class)
class SearchRetryTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun givenConnectionError_whenPressingRetry_thenShowsResultsForSameQuery() {
        // Given
        val query = "The Office"
        val activity = composeRule.activity
        val repository = activity.get<FakeTvShowRepository>()
        val searchField = composeRule.onNode(hasSetTextAction())
        val errorMessage = activity.getString(R.string.tvmaze_error_connection)
        val error = composeRule.onNodeWithText(errorMessage)
        val retry = composeRule.onNodeWithText(activity.getString(R.string.retry))
        val result = hasText(query) and hasText("2005") and hasClickAction()

        repository.setNextSearchFailure(enabled = true)
        try {
            searchField.performTextInput(query)
            composeRule.waitUntilAtLeastOneExists(hasText(errorMessage), timeoutMillis = 5_000)
            error.assertIsDisplayed()
            retry.assertIsDisplayed()
            searchField.assertTextContains(query)

            // When
            retry.performClick()

            // Then
            composeRule.waitUntilAtLeastOneExists(result, timeoutMillis = 5_000)
            composeRule.onNode(result).assertIsDisplayed()
            searchField.assertTextContains(query)
            error.assertDoesNotExist()
            retry.assertDoesNotExist()
        } finally {
            repository.setNextSearchFailure(enabled = false)
        }
    }
}
