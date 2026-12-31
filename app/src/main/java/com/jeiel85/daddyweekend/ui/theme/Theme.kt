package com.jeiel85.daddyweekend.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.jeiel85.daddyweekend.R

/**
 * 주홍은 코스를 그리는 노선에만 쓴다. 글과 단추는 먹색이고, 지나온 노선은 회색이 된다. 색 옆에는 늘 글을 둔다.
 */
@Immutable
data class Ink(
    val paper: Color,
    val sheet: Color,
    val ink: Color,
    val soft: Color,
    val line: Color,
    val fill: Color,
    val onInk: Color,
    val over: Color,
    val route: Color,
    val onRoute: Color,
    /** 이미 지난 노선. */
    val passed: Color,
)

private val Light = Ink(
    paper = Color(0xFFF6F6F2), sheet = Color(0xFFFFFFFF), ink = Color(0xFF1D1D1B), soft = Color(0xFF5F5F59), line = Color(0xFFDDDDD6), fill = Color(0xFFEBEBE5),
    onInk = Color(0xFFFFFFFF), over = Color(0xFF9C1C2E), route = Color(0xFFD4411C), onRoute = Color(0xFFFFFFFF), passed = Color(0xFFB9B9B1),
)

private val Dark = Ink(
    paper = Color(0xFF131312), sheet = Color(0xFF1F1F1D), ink = Color(0xFFF1F1EC), soft = Color(0xFFB0B0A8), line = Color(0xFF353531), fill = Color(0xFF2C2C29),
    onInk = Color(0xFF131312), over = Color(0xFFF08A97), route = Color(0xFFFF7D54), onRoute = Color(0xFF131312), passed = Color(0xFF66665F),
)

val LocalInk = staticCompositionLocalOf { Light }

private val Sans = FontFamily(Font(R.font.sans_regular, FontWeight.Normal), Font(R.font.sans_bold, FontWeight.Bold))

/** 낱말 가운데에서 줄이 끊기지 않게 한다. 안드로이드 14부터 한글에도 듣는다. */
private val Words = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase)

/** 숫자 폭을 같게 해 시각의 자릿수가 줄마다 맞는다. */
private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Sans, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = "tnum", lineBreak = Words)

private val Type = Typography(
    displaySmall = style(34, 42, FontWeight.Bold),
    headlineMedium = style(28, 36, FontWeight.Bold),
    headlineSmall = style(23, 31, FontWeight.Bold),
    titleLarge = style(20, 28, FontWeight.Bold),
    titleMedium = style(17, 24, FontWeight.Bold),
    titleSmall = style(15, 21, FontWeight.Bold),
    bodyLarge = style(17, 25),
    bodyMedium = style(15, 22),
    bodySmall = style(13, 19),
    labelLarge = style(16, 22, FontWeight.Bold),
    labelMedium = style(13, 18, FontWeight.Bold),
    labelSmall = style(12, 16, FontWeight.Bold),
)

@Composable
fun WeekendTheme(dark: Boolean, content: @Composable () -> Unit) {
    val ink = if (dark) Dark else Light
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = ink.ink, onPrimary = ink.onInk, primaryContainer = ink.fill, onPrimaryContainer = ink.ink,
        secondary = ink.ink, onSecondary = ink.onInk, secondaryContainer = ink.fill, onSecondaryContainer = ink.ink,
        tertiary = ink.ink, onTertiary = ink.onInk,
        background = ink.paper, onBackground = ink.ink, surface = ink.sheet, onSurface = ink.ink,
        surfaceVariant = ink.fill, onSurfaceVariant = ink.soft, surfaceTint = ink.sheet,
        surfaceContainerLowest = ink.sheet, surfaceContainerLow = ink.sheet, surfaceContainer = ink.sheet,
        surfaceContainerHigh = ink.sheet, surfaceContainerHighest = ink.fill,
        inverseSurface = ink.ink, inverseOnSurface = ink.onInk, inversePrimary = ink.onInk,
        outline = ink.soft, outlineVariant = ink.line, error = ink.over, onError = ink.onInk,
    )
    CompositionLocalProvider(LocalInk provides ink) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
