package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.NutriRepository
import com.example.ui.screens.MainAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodels.NutriViewModel
import com.example.ui.viewmodels.NutriViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room Local Database
        val database = AppDatabase.getDatabase(this)
        val appDao = database.appDao()

        // Initialize Repository and Custom ViewModel Factory
        val repository = NutriRepository(appDao)
        val factory = NutriViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[NutriViewModel::class.java]

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val useDarkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            MyApplicationTheme(darkTheme = useDarkTheme) {
                MainAppScreen(viewModel = viewModel)
            }
        }
    }
}

