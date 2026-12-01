package com.example.ui

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreloadedData
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.FeedbackRepository
import com.example.data.repository.MindfulDietRepository
import com.example.domain.FoodFitAssessment
import com.example.domain.FoodFitEngine
import com.example.domain.NutritionCalculator
import com.example.domain.RecipeEvaluation
import com.example.domain.RecipeRecommendationEngine
import com.example.domain.ai.AiFoodFitProposal
import com.example.domain.ai.AiOrchestrator
import com.example.domain.ai.ChatMessage
import com.example.domain.ai.ValidatedRecipe
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

sealed interface AiFoodFitUiState {
    data object Idle : AiFoodFitUiState
    data object Loading : AiFoodFitUiState
    data class Success(val assessment: FoodFitAssessment, val proposal: AiFoodFitProposal) : AiFoodFitUiState
    data class Error(val message: String) : AiFoodFitUiState
}

sealed interface AiRecipeUiState {
    data object Idle : AiRecipeUiState
    data object Loading : AiRecipeUiState
    data class Success(val recipes: List<ValidatedRecipe>) : AiRecipeUiState
    data class Error(val message: String) : AiRecipeUiState
}

data class AiChatUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            isFromUser = false,
            text = "Namaste! I am your Ahar Kosh Chef & Ayurvedic Guide. Ask me about recipe adjustments, Ayurvedic properties, or smart ingredient substitutions."
        )
    ),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class OmniVoiceUiState(
    val activeRecipe: ValidatedRecipe? = null,
    val isGeneralMode: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val isThinking: Boolean = false,
    val lastSpokenResponse: String? = null,
    val errorMessage: String? = null
)

enum class AppDestination {
    AUTH,
    ONBOARDING,
    HOME,
    MEALS,
    AI_STUDIO,
    PROGRESS,
    PROFILE
}

data class DailyNutritionSummary(
    val totalCalories: Float?,
    val totalProtein: Float?,
    val totalCarbs: Float?,
    val totalFat: Float?,
    val totalFiber: Float?,
    val hasValidTarget: Boolean,
    val targetCalories: Int?,
    val caloriesLeft: Int?
)

