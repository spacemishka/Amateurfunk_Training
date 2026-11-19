package com.spacemishka.app.amateurfunktraining.feature.morse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.HangmanViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.MemoryViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.MorseViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.NavGraph
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.QsoSimulatorViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.TreasureHuntViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.TypingChallengeViewModel
import com.spacemishka.app.amateurfunktraining.feature.morse.ui.theme.MorseTrainerTheme

/**
 * Enclosed entry point for the MorseTrainer feature within AmateurfunkTraining.
 * Retains the distinctive dark slate / amber color palette for visual differentiation.
 */
@Composable
fun MorseContainerScreen(
    onNavigateBackToApp: () -> Unit
) {
    val navController = rememberNavController()

    val morseViewModel: MorseViewModel = viewModel()
    val hangmanViewModel: HangmanViewModel = viewModel()
    val treasureHuntViewModel: TreasureHuntViewModel = viewModel()
    val typingChallengeViewModel: TypingChallengeViewModel = viewModel()
    val memoryViewModel: MemoryViewModel = viewModel()
    val qsoSimulatorViewModel: QsoSimulatorViewModel = viewModel()

    val backStackEntry = navController.currentBackStackEntryAsState().value
    val currentRoute = backStackEntry?.destination?.route

    // Handle back button: if at start destination ("profiles" or "dashboard"), return to main app
    BackHandler {
        if (currentRoute == "profiles" || currentRoute == "dashboard" || currentRoute == null) {
            morseViewModel.releaseAudio()
            onNavigateBackToApp()
        } else {
            navController.popBackStack()
        }
    }

    MorseTrainerTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0F172A) // Retain MorseTrainer dark slate background
        ) {
            NavGraph(
                navController = navController,
                viewModel = morseViewModel,
                hangmanViewModel = hangmanViewModel,
                treasureHuntViewModel = treasureHuntViewModel,
                typingChallengeViewModel = typingChallengeViewModel,
                memoryViewModel = memoryViewModel,
                qsoSimulatorViewModel = qsoSimulatorViewModel
            )
        }
    }
}
