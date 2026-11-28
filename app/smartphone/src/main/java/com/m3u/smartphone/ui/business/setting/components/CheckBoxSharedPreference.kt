package com.m3u.smartphone.ui.business.setting.components

import com.m3u.smartphone.ui.material.components.ListSegment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.m3u.core.foundation.util.basic.sentenceCase
import com.m3u.core.foundation.util.basic.title
import com.m3u.smartphone.ui.material.components.CheckBoxPreference
import com.m3u.smartphone.ui.material.components.SwitchPreference

@Composable
fun CheckBoxSharedPreference(
    title: Int,
    checked: Boolean,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    content: Int? = null,
    segment: ListSegment? = null,
) {
    CheckBoxPreference(
        title = stringResource(title).title(),
        content = content?.let { stringResource(it) }?.sentenceCase(),
        enabled = enabled,
        checked = checked,
        icon = icon,
        onChanged = { newValue ->
            if (newValue != checked) {
                onChanged()
            }
        },
        segment = segment,
        modifier = modifier
    )
}

@Composable
fun SwitchSharedPreference(
    title: Int,
    checked: Boolean,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    content: Int? = null,
    segment: ListSegment? = null,
) {
    SwitchPreference(
        title = stringResource(title).title(),
        content = content?.let { stringResource(it) }?.sentenceCase(),
        enabled = enabled,
        checked = checked,
        icon = icon,
        onChanged = { newValue ->
            if (newValue != checked) {
                onChanged()
            }
        },
        segment = segment,
        modifier = modifier
    )
}