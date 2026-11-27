package com.m3u.smartphone.ui.material.components

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.m3u.i18n.R.string
import com.m3u.smartphone.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SecretTextFieldTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val value = mutableStateOf("")

    private fun showField() {
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                MaterialTheme {
                    Surface {
                        SecretTextField(
                            value = value.value,
                            onValueChange = { value.value = it },
                            label = { Text("Password") },
                        )
                    }
                }
            }
        }
    }

    private val field get() = composeRule.onNode(hasSetTextAction())

    @Test
    fun typedTextReachesTheCallerAndStaysHidden() {
        showField()
        field.performTextInput("hunter2")
        composeRule.waitForIdle()

        assertEquals("hunter2", value.value)
        // Accessibility always gets the real text with the password flag; the screen shows dots.
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        composeRule.onNode(hasContentDescription(context.getString(string.ui_show_secret)))
            .assertExists()
    }

    @Test
    fun theRevealButtonShowsAndHidesThePassword() {
        value.value = "hunter2"
        showField()

        composeRule.onNode(hasContentDescription(context.getString(string.ui_show_secret)))
            .performClick()
        field.assert(hasText("hunter2"))

        composeRule.onNode(hasContentDescription(context.getString(string.ui_hide_secret)))
            .performClick()
        composeRule.onNode(hasContentDescription(context.getString(string.ui_show_secret)))
            .assertExists()
    }

    @Test
    fun aValueSetFromOutsideAppearsInTheField() {
        showField()
        composeRule.onNode(hasContentDescription(context.getString(string.ui_show_secret)))
            .performClick()

        composeRule.runOnUiThread { value.value = "prefilled" }
        composeRule.waitForIdle()

        field.assert(hasText("prefilled"))
    }
}
