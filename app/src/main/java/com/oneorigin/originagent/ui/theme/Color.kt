package com.oneorigin.originagent.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Satin v1 — warm-paper neutrals with Origin Browser's Lime as the single action accent.
 *
 * The values mirror `origin-design/tokens/satin.tokens.json`. Lime is the one interactive
 * accent; Patina is retained as the success/verified signal, copper as warning, and moss as a
 * secondary/data-viz series. Status colours carry meaning only; they are never brand decoration.
 * Component code should consume MaterialTheme roles or the semantic names here, never raw hex.
 *
 * Legacy `Aurora`/`Duet` names remain as aliases so older screens keep compiling during the
 * transition; they point at the same Satin values.
 */
object Duet {
    // Origin family action accent — Lime in the dark, deep olive-lime on paper for contrast.
    val AccentLight = Color(0xFF3F5D18)
    val AccentDark = Color(0xFFB9F26D)
    val AccentSoftLight = Color(0xFFEFF6DC)
    val AccentSoftDark = Color(0xFF1E2A16)

    // Warm-paper ink
    val InkLight = Color(0xFF151514)
    val Ink2Light = Color(0xFF5F5C56)
    val Ink3Light = Color(0xFF8A867E)
    val InkDark = Color(0xFFF2F0EB)
    val Ink2Dark = Color(0xFFA7A39C)
    val Ink3Dark = Color(0xFF7A766F)

    // Warm-paper surfaces
    val CanvasLight = Color(0xFFF6F4F0)
    val CanvasDark = Color(0xFF0D0F0F)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF151818)
    val BubbleLight = Color(0xFFEFEBE4)
    val BubbleDark = Color(0xFF1D2121)
    val TileLight = Color(0xFFEFEBE4)
    val TileDark = Color(0xFF1D2121)
    val LineLight = Color(0xFFE2DDD5)
    val LineDark = Color(0xFF2A2E2E)
    val LineStrongLight = Color(0xFFC9C2B8)
    val LineStrongDark = Color(0xFF3A4040)

    // Status — success / warning / working / problem
    // Success keeps Agent's Patina (verdigris), now as a semantic signal rather than the accent.
    // Warning borrows Origin Browser's copper: a warmer, more distinctive caution signal.
    val DoneLight = Color(0xFF1E6B60)
    val DoneDark = Color(0xFF6FD8C4)
    val NeedsLight = Color(0xFF8A5A1E)
    val NeedsDark = Color(0xFFD8A46A)
    val WorkingLight = Color(0xFF1D5FA8)
    val WorkingDark = Color(0xFF7FB4F0)
    val ProblemLight = Color(0xFFB42318)
    val ProblemDark = Color(0xFFFF8A80)

    val DoneSoftLight = Color(0xFFDCEEE9)
    val DoneSoftDark = Color(0xFF12312C)
    val NeedsSoftLight = Color(0xFFFBF1E4)
    val NeedsSoftDark = Color(0xFF2A1F12)
    val WorkingSoftLight = Color(0xFFE3EEF9)
    val WorkingSoftDark = Color(0xFF122433)
    val ProblemSoftLight = Color(0xFFFBE6E3)
    val ProblemSoftDark = Color(0xFF3A1512)

    // Verified shares Patina with success, keeping the proof signal distinct from the lime action
    // accent. Moss is a secondary/data-viz series, never a status colour.
    val VerifiedLight = Color(0xFF1E6B60)
    val VerifiedDark = Color(0xFF6FD8C4)
    val VerifiedSoftLight = Color(0xFFDCEEE9)
    val VerifiedSoftDark = Color(0xFF12312C)
    val OnVerifiedSoftLight = Color(0xFF0B2A24)
    val OnVerifiedSoftDark = Color(0xFFD7F5EE)
    val OnVerifiedSolidDark = Color(0xFF06201C)
    val MossLight = Color(0xFF4F6B57)
    val MossDark = Color(0xFF7FA98B)

    /** Legacy token names remain so older Origin screens keep compiling during the transition. */
    val Violet = AccentDark
    val Indigo = AccentLight
    val Cyan = WorkingDark
    val Mint = DoneDark
    val Amber = NeedsDark
    val Rose = ProblemDark
    val Night = CanvasDark
    val Day = CanvasLight
    val Brand = listOf(AccentDark, AccentLight)
    val Conversation = listOf(AccentLight, AccentDark)
}

/** Compatibility alias used by existing Origin components and contrast tests. */
object Aurora {
    val Violet get() = Duet.Violet
    val Indigo get() = Duet.Indigo
    val Cyan get() = Duet.Cyan
    val Mint get() = Duet.Mint
    val Amber get() = Duet.Amber
    val Rose get() = Duet.Rose
    val Night get() = Duet.Night
    val Day get() = Duet.Day
    val Brand get() = Duet.Brand
    val Conversation get() = Duet.Conversation
}

/** Satin Night — warm graphite, quiet and readable in low light. */
val OriginDarkColors = darkColorScheme(
    primary = Duet.AccentDark,
    onPrimary = Color(0xFF0B120E),
    primaryContainer = Duet.AccentSoftDark,
    onPrimaryContainer = Color(0xFFDDF3B4),
    secondary = Duet.Ink2Dark,
    onSecondary = Duet.InkLight,
    secondaryContainer = Duet.BubbleDark,
    onSecondaryContainer = Duet.InkDark,
    tertiary = Duet.WorkingDark,
    onTertiary = Color(0xFF0B1833),
    tertiaryContainer = Duet.WorkingSoftDark,
    onTertiaryContainer = Color(0xFFCFE4FA),
    error = Duet.ProblemDark,
    onError = Color(0xFF2A0B0B),
    errorContainer = Duet.ProblemSoftDark,
    onErrorContainer = Color(0xFFFFD0CB),
    background = Duet.CanvasDark,
    onBackground = Duet.InkDark,
    surface = Duet.SurfaceDark,
    onSurface = Duet.InkDark,
    surfaceVariant = Duet.BubbleDark,
    onSurfaceVariant = Duet.Ink2Dark,
    surfaceContainerLow = Duet.CanvasDark,
    surfaceContainer = Duet.SurfaceDark,
    surfaceContainerHigh = Duet.TileDark,
    surfaceContainerHighest = Duet.BubbleDark,
    outline = Duet.LineStrongDark,
    outlineVariant = Duet.LineDark
)

/** Satin Day — warm paper with the same single accent. */
val OriginLightColors = lightColorScheme(
    primary = Duet.AccentLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Duet.AccentSoftLight,
    onPrimaryContainer = Color(0xFF2F4A16),
    secondary = Duet.Ink2Light,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Duet.TileLight,
    onSecondaryContainer = Duet.InkLight,
    tertiary = Duet.WorkingLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Duet.WorkingSoftLight,
    onTertiaryContainer = Color(0xFF0B1E4A),
    error = Duet.ProblemLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = Duet.ProblemSoftLight,
    onErrorContainer = Color(0xFF3A0B0B),
    background = Duet.CanvasLight,
    onBackground = Duet.InkLight,
    surface = Duet.SurfaceLight,
    onSurface = Duet.InkLight,
    surfaceVariant = Duet.TileLight,
    onSurfaceVariant = Duet.Ink2Light,
    surfaceContainerLow = Duet.CanvasLight,
    surfaceContainer = Duet.SurfaceLight,
    surfaceContainerHigh = Duet.TileLight,
    surfaceContainerHighest = Duet.BubbleLight,
    outline = Duet.LineStrongLight,
    outlineVariant = Duet.LineLight
)
