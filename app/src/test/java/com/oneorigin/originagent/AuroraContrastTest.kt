package com.oneorigin.originagent

import androidx.compose.ui.graphics.Color
import com.oneorigin.originagent.ui.theme.Aurora
import com.oneorigin.originagent.ui.theme.Duet
import com.oneorigin.originagent.ui.theme.OriginDarkColors
import com.oneorigin.originagent.ui.theme.OriginLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Satin promises accessible contrast in both palettes. These checks are intentionally pure
 * JVM computations, so they run in the normal unit-test task.
 */
class AuroraContrastTest {

    @Test
    fun darkCanvasMeetsAaContrast() {
        assertTrue(
            "onBackground/background contrast too low",
            contrast(OriginDarkColors.onBackground, OriginDarkColors.background) >= 4.5
        )
        assertTrue(
            "onSurface/surface contrast too low",
            contrast(OriginDarkColors.onSurface, OriginDarkColors.surface) >= 4.5
        )
        assertTrue(
            "onPrimary/primary contrast too low",
            contrast(OriginDarkColors.onPrimary, OriginDarkColors.primary) >= 4.5
        )
    }

    @Test
    fun lightCanvasMeetsAaContrast() {
        assertTrue(
            "onBackground/background contrast too low",
            contrast(OriginLightColors.onBackground, OriginLightColors.background) >= 4.5
        )
        assertTrue(
            "onSurface/surface contrast too low",
            contrast(OriginLightColors.onSurface, OriginLightColors.surface) >= 4.5
        )
        assertTrue(
            "onPrimary/primary contrast too low",
            contrast(OriginLightColors.onPrimary, OriginLightColors.primary) >= 4.5
        )
    }

    @Test
    fun statusForegroundsMeetAaOnTheirSoftSurfaces() {
        val lightPairs = listOf(
            "success" to (Duet.DoneLight to Duet.DoneSoftLight),
            "warning" to (Duet.NeedsLight to Duet.NeedsSoftLight),
            "info" to (Duet.WorkingLight to Duet.WorkingSoftLight),
            "danger" to (Duet.ProblemLight to Duet.ProblemSoftLight)
        )
        val darkPairs = listOf(
            "success" to (Duet.DoneDark to Duet.DoneSoftDark),
            "warning" to (Duet.NeedsDark to Duet.NeedsSoftDark),
            "info" to (Duet.WorkingDark to Duet.WorkingSoftDark),
            "danger" to (Duet.ProblemDark to Duet.ProblemSoftDark)
        )
        (lightPairs + darkPairs).forEach { (name, pair) ->
            assertTrue(
                "$name status contrast too low: ${contrast(pair.first, pair.second)}",
                contrast(pair.first, pair.second) >= 4.5
            )
        }
    }

    @Test
    fun originFamilyAccentsMeetAaOnTheirSurfaces() {
        val pairs = listOf(
            "verified light" to (Duet.VerifiedLight to Duet.VerifiedSoftLight),
            "verified dark" to (Duet.VerifiedDark to Duet.VerifiedSoftDark),
            "verified solid dark" to (Duet.OnVerifiedSolidDark to Duet.VerifiedDark),
            "moss light" to (Duet.MossLight to OriginLightColors.background),
            "moss dark" to (Duet.MossDark to OriginDarkColors.surface)
        )
        pairs.forEach { (name, pair) ->
            assertTrue(
                "$name contrast too low: ${contrast(pair.first, pair.second)}",
                contrast(pair.first, pair.second) >= 4.5
            )
        }
    }

    @Test
    fun warningUsesTheWarmCopperFamily() {
        assertTrue("light warning should lean warm", Duet.NeedsLight.red > Duet.NeedsLight.blue)
        assertTrue("dark warning should lean warm", Duet.NeedsDark.red > Duet.NeedsDark.blue)
    }

    @Test
    fun primaryUsesTheOriginLimeAccent() {
        listOf(OriginDarkColors.primary, OriginLightColors.primary).forEach { lime ->
            assertTrue("lime accent should lean green", lime.green > lime.red)
            assertTrue("lime accent should lean green", lime.green > lime.blue)
        }
        // Success/verified stays Patina so it cannot be confused with the lime action accent.
        assertEquals(Duet.DoneDark, Duet.VerifiedDark)
        assertTrue(OriginDarkColors.primary != OriginDarkColors.error)
    }

    @Test
    fun fallbackSchemeKeepsSatinIdentity() {
        assertEquals(Aurora.Violet, OriginDarkColors.primary)
        assertEquals(Duet.AccentLight, OriginLightColors.primary)
        assertEquals(Duet.CanvasLight, OriginLightColors.background)
        assertTrue(OriginLightColors.primary != OriginLightColors.background)
    }

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }
}
