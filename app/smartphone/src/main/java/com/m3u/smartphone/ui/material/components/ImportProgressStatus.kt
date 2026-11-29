package com.m3u.smartphone.ui.material.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.m3u.data.importing.AndroidImportProgressTextResources
import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportProgressTextFormatter
import com.m3u.data.importing.ImportStep

/**
 * The import step text and, while it runs, a progress bar: determinate when the step knows
 * its total, indeterminate otherwise.
 */
@Composable
internal fun ImportProgressStatus(
    progress: ImportProgress,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    showIndicator: Boolean = true,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale, context) {
        ImportProgressTextFormatter(
            locale = locale,
            resources = AndroidImportProgressTextResources(context.resources),
        )
    }
    val text = remember(formatter, progress) { formatter.text(progress) }
    val showProgress = showIndicator &&
        progress.step != ImportStep.DONE &&
        progress.step != ImportStep.FAILED
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = text, style = textStyle)
        if (showProgress) {
            val fraction = progress.fraction
            if (fraction != null) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
