package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.data.api.GeminiApiService
import com.example.data.database.AppDatabase
import com.example.data.repository.ChainRepository
import com.example.ui.screens.MainLabScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ChainViewModel
import com.example.ui.viewmodel.ChainViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Local DB and Remote Services
        val database = AppDatabase.getDatabase(this)
        val apiService = GeminiApiService.create()
        val repository = ChainRepository(
            chainDao = database.chainDao(),
            historyDao = database.historyDao(),
            apiService = apiService
        )

        // Instantiate ViewModel with factory
        val viewModel: ChainViewModel by viewModels {
            ChainViewModelFactory(repository)
        }

        setContent {
            MyApplicationTheme {
                MainLabScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
