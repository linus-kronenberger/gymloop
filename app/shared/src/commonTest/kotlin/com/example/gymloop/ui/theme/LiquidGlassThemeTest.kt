package com.example.gymloop.ui.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LiquidGlassThemeTest {

    @Test
    fun defaultPaletteSatisfiesGlassInvariants() {
        val palette = DefaultLiquidGlassPalette

        assertTrue(palette.glassFillTop.alpha in 0f..1f)
        assertTrue(palette.glassFillBottom.alpha in 0f..1f)
        assertTrue(palette.glassElevatedTop.alpha >= palette.glassFillTop.alpha)
        assertTrue(palette.cardCornerRadius > 0.dp)
        assertTrue(palette.dialogCornerRadius >= palette.cardCornerRadius)
        assertTrue(palette.borderWidth > 0.dp)
    }

    @Test
    fun invalidCornerRadiusIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            LiquidGlassPalette(cardCornerRadius = 0.dp)
        }
    }

    @Test
    fun elevatedGlassLessOpaqueThanBaseGlassIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            LiquidGlassPalette(
                glassFillTop = DefaultLiquidGlassPalette.glassFillTop.copy(alpha = 0.85f),
                glassElevatedTop = DefaultLiquidGlassPalette.glassElevatedTop.copy(alpha = 0.50f),
            )
        }
    }

    @Test
    fun designStyleEnumContainsMaterialAndLiquidGlass() {
        assertEquals(
            listOf(DesignStyle.MATERIAL, DesignStyle.LIQUID_GLASS),
            DesignStyle.entries,
        )
    }

    @Test
    fun parseDesignStyleFromQueryRecognizesIosLiquidGlassOverrides() {
        assertEquals(DesignStyle.LIQUID_GLASS, parseDesignStyleFromQuery("?design=ios"))
        assertEquals(DesignStyle.LIQUID_GLASS, parseDesignStyleFromQuery("?foo=1&design=liquid-glass"))
        assertEquals(DesignStyle.LIQUID_GLASS, parseDesignStyleFromQuery("design=glass"))
        assertEquals(DesignStyle.MATERIAL, parseDesignStyleFromQuery("?design=material"))
        assertEquals(DesignStyle.MATERIAL, parseDesignStyleFromQuery(""))
        assertEquals(DesignStyle.MATERIAL, parseDesignStyleFromQuery(null))
    }
}
