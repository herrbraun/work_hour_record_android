package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.WorkRecordRepository
import com.example.data.preferences.PreferencesManager
import com.example.ui.WorkCalculatorApp
import com.example.ui.WorkViewModel
import com.example.ui.WorkViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Core Room Database and Preferences
        val database = AppDatabase.getDatabase(applicationContext)
        val workDao = database.workRecordDao()
        val preferencesManager = PreferencesManager(applicationContext)
        val repository = WorkRecordRepository(workDao, preferencesManager)
        
        // Create ViewModel through Factory
        val factory = WorkViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[WorkViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    WorkCalculatorApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
