package com.m3u.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.m3u.i18n.R
import com.m3u.smartphone.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Screens publish actions such as "Sort" through Metadata.actions. On the main tabs the search
 * app bar used to show a decorative "more" icon with no action, so those actions could not be
 * reached on a phone. They must be real buttons next to the search field.
 */
class ScreenActionsReachableTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun favouritesSortActionIsAClickableButton() {
        val favourites = context.getString(R.string.ui_destination_favourite)
        val sort = context.getString(R.string.ui_sort)

        composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescription(favourites)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(favourites).performClick()

        composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescription(sort)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        val sortNode = composeRule.onNodeWithContentDescription(sort).fetchSemanticsNode()
        assertTrue(
            "The sort action must be clickable",
            sortNode.config.contains(SemanticsActions.OnClick),
        )
    }

    private companion object {
        const val UI_TIMEOUT_MILLIS = 10_000L
    }
}
