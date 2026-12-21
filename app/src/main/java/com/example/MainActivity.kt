package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.local.PreferencesStore
import com.example.data.model.AppLanguage
import com.example.data.model.MAJEDIFY_ADMIN_EMAIL
import com.example.data.repository.MajedifyRepository
import com.example.ui.navigation.MajedifyApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MajedifyTheme
import com.example.ui.viewmodel.MajedifyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      MajedifyRoot()
    }
  }
}

@Composable
private fun MajedifyRoot() {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val preferencesStore = remember(appContext) { PreferencesStore(appContext) }
  val language by preferencesStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
  val scope = rememberCoroutineScope()

  val auth = remember { Firebase.auth }
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  MajedifyTheme(language = language) {
    val user = currentUser
    if (user == null) {
      AuthScreen(
        language = language,
        onToggleLanguage = { scope.launch { preferencesStore.setLanguage(language.toggle()) } },
        onAuthSuccess = {},
      )
    } else {
      val uid = user.uid
      val email = user.email.orEmpty()
      val isAdmin = user.isEmailVerified && email.equals(MAJEDIFY_ADMIN_EMAIL, ignoreCase = true)

      key(uid) {
        val viewModel: MajedifyViewModel = viewModel(
          key = uid,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY])
              val databaseId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(databaseId)
              val repo = MajedifyRepository(db = db, contentResolver = app.contentResolver)
              MajedifyViewModel(
                appContext = app,
                repository = repo,
                preferencesStore = preferencesStore,
                currentUserId = uid,
                userEmail = email,
                isAdmin = isAdmin,
              )
            }
          },
        )
        MajedifyApp(viewModel = viewModel)
      }
    }
  }
}
