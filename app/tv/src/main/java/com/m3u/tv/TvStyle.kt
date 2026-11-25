package com.m3u.tv

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** M3U Glow palette, from Charm's charmtone colors. */
object TvColors {
    val Background = Color(0xFF18171D)
    val BackgroundSoft = Color(0xFF201F26)
    val Surface = Color(0xFF2D2C36)
    val SurfaceRaised = Color(0xFF3A3943)
    val Focus = Color(0xFFFF60FF)
    val Accent = Color(0xFF9C8CFF)
    val Danger = Color(0xFFFF577D)
    val OnFocus = Color(0xFF18171D)
    val TextPrimary = Color(0xFFF7FAFC)
    val TextSecondary = Color(0xFFBFBCC8)
    val TextMuted = Color(0xFF858392)
}

object TvFonts {
    val Body = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semi_bold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold)
    )
    val Accent = FontFamily(
        Font(R.font.lexend_exa_medium, FontWeight.Medium)
    )
}

enum class TvDestination(
    val icon: ImageVector
) {
    Home(Icons.Rounded.Home),
    Library(Icons.AutoMirrored.Rounded.PlaylistPlay),
    Favorites(Icons.Rounded.Favorite),
    Status(Icons.Rounded.Settings)
}

enum class TvSurface {
    Browse,
    Player
}
