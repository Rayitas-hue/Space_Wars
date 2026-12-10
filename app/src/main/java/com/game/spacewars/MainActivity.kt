package com.game.spacewars

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.game.spacewars.ui.screens.GameScreen
import com.game.spacewars.ui.theme.SPACEWARSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SPACEWARSTheme {
                GameScreen()
            }
        }
    }
}