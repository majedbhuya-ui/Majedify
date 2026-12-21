package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.MajedifyApp
import com.example.ui.theme.MajedifyTheme
import com.example.ui.viewmodel.MajedifyViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      val viewModel: MajedifyViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      MajedifyTheme(language = uiState.language) {
        MajedifyApp(viewModel = viewModel)
      }
    }
  }
}
