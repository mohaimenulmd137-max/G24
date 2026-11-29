package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.GeoMotionStudioScreen
import com.example.ui.theme.GeoMotionTheme
import com.example.viewmodel.GeoMotionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeoMotionTheme {
                val studioViewModel: GeoMotionViewModel = viewModel()
                GeoMotionStudioScreen(viewModel = studioViewModel)
            }
        }
    }
}
