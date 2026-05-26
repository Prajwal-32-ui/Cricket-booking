package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.CricketDatabase
import com.example.data.CricketRepository
import com.example.ui.CricketAppUi
import com.example.ui.CricketViewModel
import com.example.ui.CricketViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize local Room Database & Repository
        val database = CricketDatabase.getDatabase(applicationContext)
        val repository = CricketRepository(database.cricketDao())
        
        // Instantiate the ViewModel with Factory
        val viewModel: CricketViewModel by viewModels {
            CricketViewModelFactory(repository)
        }
        
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                CricketAppUi(viewModel = viewModel)
            }
        }
    }
}
