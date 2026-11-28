package com.m3u.smartphone.ui.business.setting.fragments.preferences

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PermDeviceInformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import com.m3u.core.foundation.architecture.preferences.mutablePreferenceOf
import com.m3u.core.foundation.unit.DataUnit
import com.m3u.core.foundation.util.basic.title
import com.m3u.i18n.R.string
import com.m3u.smartphone.BuildConfig
import com.m3u.smartphone.ui.business.setting.components.SwitchSharedPreference
import com.m3u.smartphone.ui.material.components.ListSegment
import com.m3u.smartphone.ui.material.components.Preference
import com.m3u.smartphone.ui.material.components.SegmentedListArrangement
import com.m3u.smartphone.ui.material.components.TrailingIconPreference

@Composable
internal fun OtherPreferences(
    versionName: String,
    versionCode: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val crashReportsAvailable = BuildConfig.CRASH_REPORT_ENDPOINT.isNotBlank()
    val segmentCount = if (crashReportsAvailable) 5 else 4
    Column(
        modifier = modifier,
        verticalArrangement = SegmentedListArrangement,
    ) {
        TrailingIconPreference(
            segment = ListSegment(index = 0, count = segmentCount),
            title = stringResource(string.feat_setting_system_setting).title(),
            icon = Icons.Rounded.PermDeviceInformation,
            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = {
                val intent =
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                context.startActivity(intent)
            }
        )
        Preference(
            segment = ListSegment(index = 1, count = segmentCount),
            title = stringResource(string.feat_setting_app_version).title(),
            content = "$versionName ($versionCode)",
            icon = Icons.Rounded.Info,
        )
        Preference(
            segment = ListSegment(index = 2, count = segmentCount),
            title = stringResource(string.feat_setting_source_code).title(),
            content = "@crstian19/m3u-glow",
            icon = Icons.Rounded.Book,
            onClick = {
                uriHandler.openUri("https://github.com/crstian19/m3u-glow")
            }
        )
        Preference(
            segment = ListSegment(index = 3, count = segmentCount),
            title = stringResource(string.feat_setting_based_on).title(),
            content = "M3UAndroid by @oxyroid",
            icon = Icons.Rounded.Favorite,
            onClick = {
                uriHandler.openUri("https://github.com/oxyroid/M3UAndroid")
            }
        )
        if (crashReportsAvailable) {
            var crashReports by mutablePreferenceOf(PreferencesKeys.CRASH_REPORTS)
            SwitchSharedPreference(
                segment = ListSegment(index = 4, count = segmentCount),
                title = string.feat_setting_crash_reports,
                content = string.feat_setting_crash_reports_description,
                icon = Icons.Rounded.BugReport,
                checked = crashReports,
                onChanged = { crashReports = !crashReports }
            )
        }
    }
}
