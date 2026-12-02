package com.example.gymloop.ui.theme

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun currentLocationSearch(): String =
    js("typeof window !== 'undefined' && window.location ? window.location.search : ''")

actual fun defaultDesignStyle(): DesignStyle {
    val query = runCatching { currentLocationSearch() }.getOrNull()
    return parseDesignStyleFromQuery(query)
}
