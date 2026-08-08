package com.forge.gym

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.forge.gym.ui.ForgeGymApp
import com.forge.gym.ui.GymViewModel
import com.forge.gym.ui.theme.ForgeGymTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as GymApplication).supabase.handleDeepLink(intent)
        setContent {
            val application = application as GymApplication
            val gymViewModel: GymViewModel = viewModel(factory = GymViewModel.Factory(application.repository, application.supabase))
            val state by gymViewModel.uiState.collectAsStateWithLifecycle()
            ForgeGymTheme(darkTheme = state.settings.darkMode) {
                ForgeGymApp(state = state, viewModel = gymViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        (application as GymApplication).supabase.handleDeepLink(intent)
    }
}
