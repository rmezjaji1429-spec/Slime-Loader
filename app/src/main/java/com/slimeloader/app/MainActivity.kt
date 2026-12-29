package com.slimeloader.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.slimeloader.app.ui.SlimeLoaderApp
import com.slimeloader.app.ui.theme.SlimeLoaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SlimeLoaderTheme {
                SlimeLoaderApp()
            }
        }
    }
}
