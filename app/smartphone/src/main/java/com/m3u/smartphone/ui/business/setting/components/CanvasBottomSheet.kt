package com.m3u.smartphone.ui.business.setting.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.m3u.data.database.model.ColorScheme
import com.m3u.i18n.R.string
import com.m3u.smartphone.ui.material.components.FontFamilies
import com.m3u.smartphone.ui.material.ktx.createScheme
import com.m3u.smartphone.ui.material.model.LocalSpacing

/**
 * Creates or edits a color theme. The sheet itself is drawn with the palette being built, so
 * what you see while dragging the hue is what the app will look like.
 *
 * [colorScheme] named [ColorScheme.NAME_TEMP] is a new theme; [onDelete] is only given for
 * colors the user made.
 */
@Composable
internal fun CanvasBottomSheet(
    sheetState: SheetState,
    colorScheme: ColorScheme?,
    onApplyColor: (Int, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    colorScheme ?: return
    val spacing = LocalSpacing.current
    val isNew = colorScheme.name == ColorScheme.NAME_TEMP
    val initialColor = colorScheme.argb or (0xFF shl 24)

    var color by remember(colorScheme) { mutableIntStateOf(initialColor) }
    var hue by remember(colorScheme) { mutableFloatStateOf(hueOf(initialColor)) }
    var hexText by remember(colorScheme) { mutableStateOf(formatHexColor(initialColor)) }
    var isDark by remember(colorScheme) { mutableStateOf(colorScheme.isDark) }
    val hexValid = parseHexColor(hexText) != null
    val changed = isNew || color != initialColor || isDark != colorScheme.isDark

    val scheme = remember(color, isDark) { createScheme(color, isDark) }

    MaterialTheme(colorScheme = scheme) {
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = onDismissRequest,
            containerColor = scheme.surfaceContainerLow,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
                modifier = Modifier
                    .padding(horizontal = spacing.medium)
                    .navigationBarsPadding()
                    .testTag("color-theme-sheet")
                    .then(modifier)
            ) {
                Text(
                    text = stringResource(
                        if (isNew) string.feat_setting_canvas_title_new
                        else string.feat_setting_canvas_title_edit
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                )

                PalettePreview(hex = formatHexColor(color))

                Column {
                    Text(
                        text = stringResource(string.feat_setting_canvas_hue),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    HueSlider(
                        hue = hue,
                        onHueChange = { picked ->
                            hue = picked
                            color = seedForHue(picked)
                            hexText = formatHexColor(color)
                        },
                    )
                }

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { text ->
                        hexText = text.take(HEX_FIELD_MAX_LENGTH)
                        parseHexColor(hexText)?.let { parsed ->
                            color = parsed
                            hue = hueOf(parsed)
                        }
                    },
                    label = { Text(stringResource(string.feat_setting_canvas_hex)) },
                    isError = !hexValid,
                    supportingText = if (hexValid) null else {
                        { Text(stringResource(string.feat_setting_canvas_hex_invalid)) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamilies.JetbrainsMono,
                        textDirection = TextDirection.Ltr,
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color-theme-hex"),
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(false, true).forEachIndexed { index, dark ->
                        SegmentedButton(
                            selected = isDark == dark,
                            onClick = { isDark = dark },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            icon = {
                                Icon(
                                    imageVector = if (dark) Icons.Rounded.DarkMode
                                    else Icons.Rounded.LightMode,
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(
                                    stringResource(
                                        if (dark) string.feat_setting_canvas_dark
                                        else string.feat_setting_canvas_light
                                    ).replaceFirstChar { it.titlecase() }
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.medium),
                ) {
                    if (onDelete != null) {
                        TextButton(
                            onClick = {
                                onDelete()
                                onDismissRequest()
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(string.feat_setting_canvas_delete))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            onApplyColor(color, isDark)
                            onDismissRequest()
                        },
                        enabled = changed && hexValid,
                        modifier = Modifier.testTag("color-theme-save"),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(string.feat_setting_canvas_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun PalettePreview(hex: String) {
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = hex,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamilies.JetbrainsMono,
                modifier = Modifier.weight(1f),
            )
            listOf(colors.primary, colors.secondary, colors.tertiary, colors.surface).forEach {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(it)
                )
            }
        }
    }
}

@Composable
private fun HueSlider(hue: Float, onHueChange: (Float) -> Unit) {
    val label = stringResource(string.feat_setting_canvas_hue)
    val rainbow = remember {
        Brush.horizontalGradient((0..360 step 30).map { Color(seedForHue(it.toFloat())) })
    }
    val state = remember { SliderState(hue, 0, 0f..359f) }
    // The hex field also moves the hue; keep the thumb in step with it.
    LaunchedEffect(hue) { if (state.value != hue) state.value = hue }
    Slider(
        state = state,
        onValueChange = { picked ->
            state.value = picked
            onHueChange(picked)
        },
        colors = SliderDefaults.colors(
            thumbColor = Color(seedForHue(hue)),
            activeTrackColor = Color.Transparent,
            inactiveTrackColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = label }
            .testTag("color-theme-hue")
            .drawBehind {
                val trackHeight = 16.dp.toPx()
                drawRoundRect(
                    brush = rainbow,
                    topLeft = Offset(0f, (size.height - trackHeight) / 2),
                    size = Size(size.width, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2),
                )
            },
    )
}

private const val HEX_FIELD_MAX_LENGTH = 9
