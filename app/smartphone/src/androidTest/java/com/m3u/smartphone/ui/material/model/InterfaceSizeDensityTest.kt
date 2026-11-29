package com.m3u.smartphone.ui.material.model

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.m3u.core.foundation.util.compose.scaledDensity
import com.m3u.smartphone.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InterfaceSizeDensityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val scale = mutableStateOf(1f)

    private fun showProbe() {
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                val base = Density(density = 2f, fontScale = 1f)
                CompositionLocalProvider(
                    LocalDensity provides scaledDensity(base, scale.value)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .testTag(PROBE_TAG)
                    )
                }
            }
        }
    }

    @Test
    fun theSameDpSizeGrowsInPixelsWithTheInterfaceScale() {
        showProbe()
        assertEquals(200, probeWidthPx())

        composeRule.runOnUiThread { scale.value = 1.3f }
        assertEquals(260, probeWidthPx())
    }

    private fun probeWidthPx(): Int =
        composeRule.onNodeWithTag(PROBE_TAG).fetchSemanticsNode().size.width

    private companion object {
        const val PROBE_TAG = "interface-size-probe"
    }
}
