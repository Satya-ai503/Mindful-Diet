package com.example.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.InsightPriority
import com.example.domain.LocalDateUtils
import com.example.domain.MealCategory
import com.example.domain.MealInputValidator
import com.example.domain.RestrictionNormalizer
import com.example.domain.StepUpdateMode
import com.example.domain.TargetHistoryResolver
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.components.MacroPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val currentDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailyCanonicalSummary.collectAsStateWithLifecycle()
    val insightsReport by viewModel.eatingInsightsReport.collectAsStateWithLifecycle()
    val targetHistory by viewModel.targetHistory.collectAsStateWithLifecycle()
    val waterLogs by viewModel.todayWaterLogs.collectAsStateWithLifecycle()
    val activityLog by viewModel.todayActivityLog.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isWaterWriteInFlight by viewModel.isWaterWriteInFlight.collectAsStateWithLifecycle()

    val strings = LocalAppStrings.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHindi = currentLang == AppLanguage.HINDI

    val todayIso = remember { LocalDateUtils.todayLocalDate() }
    val friendlyDate = remember(currentDate, currentLang) {
        LocalDateUtils.formatFriendlyLocalDate(currentDate, currentLang)
    }
    val effectiveTargets = remember(currentDate, targetHistory, profile) {
        TargetHistoryResolver.resolveForDate(currentDate, targetHistory, profile)
    }

    val totalWaterMl = remember(waterLogs) { waterLogs.sumOf { it.amountMl } }
    val stepCount = activityLog?.steps ?: 0

    val greetingName = remember(currentUser, currentLang) {
        val firebaseAuthUser = try {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        }
        currentUser?.fullName?.takeIf { it.isNotBlank() && it != "Mindful User" }
            ?: firebaseAuthUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: firebaseAuthUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: if (isHindi) "मित्र" else "Friend"
    }

    var showEditStepsDialog by remember { mutableStateOf(false) }
    var stepsInput by remember { mutableStateOf("") }
    var stepMode by remember { mutableStateOf(StepUpdateMode.REPLACE_TOTAL) }
    var stepsError by remember { mutableStateOf<String?>(null) }
    var showAllInsightsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshTodayData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TOP HEADER + LOCAL DATE SELECTOR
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
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { viewModel.refreshTodayData(forceCloudSync = true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_sync_cloud_data")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = strings.syncCloudData,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_mindful_logo),
                    contentDescription = "NutriBites Logo",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.navigateTo(AppDestination.PROFILE) }
                        .testTag("home_logo_badge")
                )
            }
        }

        // Local Date Selector Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_date_selector")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.shiftSelectedDate(-1) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_home_prev_date")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (isHindi) "पिछला दिन" else "Previous day"
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = friendlyDate,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { viewModel.shiftSelectedDate(1) },
                    enabled = currentDate < todayIso,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_home_next_date")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = if (isHindi) "अगला दिन" else "Next day"
                    )
                }
            }
        }

        // 2. DAILY CALORIES & SAVED GOAL HERO CARD
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_home_calories_hero")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.calories,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (dailySummary.hasValidTarget) {
                            "${strings.target}: ${dailySummary.effectiveCalorieTarget} kcal"
                        } else {
                            "${strings.target}: ${strings.notSetLabel}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val consumedDisplay = when {
                    dailySummary.totalItemsCount == 0 -> "0"
                    dailySummary.totalCalories != null -> "${dailySummary.totalCalories!!.toInt()}"
                    else -> strings.unknown
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = consumedDisplay,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (consumedDisplay == strings.unknown) {
                            " (${strings.consumed.lowercase()})"
                        } else {
                            " kcal ${strings.consumed.lowercase()}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp, start = 6.dp)
                    )
                }

                // Target comparison (non-negative remaining, neutral excess, omitted if target unset)
                if (dailySummary.hasValidTarget) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val statusLine = when {
                        dailySummary.excessCalories != null && dailySummary.excessCalories!! > 0 ->
                            "+${dailySummary.excessCalories} kcal ${strings.aboveGoalSuffix}"
                        dailySummary.remainingCalories != null ->
                            "${dailySummary.remainingCalories} kcal ${strings.remaining.lowercase()}"
                        else -> ""
                    }
                    if (statusLine.isNotEmpty()) {
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("text_home_calorie_delta")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val targetFloat = dailySummary.effectiveCalorieTarget?.toFloat() ?: 1f
                    val progress = ((dailySummary.totalCalories ?: 0f) / targetFloat).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                if (dailySummary.hasPartialNutrients) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = if (isHindi) {
                                "${strings.partialNutritionBadge}: ${dailySummary.missingNutrientItemCount} आइटम में कुछ पोषक मान अज्ञात हैं।"
                            } else {
                                "${strings.partialNutritionBadge}: ${dailySummary.missingNutrientItemCount} item(s) have unknown nutrient fields (not counted as zero)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Show macros ONLY when nutrition-bearing entries exist; otherwise show logging prompt
                if (dailySummary.hasNutritionBearingEntries) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MacroPill(
                            label = strings.protein,
                            value = dailySummary.totalProtein?.let { "${it.toInt()}g" } ?: strings.unknown,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MacroPill(
                            label = strings.carbs,
                            value = dailySummary.totalCarbs?.let { "${it.toInt()}g" } ?: strings.unknown,
                            color = MindfulTurmeric
                        )
                        MacroPill(
                            label = strings.fat,
                            value = dailySummary.totalFat?.let { "${it.toInt()}g" } ?: strings.unknown,
                            color = MindfulTerracotta
                        )
                        MacroPill(
                            label = strings.fiber,
                            value = dailySummary.totalFiber?.let { "${it.toInt()}g" } ?: strings.unknown,
                            color = Color(0xFF40916C)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openCanonicalMealEditor(MealCategory.BREAKFAST, currentDate) }
                            .testTag("home_empty_macros_prompt")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "प्रोटीन, कार्ब्स और फैट देखने के लिए अपना पहला भोजन दर्ज करें।"
                                } else {
                                    "Log a meal with nutrition info to see your protein, carbs, and fat totals."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+ ${strings.addBtn}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 3. QUICK ACTIONS — WATER & STEPS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            text = effectiveTargets.waterTargetMl?.let { "$it ml" } ?: strings.notSetLabel,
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
                        enabled = !isWaterWriteInFlight,
                        onClick = { viewModel.quickAddWater(250, currentDate) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_quick_water_250")
                    ) {
                        Text(strings.addWater, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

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
                            text = effectiveTargets.stepTarget?.let { "$it ${strings.target.lowercase()}" } ?: strings.notSetLabel,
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
                            stepMode = StepUpdateMode.REPLACE_TOTAL
                            stepsError = null
                            showEditStepsDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_log_steps")
                    ) {
                        Text(strings.updateSteps, fontSize = 12.sp)
                    }
                }
            }
        }

        // 4. DETERMINISTIC EATING INSIGHTS CARD
        val primaryFinding = insightsReport.primaryFinding
        if (primaryFinding != null || insightsReport.statusNoteEn != null) {
            val isRestriction = primaryFinding?.priority == InsightPriority.RESTRICTION_CONFLICT
            val isDietConflict = primaryFinding?.priority == InsightPriority.DIETARY_PATTERN_CONFLICT
            val cardColor = when {
                isRestriction -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                isDietConflict -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                else -> MaterialTheme.colorScheme.surface
            }
            val accentColor = when {
                isRestriction -> MaterialTheme.colorScheme.error
                isDietConflict -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_home_eating_insights")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isRestriction || isDietConflict) Icons.Default.Warning else Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.eatingInsightsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isRestriction) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (insightsReport.allFindings.size > 1 || primaryFinding != null) {
                            TextButton(
                                onClick = { showAllInsightsDialog = true },
                                modifier = Modifier.testTag("btn_view_all_insights")
                            ) {
                                Text(
                                    text = if (insightsReport.allFindings.size > 1) {
                                        "${strings.viewAllInsights} (${insightsReport.allFindings.size})"
                                    } else {
                                        if (isHindi) "विवरण" else "Details"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    primaryFinding?.let { finding ->
                        Text(
                            text = if (isHindi) finding.titleHi else finding.titleEn,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRestriction) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isHindi) finding.explanationHi else finding.explanationEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isRestriction) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val statusNote = if (isHindi) insightsReport.statusNoteHi else insightsReport.statusNoteEn
                    if (!statusNote.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = statusNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. DIETARY PREFERENCES & ALLERGIES (Always visible, links to Profile)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.navigateTo(AppDestination.PROFILE) }
                .testTag("card_home_dietary_preferences")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    Text(
                        text = strings.edit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = AppLocalizer.localizeDietaryPattern(profile?.dietaryPattern ?: "Vegetarian", strings.language),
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
                            text = "${AppLocalizer.localizeSpice(profile?.spiceLevel ?: "Medium", strings.language)} ${strings.spiceLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Never hide essential allergy or exclusion text
                val normalizedProfile = remember(profile?.allergies, profile?.exclusions) {
                    RestrictionNormalizer.normalizeAndDeduplicate(profile?.allergies, profile?.exclusions)
                }
                if (normalizedProfile.allergies.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${strings.declaredAllergens} ${normalizedProfile.allergies.joinToString(", ") { AppLocalizer.localizeAllergen(it, strings.language) }}",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (normalizedProfile.exclusions.isNotEmpty()) {
                    Text(
                        text = "${strings.ingredientExclusions} ${normalizedProfile.exclusions.joinToString(", ") { AppLocalizer.localizeExclusion(it, strings.language) }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 7. SECONDARY NUTRI GUIDE DISCOVERY CARD (Lower in hierarchy)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.navigateTo(AppDestination.AI_STUDIO) }
                .testTag("card_home_ai_studio")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.nutriGuideTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = strings.nutriGuideSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.openGeneralOmniVoice(startListeningImmediately = false) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_home_omni_voice_mic")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = strings.omniVoiceTapToSpeak,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = strings.nutriGuideTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    // Expanded Eating Insights Dialog
    if (showAllInsightsDialog) {
        AlertDialog(
            onDismissRequest = { showAllInsightsDialog = false },
            title = { Text(strings.eatingInsightsTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    insightsReport.allFindings.forEach { f ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (f.priority == InsightPriority.RESTRICTION_CONFLICT) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isHindi) f.titleHi else f.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isHindi) f.explanationHi else f.explanationEn,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (f.evidenceItems.isNotEmpty()) {
                                    Text(
                                        text = (if (isHindi) "आधार: " else "Evidence: ") + f.evidenceItems.joinToString(", "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (isHindi) {
                                "ये अंतर्दृष्टि केवल आपके दर्ज किए गए भोजन और प्रोफ़ाइल नियमों पर आधारित हैं। अनुपस्थित सामग्री से सुरक्षा का अनुमान नहीं लगाया जाता है।"
                            } else {
                                "Insights are deterministic summaries from your confirmed meals and saved profile rules. Missing ingredient data never implies allergen safety, and insights are not medical advice."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showAllInsightsDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    // Step Count Manual Update Dialog (Explicit Replace Total vs Add Amount)
    if (showEditStepsDialog) {
        AlertDialog(
            onDismissRequest = { showEditStepsDialog = false },
            title = { Text(strings.logDailySteps, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.enterStepsPrompt, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = stepMode == StepUpdateMode.REPLACE_TOTAL,
                            onClick = {
                                stepMode = StepUpdateMode.REPLACE_TOTAL
                                stepsInput = stepCount.toString()
                                stepsError = null
                            },
                            label = { Text(strings.replaceTotalOption, fontSize = 12.sp) },
                            modifier = Modifier.testTag("chip_steps_replace_total")
                        )
                        FilterChip(
                            selected = stepMode == StepUpdateMode.ADD_DELTA,
                            onClick = {
                                stepMode = StepUpdateMode.ADD_DELTA
                                stepsInput = ""
                                stepsError = null
                            },
                            label = { Text(strings.addAmountOption, fontSize = 12.sp) },
                            modifier = Modifier.testTag("chip_steps_add_delta")
                        )
                    }
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = {
                            stepsInput = it.filter { char -> char.isDigit() }
                            stepsError = null
                        },
                        label = { Text(strings.stepCountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = stepsError != null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_edit_steps")
                    )
                    if (stepsError != null) {
                        Text(
                            text = stepsError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val validated = MealInputValidator.validateSteps(stepsInput)
                        val count = validated.getOrElse { err ->
                            stepsError = err.message ?: "Enter a valid step count."
                            return@Button
                        }
                        viewModel.updateSteps(count, mode = stepMode, targetDate = currentDate)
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
