package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.ai.AiStudioScreen
import com.example.ui.ai.VoiceAssistantOverlay
import com.example.ui.auth.AuthScreen
import com.example.ui.components.MindfulBottomNav
import com.example.ui.home.HomeScreen
import com.example.ui.logging.QuickLogDialog
import com.example.ui.meals.MealsScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.progress.ProgressScreen
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.HindiStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulDietTheme
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val showQuickLog by viewModel.showQuickLogDialog.collectAsStateWithLifecycle()
            val omniVoiceState by viewModel.omniVoiceState.collectAsStateWithLifecycle()

            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isDarkPref by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "dark" -> true
                "light" -> false
                "system" -> systemDark
                else -> isDarkPref
            }
            val isHighContrast by viewModel.isHighContrast.collectAsStateWithLifecycle()
            val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
            val appStrings = if (currentLanguage == AppLanguage.HINDI) HindiStrings else EnglishStrings

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                MindfulDietTheme(darkTheme = isDark, highContrast = isHighContrast) {
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(snackbarMessage) {
                    snackbarMessage?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearSnackbar()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (isHighContrast) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    } else if (isDark) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_dark_mode),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.bg_light_mode),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    when (destination) {
                        AppDestination.AUTH -> {
                            AuthScreen(viewModel = viewModel)
                        }
                        AppDestination.ONBOARDING -> {
                            OnboardingScreen(viewModel = viewModel)
                        }
                        AppDestination.HOME,
                        AppDestination.MEALS,
                        AppDestination.AI_STUDIO,
                        AppDestination.PROGRESS,
                        AppDestination.PROFILE -> {
                            // Handle back navigation to Home tab
                            BackHandler(enabled = destination != AppDestination.HOME) {
                                viewModel.navigateTo(AppDestination.HOME)
                            }

                            Scaffold(
                                containerColor = Color.Transparent,
                                bottomBar = {
                                    MindfulBottomNav(
                                        currentDestination = destination,
                                        onNavigate = { viewModel.navigateTo(it) },
                                        onQuickLogClick = {
                                            viewModel.openCanonicalMealEditor(com.example.domain.MealCategory.LUNCH)
                                        }
                                    )
                                },
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                modifier = Modifier.fillMaxSize()
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    when (destination) {
                                        AppDestination.HOME -> HomeScreen(viewModel = viewModel)
                                        AppDestination.MEALS -> MealsScreen(viewModel = viewModel)
                                        AppDestination.AI_STUDIO -> AiStudioScreen(viewModel = viewModel)
                                        AppDestination.PROGRESS -> ProgressScreen(viewModel = viewModel)
                                        AppDestination.PROFILE -> ProfileScreen(viewModel = viewModel)
                                        else -> HomeScreen(viewModel = viewModel)
                                    }
                                }
                            }

                            // Quick Log Dialog
                            if (showQuickLog) {
                                QuickLogDialog(viewModel = viewModel)
                            }

                            // Global Omni Voice Chef Overlay
                            if (omniVoiceState.activeRecipe != null) {
                                VoiceAssistantOverlay(
                                    viewModel = viewModel,
                                    onDismiss = { viewModel.closeOmniVoice() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}

