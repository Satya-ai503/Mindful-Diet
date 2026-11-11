package com.example.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.NutritionCalculator
import com.example.ui.MainViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val profile by viewModel.currentUserProfile.collectAsState()

    var currentStep by remember { mutableIntStateOf(1) } // 1 to 8

    var customInputDialogType by remember { mutableStateOf<CustomInputDialogType?>(null) }
    var customInputText by remember { mutableStateOf("") }

    // Step 1: Goals (up to 3, at least one non-weight related)
    val availableGoals = listOf(
        "Balanced eating",
        "Weight management",
        "Better meal planning",
        "Improved dietary variety",
        "Healthy eating habits"
    )
    var selectedGoals by remember(profile) {
        mutableStateOf(
            profile?.goals?.split(",")?.filter { it.isNotBlank() } ?: listOf("Balanced eating", "Healthy eating habits")
        )
    }

    // Step 2: Dietary Preferences
    val dietaryPatterns = listOf("Vegetarian", "Vegan", "Jain", "Eggetarian", "Non-vegetarian")
    var selectedDietaryPattern by remember(profile) {
        mutableStateOf(profile?.dietaryPattern ?: "Vegetarian")
    }

    val regionalCuisines = listOf(
        "North Indian", "South Indian", "East Indian", "West Indian",
        "Odia", "Bengali", "Punjabi", "Gujarati", "Maharashtrian"
    )
    var selectedRegions by remember(profile) {
        mutableStateOf(
            profile?.regionalPreferences?.split(",")?.filter { it.isNotBlank() } ?: listOf("North Indian", "South Indian")
        )
    }

    val spiceLevels = listOf("Mild", "Medium", "Spicy")
    var selectedSpice by remember(profile) {
        mutableStateOf(profile?.spiceLevel ?: "Medium")
    }

    // Step 3: Optional Body Information
    val initialFtIn = remember(profile) { NutritionCalculator.cmToFeetInches(profile?.heightCm) }
    var ageStr by remember(profile) { mutableStateOf(profile?.age?.toString() ?: "") }
    var heightFeetStr by remember(profile) { mutableStateOf(initialFtIn.first) }
    var heightInchesStr by remember(profile) { mutableStateOf(initialFtIn.second) }
    var weightStr by remember(profile) { mutableStateOf(profile?.weightKg?.toString() ?: "") }

    // Step 4: Activity & Habits
    val activityLevels = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
    var selectedActivity by remember(profile) {
        mutableStateOf(profile?.activityLevel ?: "Lightly Active")
    }
    var stepTargetStr by remember(profile) {
        mutableStateOf(profile?.dailyStepTarget?.toString() ?: "8000")
    }
    var waterTargetStr by remember(profile) {
        mutableStateOf(profile?.dailyWaterTargetMl?.toString() ?: "2500")
    }

    // Step 5: Allergies & Restrictions
    val standardAllergies = listOf("Peanuts", "Tree nuts", "Dairy", "Gluten", "Soy", "Mustard", "Sesame", "Egg")
    var selectedAllergies by remember(profile) {
        mutableStateOf(profile?.allergies?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
    }

    val standardExclusions = listOf("Onion", "Garlic", "Refined sugar", "Deep fried", "High sodium")
    var selectedExclusions by remember(profile) {
        mutableStateOf(profile?.exclusions?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
    }

    // Step 6: Pantry & Kitchen Equipment
    val suggestedIngredients = listOf(
        "Atta", "Rice", "Moong Dal", "Toor Dal", "Chana", "Paneer",
        "Mustard Oil", "Ghee", "Turmeric", "Cumin", "Ginger", "Curd", "Salt"
    )
    var confirmedPantry by remember(profile) {
        mutableStateOf(
            profile?.confirmedPantry?.split(",")?.filter { it.isNotBlank() }
                ?: listOf("Atta", "Rice", "Moong Dal", "Turmeric", "Ghee", "Salt")
        )
    }

    val availableCookware = listOf(
        "Kadai", "Tawa", "Pressure Cooker", "Mixer Grinder", "Tadka Pan", "Steamer"
    )
    var confirmedEquipment by remember(profile) {
        mutableStateOf(
            profile?.confirmedEquipment?.split(",")?.filter { it.isNotBlank() }
                ?: listOf("Kadai", "Tawa", "Pressure Cooker")
        )
    }

    // Step 7 & 8: Nutrition Calculation
    val ageVal = ageStr.toIntOrNull()
    val heightVal = NutritionCalculator.feetInchesToCm(heightFeetStr, heightInchesStr)
    val weightVal = weightStr.toFloatOrNull()
    val calorieCalc = NutritionCalculator.estimateDailyCalorieNeed(
        age = ageVal,
        heightCm = heightVal,
        weightKg = weightVal,
        activityLevel = selectedActivity,
        goals = selectedGoals.joinToString(",")
    )
    var approveCalorieTarget by remember { mutableStateOf(true) }

    fun buildUpdatedProfile(complete: Boolean) {
        val current = profile ?: return
        val targetCalories = if (approveCalorieTarget && calorieCalc.isAvailable) calorieCalc.estimatedCalories else null
        val updated = current.copy(
            goals = selectedGoals.joinToString(","),
            dietaryPattern = selectedDietaryPattern,
            regionalPreferences = selectedRegions.joinToString(","),
            spiceLevel = selectedSpice,
            age = ageVal,
            heightCm = heightVal,
            weightKg = weightVal,
            activityLevel = selectedActivity,
            dailyStepTarget = stepTargetStr.toIntOrNull() ?: 8000,
            dailyWaterTargetMl = waterTargetStr.toIntOrNull() ?: 2500,
            allergies = selectedAllergies.joinToString(","),
            exclusions = selectedExclusions.joinToString(","),
            confirmedPantry = confirmedPantry.joinToString(","),
            confirmedEquipment = confirmedEquipment.joinToString(","),
            targetCalories = targetCalories
        )
        viewModel.updateProfile(updated, completeOnboarding = complete)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Stepper Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (currentStep > 1) {
                    IconButton(
                        onClick = { currentStep-- },
                        modifier = Modifier.testTag("btn_onboarding_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Step")
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.stepOf.format(currentStep),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { currentStep / 8f },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                TextButton(
                    onClick = {
                        buildUpdatedProfile(complete = true)
                    },
                    modifier = Modifier.testTag("btn_onboarding_skip")
                ) {
                    Text(
                        text = strings.skipBtn,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Step Content Scrollable
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentStep) {
                    1 -> {
                        // STEP 1: WELLNESS GOALS
                        Text(
                            text = strings.step1Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.step1Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        availableGoals.forEach { goal ->
                            val isSelected = selectedGoals.contains(goal)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                ),
                                border = if (isSelected) null else CardDefaults.outlinedCardBorder(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clickable {
                                        selectedGoals = if (isSelected) {
                                            selectedGoals - goal
                                        } else {
                                            if (selectedGoals.size < 3) selectedGoals + goal else selectedGoals
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = com.example.ui.i18n.AppLocalizer.localizeGoal(goal, strings.language),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // STEP 2: DIETARY PREFERENCES
                        Text(
                            text = strings.step2Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step2Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text(strings.dietaryPattern, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            dietaryPatterns.forEach { diet ->
                                FilterChip(
                                    selected = selectedDietaryPattern == diet,
                                    onClick = { selectedDietaryPattern = diet },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeDietaryPattern(diet, strings.language)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(strings.regionalCuisine, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            regionalCuisines.forEach { region ->
                                val sel = selectedRegions.contains(region)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedRegions = if (sel) selectedRegions - region else selectedRegions + region
                                    },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeRegion(region, strings.language)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(strings.spiceLevel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            spiceLevels.forEach { spice ->
                                FilterChip(
                                    selected = selectedSpice == spice,
                                    onClick = { selectedSpice = spice },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeSpice(spice, strings.language)) }
                                )
                            }
                        }
                    }

                    3 -> {
                        // STEP 3: OPTIONAL BODY INFORMATION
                        Text(
                            text = strings.step3Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step3Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.ageLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = heightFeetStr,
                                onValueChange = { input ->
                                    heightFeetStr = input.filter { it.isDigit() }
                                },
                                label = { Text(strings.heightFeetOptionalLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_height_feet")
                            )

                            OutlinedTextField(
                                value = heightInchesStr,
                                onValueChange = { input ->
                                    heightInchesStr = input.filter { it.isDigit() }
                                },
                                label = { Text(strings.heightInchesOptionalLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_height_inches")
                            )
                        }
                        if (heightVal != null) {
                            Text(
                                text = "≈ ${heightVal} cm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = weightStr,
                            onValueChange = { weightStr = it },
                            label = { Text(strings.weightKgLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    4 -> {
                        // STEP 4: ACTIVITY & HABITS
                        Text(
                            text = strings.step4Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step4Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text(strings.activityLevelLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            activityLevels.forEach { act ->
                                FilterChip(
                                    selected = selectedActivity == act,
                                    onClick = { selectedActivity = act },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeActivity(act, strings.language)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = stepTargetStr,
                            onValueChange = { stepTargetStr = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.dailyStepsLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = waterTargetStr,
                            onValueChange = { waterTargetStr = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.waterMlLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    5 -> {
                        // STEP 5: ALLERGIES & RESTRICTIONS
                        Text(
                            text = strings.step5Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step5Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text(strings.declaredAllergens, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            standardAllergies.forEach { allergy ->
                                val sel = selectedAllergies.contains(allergy)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedAllergies = if (sel) selectedAllergies - allergy else selectedAllergies + allergy
                                    },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeAllergen(allergy, strings.language)) },
                                    modifier = Modifier.testTag("chip_allergy_${allergy.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Custom user-typed allergens
                            val customAllergies = selectedAllergies.filterNot { standardAllergies.contains(it) }
                            customAllergies.forEach { custom ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        selectedAllergies = selectedAllergies - custom
                                    },
                                    label = { Text(custom) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $custom",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_custom_allergy_${custom.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Others chip to manually type items
                            FilterChip(
                                selected = false,
                                onClick = {
                                    customInputText = ""
                                    customInputDialogType = CustomInputDialogType.ALLERGEN
                                },
                                label = { Text("+ ${strings.otherLabel}") },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("btn_other_allergen")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(strings.ingredientExclusions, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            standardExclusions.forEach { excl ->
                                val sel = selectedExclusions.contains(excl)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedExclusions = if (sel) selectedExclusions - excl else selectedExclusions + excl
                                    },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeExclusion(excl, strings.language)) },
                                    modifier = Modifier.testTag("chip_excl_${excl.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Custom user-typed exclusions
                            val customExclusions = selectedExclusions.filterNot { standardExclusions.contains(it) }
                            customExclusions.forEach { custom ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        selectedExclusions = selectedExclusions - custom
                                    },
                                    label = { Text(custom) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $custom",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_custom_excl_${custom.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Others chip to manually type items
                            FilterChip(
                                selected = false,
                                onClick = {
                                    customInputText = ""
                                    customInputDialogType = CustomInputDialogType.EXCLUSION
                                },
                                label = { Text("+ ${strings.otherLabel}") },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("btn_other_exclusion")
                            )
                        }
                    }

                    6 -> {
                        // STEP 6: PANTRY & KITCHEN EQUIPMENT
                        Text(
                            text = strings.step6Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step6Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text(strings.confirmedPantryIngredients, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            suggestedIngredients.forEach { ing ->
                                val isConfirmed = confirmedPantry.contains(ing)
                                FilterChip(
                                    selected = isConfirmed,
                                    onClick = {
                                        confirmedPantry = if (isConfirmed) confirmedPantry - ing else confirmedPantry + ing
                                    },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizePantry(ing, strings.language)) },
                                    leadingIcon = if (isConfirmed) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("chip_pantry_${ing.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Custom user-typed pantry items
                            val customPantry = confirmedPantry.filterNot { suggestedIngredients.contains(it) }
                            customPantry.forEach { custom ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        confirmedPantry = confirmedPantry - custom
                                    },
                                    label = { Text(custom) },
                                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $custom",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_custom_pantry_${custom.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Others chip to manually type items
                            FilterChip(
                                selected = false,
                                onClick = {
                                    customInputText = ""
                                    customInputDialogType = CustomInputDialogType.PANTRY
                                },
                                label = { Text("+ ${strings.otherLabel}") },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("btn_other_pantry")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(strings.confirmedKitchenCookware, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            availableCookware.forEach { cook ->
                                val isConfirmed = confirmedEquipment.contains(cook)
                                FilterChip(
                                    selected = isConfirmed,
                                    onClick = {
                                        confirmedEquipment = if (isConfirmed) confirmedEquipment - cook else confirmedEquipment + cook
                                    },
                                    label = { Text(com.example.ui.i18n.AppLocalizer.localizeCookware(cook, strings.language)) },
                                    leadingIcon = if (isConfirmed) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("chip_cookware_${cook.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Custom user-typed cookware
                            val customCookware = confirmedEquipment.filterNot { availableCookware.contains(it) }
                            customCookware.forEach { custom ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        confirmedEquipment = confirmedEquipment - custom
                                    },
                                    label = { Text(custom) },
                                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove $custom",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("chip_custom_cookware_${custom.lowercase().replace(" ", "_")}")
                                )
                            }
                            // Others chip to manually type items
                            FilterChip(
                                selected = false,
                                onClick = {
                                    customInputText = ""
                                    customInputDialogType = CustomInputDialogType.COOKWARE
                                },
                                label = { Text("+ ${strings.otherLabel}") },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("btn_other_cookware")
                            )
                        }
                    }

                    7 -> {
                        // STEP 7: NUTRITION ESTIMATE REVIEW
                        Text(
                            text = strings.step7Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step7Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (calorieCalc.isAvailable) {
                                    Text(
                                        text = strings.estimatedIcmrNeed,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${calorieCalc.estimatedCalories} kcal / day",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "BMR: ${calorieCalc.bmr} kcal • TDEE: ${calorieCalc.tdee} kcal",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = calorieCalc.methodExplanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (strings.language == AppLanguage.HINDI) "निजीकृत अनुमान उपलब्ध नहीं है।" else "Personalized estimate unavailable.",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (strings.language == AppLanguage.HINDI)
                                            "वैकल्पिक आयु, ऊंचाई या वजन छोड़े जाने के कारण, ऐप बिना किसी बाध्यकारी संख्या के सचेत ट्रैकिंग मोड में काम करेगा।"
                                        else
                                            "Because optional age, height, or weight were skipped, the app will operate in intuitive mindful tracking mode without forced numerical calorie counts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    8 -> {
                        // STEP 8: GOAL CONFIRMATION
                        Text(
                            text = strings.step8Title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.step8Subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("${strings.dietaryPattern}: ${com.example.ui.i18n.AppLocalizer.localizeDietaryPattern(selectedDietaryPattern, strings.language)}", fontWeight = FontWeight.Bold)
                                Text("${strings.spiceLevel}: ${com.example.ui.i18n.AppLocalizer.localizeSpice(selectedSpice, strings.language)}", style = MaterialTheme.typography.bodyMedium)
                                Text("${strings.activeGoals}: ${selectedGoals.map { com.example.ui.i18n.AppLocalizer.localizeGoal(it, strings.language) }.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                                Text("${strings.regionalCuisine}: ${selectedRegions.map { com.example.ui.i18n.AppLocalizer.localizeRegion(it, strings.language) }.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                                if (selectedAllergies.isNotEmpty()) {
                                    Text("${strings.allergiesExclusions}: ${selectedAllergies.map { com.example.ui.i18n.AppLocalizer.localizeAllergen(it, strings.language) }.joinToString(", ")}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                }
                                Text("${strings.dailyStepsLabel}: $stepTargetStr ${strings.steps.lowercase()}", style = MaterialTheme.typography.bodyMedium)
                                Text("${strings.waterMlLabel}: $waterTargetStr ml", style = MaterialTheme.typography.bodyMedium)
                                if (calorieCalc.isAvailable && calorieCalc.estimatedCalories != null) {
                                    Text("${strings.target} ${strings.calories}: ${calorieCalc.estimatedCalories} kcal/day", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("${strings.target} ${strings.calories}: ${strings.targetUnset}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Buttons
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep < 8) {
                    if (currentStep == 3) {
                        OutlinedButton(
                            onClick = {
                                buildUpdatedProfile(complete = false)
                                currentStep++
                            }
                        ) {
                            Text(strings.skipOptional)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Button(
                        onClick = {
                            buildUpdatedProfile(complete = false)
                            currentStep++
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("btn_onboarding_next")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.continueBtn, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    // Final confirmation step
                    Button(
                        onClick = {
                            buildUpdatedProfile(complete = true)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_onboarding_finish")
                    ) {
                        Text(strings.confirmStartDiet, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }

    // Modal dialog for entering custom food/pantry/cookware items manually
    customInputDialogType?.let { dialogType ->
        val dialogTitle = when (dialogType) {
            CustomInputDialogType.ALLERGEN -> strings.addCustomAllergenTitle
            CustomInputDialogType.EXCLUSION -> strings.addCustomExclusionTitle
            CustomInputDialogType.PANTRY -> strings.addCustomPantryTitle
            CustomInputDialogType.COOKWARE -> strings.addCustomCookwareTitle
        }

        AlertDialog(
            onDismissRequest = {
                customInputText = ""
                customInputDialogType = null
            },
            title = {
                Text(text = dialogTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = strings.separateMultipleWithCommas,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = customInputText,
                        onValueChange = { customInputText = it },
                        label = { Text(strings.addCustomItemHint) },
                        placeholder = { Text(strings.customItemExample) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_other")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val items = customInputText.split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .map { it.replaceFirstChar { char -> char.uppercase() } }

                        if (items.isNotEmpty()) {
                            when (dialogType) {
                                CustomInputDialogType.ALLERGEN -> {
                                    selectedAllergies = (selectedAllergies + items).distinct()
                                }
                                CustomInputDialogType.EXCLUSION -> {
                                    selectedExclusions = (selectedExclusions + items).distinct()
                                }
                                CustomInputDialogType.PANTRY -> {
                                    confirmedPantry = (confirmedPantry + items).distinct()
                                }
                                CustomInputDialogType.COOKWARE -> {
                                    confirmedEquipment = (confirmedEquipment + items).distinct()
                                }
                            }
                        }
                        customInputText = ""
                        customInputDialogType = null
                    },
                    modifier = Modifier.testTag("btn_confirm_add_other")
                ) {
                    Text(strings.addBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        customInputText = ""
                        customInputDialogType = null
                    },
                    modifier = Modifier.testTag("btn_cancel_add_other")
                ) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

enum class CustomInputDialogType {
    ALLERGEN,
    EXCLUSION,
    PANTRY,
    COOKWARE
}

