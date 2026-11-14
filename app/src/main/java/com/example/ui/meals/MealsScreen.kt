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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.entity.FoodEntity
import com.example.domain.FoodFitAssessment
import com.example.domain.RecipeEvaluation
import com.example.domain.RecipeRecommendationEngine
import com.example.ui.ai.VoiceAssistantOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.MainViewModel
import com.example.ui.components.FoodFitBadge
import com.example.ui.components.MacroPill
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealsScreen(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val profile by viewModel.currentUserProfile.collectAsState()
    val allRecipes by viewModel.allRecipes.collectAsState()
    val allFoods by viewModel.allFoods.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Recipe Library, 1 = Food-Fit Assessment

    // Filters for Recipes
    var selectedRegionFilter by remember { mutableStateOf("All") }
    var selectedMealTypeFilter by remember { mutableStateOf("All") }
    var selectedSpiceFilter by remember { mutableStateOf("All") }
    var onlyPantryAvailable by remember { mutableStateOf(false) }

    // Search query for food-fit
    var foodSearchQuery by remember { mutableStateOf("") }

    // Detail dialog states
    val selectedRecipeDetail by viewModel.selectedRecipeForDetail.collectAsState()
    val selectedFoodFit by viewModel.selectedFoodForFitAssessment.collectAsState()

    // Deterministic evaluation of all recipes
    val evaluatedRecipes = remember(allRecipes, profile) {
        RecipeRecommendationEngine.getRecommendedRecipes(allRecipes, profile)
    }

    // Filtered recipes
    val filteredRecipes = evaluatedRecipes.filter { eval ->
        val rec = eval.recipe
        val matchRegion = selectedRegionFilter == "All" || rec.regionalCuisine.contains(selectedRegionFilter, ignoreCase = true)
        val matchMealType = selectedMealTypeFilter == "All" || rec.mealType.equals(selectedMealTypeFilter, ignoreCase = true)
        val matchSpice = selectedSpiceFilter == "All" || rec.spiceLevel.equals(selectedSpiceFilter, ignoreCase = true)
        val matchPantry = !onlyPantryAvailable || eval.pantryMatchPercent >= 60
        matchRegion && matchMealType && matchSpice && matchPantry
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Screen Header
        Text(
            text = strings.mealPlannerTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = if (strings.language == AppLanguage.HINDI) 
                "भारतीय संस्कृति एवं आईसीएमआर मानकों पर आधारित व्यंजन और उपयुक्तता जांच।" 
            else 
                "Deterministic, culturally authentic recipes and food-fit assessment.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Tab Row
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(if (strings.language == AppLanguage.HINDI) "व्यंजन सूची" else "Recipe Library", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("tab_recipe_library")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.tabFoodFit, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("tab_food_fit")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            // RECIPE LIBRARY TAB
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Filter Chips
                Text(strings.regionalCuisine, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    listOf("All", "North Indian", "South Indian", "Odia", "Bengali", "Gujarati", "Maharashtrian").forEach { reg ->
                        val displayReg = if (reg == "All") strings.all else AppLocalizer.localizeRegion(reg, strings.language)
                        FilterChip(
                            selected = selectedRegionFilter == reg,
                            onClick = { selectedRegionFilter = reg },
                            label = { Text(displayReg, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.selectMealType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("All", "Breakfast", "Lunch", "Dinner", "Snack").forEach { mt ->
                                val displayMt = when (mt) {
                                    "All" -> strings.all
                                    "Breakfast" -> strings.breakfast
                                    "Lunch" -> strings.lunch
                                    "Dinner" -> strings.dinner
                                    "Snack" -> strings.snack
                                    else -> mt
                                }
                                FilterChip(
                                    selected = selectedMealTypeFilter == mt,
                                    onClick = { selectedMealTypeFilter = mt },
                                    label = { Text(displayMt, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (strings.language == AppLanguage.HINDI) "रसोई मिलान" else "Pantry Match", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        FilterChip(
                            selected = onlyPantryAvailable,
                            onClick = { onlyPantryAvailable = !onlyPantryAvailable },
                            label = { Text(if (strings.language == AppLanguage.HINDI) "रसोई में उपलब्ध" else "Pantry Ready", fontSize = 11.sp) },
                            leadingIcon = if (onlyPantryAvailable) {
                                { Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredRecipes.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (strings.language == AppLanguage.HINDI) "आपकी वर्तमान प्राथमिकताओं के आधार पर कोई उपयुक्त व्यंजन नहीं मिला।" else "No suitable recipes found based on your current preferences.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (strings.language == AppLanguage.HINDI) "अपने क्षेत्रीय व्यंजन या रसोई फिल्टर का दायरा बदलकर देखें।" else "Try broadening your regional cuisine or pantry filter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    filteredRecipes.forEach { eval ->
                        val rec = eval.recipe
                        val regName = AppLocalizer.localizeRegion(rec.regionalCuisine, strings.language)
                        val spiceName = AppLocalizer.localizeSpice(rec.spiceLevel, strings.language)
                        val mtName = when (rec.mealType) {
                            "Breakfast" -> strings.breakfast
                            "Lunch" -> strings.lunch
                            "Dinner" -> strings.dinner
                            "Snack" -> strings.snack
                            else -> rec.mealType
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable { viewModel.openRecipeDetail(rec) }
                                .testTag("card_recipe_${rec.recipeId}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$regName • $mtName • $spiceName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Pantry match pill
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (eval.pantryMatchPercent >= 80) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Kitchen,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${eval.pantryMatchPercent}% ${strings.pantryMatched}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AccessTime,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.outline
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${rec.prepTimeMinutes + rec.cookTimeMinutes} ${strings.mins}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val cookwareList = rec.cookware.split(",").map { AppLocalizer.localizeCookware(it.trim(), strings.language) }.joinToString(", ")
                                    Text(
                                        text = "${strings.cookwareLabel}: $cookwareList",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Macros
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MacroPill(
                                        label = strings.calories,
                                        value = if (rec.caloriesPerServing != null) "${rec.caloriesPerServing.toInt()} kcal" else strings.unknown,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    MacroPill(
                                        label = strings.protein,
                                        value = if (rec.proteinPerServing != null) "${rec.proteinPerServing}g" else strings.unknown,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    MacroPill(
                                        label = strings.carbs,
                                        value = if (rec.carbsPerServing != null) "${rec.carbsPerServing}g" else strings.unknown,
                                        color = MindfulTurmeric
                                    )
                                    MacroPill(
                                        label = strings.fat,
                                        value = if (rec.fatPerServing != null) "${rec.fatPerServing}g" else strings.unknown,
                                        color = MindfulTerracotta
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(72.dp))
            }
        } else {
            // FOOD-FIT ASSESSMENT TAB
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

                Spacer(modifier = Modifier.height(12.dp))

                // Safety disclaimer card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (strings.language == AppLanguage.HINDI)
                                "खाद्य उपयुक्तता जांच आपकी प्रोफाइल पर आधारित है। कृपया सामग्री की स्वयं भी पुष्टि करें।"
                            else
                                "Food-Fit assessments are deterministic rule evaluations based on your declared profile. Never make guaranteed allergen-free assumptions; always verify actual prepared ingredients.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val foodsToDisplay = allFoods.filter {
                    foodSearchQuery.isEmpty() ||
                            it.name.contains(foodSearchQuery, ignoreCase = true) ||
                            it.regionalNames.contains(foodSearchQuery, ignoreCase = true) ||
                            it.category.contains(foodSearchQuery, ignoreCase = true)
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
                                Text(
                                    text = food.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "${food.regionalNames} • ${AppLocalizer.localizeCategory(food.category, strings.language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "1 ${food.defaultUnit} (${food.gramsPerDefaultUnit.toInt()}g) • ${food.caloriesPer100g?.toInt() ?: strings.unknown} kcal/100g",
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

    // RECIPE DETAIL MODAL
    if (selectedRecipeDetail != null) {
        val eval = selectedRecipeDetail!!
        val rec = eval.recipe

        AlertDialog(
            onDismissRequest = { viewModel.selectedRecipeForDetail.value = null },
            title = {
                Column {
                    Text(text = rec.name, fontWeight = FontWeight.Bold)
                    val modalReg = AppLocalizer.localizeRegion(rec.regionalCuisine, strings.language)
                    val modalMt = when (rec.mealType) {
                        "Breakfast" -> strings.breakfast
                        "Lunch" -> strings.lunch
                        "Dinner" -> strings.dinner
                        "Snack" -> strings.snack
                        else -> rec.mealType
                    }
                    Text(
                        text = "$modalReg • $modalMt",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    // Timing & Cookware
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.prepTimeLabel}: ${rec.prepTimeMinutes}m | ${strings.cookTimeLabel}: ${rec.cookTimeMinutes}m", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${strings.spiceLevel}: ${AppLocalizer.localizeSpice(rec.spiceLevel, strings.language)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    val detailCookware = rec.cookware.split(",").map { AppLocalizer.localizeCookware(it.trim(), strings.language) }.joinToString(", ")
                    Text("${strings.cookwareLabel}: $detailCookware", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("${strings.portion} & ${strings.mindfulNutrition}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("${strings.portion}: ${rec.servingSize}", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                        MacroPill(label = strings.calories, value = if (rec.caloriesPerServing != null) "${rec.caloriesPerServing.toInt()} kcal" else strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.protein, value = if (rec.proteinPerServing != null) "${rec.proteinPerServing}g" else strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.carbs, value = if (rec.carbsPerServing != null) "${rec.carbsPerServing}g" else strings.unknown, color = MindfulTurmeric)
                        MacroPill(label = strings.fat, value = if (rec.fatPerServing != null) "${rec.fatPerServing}g" else strings.unknown, color = MindfulTerracotta)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("${strings.ingredientsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    rec.ingredients.split("|").forEach { ing ->
                        Text("• $ing", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("${strings.instructionsLabel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    rec.instructions.split("|").forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }

                    if (eval.missingPantryIngredients.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (strings.language == AppLanguage.HINDI)
                                "रसोई में अनुपलब्ध: ${eval.missingPantryIngredients.joinToString(", ")}"
                            else
                                "Unconfirmed in pantry: ${eval.missingPantryIngredients.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Omni Voice Chef Interactive Voice Chat Card (Active inside Recipe Details)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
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
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = strings.omniVoiceAskChefBtn,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.omniVoiceAskChefBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = strings.omniVoiceSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Quick log this recipe as a meal
                        viewModel.logMealItem(
                            food = null,
                            customName = rec.name,
                            portionQuantity = 1f,
                            portionUnit = "Serving",
                            mealType = rec.mealType,
                            customCalories = rec.caloriesPerServing,
                            customProtein = rec.proteinPerServing,
                            customCarbs = rec.carbsPerServing,
                            customFat = rec.fatPerServing,
                            customFiber = rec.fiberPerServing
                        ) {
                            viewModel.selectedRecipeForDetail.value = null
                        }
                    },
                    modifier = Modifier.testTag("btn_log_recipe_as_meal")
                ) {
                    Text("+ ${strings.quickLogMeal}")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectedRecipeForDetail.value = null }) {
                    Text(strings.close)
                }
            }
        )
    }

    val omniVoiceState by viewModel.omniVoiceState.collectAsState()
    if (omniVoiceState.activeRecipe != null) {
        VoiceAssistantOverlay(
            viewModel = viewModel,
            onDismiss = { viewModel.closeOmniVoice() }
        )
    }

    // FOOD FIT ASSESSMENT DIALOG
    if (selectedFoodFit != null) {
        val (food, assessment) = selectedFoodFit!!

        AlertDialog(
            onDismissRequest = { viewModel.selectedFoodForFitAssessment.value = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = food.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    FoodFitBadge(verdict = assessment.verdict)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = assessment.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(if (strings.language == AppLanguage.HINDI) "जांच विवरण:" else "Assessment Points:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    assessment.bulletPoints.forEach { pt ->
                        Text("• $pt", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Nutrition Info
                    Text(if (strings.language == AppLanguage.HINDI) "प्रति 100 ग्राम पोषण (ICMR / IFCT):" else "Nutritional Profile per 100g (IFCT / ICMR):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                        MacroPill(label = strings.calories, value = if (food.caloriesPer100g != null) "${food.caloriesPer100g.toInt()} kcal" else strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.protein, value = if (food.proteinPer100g != null) "${food.proteinPer100g}g" else strings.unknown, color = MaterialTheme.colorScheme.primary)
                        MacroPill(label = strings.carbs, value = if (food.carbsPer100g != null) "${food.carbsPer100g}g" else strings.unknown, color = MindfulTurmeric)
                        MacroPill(label = strings.fat, value = if (food.fatPer100g != null) "${food.fatPer100g}g" else strings.unknown, color = MindfulTerracotta)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Disclaimer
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
                        // Open log dialog for this food
                        viewModel.selectedFoodForFitAssessment.value = null
                        viewModel.showQuickLogDialog.value = true
                    }
                ) {
                    Text(strings.quickLogMeal)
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
