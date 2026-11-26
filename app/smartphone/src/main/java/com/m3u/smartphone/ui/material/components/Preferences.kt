package com.m3u.smartphone.ui.material.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.SegmentedListItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Immutable
import androidx.compose.ui.semantics.role
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Position of an item inside a group of segmented (Material 3 Expressive) list items. */
@Immutable
data class ListSegment(val index: Int, val count: Int)

@Composable
fun Preference(
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: String? = null,
    segment: ListSegment? = null,
    selected: Boolean? = null,
    role: Role? = null,
    onClick: () -> Unit = {},
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val headline: @Composable () -> Unit = {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
    }
    val supporting: (@Composable () -> Unit)? = content?.let { supportingText ->
        @Composable {
            Text(text = supportingText, style = MaterialTheme.typography.bodyMedium)
        }
    }
    val leading: (@Composable () -> Unit)? = icon?.let {
        @Composable { Icon(imageVector = it, contentDescription = null) }
    }
    val itemModifier = modifier
        .fillMaxWidth()
        .then(if (role != null) Modifier.semantics { this.role = role } else Modifier)

    if (segment != null) {
        val shapes = ListItemDefaults.segmentedShapes(index = segment.index, count = segment.count)
        // Containers must stand out from the screen background for the group to read as one block.
        val colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        if (selected != null) {
            SegmentedListItem(
                selected = selected,
                onClick = onClick,
                shapes = shapes,
                colors = colors,
                modifier = itemModifier,
                enabled = enabled,
                leadingContent = leading,
                trailingContent = trailing,
                supportingContent = supporting,
                content = headline,
            )
        } else {
            SegmentedListItem(
                onClick = onClick,
                shapes = shapes,
                colors = colors,
                modifier = itemModifier,
                enabled = enabled,
                leadingContent = leading,
                trailingContent = trailing,
                supportingContent = supporting,
                content = headline,
            )
        }
    } else {
        val colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        if (selected != null) {
            ListItem(
                selected = selected,
                onClick = onClick,
                modifier = itemModifier,
                enabled = enabled,
                leadingContent = leading,
                trailingContent = trailing,
                supportingContent = supporting,
                colors = colors,
                content = headline,
            )
        } else {
            ListItem(
                onClick = onClick,
                modifier = itemModifier,
                enabled = enabled,
                leadingContent = leading,
                trailingContent = trailing,
                supportingContent = supporting,
                colors = colors,
                content = headline,
            )
        }
    }
}

/** Vertical arrangement for a column of segmented list items. */
val SegmentedListArrangement: Arrangement.Vertical
    @Composable get() = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)


@Composable
fun CheckBoxPreference(
    title: String,
    checked: Boolean,
    onChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: String? = null,
    segment: ListSegment? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Preference(
        title = title,
        content = content,
        enabled = enabled,
        segment = segment,
        onClick = {
            if (enabled) {
                onChanged(!checked)
            }
        },
        modifier = modifier,
        role = Role.Checkbox,
        trailing = {
            Checkbox(
                enabled = enabled,
                checked = checked,
                onCheckedChange = null
            )
        },
        icon = icon
    )
}

@Composable
fun SwitchPreference(
    title: String,
    checked: Boolean,
    onChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: String? = null,
    segment: ListSegment? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Preference(
        title = title,
        content = content,
        segment = segment,
        enabled = enabled,
        onClick = {
            if (enabled) {
                onChanged(!checked)
            }
        },
        modifier = modifier,
        role = Role.Switch,
        trailing = {
            Switch(
                enabled = enabled,
                checked = checked,
                onCheckedChange = null
            )
        },
        icon = icon
    )
}

@Composable
fun TrailingIconPreference(
    title: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: String? = null,
    segment: ListSegment? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Preference(
        title = title,
        content = content,
        enabled = enabled,
        onClick = onClick,
        segment = segment,
        modifier = modifier,
        trailing = {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = LocalContentColor.current.copy(alpha = 0.65f)
            )
        },
        icon = icon
    )
}

@Composable
fun TextPreference(
    title: String,
    trailing: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: String? = null,
    segment: ListSegment? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Preference(
        title = title,
        content = content,
        enabled = enabled,
        segment = segment,
        onClick = {
            if (enabled) onClick()
        },
        modifier = modifier,
        trailing = {
            Text(
                text = trailing,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 144.dp)
            )
        },
        icon = icon
    )
}
