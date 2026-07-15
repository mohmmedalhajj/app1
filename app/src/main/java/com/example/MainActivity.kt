package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.AppViewModel
import com.example.ui.MainAppNavigation
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Instantiate the centralized shared State ViewModel
        val viewModel = ViewModelProvider(this)[AppViewModel::class.java]
        
        setContent {
            MyApplicationTheme {
                MainAppNavigation(viewModel)
            }
        }
    }
}
