package com.m3u.smartphone.ui.business.setting.fragments

import androidx.annotation.StringRes
import com.m3u.core.foundation.architecture.preferences.UiScale
import com.m3u.i18n.R.string

/** Label shown for each interface size, in the settings row and in the picker. */
@StringRes
internal fun interfaceSizeLabelRes(uiScale: UiScale): Int = when (uiScale) {
    UiScale.SMALL -> string.feat_setting_interface_size_small
    UiScale.DEFAULT -> string.feat_setting_interface_size_default
    UiScale.LARGE -> string.feat_setting_interface_size_large
    UiScale.EXTRA_LARGE -> string.feat_setting_interface_size_extra_large
}
