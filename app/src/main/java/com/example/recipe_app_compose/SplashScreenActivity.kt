package com.example.recipe_app_compose

import android.annotation.SuppressLint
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.recipe_app_compose.features.onboarding.presentation.OnboardingScreen
import androidx.lifecycle.lifecycleScope
import com.example.recipe_app_compose.app.RecipeComposeSplashScreen
import com.example.recipe_app_compose.core.onboarding.OnboardingPreferences
import com.example.recipe_app_compose.core.onboarding.StartupDestination
import com.example.recipe_app_compose.core.onboarding.resolveStartupDestination
import com.example.recipe_app_compose.ui.theme.AppTheme
import kotlinx.coroutines.launch

/**
 * Routes launch to onboarding or the recipe activity using the stored completion flag.
 *
 * @author Stefan Bayne
 * @since 2024-10-01
 */
@SuppressLint("CustomSplashScreen")
class SplashScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            val replayOnboarding = BuildConfig.DEBUG &&
                intent.getBooleanExtra("replay_onboarding", false)
            val destination = if (replayOnboarding) {
                StartupDestination.Onboarding
            } else {
                resolveStartupDestination(
                    completedOnboardingVersion = OnboardingPreferences(this@SplashScreenActivity)
                        .completedVersion(),
                )
            }
            setContent {
                AppTheme {
                    var showingSplash by rememberSaveable { mutableStateOf(true) }
                    Surface(Modifier.fillMaxSize()) {
                        Box {
                            if (destination == StartupDestination.Onboarding) {
                                Box(if (showingSplash) Modifier.clearAndSetSemantics {} else Modifier) {
                                    OnboardingScreen(onFinished = {
                                        startActivity(
                                            Intent(this@SplashScreenActivity, MainActivity::class.java)
                                                .putExtra(MainActivity.EXTRA_SHOW_ONBOARDING_COMPLETION, true),
                                        )
                                        finish()
                                    })
                                }
                            }
                            if (showingSplash) {
                                RecipeComposeSplashScreen(onFinished = {
                                    if (destination == StartupDestination.Onboarding) showingSplash = false
                                    else openDestination(destination)
                                })
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openDestination(destination: StartupDestination) {
        val destinationActivity = when (destination) {
            StartupDestination.Onboarding -> OnboardingActivity::class.java
            StartupDestination.Main -> MainActivity::class.java
        }
        startActivity(Intent(this, destinationActivity))
        finish()
    }
}
