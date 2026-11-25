package com.example.ui.meals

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MealLogEntity
import com.example.domain.LocalDateUtils
import com.example.domain.MealCategory
import com.example.domain.RecipeRecommendationEngine
import com.example.ui.MainViewModel
import com.example.ui.components.FoodFitBadge
import com.example.ui.components.MacroPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealsScreen(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val allRecipes by viewModel.allRecipes.collectAsStateWithLifecycle()
    val allFoods by viewModel.allFoods.collectAsStateWithLifecycle()
    val currentDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val canonicalContainers by viewModel.canonicalDayContainers.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailyCanonicalSummary.collectAsStateWithLifecycle()
    val selectedTab by viewModel.mealsSelectedTab.collectAsStateWithLifecycle()

    // Multi-select recipe filters (OR within each group, AND across groups)
    var recipeSearchQuery by remember { mutableStateOf("") }
    var selectedRegions by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedMealTypes by remember { mutableStateOf<Set<MealCategory>>(emptySet()) }
    var selectedSpices by remember { mutableStateOf<Set<String>>(emptySet()) }
    var onlyPantryReady by remember { mutableStateOf(false) }

    // Search query for Check Food tab
    var foodSearchQuery by remember { mutableStateOf("") }

    // Confirmation dialog state for diary item deletion
    var itemPendingDelete by remember { mutableStateOf<MealLogEntity?>(null) }

    // Detail dialog states
    val selectedRecipeDetail by viewModel.selectedRecipeForDetail.collectAsStateWithLifecycle()
    val selectedFoodFit by viewModel.selectedFoodForFitAssessment.collectAsStateWithLifecycle()

    val evaluatedRecipes = remember(allRecipes, profile) {
        RecipeRecommendationEngine.getRecommendedRecipes(allRecipes, profile)
    }

    val availableRegions = remember(allRecipes) {
        val fromData = allRecipes.map { it.regionalCuisine.trim() }.filter { it.isNotBlank() }.distinct()
        if (fromData.isNotEmpty()) fromData else listOf("North Indian", "South Indian", "Odia", "Bengali", "Gujarati", "Maharashtrian")
    }

    val hasActiveRecipeFilters = recipeSearchQuery.isNotBlank() ||
        selectedRegions.isNotEmpty() ||
        selectedMealTypes.isNotEmpty() ||
        selectedSpices.isNotEmpty() ||
        onlyPantryReady

    val filteredRecipes = remember(
        evaluatedRecipes,
        recipeSearchQuery,
        selectedRegions,
        selectedMealTypes,
        selectedSpices,
        onlyPantryReady
    ) {
        evaluatedRecipes.filter { eval ->
            val rec = eval.recipe
            val matchQuery = recipeSearchQuery.isBlank() ||
                rec.name.contains(recipeSearchQuery, ignoreCase = true) ||
                rec.ingredients.contains(recipeSearchQuery, ignoreCase = true) ||
                rec.regionalCuisine.contains(recipeSearchQuery, ignoreCase = true)
            val matchRegion = selectedRegions.isEmpty() ||
                selectedRegions.any { r -> rec.regionalCuisine.contains(r, ignoreCase = true) }
            val matchMealType = selectedMealTypes.isEmpty() ||
                selectedMealTypes.contains(MealCategory.normalize(rec.mealType))
            val matchSpice = selectedSpices.isEmpty() ||
                selectedSpices.any { s -> rec.spiceLevel.equals(s, ignoreCase = true) }
            // Strict Pantry Ready: true ONLY when pantry is non-empty and every required ingredient is confirmed present
            val matchPantry = !onlyPantryReady || eval.isPantryReady
            matchQuery && matchRegion && matchMealType && matchSpice && matchPantry
        }
    }

    val todayIso = remember { LocalDateUtils.todayLocalDate() }
    val friendlyDate = remember(currentDate, strings.language) {
        LocalDateUtils.formatFriendlyLocalDate(currentDate, strings.language)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = strings.mealsAndDiaryTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = if (isHindi) {
                "अपनी भोजन डायरी प्रबंधित करें, भारतीय व्यंजन खोजें और खाद्य उपयुक्तता जांचें।"
            } else {
                "Track your daily food diary, discover culturally rooted recipes, and check food fit."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // 3-Tab Row: My Diary (default) | Find Recipes | Check Food
        TabRow(
            selectedTabIndex = selectedTab.coerceIn(0, 2),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { viewModel.mealsSelectedTab.value = 0 },
                text = { Text(strings.tabMyDiary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1) },
                modifier = Modifier.testTag("tab_my_diary")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { viewModel.mealsSelectedTab.value = 1 },
                text = { Text(strings.tabFindRecipes, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1) },
                modifier = Modifier.testTag("tab_recipe_library")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { viewModel.mealsSelectedTab.value = 2 },
                text = { Text(strings.tabCheckFood, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1) },
                modifier = Modifier.testTag("tab_food_fit")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                // TAB 0: MY DIARY (Default)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Local Date Selector
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meals_date_selector")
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
                                    .testTag("btn_diary_prev_date")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = if (isHindi) "पिछला दिन" else "Previous day")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(friendlyDate, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${dailySummary.totalCalories?.toInt()?.let { "$it kcal" } ?: if (dailySummary.totalItemsCount == 0) "0 kcal" else strings.unknown} • ${dailySummary.totalItemsCount} ${if (isHindi) "आइटम" else "item(s)"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.shiftSelectedDate(1) },
                                enabled = currentDate < todayIso,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_diary_next_date")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = if (isHindi) "अगला दिन" else "Next day")
                            }
                        }
                    }

                    if (dailySummary.hasPartialNutrients) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "${strings.partialNutritionBadge}: ${dailySummary.missingNutrientItemCount} आइटम में कुछ पोषक तत्व अज्ञात हैं।"
                                } else {
                                    "${strings.partialNutritionBadge}: ${dailySummary.missingNutrientItemCount} logged item(s) have unknown nutrient fields (not zero)."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // 4 Canonical Category Groups
                    canonicalContainers.forEach { container ->
                        val catLabel = when (container.category) {
                            MealCategory.BREAKFAST -> strings.breakfast
                            MealCategory.LUNCH -> strings.lunch
                            MealCategory.DINNER -> strings.dinner
                            MealCategory.SNACKS -> strings.snack
                        }
                        val calSubtitle = when {
                            !container.hasRecord -> strings.noMealsLoggedLabel
                            container.isRecordedZeroCalories -> strings.recordedZeroKcal
                            container.totalCalories != null -> "${container.totalCalories!!.toInt()} kcal${if (container.hasPartialNutrients) " • ${strings.partialNutritionBadge}" else ""}"
                            else -> strings.unknown
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diary_group_${container.category.storageName}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = catLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = calSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.openCanonicalMealEditor(container.category, currentDate) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("btn_diary_add_${container.category.storageName}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (container.hasRecord) {
                                                if (isHindi) "प्रबंधित करें" else "Add / Edit"
                                            } else {
                                                strings.addBtn
                                            },
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                if (container.confirmedItems.isNotEmpty()) {
                                    container.confirmedItems.forEach { meal ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(meal.foodName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        text = "${meal.portionQuantity} ${meal.portionUnit} (${meal.calculatedGrams.toInt()}g) • ${meal.calories?.let { "${it.toInt()} kcal" } ?: strings.unknown}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row {
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.openCanonicalMealEditor(
                                                                category = container.category,
                                                                dateString = currentDate,
                                                                prefill = MainViewModel.MealEditorPrefill(editingItem = meal)
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .testTag("btn_diary_edit_item_${meal.id}")
                                                    ) {
                                                        Icon(Icons.Default.Edit, contentDescription = "${strings.edit} ${meal.foodName}", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(
                                                        onClick = { itemPendingDelete = meal },
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .testTag("btn_diary_delete_item_${meal.id}")
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "${strings.delete} ${meal.foodName}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(72.dp))
                }
            }

            1 -> {
                // TAB 1: FIND RECIPES
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = recipeSearchQuery,
                        onValueChange = { recipeSearchQuery = it },
                        label = { Text(if (isHindi) "व्यंजन या सामग्री खोजें..." else "Search recipes or ingredients...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (recipeSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { recipeSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_recipe_search")
                    )

                    // Multi-select Cuisine Chips (OR within group)
                    Text(strings.regionalCuisine, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        availableRegions.forEach { reg ->
                            val isSel = selectedRegions.contains(reg)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedRegions = if (isSel) selectedRegions - reg else selectedRegions + reg
                                },
                                label = { Text(AppLocalizer.localizeRegion(reg, strings.language), fontSize = 11.sp) }
                            )
                        }
                    }

                    // Multi-select Meal Type Chips
                    Text(strings.selectMealType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MealCategory.ALL_IN_ORDER.forEach { mt ->
                            val isSel = selectedMealTypes.contains(mt)
                            val displayMt = when (mt) {
                                MealCategory.BREAKFAST -> strings.breakfast
                                MealCategory.LUNCH -> strings.lunch
                                MealCategory.DINNER -> strings.dinner
                                MealCategory.SNACKS -> strings.snack
                            }
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedMealTypes = if (isSel) selectedMealTypes - mt else selectedMealTypes + mt
                                },
                                label = { Text(displayMt, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Spice + Strict Pantry Ready Row
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Mild", "Medium", "Spicy").forEach { sp ->
                            val isSel = selectedSpices.contains(sp)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedSpices = if (isSel) selectedSpices - sp else selectedSpices + sp
                                },
                                label = { Text(AppLocalizer.localizeSpice(sp, strings.language), fontSize = 11.sp) }
                            )
                        }
                        FilterChip(
                            selected = onlyPantryReady,
                            onClick = { onlyPantryReady = !onlyPantryReady },
                            label = { Text(if (isHindi) "रसोई में पूर्ण उपलब्ध" else "Pantry Ready", fontSize = 11.sp) },
                            leadingIcon = if (onlyPantryReady) {
                                { Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            modifier = Modifier.testTag("chip_filter_pantry_ready")
                        )
                    }

                    // Active Filter Summary + Clear/Reset
                    if (hasActiveRecipeFilters) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHindi) "${filteredRecipes.size} व्यंजन मिले" else "${filteredRecipes.size} matching recipe(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    recipeSearchQuery = ""
                                    selectedRegions = emptySet()
                                    selectedMealTypes = emptySet()
                                    selectedSpices = emptySet()
                                    onlyPantryReady = false
                                },
                                modifier = Modifier.testTag("btn_clear_recipe_filters")
                            ) {
                                Text(if (isHindi) "फ़िल्टर रीसेट करें" else "Clear / Reset", fontSize = 12.sp)
                            }
                        }
                    }

                    if (filteredRecipes.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(32.dp))
                                Text(
                                    text = if (isHindi) "इन फ़िल्टर और आपकी सुरक्षा नियमों के अनुसार कोई व्यंजन नहीं मिला।" else "No recipes match your current filters and saved dietary safety rules.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (onlyPantryReady) {
                                        if (isHindi) "रसोई में पूर्ण उपलब्ध (Pantry Ready) के लिए सभी आवश्यक सामग्री आपकी प्रोफ़ाइल में पुष्टि होनी चाहिए।"
                                        else "\"Pantry Ready\" requires every recipe ingredient to be confirmed in your Profile pantry."
                                    } else {
                                        if (isHindi) "कृपया फ़िल्टर कम करें या रीसेट करें।" else "Try clearing one or more filters to broaden results."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (hasActiveRecipeFilters) {
                                    OutlinedButton(
                                        onClick = {
                                            recipeSearchQuery = ""
                                            selectedRegions = emptySet()
                                            selectedMealTypes = emptySet()
                                            selectedSpices = emptySet()
                                            onlyPantryReady = false
                                        }
                                    ) {
                                        Text(if (isHindi) "फ़िल्टर रीसेट करें" else "Reset Filters")
                                    }
                                }
                            }
                        }
                    } else {
                        filteredRecipes.forEach { eval ->
                            val rec = eval.recipe
                            val regName = AppLocalizer.localizeRegion(rec.regionalCuisine, strings.language)
                            val spiceName = AppLocalizer.localizeSpice(rec.spiceLevel, strings.language)
                            val mtName = when (MealCategory.normalize(rec.mealType)) {
                                MealCategory.BREAKFAST -> strings.breakfast
                                MealCategory.LUNCH -> strings.lunch
                                MealCategory.DINNER -> strings.dinner
                                MealCategory.SNACKS -> strings.snack
                            }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openRecipeDetail(rec) }
                                    .testTag("card_recipe_${rec.recipeId}")
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("$regName • $mtName • $spiceName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                        // Strict Pantry Ready vs Pantry Match badge
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (eval.isPantryReady) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    if (eval.isPantryReady) Icons.Default.CheckCircle else Icons.Default.Kitchen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = when {
                                                        eval.isPantryReady -> if (isHindi) "रसोई तैयार" else "Pantry Ready"
                                                        !eval.hasConfirmedPantry -> if (isHindi) "रसोई अज्ञात" else "Pantry not set"
                                                        else -> "${eval.pantryMatchPercent}% ${strings.pantryMatched}"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${rec.prepTimeMinutes + rec.cookTimeMinutes} ${strings.mins}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = if (isHindi) "प्रति सर्विंग (${rec.servingSize})" else "Per serving (${rec.servingSize})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        MacroPill(label = strings.calories, value = rec.caloriesPerServing?.let { "${it.toInt()} kcal" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                                        MacroPill(label = strings.protein, value = rec.proteinPerServing?.let { "${it}g" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                                        MacroPill(label = strings.carbs, value = rec.carbsPerServing?.let { "${it}g" } ?: strings.unknown, color = MindfulTurmeric)
                                        MacroPill(label = strings.fat, value = rec.fatPerServing?.let { "${it}g" } ?: strings.unknown, color = MindfulTerracotta)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }

            else -> {
                // TAB 2: CHECK FOOD (Food-Fit Assessment)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = foodSearchQuery,
                        onValueChange = { foodSearchQuery = it },
                        label = { Text(strings.searchFoodPlaceholder) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (foodSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { foodSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_food_fit_search")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isHindi) {
                                    "खाद्य जांच आपकी सहेजी गई एलर्जी, परहेज और आहार शैली पर आधारित है। अनुपस्थित सामग्री या क्रॉस-कॉन्टैक्ट से सुरक्षा की गारंटी नहीं दी जा सकती — कृपया वास्तविक लेबल और तैयारी की पुष्टि करें।"
                                } else {
                                    "Food checks evaluate available ingredient and ICMR nutrient data against your saved restrictions. Missing ingredients or cross-contact cannot be ruled out; always verify actual labels and preparation."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val foodsToDisplay = remember(allFoods, foodSearchQuery) {
                        allFoods.filter {
                            foodSearchQuery.isEmpty() ||
                                it.name.contains(foodSearchQuery, ignoreCase = true) ||
                                it.regionalNames.contains(foodSearchQuery, ignoreCase = true) ||
                                it.category.contains(foodSearchQuery, ignoreCase = true)
                        }
                    }

                    foodsToDisplay.forEach { food ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { viewModel.assessFoodFit(food) }
                                .testTag("item_food_fit_${food.foodId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${food.regionalNames} • ${AppLocalizer.localizeCategory(food.category, strings.language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "1 ${food.defaultUnit} (${food.gramsPerDefaultUnit.toInt()}g) • ${food.caloriesPer100g?.toInt()?.let { "$it kcal/100g" } ?: strings.unknown}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = { viewModel.assessFoodFit(food) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("btn_check_fit_${food.foodId}")
                                ) {
                                    Text(strings.assessFoodFitBtn, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    // CONFIRM DELETE DIARY ITEM DIALOG
    itemPendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text(if (isHindi) "आइटम हटाएं?" else "Remove Diary Item?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isHindi) "क्या आप \"${item.foodName}\" को अपनी डायरी से हटाना चाहते हैं?"
                    else "Remove \"${item.foodName}\" from your diary? Confirmed totals will recalculate immediately."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMealLog(item.id)
                        itemPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // RECIPE DETAIL MODAL (Browsing/Viewing NEVER logs silently; "Add to Meal" prefills canonical editor!)
    selectedRecipeDetail?.let { eval ->
        val rec = eval.recipe
        AlertDialog(
            onDismissRequest = { viewModel.selectedRecipeForDetail.value = null },
            title = {
                Column {
                    Text(text = rec.name, fontWeight = FontWeight.Bold)
                    val modalReg = AppLocalizer.localizeRegion(rec.regionalCuisine, strings.language)
                    val modalMt = when (MealCategory.normalize(rec.mealType)) {
                        MealCategory.BREAKFAST -> strings.breakfast
                        MealCategory.LUNCH -> strings.lunch
                        MealCategory.DINNER -> strings.dinner
                        MealCategory.SNACKS -> strings.snack
                    }
                    Text("$modalReg • $modalMt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.prepTimeLabel}: ${rec.prepTimeMinutes}m | ${strings.cookTimeLabel}: ${rec.cookTimeMinutes}m", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${strings.spiceLevel}: ${AppLocalizer.localizeSpice(rec.spiceLevel, strings.language)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (rec.cookware.isNotBlank()) {
                        val detailCookware = rec.cookware.split(",").map { AppLocalizer.localizeCookware(it.trim(), strings.language) }.joinToString(", ")
                        Text("${strings.cookwareLabel}: $detailCookware", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text(
                        text = if (isHindi) "प्रति सर्विंग पोषण (${rec.servingSize}):" else "Nutrition per serving (${rec.servingSize}):",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MacroPill(label = strings.calories, value = rec.caloriesPerServing?.let { "${it.toInt()} kcal" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.protein, value = rec.proteinPerServing?.let { "${it}g" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.carbs, value = rec.carbsPerServing?.let { "${it}g" } ?: strings.unknown, color = MindfulTurmeric)
                        MacroPill(label = strings.fat, value = rec.fatPerServing?.let { "${it}g" } ?: strings.unknown, color = MindfulTerracotta)
                    }

                    // Pantry Ingredient Status Breakdown
                    if (eval.isPantryReady) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = if (isHindi) "रसोई तैयार: सभी आवश्यक सामग्री पुष्टि की गई है।" else "Pantry Ready: all required ingredients are confirmed in your pantry.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else if (!eval.hasConfirmedPantry) {
                        Text(
                            text = if (isHindi) "रसोई स्थिति: प्रोफ़ाइल में रसोई सामग्री की पुष्टि नहीं की गई है।" else "Pantry status: unknown (no confirmed pantry items in Profile).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (eval.missingPantryIngredients.isNotEmpty()) {
                        Text(
                            text = if (isHindi) "रसोई में अपुष्ट सामग्री: ${eval.missingPantryIngredients.joinToString(", ")}"
                            else "Not confirmed in pantry: ${eval.missingPantryIngredients.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text("${strings.ingredientsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    rec.ingredients.split("|").filter { it.isNotBlank() }.forEach { ing ->
                        Text("• $ing", style = MaterialTheme.typography.bodySmall)
                    }

                    Text("${strings.instructionsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    rec.instructions.split("|").filter { it.isNotBlank() }.forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodySmall)
                    }

                    // Mindful Voice AI entry card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedRecipeForDetail.value = null
                                viewModel.openOmniVoiceForRecipeEntity(rec)
                            }
                            .testTag("btn_omni_voice_meals_recipe")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = strings.omniVoiceAskChefBtn, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(strings.omniVoiceAskChefBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(strings.omniVoiceSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Prefill canonical meal editor for explicit user confirmation — NEVER logs silently!
                        viewModel.selectedRecipeForDetail.value = null
                        viewModel.openCanonicalMealEditor(
                            category = MealCategory.normalize(rec.mealType),
                            dateString = currentDate,
                            prefill = MainViewModel.MealEditorPrefill(
                                food = null,
                                customName = rec.name,
                                portionQuantity = 1f,
                                portionUnit = "Serving",
                                calories = rec.caloriesPerServing,
                                protein = rec.proteinPerServing,
                                carbs = rec.carbsPerServing,
                                fat = rec.fatPerServing,
                                fiber = rec.fiberPerServing,
                                nutritionSource = "Recipe Library",
                                servingBasis = "per serving"
                            )
                        )
                    },
                    modifier = Modifier.testTag("btn_log_recipe_as_meal")
                ) {
                    Text(if (isHindi) "भोजन में जोड़ें" else "Add to Meal")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectedRecipeForDetail.value = null }) {
                    Text(strings.close)
                }
            }
        )
    }

    // FOOD FIT ASSESSMENT DIALOG (3-state fail-closed verdict + prefill to canonical editor)
    selectedFoodFit?.let { (food, assessment) ->
        AlertDialog(
            onDismissRequest = { viewModel.selectedFoodForFitAssessment.value = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = food.name, fontWeight = FontWeight.Bold)
                    FoodFitBadge(
                        verdict = assessment.verdict,
                        statusLabelOverride = com.example.domain.FoodFitEngine.verdictStatusLabel(assessment.verdict, isHindi)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(assessment.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)

                    if (assessment.matchedRestrictions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (if (isHindi) "संबंधित प्रतिबंध: " else "Matched restrictions: ") + assessment.matchedRestrictions.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Text(if (isHindi) "जांच विवरण:" else "Assessment Points:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    assessment.bulletPoints.forEach { pt ->
                        Text("• $pt", style = MaterialTheme.typography.bodySmall)
                    }

                    Text(if (isHindi) "प्रति 100 ग्राम पोषण (ICMR / IFCT):" else "Nutritional Profile per 100g (IFCT / ICMR):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MacroPill(label = strings.calories, value = food.caloriesPer100g?.let { "${it.toInt()} kcal" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.protein, value = food.proteinPer100g?.let { "${it}g" } ?: strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.carbs, value = food.carbsPer100g?.let { "${it}g" } ?: strings.unknown, color = MindfulTurmeric)
                        MacroPill(label = strings.fat, value = food.fatPer100g?.let { "${it}g" } ?: strings.unknown, color = MindfulTerracotta)
                    }

                    Text(
                        text = assessment.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.selectedFoodForFitAssessment.value = null
                        viewModel.openCanonicalMealEditor(
                            category = MealCategory.LUNCH,
                            dateString = currentDate,
                            prefill = MainViewModel.MealEditorPrefill(
                                food = food,
                                customName = food.name,
                                portionQuantity = 1f,
                                portionUnit = food.defaultUnit.ifBlank { "Katori" },
                                nutritionSource = food.dataSource,
                                servingBasis = "per 100g scaled"
                            )
                        )
                    },
                    modifier = Modifier.testTag("btn_log_checked_food")
                ) {
                    Text(if (isHindi) "भोजन में जोड़ें" else "Add to Meal")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectedFoodForFitAssessment.value = null }) {
                    Text(strings.close)
                }
            }
        )
    }
}
