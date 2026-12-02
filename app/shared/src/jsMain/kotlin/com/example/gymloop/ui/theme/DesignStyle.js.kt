package com.example.gymloop.ui.theme

import web.location.location

actual fun defaultDesignStyle(): DesignStyle {
    val query = runCatching { location.search }.getOrNull()
    return parseDesignStyleFromQuery(query)
}
