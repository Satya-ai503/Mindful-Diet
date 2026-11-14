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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
    var showOmniVoiceKeyDialog by remember { mutableStateOf(false) }
    var omniVoiceKeyInput by remember { mutableStateOf(viewModel.getEffectiveOmniVoiceApiKey()) }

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

    LaunchedEffect(Unit) {
        viewModel.refreshTodayData()
    }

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
                                text = "${com.example.ui.i18n.AppLocalizer.localizeDietaryPattern(profile?.dietaryPattern ?: "Vegetarian", strings.language)} • ${com.example.ui.i18n.AppLocalizer.localizeSpice(profile?.spiceLevel ?: "Medium", strings.language)} ${strings.spiceLevel}",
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

                val localizedGoals = profile?.goals?.split(",")?.filter { it.isNotBlank() }?.map { com.example.ui.i18n.AppLocalizer.localizeGoal(it.trim(), strings.language) } ?: listOf(com.example.ui.i18n.AppLocalizer.localizeGoal("Balanced eating", strings.language))
                val localizedRegions = profile?.regionalPreferences?.split(",")?.filter { it.isNotBlank() }?.map { com.example.ui.i18n.AppLocalizer.localizeRegion(it.trim(), strings.language) } ?: listOf("North Indian", "South Indian")
                Text("${strings.activeGoals}: ${localizedGoals.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                Text("${strings.regionalCuisine}: ${localizedRegions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${strings.dailyTargets}: ${profile?.dailyStepTarget ?: 8000} ${strings.steps.lowercase()} • ${profile?.dailyWaterTargetMl ?: 2500} ml ${strings.water.lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(strings.appearanceAccessibility, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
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
                            Text(strings.darkTheme, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(strings.darkThemeSubtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text(strings.highContrast, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(strings.highContrastSubtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(strings.dietaryWellnessSettings, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showDietGoalsDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_edit_diet_goals")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.dietaryPatternCuisinesGoals)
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
                        Text(strings.bodyMetricsDailyTargets)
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
                        Text(strings.manageAllergiesExclusions)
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
                        Text(strings.managePantryCookware)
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
                        Text(strings.nutritionEstimationMethodology)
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
                        Text(strings.runCompleteSetupWizard)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        omniVoiceKeyInput = viewModel.getEffectiveOmniVoiceApiKey()
                        showOmniVoiceKeyDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_manage_omni_voice_key")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.omniVoiceKeyDialogTitle)
                        }
                        Text(
                            text = viewModel.getOmniVoiceKeyDisplay(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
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
                        Text(strings.consentOverview)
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
            title = { Text(strings.dietaryPatternCuisinesGoals, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("${strings.dietaryPattern}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dietaryPatterns.forEach { p ->
                            FilterChip(
                                selected = currentPattern == p,
                                onClick = { currentPattern = p },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeDietaryPattern(p, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.regionalCuisine}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        regionalList.forEach { reg ->
                            val isSel = currentRegions.contains(reg)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    currentRegions = if (isSel) currentRegions - reg else currentRegions + reg
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeRegion(reg, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.spiceLevel}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        spiceList.forEach { s ->
                            FilterChip(
                                selected = currentSpice == s,
                                onClick = { currentSpice = s },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeSpice(s, strings.language)) }
                            )
                        }
                    }

                    Text("${strings.activeGoals}:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        goalsList.forEach { g ->
                            val isSel = currentGoals.contains(g)
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    currentGoals = if (isSel) currentGoals - g else currentGoals + g
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeGoal(g, strings.language)) }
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
                    viewModel.showMessage(if (strings.language == AppLanguage.HINDI) "आहार प्राथमिकताएं अपडेट हो गईं।" else "Dietary preferences updated.")
                }) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDietGoalsDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // BODY METRICS & DAILY TARGETS DIALOG
    if (showBodyTargetsDialog) {
        val initialFtIn = remember(profile) { NutritionCalculator.cmToFeetInches(profile?.heightCm) }
        var ageInput by remember(profile) { mutableStateOf(profile?.age?.toString() ?: "") }
        var heightFeetInput by remember(profile) { mutableStateOf(initialFtIn.first) }
        var heightInchesInput by remember(profile) { mutableStateOf(initialFtIn.second) }
        var weightInput by remember(profile) { mutableStateOf(profile?.weightKg?.toString() ?: "") }
        val activityLevels = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
        var currentActivity by remember(profile) { mutableStateOf(profile?.activityLevel ?: "Lightly Active") }
        var stepTargetInput by remember(profile) { mutableStateOf(profile?.dailyStepTarget?.toString() ?: "8000") }
        var waterTargetInput by remember(profile) { mutableStateOf(profile?.dailyWaterTargetMl?.toString() ?: "2500") }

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

        AlertDialog(
            onDismissRequest = { showBodyTargetsDialog = false },
            title = { Text(strings.bodyMetricsDailyTargets, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.bodyMetricsPrompt, style = MaterialTheme.typography.bodySmall)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.ageLabel) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text(strings.weightKgLabel) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = heightFeetInput,
                            onValueChange = { heightFeetInput = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.heightFeetLabel) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("input_profile_height_feet")
                        )
                        OutlinedTextField(
                            value = heightInchesInput,
                            onValueChange = { heightInchesInput = it.filter { char -> char.isDigit() } },
                            label = { Text(strings.heightInchesLabel) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("input_profile_height_inches")
                        )
                    }
                    if (heightF != null) {
                        Text(
                            text = "≈ ${heightF} cm",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Text(strings.activityLevelLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activityLevels.forEach { lvl ->
                            FilterChip(
                                selected = currentActivity == lvl,
                                onClick = { currentActivity = lvl },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeActivity(lvl, strings.language)) }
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
                            label = { Text(strings.dailyStepsLabel) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterTargetInput,
                            onValueChange = { waterTargetInput = it },
                            label = { Text(strings.waterMlLabel) },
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
                    viewModel.showMessage(if (strings.language == AppLanguage.HINDI) "शारीरिक माप और लक्ष्य अपडेट हो गए।" else "Body metrics and daily targets updated.")
                }) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBodyTargetsDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // METHODOLOGY EXPLANATION DIALOG
    if (showMethodologyDialog) {
        AlertDialog(
            onDismissRequest = { showMethodologyDialog = false },
            title = { Text(strings.nutritionEstimationMethodology, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = strings.methodologyIntro,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.methodologyBmrTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyBmrDesc, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.methodologyParTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyParDesc, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.methodologyDataTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyDataDesc, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.methodologyPortionTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(strings.methodologyPortionDesc, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showMethodologyDialog = false }) {
                    Text(strings.understood)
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

        var customDialogType by remember { mutableStateOf<String?>(null) } // "allergen" or "exclusion"
        var customInputText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAllergiesDialog = false },
            title = { Text(strings.allergiesExclusions, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(strings.declaredAllergens, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardAllergies.forEach { a ->
                            val sel = currentAllergies.contains(a)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentAllergies = if (sel) currentAllergies - a else currentAllergies + a
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeAllergen(a, strings.language)) }
                            )
                        }
                        // Custom user-typed allergens
                        val customAllergies = currentAllergies.filterNot { standardAllergies.contains(it) }
                        customAllergies.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentAllergies = currentAllergies - custom },
                                label = { Text(custom) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $custom",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                        // + Other button
                        FilterChip(
                            selected = false,
                            onClick = {
                                customInputText = ""
                                customDialogType = "allergen"
                            },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("btn_profile_other_allergen")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(strings.ingredientExclusions, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardExclusions.forEach { e ->
                            val sel = currentExclusions.contains(e)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentExclusions = if (sel) currentExclusions - e else currentExclusions + e
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeExclusion(e, strings.language)) }
                            )
                        }
                        // Custom user-typed exclusions
                        val customExclusions = currentExclusions.filterNot { standardExclusions.contains(it) }
                        customExclusions.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentExclusions = currentExclusions - custom },
                                label = { Text(custom) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $custom",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                        // + Other button
                        FilterChip(
                            selected = false,
                            onClick = {
                                customInputText = ""
                                customDialogType = "exclusion"
                            },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("btn_profile_other_exclusion")
                        )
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
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAllergiesDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        // Sub-dialog for typing custom allergen or exclusion
        customDialogType?.let { type ->
            val title = if (type == "allergen") strings.addCustomAllergenTitle else strings.addCustomExclusionTitle
            AlertDialog(
                onDismissRequest = {
                    customInputText = ""
                    customDialogType = null
                },
                title = { Text(title, fontWeight = FontWeight.Bold) },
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
                                .testTag("input_profile_custom_other")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val items = customInputText.split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .map { it.replaceFirstChar { c -> c.uppercase() } }
                            if (items.isNotEmpty()) {
                                if (type == "allergen") {
                                    currentAllergies = (currentAllergies + items).distinct()
                                } else {
                                    currentExclusions = (currentExclusions + items).distinct()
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
                    TextButton(
                        onClick = {
                            customInputText = ""
                            customDialogType = null
                        }
                    ) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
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

        var customPantryDialogType by remember { mutableStateOf<String?>(null) } // "pantry" or "cookware"
        var customPantryInputText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPantryDialog = false },
            title = { Text(strings.pantryCookware, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(strings.confirmedPantryIngredients, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestedIngredients.forEach { ing ->
                            val sel = currentPantry.contains(ing)
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    currentPantry = if (sel) currentPantry - ing else currentPantry + ing
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizePantry(ing, strings.language)) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        // Custom pantry items
                        val customPantry = currentPantry.filterNot { suggestedIngredients.contains(it) }
                        customPantry.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentPantry = currentPantry - custom },
                                label = { Text(custom) },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $custom",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                        // + Other button
                        FilterChip(
                            selected = false,
                            onClick = {
                                customPantryInputText = ""
                                customPantryDialogType = "pantry"
                            },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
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
                                onClick = {
                                    currentEquipment = if (sel) currentEquipment - cw else currentEquipment + cw
                                },
                                label = { Text(com.example.ui.i18n.AppLocalizer.localizeCookware(cw, strings.language)) },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        // Custom cookware items
                        val customCookware = currentEquipment.filterNot { availableCookware.contains(it) }
                        customCookware.forEach { custom ->
                            FilterChip(
                                selected = true,
                                onClick = { currentEquipment = currentEquipment - custom },
                                label = { Text(custom) },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $custom",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                        // + Other button
                        FilterChip(
                            selected = false,
                            onClick = {
                                customPantryInputText = ""
                                customPantryDialogType = "cookware"
                            },
                            label = { Text("+ ${strings.otherLabel}") },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("btn_profile_other_cookware")
                        )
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
                    viewModel.showMessage(if (strings.language == AppLanguage.HINDI) "रसोई सामग्री और बर्तन अपडेट हो गए।" else "Pantry and kitchen cookware updated.")
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPantryDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )

        // Sub-dialog for typing custom pantry or cookware item
        customPantryDialogType?.let { type ->
            val title = if (type == "pantry") strings.addCustomPantryTitle else strings.addCustomCookwareTitle
            AlertDialog(
                onDismissRequest = {
                    customPantryInputText = ""
                    customPantryDialogType = null
                },
                title = { Text(title, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = strings.separateMultipleWithCommas,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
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
                            val items = customPantryInputText.split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .map { it.replaceFirstChar { c -> c.uppercase() } }
                            if (items.isNotEmpty()) {
                                if (type == "pantry") {
                                    currentPantry = (currentPantry + items).distinct()
                                } else {
                                    currentEquipment = (currentEquipment + items).distinct()
                                }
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
                    TextButton(
                        onClick = {
                            customPantryInputText = ""
                            customPantryDialogType = null
                        }
                    ) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
    }

    // CHANGE PASSWORD DIALOG
    if (showChangePasswordDialog) {
        val uid = viewModel.activeUserId.collectAsState().value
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
                        modifier = Modifier.fillMaxWidth().testTag("input_current_password")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(strings.newPasswordLabel) },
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
                    Text(strings.update)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // PRIVACY & CONSENT DIALOG
    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text(strings.privacyDataOwnershipTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = strings.privacyDataPoint1,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.privacyDataPoint2,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.privacyDataPoint3,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showConsentDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    // DELETE ACCOUNT CONFIRMATION DIALOG
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(strings.deleteAccountPrompt) },
            text = {
                Text(strings.deleteAccountWarning)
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
                    Text(strings.yesDeleteEverything)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(strings.cancel)
                }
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
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(strings.cancel)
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

    if (showOmniVoiceKeyDialog) {
        AlertDialog(
            onDismissRequest = { showOmniVoiceKeyDialog = false },
            title = {
                Text(
                    text = strings.omniVoiceKeyDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${strings.omniVoiceKeyActive}: ${viewModel.getOmniVoiceKeyDisplay()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = omniVoiceKeyInput,
                        onValueChange = { omniVoiceKeyInput = it },
                        label = { Text(strings.omniVoiceKeyDialogTitle) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_profile_omni_voice_key")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (omniVoiceKeyInput.isNotBlank()) {
                            viewModel.saveOmniVoiceApiKey(omniVoiceKeyInput)
                        }
                        showOmniVoiceKeyDialog = false
                    },
                    modifier = Modifier.testTag("btn_save_profile_omni_voice_key")
                ) {
                    Text(strings.omniVoiceSaveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOmniVoiceKeyDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
