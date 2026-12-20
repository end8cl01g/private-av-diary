package dev.privateavdiary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal val IgBlack = Color(0xFF000000)
internal val IgPanel = Color(0xFF121212)
internal val IgElevated = Color(0xFF1C1C1E)
internal val IgText = Color(0xFFFAFAFA)
internal val IgMuted = Color(0xFFA8A8A8)
internal val IgLine = Color(0xFF262626)
internal val IgHeart = Color(0xFFFF3040)
internal val IgBlue = Color(0xFF0095F6)

internal val StoryRingColors = listOf(
    Color(0xFFFEDA75),
    Color(0xFFFA7E1E),
    Color(0xFFD62976),
    Color(0xFF962FBF),
    Color(0xFF4F5BD5),
)

internal val CreateGradient = Brush.linearGradient(
    listOf(
        Color(0xFFFEDA75),
        Color(0xFFFA7E1E),
        Color(0xFFD62976),
        Color(0xFF962FBF),
        Color(0xFF4F5BD5),
    ),
)

private val PrivateDiaryDarkScheme = darkColorScheme(
    primary = IgText,
    secondary = IgMuted,
    background = IgBlack,
    surface = IgPanel,
    surfaceVariant = IgElevated,
    onPrimary = IgBlack,
    onSecondary = IgBlack,
    onBackground = IgText,
    onSurface = IgText,
    onSurfaceVariant = IgMuted,
    outline = IgLine,
    error = IgHeart,
)

@Composable
fun DiaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrivateDiaryDarkScheme,
        typography = Typography(),
        content = content,
    )
}

internal fun Modifier.storyGradientRing(): Modifier = this
    .clip(RoundedCornerShape(50))
    .background(Brush.linearGradient(StoryRingColors))
