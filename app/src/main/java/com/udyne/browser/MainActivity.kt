package com.udyne.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.udyne.browser.browser.BrowserRoute
import com.udyne.browser.ui.theme.PerambanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { PerambanTheme { BrowserRoute() } }
    }
}
