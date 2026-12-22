package com.shortsforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shortsforge.app.ui.MainViewModel
import com.shortsforge.app.ui.ShortsForgeScreen
import com.shortsforge.app.ui.theme.ShortsForgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShortsForgeTheme {
                val viewModel: MainViewModel = viewModel()
                ShortsForgeScreen(viewModel = viewModel)
            }
        }
    }
}
