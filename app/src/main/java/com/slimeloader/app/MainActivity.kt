package com.slimeloader.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.slimeloader.app.runtime.NativeEngine
import com.slimeloader.app.ui.SlimeLoaderApp
import com.slimeloader.app.ui.theme.SlimeLoaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val engineStatus = runCatching { NativeEngine.status() }
            .getOrElse { "Native engine unavailable: ${it.javaClass.simpleName}" }
        Log.i("SlimeLoader", engineStatus)

        setContent {
            SlimeLoaderTheme {
                SlimeLoaderApp()
            }
        }
    }
}
