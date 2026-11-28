package com.examready.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.examready.app.ui.navigation.ExamReadyNavHost
import com.examready.app.ui.theme.ExamReadyTheme
import com.examready.app.ui.viewmodel.ExamReadyViewModel

class MainActivity : ComponentActivity() {
    // Incremented when the user taps a Quick Recall notification
    private var recallRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra("open_recall", false) == true) recallRequest++

        val app = application as ExamReadyApplication
        setContent {
            val viewModel: ExamReadyViewModel = viewModel(
                factory = ExamReadyViewModel.Factory(app, app.container)
            )
            val uiState by viewModel.uiState.collectAsState()

            LaunchedEffect(recallRequest, uiState.isAuthenticated, uiState.questionBank.size) {
                if (recallRequest > 0 && uiState.isAuthenticated && uiState.questionBank.isNotEmpty()) {
                    viewModel.triggerQuickRecallCheck(isInsideTimedExam = false)
                    recallRequest = 0
                }
            }

            ExamReadyTheme(
                largeText = uiState.prefs.largeText,
                language = uiState.prefs.language
            ) {
                ExamReadyNavHost(viewModel = viewModel, state = uiState)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_recall", false)) recallRequest++
    }
}
