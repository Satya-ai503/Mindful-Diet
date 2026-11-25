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
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.domain.CalculatedNutrition
import com.example.domain.LocalDateUtils
import com.example.domain.MealCategory
import com.example.domain.MealInputValidator
import com.example.domain.MoveConflictStrategy
import com.example.domain.MoveContainerResult
import com.example.domain.NutritionCalculator
import com.example.domain.ai.AiMealNutritionEstimate
import com.example.ui.MainViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MindfulTerracotta
import com.example.ui.theme.MindfulTurmeric
import kotlinx.coroutines.delay
import java.util.UUID

private val DECIMAL_INPUT_REGEX = Regex("^\\d*\\.?\\d*$")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLogDialog(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == AppLanguage.HINDI
    val allFoods by viewModel.allFoods.collectAsStateWithLifecycle()
    val preselectedMealType by viewModel.quickLogPreselectedMealType.collectAsStateWithLifecycle()
    val targetDate by viewModel.quickLogTargetDate.collectAsStateWithLifecycle()
    val prefill by viewModel.mealEditorPrefill.collectAsStateWithLifecycle()
    val canonicalContainers by viewModel.canonicalDayContainers.collectAsStateWithLifecycle()
    val isWriteInFlight by viewModel.isMealWriteInFlight.collectAsStateWithLifecycle()

    var selectedCategory by remember(preselectedMealType) {
        mutableStateOf(MealCategory.normalize(preselectedMealType))
    }
    var selectedFood by remember(prefill) { mutableStateOf(prefill?.food) }
    var editingItem by remember(prefill) { mutableStateOf(prefill?.editingItem) }
    var searchQuery by remember { mutableStateOf("") }
    var foodDbCategory by remember { mutableStateOf("All") }
    val dbCategories = remember { listOf("All", "Grain", "Dal/Pulse", "Vegetable/Sabzi", "Dairy", "Breakfast", "Snack", "Other") }
    var logModeTab by remember(prefill) {
        mutableIntStateOf(
            when {
                prefill?.editingItem != null -> 1
                prefill?.food != null -> 0
                prefill != null && prefill!!.customName.isNotBlank() -> 1
                else -> 0
            }
        )
    }

    // Active canonical container for (user, targetDate, selectedCategory)
    val activeContainer = remember(canonicalContainers, selectedCategory, targetDate) {
        canonicalContainers.firstOrNull {
            it.category == selectedCategory && it.dateString == targetDate
        }
    }

    // Unified Quantity & Unit state (strictly validated; draft preserved on error)
    var portionQuantity by remember(prefill) {
        val initQty = prefill?.editingItem?.portionQuantity ?: prefill?.portionQuantity ?: 1f
        mutableStateOf(if (initQty % 1f == 0f) initQty.toInt().toString() else initQty.toString())
    }
    val unitOptions = NutritionCalculator.STANDARD_UNIT_OPTIONS
    var selectedUnit by remember(prefill) {
        mutableStateOf(
            prefill?.editingItem?.portionUnit
                ?: prefill?.portionUnit
                ?: prefill?.food?.defaultUnit?.ifBlank { "Katori" }
                ?: "Katori"
        )
    }

    // Custom/Prefilled entry state
    var customFoodName by remember(prefill) {
        mutableStateOf(prefill?.editingItem?.foodName ?: prefill?.customName ?: "")
    }
    var prefilledCalories by remember(prefill) { mutableStateOf(prefill?.editingItem?.calories ?: prefill?.calories) }
    var prefilledProtein by remember(prefill) { mutableStateOf(prefill?.editingItem?.protein ?: prefill?.protein) }
    var prefilledCarbs by remember(prefill) { mutableStateOf(prefill?.editingItem?.carbs ?: prefill?.carbs) }
    var prefilledFat by remember(prefill) { mutableStateOf(prefill?.editingItem?.fat ?: prefill?.fat) }
    var prefilledFiber by remember(prefill) { mutableStateOf(prefill?.editingItem?.fiber ?: prefill?.fiber) }
    val prefilledBaseQty = remember(prefill) {
        (prefill?.editingItem?.portionQuantity ?: prefill?.portionQuantity ?: 1f).coerceAtLeast(0.01f)
    }
    val hasExplicitPrefillNutrients = remember(prefill) {
        val p = prefill
        val e = p?.editingItem
        (e != null) || (p != null && (p.calories != null || p.protein != null || p.carbs != null || p.fat != null))
    }

    var aiEstimate by remember { mutableStateOf<AiMealNutritionEstimate?>(null) }
    var isCalculatingAi by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
    var draftMutationId by remember(prefill, selectedCategory, targetDate) {
        mutableStateOf(UUID.randomUUID().toString())
    }

    // Confirmation dialogs for destructive & occupied-destination move actions
    var itemPendingDelete by remember { mutableStateOf<MealLogEntity?>(null) }
    var showDeleteMealConfirm by remember { mutableStateOf(false) }
    var showMoveMealDialog by remember { mutableStateOf(false) }
    var pendingMergeMove by remember { mutableStateOf<MoveContainerResult.ConflictRequiresConfirmation?>(null) }

    val validatedQty = remember(portionQuantity) {
        MealInputValidator.validatePortionQuantity(portionQuantity)
    }
    val validQtyOrNull = validatedQty.getOrNull()

    val filteredFoods = remember(allFoods, searchQuery, foodDbCategory) {
        allFoods.filter { food ->
            val matchesCategory = foodDbCategory == "All" || food.category.equals(foodDbCategory, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                food.name.contains(searchQuery, ignoreCase = true) ||
                food.regionalNames.contains(searchQuery, ignoreCase = true) ||
                food.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    // Automatically refine custom meal estimate when not using explicit prefill/edit nutrients
    LaunchedEffect(customFoodName, allFoods, hasExplicitPrefillNutrients, editingItem) {
        if (hasExplicitPrefillNutrients || editingItem != null) {
            isCalculatingAi = false
            return@LaunchedEffect
        }
        val trimmed = customFoodName.trim()
        if (trimmed.isBlank()) {
            aiEstimate = null
            isCalculatingAi = false
            return@LaunchedEffect
        }
        aiEstimate = NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
        isCalculatingAi = true
        delay(350L)
        aiEstimate = viewModel.estimateCustomMealNutrition(trimmed)
        isCalculatingAi = false
    }

    val databaseLiveNutrition = remember(selectedFood, validQtyOrNull, selectedUnit) {
        val qty = validQtyOrNull ?: return@remember null
        selectedFood?.let { food ->
            NutritionCalculator.calculateNutrition(food, qty, selectedUnit)
        }
    }

    val customLiveNutrition = remember(
        aiEstimate,
        customFoodName,
        validQtyOrNull,
        selectedUnit,
        allFoods,
        hasExplicitPrefillNutrients,
        prefilledCalories,
        prefilledProtein,
        prefilledCarbs,
        prefilledFat,
        prefilledFiber,
        prefilledBaseQty
    ) {
        val qty = validQtyOrNull ?: return@remember null
        val trimmed = customFoodName.trim()
        if (trimmed.isBlank()) return@remember null
        if (hasExplicitPrefillNutrients) {
            val factor = qty / prefilledBaseQty
            CalculatedNutrition(
                calculatedGrams = NutritionCalculator.calculateGrams(null, qty, selectedUnit),
                calories = prefilledCalories?.let { it * factor },
                protein = prefilledProtein?.let { it * factor },
                carbs = prefilledCarbs?.let { it * factor },
                fat = prefilledFat?.let { it * factor },
                fiber = prefilledFiber?.let { it * factor }
            )
        } else {
            val est = aiEstimate ?: NutritionCalculator.estimateBaselineMealNutrition(trimmed, allFoods)
            NutritionCalculator.calculateFromEstimate(est, qty, selectedUnit)
        }
    }

    val friendlyDate = remember(targetDate, strings.language) {
        LocalDateUtils.formatFriendlyLocalDate(targetDate, strings.language)
    }

    AlertDialog(
        onDismissRequest = { viewModel.closeCanonicalMealEditor() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingItem != null) {
                            if (isHindi) "भोजन आइटम संपादित करें" else "Edit Meal Item"
                        } else {
                            strings.quickLogTitle
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "$friendlyDate ($targetDate)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(
                    onClick = { viewModel.closeCanonicalMealEditor() },
                    modifier = Modifier.testTag("btn_close_meal_editor")
                ) {
                    Icon(Icons.Default.Close, contentDescription = strings.close)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Canonical Category Selector (disabled while editing an existing item so category doesn't silently change)
                if (editingItem == null) {
                    Text(
                        text = strings.selectMealType,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MealCategory.ALL_IN_ORDER.forEach { cat ->
                            val displayType = localizeMealCategory(cat, strings)
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    inlineError = null
                                },
                                label = { Text(displayType, fontSize = 12.sp) },
                                modifier = Modifier.testTag("chip_meal_cat_${cat.storageName}")
                            )
                        }
                    }
                }

                // Existing Canonical Meal Container Preview (1 canonical container per user/date/category)
                if (activeContainer != null && activeContainer.hasRecord && editingItem == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("canonical_container_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isHindi) {
                                        "${localizeMealCategory(selectedCategory, strings)} में दर्ज (${activeContainer.confirmedItems.size})"
                                    } else {
                                        "In ${localizeMealCategory(selectedCategory, strings)} (${activeContainer.confirmedItems.size})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { showMoveMealDialog = true },
                                        modifier = Modifier.testTag("btn_move_canonical_meal")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.DriveFileMove,
                                            contentDescription = strings.moveMealBtn,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(if (isHindi) "बदलें" else "Move", fontSize = 11.sp)
                                    }
                                    TextButton(
                                        onClick = { showDeleteMealConfirm = true },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.testTag("btn_delete_canonical_meal")
                                    ) {
                                        Text(strings.delete, fontSize = 11.sp)
                                    }
                                }
                            }
                            activeContainer.confirmedItems.forEach { existing ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = existing.foodName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatQty(existing.portionQuantity)} ${existing.portionUnit} • ${existing.calories?.toInt()?.let { "$it kcal" } ?: strings.unknown}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingItem = existing
                                                customFoodName = existing.foodName
                                                portionQuantity = formatQty(existing.portionQuantity)
                                                selectedUnit = existing.portionUnit
                                                prefilledCalories = existing.calories
                                                prefilledProtein = existing.protein
                                                prefilledCarbs = existing.carbs
                                                prefilledFat = existing.fat
                                                prefilledFiber = existing.fiber
                                                logModeTab = 1
                                                inlineError = null
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("btn_edit_item_${existing.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "${strings.edit} ${existing.foodName}",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { itemPendingDelete = existing },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("btn_remove_item_${existing.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "${strings.delete} ${existing.foodName}",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Validation / Mutation Failure Banner (Draft preserved!)
                if (!inlineError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meal_editor_inline_error")
                    ) {
                        Text(
                            text = inlineError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Mode Tabs (hidden when editing an existing item)
                if (editingItem == null) {
                    TabRow(
                        selectedTabIndex = logModeTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Tab(
                            selected = logModeTab == 0,
                            onClick = {
                                logModeTab = 0
                                inlineError = null
                            },
                            text = { Text(strings.foodDatabaseTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = logModeTab == 1,
                            onClick = {
                                logModeTab = 1
                                inlineError = null
                            },
                            text = { Text(strings.manualEntryTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                if (logModeTab == 0 && selectedFood == null && editingItem == null) {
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        dbCategories.forEach { cat ->
                            val displayCat = if (cat == "Other") strings.otherLabel else AppLocalizer.localizeCategory(cat, strings.language)
                            FilterChip(
                                selected = foodDbCategory == cat,
                                onClick = {
                                    if (cat == "Other") {
                                        logModeTab = 1
                                    } else {
                                        foodDbCategory = cat
                                    }
                                },
                                label = { Text(displayCat, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (filteredFoods.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) strings.noItemsFoundCategory else "${strings.noItemsFoundQuery} \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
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
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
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
                                            inlineError = null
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
                                            "${food.caloriesPer100g?.toInt()?.let { "$it kcal/100g" } ?: strings.unknown}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (logModeTab == 0 && selectedFood != null && editingItem == null) {
                    val food = selectedFood!!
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
                                Text(food.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    "${food.category} • ${food.dataSource}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            TextButton(onClick = { selectedFood = null }) {
                                Text(strings.changeBtn)
                            }
                        }
                    }

                    MergedQuantityAndUnitSelector(
                        quantity = portionQuantity,
                        onQuantityChange = {
                            portionQuantity = it
                            inlineError = null
                        },
                        selectedUnit = selectedUnit,
                        unitOptions = unitOptions,
                        onUnitSelected = { selectedUnit = it },
                        isHindi = isHindi,
                        errorText = validatedQty.exceptionOrNull()?.message
                    )

                    if (databaseLiveNutrition != null) {
                        CalculatedMealNutritionCard(
                            mealTitle = food.name,
                            quantity = portionQuantity,
                            unit = selectedUnit,
                            nutrition = databaseLiveNutrition,
                            sourceLabel = food.dataSource,
                            servingBasis = "per 100g scaled",
                            isAiCalculating = false,
                            isHindi = isHindi
                        )
                    }
                } else {
                    // Manual / Prefilled / Edit Item Flow
                    OutlinedTextField(
                        value = customFoodName,
                        onValueChange = {
                            customFoodName = it
                            inlineError = null
                        },
                        label = { Text(strings.mealOrDishName) },
                        placeholder = {
                            Text(
                                if (isHindi) "जैसे: दाल तड़का, पनीर टिक्का, मसाला डोसा..."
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

                    MergedQuantityAndUnitSelector(
                        quantity = portionQuantity,
                        onQuantityChange = {
                            portionQuantity = it
                            inlineError = null
                        },
                        selectedUnit = selectedUnit,
                        unitOptions = unitOptions,
                        onUnitSelected = { selectedUnit = it },
                        isHindi = isHindi,
                        errorText = validatedQty.exceptionOrNull()?.message
                    )

                    if (customLiveNutrition != null) {
                        CalculatedMealNutritionCard(
                            mealTitle = customFoodName.trim(),
                            quantity = portionQuantity,
                            unit = selectedUnit,
                            nutrition = customLiveNutrition,
                            sourceLabel = editingItem?.nutritionSource ?: prefill?.nutritionSource ?: if (isHindi) "एआई / ICMR अनुमान" else "AI / ICMR Estimate",
                            servingBasis = editingItem?.servingBasis ?: prefill?.servingBasis ?: "per serving",
                            isAiCalculating = isCalculatingAi,
                            isHindi = isHindi
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isWriteInFlight,
                onClick = {
                    val qtyResult = MealInputValidator.validatePortionQuantity(portionQuantity)
                    val qty = qtyResult.getOrElse { err ->
                        inlineError = err.message ?: "Enter a valid positive quantity."
                        return@Button
                    }

                    val activeEdit = editingItem
                    if (activeEdit != null) {
                        val trimmedName = customFoodName.trim()
                        if (trimmedName.isEmpty()) {
                            inlineError = if (isHindi) "कृपया भोजन का नाम दर्ज करें।" else "Please enter a food name."
                            return@Button
                        }
                        val calc = customLiveNutrition
                        viewModel.editMealItem(
                            item = activeEdit,
                            newName = trimmedName,
                            newQuantity = qty,
                            newUnit = selectedUnit,
                            newCalories = calc?.calories,
                            newProtein = calc?.protein,
                            newCarbs = calc?.carbs,
                            newFat = calc?.fat,
                            newFiber = calc?.fiber,
                            newGrams = calc?.calculatedGrams ?: NutritionCalculator.calculateGrams(null, qty, selectedUnit)
                        ) { ok, errMsg ->
                            if (ok) {
                                viewModel.closeCanonicalMealEditor()
                            } else {
                                inlineError = errMsg ?: "Could not update item. Your changes are preserved."
                            }
                        }
                    } else if (logModeTab == 0 && selectedFood != null) {
                        val food = selectedFood!!
                        viewModel.logMealItem(
                            food = food,
                            customName = food.name,
                            portionQuantity = qty,
                            portionUnit = selectedUnit,
                            mealType = selectedCategory.storageName,
                            customCalories = null,
                            customProtein = null,
                            customCarbs = null,
                            customFat = null,
                            customFiber = null,
                            targetDate = targetDate,
                            nutritionSource = food.dataSource,
                            servingBasis = "per 100g scaled",
                            clientMutationId = draftMutationId,
                            expectedRevision = activeContainer?.container?.revision,
                            onFailure = { msg -> inlineError = msg }
                        ) {
                            viewModel.closeCanonicalMealEditor()
                        }
                    } else if (logModeTab == 1 && customFoodName.isNotBlank()) {
                        val calc = customLiveNutrition
                        viewModel.logMealItem(
                            food = null,
                            customName = customFoodName.trim(),
                            portionQuantity = qty,
                            portionUnit = selectedUnit,
                            mealType = selectedCategory.storageName,
                            customCalories = calc?.calories,
                            customProtein = calc?.protein,
                            customCarbs = calc?.carbs,
                            customFat = calc?.fat,
                            customFiber = calc?.fiber,
                            targetDate = targetDate,
                            nutritionSource = prefill?.nutritionSource ?: "AI / ICMR Estimate",
                            servingBasis = prefill?.servingBasis ?: "per serving",
                            clientMutationId = draftMutationId,
                            expectedRevision = activeContainer?.container?.revision,
                            onFailure = { msg -> inlineError = msg }
                        ) {
                            viewModel.closeCanonicalMealEditor()
                        }
                    } else {
                        inlineError = if (isHindi) {
                            "कृपया कोई भोजन चुनें या नाम दर्ज करें।"
                        } else {
                            "Please select a food from the database or enter a dish name."
                        }
                    }
                },
                modifier = Modifier.testTag("btn_confirm_log_meal")
            ) {
                if (isWriteInFlight) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (editingItem != null) strings.saveChanges else strings.confirm)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.closeCanonicalMealEditor() }) {
                Text(strings.cancel)
            }
        }
    )

    // Confirm Item Removal Dialog
    itemPendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text(if (isHindi) "आइटम हटाएं?" else "Remove Meal Item?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isHindi) {
                        "क्या आप ${item.foodName} को ${localizeMealCategory(selectedCategory, strings)} से हटाना चाहते हैं?"
                    } else {
                        "Remove \"${item.foodName}\" from ${localizeMealCategory(selectedCategory, strings)}? Confirmed totals will update immediately."
                    }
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

    // Confirm Entire Meal Container Deletion Dialog
    if (showDeleteMealConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteMealConfirm = false },
            title = { Text(strings.deleteMealBtn, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isHindi) {
                        "क्या आप $friendlyDate के ${localizeMealCategory(selectedCategory, strings)} के सभी आइटम स्थायी रूप से हटाना चाहते हैं?"
                    } else {
                        "Delete the entire ${localizeMealCategory(selectedCategory, strings)} record for $friendlyDate? All items inside it will be removed."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMealContainer(targetDate, selectedCategory)
                        showDeleteMealConfirm = false
                        viewModel.closeCanonicalMealEditor()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_delete_meal_container")
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteMealConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Move Meal Container to Another Date/Category Dialog
    if (showMoveMealDialog) {
        val recentDates = remember { LocalDateUtils.lastNDaysLocalDates(7) }
        var destDate by remember { mutableStateOf(targetDate) }
        var destCategory by remember { mutableStateOf(selectedCategory) }

        AlertDialog(
            onDismissRequest = { showMoveMealDialog = false },
            title = { Text(strings.moveMealBtn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isHindi) "लक्ष्य तिथि चुनें:" else "Destination date:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        recentDates.forEach { d ->
                            FilterChip(
                                selected = destDate == d,
                                onClick = { destDate = d },
                                label = { Text(LocalDateUtils.formatShortAxisDate(d, LocalDateUtils.todayLocalDate(), strings.language), fontSize = 11.sp) }
                            )
                        }
                    }
                    Text(
                        text = if (isHindi) "लक्ष्य श्रेणी चुनें:" else "Destination category:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MealCategory.ALL_IN_ORDER.forEach { cat ->
                            FilterChip(
                                selected = destCategory == cat,
                                onClick = { destCategory = cat },
                                label = { Text(localizeMealCategory(cat, strings), fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = destDate != targetDate || destCategory != selectedCategory,
                    onClick = {
                        viewModel.moveMealContainer(
                            sourceDate = targetDate,
                            sourceCategory = selectedCategory,
                            targetDate = destDate,
                            targetCategory = destCategory,
                            strategy = MoveConflictStrategy.ABORT_IF_OCCUPIED
                        ) { res ->
                            when (res) {
                                is MoveContainerResult.Moved -> {
                                    showMoveMealDialog = false
                                    viewModel.closeCanonicalMealEditor()
                                }
                                is MoveContainerResult.ConflictRequiresConfirmation -> {
                                    showMoveMealDialog = false
                                    pendingMergeMove = res
                                }
                                is MoveContainerResult.StaleRevision -> {
                                    showMoveMealDialog = false
                                    inlineError = if (isHindi) "यह रिकॉर्ड बदल गया है; कृपया पुनः प्रयास करें।" else "This meal record was updated; please review and retry."
                                }
                                is MoveContainerResult.Error -> {
                                    showMoveMealDialog = false
                                    inlineError = res.message
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_move_meal")
                ) {
                    Text(strings.moveMealBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMoveMealDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Explicit Occupied-Destination Conflict Resolution (Merge vs Cancel — never silently overwrite/duplicate)
    pendingMergeMove?.let { conflict ->
        AlertDialog(
            onDismissRequest = { pendingMergeMove = null },
            title = {
                Text(
                    if (isHindi) "गंतव्य में पहले से भोजन दर्ज है" else "Destination Already Has a Meal",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isHindi) {
                        "${conflict.destination.dateString} के ${localizeMealCategory(conflict.destination.category, strings)} में पहले से ${conflict.destination.confirmedItems.size} आइटम हैं। क्या आप ${conflict.source.confirmedItems.size} आइटम को एक ही रिकॉर्ड में मिलाना चाहते हैं?"
                    } else {
                        "${localizeMealCategory(conflict.destination.category, strings)} on ${conflict.destination.dateString} already has ${conflict.destination.confirmedItems.size} confirmed item(s). Would you like to merge your ${conflict.source.confirmedItems.size} item(s) into that single meal record, or cancel?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.moveMealContainer(
                            sourceDate = targetDate,
                            sourceCategory = selectedCategory,
                            targetDate = conflict.destination.dateString,
                            targetCategory = conflict.destination.category,
                            strategy = MoveConflictStrategy.MERGE_INTO_DESTINATION
                        ) { res ->
                            pendingMergeMove = null
                            if (res is MoveContainerResult.Moved) {
                                viewModel.closeCanonicalMealEditor()
                            } else if (res is MoveContainerResult.Error) {
                                inlineError = res.message
                            } else if (res is MoveContainerResult.StaleRevision) {
                                inlineError = if (isHindi) "रिकॉर्ड बदल गया है; कृपया पुनः प्रयास करें।" else "Record changed concurrently; please retry."
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_merge_meal")
                ) {
                    Text(strings.mergeMealsBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMergeMove = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun localizeMealCategory(cat: MealCategory, strings: com.example.ui.i18n.AppStrings): String = when (cat) {
    MealCategory.BREAKFAST -> strings.breakfast
    MealCategory.LUNCH -> strings.lunch
    MealCategory.DINNER -> strings.dinner
    MealCategory.SNACKS -> strings.snack
}

private fun formatQty(q: Float): String = if (q % 1f == 0f) q.toInt().toString() else q.toString()

@Composable
private fun MergedQuantityAndUnitSelector(
    quantity: String,
    onQuantityChange: (String) -> Unit,
    selectedUnit: String,
    unitOptions: List<String>,
    onUnitSelected: (String) -> Unit,
    isHindi: Boolean,
    errorText: String? = null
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
            border = BorderStroke(
                1.dp,
                if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
            ),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1.05f)
                ) {
                    IconButton(
                        onClick = {
                            val current = quantity.toFloatOrNull() ?: 1f
                            if (current > 0.5f) {
                                val next = current - 0.5f
                                onQuantityChange(formatQty(next))
                            }
                        },
                        modifier = Modifier.size(40.dp)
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
                        isError = errorText != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_portion_quantity")
                    )

                    IconButton(
                        onClick = {
                            val current = quantity.toFloatOrNull() ?: 0.5f
                            val next = current + 0.5f
                            onQuantityChange(formatQty(next))
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase quantity",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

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
        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CalculatedMealNutritionCard(
    mealTitle: String,
    quantity: String,
    unit: String,
    nutrition: CalculatedNutrition,
    sourceLabel: String,
    servingBasis: String,
    isAiCalculating: Boolean,
    isHindi: Boolean
) {
    val unknownText = if (isHindi) "अज्ञात" else "Unknown"
    val hasPartial = nutrition.calories == null || nutrition.protein == null || nutrition.carbs == null || nutrition.fat == null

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = "$mealTitle • $quantity $unit (${nutrition.calculatedGrams.toInt()}g)",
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
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatedMacroBox(
                    label = if (isHindi) "कैलोरी" else "Calories",
                    value = nutrition.calories?.let { "${it.toInt()} kcal" } ?: unknownText,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_calories")
                )
                CalculatedMacroBox(
                    label = if (isHindi) "प्रोटीन" else "Protein",
                    value = nutrition.protein?.let { "${"%.1f".format(it)} g" } ?: unknownText,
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
                    value = nutrition.fat?.let { "${"%.1f".format(it)} g" } ?: unknownText,
                    accentColor = MindfulTerracotta,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_fat")
                )
                CalculatedMacroBox(
                    label = if (isHindi) "कार्ब्स" else "Carbs",
                    value = nutrition.carbs?.let { "${"%.1f".format(it)} g" } ?: unknownText,
                    accentColor = MindfulTurmeric,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_meal_carbs")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Text(
                text = if (hasPartial) {
                    if (isHindi) "आधार: $servingBasis • कुछ पोषक तत्व अज्ञात हैं (शून्य नहीं)"
                    else "Basis: $servingBasis • Missing nutrients are Unknown, not zero"
                } else {
                    if (isHindi) "आधार: $servingBasis" else "Basis: $servingBasis"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}
