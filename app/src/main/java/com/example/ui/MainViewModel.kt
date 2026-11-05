package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreloadedData
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.MindfulDietRepository
import com.example.domain.FoodFitAssessment
import com.example.domain.FoodFitEngine
import com.example.domain.NutritionCalculator
import com.example.domain.RecipeEvaluation
import com.example.domain.RecipeRecommendationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppDestination {
    AUTH,
    ONBOARDING,
    HOME,
    MEALS,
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
    val authRepo = AuthRepository(database, application)
    val dietRepo = MindfulDietRepository(database, com.example.data.cloud.FirestoreSyncManager(application))

    private val _currentDestination = MutableStateFlow(AppDestination.AUTH)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _activeUserId = MutableStateFlow<String?>(authRepo.getActiveUserId())
    val activeUserId: StateFlow<String?> = _activeUserId.asStateFlow()

    private val _currentUserProfile = MutableStateFlow<UserProfileEntity?>(null)
    val currentUserProfile: StateFlow<UserProfileEntity?> = _currentUserProfile.asStateFlow()

    private val _currentDate = MutableStateFlow(getTodayDateString())
    val currentDate: StateFlow<String> = _currentDate.asStateFlow()

    // Logs for today
    private val _todayMealLogs = MutableStateFlow<List<MealLogEntity>>(emptyList())
    val todayMealLogs: StateFlow<List<MealLogEntity>> = _todayMealLogs.asStateFlow()

    val allFoods: StateFlow<List<FoodEntity>> = dietRepo.getAllFoodsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreloadedData.foods)

    val allRecipes: StateFlow<List<RecipeEntity>> = dietRepo.getAllRecipesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PreloadedData.recipes)

    private val _recentMeals = MutableStateFlow<List<MealLogEntity>>(emptyList())
    val recentMeals: StateFlow<List<MealLogEntity>> = _recentMeals.asStateFlow()

    // Water & Activity for today
    private val _todayWaterLogs = MutableStateFlow<List<WaterLogEntity>>(emptyList())
    val todayWaterLogs: StateFlow<List<WaterLogEntity>> = _todayWaterLogs.asStateFlow()

    private val _todayActivityLog = MutableStateFlow<ActivityLogEntity?>(null)
    val todayActivityLog: StateFlow<ActivityLogEntity?> = _todayActivityLog.asStateFlow()

    // Feedback messages
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Weekly Trends
    private val _weeklyTrends = MutableStateFlow<List<DayTrend>>(emptyList())
    val weeklyTrends: StateFlow<List<DayTrend>> = _weeklyTrends.asStateFlow()

    // Quick Log State
    val showQuickLogDialog = MutableStateFlow(false)
    val quickLogPreselectedMealType = MutableStateFlow("Lunch")

    // Recipe & Food-Fit Selection State
    val selectedRecipeForDetail = MutableStateFlow<RecipeEvaluation?>(null)
    val selectedFoodForFitAssessment = MutableStateFlow<Pair<FoodEntity, FoodFitAssessment>?>(null)

    init {
        // Pre-seed data check
        viewModelScope.launch {
            if (database.foodDao().getCount() == 0) {
                database.foodDao().insertAllFoods(PreloadedData.foods)
            }
            if (database.recipeDao().getCount() == 0) {
                database.recipeDao().insertAllRecipes(PreloadedData.recipes)
            }
            checkExistingSession()
        }
    }

    private suspend fun checkExistingSession() {
        val uid = authRepo.getActiveUserId()
        if (uid != null) {
            val profile = dietRepo.getProfile(uid)
            if (profile != null) {
                _activeUserId.value = uid
                _currentUserProfile.value = profile
                if (profile.isOnboarded) {
                    _currentDestination.value = AppDestination.HOME
                } else {
                    _currentDestination.value = AppDestination.ONBOARDING
                }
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

    fun refreshTodayData() {
        val uid = _activeUserId.value ?: return
        val date = _currentDate.value
        viewModelScope.launch {
            val profile = dietRepo.getProfile(uid)
            _currentUserProfile.value = profile

            val meals = database.mealLogDao().getMealLogsForDate(uid, date)
            _todayMealLogs.value = meals

            val recents = database.mealLogDao().getMealLogsForDate(uid, date)
            _recentMeals.value = recents

            val waterLogs = database.waterLogDao().getWaterLogsBetweenDates(uid, date, date)
            _todayWaterLogs.value = waterLogs

            val activity = database.activityLogDao().getActivityLogForDate(uid, date)
            _todayActivityLog.value = activity

            loadWeeklyTrends()
        }
    }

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
                    val prof = dietRepo.getProfile(res.user.id)
                    _currentUserProfile.value = prof
                    if (prof != null && prof.isOnboarded) {
                        _currentDestination.value = AppDestination.HOME
                    } else {
                        _currentDestination.value = AppDestination.ONBOARDING
                    }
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
            if (user == null) {
                val newUser = UserEntity(
                    id = uid,
                    email = email,
                    fullName = name.ifEmpty { "Mindful User" },
                    passwordHash = "GOOGLE_AUTH"
                )
                database.userDao().insertUser(newUser)
                user = newUser
            }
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
            _currentUserProfile.value = prof
            if (prof.isOnboarded) {
                _currentDestination.value = AppDestination.HOME
            } else {
                _currentDestination.value = AppDestination.ONBOARDING
            }
            refreshTodayData()
            showMessage("Signed in with Google as ${user?.fullName ?: name}")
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
        _currentUserProfile.value = null
        _currentDestination.value = AppDestination.AUTH
        showMessage("Logged out successfully.")
    }

    fun handleDeleteAccount(onComplete: () -> Unit) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            authRepo.deleteAccount(uid)
            _activeUserId.value = null
            _currentUserProfile.value = null
            _currentDestination.value = AppDestination.AUTH
            showMessage("Account and all associated personal data have been completely deleted.")
            onComplete()
        }
    }

    // ONBOARDING & PROFILE UPDATES
    fun updateProfile(updated: UserProfileEntity, completeOnboarding: Boolean = false) {
        val target = if (completeOnboarding) updated.copy(isOnboarded = true) else updated
        viewModelScope.launch {
            dietRepo.updateProfile(target)
            _currentUserProfile.value = target
            if (completeOnboarding) {
                _currentDestination.value = AppDestination.HOME
                showMessage("Onboarding complete! Welcome to your Mindful Diet.")
                refreshTodayData()
            }
        }
    }

    // MEAL LOGGING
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
        onSuccess: () -> Unit
    ) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            val foodName = food?.name ?: customName.trim()
            if (foodName.isEmpty()) {
                showMessage("Please enter a valid food name.")
                return@launch
            }

            val nutrition = if (food != null) {
                NutritionCalculator.calculateNutrition(food, portionQuantity, portionUnit)
            } else {
                com.example.domain.CalculatedNutrition(
                    calculatedGrams = NutritionCalculator.calculateGrams(null, portionQuantity, portionUnit),
                    calories = customCalories?.times(portionQuantity),
                    protein = customProtein?.times(portionQuantity),
                    carbs = customCarbs?.times(portionQuantity),
                    fat = customFat?.times(portionQuantity),
                    fiber = customFiber?.times(portionQuantity)
                )
            }

            val mealLog = MealLogEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                mealType = mealType,
                dateString = _currentDate.value,
                foodName = foodName,
                portionQuantity = portionQuantity,
                portionUnit = portionUnit,
                calculatedGrams = nutrition.calculatedGrams,
                calories = nutrition.calories,
                protein = nutrition.protein,
                carbs = nutrition.carbs,
                fat = nutrition.fat,
                fiber = nutrition.fiber,
                isConfirmed = true
            )

            dietRepo.logMeal(mealLog)
            showMessage("Logged $foodName for $mealType.")
            refreshTodayData()
            onSuccess()
        }
    }

    fun deleteMealLog(mealId: String) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            dietRepo.deleteMealById(mealId, uid)
            showMessage("Meal removed.")
            refreshTodayData()
        }
    }

    // WATER TRACKING
    fun quickAddWater(amountMl: Int) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            val log = WaterLogEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                dateString = _currentDate.value,
                amountMl = amountMl
            )
            dietRepo.logWater(log)
            showMessage("Added +${amountMl}ml water.")
            refreshTodayData()
        }
    }

    fun deleteWaterLog(id: String) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            dietRepo.deleteWaterLog(id, uid)
            showMessage("Water entry removed.")
            refreshTodayData()
        }
    }

    // STEP TRACKING
    fun updateSteps(steps: Int) {
        val uid = _activeUserId.value ?: return
        viewModelScope.launch {
            dietRepo.logSteps(uid, _currentDate.value, steps.coerceAtLeast(0))
            showMessage("Updated step count to $steps.")
            refreshTodayData()
        }
    }

    // WEEKLY TRENDS
    private suspend fun loadWeeklyTrends() {
        val uid = _activeUserId.value ?: return
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val calendar = Calendar.getInstance()

        val trends = mutableListOf<DayTrend>()
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val dStr = sdf.format(cal.time)
            val dayName = if (i == 0) "Today" else dayFmt.format(cal.time)

            val meals = database.mealLogDao().getMealLogsForDate(uid, dStr)
            val water = database.waterLogDao().getWaterLogsBetweenDates(uid, dStr, dStr)
            val activity = database.activityLogDao().getActivityLogForDate(uid, dStr)

            val dayCal = meals.sumOf { (it.calories ?: 0f).toDouble() }.toFloat()
            val dayWater = water.sumOf { it.amountMl }
            val daySteps = activity?.steps ?: 0

            trends.add(
                DayTrend(
                    dayLabel = dayName,
                    dateString = dStr,
                    calories = dayCal,
                    waterMl = dayWater,
                    steps = daySteps
                )
            )
        }
        _weeklyTrends.value = trends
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

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
}
