package com.example.gymloop

class WasmPlatform : Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

actual fun defaultApiBaseUrl(): String = "http://localhost:8080"