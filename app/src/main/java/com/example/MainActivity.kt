package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.firebase.configureAppCheck
import com.example.ui.WorkbenchScreen
import com.example.ui.theme.CircuitForgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and render CircuitForge 3D Workbench
        enableEdgeToEdge()
        setContent {
            CircuitForgeTheme {
                WorkbenchScreen()
            }
        }
    }
}
