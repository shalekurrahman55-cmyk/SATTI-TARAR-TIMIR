package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.BuildingRepository
import com.example.ui.AuthUiState
import com.example.ui.BuildingViewModel
import com.example.ui.MainAppScaffold
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.SattiTararTimirTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BuildingViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = AppDatabase.getInstance(app)
                        val prefs = SessionPreferences(app)
                        BuildingViewModel(BuildingRepository(db), prefs)
                    }
                }
            )
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            val authState by viewModel.authState.collectAsStateWithLifecycle()
            val lang by viewModel.language.collectAsStateWithLifecycle()
            val authSnackbarHost = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.snackbar.collect { msg ->
                    authSnackbarHost.showSnackbar(msg)
                }
            }

            SattiTararTimirTheme(darkTheme = darkMode) {
                when (val state = authState) {
                    AuthUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BrandGreen)
                        }
                    }
                    AuthUiState.NeedsFirstAdminSetup, AuthUiState.Unauthenticated -> {
                        Scaffold(snackbarHost = { SnackbarHost(authSnackbarHost) }) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                AuthScreen(
                                    needsFirstAdminSetup = state == AuthUiState.NeedsFirstAdminSetup,
                                    lang = lang,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onRegisterFirstAdmin = viewModel::registerFirstSuperAdmin,
                                    onLogin = viewModel::login
                                )
                            }
                        }
                    }
                    is AuthUiState.Authenticated -> {
                        key(state.user.id) {
                            MainAppScaffold(user = state.user, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
