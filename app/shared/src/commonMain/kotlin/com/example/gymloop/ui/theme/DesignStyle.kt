package com.example.gymloop.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Selects the visual design language used by the shared Compose UI.
 *
 * - [MATERIAL]: Default Material 3 styling for Android and Web.
 * - [LIQUID_GLASS]: Apple iOS Liquid Glass styling with luminous translucent
 *   surfaces, specular borders, and floating capsule navigation.
 */
enum class DesignStyle {
    MATERIAL,
    LIQUID_GLASS,
}

expect fun defaultDesignStyle(): DesignStyle

val LocalDesignStyle = staticCompositionLocalOf { DesignStyle.MATERIAL }

/**
 * Parses an optional URL query string (e.g. `?design=ios` or `?design=liquid-glass`)
 * to allow previewing iOS Liquid Glass on Web targets while keeping Material 3 as default.
 */
internal fun parseDesignStyleFromQuery(query: String?): DesignStyle {
    val normalized = query?.trim()?.removePrefix("?") ?: return DesignStyle.MATERIAL
    if (normalized.isEmpty()) return DesignStyle.MATERIAL
    val value = normalized
        .split('&')
        .firstOrNull { it.startsWith("design=", ignoreCase = true) }
        ?.substringAfter('=')
        ?.lowercase()
    return when (value) {
        "ios", "liquid-glass", "liquid_glass", "glass" -> DesignStyle.LIQUID_GLASS
        else -> DesignStyle.MATERIAL
    }
}
