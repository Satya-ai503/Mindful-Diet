package com.example.ui.profile

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.MealInputValidator
import com.example.domain.NutritionCalculator
import com.example.domain.RestrictionNormalizer
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.feedback.FeedbackDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLocalizer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.legal.PrivacyPolicyDialog
import com.example.ui.legal.TermsOfServiceDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(viewModel: MainViewModel) {
    val profile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isHighContrast by viewModel.isHighContrast.collectAsStateWithLifecycle()

    var showMethodologyDialog by remember { mutableStateOf(false) }
    var showAllergiesDialog by remember { mutableStateOf(false) }
    var showPantryDialog by remember { mutableStateOf(false) }
    var showDietGoalsDialog by remember { mutableStateOf(false) }
    var showBodyTargetsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf("") }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackInitialTab by remember { mutableIntStateOf(0) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showTermsOfServiceDialog by remember { mutableStateOf(false) }

    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var passChangeError by remember { mutableStateOf<String?>(null) }

    val (displayUserName, displayUserEmail) = remember(currentUser) {
        val firebaseAuthUser = try {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        } catch (_: Exception) {
            null
        }
        val name = currentUser?.fullName?.takeIf { it.isNotBlank() && it != "Mindful User" }
            ?: firebaseAuthUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: firebaseAuthUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            ?: "Mindful User"
        val email = currentUser?.email?.takeIf { it.isNotBlank() }
            ?: firebaseAuthUser?.email
            ?: ""
        Pair(name, email)
    }

    val strings = LocalAppStrings.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHindi = currentLang == AppLanguage.HINDI

    val normalizedRestrictions = remember(profile?.allergies, profile?.exclusions) {
        RestrictionNormalizer.normalizeAndDeduplicate(profile?.allergies, profile?.exclusions)
    }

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.profileSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // SECTION 1: IDENTITY
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_identity")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(displayUserName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            if (displayUserEmail.isNotEmpty()) {
                                Text(displayUserEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${AppLocalizer.localizeDietaryPattern(profile?.dietaryPattern ?: "Vegetarian", strings.language)} • ${AppLocalizer.localizeSpice(profile?.spiceLevel ?: "Medium", strings.language)} ${strings.spiceLevel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            editNameInput = displayUserName
                            showEditNameDialog = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_edit_profile_name")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = strings.editName, tint = MaterialTheme.colorScheme.primary)
                    }
                }

                val localizedGoals = profile?.goals?.split(",")?.filter { it.isNotBlank() }?.map { AppLocalizer.localizeGoal(it.trim(), strings.language) }.orEmpty()
                val localizedRegions = profile?.regionalPreferences?.split(",")?.filter { it.isNotBlank() }?.map { AppLocalizer.localizeRegion(it.trim(), strings.language) }.orEmpty()
                Text(
                    text = "${strings.activeGoals}: ${if (localizedGoals.isNotEmpty()) localizedGoals.joinToString(", ") else strings.notSetLabel}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "${strings.regionalCuisine}: ${if (localizedRegions.isNotEmpty()) localizedRegions.joinToString(", ") else strings.notSetLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val calLabel = profile?.targetCalories?.takeIf { it > 0 }?.let { "$it kcal" } ?: strings.notSetLabel
                val waterLabel = profile?.dailyWaterTargetMl?.takeIf { it > 0 }?.let { "$it ml" } ?: strings.notSetLabel
                val stepLabel = profile?.dailyStepTarget?.takeIf { it > 0 }?.let { "$it ${strings.steps.lowercase()}" } ?: strings.notSetLabel
                Text(
                    text = "${strings.dailyTargets}: $calLabel • $waterLabel • $stepLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Ambiguous legacy restriction banner if any exist
                if (normalizedRestrictions.ambiguousLegacyItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "कृपया इन प्रविष्टियों को एलर्जी या परहेज के रूप में वर्गीकृत करें: ${normalizedRestrictions.ambiguousLegacyItems.joinToString(", ")}"
                                } else {
                                    "Please classify ambiguous item(s) as Allergy or Exclusion: ${normalizedRestrictions.ambiguousLegacyItems.joinToString(", ")}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showAllergiesDialog = true }) {
                                Text(if (isHindi) "समीक्षा करें" else "Review", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // SECTION 2: NUTRITION & WELLNESS
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_nutrition_wellness")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.dietaryWellnessSettings, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                OutlinedButton(
                    onClick = { showDietGoalsDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_edit_diet_goals")
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.dietaryPatternCuisinesGoals)
                }

                OutlinedButton(
                    onClick = { showBodyTargetsDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_edit_body_targets")
                ) {
                    Icon(Icons.Default.Accessibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.bodyMetricsDailyTargets)
                }

                OutlinedButton(
                    onClick = { showAllergiesDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_manage_allergies")
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.manageAllergiesExclusions)
                }

                OutlinedButton(
                    onClick = { showPantryDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_manage_pantry")
                ) {
                    Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.managePantryCookware)
                }

                OutlinedButton(
                    onClick = { showMethodologyDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_view_methodology")
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.nutritionEstimationMethodology)
                }

                OutlinedButton(
                    onClick = { viewModel.navigateTo(AppDestination.ONBOARDING) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_restart_onboarding")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.runCompleteSetupWizard)
                }
            }
        }

        // SECTION 3: APP PREFERENCES (Theme Mode: System / Light / Dark + High Contrast + Language)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_app_preferences")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.appearanceAccessibility, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                // Theme Mode: System | Light | Dark
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.themeModeLabel, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "system" to strings.themeSystem,
                            "light" to strings.themeLight,
                            "dark" to strings.themeDark
                        ).forEach { (modeKey, label) ->
                            val isSelected = themeMode.equals(modeKey, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setThemeMode(modeKey) },
                                label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chip_theme_$modeKey")
                            )
                        }
                    }
                }

                // High Contrast Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Accessibility, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(strings.highContrast, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(strings.highContrastSubtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = isHighContrast,
                        onCheckedChange = { viewModel.setHighContrast(it) },
                        modifier = Modifier.testTag("switch_high_contrast")
                    )
                }

                // Language Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.languageLabel, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = currentLang == AppLanguage.ENGLISH,
                            onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                            label = { Text("English", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = if (currentLang == AppLanguage.ENGLISH) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chip_lang_english")
                        )
                        FilterChip(
                            selected = currentLang == AppLanguage.HINDI,
                            onClick = { viewModel.setLanguage(AppLanguage.HINDI) },
                            label = { Text("हिन्दी (Hindi)", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = if (currentLang == AppLanguage.HINDI) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chip_lang_hindi")
                        )
                    }
                }
            }
        }

        // SECTION 4: SUPPORT (Feedback & Community)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_support")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(strings.feedbackSectionTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                Text(strings.feedbackSectionSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            feedbackInitialTab = 1
                            showFeedbackDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_share_feedback")
                    ) {
                        Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareFeedbackTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            feedbackInitialTab = 0
                            showFeedbackDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_community_feedbacks")
                    ) {
                        Text(strings.communityFeedbacksTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // SECTION 5: PRIVACY & DATA
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_privacy")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.legalAndPoliciesTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = { showPrivacyPolicyDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_privacy_policy")
                ) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.privacyPolicyTitle)
                }
                OutlinedButton(
                    onClick = { showTermsOfServiceDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_terms_of_service")
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.termsOfServiceTitle)
                }
                OutlinedButton(
                    onClick = { showConsentDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_consent_privacy")
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.consentOverview)
                }
            }
        }

        // SECTION 6: ACCOUNT & SECURITY
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_profile_account")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isHindi) "खाता और सुरक्षा" else "Account & Security", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                OutlinedButton(
                    onClick = {
                        passChangeError = null
                        oldPass = ""
                        newPass = ""
                        showChangePasswordDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_change_password")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.changePassword)
                }

                OutlinedButton(
                    onClick = { viewModel.handleLogout() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_logout")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.logOut)
                }

                Button(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteAccountDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_delete_account")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDeletingAccount) (if (isHindi) "हटाया जा रहा है..." else "Deleting...") else strings.deleteAccount)
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    // DIETARY PREFERENCES, REGIONAL CUISINES & GOALS DIALOG (with Unsaved-Changes Guard)
    if (showDietGoalsDialog) {
        val dietaryPatterns = listOf("Vegetarian", "Vegan", "Jain", "Eggetarian", "Non-vegetarian")
        val initialPattern = profile?.dietaryPattern ?: "Vegetarian"
        var currentPattern by remember(profile) { mutableStateOf(initialPattern) }

        val regionalList = listOf("North Indian", "South Indian", "East Indian", "West Indian", "Punjabi", "Bengali", "Gujarati", "Maharashtrian", "Odia")
        val initialRegions = remember(profile) { profile?.regionalPreferences?.split(",")?.filter { it.isNotBlank() } ?: listOf("North Indian", "South Indian") }
        var currentRegions by remember(profile) { mutableStateOf(initialRegions) }

        val spiceList = listOf("Mild", "Medium", "Spicy")
        val initialSpice = profile?.spiceLevel ?: "Medium"
        var currentSpice by remember(profile) { mutableStateOf(initialSpice) }

        val goalsList = listOf("Balanced eating", "Weight management", "Better meal planning", "Improved dietary variety", "Healthy eating habits")
        val initialGoals = remember(profile) { profile?.goals?.split(",")?.filter { it.isNotBlank() } ?: listOf("Balanced eating") }
        var currentGoals by remember(profile) { mutableStateOf(initialGoals) }

        val isDirty = currentPattern != initialPattern || currentRegions != initialRegions || currentSpice != initialSpice || currentGoals != initialGoals
        var showUnsavedGuard by remember { mutableStateOf(false) }

        val saveAction = {
            profile?.let {
                viewModel.updateProfile(
                    it.copy(
                        dietaryPattern = currentPattern,
                        regionalPreferences = currentRegions.joinToString(","),
                        spiceLevel = currentSpice,
                        goals = currentGoals.joinToString(",")
                    )
                )
            }
            showDietGoalsDialog = false
            viewModel.showMessage(if (isHindi) "आहार प्राथमिकताएं अपडेट हो गईं।" else "Dietary preferences updated.")
        }

        AlertDialog(
            onDismissRequest = { if (isDirty) showUnsavedGuard = true else showDietGoalsDialog = false },
            title = { Text(strings.dietaryPatternCuisinesGoals, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${strings.dietaryPattern}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dietaryPatterns.forEach { p ->
                            FilterChip(
                                selected = currentPattern == p,
                                onClick = { currentPattern = p },
                                label = { Text(AppLocalizer.localizeDietaryPattern(p, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.regionalCuisine}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        regionalList.forEach { reg ->
                            val isSel = currentRegions.contains(reg)
                            FilterChip(
                                selected = isSel,
                                onClick = { currentRegions = if (isSel) currentRegions - reg else currentRegions + reg },
                                label = { Text(AppLocalizer.localizeRegion(reg, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.spiceLevel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        spiceList.forEach { s ->
                            FilterChip(
                                selected = currentSpice == s,
                                onClick = { currentSpice = s },
                                label = { Text(AppLocalizer.localizeSpice(s, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.activeGoals}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        goalsList.forEach { g ->
                            val isSel = currentGoals.contains(g)
                            FilterChip(
                                selected = isSel,
                                onClick = { currentGoals = if (isSel) currentGoals - g else currentGoals + g },
                                label = { Text(AppLocalizer.localizeGoal(g, strings.language)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = saveAction) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { if (isDirty) showUnsavedGuard = true else showDietGoalsDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        if (showUnsavedGuard) {
            UnsavedChangesGuardDialog(
                isHindi = isHindi,
                onSave = {
                    showUnsavedGuard = false
                    saveAction()
                },
                onDiscard = {
                    showUnsavedGuard = false
                    showDietGoalsDialog = false
                },
                onContinueEditing = { showUnsavedGuard = false }
            )
        }
    }

    // BODY METRICS & DAILY TARGETS DIALOG (Strict validation + Effective-Date Target History + Unsaved Guard)
    if (showBodyTargetsDialog) {
        val initialFtIn = remember(profile) { NutritionCalculator.cmToFeetInches(profile?.heightCm) }
        val initAge = profile?.age?.toString() ?: ""
        val initWeight = profile?.weightKg?.toString() ?: ""
        val initActivity = profile?.activityLevel ?: "Lightly Active"
        val initStep = profile?.dailyStepTarget?.takeIf { it > 0 }?.toString() ?: ""
        val initWater = profile?.dailyWaterTargetMl?.takeIf { it > 0 }?.toString() ?: ""

        var ageInput by remember(profile) { mutableStateOf(initAge) }
        var heightFeetInput by remember(profile) { mutableStateOf(initialFtIn.first) }
        var heightInchesInput by remember(profile) { mutableStateOf(initialFtIn.second) }
        var weightInput by remember(profile) { mutableStateOf(initWeight) }
        val activityLevels = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
        var currentActivity by remember(profile) { mutableStateOf(initActivity) }
        var stepTargetInput by remember(profile) { mutableStateOf(initStep) }
        var waterTargetInput by remember(profile) { mutableStateOf(initWater) }
        var validationError by remember { mutableStateOf<String?>(null) }

        val isDirty = ageInput != initAge || heightFeetInput != initialFtIn.first || heightInchesInput != initialFtIn.second ||
            weightInput != initWeight || currentActivity != initActivity || stepTargetInput != initStep || waterTargetInput != initWater
        var showUnsavedGuard by remember { mutableStateOf(false) }

        val ageInt = ageInput.toIntOrNull()
        val heightF = NutritionCalculator.feetInchesToCm(heightFeetInput, heightInchesInput)
        val weightF = weightInput.toFloatOrNull()
        val calorieEstimation = NutritionCalculator.estimateDailyCalorieNeed(
            age = ageInt,
            heightCm = heightF,
            weightKg = weightF,
            activityLevel = currentActivity,
            goals = profile?.goals ?: ""
        )

        val saveMetrics: () -> Boolean = {
            val ageCheck = MealInputValidator.validateAge(ageInput)
            val weightCheck = MealInputValidator.validateWeightKg(weightInput)
            val waterCheck = if (waterTargetInput.isBlank()) Result.success(profile?.dailyWaterTargetMl ?: 0) else MealInputValidator.validateWaterMl(waterTargetInput)
            val stepCheck = if (stepTargetInput.isBlank()) Result.success(profile?.dailyStepTarget ?: 0) else MealInputValidator.validateSteps(stepTargetInput)

            val firstError = ageCheck.exceptionOrNull() ?: weightCheck.exceptionOrNull() ?: waterCheck.exceptionOrNull() ?: stepCheck.exceptionOrNull()
            if (firstError != null) {
                validationError = firstError.message
                false
            } else {
                validationError = null
                profile?.let {
                    val computedCalories = if (calorieEstimation.isAvailable) calorieEstimation.estimatedCalories else it.targetCalories
                    viewModel.updateProfile(
                        it.copy(
                            age = ageCheck.getOrNull(),
                            heightCm = heightF,
                            weightKg = weightCheck.getOrNull(),
                            activityLevel = currentActivity,
                            dailyStepTarget = stepCheck.getOrNull() ?: it.dailyStepTarget,
                            dailyWaterTargetMl = waterCheck.getOrNull() ?: it.dailyWaterTargetMl,
                            targetCalories = computedCalories
                        )
                    )
                }
                showBodyTargetsDialog = false
                viewModel.showMessage(if (isHindi) "शारीरिक माप और लक्ष्य अपडेट हो गए (ऐतिहासिक रिकॉर्ड अपरिवर्तित हैं)।" else "Body metrics and targets updated (past logs preserved unchanged).")
                true
            }
        }

        AlertDialog(
            onDismissRequest = { if (isDirty) showUnsavedGuard = true else showBodyTargetsDialog = false },
            title = { Text(strings.bodyMetricsDailyTargets, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.bodyMetricsPrompt, style = MaterialTheme.typography.bodySmall)

                    if (validationError != null) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it.filter { c -> c.isDigit() }; validationError = null },
                            label = { Text(strings.ageLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it; validationError = null },
                            label = { Text(strings.weightKgLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightFeetInput,
                            onValueChange = { heightFeetInput = it.filter { c -> c.isDigit() } },
                            label = { Text(strings.heightFeetLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_profile_height_feet")
                        )
                        OutlinedTextField(
                            value = heightInchesInput,
                            onValueChange = { heightInchesInput = it.filter { c -> c.isDigit() } },
                            label = { Text(strings.heightInchesLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_profile_height_inches")
                        )
                    }

                    Text(strings.activityLevelLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activityLevels.forEach { lvl ->
                            FilterChip(
                                selected = currentActivity == lvl,
                                onClick = { currentActivity = lvl },
                                label = { Text(AppLocalizer.localizeActivity(lvl, strings.language)) }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stepTargetInput,
                            onValueChange = { stepTargetInput = it.filter { c -> c.isDigit() }; validationError = null },
                            label = { Text(strings.dailyStepsLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterTargetInput,
                            onValueChange = { waterTargetInput = it.filter { c -> c.isDigit() }; validationError = null },
                            label = { Text(strings.waterMlLabel) },
                            placeholder = { Text(strings.notSetLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (calorieEstimation.isAvailable) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${strings.estimatedIcmrNeed}: ${calorieEstimation.estimatedCalories} kcal",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = calorieEstimation.methodExplanation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { saveMetrics() }) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { if (isDirty) showUnsavedGuard = true else showBodyTargetsDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        if (showUnsavedGuard) {
            UnsavedChangesGuardDialog(
                isHindi = isHindi,
                onSave = {
                    showUnsavedGuard = false
                    saveMetrics()
                },
                onDiscard = {
                    showUnsavedGuard = false
                    showBodyTargetsDialog = false
                },
                onContinueEditing = { showUnsavedGuard = false }
            )
        }
    }

    // ALLERGIES & VOLUNTARY EXCLUSIONS DIALOG (RestrictionNormalizer + Ambiguous Item Classification + Unsaved Guard)
    if (showAllergiesDialog) {
        val standardAllergies = listOf("Peanuts", "Tree nuts", "Dairy", "Gluten", "Soy", "Mustard", "Sesame", "Egg")
        val initialNorm = remember(profile) {
            RestrictionNormalizer.normalizeAndDeduplicate(profile?.allergies, profile?.exclusions)
        }
        var currentAllergies by remember(profile) { mutableStateOf(initialNorm.allergies) }
        val standardExclusions = listOf("Onion", "Garlic", "Refined sugar", "Deep fried", "High sodium")
        var currentExclusions by remember(profile) { mutableStateOf(initialNorm.exclusions) }
        var ambiguousPending by remember(profile) { mutableStateOf(initialNorm.ambiguousLegacyItems) }

        var customDialogType by remember { mutableStateOf<String?>(null) }
        var customInputText by remember { mutableStateOf("") }

        val isDirty = currentAllergies != initialNorm.allergies || currentExclusions != initialNorm.exclusions
        var showUnsavedGuard by remember { mutableStateOf(false) }

        val saveRestrictions = {
            val cleaned = RestrictionNormalizer.normalizeAndDeduplicate(
                currentAllergies.joinToString(","),
                currentExclusions.joinToString(",")
            )
            profile?.let {
                viewModel.updateProfile(
                    it.copy(
                        allergies = cleaned.allergies.joinToString(","),
                        exclusions = cleaned.exclusions.joinToString(",")
                    )
                )
            }
            showAllergiesDialog = false
            viewModel.showMessage(if (isHindi) "एलर्जी और परहेज अपडेट हो गए।" else "Allergies and voluntary exclusions updated.")
        }

        AlertDialog(
            onDismissRequest = { if (isDirty) showUnsavedGuard = true else showAllergiesDialog = false },
            title = { Text(strings.allergiesExclusions, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Explicit classification prompt for ambiguous legacy items (never silently promote/demote)
                    if (ambiguousPending.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isHindi) "अस्पष्ट प्रविष्टियाँ — कृपया वर्गीकृत करें:" else "Ambiguous items — please classify:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                ambiguousPending.forEach { amb ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(amb, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = {
                                                currentAllergies = (currentAllergies + amb).distinct()
                                                currentExclusions = currentExclusions.filterNot { it.equals(amb, ignoreCase = true) }
                                                ambiguousPending = ambiguousPending - amb
                                            }) {
                                                Text(if (isHindi) "एलर्जी" else "Allergy", fontSize = 11.sp)
                                            }
                                            TextButton(onClick = {
                                                currentExclusions = (currentExclusions + amb).distinct()
                                                currentAllergies = currentAllergies.filterNot { it.equals(amb, ignoreCase = true) }
                                                ambiguousPending = ambiguousPending - amb
                                            }) {
                                                Text(if (isHindi) "परहेज" else "Exclusion", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(strings.declaredAllergens, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isHindi) "एलर्जी सुरक्षा ब्लॉक के रूप में लागू होती है (रेसिपी और खाद्य जांच में)।" else "Allergies are strictly enforced in recipe blocking and Food-Fit checks.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardAllergies.forEach { a ->
                            val sel = currentAllergies.contains(a)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentAllergies = if (sel) currentAllergies - a else (currentAllergies + a).distinct()
                                    if (!sel) currentExclusions = currentExclusions.filterNot { it.equals(a, ignoreCase = true) }
                                },
                                label = { Text(AppLocalizer.localizeAllergen(a, strings.language)) }
                            )
                        }
                        currentAllergies.filterNot { standardAllergies.contains(it) }.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentAllergies = currentAllergies - custom },
                                label = { Text(custom) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove $custom", modifier = Modifier.size(14.dp)) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { customInputText = ""; customDialogType = "allergen" },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("btn_profile_other_allergen")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(strings.ingredientExclusions, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isHindi) "स्वैच्छिक परहेज (व्यक्तिगत पसंद के अनुसार फ़िल्टर किए जाते हैं)।" else "Voluntary ingredient exclusions filtered from recommendations.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardExclusions.forEach { e ->
                            val sel = currentExclusions.contains(e)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentExclusions = if (sel) currentExclusions - e else (currentExclusions + e).distinct()
                                },
                                label = { Text(AppLocalizer.localizeExclusion(e, strings.language)) }
                            )
                        }
                        currentExclusions.filterNot { standardExclusions.contains(it) }.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentExclusions = currentExclusions - custom },
                                label = { Text(custom) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove $custom", modifier = Modifier.size(14.dp)) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { customInputText = ""; customDialogType = "exclusion" },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("btn_profile_other_exclusion")
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = saveRestrictions) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { if (isDirty) showUnsavedGuard = true else showAllergiesDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        if (showUnsavedGuard) {
            UnsavedChangesGuardDialog(
                isHindi = isHindi,
                onSave = {
                    showUnsavedGuard = false
                    saveRestrictions()
                },
                onDiscard = {
                    showUnsavedGuard = false
                    showAllergiesDialog = false
                },
                onContinueEditing = { showUnsavedGuard = false }
            )
        }

        customDialogType?.let { type ->
            val title = if (type == "allergen") strings.addCustomAllergenTitle else strings.addCustomExclusionTitle
            AlertDialog(
                onDismissRequest = { customInputText = ""; customDialogType = null },
                title = { Text(title, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(strings.separateMultipleWithCommas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                        OutlinedTextField(
                            value = customInputText,
                            onValueChange = { customInputText = it },
                            label = { Text(strings.addCustomItemHint) },
                            placeholder = { Text(strings.customItemExample) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_profile_custom_other")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val normalizedItems = customInputText.split(",")
                                .map { RestrictionNormalizer.canonicalLabel(it) }
                                .filter { it.isNotBlank() }
                            if (normalizedItems.isNotEmpty()) {
                                if (type == "allergen") {
                                    currentAllergies = (currentAllergies + normalizedItems).distinct()
                                    currentExclusions = currentExclusions.filterNot { ex -> normalizedItems.any { it.equals(ex, ignoreCase = true) } }
                                } else {
                                    val filtered = normalizedItems.filterNot { item -> currentAllergies.any { it.equals(item, ignoreCase = true) } }
                                    currentExclusions = (currentExclusions + filtered).distinct()
                                }
                            }
                            customInputText = ""
                            customDialogType = null
                        },
                        modifier = Modifier.testTag("btn_profile_confirm_add_other")
                    ) {
                        Text(strings.addBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { customInputText = ""; customDialogType = null }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
    }

    // PANTRY & COOKWARE DIALOG (with Unsaved-Changes Guard)
    if (showPantryDialog) {
        val suggestedIngredients = listOf("Atta", "Rice", "Moong Dal", "Toor Dal", "Chana", "Paneer", "Mustard Oil", "Ghee", "Turmeric", "Cumin", "Ginger", "Curd", "Salt")
        val initialPantry = remember(profile) { profile?.confirmedPantry?.split(",")?.filter { it.isNotBlank() } ?: emptyList() }
        var currentPantry by remember(profile) { mutableStateOf(initialPantry) }

        val availableCookware = listOf("Kadai", "Tawa", "Pressure Cooker", "Mixer Grinder", "Tadka Pan", "Steamer")
        val initialEquipment = remember(profile) { profile?.confirmedEquipment?.split(",")?.filter { it.isNotBlank() } ?: emptyList() }
        var currentEquipment by remember(profile) { mutableStateOf(initialEquipment) }

        var customPantryDialogType by remember { mutableStateOf<String?>(null) }
        var customPantryInputText by remember { mutableStateOf("") }
        val isDirty = currentPantry != initialPantry || currentEquipment != initialEquipment
        var showUnsavedGuard by remember { mutableStateOf(false) }

        val savePantry = {
            profile?.let {
                viewModel.updateProfile(
                    it.copy(
                        confirmedPantry = currentPantry.joinToString(","),
                        confirmedEquipment = currentEquipment.joinToString(",")
                    )
                )
            }
            showPantryDialog = false
            viewModel.showMessage(if (isHindi) "रसोई सामग्री और बर्तन अपडेट हो गए।" else "Pantry and kitchen cookware updated.")
        }

        AlertDialog(
            onDismissRequest = { if (isDirty) showUnsavedGuard = true else showPantryDialog = false },
            title = { Text(strings.pantryCookware, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(strings.confirmedPantryIngredients, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestedIngredients.forEach { ing ->
                            val sel = currentPantry.contains(ing)
                            FilterChip(
                                selected = sel,
                                onClick = { currentPantry = if (sel) currentPantry - ing else currentPantry + ing },
                                label = { Text(AppLocalizer.localizePantry(ing, strings.language)) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        currentPantry.filterNot { suggestedIngredients.contains(it) }.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentPantry = currentPantry - custom },
                                label = { Text(custom) },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove $custom", modifier = Modifier.size(14.dp)) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { customPantryInputText = ""; customPantryDialogType = "pantry" },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("btn_profile_other_pantry")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(strings.confirmedKitchenCookware, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableCookware.forEach { cw ->
                            val sel = currentEquipment.contains(cw)
                            FilterChip(
                                selected = sel,
                                onClick = { currentEquipment = if (sel) currentEquipment - cw else currentEquipment + cw },
                                label = { Text(AppLocalizer.localizeCookware(cw, strings.language)) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        currentEquipment.filterNot { availableCookware.contains(it) }.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentEquipment = currentEquipment - custom },
                                label = { Text(custom) },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove $custom", modifier = Modifier.size(14.dp)) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { customPantryInputText = ""; customPantryDialogType = "cookware" },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("btn_profile_other_cookware")
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = savePantry) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { if (isDirty) showUnsavedGuard = true else showPantryDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        if (showUnsavedGuard) {
            UnsavedChangesGuardDialog(
                isHindi = isHindi,
                onSave = { showUnsavedGuard = false; savePantry() },
                onDiscard = { showUnsavedGuard = false; showPantryDialog = false },
                onContinueEditing = { showUnsavedGuard = false }
            )
        }

        customPantryDialogType?.let { type ->
            val title = if (type == "pantry") strings.addCustomPantryTitle else strings.addCustomCookwareTitle
            AlertDialog(
                onDismissRequest = { customPantryInputText = ""; customPantryDialogType = null },
                title = { Text(title, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(strings.separateMultipleWithCommas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                        OutlinedTextField(
                            value = customPantryInputText,
                            onValueChange = { customPantryInputText = it },
                            label = { Text(strings.addCustomItemHint) },
                            placeholder = { Text(strings.customItemExample) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_profile_custom_pantry_other")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val items = customPantryInputText.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { it.replaceFirstChar(Char::uppercase) }
                            if (items.isNotEmpty()) {
                                if (type == "pantry") currentPantry = (currentPantry + items).distinct() else currentEquipment = (currentEquipment + items).distinct()
                            }
                            customPantryInputText = ""
                            customPantryDialogType = null
                        },
                        modifier = Modifier.testTag("btn_profile_confirm_add_pantry_other")
                    ) {
                        Text(strings.addBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { customPantryInputText = ""; customPantryDialogType = null }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
    }

    // METHODOLOGY DIALOG
    if (showMethodologyDialog) {
        AlertDialog(
            onDismissRequest = { showMethodologyDialog = false },
            title = { Text(strings.nutritionEstimationMethodology, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.methodologyIntro, style = MaterialTheme.typography.bodySmall)
                    Text(strings.methodologyBmrTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyBmrDesc, style = MaterialTheme.typography.bodySmall)
                    Text(strings.methodologyParTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyParDesc, style = MaterialTheme.typography.bodySmall)
                    Text(strings.methodologyDataTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyDataDesc, style = MaterialTheme.typography.bodySmall)
                    Text(strings.methodologyPortionTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyPortionDesc, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showMethodologyDialog = false }) { Text(strings.understood) }
            }
        )
    }

    // CHANGE PASSWORD DIALOG
    if (showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(strings.changePassword) },
            text = {
                Column {
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text(strings.currentPasswordLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_current_password")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(strings.newPasswordLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_new_password")
                    )
                    if (passChangeError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(passChangeError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.handleChangePassword(oldPass, newPass) { success, msg ->
                        if (success) {
                            showChangePasswordDialog = false
                            viewModel.showMessage(msg)
                        } else {
                            passChangeError = msg
                        }
                    }
                }) {
                    Text(strings.update)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // CONSENT DIALOG
    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text(strings.privacyDataOwnershipTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.privacyDataPoint1, style = MaterialTheme.typography.bodySmall)
                    Text(strings.privacyDataPoint2, style = MaterialTheme.typography.bodySmall)
                    Text(strings.privacyDataPoint3, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showConsentDialog = false }) { Text(strings.close) }
            }
        )
    }

    // DELETE ACCOUNT DIALOG
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(strings.deleteAccountPrompt, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteAccountWarning) },
            confirmButton = {
                Button(
                    enabled = !isDeletingAccount,
                    onClick = {
                        isDeletingAccount = true
                        showDeleteAccountDialog = false
                        viewModel.handleDeleteAccount {
                            isDeletingAccount = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_delete_account")
                ) {
                    Text(strings.yesDeleteEverything)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // EDIT NAME DIALOG
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(strings.editDisplayNameTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(strings.editDisplayNamePrompt, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editNameInput,
                        onValueChange = { editNameInput = it },
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_edit_name")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editNameInput.isNotBlank()) {
                            viewModel.updateUserName(editNameInput)
                            showEditNameDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_name")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(viewModel = viewModel, initialTab = feedbackInitialTab, onDismiss = { showFeedbackDialog = false })
    }
    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicyDialog = false })
    }
    if (showTermsOfServiceDialog) {
        TermsOfServiceDialog(onDismiss = { showTermsOfServiceDialog = false })
    }
}

@Composable
private fun UnsavedChangesGuardDialog(
    isHindi: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onContinueEditing: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinueEditing,
        title = { Text(if (isHindi) "असहेजे बदलाव" else "Unsaved Changes", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (isHindi) "आपने बदलाव किए हैं जो अभी सहेजे नहीं गए हैं। आप क्या करना चाहते हैं?"
                else "You have unsaved changes. Would you like to save them, discard them, or continue editing?"
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDiscard) {
                    Text(if (isHindi) "हटाएं" else "Discard", color = MaterialTheme.colorScheme.error)
                }
                Button(onClick = onSave) {
                    Text(if (isHindi) "सहेजें" else "Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueEditing) {
                Text(if (isHindi) "संपादन जारी रखें" else "Continue Editing")
            }
        }
    )
}
