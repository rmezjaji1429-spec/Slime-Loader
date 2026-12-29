package com.slimeloader.app.runtime

/**
 * Entry point for Slime Loader's original native engine.
 *
 * This bootstrap reports engine capabilities only. It does not attach to,
 * inspect, modify, or execute code inside Terraria.
 */
internal object NativeEngine {
    init {
        System.loadLibrary("slime_engine")
    }

    external fun getStatus(): String

    fun status(): String = getStatus()
}
