package com.example.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.VolunteerActivism
import com.example.ui.feedback.FeedbackDialog
import com.example.ui.legal.PrivacyPolicyDialog
import com.example.ui.legal.TermsOfServiceDialog
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.NutritionCalculator
import com.example.ui.AppDestination
import com.example.ui.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(viewModel: MainViewModel) {
    val profile by viewModel.currentUserProfile.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showMethodologyDialog by remember { mutableStateOf(false) }
    var showAllergiesDialog by remember { mutableStateOf(false) }
    var showPantryDialog by remember { mutableStateOf(false) }
    var showDietGoalsDialog by remember { mutableStateOf(false) }
    var showBodyTargetsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf("") }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackInitialTab by remember { mutableIntStateOf(0) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showTermsOfServiceDialog by remember { mutableStateOf(false) }

    // Password change fields
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var passChangeError by remember { mutableStateOf<String?>(null) }

    val firebaseAuthUser = try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
    val displayUserName = currentUser?.fullName?.takeIf { it.isNotBlank() && it != "Mindful User" }
        ?: firebaseAuthUser?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
        ?: firebaseAuthUser?.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
        ?: "Mindful User"

    val displayUserEmail = currentUser?.email?.takeIf { it.isNotBlank() }
        ?: firebaseAuthUser?.email
        ?: ""

    val strings = LocalAppStrings.current
    val currentLang by viewModel.currentLanguage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = strings.profileTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = strings.profileSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // User Avatar & Protocol Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = displayUserName,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (displayUserEmail.isNotEmpty()) {
                                Text(
                                    text = displayUserEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${profile?.dietaryPattern ?: "Vegetarian"} • ${profile?.spiceLevel ?: "Medium"} ${strings.spiceLevel}",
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
                        modifier = Modifier.testTag("btn_edit_profile_name")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = strings.editName,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Active Goals: ${profile?.goals ?: "Balanced eating"}", style = MaterialTheme.typography.bodyMedium)
                Text("${strings.regionalCuisine}: ${profile?.regionalPreferences ?: "North & South Indian"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Daily Targets: ${profile?.dailyStepTarget ?: 8000} ${strings.steps.lowercase()} • ${profile?.dailyWaterTargetMl ?: 2500} ml ${strings.water.lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DEDICATED LANGUAGE SELECTION CARD
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().testTag("card_language_selector")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.languageLabel,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.selectLanguage,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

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
                        modifier = Modifier.weight(1f).testTag("chip_lang_english")
                    )

                    FilterChip(
                        selected = currentLang == AppLanguage.HINDI,
                        onClick = { viewModel.setLanguage(AppLanguage.HINDI) },
                        label = { Text("हिन्दी (Hindi)", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = if (currentLang == AppLanguage.HINDI) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f).testTag("chip_lang_hindi")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ACCESSIBILITY & THEMES CARD
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Appearance & Accessibility", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Dark Theme", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Comfortable contrast for low light", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = profile?.darkModeTheme ?: false,
                        onCheckedChange = { isDark ->
                            profile?.let { viewModel.updateProfile(it.copy(darkModeTheme = isDark)) }
                        },
                        modifier = Modifier.testTag("switch_dark_theme")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Accessibility, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("High-Contrast Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Strict high contrast for readability", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = profile?.highContrastTheme ?: false,
                        onCheckedChange = { isHC ->
                            profile?.let { viewModel.updateProfile(it.copy(highContrastTheme = isHC)) }
                        },
                        modifier = Modifier.testTag("switch_high_contrast")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DIETARY, PANTRY & SAFETY MANAGEMENT
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Dietary & Wellness Settings", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showDietGoalsDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_edit_diet_goals")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dietary Pattern, Cuisines & Goals")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showBodyTargetsDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_edit_body_targets")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Accessibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Body Metrics & Daily Health Targets")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showAllergiesDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_manage_allergies")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage Allergies & Exclusions")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showPantryDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_manage_pantry")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Kitchen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage Confirmed Pantry & Cookware")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showMethodologyDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_view_methodology")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nutrition Estimation Methodology")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { viewModel.navigateTo(AppDestination.ONBOARDING) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_restart_onboarding")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Complete Setup Wizard")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // FEEDBACK & COMMUNITY
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(strings.feedbackSectionTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.feedbackSectionSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            feedbackInitialTab = 1
                            showFeedbackDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("btn_share_feedback")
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
                        modifier = Modifier.weight(1f).testTag("btn_community_feedbacks")
                    ) {
                        Text(strings.communityFeedbacksTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // PRIVACY, SECURITY & LEGAL ACTIONS
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(strings.legalAndPoliciesTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showPrivacyPolicyDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_privacy_policy")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.privacyPolicyTitle)
                        }
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showTermsOfServiceDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_terms_of_service")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.termsOfServiceTitle)
                        }
                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showConsentDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_consent_privacy")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Consent & Data Ownership Overview")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        passChangeError = null
                        oldPass = ""
                        newPass = ""
                        showChangePasswordDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_change_password")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.changePassword)
                    }
                }



                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { viewModel.handleLogout() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_logout")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.logOut)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { showDeleteAccountDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("btn_delete_account")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.deleteAccount)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // About Mindful Diet Brand Card with Official Logo
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mindful_logo),
                    contentDescription = strings.aboutTitle,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.aboutDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    // DIETARY PREFERENCES, REGIONAL CUISINES & GOALS DIALOG
    if (showDietGoalsDialog) {
        val dietaryPatterns = listOf("Vegetarian", "Vegan", "Jain", "Eggetarian", "Non-vegetarian")
        var currentPattern by remember(profile) {
            mutableStateOf(profile?.dietaryPattern ?: "Vegetarian")
        }

        val regionalList = listOf(
            "North Indian", "South Indian", "East Indian", "West Indian",
            "Punjabi", "Bengali", "Gujarati", "Maharashtrian", "Odia"
        )
        var currentRegions by remember(profile) {
            mutableStateOf(profile?.regionalPreferences?.split(",")?.filter { it.isNotBlank() } ?: listOf("North Indian", "South Indian"))
        }

        val spiceList = listOf("Mild", "Medium", "Spicy")
        var currentSpice by remember(profile) {
            mutableStateOf(profile?.spiceLevel ?: "Medium")
        }

        val goalsList = listOf(
            "Balanced eating",
            "Weight management",
            "Better meal planning",
            "Improved dietary variety",
            "Healthy eating habits"
        )
        var currentGoals by remember(profile) {
            mutableStateOf(profile?.goals?.split(",")?.filter { it.isNotBlank() } ?: listOf("Balanced eating"))
        }

        AlertDialog(
            onDismissRequest = { showDietGoalsDialog = false },
            title = { Text("Dietary Pattern, Cuisines & Goals", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Dietary Pattern:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dietaryPatterns.forEach { p ->
                            FilterChip(
                                selected = currentPattern == p,
                                onClick = { currentPattern = p },
                                label = { Text(p) }
                            )
                        }
                    }

                    Text("Regional Cuisines:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        regionalList.forEach { reg ->
                            val isSel = currentRegions.contains(reg)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    currentRegions = if (isSel) currentRegions - reg else currentRegions + reg
                                },
                                label = { Text(reg) }
                            )
                        }
                    }

                    Text("Spice Preference:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        spiceList.forEach { s ->
                            FilterChip(
                                selected = currentSpice == s,
                                onClick = { currentSpice = s },
                                label = { Text(s) }
                            )
                        }
                    }

                    Text("Wellness Goals:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        goalsList.forEach { g ->
                            val isSel = currentGoals.contains(g)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    currentGoals = if (isSel) currentGoals - g else currentGoals + g
                                },
                                label = { Text(g) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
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
                    viewModel.showMessage("Dietary preferences updated.")
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDietGoalsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // BODY METRICS & DAILY TARGETS DIALOG
    if (showBodyTargetsDialog) {
        var ageInput by remember(profile) { mutableStateOf(profile?.age?.toString() ?: "") }
        var heightInput by remember(profile) { mutableStateOf(profile?.heightCm?.toString() ?: "") }
        var weightInput by remember(profile) { mutableStateOf(profile?.weightKg?.toString() ?: "") }
        val activityLevels = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
        var currentActivity by remember(profile) { mutableStateOf(profile?.activityLevel ?: "Lightly Active") }
        var stepTargetInput by remember(profile) { mutableStateOf(profile?.dailyStepTarget?.toString() ?: "8000") }
        var waterTargetInput by remember(profile) { mutableStateOf(profile?.dailyWaterTargetMl?.toString() ?: "2500") }

        val ageInt = ageInput.toIntOrNull()
        val heightF = heightInput.toFloatOrNull()
        val weightF = weightInput.toFloatOrNull()
        val calorieEstimation = NutritionCalculator.estimateDailyCalorieNeed(
            age = ageInt,
            heightCm = heightF,
            weightKg = weightF,
            activityLevel = currentActivity,
            goals = profile?.goals ?: ""
        )

        AlertDialog(
            onDismissRequest = { showBodyTargetsDialog = false },
            title = { Text("Body Metrics & Daily Health Targets", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Enter body metrics for ICMR calculation:", style = MaterialTheme.typography.bodySmall)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it },
                            label = { Text("Age") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it },
                            label = { Text("Height (cm)") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text("Weight (kg)") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    Text("Activity Level:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activityLevels.forEach { lvl ->
                            FilterChip(
                                selected = currentActivity == lvl,
                                onClick = { currentActivity = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = stepTargetInput,
                            onValueChange = { stepTargetInput = it },
                            label = { Text("Daily Steps") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterTargetInput,
                            onValueChange = { waterTargetInput = it },
                            label = { Text("Water (ml)") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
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
                                    text = "Estimated ICMR Calorie Need: ${calorieEstimation.estimatedCalories} kcal/day",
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
                Button(onClick = {
                    profile?.let {
                        val computedCalories = if (calorieEstimation.isAvailable) calorieEstimation.estimatedCalories else it.targetCalories
                        viewModel.updateProfile(
                            it.copy(
                                age = ageInt,
                                heightCm = heightF,
                                weightKg = weightF,
                                activityLevel = currentActivity,
                                dailyStepTarget = stepTargetInput.toIntOrNull() ?: 8000,
                                dailyWaterTargetMl = waterTargetInput.toIntOrNull() ?: 2500,
                                targetCalories = computedCalories
                            )
                        )
                    }
                    showBodyTargetsDialog = false
                    viewModel.showMessage("Body metrics and daily targets updated.")
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBodyTargetsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // METHODOLOGY EXPLANATION DIALOG
    if (showMethodologyDialog) {
        AlertDialog(
            onDismissRequest = { showMethodologyDialog = false },
            title = { Text("Nutrition Estimation Methodology", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Mindful Diet strictly employs deterministic mathematical formulations and official Indian nutrient tables without predictive AI models:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("1. Basal Metabolic Rate (BMR):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("Calculated via the validated Mifflin-St Jeor equation: BMR = 10×Weight(kg) + 6.25×Height(cm) - 5×Age - 78.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("2. Physical Activity Ratios (PAR):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("ICMR-NIN Activity factors (1.2 for Sedentary up to 1.725 for Heavy Activity).", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("3. Food Composition Data:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("Derived from the Indian Food Composition Tables (IFCT) developed by the National Institute of Nutrition (NIN) and Indian Council of Medical Research (ICMR).", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("4. Household Portions:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("Authentic Indian household conversions tailored by item density (e.g. 1 Katori dal = 180g, 1 Katori rice = 150g, 1 Phulka = 30g). Missing values are displayed as 'Unknown', never zeroed or fabricated.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showMethodologyDialog = false }) {
                    Text("Understood")
                }
            }
        )
    }

    // ALLERGIES & EXCLUSIONS DIALOG
    if (showAllergiesDialog) {
        val standardAllergies = listOf("Peanuts", "Tree nuts", "Dairy", "Gluten", "Soy", "Mustard", "Sesame", "Egg")
        var currentAllergies by remember(profile) {
            mutableStateOf(profile?.allergies?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        }

        val standardExclusions = listOf("Onion", "Garlic", "Refined sugar", "Deep fried", "High sodium")
        var currentExclusions by remember(profile) {
            mutableStateOf(profile?.exclusions?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        }

        AlertDialog(
            onDismissRequest = { showAllergiesDialog = false },
            title = { Text("Allergies & Exclusions") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Declared Allergens:", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardAllergies.forEach { a ->
                            val sel = currentAllergies.contains(a)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentAllergies = if (sel) currentAllergies - a else currentAllergies + a
                                },
                                label = { Text(a) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Ingredient Exclusions:", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardExclusions.forEach { e ->
                            val sel = currentExclusions.contains(e)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentExclusions = if (sel) currentExclusions - e else currentExclusions + e
                                },
                                label = { Text(e) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    profile?.let {
                        viewModel.updateProfile(
                            it.copy(
                                allergies = currentAllergies.joinToString(","),
                                exclusions = currentExclusions.joinToString(",")
                            )
                        )
                    }
                    showAllergiesDialog = false
                    viewModel.showMessage("Allergies and exclusions updated.")
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAllergiesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // PANTRY & COOKWARE DIALOG
    if (showPantryDialog) {
        val suggestedIngredients = listOf(
            "Atta", "Rice", "Moong Dal", "Toor Dal", "Chana", "Paneer",
            "Mustard Oil", "Ghee", "Turmeric", "Cumin", "Ginger", "Curd", "Salt"
        )
        var currentPantry by remember(profile) {
            mutableStateOf(profile?.confirmedPantry?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        }

        val availableCookware = listOf(
            "Kadai", "Tawa", "Pressure Cooker", "Mixer Grinder", "Tadka Pan", "Steamer"
        )
        var currentEquipment by remember(profile) {
            mutableStateOf(profile?.confirmedEquipment?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        }

        AlertDialog(
            onDismissRequest = { showPantryDialog = false },
            title = { Text("Confirmed Pantry & Cookware") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Confirmed Pantry Ingredients:", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestedIngredients.forEach { ing ->
                            val sel = currentPantry.contains(ing)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentPantry = if (sel) currentPantry - ing else currentPantry + ing
                                },
                                label = { Text(ing) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Confirmed Kitchen Cookware:", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableCookware.forEach { cw ->
                            val sel = currentEquipment.contains(cw)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentEquipment = if (sel) currentEquipment - cw else currentEquipment + cw
                                },
                                label = { Text(cw) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    profile?.let {
                        viewModel.updateProfile(
                            it.copy(
                                confirmedPantry = currentPantry.joinToString(","),
                                confirmedEquipment = currentEquipment.joinToString(",")
                            )
                        )
                    }
                    showPantryDialog = false
                    viewModel.showMessage("Pantry and kitchen cookware updated.")
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPantryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // CHANGE PASSWORD DIALOG
    if (showChangePasswordDialog) {
        val uid = viewModel.activeUserId.collectAsState().value
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column {
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_current_password")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password (min 8 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_new_password")
                    )
                    if (passChangeError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(passChangeError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // PRIVACY & CONSENT DIALOG
    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text("Privacy & Data Ownership", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "1. Personal Data Isolation: Your meal logs, water logs, steps, and profile are associated strictly with your user account ID.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "2. No External AI API Sharing: Mindful Diet operates 100% deterministically. Your private food, body, or health habits are NEVER dispatched to external Large Language Models or advertising brokers.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "3. Right to Erasure: You have the unconditional right to erase all your logs, profile, and account data instantly at any time.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showConsentDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // DELETE ACCOUNT CONFIRMATION DIALOG
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Permanently Delete Account?") },
            text = {
                Text("This action is irreversible. All your meal history, water logs, step logs, and profile records will be permanently erased immediately.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.handleDeleteAccount {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_delete_account")
                ) {
                    Text("Yes, Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // EDIT NAME DIALOG
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Display Name", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter your name as you would like it to appear on your profile:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editNameInput,
                        onValueChange = { editNameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_name")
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
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            viewModel = viewModel,
            initialTab = feedbackInitialTab,
            onDismiss = { showFeedbackDialog = false }
        )
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showTermsOfServiceDialog) {
        TermsOfServiceDialog(
            onDismiss = { showTermsOfServiceDialog = false }
        )
    }
}
