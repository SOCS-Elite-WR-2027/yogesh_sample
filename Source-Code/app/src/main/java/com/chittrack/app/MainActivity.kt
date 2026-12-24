package com.chittrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chittrack.app.ui.navigation.ChitTrackAppScaffold
import com.chittrack.app.ui.state.ChitTrackViewModel
import com.chittrack.app.ui.theme.ChitTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChitTrackTheme {
                val chitTrackViewModel: ChitTrackViewModel = viewModel()
                ChitTrackAppScaffold(viewModel = chitTrackViewModel)
            }
        }
    }
}
