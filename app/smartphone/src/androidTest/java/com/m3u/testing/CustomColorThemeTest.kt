package com.m3u.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.edit
import androidx.test.platform.app.InstrumentationRegistry
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import com.m3u.core.foundation.architecture.preferences.get
import com.m3u.core.foundation.architecture.preferences.settings
import com.m3u.core.foundation.architecture.preferences.themePreferences
import com.m3u.i18n.R.string
import com.m3u.smartphone.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** A color of your own can be created, picked, edited and deleted from Appearance. */
class CustomColorThemeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aCustomColorIsSavedSelectedAndCanBeDeleted() {
        val previous = runBlocking {
            listOf(
                context.settings[PreferencesKeys.COLOR_ARGB],
                context.settings[PreferencesKeys.DARK_MODE],
                context.settings[PreferencesKeys.THEME_STYLE],
                context.settings[PreferencesKeys.THEME_PRESET_ID],
                context.settings[PreferencesKeys.USE_DYNAMIC_COLORS],
                context.settings[PreferencesKeys.FOLLOW_SYSTEM_THEME],
            )
        }
        try {
            runBlocking {
                context.settings.edit {
                    it[PreferencesKeys.USE_DYNAMIC_COLORS] = true
                    it[PreferencesKeys.FOLLOW_SYSTEM_THEME] = false
                }
            }
            openAppearance()
            val custom = context.getString(string.feat_setting_theme_custom)
            scrollThemeListTo(custom)
            composeRule.onNode(hasContentDescription(custom) and hasClickAction()).performClick()
            composeRule.waitUntil(UI_TIMEOUT_MILLIS) { tagExists("color-theme-sheet") }

            composeRule.onNodeWithTag("color-theme-hex").performTextReplacement("#ff60ff")
            composeRule.onNodeWithTag("color-theme-save").performClick()

            val swatch = hasContentDescription(HEX, ignoreCase = true)
            composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
                runBlocking { context.settings.themePreferences().first() }
                    .selection.argb == 0xFFFF60FF.toInt()
            }
            val theme = runBlocking { context.settings.themePreferences().first() }
            assertFalse("picking a color turns Material You off", theme.useDynamicColors)

            // The new swatch may sit outside the visible part of the row.
            scrollThemeListTo(HEX)
            val config = composeRule.onNode(swatch).fetchSemanticsNode().config
            assertTrue(config[SemanticsProperties.Selected])
            assertTrue(
                "your own colors can be edited",
                config.contains(SemanticsActions.OnLongClick),
            )

            composeRule.onNode(swatch).performSemanticsAction(SemanticsActions.OnLongClick)
            composeRule.waitUntil(UI_TIMEOUT_MILLIS) { tagExists("color-theme-sheet") }
            composeRule.onNode(
                hasText(context.getString(string.feat_setting_canvas_delete)) and hasClickAction()
            ).performClick()
            composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
                composeRule.onAllNodes(swatch).fetchSemanticsNodes().isEmpty()
            }
        } finally {
            runBlocking {
                context.settings.edit {
                    it[PreferencesKeys.COLOR_ARGB] = previous[0] as Int
                    it[PreferencesKeys.DARK_MODE] = previous[1] as Boolean
                    it[PreferencesKeys.THEME_STYLE] = previous[2] as Int
                    it[PreferencesKeys.THEME_PRESET_ID] = previous[3] as String
                    it[PreferencesKeys.USE_DYNAMIC_COLORS] = previous[4] as Boolean
                    it[PreferencesKeys.FOLLOW_SYSTEM_THEME] = previous[5] as Boolean
                }
            }
        }
    }

    private fun openAppearance() {
        if (tagExists(THEME_LIST_TAG)) return

        val appearance = hasText(
            context.getString(string.feat_setting_appearance),
            substring = false,
            ignoreCase = true,
        ) and hasClickAction()
        val settings = hasContentDescription(
            context.getString(string.ui_destination_setting),
            substring = false,
            ignoreCase = true,
        ) and hasClickAction()

        waitUntilMatcherExists(appearance or settings)
        if (composeRule.onAllNodes(appearance).fetchSemanticsNodes().isEmpty()) {
            composeRule.onNode(settings).performClick()
        }
        waitUntilMatcherExists(appearance)
        composeRule.onNode(appearance).performClick()
        composeRule.waitUntil(UI_TIMEOUT_MILLIS) { tagExists(THEME_LIST_TAG) }
    }

    private fun scrollThemeListTo(name: String) {
        val target = hasContentDescription(name, ignoreCase = true)
        composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
            runCatching {
                composeRule.onNodeWithTag(THEME_LIST_TAG)
                    .performScrollToNode(target)
            }.isSuccess
        }
        composeRule.waitForIdle()
    }

    private fun waitUntilMatcherExists(matcher: SemanticsMatcher) {
        composeRule.waitUntil(UI_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tagExists(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()


    private companion object {
        const val THEME_LIST_TAG = "appearance-theme-selection-list"
        const val HEX = "#FF60FF"
        const val UI_TIMEOUT_MILLIS = 10_000L
    }
}
