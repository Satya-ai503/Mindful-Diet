package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.ai.AiIngredientItem
import com.example.domain.ai.AiRecipeProposal
import com.example.domain.ai.DeterministicValidationEngine
import com.example.domain.ai.VoiceAssistantManager
import com.example.ui.MainViewModel
import com.example.ui.ai.VoiceAssistantOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.HindiStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulDietTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OmniVoiceRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun mainActivityLaunchesWithoutCrash() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun voiceAssistantManagerHandlesUnavailableRecognizerGracefully() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = VoiceAssistantManager(context)

        manager.startListening("en") { }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertFalse(manager.isListening.value)
        assertNotNull(manager.voiceError.value)

        manager.clearError()
        assertEquals(null, manager.voiceError.value)
        manager.stopSpeaking()
        manager.shutdown()
    }

    @Test
    fun voiceAssistantOverlayRendersRecipeContextAndHindiStringsCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        val proposal = AiRecipeProposal(
            name = "Moong Dal Khichdi",
            description = "Comforting Ayurvedic one-pot meal",
            ingredients = listOf(
                AiIngredientItem(name = "Moong Dal", quantity = 100f, unit = "g"),
                AiIngredientItem(name = "Ghee", quantity = 1f, unit = "tbsp")
            ),
            cookware = listOf("Pressure Cooker"),
            instructions = listOf("Wash dal and rice", "Pressure cook with turmeric"),
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            servings = 2,
            regionalCuisine = "North Indian",
            spiceLevel = "Mild",
            suggestedSubstitutions = emptyList()
        )
        val profile = UserProfileEntity(
            userId = "test_omni_user",
            dietaryPattern = "Vegetarian",
            confirmedPantry = "Moong Dal,Rice,Ghee",
            confirmedEquipment = "Pressure Cooker"
        )
        val recipe = DeterministicValidationEngine.validateRecipe(proposal, profile)

        viewModel.setLanguage(AppLanguage.HINDI)
        viewModel.openOmniVoiceForRecipe(recipe)

        var dismissed = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides HindiStrings) {
                MindfulDietTheme {
                    VoiceAssistantOverlay(
                        viewModel = viewModel,
                        onDismiss = { dismissed = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("omni_voice_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_omni_voice_mic").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_omni_voice_prompt_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_omni_voice_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_close_omni_voice").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, dismissed)
        // Verify Privacy Policy & Terms of Service remain in English even in Hindi mode
        assertEquals("Privacy Policy", HindiStrings.privacyPolicyTitle)
        assertEquals("Terms of Service", HindiStrings.termsOfServiceTitle)
        assertEquals("Privacy Policy", EnglishStrings.privacyPolicyTitle)
        assertEquals("Terms of Service", EnglishStrings.termsOfServiceTitle)
    }

    @Test
    fun generalOmniVoiceOpensAndAnswersSpokenQuery() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        viewModel.setLanguage(AppLanguage.ENGLISH)
        viewModel.openGeneralOmniVoice(startListeningImmediately = false)

        val initialState = viewModel.omniVoiceState.value
        assertNotNull(initialState.activeRecipe)
        assertEquals(1, initialState.messages.size)

        // Simulate speaking a question to NutriBites via Omni Voice
        viewModel.sendOmniVoiceRecipeQuery("How do I cook this recipe step by step?", autoSpeak = true)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        // Wait briefly for coroutine completion
        Thread.sleep(250)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        val updatedState = viewModel.omniVoiceState.value
        assertEquals(true, updatedState.messages.size >= 2)
        assertNotNull(updatedState.lastSpokenResponse)
        viewModel.closeOmniVoice()
    }

    @Test
    fun omniVoiceNeverAutoSubmitsQuestionsWhenUserHasNotSpoken() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        viewModel.setLanguage(AppLanguage.ENGLISH)
        viewModel.openGeneralOmniVoice(startListeningImmediately = false)

        // Verify opening Omni Voice does not auto-start listening or speaking
        assertFalse(viewModel.voiceAssistantManager.isListening.value)
        assertFalse(viewModel.voiceAssistantManager.isSpeaking.value)
        assertEquals(1, viewModel.omniVoiceState.value.messages.size)

        // Trigger mic capture when no speech is present
        viewModel.startOmniVoiceListening()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        Thread.sleep(200)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        // Ensure no automatic or fallback question was added to the conversation
        assertEquals(1, viewModel.omniVoiceState.value.messages.size)
        viewModel.closeOmniVoice()
    }

    @Test
    fun generalOmniVoiceSetsGeneralModeAndDoesNotForceDefaultRecipeInContext() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        viewModel.setLanguage(AppLanguage.ENGLISH)
        viewModel.openGeneralOmniVoice(startListeningImmediately = false)

        val state = viewModel.omniVoiceState.value
        assertEquals(true, state.isGeneralMode)
        assertNotNull(state.activeRecipe)

        val profile = UserProfileEntity(userId = "u_gen", dietaryPattern = "Jain", allergies = "Peanuts")
        val generalContext = viewModel.aiOrchestrator.buildGeneralVoiceContext(profile, "en")
        assertEquals(true, generalContext.contains("GENERAL NUTRITION & CULINARY Q&A"))
        assertEquals(true, generalContext.contains("Jain"))
        assertEquals(true, generalContext.contains("Peanuts"))
        assertFalse(generalContext.contains("Moong Dal Khichdi"))
        viewModel.closeOmniVoice()
    }

    @Test
    fun conversationalQueryReturnsFailureInsteadOfUnrelatedDefaultRecipeWhenCloudFails() = kotlinx.coroutines.runBlocking {
        val failingProvider = object : com.example.domain.ai.AiProvider {
            override suspend fun proposeFoodFit(request: com.example.domain.ai.AiFoodFitRequest) =
                Result.failure<com.example.domain.ai.AiFoodFitProposal>(Exception("Network unavailable"))

            override suspend fun proposeRecipes(promptContext: String, count: Int) =
                Result.failure<List<com.example.domain.ai.AiRecipeProposal>>(Exception("Network unavailable"))

            override suspend fun sendConversationalMessage(
                history: List<com.example.domain.ai.ChatMessage>,
                prompt: String,
                context: String
            ) = Result.failure<String>(Exception("Network unavailable"))
        }

        val orchestrator = com.example.domain.ai.AiOrchestrator(
            context = null,
            firebaseProvider = failingProvider,
            directProvider = failingProvider
        )

        val result = orchestrator.sendConversationalQuery(
            history = emptyList(),
            query = "How much protein is in paneer?",
            profile = UserProfileEntity(userId = "u_qna", dietaryPattern = "Vegetarian"),
            languageCode = "en"
        )

        assertEquals(true, result.isFailure)
        assertFalse(result.exceptionOrNull()?.message.orEmpty().contains("Moong Dal Khichdi"))
    }
}