data class DayTrend(
    val dayLabel: String,
    val dateString: String,
    val calories: Float,
    val waterMl: Int,
    val steps: Int
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    val syncManager = com.example.data.cloud.FirestoreSyncManager(application)
    val authRepo = AuthRepository(database, syncManager, application)
    val dietRepo = MindfulDietRepository(database, syncManager)
    val feedbackRepo = FeedbackRepository(database, syncManager)

    val feedbacks: StateFlow<List<FeedbackEntity>> = feedbackRepo.getAllFeedbacksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreloadedData.sampleFeedbacks)

    private val _currentDestination = MutableStateFlow(AppDestination.AUTH)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _activeUserId = MutableStateFlow<String?>(authRepo.getActiveUserId())
    val activeUserId: StateFlow<String?> = _activeUserId.asStateFlow()

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _currentUserProfile = MutableStateFlow<UserProfileEntity?>(null)
    val currentUserProfile: StateFlow<UserProfileEntity?> = _currentUserProfile.asStateFlow()

    private val _currentDate = MutableStateFlow(com.example.domain.LocalDateUtils.todayLocalDate())
    val currentDate: StateFlow<String> = _currentDate.asStateFlow()

    // Canonical single-container meals for selected local date (shared across Home, Meals, Progress, Guide)
    private val _canonicalDayContainers = MutableStateFlow<List<com.example.domain.CanonicalMealContainer>>(
        com.example.domain.MealCategory.ALL_IN_ORDER.map { cat ->
            com.example.domain.CanonicalMealContainer(null, cat, _currentDate.value, emptyList())
        }
    )
    val canonicalDayContainers: StateFlow<List<com.example.domain.CanonicalMealContainer>> = _canonicalDayContainers.asStateFlow()

    private val _targetHistory = MutableStateFlow<List<com.example.data.local.entity.TargetHistoryEntity>>(emptyList())
    val targetHistory: StateFlow<List<com.example.data.local.entity.TargetHistoryEntity>> = _targetHistory.asStateFlow()

    private val _dailyCanonicalSummary = MutableStateFlow(
        com.example.domain.CanonicalNutritionAggregator.summarizeDay(_currentDate.value, _canonicalDayContainers.value, null)
    )
    val dailyCanonicalSummary: StateFlow<com.example.domain.CanonicalDailySummary> = _dailyCanonicalSummary.asStateFlow()

    private val _eatingInsightsReport = MutableStateFlow(
        com.example.domain.EatingInsightsEngine.evaluate(_currentDate.value, _canonicalDayContainers.value, null, null, 0)
    )
    val eatingInsightsReport: StateFlow<com.example.domain.EatingInsightsReport> = _eatingInsightsReport.asStateFlow()

    private val _sevenDaySummary = MutableStateFlow<com.example.domain.SevenDayTrendSummary?>(null)
    val sevenDaySummary: StateFlow<com.example.domain.SevenDayTrendSummary?> = _sevenDaySummary.asStateFlow()

    private val _mealAnalysisRange = MutableStateFlow(com.example.domain.MealAnalysisRange.LAST_7_DAYS)
    val mealAnalysisRange: StateFlow<com.example.domain.MealAnalysisRange> = _mealAnalysisRange.asStateFlow()

    private val _mealAnalysisReport = MutableStateFlow<com.example.domain.MealAnalysisReport?>(null)
    val mealAnalysisReport: StateFlow<com.example.domain.MealAnalysisReport?> = _mealAnalysisReport.asStateFlow()

    private val _dataRevision = MutableStateFlow(0L)
    val dataRevision: StateFlow<Long> = _dataRevision.asStateFlow()

    private val _isRefreshStale = MutableStateFlow(false)
    val isRefreshStale: StateFlow<Boolean> = _isRefreshStale.asStateFlow()

    private val _isWaterWriteInFlight = MutableStateFlow(false)
    val isWaterWriteInFlight: StateFlow<Boolean> = _isWaterWriteInFlight.asStateFlow()

    private val _isMealWriteInFlight = MutableStateFlow(false)
    val isMealWriteInFlight: StateFlow<Boolean> = _isMealWriteInFlight.asStateFlow()

    // Logs for selected local date (derived from canonical containers)
    private val _todayMealLogs = MutableStateFlow<List<MealLogEntity>>(emptyList())
    val todayMealLogs: StateFlow<List<MealLogEntity>> = _todayMealLogs.asStateFlow()

    val allFoods: StateFlow<List<FoodEntity>> = dietRepo.getAllFoodsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreloadedData.foods)

    val allRecipes: StateFlow<List<RecipeEntity>> = dietRepo.getAllRecipesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreloadedData.recipes)

    private val _recentMeals = MutableStateFlow<List<MealLogEntity>>(emptyList())
    val recentMeals: StateFlow<List<MealLogEntity>> = _recentMeals.asStateFlow()

    // Water & Activity for selected local date
    private val _todayWaterLogs = MutableStateFlow<List<WaterLogEntity>>(emptyList())
    val todayWaterLogs: StateFlow<List<WaterLogEntity>> = _todayWaterLogs.asStateFlow()

    private val _todayActivityLog = MutableStateFlow<ActivityLogEntity?>(null)
    val todayActivityLog: StateFlow<ActivityLogEntity?> = _todayActivityLog.asStateFlow()

    // Feedback messages
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Weekly Trends (legacy compatibility + 7-day trend points)
    private val _weeklyTrends = MutableStateFlow<List<DayTrend>>(emptyList())
    val weeklyTrends: StateFlow<List<DayTrend>> = _weeklyTrends.asStateFlow()

    // Centralized Canonical Meal Editor Dialog State & Prefill
    data class MealEditorPrefill(
        val food: FoodEntity? = null,
        val customName: String = "",
        val portionQuantity: Float = 1f,
        val portionUnit: String = "Katori",
        val calories: Float? = null,
        val protein: Float? = null,
        val carbs: Float? = null,
        val fat: Float? = null,
        val fiber: Float? = null,
        val nutritionSource: String = "ICMR/IFCT",
        val servingBasis: String = "per serving",
        val editingItem: MealLogEntity? = null
    )

    val showQuickLogDialog = MutableStateFlow(false)
    val quickLogPreselectedMealType = MutableStateFlow(com.example.domain.MealCategory.LUNCH.storageName)
    val quickLogTargetDate = MutableStateFlow(_currentDate.value)
    val mealEditorPrefill = MutableStateFlow<MealEditorPrefill?>(null)

    // Cross-screen tab persistence
    val mealsSelectedTab = MutableStateFlow(0)     // 0 = My Diary (default), 1 = Find Recipes, 2 = Check Food
    val guideSelectedTab = MutableStateFlow(0)     // 0 = Ask Mindful, 1 = Create Recipes, 2 = Understand My Meals
    val progressSelectedTab = MutableStateFlow(0)  // 0 = Calories (default), 1 = Water, 2 = Steps
    val guideDiaryContextEnabled = MutableStateFlow(false) // OFF by default per Nutri Guide FRD
    val guideTrendContextNote = MutableStateFlow<String?>(null)

    // Recipe & Food-Fit Selection State
    val selectedRecipeForDetail = MutableStateFlow<RecipeEvaluation?>(null)
    val selectedFoodForFitAssessment = MutableStateFlow<Pair<FoodEntity, FoodFitAssessment>?>(null)

    // Language & Theme Management
    private val prefs = getApplication<Application>().getSharedPreferences("mindful_diet_prefs", android.content.Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        prefs.getString(KEY_THEME_MODE, null)
            ?: if (prefs.getBoolean(KEY_DARK_MODE, false)) "dark" else "light"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isHighContrast = MutableStateFlow(prefs.getBoolean(KEY_HIGH_CONTRAST, false))
    val isHighContrast: StateFlow<Boolean> = _isHighContrast.asStateFlow()

    private val initialLanguage: AppLanguage = run {
        val saved = prefs.getString("selected_language", null)
        if (saved != null) {
            AppLanguage.fromCode(saved)
        } else {
            val systemLang = Locale.getDefault().language
            if (systemLang.equals("hi", ignoreCase = true)) AppLanguage.HINDI else AppLanguage.ENGLISH
        }
    }

    private val _currentLanguage = MutableStateFlow(initialLanguage)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    fun setThemeMode(mode: String) {
        val normalized = when (mode.lowercase(Locale.ROOT)) {
            "dark" -> "dark"
            "light" -> "light"
            else -> "system"
        }
        val darkFlag = normalized == "dark"
        _themeMode.value = normalized
        val current = _currentUserProfile.value
        if (current != null) {
            updateProfile(current.copy(themeMode = normalized, darkModeTheme = darkFlag))
        } else {
            _isDarkMode.value = darkFlag
            prefs.edit {
                putString(KEY_THEME_MODE, normalized)
                putBoolean(KEY_DARK_MODE, darkFlag)
                putBoolean(KEY_PENDING_THEME_SYNC, true)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        setThemeMode(if (enabled) "dark" else "light")
    }

    fun setHighContrast(enabled: Boolean) {
        val current = _currentUserProfile.value
        if (current != null) {
            updateProfile(current.copy(highContrastTheme = enabled))
        } else {
            _isHighContrast.value = enabled
            prefs.edit {
                putBoolean(KEY_HIGH_CONTRAST, enabled)
                putBoolean(KEY_PENDING_THEME_SYNC, true)
            }
        }
    }

    private fun applyLoadedProfileTheme(profile: UserProfileEntity?): UserProfileEntity? {
        if (profile == null) return null
        val pendingThemeSync = prefs.getBoolean(KEY_PENDING_THEME_SYNC, false)
        return if (pendingThemeSync) {
            val localDark = prefs.getBoolean(KEY_DARK_MODE, profile.darkModeTheme)
            val localHC = prefs.getBoolean(KEY_HIGH_CONTRAST, profile.highContrastTheme)
            val localMode = prefs.getString(KEY_THEME_MODE, null) ?: if (localDark) "dark" else "light"
            _themeMode.value = localMode
            _isDarkMode.value = localDark
            _isHighContrast.value = localHC
            profile.copy(darkModeTheme = localDark, highContrastTheme = localHC, themeMode = localMode)
        } else {
            val resolvedMode = when (profile.themeMode.lowercase(Locale.ROOT)) {
                "dark" -> "dark"
                "light" -> "light"
                "system" -> if (profile.darkModeTheme) "dark" else "system"
                else -> if (profile.darkModeTheme) "dark" else "light"
            }
            _themeMode.value = resolvedMode
            _isDarkMode.value = profile.darkModeTheme
            _isHighContrast.value = profile.highContrastTheme
            prefs.edit {
                putString(KEY_THEME_MODE, resolvedMode)
                putBoolean(KEY_DARK_MODE, profile.darkModeTheme)
                putBoolean(KEY_HIGH_CONTRAST, profile.highContrastTheme)
            }
            profile.copy(themeMode = resolvedMode)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
        prefs.edit { putString("selected_language", lang.code) }
        // If chat has the default greeting, update to match language
        if (_chatUiState.value.messages.size == 1 && !_chatUiState.value.messages[0].isFromUser) {
            val greeting = if (lang == AppLanguage.HINDI) {
                "नमस्ते! मैं आपका आहार कोष शेफ और आयुर्वेदिक मार्गदर्शक हूँ। मुझसे किसी भी रेसिपी, आयुर्वेदिक गुण या सामग्री के स्वस्थ विकल्पों के बारे में पूछें।"
            } else {
                "Namaste! I am your Ahar Kosh Chef & Ayurvedic Guide. Ask me about recipe adjustments, Ayurvedic properties, or smart ingredient substitutions."
            }
            _chatUiState.value = _chatUiState.value.copy(
                messages = listOf(ChatMessage(isFromUser = false, text = greeting))
            )
        }
    }

    fun toggleLanguage() {
        val next = if (_currentLanguage.value == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        setLanguage(next)
    }

    init {
        // Pre-seed data check on IO dispatcher
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (database.foodDao().getCount() < PreloadedData.foods.size) {
                    database.foodDao().insertAllFoods(PreloadedData.foods)
                }
                if (database.recipeDao().getCount() < PreloadedData.recipes.size) {
                    database.recipeDao().insertAllRecipes(PreloadedData.recipes)
                }
                if (database.feedbackDao().getAllFeedbacks().isEmpty()) {
                    database.feedbackDao().insertAllFeedbacks(PreloadedData.sampleFeedbacks)
                }
            }
            refreshFeedbacks()
            checkExistingSession()
        }
    }

    private suspend fun checkExistingSession() {
        val uid = authRepo.getActiveUserId()
        if (uid != null) {
            // Pull data from Cloud Firestore first in case user logged items on mobile phone
            try {
                val preferLocalTheme = prefs.getBoolean(KEY_PENDING_THEME_SYNC, false)
                val syncedPending = withContext(Dispatchers.IO) {
                    syncManager.pullAllUserDataIntoRoom(uid, database, preferLocalTheme = preferLocalTheme)
                }
                if (preferLocalTheme && syncedPending) {
                    prefs.edit { putBoolean(KEY_PENDING_THEME_SYNC, false) }
                }
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Initial cloud sync failed: ${e.message}")
            }

            val user = authRepo.getUser(uid)
            _currentUser.value = user
            val profile = applyLoadedProfileTheme(dietRepo.getProfile(uid))
            if (profile != null) {
                _activeUserId.value = uid
                _currentUserProfile.value = profile
                _currentDestination.value = AppDestination.HOME
                lastCloudSyncMs = System.currentTimeMillis()
                refreshTodayData()
            } else {
                _currentDestination.value = AppDestination.AUTH
            }
        } else {
            _currentDestination.value = AppDestination.AUTH
        }
    }

    fun navigateTo(dest: AppDestination) {
        _currentDestination.value = dest
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private var refreshJob: Job? = null
    private var localProfileWriteJob: Job? = null
    private var lastCloudSyncMs: Long = 0L

    fun selectDate(dateString: String) {
        if (!com.example.domain.LocalDateUtils.isValidIsoDate(dateString)) return
        _currentDate.value = dateString
        quickLogTargetDate.value = dateString
        refreshTodayData(forceCloudSync = false)
    }

    fun shiftSelectedDate(deltaDays: Int) {
        val next = com.example.domain.LocalDateUtils.shiftLocalDate(_currentDate.value, deltaDays)
        val today = com.example.domain.LocalDateUtils.todayLocalDate()
        // Allow browsing past dates and today; clamp future dates to today
        val clamped = if (next > today) today else next
        selectDate(clamped)
    }

    fun openCanonicalMealEditor(
        category: com.example.domain.MealCategory,
        dateString: String = _currentDate.value,
        prefill: MealEditorPrefill? = null
    ) {
        quickLogPreselectedMealType.value = category.storageName
        quickLogTargetDate.value = dateString
        mealEditorPrefill.value = prefill
        showQuickLogDialog.value = true
    }

    fun closeCanonicalMealEditor() {
        showQuickLogDialog.value = false
        mealEditorPrefill.value = null
    }

    fun openGuideUnderstandTrend(metricLabel: String, range: com.example.domain.MealAnalysisRange = com.example.domain.MealAnalysisRange.LAST_7_DAYS) {
        _mealAnalysisRange.value = range
        guideTrendContextNote.value = metricLabel
        guideSelectedTab.value = 2 // Understand My Meals
        _currentDestination.value = AppDestination.AI_STUDIO
        refreshMealAnalysis(range)
    }

    fun refreshTodayData(forceCloudSync: Boolean = false) {
        val uid = _activeUserId.value ?: return
        val date = _currentDate.value
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            // Ensure any just-triggered local Room profile save completes before reading
            localProfileWriteJob?.join()

            // 1. Immediately display local data from Room on IO dispatcher
            loadLocalTodayState(uid, date, refreshFailed = false)

            // 2. Pull Cloud Firestore updates (throttled unless explicitly forced by user)
            val now = System.currentTimeMillis()
            if (!forceCloudSync && (now - lastCloudSyncMs) < 5_000L) {
                return@launch
            }
            try {
                val preferLocalTheme = prefs.getBoolean(KEY_PENDING_THEME_SYNC, false)
                val themeSnapshotDark = _isDarkMode.value
                val themeSnapshotHC = _isHighContrast.value
                val syncedPending = withContext(Dispatchers.IO) {
                    syncManager.pullAllUserDataIntoRoom(uid, database, preferLocalTheme = preferLocalTheme)
                }
                if (preferLocalTheme && syncedPending &&
                    _isDarkMode.value == themeSnapshotDark &&
                    _isHighContrast.value == themeSnapshotHC
                ) {
                    prefs.edit { putBoolean(KEY_PENDING_THEME_SYNC, false) }
                }
                lastCloudSyncMs = System.currentTimeMillis()
                _isRefreshStale.value = false
                loadLocalTodayState(uid, date, refreshFailed = false)
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Background cloud sync failed: ${e.message}")
                _isRefreshStale.value = true
                loadLocalTodayState(uid, date, refreshFailed = true)
            }
        }
    }

    private suspend fun loadLocalTodayState(uid: String, date: String, refreshFailed: Boolean = false) {
        val snapshot = withContext(Dispatchers.IO) {
            val u = authRepo.getUser(uid)
            val p = dietRepo.getProfile(uid)
            val containers = dietRepo.getCanonicalDayContainers(uid, date)
            val w = database.waterLogDao().getWaterLogsBetweenDates(uid, date, date)
            val a = database.activityLogDao().getActivityLogForDate(uid, date)
            val history = dietRepo.getTargetHistory(uid)
            LocalTodaySnapshot(u, p, containers, w, a, history)
        }
        val resolvedProfile = applyLoadedProfileTheme(snapshot.profile)
        _currentUser.value = snapshot.user
        _currentUserProfile.value = resolvedProfile
        _targetHistory.value = snapshot.targetHistory
        _canonicalDayContainers.value = snapshot.containers
        val flatMeals = snapshot.containers.flatMap { it.confirmedItems }
        _todayMealLogs.value = flatMeals
        _recentMeals.value = flatMeals
        _todayWaterLogs.value = snapshot.waterLogs
        _todayActivityLog.value = snapshot.activity

        val effectiveTargets = com.example.domain.TargetHistoryResolver.resolveForDate(
            dateString = date,
            history = snapshot.targetHistory,
            currentProfile = resolvedProfile
        )
        _dailyCanonicalSummary.value = com.example.domain.CanonicalNutritionAggregator.summarizeDay(
            dateString = date,
            containers = snapshot.containers,
            effectiveCalorieTarget = effectiveTargets.calorieTarget
        )
        _eatingInsightsReport.value = com.example.domain.EatingInsightsEngine.evaluate(
            dateString = date,
            containers = snapshot.containers,
            profile = resolvedProfile,
            effectiveTargets = effectiveTargets,
            totalWaterMl = snapshot.waterLogs.sumOf { it.amountMl },
            isStale = _isRefreshStale.value,
            refreshFailed = refreshFailed
        )
        _dataRevision.value += 1L

        loadWeeklyTrends()
        refreshMealAnalysis(_mealAnalysisRange.value)
    }

    private data class LocalTodaySnapshot(
        val user: UserEntity?,
        val profile: UserProfileEntity?,
        val containers: List<com.example.domain.CanonicalMealContainer>,
        val waterLogs: List<WaterLogEntity>,
        val activity: ActivityLogEntity?,
        val targetHistory: List<com.example.data.local.entity.TargetHistoryEntity>
    )

    fun handleChangePassword(oldPass: String, newPass: String, onResult: (Boolean, String) -> Unit) {
        val uid = _activeUserId.value ?: return onResult(false, "No active user.")
        viewModelScope.launch {
            val (success, msg) = authRepo.changePassword(uid, oldPass, newPass)
            onResult(success, msg)
        }
    }

    fun calculateDailyNutrition(meals: List<MealLogEntity>, profile: UserProfileEntity?): DailyNutritionSummary {
        var calSum = 0f
        var proSum = 0f
        var carbSum = 0f
        var fatSum = 0f
        var fibSum = 0f
        var hasUnknownNutrients = false

        for (m in meals) {
            if (m.calories != null) calSum += m.calories else hasUnknownNutrients = true
            if (m.protein != null) proSum += m.protein
            if (m.carbs != null) carbSum += m.carbs
            if (m.fat != null) fatSum += m.fat
            if (m.fiber != null) fibSum += m.fiber
        }

        val targetCal = profile?.targetCalories
        val hasValidTarget = targetCal != null && targetCal > 0
        val caloriesLeft = if (hasValidTarget) (targetCal - calSum.toInt()).coerceAtLeast(0) else null

        return DailyNutritionSummary(
            totalCalories = if (meals.isEmpty()) 0f else (if (hasUnknownNutrients && calSum == 0f) null else calSum),
            totalProtein = if (meals.isEmpty()) 0f else proSum,
            totalCarbs = if (meals.isEmpty()) 0f else carbSum,
            totalFat = if (meals.isEmpty()) 0f else fatSum,
            totalFiber = if (meals.isEmpty()) 0f else fibSum,
            hasValidTarget = hasValidTarget,
            targetCalories = targetCal,
            caloriesLeft = caloriesLeft
        )
    }

    // AUTH ACTIONS
    fun handleRegister(fullName: String, email: String, pass: String, confirm: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = authRepo.register(fullName, email, pass, confirm)) {
                is AuthResult.Success -> {
                    _activeUserId.value = res.user.id
                    _currentUser.value = res.user
                    val prof = dietRepo.getProfile(res.user.id)
                    _currentUserProfile.value = prof
                    _currentDestination.value = AppDestination.ONBOARDING
                    onResult(true, "Account created successfully!")
                }
                is AuthResult.Error -> {
                    onResult(false, res.message)
                }
            }
        }
    }

    fun handleLogin(email: String, pass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = authRepo.login(email, pass)) {
                is AuthResult.Success -> {
                    _activeUserId.value = res.user.id
                    _currentUser.value = res.user
                    val prof = applyLoadedProfileTheme(dietRepo.getProfile(res.user.id))
                    _currentUserProfile.value = prof
                    // Existing user logging in: navigate directly to Home without onboarding steps
                    _currentDestination.value = AppDestination.HOME
                    refreshTodayData()
                    onResult(true, "Welcome back, ${res.user.fullName}!")
                }
                is AuthResult.Error -> {
                    onResult(false, res.message)
                }
            }
        }
    }

    fun handleGoogleAuthSuccess(uid: String, email: String, name: String) {
        viewModelScope.launch {
            var user = database.userDao().getUserById(uid)
            val isNewRegistration = (user == null)
            val displayName = name.ifBlank {
                email.substringBefore("@").replace(".", " ").split(" ").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            }
            if (user == null) {
                val newUser = UserEntity(
                    id = uid,
                    email = email,
                    fullName = displayName,
                    passwordHash = "GOOGLE_AUTH"
                )
                database.userDao().insertUser(newUser)
                syncManager.syncUser(newUser)
                user = newUser
            } else if (user.fullName == "Mindful User" || user.fullName.isBlank()) {
                database.userDao().updateFullName(uid, displayName)
                user = user.copy(fullName = displayName)
                syncManager.syncUser(user)
            }
            _currentUser.value = user

            var prof = dietRepo.getProfile(uid)
            if (prof == null) {
                prof = UserProfileEntity(
                    userId = uid,
                    goals = "Balanced eating,Healthy eating habits",
                    dietaryPattern = "Vegetarian",
                    regionalPreferences = "North Indian,South Indian",
                    spiceLevel = "Medium",
                    confirmedEquipment = "Kadai,Tawa,Pressure Cooker",
                    confirmedPantry = "Atta,Rice,Moong Dal,Turmeric,Ghee,Salt",
                    dailyStepTarget = 8000,
                    dailyWaterTargetMl = 2500,
                    isOnboarded = false
                )
                dietRepo.updateProfile(prof)
            }
            authRepo.setActiveUserId(uid)
            _activeUserId.value = uid
            _currentUserProfile.value = applyLoadedProfileTheme(prof)
            // Only ask to complete all steps on new registration!
            if (isNewRegistration) {
                _currentDestination.value = AppDestination.ONBOARDING
            } else {
                _currentDestination.value = AppDestination.HOME
            }
            refreshTodayData()
            showMessage("Signed in as ${user?.fullName ?: displayName}")
        }
    }

    fun handleForgotPassword(email: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val (success, msg) = authRepo.requestPasswordReset(email)
            onResult(success, msg)
        }
    }

    fun handleLogout() {
        authRepo.logout()
        _activeUserId.value = null
        _currentUser.value = null
        _currentUserProfile.value = null
        prefs.edit { putBoolean(KEY_PENDING_THEME_SYNC, false) }
        _currentDestination.value = AppDestination.AUTH
        showMessage("Logged out successfully.")
    }

    fun updateUserName(newName: String) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            authRepo.updateFullName(uid, newName)
            val updated = authRepo.getUser(uid)
            _currentUser.value = updated
            showMessage("Name updated to $newName")
        }
    }

    fun handleDeleteAccount(onComplete: () -> Unit) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            authRepo.deleteAccount(uid)
            _activeUserId.value = null
            _currentUserProfile.value = null
            prefs.edit { putBoolean(KEY_PENDING_THEME_SYNC, false) }
            _currentDestination.value = AppDestination.AUTH
            showMessage("Account and all associated personal data have been completely deleted.")
            onComplete()
        }
    }

    // ONBOARDING & PROFILE UPDATES
    fun updateProfile(updated: UserProfileEntity, completeOnboarding: Boolean = false) {
        val previous = _currentUserProfile.value
        val nextRevision = (previous?.profileRevision ?: updated.profileRevision) + 1L
        val target = updated.copy(
            isOnboarded = if (completeOnboarding) true else updated.isOnboarded,
            profileRevision = nextRevision
        )
        // Apply immediately in memory & SharedPreferences so returning to Home never flickers or reverts
        _currentUserProfile.value = target
        _themeMode.value = target.themeMode
        _isDarkMode.value = target.darkModeTheme
        _isHighContrast.value = target.highContrastTheme
        prefs.edit {
            putString(KEY_THEME_MODE, target.themeMode)
            putBoolean(KEY_DARK_MODE, target.darkModeTheme)
            putBoolean(KEY_HIGH_CONTRAST, target.highContrastTheme)
            putBoolean(KEY_PENDING_THEME_SYNC, true)
        }
        lastCloudSyncMs = System.currentTimeMillis()

        val targetsChanged = previous == null ||
            previous.targetCalories != target.targetCalories ||
            previous.dailyWaterTargetMl != target.dailyWaterTargetMl ||
            previous.dailyStepTarget != target.dailyStepTarget

        val writeJob = viewModelScope.launch(Dispatchers.IO) {
            dietRepo.saveProfileLocal(target)
            // Preserve historical targets with effective dates; never rewrite historical meal/water/step records
            if (targetsChanged) {
                val effectiveDate = if (previous == null) "1970-01-01" else com.example.domain.LocalDateUtils.todayLocalDate()
                dietRepo.recordTargetHistorySnapshot(
                    userId = target.userId,
                    effectiveFromDate = effectiveDate,
                    targetCalories = target.targetCalories,
                    dailyWaterTargetMl = target.dailyWaterTargetMl,
                    dailyStepTarget = target.dailyStepTarget
                )
            }
        }
        localProfileWriteJob = writeJob

        viewModelScope.launch {
            writeJob.join()
            // Re-evaluate insights, trends, and food/recipe assessments against updated profile without modifying meals
            loadLocalTodayState(target.userId, _currentDate.value)
            if (completeOnboarding) {
                _currentDestination.value = AppDestination.HOME
                showMessage("Onboarding complete! Welcome to Ahar Kosh.")
            }
            val synced = withContext(Dispatchers.IO) {
                dietRepo.syncProfileToCloud(target)
            }
            if (synced &&
                _isDarkMode.value == target.darkModeTheme &&
                _isHighContrast.value == target.highContrastTheme
            ) {
                prefs.edit { putBoolean(KEY_PENDING_THEME_SYNC, false) }
            }
        }
    }

    // MEAL LOGGING & AI NUTRITION CALCULATION
    suspend fun estimateCustomMealNutrition(mealName: String): com.example.domain.ai.AiMealNutritionEstimate {
        return aiOrchestrator.estimateMealNutrition(mealName, allFoods.value)
    }

    fun logMealItem(
        food: FoodEntity?,
        customName: String,
        portionQuantity: Float,
        portionUnit: String,
        mealType: String,
        customCalories: Float?,
        customProtein: Float?,
        customCarbs: Float?,
        customFat: Float?,
        customFiber: Float?,
        targetDate: String = quickLogTargetDate.value.ifBlank { _currentDate.value },
        nutritionSource: String = food?.dataSource ?: "AI / User Estimate",
        servingBasis: String = if (food != null) "per 100g scaled" else "per serving",
        clientMutationId: String = UUID.randomUUID().toString(),
        expectedRevision: Long? = null,
        onFailure: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        val uid = _activeUserId.value ?: return onFailure("Please sign in first.")
        if (_isMealWriteInFlight.value) return

        viewModelScope.launch {
            val foodName = food?.name ?: customName.trim()
            if (foodName.isEmpty()) {
                val msg = "Please enter a valid food name."
                showMessage(msg)
                onFailure(msg)
                return@launch
            }
            if (portionQuantity <= 0f || portionQuantity.isNaN() || portionQuantity.isInfinite()) {
                val msg = "Quantity must be greater than 0."
                showMessage(msg)
                onFailure(msg)
                return@launch
            }

            _isMealWriteInFlight.value = true
            try {
                val nutrition = if (food != null) {
                    NutritionCalculator.calculateNutrition(food, portionQuantity, portionUnit)
                } else if (customCalories != null || customProtein != null || customCarbs != null || customFat != null) {
                    com.example.domain.CalculatedNutrition(
                        calculatedGrams = NutritionCalculator.calculateGrams(null, portionQuantity, portionUnit),
                        calories = customCalories,
                        protein = customProtein,
                        carbs = customCarbs,
                        fat = customFat,
                        fiber = customFiber
                    )
                } else {
                    val aiEst = aiOrchestrator.estimateMealNutrition(foodName, allFoods.value)
                    NutritionCalculator.calculateFromEstimate(aiEst, portionQuantity, portionUnit)
                }

                val category = com.example.domain.MealCategory.normalize(mealType)
                val result = withContext(Dispatchers.IO) {
                    dietRepo.addItemToCanonicalMeal(
                        com.example.domain.AddMealItemRequest(
                            userId = uid,
                            dateString = targetDate,
                            category = category,
                            foodName = foodName,
                            portionQuantity = portionQuantity,
                            portionUnit = portionUnit,
                            calculatedGrams = nutrition.calculatedGrams,
                            calories = nutrition.calories,
                            protein = nutrition.protein,
                            carbs = nutrition.carbs,
                            fat = nutrition.fat,
                            fiber = nutrition.fiber,
                            nutritionSource = nutritionSource,
                            servingBasis = servingBasis,
                            isNutritionPartial = nutrition.calories == null || nutrition.protein == null || nutrition.carbs == null || nutrition.fat == null,
                            clientMutationId = clientMutationId,
                            expectedRevision = expectedRevision
                        )
                    )
                }

                when (result) {
                    is com.example.domain.MealMutationResult.Success -> {
                        if (!result.wasIdempotentReplay) {
                            showMessage("Saved $foodName in ${category.storageName} ($targetDate).")
                        }
                        loadLocalTodayState(uid, _currentDate.value)
                        onSuccess()
                    }
                    is com.example.domain.MealMutationResult.StaleRevision -> {
                        val msg = "This meal was updated elsewhere. Refreshing latest version..."
                        showMessage(msg)
                        loadLocalTodayState(uid, _currentDate.value)
                        onFailure(msg)
                    }
                    is com.example.domain.MealMutationResult.ValidationError -> {
                        showMessage(result.message)
                        onFailure(result.message)
                    }
                    is com.example.domain.MealMutationResult.Error -> {
                        showMessage(result.message)
                        onFailure(result.message)
                    }
                }
            } finally {
                _isMealWriteInFlight.value = false
            }
        }
    }

    fun editMealItem(
        item: MealLogEntity,
        newName: String,
        newQuantity: Float,
        newUnit: String,
        newCalories: Float?,
        newProtein: Float?,
        newCarbs: Float?,
        newFat: Float?,
        newFiber: Float?,
        newGrams: Float,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val uid = _activeUserId.value ?: return onResult(false, "Please sign in first.")
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                dietRepo.editItemInCanonicalMeal(
                    com.example.domain.EditMealItemRequest(
                        userId = uid,
                        itemId = item.id,
                        foodName = newName.trim(),
                        portionQuantity = newQuantity,
                        portionUnit = newUnit,
                        calculatedGrams = newGrams,
                        calories = newCalories,
                        protein = newProtein,
                        carbs = newCarbs,
                        fat = newFat,
                        fiber = newFiber,
                        nutritionSource = item.nutritionSource,
                        servingBasis = item.servingBasis,
                        isNutritionPartial = newCalories == null || newProtein == null || newCarbs == null || newFat == null,
                        consumedAt = item.consumedAt
                    )
                )
            }
            when (res) {
                is com.example.domain.MealMutationResult.Success -> {
                    showMessage("Updated ${newName.trim()}.")
                    loadLocalTodayState(uid, _currentDate.value)
                    onResult(true, null)
                }
                is com.example.domain.MealMutationResult.ValidationError -> {
                    showMessage(res.message)
                    onResult(false, res.message)
                }
                is com.example.domain.MealMutationResult.StaleRevision -> {
                    val msg = "Meal changed concurrently; refreshed."
                    showMessage(msg)
                    loadLocalTodayState(uid, _currentDate.value)
                    onResult(false, msg)
                }
                is com.example.domain.MealMutationResult.Error -> {
                    showMessage(res.message)
                    onResult(false, res.message)
                }
            }
        }
    }

    fun deleteMealLog(mealId: String) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dietRepo.removeItemFromCanonicalMeal(uid, mealId)
            }
            showMessage("Meal item removed.")
            loadLocalTodayState(uid, _currentDate.value)
        }
    }

    fun deleteMealContainer(dateString: String, category: com.example.domain.MealCategory) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dietRepo.deleteMealContainer(uid, dateString, category)
            }
            showMessage("Removed ${category.storageName} record for $dateString.")
            loadLocalTodayState(uid, _currentDate.value)
        }
    }

    fun moveMealContainer(
        sourceDate: String,
        sourceCategory: com.example.domain.MealCategory,
        targetDate: String,
        targetCategory: com.example.domain.MealCategory,
        strategy: com.example.domain.MoveConflictStrategy = com.example.domain.MoveConflictStrategy.ABORT_IF_OCCUPIED,
        onResult: (com.example.domain.MoveContainerResult) -> Unit
    ) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                dietRepo.moveMealContainer(
                    userId = uid,
                    sourceDate = sourceDate,
                    sourceCategory = sourceCategory,
                    targetDate = targetDate,
                    targetCategory = targetCategory,
                    strategy = strategy
                )
            }
            if (res is com.example.domain.MoveContainerResult.Moved) {
                showMessage("Moved ${sourceCategory.storageName} to ${targetCategory.storageName} ($targetDate).")
                loadLocalTodayState(uid, _currentDate.value)
            } else if (res is com.example.domain.MoveContainerResult.Error) {
                showMessage(res.message)
            }
            onResult(res)
        }
    }

    // WATER TRACKING (prevents repeated pending writes on rapid taps)
    fun quickAddWater(amountMl: Int, targetDate: String = _currentDate.value) {
        val uid = _activeUserId.value ?: return
        if (_isWaterWriteInFlight.value) return
        val mutationId = UUID.randomUUID().toString()
        _isWaterWriteInFlight.value = true
        viewModelScope.launch {
            try {
                val log = WaterLogEntity(
                    id = mutationId,
                    userId = uid,
                    dateString = targetDate,
                    amountMl = amountMl
                )
                val inserted = withContext(Dispatchers.IO) {
                    dietRepo.logWater(log, mutationId)
                }
                if (inserted) {
                    showMessage("Added +${amountMl} ml water.")
                    loadLocalTodayState(uid, _currentDate.value)
                }
            } finally {
                _isWaterWriteInFlight.value = false
            }
        }
    }

    fun deleteWaterLog(id: String) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dietRepo.deleteWaterLog(id, uid)
            }
            showMessage("Water entry removed.")
            loadLocalTodayState(uid, _currentDate.value)
        }
    }

    // STEP TRACKING (explicit replace-total vs add-amount semantics)
    fun updateSteps(
        steps: Int,
        mode: com.example.domain.StepUpdateMode = com.example.domain.StepUpdateMode.REPLACE_TOTAL,
        targetDate: String = _currentDate.value
    ) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            val savedTotal = withContext(Dispatchers.IO) {
                dietRepo.logSteps(uid, targetDate, steps.coerceAtLeast(0), mode)
            }
            val msg = if (mode == com.example.domain.StepUpdateMode.ADD_DELTA) {
                "Added $steps steps (total: $savedTotal)."
            } else {
                "Updated step count to $savedTotal."
            }
            showMessage(msg)
            loadLocalTodayState(uid, _currentDate.value)
        }
    }

    // WEEKLY TRENDS (canonical 7-day summary with effective target history & actual local dates)
    private suspend fun loadWeeklyTrends() {
        val uid = _activeUserId.value ?: return
        val today = com.example.domain.LocalDateUtils.todayLocalDate()
        val dates = com.example.domain.LocalDateUtils.lastNDaysLocalDates(7, today)
        val startDate = dates.first()
        val endDate = dates.last()
        val profile = _currentUserProfile.value
        val lang = _currentLanguage.value

        val summary = withContext(Dispatchers.IO) {
            val meals = database.mealLogDao().getMealLogsBetweenDates(uid, startDate, endDate)
            val water = database.waterLogDao().getWaterLogsBetweenDates(uid, startDate, endDate)
            val activity = database.activityLogDao().getActivityLogsBetweenDates(uid, startDate, endDate)
            val history = dietRepo.getTargetHistory(uid)
            com.example.domain.MealTrendAnalyzer.buildSevenDaySummary(
                dates = dates,
                todayDate = today,
                mealLogs = meals,
                waterLogs = water,
                activityLogs = activity,
                targetHistory = history,
                profile = profile,
                language = lang,
                isStale = _isRefreshStale.value
            )
        }

        _sevenDaySummary.value = summary
        _weeklyTrends.value = summary.days.map { pt ->
            DayTrend(
                dayLabel = pt.shortDateLabel,
                dateString = pt.dateString,
                calories = pt.calories ?: 0f,
                waterMl = pt.waterMl,
                steps = pt.steps
            )
        }
    }

    fun refreshMealAnalysis(range: com.example.domain.MealAnalysisRange) {
        _mealAnalysisRange.value = range
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            val today = com.example.domain.LocalDateUtils.todayLocalDate()
            val dates = when (range) {
                com.example.domain.MealAnalysisRange.TODAY -> listOf(_currentDate.value)
                com.example.domain.MealAnalysisRange.LAST_7_DAYS -> com.example.domain.LocalDateUtils.lastNDaysLocalDates(7, today)
            }
            val startDate = dates.first()
            val endDate = dates.last()
            val profile = _currentUserProfile.value

            val report = withContext(Dispatchers.IO) {
                val meals = database.mealLogDao().getMealLogsBetweenDates(uid, startDate, endDate)
                val water = database.waterLogDao().getWaterLogsBetweenDates(uid, startDate, endDate)
                val history = dietRepo.getTargetHistory(uid)
                com.example.domain.MealTrendAnalyzer.analyzeConfirmedMeals(
                    range = range,
                    dates = dates,
                    mealLogs = meals,
                    waterLogs = water,
                    targetHistory = history,
                    profile = profile
                )
            }
            _mealAnalysisReport.value = report
        }
    }

    // RECIPE & FOOD FIT HELPERS
    fun openRecipeDetail(recipe: RecipeEntity) {
        val profile = _currentUserProfile.value
        val evaluation = RecipeRecommendationEngine.evaluateRecipe(recipe, profile)
        selectedRecipeForDetail.value = evaluation
    }

    fun assessFoodFit(food: FoodEntity) {
        val profile = _currentUserProfile.value
        val assessment = FoodFitEngine.assessFood(food, profile)
        selectedFoodForFitAssessment.value = Pair(food, assessment)
    }

    // AI ORCHESTRATION LAYER (Firebase AI Logic + Direct Gemini API Fallback + Deterministic Rule Engine)
    val aiOrchestrator = AiOrchestrator(context = application)

    fun saveGeminiApiKey(key: String) {
        com.example.domain.ai.GeminiApiKeyManager.saveUserApiKey(getApplication(), key)
        _snackbarMessage.value = "Gemini API key saved successfully"
    }

    fun clearGeminiApiKey() {
        com.example.domain.ai.GeminiApiKeyManager.clearUserApiKey(getApplication())
        _snackbarMessage.value = "Gemini API key cleared"
    }

    fun isGeminiApiKeyConfigured(): Boolean {
        return com.example.domain.ai.GeminiApiKeyManager.hasValidKey(getApplication())
    }

    fun getGeminiApiKeyDisplay(): String {
        val key = com.example.domain.ai.GeminiApiKeyManager.getEffectiveApiKey(getApplication())
        return if (key.length > 8) {
            "${key.take(4)}••••••••${key.takeLast(4)}"
        } else if (key.isNotBlank()) {
            "••••••••"
        } else {
            ""
        }
    }

    private val _foodFitAssessmentState = MutableStateFlow<AiFoodFitUiState>(AiFoodFitUiState.Idle)
    val foodFitAssessmentState: StateFlow<AiFoodFitUiState> = _foodFitAssessmentState.asStateFlow()

    private val _recipeGenerationState = MutableStateFlow<AiRecipeUiState>(AiRecipeUiState.Idle)
    val recipeGenerationState: StateFlow<AiRecipeUiState> = _recipeGenerationState.asStateFlow()

    fun assessAiFoodFit(query: String, mealContext: String? = null) {
        if (query.isBlank()) {
            _foodFitAssessmentState.value = AiFoodFitUiState.Error("Please enter a meal name, craving, or food item.")
            return
        }
        viewModelScope.launch {
            _foodFitAssessmentState.value = AiFoodFitUiState.Loading
            val profile = _currentUserProfile.value
            val result = aiOrchestrator.assessFoodFit(query.trim(), profile, mealContext)
            result.fold(
                onSuccess = { (assessment, proposal) ->
                    _foodFitAssessmentState.value = AiFoodFitUiState.Success(assessment, proposal)
                },
                onFailure = { error ->
                    _foodFitAssessmentState.value = AiFoodFitUiState.Error(
                        error.localizedMessage ?: "AI assessment failed. Please try again."
                    )
                }
            )
        }
    }

    private var recipeRefreshCounter = 0

    fun generateAiPersonalizedRecipes(
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium",
        isRefresh: Boolean = false
    ) {
        viewModelScope.launch {
            val previousRecipes = (_recipeGenerationState.value as? AiRecipeUiState.Success)
                ?.recipes
                ?.map { it.name }
                ?.toSet()
                .orEmpty()
            val excludeNames = if (isRefresh) previousRecipes else emptySet()
            val seed = if (isRefresh) {
                recipeRefreshCounter += 1
                recipeRefreshCounter
            } else {
                0
            }

            _recipeGenerationState.value = AiRecipeUiState.Loading
            val profile = _currentUserProfile.value
            val result = aiOrchestrator.generatePersonalizedRecipes(
                profile = profile,
                mealType = mealType,
                maxTimeMinutes = maxTimeMinutes,
                spiceLevel = spiceLevel,
                excludeRecipeNames = excludeNames,
                variationSeed = seed,
                desiredCount = 4
            )
            result.fold(
                onSuccess = { recipes ->
                    if (recipes.isEmpty()) {
                        _recipeGenerationState.value = AiRecipeUiState.Error("No matching recipes feasible with current pantry and safety constraints.")
                    } else {
                        _recipeGenerationState.value = AiRecipeUiState.Success(recipes)
                    }
                },
                onFailure = { error ->
                    _recipeGenerationState.value = AiRecipeUiState.Error(
                        error.localizedMessage ?: "Recipe generation failed. Please try again."
                    )
                }
            )
        }
    }

    fun swapSingleAiRecipe(
        recipeToReplace: ValidatedRecipe,
        mealType: String = "Lunch",
        maxTimeMinutes: Int = 30,
        spiceLevel: String = "Medium"
    ) {
        val currentState = _recipeGenerationState.value as? AiRecipeUiState.Success ?: return
        val currentRecipes = currentState.recipes
        val targetIndex = currentRecipes.indexOfFirst { it.recipeId == recipeToReplace.recipeId }
        if (targetIndex == -1) return

        recipeRefreshCounter += 1
        val currentNames = currentRecipes.map { it.name }.toSet()
        val replacement = aiOrchestrator.pickReplacementRecipe(
            profile = _currentUserProfile.value,
            mealType = mealType,
            maxTimeMinutes = maxTimeMinutes,
            spiceLevel = spiceLevel,
            excludeRecipeNames = currentNames,
            variationSeed = recipeRefreshCounter
        )

        if (replacement != null && replacement.name != recipeToReplace.name) {
            val updated = currentRecipes.toMutableList()
            updated[targetIndex] = replacement
            _recipeGenerationState.value = AiRecipeUiState.Success(updated)
        } else {
            // If local pool is exhausted, refresh the full set via AI
            generateAiPersonalizedRecipes(
                mealType = mealType,
                maxTimeMinutes = maxTimeMinutes,
                spiceLevel = spiceLevel,
                isRefresh = true
            )
        }
    }

    fun resetAiStates() {
        _foodFitAssessmentState.value = AiFoodFitUiState.Idle
        _recipeGenerationState.value = AiRecipeUiState.Idle
    }

    /**
     * Prefills the canonical meal editor with this recipe for explicit user review & confirmation.
     * Viewing or selecting "Add to Meal" NEVER silently logs consumption without confirmation.
     */
    fun logAiRecipeToMeals(recipe: ValidatedRecipe, mealType: String) {
        val category = com.example.domain.MealCategory.normalize(mealType)
        openCanonicalMealEditor(
            category = category,
            dateString = _currentDate.value,
            prefill = MealEditorPrefill(
                food = null,
                customName = recipe.name,
                portionQuantity = 1f,
                portionUnit = "Serving",
                calories = recipe.caloriesPerServing,
                protein = recipe.proteinPerServing,
                carbs = recipe.carbsPerServing,
                fat = recipe.fatPerServing,
                fiber = recipe.fiberPerServing,
                nutritionSource = "Nutri Guide Recipe",
                servingBasis = "per serving"
            )
        )
    }

    // Conversational Food Guidance (Ask Mindful)
    private val _chatUiState = MutableStateFlow(AiChatUiState())
    val chatUiState: StateFlow<AiChatUiState> = _chatUiState.asStateFlow()

    fun setGuideDiaryContextEnabled(enabled: Boolean) {
        guideDiaryContextEnabled.value = enabled
    }

    fun sendConversationalQuery(query: String, includeDiaryContext: Boolean = guideDiaryContextEnabled.value) {
        if (query.isBlank()) return
        val trimmed = query.trim()
        val currentMessages = _chatUiState.value.messages.toMutableList()
        val userMsg = ChatMessage(isFromUser = true, text = trimmed)
        currentMessages.add(userMsg)
        _chatUiState.value = _chatUiState.value.copy(
            messages = currentMessages,
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            val profile = _currentUserProfile.value
            val langCode = _currentLanguage.value.code
            val effectivePrompt = if (includeDiaryContext) {
                val summary = _dailyCanonicalSummary.value
                val itemsText = summary.containers.flatMap { c ->
                    c.confirmedItems.map { "${c.category.storageName}: ${it.foodName} (${it.portionQuantity} ${it.portionUnit}, ${it.calories?.toInt()?.toString() ?: "unknown"} kcal)" }
                }
                val diarySnippet = if (itemsText.isEmpty()) {
                    "Confirmed diary (${summary.dateString}): no meals logged yet."
                } else {
                    "Confirmed diary (${summary.dateString}): ${itemsText.joinToString("; ")}. " +
                        (if (summary.hasPartialNutrients) "Note: some nutrient values are unknown/partial." else "")
                }
                "$trimmed\n\n[User-approved diary context — $diarySnippet]"
            } else {
                trimmed
            }

            val priorHistory = currentMessages.dropLast(1)
            val result = aiOrchestrator.sendConversationalQuery(
                history = priorHistory,
                query = effectivePrompt,
                profile = profile,
                languageCode = langCode
            )
            result.fold(
                onSuccess = { chefReply ->
                    val disclosurePrefix = if (includeDiaryContext) {
                        if (_currentLanguage.value == AppLanguage.HINDI) {
                            "[स्रोत: आपकी पुष्ट डायरी (${_currentDate.value}) — सामान्य जानकारी, चिकित्सीय सलाह नहीं]\n"
                        } else {
                            "[Source: Your confirmed diary (${_currentDate.value}) — general guidance only, not medical advice]\n"
                        }
                    } else ""
                    val updatedMessages = _chatUiState.value.messages.toMutableList()
                    updatedMessages.add(ChatMessage(isFromUser = false, text = disclosurePrefix + chefReply))
                    _chatUiState.value = _chatUiState.value.copy(
                        messages = updatedMessages,
                        isLoading = false
                    )
                },
                onFailure = { error ->
                    _chatUiState.value = _chatUiState.value.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Failed to get guidance. Please try again."
                    )
                }
            )
        }
    }

    fun clearChatSession() {
        _chatUiState.value = AiChatUiState()
    }

    // OMNI VOICE ASSISTANT FOR MINDFUL DIET & RECIPE DETAILS
    val voiceAssistantManager = com.example.domain.ai.VoiceAssistantManager(application)

    private val _omniVoiceState = MutableStateFlow(OmniVoiceUiState())
    val omniVoiceState: StateFlow<OmniVoiceUiState> = _omniVoiceState.asStateFlow()

    fun ensureInitialPersonalizedRecipes() {
        if (_recipeGenerationState.value is AiRecipeUiState.Idle) {
            val profile = _currentUserProfile.value
            val initialRecipes = aiOrchestrator.buildDeterministicPersonalizedRecipes(
                profile = profile,
                mealType = "Lunch",
                maxTimeMinutes = 30,
                spiceLevel = profile?.spiceLevel ?: "Medium"
            )
            if (initialRecipes.isNotEmpty()) {
                _recipeGenerationState.value = AiRecipeUiState.Success(initialRecipes)
            }
        }
    }

    fun openGeneralOmniVoice(startListeningImmediately: Boolean = false) {
        val existingRecipe = _omniVoiceState.value.activeRecipe
            ?: (_recipeGenerationState.value as? AiRecipeUiState.Success)?.recipes?.firstOrNull()
            ?: aiOrchestrator.buildDeterministicPersonalizedRecipes(
                profile = _currentUserProfile.value
            ).firstOrNull()
            ?: return

        openOmniVoiceForRecipe(existingRecipe, speakGreeting = false, isGeneralMode = true)
        if (startListeningImmediately) {
            startOmniVoiceListening()
        }
    }

    fun openOmniVoiceForRecipeEntity(recipeEntity: RecipeEntity) {
        val profile = _currentUserProfile.value
        val validated = AiOrchestrator.convertRecipeEntityToValidatedRecipe(recipeEntity, profile)
        openOmniVoiceForRecipe(validated, speakGreeting = false, isGeneralMode = false)
    }

    fun openOmniVoiceForRecipe(
        recipe: ValidatedRecipe,
        speakGreeting: Boolean = false,
        isGeneralMode: Boolean = false
    ) {
        val lang = _currentLanguage.value
        val strings = if (lang == AppLanguage.HINDI) com.example.ui.i18n.HindiStrings else com.example.ui.i18n.EnglishStrings
        val greeting = strings.omniVoiceWelcomeFmt
        voiceAssistantManager.stopListening()
        voiceAssistantManager.stopSpeaking()
        voiceAssistantManager.clearError()
        _omniVoiceState.value = OmniVoiceUiState(
            activeRecipe = recipe,
            isGeneralMode = isGeneralMode,
            messages = listOf(ChatMessage(isFromUser = false, text = greeting)),
            isThinking = false,
            lastSpokenResponse = greeting,
            errorMessage = null
        )
        if (speakGreeting) {
            voiceAssistantManager.speak(greeting, lang.code, viewModelScope)
        }
    }

    fun sendOmniVoiceRecipeQuery(query: String, autoSpeak: Boolean = true) {
        val trimmed = query.trim()
        val currentState = _omniVoiceState.value
        val recipe = currentState.activeRecipe
        if (trimmed.isBlank() || currentState.isThinking) return
        if (!currentState.isGeneralMode && recipe == null) return

        voiceAssistantManager.stopListening()
        voiceAssistantManager.stopSpeaking()
        voiceAssistantManager.clearError()

        val priorHistory = currentState.messages
        val updatedMessages = priorHistory.toMutableList().apply {
            add(ChatMessage(isFromUser = true, text = trimmed))
        }
        _omniVoiceState.value = currentState.copy(
            messages = updatedMessages,
            isThinking = true,
            errorMessage = null
        )

        viewModelScope.launch {
            val profile = _currentUserProfile.value
            val langCode = _currentLanguage.value.code
            val result = if (currentState.isGeneralMode || recipe == null) {
                aiOrchestrator.voiceChatGeneral(
                    history = priorHistory,
                    query = trimmed,
                    profile = profile,
                    languageCode = langCode
                )
            } else {
                aiOrchestrator.voiceChatWithChef(
                    recipe = recipe,
                    history = priorHistory,
                    query = trimmed,
                    profile = profile,
                    languageCode = langCode
                )
            }
            result.fold(
                onSuccess = { chefReply ->
                    val afterReply = _omniVoiceState.value.messages.toMutableList().apply {
                        add(ChatMessage(isFromUser = false, text = chefReply))
                    }
                    _omniVoiceState.value = _omniVoiceState.value.copy(
                        messages = afterReply,
                        isThinking = false,
                        lastSpokenResponse = chefReply,
                        errorMessage = null
                    )
                    if (autoSpeak) {
                        voiceAssistantManager.speak(chefReply, langCode, viewModelScope)
                    }
                },
                onFailure = { err ->
                    _omniVoiceState.value = _omniVoiceState.value.copy(
                        isThinking = false,
                        errorMessage = err.localizedMessage ?: "Failed to connect to Mindful Voice AI."
                    )
                }
            )
        }
    }

    // Pending captured voice transcript requiring explicit user review & confirmation before sending
    private val _pendingVoiceTranscript = MutableStateFlow<String?>(null)
    val pendingVoiceTranscript: StateFlow<String?> = _pendingVoiceTranscript.asStateFlow()

    fun startOmniVoiceListening(
        activityContext: android.content.Context? = null,
        onLaunchSystemRecognizer: ((android.content.Intent) -> Boolean)? = null
    ) {
        val lang = _currentLanguage.value
        _pendingVoiceTranscript.value = null
        voiceAssistantManager.clearError()
        _omniVoiceState.value = _omniVoiceState.value.copy(errorMessage = null)
        voiceAssistantManager.startOmniVoiceCapture(
            languageCode = lang.code,
            scope = viewModelScope,
            activityContext = activityContext,
            onLaunchSystemRecognizer = onLaunchSystemRecognizer
        ) { transcript ->
            onSystemVoiceTranscriptReceived(transcript)
        }
    }

    fun onSystemVoiceTranscriptReceived(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isNotBlank()) {
            voiceAssistantManager.clearError()
            _omniVoiceState.value = _omniVoiceState.value.copy(errorMessage = null)
            _pendingVoiceTranscript.value = cleaned
        }
    }

    fun onSystemVoiceCaptureFailed() {
        val msg = if (_currentLanguage.value == AppLanguage.HINDI) {
            "आवाज़ स्पष्ट सुनाई नहीं दी। कृपया माइक दबाकर स्पष्ट बोलें या नीचे अपना प्रश्न टाइप करें।"
        } else {
            "Could not hear or interpret speech clearly. Please tap the mic and speak clearly, or type your question below."
        }
        _omniVoiceState.value = _omniVoiceState.value.copy(errorMessage = msg)
    }

    fun updatePendingVoiceTranscript(edited: String) {
        _pendingVoiceTranscript.value = edited
    }

    fun confirmAndSendPendingVoiceTranscript(autoSpeak: Boolean = true) {
        val text = _pendingVoiceTranscript.value?.trim().orEmpty()
        _pendingVoiceTranscript.value = null
        if (text.isNotBlank()) {
            sendOmniVoiceRecipeQuery(text, autoSpeak = autoSpeak)
        }
    }

    fun discardPendingVoiceTranscript() {
        _pendingVoiceTranscript.value = null
    }

    fun stopOmniVoiceListening() {
        voiceAssistantManager.stopListening()
    }

    fun speakOmniVoiceText(text: String) {
        val langCode = _currentLanguage.value.code
        voiceAssistantManager.speak(text, langCode, viewModelScope)
    }

    fun stopOmniVoiceSpeaking() {
        voiceAssistantManager.stopSpeaking()
    }

    fun closeOmniVoice() {
        voiceAssistantManager.stopListening()
        voiceAssistantManager.stopSpeaking()
        voiceAssistantManager.clearError()
        _omniVoiceState.value = OmniVoiceUiState()
    }

    fun getEffectiveOmniVoiceApiKey(): String {
        return com.example.domain.ai.OmniVoiceApiKeyManager.getEffectiveApiKey(getApplication())
    }

    fun getOmniVoiceKeyDisplay(): String {
        return com.example.domain.ai.OmniVoiceApiKeyManager.getDisplayMaskedKey(getApplication())
    }

    fun saveOmniVoiceApiKey(key: String) {
        com.example.domain.ai.OmniVoiceApiKeyManager.saveApiKey(getApplication(), key)
        val msg = if (_currentLanguage.value == AppLanguage.HINDI) {
            "माइंडफुल वॉइस एआई कुंजी सफलतापूर्वक सहेजी गई"
        } else {
            "Mindful Voice AI key saved successfully"
        }
        _snackbarMessage.value = msg
    }

    fun clearOmniVoiceApiKey() {
        com.example.domain.ai.OmniVoiceApiKeyManager.clearApiKey(getApplication())
        val msg = if (_currentLanguage.value == AppLanguage.HINDI) {
            "माइंडफुल वॉइस एआई कुंजी हटाई गई"
        } else {
            "Mindful Voice AI key cleared"
        }
        _snackbarMessage.value = msg
    }

    override fun onCleared() {
        super.onCleared()
        voiceAssistantManager.shutdown()
    }

    fun submitFeedback(
        category: String,
        rating: Int,
        title: String,
        comment: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val user = _currentUser.value
        val userId = user?.id ?: _activeUserId.value ?: "guest_user"
        val userName = user?.fullName?.takeIf { it.isNotBlank() } ?: "Mindful Member"
        val userEmail = user?.email ?: ""

        val feedback = FeedbackEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            userName = userName,
            userEmail = userEmail,
            category = category,
            rating = rating.coerceIn(1, 5),
            title = title.trim(),
            comment = comment.trim(),
            timestamp = System.currentTimeMillis(),
            status = "Under Review"
        )

        viewModelScope.launch {
            try {
                feedbackRepo.submitFeedback(feedback)
                _snackbarMessage.value = "Thank you! Your feedback helps Ahar Kosh improve."
                onComplete(true)
            } catch (_: Exception) {
                _snackbarMessage.value = "Feedback saved locally."
                onComplete(true)
            }
        }
    }

    fun refreshFeedbacks() {
        viewModelScope.launch {
            try {
                feedbackRepo.refreshFeedbacksFromCloud()
            } catch (_: Exception) {}
        }
    }

    private fun getTodayDateString(): String {
        return com.example.domain.LocalDateUtils.todayLocalDate()
    }

    companion object {
        private const val KEY_DARK_MODE = "dark_mode_theme"
        private const val KEY_HIGH_CONTRAST = "high_contrast_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PENDING_THEME_SYNC = "pending_theme_sync"
    }
}
