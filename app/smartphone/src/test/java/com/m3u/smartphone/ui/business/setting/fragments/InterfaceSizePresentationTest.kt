package com.m3u.smartphone.ui.business.setting.fragments

import com.m3u.core.foundation.architecture.preferences.UiScale
import com.m3u.i18n.R.string
import kotlin.test.Test
import kotlin.test.assertEquals

class InterfaceSizePresentationTest {
    @Test
    fun `each option has its own label`() {
        assertEquals(
            string.feat_setting_interface_size_small,
            interfaceSizeLabelRes(UiScale.SMALL),
        )
        assertEquals(
            string.feat_setting_interface_size_default,
            interfaceSizeLabelRes(UiScale.DEFAULT),
        )
        assertEquals(
            string.feat_setting_interface_size_large,
            interfaceSizeLabelRes(UiScale.LARGE),
        )
        assertEquals(
            string.feat_setting_interface_size_extra_large,
            interfaceSizeLabelRes(UiScale.EXTRA_LARGE),
        )
    }

    @Test
    fun `the label follows the stored name and invalid names show default`() {
        assertEquals(
            string.feat_setting_interface_size_large,
            interfaceSizeLabelRes(UiScale.fromStored("LARGE")),
        )
        assertEquals(
            string.feat_setting_interface_size_small,
            interfaceSizeLabelRes(UiScale.fromStored("SMALL")),
        )
        assertEquals(
            string.feat_setting_interface_size_default,
            interfaceSizeLabelRes(UiScale.fromStored("medium")),
        )
        assertEquals(
            string.feat_setting_interface_size_default,
            interfaceSizeLabelRes(UiScale.fromStored(null)),
        )
    }
}
