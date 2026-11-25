package com.example.ui.ai

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.MealAnalysisRange
import com.example.domain.MealAnalysisReport
import com.example.domain.MealCategory
import com.example.domain.RestrictionNormalizer
import com.example.domain.ai.ValidatedRecipe
import com.example.domain.ai.ValidationStatus
import com.example.ui.AiChatUiState
import com.example.ui.AiRecipeUiState
import com.example.ui.MainViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    val selectedTab by viewModel.guideSelectedTab.collectAsStateWithLifecycle()
    val recipeState by viewModel.recipeGenerationState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val diaryContextEnabled by viewModel.guideDiaryContextEnabled.collectAsStateWithLifecycle()
    val currentDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val mealAnalysisRange by viewModel.mealAnalysisRange.collectAsStateWithLifecycle()
    val mealAnalysisReport by viewModel.mealAnalysisReport.collectAsStateWithLifecycle()
    val trendContextNote by viewModel.guideTrendContextNote.collectAsStateWithLifecycle()

    var showHowMindfulWorksDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && mealAnalysisReport == null) {
            viewModel.refreshMealAnalysis(mealAnalysisRange)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top Header — Nutri Guide
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_mindful_logo),
                            contentDescription = "NutriBites Logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(
                                text = strings.nutriGuideTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.nutriGuideSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { showHowMindfulWorksDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_how_mindful_works")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = strings.howMindfulWorks,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openGeneralOmniVoice(startListeningImmediately = false) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_ai_studio_header_omni_voice")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = strings.omniVoiceTapToSpeak,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3-Tab Nutri Guide Navigation: Ask Mindful | Create Recipes | Understand My Meals
                TabRow(
                    selectedTabIndex = selectedTab.coerceIn(0, 2),
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.coerceIn(0, 2)]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { viewModel.guideSelectedTab.value = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(strings.tabAskMindful, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
                            }
                        },
                        modifier = Modifier.testTag("tab_ask_chef")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { viewModel.guideSelectedTab.value = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(strings.tabCreateRecipes, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
                            }
                        },
                        modifier = Modifier.testTag("tab_recipe_generator")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = {
                            viewModel.guideSelectedTab.value = 2
                            viewModel.refreshMealAnalysis(mealAnalysisRange)
                        },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(strings.tabUnderstandMeals, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
                            }
                        },
                        modifier = Modifier.testTag("tab_understand_meals")
                    )
                }
            }
        }

        // Tab Body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            when (selectedTab) {
                0 -> AskMindfulTab(
                    state = chatState,
                    diaryContextEnabled = diaryContextEnabled,
                    selectedDate = currentDate,
                    onToggleDiaryContext = { viewModel.setGuideDiaryContextEnabled(it) },
                    onSendMessage = { prompt -> viewModel.sendConversationalQuery(prompt, diaryContextEnabled) },
                    onOpenOmniVoice = { viewModel.openGeneralOmniVoice(startListeningImmediately = false) },
                    onClearChat = { viewModel.clearChatSession() }
                )

                1 -> CreateRecipesTab(
                    state = recipeState,
                    userDiet = userProfile?.dietaryPattern?.ifBlank { "Vegetarian" } ?: "Vegetarian",
                    declaredRestrictions = RestrictionNormalizer.normalizeAndDeduplicate(
                        userProfile?.allergies,
                        userProfile?.exclusions
                    ),
                    onGenerate = { mealType, time, spice ->
                        viewModel.generateAiPersonalizedRecipes(mealType, time, spice, isRefresh = false)
                    },
                    onRefresh = { mealType, time, spice ->
                        viewModel.generateAiPersonalizedRecipes(mealType, time, spice, isRefresh = true)
                    },
                    onSwapRecipe = { recipe, mealType, time, spice ->
                        viewModel.swapSingleAiRecipe(recipe, mealType, time, spice)
                    },
                    onAddRecipeToMeal = { recipe, mealType ->
                        // Prefills canonical meal editor for explicit confirmation — never logs silently!
                        viewModel.logAiRecipeToMeals(recipe, mealType)
                    },
                    onOpenOmniVoice = { recipe -> viewModel.openOmniVoiceForRecipe(recipe) }
                )

                else -> UnderstandMyMealsTab(
                    range = mealAnalysisRange,
                    report = mealAnalysisReport,
                    trendContextNote = trendContextNote,
                    onClearTrendNote = { viewModel.guideTrendContextNote.value = null },
                    onSelectRange = { viewModel.refreshMealAnalysis(it) },
                    onOpenDiary = {
                        viewModel.mealsSelectedTab.value = 0
                        viewModel.navigateTo(com.example.ui.AppDestination.MEALS)
                    }
                )
            }
        }
    }

    if (showHowMindfulWorksDialog) {
        AlertDialog(
            onDismissRequest = { showHowMindfulWorksDialog = false },
            title = { Text(strings.howMindfulWorks, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isHindi) {
                            "1. नियम-आधारित सुरक्षा जांच: एलर्जी, आहार नियम और कैलोरी गणना हमारे निश्चित नियम इंजन और ICMR-NIN मानकों से की जाती है।"
                        } else {
                            "1. Deterministic Safety & Nutrition Rules: Allergen checks, dietary restrictions, and meal totals use our deterministic engine and ICMR-NIN reference tables."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (isHindi) {
                            "2. डायरी संदर्भ नियंत्रण: 'माइंडफुल से पूछें' में आपकी भोजन डायरी डिफ़ॉल्ट रूप से बंद रहती है। जब आप इसे चालू करते हैं, तभी चयनित तिथि के पुष्ट भोजन साझा किए जाते हैं।"
                        } else {
                            "2. Explicit Diary Context Control: In Ask Mindful, diary context is OFF by default. Confirmed meals from your selected local date are only referenced when you turn it on."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (isHindi) {
                            "3. स्वचालित लॉगिंग नहीं: रेसिपी देखना, बनाना या पूछना कभी भी अपने आप भोजन दर्ज नहीं करता — केवल आपकी स्पष्ट पुष्टि से ही भोजन सहेजा जाता है।"
                        } else {
                            "3. No Silent Logging: Viewing, asking about, or creating recipes never logs consumption. Meals are recorded only after you confirm in the meal editor."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (isHindi) {
                            "4. चिकित्सीय सलाह नहीं: यह सामान्य पोषण मार्गदर्शन है, चिकित्सीय निदान या उपचार नहीं।"
                        } else {
                            "4. Not Medical Advice: Guidance is informational only and does not replace professional medical or dietetic care."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showHowMindfulWorksDialog = false }) {
                    Text(strings.understood)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskMindfulTab(
    state: AiChatUiState,
    diaryContextEnabled: Boolean,
    selectedDate: String,
    onToggleDiaryContext: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenOmniVoice: () -> Unit,
    onClearChat: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    var inputText by remember { mutableStateOf("") }
    var lastSubmittedPrompt by remember { mutableStateOf<String?>(null) }
    val chatScrollState = rememberScrollState()

    val starterPrompts = listOf(
        strings.promptQuickDinner,
        strings.promptPaneerSub,
        strings.promptJainTips
    )

    LaunchedEffect(state.messages.size, state.isLoading) {
        chatScrollState.animateScrollTo(chatScrollState.maxValue)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Explicit Diary Context Toggle (OFF by default)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_guide_diary_context_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isHindi) "चयनित तिथि की डायरी शामिल करें ($selectedDate)" else "Include confirmed diary ($selectedDate)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (diaryContextEnabled) {
                            if (isHindi) "सक्रिय: केवल $selectedDate के पुष्ट भोजन संदर्भ में जोड़े जाएंगे। सामान्य जानकारी, चिकित्सीय सलाह नहीं।"
                            else "Enabled: shares confirmed meals from $selectedDate as context. General guidance only."
                        } else {
                            if (isHindi) "बंद (डिफ़ॉल्ट): आपके भोजन रिकॉर्ड साझा नहीं किए जा रहे हैं।"
                            else "Off by default: your food diary records are not included in chat prompts."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = diaryContextEnabled,
                    onCheckedChange = onToggleDiaryContext,
                    modifier = Modifier.testTag("switch_guide_diary_context")
                )
            }
        }

        // Expanded Full-Height Ask Mindful Conversation Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("card_ask_mindful_expanded")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tabAskMindful,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TextButton(onClick = onOpenOmniVoice) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isHindi) "वॉइस" else "Voice", fontSize = 12.sp)
                        }
                        TextButton(onClick = onClearChat) {
                            Text(if (isHindi) "साफ़ करें" else "Clear", fontSize = 12.sp)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Expandable scrollable message list filling the card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(chatScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.messages.forEach { msg ->
                        val isUser = msg.isFromUser
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp
                                ),
                                color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (state.isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = strings.chefThinking,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                lastSubmittedPrompt?.let { retryPrompt ->
                                    TextButton(onClick = { onSendMessage(retryPrompt) }) {
                                        Text(if (isHindi) "पुनः प्रयास" else "Retry")
                                    }
                                }
                            }
                        }
                    }
                }

                // Starter Prompts anchored inside the expanded card
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    starterPrompts.forEach { starter ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                lastSubmittedPrompt = starter
                                onSendMessage(starter)
                            },
                            label = { Text(starter, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                // Input Row anchored at the bottom of the expanded card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(strings.chefInputPlaceholder, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_chef_chat")
                    )
                    Button(
                        enabled = inputText.isNotBlank() && !state.isLoading,
                        onClick = {
                            val prompt = inputText.trim()
                            lastSubmittedPrompt = prompt
                            inputText = ""
                            onSendMessage(prompt)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("btn_send_chef_chat")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.sendBtn,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRecipesTab(
    state: AiRecipeUiState,
    userDiet: String,
    declaredRestrictions: com.example.domain.NormalizedRestrictions,
    onGenerate: (mealType: String, time: Int, spice: String) -> Unit,
    onRefresh: (mealType: String, time: Int, spice: String) -> Unit,
    onSwapRecipe: (ValidatedRecipe, String, Int, String) -> Unit,
    onAddRecipeToMeal: (ValidatedRecipe, String) -> Unit,
    onOpenOmniVoice: (ValidatedRecipe) -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    var mealCategory by remember { mutableStateOf(MealCategory.LUNCH) }
    var maxTime by remember { mutableIntStateOf(30) }
    var spiceLevel by remember { mutableStateOf("Medium") }

    val timeOptions = listOf(15, 30, 45)
    val spiceOptions = listOf("Mild", "Medium", "Spicy")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Controls + Saved Restrictions Guard Banner
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.tabCreateRecipes, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = AppLocalizer.localizeDietaryPattern(userDiet, strings.language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Active safety guard banner (preferences never override declared restrictions)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        val restrictionSummary = buildString {
                            if (declaredRestrictions.allergies.isNotEmpty()) {
                                append(if (isHindi) "एलर्जी सुरक्षा सक्रिय: " else "Allergen guard active: ")
                                append(declaredRestrictions.allergies.joinToString(", "))
                                append(". ")
                            }
                            if (declaredRestrictions.exclusions.isNotEmpty()) {
                                append(if (isHindi) "परहेज: " else "Exclusions: ")
                                append(declaredRestrictions.exclusions.joinToString(", "))
                                append(". ")
                            }
                            append(
                                if (isHindi) "व्यंजन बनाने के विकल्प आपके सहेजे गए आहार और एलर्जी नियमों को नहीं बदल सकते।"
                                else "Recipe preferences cannot override your saved dietary pattern or declared restrictions."
                            )
                        }
                        Text(restrictionSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Text(strings.selectMealType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MealCategory.ALL_IN_ORDER.forEach { cat ->
                        val label = when (cat) {
                            MealCategory.BREAKFAST -> strings.breakfast
                            MealCategory.LUNCH -> strings.lunch
                            MealCategory.DINNER -> strings.dinner
                            MealCategory.SNACKS -> strings.snack
                        }
                        FilterChip(
                            selected = mealCategory == cat,
                            onClick = { mealCategory = cat },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                Text(if (isHindi) "अधिकतम समय:" else "Max Time:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeOptions.forEach { t ->
                        FilterChip(
                            selected = maxTime == t,
                            onClick = { maxTime = t },
                            label = { Text(if (isHindi) "$t मिनट" else "$t mins", fontSize = 12.sp) }
                        )
                    }
                }

                Text(strings.spiceLevel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    spiceOptions.forEach { sp ->
                        FilterChip(
                            selected = spiceLevel == sp,
                            onClick = { spiceLevel = sp },
                            label = { Text(AppLocalizer.localizeSpice(sp, strings.language), fontSize = 12.sp) }
                        )
                    }
                }

                Button(
                    onClick = { onGenerate(mealCategory.storageName, maxTime, spiceLevel) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_generate_recipes")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.generateRecipesBtn)
                }
            }
        }

        // Generation Result
        when (state) {
            is AiRecipeUiState.Idle -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Kitchen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Text(
                            text = if (isHindi) {
                                "उपलब्ध सामग्री, बर्तन और आहार नियमों के अनुसार व्यंजन बनाने के लिए ऊपर बटन दबाएं।"
                            } else {
                                "Tap Generate above to create recipes checked against your confirmed pantry, cookware, and saved dietary restrictions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is AiRecipeUiState.Loading -> {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isHindi) "व्यंजन तैयार हो रहे हैं..." else "Creating personalized recipes...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            is AiRecipeUiState.Error -> {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onGenerate(mealCategory.storageName, maxTime, spiceLevel) }) {
                            Text(strings.retryGeneration)
                        }
                    }
                }
            }

            is AiRecipeUiState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "तैयार व्यंजन (${state.recipes.size})" else "Created Recipes (${state.recipes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { onRefresh(mealCategory.storageName, maxTime, spiceLevel) },
                        modifier = Modifier.testTag("btn_refresh_recipes")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isHindi) "नए व्यंजन" else "Refresh", fontSize = 12.sp)
                    }
                }

                state.recipes.forEach { recipe ->
                    ValidatedRecipeCard(
                        recipe = recipe,
                        onSwap = { onSwapRecipe(recipe, mealCategory.storageName, maxTime, spiceLevel) },
                        onAddToMeal = { onAddRecipeToMeal(recipe, mealCategory.storageName) },
                        onOpenOmniVoice = { onOpenOmniVoice(recipe) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ValidatedRecipeCard(
    recipe: ValidatedRecipe,
    onSwap: () -> Unit,
    onAddToMeal: () -> Unit,
    onOpenOmniVoice: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    var expanded by remember(recipe.recipeId) { mutableStateOf(false) }
    val hasPartial = recipe.caloriesPerServing == null || recipe.proteinPerServing == null || recipe.carbsPerServing == null || recipe.fatPerServing == null

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ai_recipe_${recipe.recipeId}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(recipe.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${AppLocalizer.localizeRegion(recipe.regionalCuisine, strings.language)} • ${recipe.prepTimeMinutes + recipe.cookTimeMinutes} ${strings.mins} • ${recipe.servings} ${strings.servings}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onSwap, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = if (isHindi) "बदलें" else "Swap recipe", tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (recipe.validationStatus != ValidationStatus.BLOCKED && recipe.missingPantryItems.isNotEmpty()) {
                Text(
                    text = "${strings.missingPantryItemsLabel} ${recipe.missingPantryItems.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                    Text(
                        text = "${recipe.caloriesPerServing?.toInt()?.let { "$it kcal" } ?: strings.unknown} / ${if (isHindi) "सर्विंग" else "serving"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = "P: ${recipe.proteinPerServing?.let { "${it}g" } ?: strings.unknown} • C: ${recipe.carbsPerServing?.let { "${it}g" } ?: strings.unknown} • F: ${recipe.fatPerServing?.let { "${it}g" } ?: strings.unknown}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (hasPartial) {
                Text(
                    text = if (isHindi) "नोट: कुछ पोषण अनुमान अज्ञात हैं (शून्य नहीं माने गए)।"
                    else "Note: some nutrient estimates are unknown (not treated as zero).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) strings.hideRecipeDetails else strings.viewIngredientsInstructions, fontSize = 12.sp)
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
            }

            if (expanded) {
                HorizontalDivider()
                Text("${strings.ingredientsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                recipe.ingredients.forEach { ing ->
                    Text("• ${ing.quantity} ${ing.unit} ${ing.name}", style = MaterialTheme.typography.bodySmall)
                }
                Text("${strings.instructionsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                recipe.instructions.forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                }
                if (recipe.substitutionDiffs.isNotEmpty()) {
                    Text("${strings.substitutionsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    recipe.substitutionDiffs.forEach { sub ->
                        Text("• ${sub.originalIngredient} → ${sub.substitutedIngredient} (${sub.reason})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenOmniVoice,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isHindi) "वॉइस गाइड" else "Voice Guide", fontSize = 12.sp)
                }
                Button(
                    onClick = onAddToMeal,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_add_ai_recipe_${recipe.recipeId}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isHindi) "भोजन में जोड़ें" else "Add to Meal", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun UnderstandMyMealsTab(
    range: MealAnalysisRange,
    report: MealAnalysisReport?,
    trendContextNote: String?,
    onClearTrendNote: () -> Unit,
    onSelectRange: (MealAnalysisRange) -> Unit,
    onOpenDiary: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!trendContextNote.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_trend_context_note")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "प्रगति संदर्भ: $trendContextNote" else "From Progress: $trendContextNote",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearTrendNote, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Range Chips: Today | Last 7 Days
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = range == MealAnalysisRange.TODAY,
                onClick = { onSelectRange(MealAnalysisRange.TODAY) },
                label = { Text(if (isHindi) "आज" else "Today") },
                modifier = Modifier.testTag("chip_analysis_today")
            )
            FilterChip(
                selected = range == MealAnalysisRange.LAST_7_DAYS,
                onClick = { onSelectRange(MealAnalysisRange.LAST_7_DAYS) },
                label = { Text(if (isHindi) "पिछले 7 दिन" else "Last 7 Days") },
                modifier = Modifier.testTag("chip_analysis_7_days")
            )
        }

        if (report == null) {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            // Data Coverage Disclosure Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_meal_analysis_coverage")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isHindi) "डेटा कवरेज (${report.startDate} – ${report.endDate})" else "Data Coverage (${report.startDate} – ${report.endDate})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isHindi) {
                            "${report.totalDaysInRange} में से ${report.recordedDaysCount} दिन भोजन दर्ज • ${report.totalConfirmedItems} पुष्ट आइटम"
                        } else {
                            "${report.recordedDaysCount} of ${report.totalDaysInRange} day(s) with logged meals • ${report.totalConfirmedItems} confirmed item(s)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (report.partialItemsCount > 0) {
                        Text(
                            text = if (isHindi) {
                                "${report.partialItemsCount} आइटम में कुछ पोषक मान अज्ञात हैं (शून्य नहीं माने गए)।"
                            } else {
                                "${report.partialItemsCount} item(s) have partial/unknown nutrient fields (not treated as zero)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (report.averageKnownCaloriesPerRecordedDay != null) {
                        Text(
                            text = if (isHindi) {
                                "दर्ज दिनों का औसत कैलोरी: ${report.averageKnownCaloriesPerRecordedDay.toInt()} kcal/दिन"
                            } else {
                                "Average across recorded days: ${report.averageKnownCaloriesPerRecordedDay.toInt()} kcal/day"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Evidence-backed deterministic findings
            report.findings.forEach { finding ->
                val isWarning = finding.titleEn.contains("Restriction", ignoreCase = true) ||
                    finding.titleEn.contains("verify", ignoreCase = true)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isWarning) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (isWarning) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isHindi) finding.titleHi else finding.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isHindi) finding.detailHi else finding.detailEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (report.totalConfirmedItems == 0) {
                OutlinedButton(
                    onClick = onOpenDiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isHindi) "मेरी डायरी खोलें" else "Open My Diary to Log Meals")
                }
            }

            // Non-medical disclaimer
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isHindi) {
                        "यह विश्लेषण केवल आपके पुष्ट भोजन रिकॉर्ड और सहेजे गए लक्ष्यों पर आधारित है। यह चिकित्सीय निदान या एलर्जी सुरक्षा की गारंटी नहीं है।"
                    } else {
                        "Analysis is based solely on your confirmed meal logs and saved targets. It is general wellness information, not medical diagnosis or an allergen safety guarantee."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}
