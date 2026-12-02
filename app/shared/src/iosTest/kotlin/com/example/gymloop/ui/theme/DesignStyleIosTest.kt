package com.example.gymloop.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class DesignStyleIosTest {

    @Test
    fun iosDefaultsToLiquidGlassDesignStyle() {
        assertEquals(DesignStyle.LIQUID_GLASS, defaultDesignStyle())
    }
}
