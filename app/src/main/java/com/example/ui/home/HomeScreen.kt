package com.example.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.components.MacroPill
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val todayMeals by viewModel.todayMealLogs.collectAsStateWithLifecycle()
    val waterLogs by viewModel.todayWaterLogs.collectAsStateWithLifecycle()
    val activityLog by viewModel.todayActivityLog.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()

    val totalWaterMl = remember(waterLogs) { waterLogs.sumOf { it.amountMl } }
    val stepCount = activityLog?.steps ?: 0
    val nutritionSummary = remember(todayMeals, profile) {
        viewModel.calculateDailyNutrition(todayMeals, profile)
    }

    val greetingName = remember(currentUser, currentLang) {
        val firebaseAuthUser = try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
        currentUser?.fullName?.takeIf { it.isNotBlank() && it != "Mindful User" }
            ?: firebaseAuthUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: firebaseAuthUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: if (currentLang == AppLanguage.HINDI) "मित्र" else "Friend"
    }

    val mealsByType = remember(todayMeals) {
        todayMeals.groupBy { it.mealType.lowercase() }
    }

    var showEditStepsDialog by remember { mutableStateOf(false) }
    var stepsInput by remember { mutableStateOf("") }

    val mealTypes = remember { listOf("Breakfast", "Lunch", "Dinner", "Snack") }

    LaunchedEffect(Unit) {
        viewModel.refreshTodayData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.namaste}, $greetingName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = strings.mindfulNutrition,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Cloud Sync Button
                IconButton(
                    onClick = { viewModel.refreshTodayData(forceCloudSync = true) },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("btn_sync_cloud_data")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = strings.syncCloudData,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Quick Language Switcher Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clickable { viewModel.toggleLanguage() }
                        .testTag("btn_language_toggle")
                ) {
                    Text(
                        text = if (currentLang == AppLanguage.ENGLISH) "हिन्दी" else "English",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_mindful_logo),
                    contentDescription = "Mindful Diet Logo",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.navigateTo(AppDestination.PROFILE) }
                        .testTag("home_logo_badge")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Active Dietary Restrictions Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.activeDietaryBanner,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = com.example.ui.i18n.AppLocalizer.localizeDietaryPattern(profile?.dietaryPattern ?: "Vegetarian", strings.language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = "${com.example.ui.i18n.AppLocalizer.localizeSpice(profile?.spiceLevel ?: "Medium", strings.language)} ${strings.spiceLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    val allergies = remember(profile?.allergies) {
                        profile?.allergies?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
                    }
                    if (allergies.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${strings.allergiesExclusions}: ${allergies.joinToString(", ")}",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // AI Nutrition Studio Shortcut Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.navigateTo(AppDestination.AI_STUDIO) }
                .testTag("card_home_ai_studio")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.aiBannerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = strings.aiBannerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = strings.openAiStudio,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Speak to Mindful Diet (Omni Voice) Direct Action Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.openGeneralOmniVoice(startListeningImmediately = false) }
                .testTag("card_home_omni_voice")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { viewModel.openGeneralOmniVoice(startListeningImmediately = false) }
                            .testTag("btn_home_omni_voice_mic"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = strings.omniVoiceTapToSpeak,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.omniVoiceAskChefBtn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = strings.omniVoiceTapToSpeak,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = strings.omniVoiceTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily Nutrition Summary Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.mindfulNutrition,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (nutritionSummary.hasValidTarget) {
                        Text(
                            text = "${strings.target}: ${nutritionSummary.targetCalories} kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "${strings.target}: ${strings.targetUnset}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (nutritionSummary.totalCalories != null) "${nutritionSummary.totalCalories.toInt()}" else strings.unknown,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = " kcal ${strings.consumed.lowercase()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp, start = 6.dp)
                    )
                }

                if (nutritionSummary.hasValidTarget && nutritionSummary.caloriesLeft != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${nutritionSummary.caloriesLeft} kcal ${strings.remaining.lowercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val progress = (nutritionSummary.totalCalories ?: 0f) / (nutritionSummary.targetCalories?.toFloat() ?: 1f)
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Macronutrient Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MacroPill(
                        label = strings.protein,
                        value = if (nutritionSummary.totalProtein != null) "${nutritionSummary.totalProtein.toInt()}g" else strings.unknown,
                        color = MaterialTheme.colorScheme.primary
                    )
                    MacroPill(
                        label = strings.carbs,
                        value = if (nutritionSummary.totalCarbs != null) "${nutritionSummary.totalCarbs.toInt()}g" else strings.unknown,
                        color = MindfulTurmeric
                    )
                    MacroPill(
                        label = strings.fat,
                        value = if (nutritionSummary.totalFat != null) "${nutritionSummary.totalFat.toInt()}g" else strings.unknown,
                        color = MindfulTerracotta
                    )
                    MacroPill(
                        label = strings.fiber,
                        value = if (nutritionSummary.totalFiber != null) "${nutritionSummary.totalFiber.toInt()}g" else strings.unknown,
                        color = Color(0xFF40916C)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Water & Steps Tracking Widgets (Side by Side)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Water Intake Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalDrink,
                            contentDescription = null,
                            tint = Color(0xFF0077B6),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${profile?.dailyWaterTargetMl ?: 2500}ml",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$totalWaterMl ml",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0077B6)
                    )
                    Text(
                        text = strings.water,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { viewModel.quickAddWater(250) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_quick_water_250")
                    ) {
                        Text(strings.addWater, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Step Count Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = Color(0xFFE76F51),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${profile?.dailyStepTarget ?: 8000} ${strings.target.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$stepCount",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE76F51)
                    )
                    Text(
                        text = strings.steps,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            stepsInput = stepCount.toString()
                            showEditStepsDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_log_steps")
                    ) {
                        Text(strings.updateSteps, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Today's Meals Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.todaysMeals,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${todayMeals.size} ${strings.consumed.lowercase()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        mealTypes.forEach { mealType ->
            val mealsOfType = mealsByType[mealType.lowercase()].orEmpty()
            val mealTypeName = when (mealType.lowercase()) {
                "breakfast" -> strings.breakfast
                "lunch" -> strings.lunch
                "dinner" -> strings.dinner
                else -> strings.snack
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mealTypeName,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.quickLogPreselectedMealType.value = mealType
                                viewModel.showQuickLogDialog.value = true
                            },
                            modifier = Modifier.size(32.dp).testTag("btn_add_meal_$mealType")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "${strings.addFood} $mealTypeName", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (mealsOfType.isEmpty()) {
                        Text(
                            text = strings.emptyMealCategory,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        mealsOfType.forEach { meal ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meal.foodName,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "${meal.portionQuantity} ${meal.portionUnit} (${meal.calculatedGrams.toInt()}g) • ${if (meal.calories != null) "${meal.calories.toInt()} kcal" else strings.unknown}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteMealLog(meal.id) },
                                    modifier = Modifier.size(28.dp).testTag("btn_delete_meal_${meal.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "${strings.delete} ${meal.foodName}",
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp)) // Space for Floating Quick-Log
    }

    // Step count manual update dialog
    if (showEditStepsDialog) {
        AlertDialog(
            onDismissRequest = { showEditStepsDialog = false },
            title = { Text(strings.logDailySteps) },
            text = {
                Column {
                    Text(strings.enterStepsPrompt)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { stepsInput = it.filter { char -> char.isDigit() } },
                        label = { Text(strings.stepCountLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_steps")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val count = stepsInput.toIntOrNull() ?: 0
                        viewModel.updateSteps(count)
                        showEditStepsDialog = false
                    },
                    modifier = Modifier.testTag("btn_save_steps")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditStepsDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
