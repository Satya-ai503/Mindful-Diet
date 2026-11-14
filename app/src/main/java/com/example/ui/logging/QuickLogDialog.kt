package com.example.ui.logging

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.FoodEntity
import com.example.domain.NutritionCalculator
import com.example.ui.MainViewModel
import com.example.ui.components.MacroPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLogDialog(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val allFoods by viewModel.allFoods.collectAsState()
    val preselectedMealType by viewModel.quickLogPreselectedMealType.collectAsState()

    var mealType by remember { mutableStateOf(preselectedMealType) }
    var selectedFood by remember { mutableStateOf<FoodEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Grain", "Dal/Pulse", "Vegetable/Sabzi", "Dairy", "Breakfast", "Snack", "Other")
    var logModeTab by remember { mutableIntStateOf(0) } // 0 = From Database, 1 = Manual Entry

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

    // Portion inputs
    var portionQuantity by remember { mutableStateOf("1") }
    val householdUnits = listOf("Katori", "Roti", "Piece", "Cup", "Spoon", "Gram")
    var selectedUnit by remember { mutableStateOf("Katori") }

    // Manual custom inputs
    var customFoodName by remember { mutableStateOf("") }
    var customCalories by remember { mutableStateOf("") }
    var customProtein by remember { mutableStateOf("") }
    var customCarbs by remember { mutableStateOf("") }
    var customFat by remember { mutableStateOf("") }
    var customFiber by remember { mutableStateOf("") }

    val qtyFloat = portionQuantity.toFloatOrNull() ?: 1f

    // Live calculated nutrition
    val liveNutrition = remember(selectedFood, qtyFloat, selectedUnit) {
        if (selectedFood != null) {
            NutritionCalculator.calculateNutrition(selectedFood!!, qtyFloat, selectedUnit)
        } else {
            null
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
                // Non-scroll parent column so LazyColumn receives full touch/scroll gestures
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Meal Type selector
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

                    // Mode Tabs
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

                    // Search food input with clear button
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

                    // Category Filter Chips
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
                            text = if (strings.language == com.example.ui.i18n.AppLanguage.HINDI)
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
                                            selectedUnit = food.defaultUnit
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
                // PORTION CONFIRMATION OR MANUAL CUSTOM ENTRY
                // Scrollable container for smaller devices and soft keyboards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Meal Type selector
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

                    Spacer(modifier = Modifier.height(12.dp))

                    if (logModeTab == 0 && selectedFood != null) {
                        // SELECTED FOOD CARD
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

                        // PORTION CONTROLS (HOUSEHOLD MEASURES)
                        Text(strings.portionQuantityMeasurement, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    val current = portionQuantity.toFloatOrNull() ?: 1f
                                    if (current > 0.5f) portionQuantity = "${current - 0.5f}".removeSuffix(".0")
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease portion")
                            }

                            OutlinedTextField(
                                value = portionQuantity,
                                onValueChange = { portionQuantity = it },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.width(90.dp).testTag("input_portion_quantity")
                            )

                            IconButton(
                                onClick = {
                                    val current = portionQuantity.toFloatOrNull() ?: 1f
                                    portionQuantity = "${current + 0.5f}".removeSuffix(".0")
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase portion")
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            householdUnits.forEach { unit ->
                                FilterChip(
                                    selected = selectedUnit.equals(unit, ignoreCase = true),
                                    onClick = { selectedUnit = unit },
                                    label = { Text(unit, fontSize = 11.sp) }
                                )
                            }
                        }

                        // LIVE NUTRITION RECALCULATION
                        if (liveNutrition != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${strings.estimatedNutritionFor} ${portionQuantity} ${selectedUnit} (${liveNutrition.calculatedGrams.toInt()}g):",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroPill(
                                            label = strings.calories,
                                            value = if (liveNutrition.calories != null) "${liveNutrition.calories.toInt()} kcal" else strings.unknown,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        MacroPill(
                                            label = strings.protein,
                                            value = if (liveNutrition.protein != null) "${liveNutrition.protein}g" else strings.unknown,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        MacroPill(
                                            label = strings.carbs,
                                            value = if (liveNutrition.carbs != null) "${liveNutrition.carbs}g" else strings.unknown,
                                            color = MindfulTurmeric
                                        )
                                        MacroPill(
                                            label = strings.fat,
                                            value = if (liveNutrition.fat != null) "${liveNutrition.fat}g" else strings.unknown,
                                            color = MindfulTerracotta
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // MANUAL CUSTOM ENTRY
                        OutlinedTextField(
                            value = customFoodName,
                            onValueChange = { customFoodName = it },
                            label = { Text(strings.mealOrDishName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_custom_food_name")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = portionQuantity,
                                onValueChange = { portionQuantity = it },
                                label = { Text(strings.qtyLabel) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = selectedUnit,
                                onValueChange = { selectedUnit = it },
                                label = { Text(strings.unitLabel) },
                                modifier = Modifier.weight(1.5f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customCalories,
                                onValueChange = { customCalories = it },
                                label = { Text(strings.caloriesKcalLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customProtein,
                                onValueChange = { customProtein = it },
                                label = { Text(strings.proteinGLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customCarbs,
                                onValueChange = { customCarbs = it },
                                label = { Text(strings.carbsGLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customFat,
                                onValueChange = { customFat = it },
                                label = { Text(strings.fatGLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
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
                        viewModel.logMealItem(
                            food = null,
                            customName = customFoodName,
                            portionQuantity = qtyFloat,
                            portionUnit = selectedUnit,
                            mealType = mealType,
                            customCalories = customCalories.toFloatOrNull(),
                            customProtein = customProtein.toFloatOrNull(),
                            customCarbs = customCarbs.toFloatOrNull(),
                            customFat = customFat.toFloatOrNull(),
                            customFiber = customFiber.toFloatOrNull()
                        ) {
                            viewModel.showQuickLogDialog.value = false
                        }
                    } else {
                        val msg = if (strings.language == com.example.ui.i18n.AppLanguage.HINDI) {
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
