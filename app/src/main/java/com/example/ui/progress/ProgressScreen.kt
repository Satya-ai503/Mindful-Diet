package com.example.ui.progress

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.components.MacroPill
import com.example.ui.components.SimpleDailyBarChart
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val weeklyTrends by viewModel.weeklyTrends.collectAsStateWithLifecycle()
    val todayMeals by viewModel.todayMealLogs.collectAsStateWithLifecycle()

    var selectedMetricTab by remember { mutableIntStateOf(0) } // 0 = Calories, 1 = Water, 2 = Steps

    val nutritionSummary = remember(todayMeals, profile) {
        viewModel.calculateDailyNutrition(todayMeals, profile)
    }

    val calorieChartData = remember(weeklyTrends) { weeklyTrends.map { Pair(it.dayLabel, it.calories) } }
    val waterChartData = remember(weeklyTrends) { weeklyTrends.map { Pair(it.dayLabel, it.waterMl.toFloat()) } }
    val stepsChartData = remember(weeklyTrends) { weeklyTrends.map { Pair(it.dayLabel, it.steps.toFloat()) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = strings.progressTrendsTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = strings.progressTrendsSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Metric Selector Tabs
        TabRow(
            selectedTabIndex = selectedMetricTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedMetricTab == 0,
                onClick = { selectedMetricTab = 0 },
                text = { Text(strings.calories, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_calories")
            )
            Tab(
                selected = selectedMetricTab == 1,
                onClick = { selectedMetricTab = 1 },
                text = { Text(strings.water, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_water")
            )
            Tab(
                selected = selectedMetricTab == 2,
                onClick = { selectedMetricTab = 2 },
                text = { Text(strings.steps, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_metric_steps")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main Trend Chart Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                when (selectedMetricTab) {
                    0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.HINDI) "7-दिवसीय कैलोरी सेवन" else "7-Day Caloric Intake",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (profile?.targetCalories != null) "${strings.target}: ${profile?.targetCalories} kcal" else if (strings.language == AppLanguage.HINDI) "कोई निश्चित लक्ष्य नहीं" else "No fixed target",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        SimpleDailyBarChart(
                            data = calorieChartData,
                            target = profile?.targetCalories?.toFloat(),
                            barColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            unit = "kcal"
                        )
                    }
                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.HINDI) "7-दिवसीय जल सेवन (मिली)" else "7-Day Hydration (ml)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${strings.target}: ${profile?.dailyWaterTargetMl ?: 2500} ml",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        SimpleDailyBarChart(
                            data = waterChartData,
                            target = profile?.dailyWaterTargetMl?.toFloat() ?: 2500f,
                            barColor = Color(0xFF0077B6),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            unit = "ml"
                        )
                    }
                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.HINDI) "7-दिवसीय कदम गणना" else "7-Day Step Count",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${strings.target}: ${profile?.dailyStepTarget ?: 8000} ${strings.steps.lowercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        SimpleDailyBarChart(
                            data = stepsChartData,
                            target = profile?.dailyStepTarget?.toFloat() ?: 8000f,
                            barColor = Color(0xFFE76F51),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            unit = "steps"
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Today's Nutrient Distribution Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (strings.language == AppLanguage.HINDI) "आज का मुख्य पोषण वितरण" else "Today's Macronutrient Distribution",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (strings.language == AppLanguage.HINDI)
                        "भारतीय पोषण मानक (ICMR-NIN 2024) साबुत अनाज, दालों, डेयरी और पारंपरिक मौसमी साग-सब्जियों से संतुलित पोषण लेने की सलाह देते हैं।"
                    else
                        "Indian dietary standards (ICMR-NIN 2024) recommend balanced macronutrient intake from whole grains, legumes, dairy, and traditional seasonal greens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Goal Adherence Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(strings.activeWellnessGoals, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                val goals = remember(profile?.goals) {
                    profile?.goals?.split(",")?.filter { it.isNotBlank() } ?: listOf("Balanced eating")
                }
                goals.forEach { g ->
                    Text("• ${com.example.ui.i18n.AppLocalizer.localizeGoal(g.trim(), strings.language)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (strings.language == AppLanguage.HINDI)
                        "आदत नोट: भोजन के समय निरंतर रिकॉर्ड रखना सचेत खान-पान का आधार है। संख्यात्मक लक्ष्य संदर्भ के लिए हैं, चिकित्सीय नुस्खे नहीं।"
                    else
                        "Habit note: Tracking consistently across meal times is the foundation of mindful eating. Numerical goals are references, not medical prescriptions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}
