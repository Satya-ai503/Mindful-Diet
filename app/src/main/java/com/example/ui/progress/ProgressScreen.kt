package com.example.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.LocalDateUtils
import com.example.domain.MealAnalysisRange
import com.example.domain.MealCategory
import com.example.domain.MealInputValidator
import com.example.domain.StepUpdateMode
import com.example.ui.MainViewModel
import com.example.ui.components.InteractiveBarPoint
import com.example.ui.components.InteractiveSevenDayBarChart
import com.example.ui.components.MacroPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val sevenDaySummary by viewModel.sevenDaySummary.collectAsStateWithLifecycle()
    val selectedDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val canonicalContainers by viewModel.canonicalDayContainers.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailyCanonicalSummary.collectAsStateWithLifecycle()
    val waterLogs by viewModel.todayWaterLogs.collectAsStateWithLifecycle()
    val activityLog by viewModel.todayActivityLog.collectAsStateWithLifecycle()
    val selectedMetricTab by viewModel.progressSelectedTab.collectAsStateWithLifecycle()
    val isWaterWriteInFlight by viewModel.isWaterWriteInFlight.collectAsStateWithLifecycle()

    var showStepsDialog by remember { mutableStateOf(false) }
    var stepsInput by remember { mutableStateOf("") }
    var stepMode by remember { mutableStateOf(StepUpdateMode.REPLACE_TOTAL) }
    var stepsError by remember { mutableStateOf<String?>(null) }

    val selectedDayPoint = remember(sevenDaySummary, selectedDate) {
        sevenDaySummary?.days?.firstOrNull { it.dateString == selectedDate }
    }
    val friendlySelectedDate = remember(selectedDate, strings.language) {
        LocalDateUtils.formatFriendlyLocalDate(selectedDate, strings.language)
    }

    val chartPoints = remember(sevenDaySummary, selectedMetricTab) {
        sevenDaySummary?.days?.map { day ->
            when (selectedMetricTab) {
                0 -> InteractiveBarPoint(
                    dateString = day.dateString,
                    label = day.shortDateLabel,
                    value = day.calories,
                    hasRecord = day.hasMealRecord,
                    isPartial = day.hasPartialCalories
                )
                1 -> InteractiveBarPoint(
                    dateString = day.dateString,
                    label = day.shortDateLabel,
                    value = if (day.hasWaterRecord) day.waterMl.toFloat() else null,
                    hasRecord = day.hasWaterRecord
                )
                else -> InteractiveBarPoint(
                    dateString = day.dateString,
                    label = day.shortDateLabel,
                    value = if (day.hasStepRecord) day.steps.toFloat() else null,
                    hasRecord = day.hasStepRecord
                )
            }
        }.orEmpty()
    }

    val effectiveTargetForSelectedDay: Float? = when (selectedMetricTab) {
        0 -> selectedDayPoint?.effectiveTargets?.calorieTarget?.toFloat()
        1 -> selectedDayPoint?.effectiveTargets?.waterTargetMl?.toFloat()
        else -> selectedDayPoint?.effectiveTargets?.stepTarget?.toFloat()
    }

    val activeMetricLabel = when (selectedMetricTab) {
        0 -> strings.calories
        1 -> strings.water
        else -> strings.steps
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
        Column {
            Text(
                text = strings.progressTrendsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.progressTrendsSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Metric Selector Tabs (Calories default | Water | Steps — preserves selectedDate across switches)
        TabRow(
            selectedTabIndex = selectedMetricTab.coerceIn(0, 2),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedMetricTab == 0,
                onClick = { viewModel.progressSelectedTab.value = 0 },
                text = { Text(strings.calories, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_calories")
            )
            Tab(
                selected = selectedMetricTab == 1,
                onClick = { viewModel.progressSelectedTab.value = 1 },
                text = { Text(strings.water, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_water")
            )
            Tab(
                selected = selectedMetricTab == 2,
                onClick = { viewModel.progressSelectedTab.value = 2 },
                text = { Text(strings.steps, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_steps")
            )
        }

        // 7-Day Interactive Trend Chart Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_progress_7day_chart")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedMetricTab) {
                            0 -> if (isHindi) "7-दिवसीय कैलोरी" else "7-Day Calories"
                            1 -> if (isHindi) "7-दिवसीय जल सेवन" else "7-Day Water"
                            else -> if (isHindi) "7-दिवसीय कदम" else "7-Day Steps"
                        },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    val targetText = when {
                        effectiveTargetForSelectedDay == null || effectiveTargetForSelectedDay <= 0f ->
                            "${strings.target}: ${strings.notSetLabel}"
                        selectedMetricTab == 0 -> "${strings.target}: ${effectiveTargetForSelectedDay.toInt()} kcal"
                        selectedMetricTab == 1 -> "${strings.target}: ${effectiveTargetForSelectedDay.toInt()} ml"
                        else -> "${strings.target}: ${effectiveTargetForSelectedDay.toInt()}"
                    }
                    Text(
                        text = targetText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (sevenDaySummary?.isStale == true) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = if (isHindi) "सिंक लंबित: स्थानीय पुष्ट डेटा दिखाया जा रहा है।" else "Sync pending: showing latest confirmed local records.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val barColor = when (selectedMetricTab) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> Color(0xFF0077B6)
                    else -> Color(0xFFE76F51)
                }

                InteractiveSevenDayBarChart(
                    points = chartPoints,
                    selectedDate = selectedDate,
                    target = effectiveTargetForSelectedDay,
                    barColor = barColor,
                    onSelectDate = { viewModel.selectDate(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                )

                Text(
                    text = if (isHindi) "विवरण देखने के लिए किसी भी तिथि बार पर टैप करें • — = कोई रिकॉर्ड नहीं"
                    else "Tap any date bar to inspect details • — = no record • * = partial nutrition",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Eligible-Day Average Summary Card (strictly excludes unrecorded days & discloses denominator)
        sevenDaySummary?.let { summary ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_progress_average_summary")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val (avgValueText, denominatorText) = when (selectedMetricTab) {
                        0 -> {
                            val avg = summary.averageCaloriesAcrossRecordedDays?.let { "${it.toInt()} kcal/day" } ?: strings.notSetLabel
                            val denom = if (isHindi) {
                                "${summary.days.size} में से ${summary.recordedCalorieDays} दर्ज दिनों का औसत"
                            } else {
                                "Average across ${summary.recordedCalorieDays} of ${summary.days.size} recorded day(s)"
                            }
                            Pair(avg, denom)
                        }
                        1 -> {
                            val avg = summary.averageWaterAcrossRecordedDays?.let { "$it ml/day" } ?: strings.notSetLabel
                            val denom = if (isHindi) {
                                "${summary.days.size} में से ${summary.recordedWaterDays} दर्ज दिनों का औसत"
                            } else {
                                "Average across ${summary.recordedWaterDays} of ${summary.days.size} recorded day(s)"
                            }
                            Pair(avg, denom)
                        }
                        else -> {
                            val avg = summary.averageStepsAcrossRecordedDays?.let { "$it ${strings.steps.lowercase()}/day" } ?: strings.notSetLabel
                            val denom = if (isHindi) {
                                "${summary.days.size} में से ${summary.recordedStepDays} दर्ज दिनों का औसत"
                            } else {
                                "Average across ${summary.recordedStepDays} of ${summary.days.size} recorded day(s)"
                            }
                            Pair(avg, denom)
                        }
                    }

                    Text(
                        text = if (isHindi) "7-दिवसीय सारांश" else "7-Day Summary",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = avgValueText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = denominatorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedMetricTab == 0 && summary.totalPartialCalorieDays > 0) {
                        Text(
                            text = if (isHindi) "नोट: कुछ दिनों में आंशिक/अज्ञात पोषण आइटम हैं जिन्हें शून्य नहीं माना गया है।"
                            else "Note: some recorded days include partial/unknown nutrient items (not counted as zero).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // SELECTED-DATE DETAIL PANEL (Metric-specific actions — Water/Steps NEVER route to meal logging!)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_progress_selected_date_detail")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$friendlySelectedDate ($selectedDate)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                when (selectedMetricTab) {
                    0 -> {
                        // Calories / Meals Detail for Selected Date
                        if (dailySummary.totalItemsCount == 0) {
                            Text(
                                text = if (isHindi) "इस तिथि के लिए अभी कोई भोजन दर्ज नहीं है।" else "No meals logged yet for this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { viewModel.openCanonicalMealEditor(MealCategory.LUNCH, selectedDate) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("btn_progress_add_meal")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isHindi) "भोजन जोड़ें" else "Add Meal")
                            }
                        } else {
                            if (dailySummary.hasNutritionBearingEntries) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MacroPill(label = strings.protein, value = dailySummary.totalProtein?.let { "${it.toInt()}g" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                                    MacroPill(label = strings.carbs, value = dailySummary.totalCarbs?.let { "${it.toInt()}g" } ?: strings.unknown, color = MindfulTurmeric)
                                    MacroPill(label = strings.fat, value = dailySummary.totalFat?.let { "${it.toInt()}g" } ?: strings.unknown, color = MindfulTerracotta)
                                    MacroPill(label = strings.fiber, value = dailySummary.totalFiber?.let { "${it.toInt()}g" } ?: strings.unknown, color = Color(0xFF40916C))
                                }
                            }
                            canonicalContainers.forEach { container ->
                                val catName = when (container.category) {
                                    MealCategory.BREAKFAST -> strings.breakfast
                                    MealCategory.LUNCH -> strings.lunch
                                    MealCategory.DINNER -> strings.dinner
                                    MealCategory.SNACKS -> strings.snack
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.openCanonicalMealEditor(container.category, selectedDate) }
                                        .testTag("progress_meal_cat_${container.category.storageName}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(catName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = if (!container.hasRecord) strings.noMealsLoggedLabel
                                                else container.confirmedItems.joinToString(", ") { it.foodName },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = when {
                                                !container.hasRecord -> "+ ${strings.addBtn}"
                                                container.isRecordedZeroCalories -> strings.recordedZeroKcal
                                                container.totalCalories != null -> "${container.totalCalories!!.toInt()} kcal"
                                                else -> strings.unknown
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Water Detail for Selected Date
                        val totalWater = waterLogs.sumOf { it.amountMl }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LocalDrink, contentDescription = null, tint = Color(0xFF0077B6))
                                Text(
                                    text = if (waterLogs.isEmpty()) {
                                        if (isHindi) "कोई पानी दर्ज नहीं" else "No water recorded"
                                    } else {
                                        "$totalWater ml (${waterLogs.size} ${if (isHindi) "प्रविष्टि" else "entry/entries"})"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FilledTonalButton(
                                enabled = !isWaterWriteInFlight,
                                onClick = { viewModel.quickAddWater(250, selectedDate) },
                                modifier = Modifier.testTag("btn_progress_add_water")
                            ) {
                                Text(strings.addWater, fontSize = 12.sp)
                            }
                        }
                        waterLogs.forEach { wl ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("+${wl.amountMl} ml", style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = { viewModel.deleteWaterLog(wl.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    else -> {
                        // Steps Detail for Selected Date
                        val recordedSteps = activityLog?.steps
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = Color(0xFFE76F51))
                                Text(
                                    text = if (recordedSteps == null) {
                                        if (isHindi) "कोई कदम दर्ज नहीं" else "No steps recorded"
                                    } else {
                                        "$recordedSteps ${strings.steps.lowercase()}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    stepsInput = (recordedSteps ?: 0).toString()
                                    stepMode = StepUpdateMode.REPLACE_TOTAL
                                    stepsError = null
                                    showStepsDialog = true
                                },
                                modifier = Modifier.testTag("btn_progress_update_steps")
                            ) {
                                Text(strings.updateSteps, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // "Understand This Trend" Handoff to Nutri Guide
        Button(
            onClick = {
                viewModel.openGuideUnderstandTrend(
                    metricLabel = "$activeMetricLabel ($friendlySelectedDate)",
                    range = MealAnalysisRange.LAST_7_DAYS
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_understand_this_trend")
        ) {
            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.understandThisTrend, fontWeight = FontWeight.Bold)
        }

        // Active Wellness Goals Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strings.activeWellnessGoals, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                val goals = remember(profile?.goals) {
                    profile?.goals?.split(",")?.filter { it.isNotBlank() } ?: listOf("Balanced eating")
                }
                goals.forEach { g ->
                    Text("• ${AppLocalizer.localizeGoal(g.trim(), strings.language)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Text(
                    text = if (isHindi) {
                        "लक्ष्य केवल संदर्भ के लिए हैं, चिकित्सीय नुस्खे नहीं। लक्ष्य बदलने से पिछले दिनों के रिकॉर्ड नहीं बदलते।"
                    } else {
                        "Numerical goals are personal references, not medical prescriptions. Updating goals applies from today forward and never alters historical logs."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    // Steps Update Dialog (Replace Total vs Add Amount)
    if (showStepsDialog) {
        AlertDialog(
            onDismissRequest = { showStepsDialog = false },
            title = { Text("${strings.logDailySteps} ($friendlySelectedDate)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = stepMode == StepUpdateMode.REPLACE_TOTAL,
                            onClick = {
                                stepMode = StepUpdateMode.REPLACE_TOTAL
                                stepsInput = (activityLog?.steps ?: 0).toString()
                                stepsError = null
                            },
                            label = { Text(strings.replaceTotalOption, fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = stepMode == StepUpdateMode.ADD_DELTA,
                            onClick = {
                                stepMode = StepUpdateMode.ADD_DELTA
                                stepsInput = ""
                                stepsError = null
                            },
                            label = { Text(strings.addAmountOption, fontSize = 12.sp) }
                        )
                    }
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { stepsInput = it.filter { c -> c.isDigit() }; stepsError = null },
                        label = { Text(strings.stepCountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = stepsError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (stepsError != null) {
                        Text(stepsError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val count = MealInputValidator.validateSteps(stepsInput).getOrElse { err ->
                        stepsError = err.message ?: "Invalid step count."
                        return@Button
                    }
                    viewModel.updateSteps(count, mode = stepMode, targetDate = selectedDate)
                    showStepsDialog = false
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStepsDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
