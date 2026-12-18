package com.hanoibus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hanoibus.app.ui.navigation.HanoiBusRootScaffold
import com.hanoibus.app.ui.theme.HanoiBusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HanoiBusApplication
        setContent {
            HanoiBusTheme {
                HanoiBusRootScaffold(app = app)
            }
        }
    }
}
