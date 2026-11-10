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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val profile by viewModel.currentUserProfile.collectAsState()

    var currentStep by remember { mutableIntStateOf(1) } // 1 to 8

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
    var ageStr by remember(profile) { mutableStateOf(profile?.age?.toString() ?: "") }
    var heightStr by remember(profile) { mutableStateOf(profile?.heightCm?.toString() ?: "") }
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
    val heightVal = heightStr.toFloatOrNull()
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
                        text = "Step $currentStep of 8",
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
                        text = "Skip",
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
                            text = "What are your wellness goals?",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Choose up to 3 goals. At least one non-weight goal is included.",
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
                                        text = goal,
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
                            text = "Dietary Pattern & Regional Taste",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select your core dietary pattern, preferred regional cuisines, and spice tolerance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text("Dietary Pattern", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            dietaryPatterns.forEach { diet ->
                                FilterChip(
                                    selected = selectedDietaryPattern == diet,
                                    onClick = { selectedDietaryPattern = diet },
                                    label = { Text(diet) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Regional Indian Cuisines (Multiple)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                                    label = { Text(region) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Spice Level", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            spiceLevels.forEach { spice ->
                                FilterChip(
                                    selected = selectedSpice == spice,
                                    onClick = { selectedSpice = spice },
                                    label = { Text(spice) }
                                )
                            }
                        }
                    }

                    3 -> {
                        // STEP 3: OPTIONAL BODY INFORMATION
                        Text(
                            text = "Body Information (Optional)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "These fields are optional. Skipping will not block any feature. If provided, we calculate Mifflin-St Jeor nutritional estimates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it.filter { char -> char.isDigit() } },
                            label = { Text("Age (Years) - Optional") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = heightStr,
                            onValueChange = { heightStr = it },
                            label = { Text("Height (cm) - Optional") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = weightStr,
                            onValueChange = { weightStr = it },
                            label = { Text("Weight (kg) - Optional") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    4 -> {
                        // STEP 4: ACTIVITY & HABITS
                        Text(
                            text = "Daily Activity & Hydration Targets",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Configure your lifestyle activity level and personal wellness targets.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text("Activity Level", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            activityLevels.forEach { act ->
                                FilterChip(
                                    selected = selectedActivity == act,
                                    onClick = { selectedActivity = act },
                                    label = { Text(act) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = stepTargetStr,
                            onValueChange = { stepTargetStr = it.filter { char -> char.isDigit() } },
                            label = { Text("Daily Step Target (e.g. 8000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = waterTargetStr,
                            onValueChange = { waterTargetStr = it.filter { char -> char.isDigit() } },
                            label = { Text("Daily Water Target in ml (e.g. 2500)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    5 -> {
                        // STEP 5: ALLERGIES & RESTRICTIONS
                        Text(
                            text = "Allergies & Exclusions",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select any allergens or specific ingredients to exclude. Recipes containing declared allergens will be deterministically blocked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text("Food Allergens", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            standardAllergies.forEach { allergy ->
                                val sel = selectedAllergies.contains(allergy)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedAllergies = if (sel) selectedAllergies - allergy else selectedAllergies + allergy
                                    },
                                    label = { Text(allergy) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Ingredient Exclusions", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            standardExclusions.forEach { excl ->
                                val sel = selectedExclusions.contains(excl)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedExclusions = if (sel) selectedExclusions - excl else selectedExclusions + excl
                                    },
                                    label = { Text(excl) }
                                )
                            }
                        }
                    }

                    6 -> {
                        // STEP 6: PANTRY & KITCHEN EQUIPMENT
                        Text(
                            text = "Confirmed Pantry & Cookware",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Confirm the ingredients and equipment you currently have. Suggested items remain unconfirmed until you explicitly select them.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        Text("Pantry Staples (Confirm available)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            suggestedIngredients.forEach { ing ->
                                val isConfirmed = confirmedPantry.contains(ing)
                                FilterChip(
                                    selected = isConfirmed,
                                    onClick = {
                                        confirmedPantry = if (isConfirmed) confirmedPantry - ing else confirmedPantry + ing
                                    },
                                    label = { Text(ing) },
                                    leadingIcon = if (isConfirmed) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Kitchen Cookware Available", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            availableCookware.forEach { cook ->
                                val isConfirmed = confirmedEquipment.contains(cook)
                                FilterChip(
                                    selected = isConfirmed,
                                    onClick = {
                                        confirmedEquipment = if (isConfirmed) confirmedEquipment - cook else confirmedEquipment + cook
                                    },
                                    label = { Text(cook) },
                                    leadingIcon = if (isConfirmed) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                    }

                    7 -> {
                        // STEP 7: NUTRITION ESTIMATE REVIEW
                        Text(
                            text = "Nutrition Estimate Review",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Review mathematical energy estimates based on physiological formulas and ICMR guidelines.",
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
                                        text = "Estimated Daily Energy Need",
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
                                            text = "Personalized estimate unavailable.",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Because optional age, height, or weight were skipped, the app will operate in intuitive mindful tracking mode without forced numerical calorie counts.",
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
                            text = "Goal Confirmation",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Confirm your settings to begin your mindful nutrition journey.",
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
                                Text("Dietary Pattern: $selectedDietaryPattern", fontWeight = FontWeight.Bold)
                                Text("Spice Preference: $selectedSpice", style = MaterialTheme.typography.bodyMedium)
                                Text("Goals: ${selectedGoals.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                                Text("Regional Cuisines: ${selectedRegions.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                                if (selectedAllergies.isNotEmpty()) {
                                    Text("Declared Allergies: ${selectedAllergies.joinToString(", ")}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                }
                                Text("Daily Step Target: $stepTargetStr steps", style = MaterialTheme.typography.bodyMedium)
                                Text("Daily Water Target: $waterTargetStr ml", style = MaterialTheme.typography.bodyMedium)
                                if (calorieCalc.isAvailable && calorieCalc.estimatedCalories != null) {
                                    Text("Target Calorie: ${calorieCalc.estimatedCalories} kcal/day", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Calorie Target: None (Intuitive tracking)", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text("Skip Optional Info")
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
                            Text("Continue", fontWeight = FontWeight.Bold)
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
                        Text("Confirm & Start Mindful Diet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
