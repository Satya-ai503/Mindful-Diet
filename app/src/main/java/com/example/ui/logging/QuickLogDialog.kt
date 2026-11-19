package com.example.ui.logging

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.FoodEntity
import com.example.domain.CalculatedNutrition
import com.example.domain.NutritionCalculator
import com.example.domain.ai.AiMealNutritionEstimate
import com.example.ui.MainViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric
import kotlinx.coroutines.delay

private val DECIMAL_INPUT_REGEX = Regex("^\\d*\\.?\\d*$")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLogDialog(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val allFoods by viewModel.allFoods.collectAsStateWithLifecycle()
    val preselectedMealType by viewModel.quickLogPreselectedMealType.collectAsStateWithLifecycle()

    var mealType by remember { mutableStateOf(preselectedMealType) }
    var selectedFood by remember { mutableStateOf<FoodEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember { listOf("All", "Grain", "Dal/Pulse", "Vegetable/Sabzi", "Dairy", "Breakfast", "Snack", "Other") }
    var logModeTab by remember { mutableIntStateOf(0) } // 0 = Food Database, 1 = Manual Custom Entry

    val filteredFoods = remember(allFoods, searchQuery, selectedCategory) {
        allFoods.filter { food ->
            val matchesCategory = selectedCategory == "All" || food.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                    food.name.contains(searchQuery, ignoreCase = true) ||
                    food.regionalNames.contains(searchQuery, ignoreCase = true) ||
                    food.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    // Unified Quantity & Unit state
    var portionQuantity by remember { mutableStateOf("1") }
    val unitOptions = NutritionCalculator.STANDARD_UNIT_OPTIONS
    var selectedUnit by remember { mutableStateOf("Katori") }

    // Manual Custom Entry meal name & AI nutrition calculation state
    var customFoodName by remember { mutableStateOf("") }
    var aiEstimate by remember { mutableStateOf<AiMealNutritionEstimate?>(null) }
    var isCalculatingAi by remember { mutableStateOf(false) }

    val qtyFloat = portionQuantity.toFloatOrNull()?.coerceAtLeast(0.1f) ?: 1f

    // Automatically calculate per-100g nutrition via AI whenever the user enters or changes a custom meal name
    LaunchedEffect(customFoodName, allFoods) {
        val trimmed = customFoodName.trim()
        if (trimmed.isBlank()) {
            aiEstimate = null
            isCalculatingAi = false
            return@LaunchedEffect
        }
        // Provide instant ICMR-grounded estimate immediately, then refine via Gemini AI
        aiEstimate = NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
        isCalculatingAi = true
        delay(350L)
        val cloudEstimate = viewModel.estimateCustomMealNutrition(trimmed)
        aiEstimate = cloudEstimate
        isCalculatingAi = false
    }

    // Live calculated nutrition for Food Database tab
    val databaseLiveNutrition = remember(selectedFood, qtyFloat, selectedUnit) {
        selectedFood?.let { food ->
            NutritionCalculator.calculateNutrition(food, qtyFloat, selectedUnit)
        }
    }

    // Live calculated nutrition for Manual Custom Entry tab (scaled dynamically by quantity & unit)
    val customLiveNutrition = remember(aiEstimate, customFoodName, qtyFloat, selectedUnit, allFoods) {
        val trimmed = customFoodName.trim()
        if (trimmed.isBlank()) {
            null
        } else {
            val est = aiEstimate ?: NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
            NutritionCalculator.calculateFromEstimate(est, qtyFloat, selectedUnit)
        }
    }

    AlertDialog(
        onDismissRequest = { viewModel.showQuickLogDialog.value = false },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.quickLogTitle, fontWeight = FontWeight.Bold)
                IconButton(onClick = { viewModel.showQuickLogDialog.value = false }) {
                    Icon(Icons.Default.Close, contentDescription = strings.close)
                }
            }
        },
        text = {
            if (logModeTab == 0 && selectedFood == null) {
                // FOOD DATABASE SEARCH & SELECTION
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.selectMealType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                            val displayType = when (type) {
                                "Breakfast" -> strings.breakfast
                                "Lunch" -> strings.lunch
                                "Dinner" -> strings.dinner
                                "Snack" -> strings.snack
                                else -> type
                            }
                            FilterChip(
                                selected = mealType.equals(type, ignoreCase = true),
                                onClick = { mealType = type },
                                label = { Text(displayType, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TabRow(
                        selectedTabIndex = logModeTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Tab(
                            selected = logModeTab == 0,
                            onClick = { logModeTab = 0 },
                            text = { Text(if (strings.language == AppLanguage.HINDI) "खाद्य डेटाबेस" else "Food Database", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = logModeTab == 1,
                            onClick = { logModeTab = 1 },
                            text = { Text(if (strings.language == AppLanguage.HINDI) "मैन्युअल प्रविष्टि" else "Manual Custom Entry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(strings.searchFoodLabel) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_search_food_log")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        categories.forEach { cat ->
                            val displayCat = if (cat == "Other") strings.otherLabel else com.example.ui.i18n.AppLocalizer.localizeCategory(cat, strings.language)
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    if (cat == "Other") {
                                        logModeTab = 1
                                    } else {
                                        selectedCategory = cat
                                    }
                                },
                                label = { Text(displayCat, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (filteredFoods.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) strings.noItemsFoundCategory else "${strings.noItemsFoundQuery} \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        customFoodName = searchQuery
                                        logModeTab = 1
                                    }
                                ) {
                                    Text(strings.addViaManualEntry)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (strings.language == AppLanguage.HINDI)
                                "${filteredFoods.size} आइटम दिखाए जा रहे हैं • चुनने के लिए टैप करें"
                            else
                                "Showing ${filteredFoods.size} items • Tap to select",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 450.dp)
                                .testTag("list_food_database"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredFoods, key = { it.foodId }) { food ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = CardDefaults.outlinedCardBorder(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedFood = food
                                            selectedUnit = food.defaultUnit.ifBlank { "Katori" }
                                        }
                                        .testTag("item_food_${food.foodId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(food.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${food.category} • 1 ${food.defaultUnit} (${food.gramsPerDefaultUnit.toInt()}g)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "${food.caloriesPer100g?.toInt() ?: "Unknown"} kcal/100g",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // PORTION CONFIRMATION OR MANUAL CUSTOM ENTRY WITH AI NUTRITION CALCULATION
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Meal Category selector
                    Text(strings.selectMealType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                            val displayType = when (type) {
                                "Breakfast" -> strings.breakfast
                                "Lunch" -> strings.lunch
                                "Dinner" -> strings.dinner
                                "Snack" -> strings.snack
                                else -> type
                            }
                            FilterChip(
                                selected = mealType.equals(type, ignoreCase = true),
                                onClick = { mealType = type },
                                label = { Text(displayType, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mode Tabs
                    TabRow(
                        selectedTabIndex = logModeTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Tab(
                            selected = logModeTab == 0,
                            onClick = { logModeTab = 0 },
                            text = { Text(if (strings.language == AppLanguage.HINDI) "खाद्य डेटाबेस" else "Food Database", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = logModeTab == 1,
                            onClick = { logModeTab = 1 },
                            text = { Text(if (strings.language == AppLanguage.HINDI) "मैन्युअल प्रविष्टि" else "Manual Custom Entry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (logModeTab == 0 && selectedFood != null) {
                        // SELECTED DATABASE FOOD CARD
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedFood!!.name,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${selectedFood!!.category} • ${selectedFood!!.preparationState}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                TextButton(onClick = { selectedFood = null }) {
                                    Text(strings.changeBtn)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // MERGED QUANTITY & UNIT DROPDOWN
                        MergedQuantityAndUnitSelector(
                            quantity = portionQuantity,
                            onQuantityChange = { portionQuantity = it },
                            selectedUnit = selectedUnit,
                            unitOptions = unitOptions,
                            onUnitSelected = { selectedUnit = it },
                            isHindi = strings.language == AppLanguage.HINDI
                        )

                        // CALCULATED NUTRITION RESULT FOR SELECTED MEAL
                        if (databaseLiveNutrition != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            CalculatedMealNutritionCard(
                                mealTitle = selectedFood!!.name,
                                quantity = portionQuantity.ifBlank { "1" },
                                unit = selectedUnit,
                                nutrition = databaseLiveNutrition,
                                isAiCalculating = false,
                                isHindi = strings.language == AppLanguage.HINDI
                            )
                        }
                    } else {
                        // MANUAL CUSTOM ENTRY (MEAL + MERGED QUANTITY & UNIT DROPDOWN -> AI CALCULATES MACROS)
                        OutlinedTextField(
                            value = customFoodName,
                            onValueChange = { customFoodName = it },
                            label = { Text(strings.mealOrDishName) },
                            placeholder = {
                                Text(
                                    if (strings.language == AppLanguage.HINDI) "जैसे: दाल तड़का, पनीर टिक्का, मसाला डोसा..."
                                    else "e.g., Dal Tadka, Paneer Tikka, Masala Dosa..."
                                )
                            },
                            trailingIcon = {
                                if (customFoodName.isNotEmpty()) {
                                    IconButton(onClick = { customFoodName = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_custom_food_name")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Dish Suggestions
                        val quickMeals = if (strings.language == AppLanguage.HINDI) {
                            listOf("दाल तड़का", "रोटी", "पनीर भुर्जी", "मसाला डोसा", "पोहा", "राजमा चावल")
                        } else {
                            listOf("Dal Tadka", "Roti", "Paneer Bhurji", "Masala Dosa", "Poha", "Rajma Chawal")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickMeals.forEach { dish ->
                                FilterChip(
                                    selected = customFoodName.equals(dish, ignoreCase = true),
                                    onClick = {
                                        customFoodName = dish
                                        if (dish.contains("Roti", ignoreCase = true) || dish.contains("रोटी")) {
                                            selectedUnit = "Roti"
                                        } else if (dish.contains("Dosa", ignoreCase = true) || dish.contains("डोसा")) {
                                            selectedUnit = "Piece"
                                        } else {
                                            selectedUnit = "Katori"
                                        }
                                    },
                                    label = { Text(dish, fontSize = 11.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // MERGED QUANTITY & UNIT DROPDOWN
                        MergedQuantityAndUnitSelector(
                            quantity = portionQuantity,
                            onQuantityChange = { portionQuantity = it },
                            selectedUnit = selectedUnit,
                            unitOptions = unitOptions,
                            onUnitSelected = { selectedUnit = it },
                            isHindi = strings.language == AppLanguage.HINDI
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // AI CALCULATED RESULT ACCORDING TO THE MEAL, QUANTITY, AND UNIT SELECTED
                        if (customLiveNutrition != null) {
                            CalculatedMealNutritionCard(
                                mealTitle = customFoodName.trim(),
                                quantity = portionQuantity.ifBlank { "1" },
                                unit = selectedUnit,
                                nutrition = customLiveNutrition,
                                isAiCalculating = isCalculatingAi,
                                isHindi = strings.language == AppLanguage.HINDI
                            )
                        } else {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (strings.language == AppLanguage.HINDI)
                                            "भोजन का नाम, मात्रा और इकाई चुनें — एआई अपने आप कैलोरी, प्रोटीन, वसा और कार्ब्स की गणना करेगा।"
                                        else
                                            "Enter a meal, quantity, and unit above — AI will automatically calculate calories, protein, fat, and carbs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (logModeTab == 0 && selectedFood != null) {
                        viewModel.logMealItem(
                            food = selectedFood,
                            customName = selectedFood!!.name,
                            portionQuantity = qtyFloat,
                            portionUnit = selectedUnit,
                            mealType = mealType,
                            customCalories = null,
                            customProtein = null,
                            customCarbs = null,
                            customFat = null,
                            customFiber = null
                        ) {
                            viewModel.showQuickLogDialog.value = false
                        }
                    } else if (logModeTab == 1 && customFoodName.isNotBlank()) {
                        val calc = customLiveNutrition
                        viewModel.logMealItem(
                            food = null,
                            customName = customFoodName.trim(),
                            portionQuantity = qtyFloat,
                            portionUnit = selectedUnit,
                            mealType = mealType,
                            customCalories = calc?.calories,
                            customProtein = calc?.protein,
                            customCarbs = calc?.carbs,
                            customFat = calc?.fat,
                            customFiber = calc?.fiber
                        ) {
                            viewModel.showQuickLogDialog.value = false
                        }
                    } else {
                        val msg = if (strings.language == AppLanguage.HINDI) {
                            "कृपया कोई भोजन चुनें या नाम दर्ज करें।"
                        } else {
                            "Please select or enter a food item."
                        }
                        viewModel.showMessage(msg)
                    }
                },
                modifier = Modifier.testTag("btn_confirm_log_meal")
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.showQuickLogDialog.value = false }) {
                Text(strings.cancel)
            }
        }
    )
}

/**
 * Merged Quantity + Unit Dropdown selector so users can enter meal quantity and choose a unit
 * from the dropdown in one unified control.
 */
@Composable
private fun MergedQuantityAndUnitSelector(
    quantity: String,
    onQuantityChange: (String) -> Unit,
    selectedUnit: String,
    unitOptions: List<String>,
    onUnitSelected: (String) -> Unit,
    isHindi: Boolean
) {
    var unitMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isHindi) "मात्रा और इकाई (Quantity & Unit)" else "Quantity & Unit",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("merged_quantity_unit_box")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quantity Stepper + Input (Left side of merged field)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1.05f)
                ) {
                    IconButton(
                        onClick = {
                            val current = quantity.toFloatOrNull() ?: 1f
                            if (current > 0.5f) {
                                val next = current - 0.5f
                                onQuantityChange(if (next % 1f == 0f) next.toInt().toString() else next.toString())
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease quantity",
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { input ->
                            if (input.isEmpty() || DECIMAL_INPUT_REGEX.matches(input)) {
                                onQuantityChange(input)
                            }
                        },
                        label = { Text(if (isHindi) "मात्रा" else "Qty", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_portion_quantity")
                    )

                    IconButton(
                        onClick = {
                            val current = quantity.toFloatOrNull() ?: 1f
                            val next = current + 0.5f
                            onQuantityChange(if (next % 1f == 0f) next.toInt().toString() else next.toString())
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase quantity",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Vertical Divider merging Quantity and Unit Dropdown
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                // Unit Dropdown Selector (Right side of merged field)
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .padding(start = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { unitMenuExpanded = true }
                            .testTag("dropdown_portion_unit")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "इकाई (Unit)" else "Unit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedUnit,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select Unit",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = unitMenuExpanded,
                        onDismissRequest = { unitMenuExpanded = false }
                    ) {
                        unitOptions.forEach { unitOption ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = unitOption,
                                        fontWeight = if (unitOption.equals(selectedUnit, ignoreCase = true)) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                },
                                onClick = {
                                    onUnitSelected(unitOption)
                                    unitMenuExpanded = false
                                },
                                modifier = Modifier.testTag("unit_option_$unitOption")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays AI-calculated Calories, Protein, Fat, and Carbs scaled to the selected meal, quantity, and unit.
 */
@Composable
private fun CalculatedMealNutritionCard(
    mealTitle: String,
    quantity: String,
    unit: String,
    nutrition: CalculatedNutrition,
    isAiCalculating: Boolean,
    isHindi: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ai_calculated_nutrition")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isHindi)
                            "$mealTitle • $quantity $unit (${nutrition.calculatedGrams.toInt()}g)"
                        else
                            "$mealTitle • $quantity $unit (${nutrition.calculatedGrams.toInt()}g)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isAiCalculating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isHindi) "एआई गणना" else "AI Calculated",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 2x2 Grid of Calculated Macros: Calories, Protein, Fat, Carbs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatedMacroBox(
                    label = if (isHindi) "कैलोरी (Calories)" else "Calories",
                    value = "${nutrition.calories?.toInt() ?: 0} kcal",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_calories")
                )
                CalculatedMacroBox(
                    label = if (isHindi) "प्रोटीन (Protein)" else "Protein",
                    value = "${nutrition.protein ?: 0f} g",
                    accentColor = Color(0xFF2E7D32),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_protein")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatedMacroBox(
                    label = if (isHindi) "वसा (Fat)" else "Fat",
                    value = "${nutrition.fat ?: 0f} g",
                    accentColor = MindfulTerracotta,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_fat")
                )
                CalculatedMacroBox(
                    label = if (isHindi) "कार्ब्स (Carbs)" else "Carbs",
                    value = "${nutrition.carbs ?: 0f} g",
                    accentColor = MindfulTurmeric,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_carbs")
                )
            }
        }
    }
}

@Composable
private fun CalculatedMacroBox(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

