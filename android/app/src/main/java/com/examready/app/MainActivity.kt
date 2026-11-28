package com.examready.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.examready.app.ui.navigation.ExamReadyNavHost
import com.examready.app.ui.theme.ExamReadyTheme
import com.examready.app.ui.viewmodel.ExamReadyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as ExamReadyApplication
        setContent {
            val viewModel: ExamReadyViewModel = viewModel(
                factory = ExamReadyViewModel.Factory(app, app.container)
            )
            val uiState by viewModel.uiState.collectAsState()

            ExamReadyTheme(
                largeText = uiState.prefs.largeText,
                language = uiState.prefs.language
            ) {
                ExamReadyNavHost(viewModel = viewModel, state = uiState)
            }
        }
    }
}
