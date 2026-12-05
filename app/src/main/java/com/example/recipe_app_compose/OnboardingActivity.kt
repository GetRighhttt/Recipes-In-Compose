package com.example.recipe_app_compose

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.recipe_app_compose.core.components.AppLoadingIndicator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.recipe_app_compose.features.onboarding.presentation.OnboardingScreen
import com.example.recipe_app_compose.ui.theme.AppTheme

/**
 * Hosts shared onboarding and opens the recipe activity when the user finishes.
 *
 * @author Stefan Bayne
 * @since 2026-08-21
 */
class OnboardingActivity : ComponentActivity() {
    private var isStartingHandoff = false
    private var showingReplayLoader by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                if (showingReplayLoader) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AppLoadingIndicator(size = 44.dp)
                        }
                    }
                } else {
                    OnboardingScreen(onFinished = ::startOnboardingHandoff)
                }
            }
        }
    }

    private fun startOnboardingHandoff() {
        if (isStartingHandoff) return
        isStartingHandoff = true
        if (intent.getBooleanExtra("replay_onboarding", false)) {
            showingReplayLoader = true
            lifecycleScope.launch {
                delay(1_200)
                finish()
            }
            return
        }

        startActivity(
            Intent(this, MainActivity::class.java).putExtra(
                MainActivity.EXTRA_SHOW_ONBOARDING_COMPLETION,
                true,
            )
        )
        finish()
    }
}
