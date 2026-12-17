package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.example.security.configureAppCheck
import com.example.ui.navigation.NinjaXMdRoot
import com.example.ui.theme.NinjaXMdTheme
import com.example.viewmodel.AppContainer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val container = remember { AppContainer(applicationContext) }
            NinjaXMdTheme {
                NinjaXMdRoot(container = container)
            }
        }
    }
}
