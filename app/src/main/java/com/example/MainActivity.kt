package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.GameViewModel
import com.example.ui.AxolotlWorldApp
import com.example.ui.theme.AxolotlWorldTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AxolotlWorldTheme {
                AxolotlWorldApp(vm = gameViewModel)
            }
        }
    }
}
