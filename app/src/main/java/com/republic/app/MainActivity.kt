package com.republic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.republic.app.ui.RepublicRoot
import com.republic.app.ui.theme.RepublicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RepublicApp).container
        setContent {
            val prefs by container.preferences.state.collectAsState()
            RepublicTheme(themeMode = prefs.theme) {
                RepublicRoot(container)
            }
        }
    }
}
