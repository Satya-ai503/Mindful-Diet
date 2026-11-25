package com.example.ui.i18n

import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()) {
                "hi" -> HINDI
                else -> ENGLISH
            }
        }
    }
}

interface AppStrings {
    val language: AppLanguage

    // App Brand & Navigation
    val appName: String
    val appTagline: String
    val navHome: String
    val navMeals: String
    val navAiStudio: String
    val navNutriGuide: String
    val navProgress: String
    val navProfile: String
    val navQuickLog: String

    // Common Actions
    val save: String
    val saveChanges: String
    val cancel: String
    val cancelBtn: String
    val close: String
    val update: String
    val delete: String
    val edit: String
    val confirm: String
    val back: String
    val search: String
    val all: String
    val understood: String
    val changeBtn: String
    val addBtn: String
    val languageLabel: String
    val selectLanguage: String
    val english: String
    val hindi: String
    val syncCloudData: String
    val unknown: String

    // Home Screen
    val namaste: String
    val mindfulNutrition: String
    val calories: String
    val target: String
    val targetUnset: String
    val consumed: String
    val remaining: String
    val protein: String
    val carbs: String
    val fat: String
    val fiber: String
    val water: String
    val steps: String
    val quickLogMeal: String
    val addWater: String
    val updateSteps: String
    val todaysMeals: String
    val noMealsLoggedToday: String
    val activeDietaryBanner: String
    val aiBannerTitle: String
    val aiBannerSubtitle: String
    val openAiStudio: String
    val logDailySteps: String
    val enterStepsPrompt: String
    val stepCountLabel: String
    val emptyMealCategory: String

    // Meals Screen
    val mealPlannerTitle: String
    val breakfast: String
    val lunch: String
    val dinner: String
    val snack: String
    val addFood: String
    val portion: String
    val searchFoodPlaceholder: String
    val noFoodsFound: String
    val foodLogEmpty: String
    val katori: String
    val rotiUnit: String
    val gramUnit: String
    val cupUnit: String
    val pieceUnit: String

    // AI Studio
    val aiStudioTitle: String
    val aiStudioSubtitle: String
    val tabFoodFit: String
    val tabRecipes: String
    val tabChefChat: String
    val foodFitSearchPlaceholder: String
    val assessFoodFitBtn: String
    val goodFitBadge: String
    val couldAdjustBadge: String
    val checkFirstBadge: String
    val generateRecipesBtn: String
    val prepTimeLabel: String
    val cookTimeLabel: String
    val servingsLabel: String
    val ingredientsLabel: String
    val instructionsLabel: String
    val cookwareLabel: String
    val substitutionsLabel: String
    val logRecipeToMealsBtn: String
    val verifiedNutritionTitle: String
    val chefChatTitle: String
    val chefChatSubtitle: String
    val chefInputPlaceholder: String
    val sendBtn: String
    val promptQuickDinner: String
    val promptPaneerSub: String
    val promptJainTips: String
    val retryAssessment: String
    val retryGeneration: String
    val requiredEquipment: String
    val stepByStepInstructions: String
    val suggestedSubstitutions: String
    val mins: String
    val servings: String
    val pantryMatched: String

    // Profile & Settings
    val profileTitle: String
    val profileSubtitle: String
    val dietaryPattern: String
    val regionalCuisine: String
    val spiceLevel: String
    val allergiesExclusions: String
    val pantryCookware: String
    val darkMode: String
    val highContrast: String
    val changePassword: String
    val logOut: String
    val deleteAccount: String
    val aboutTitle: String
    val aboutDescription: String
    val editName: String
    val activeGoals: String
    val dailyTargets: String
    val appearanceAccessibility: String
    val darkTheme: String
    val darkThemeSubtitle: String
    val highContrastSubtitle: String
    val dietaryWellnessSettings: String
    val dietaryPatternCuisinesGoals: String
    val bodyMetricsDailyTargets: String
    val manageAllergiesExclusions: String
    val managePantryCookware: String
    val nutritionEstimationMethodology: String
    val runCompleteSetupWizard: String
    val consentOverview: String
    val declaredAllergens: String
    val ingredientExclusions: String
    val confirmedPantryIngredients: String
    val confirmedKitchenCookware: String
    val separateMultipleWithCommas: String
    val bodyMetricsPrompt: String
    val ageLabel: String
    val heightCmLabel: String
    val heightFeetLabel: String
    val heightInchesLabel: String
    val heightFeetOptionalLabel: String
    val heightInchesOptionalLabel: String
    val weightKgLabel: String
    val activityLevelLabel: String
    val dailyStepsLabel: String
    val waterMlLabel: String
    val estimatedIcmrNeed: String
    val currentPasswordLabel: String
    val newPasswordLabel: String
    val deleteAccountPrompt: String
    val deleteAccountWarning: String
    val yesDeleteEverything: String
    val editDisplayNameTitle: String
    val editDisplayNamePrompt: String
    val methodologyIntro: String
    val methodologyBmrTitle: String
    val methodologyBmrDesc: String
    val methodologyParTitle: String
    val methodologyParDesc: String
    val methodologyDataTitle: String
    val methodologyDataDesc: String
    val methodologyPortionTitle: String
    val methodologyPortionDesc: String
    val privacyDataOwnershipTitle: String
    val privacyDataPoint1: String
    val privacyDataPoint2: String
    val privacyDataPoint3: String

    // Auth Screen
    val loginTab: String
    val registerTab: String
    val emailLabel: String
    val passwordLabel: String
    val fullNameLabel: String
    val confirmPasswordLabel: String
    val forgotPassword: String
    val continueWithGoogle: String
    val orDivider: String

    // Quick Log Dialog
    val quickLogTitle: String
    val selectMealType: String
    val enterPortion: String
    val foodDatabaseTab: String
    val manualEntryTab: String
    val searchFoodLabel: String
    val noItemsFoundCategory: String
    val noItemsFoundQuery: String
    val addViaManualEntry: String
    val portionQuantityMeasurement: String
    val estimatedNutritionFor: String
    val mealOrDishName: String
    val qtyLabel: String
    val unitLabel: String
    val caloriesKcalLabel: String
    val proteinGLabel: String
    val carbsGLabel: String
    val fatGLabel: String

    // Progress Screen
    val activeWellnessGoals: String
    val progressTrendsTitle: String
    val progressTrendsSubtitle: String
    val intelligentFoodAssessment: String
    val intelligentFoodSubtitle: String

    // Onboarding Screen
    val stepOf: String
    val skipBtn: String
    val continueBtn: String
    val skipOptional: String
    val confirmStartDiet: String
    val step1Title: String
    val step1Subtitle: String
    val step2Title: String
    val step2Subtitle: String
    val step3Title: String
    val step3Subtitle: String
    val step4Title: String
    val step4Subtitle: String
    val step5Title: String
    val step5Subtitle: String
    val step6Title: String
    val step6Subtitle: String
    val step7Title: String
    val step7Subtitle: String
    val step8Title: String
    val step8Subtitle: String

    // Gemini API Key Fallback
    val geminiApiKeyLabel: String
    val geminiApiKeyDescription: String
    val setGeminiKey: String
    val geminiKeyConfigured: String
    val geminiKeyNotConfigured: String

    // Feedback & Community
    val feedbackSectionTitle: String
    val feedbackSectionSubtitle: String
    val shareFeedbackBtn: String
    val communityFeedbacksTab: String
    val shareFeedbackTab: String
    val feedbackRatingLabel: String
    val feedbackCategoryLabel: String
    val feedbackTitleHint: String
    val feedbackCommentHint: String
    val submitFeedbackBtn: String
    val feedbackSuccessMsg: String
    val noFeedbacksYet: String

    // Legal & Compliance
    val privacyPolicyTitle: String
    val termsOfServiceTitle: String
    val legalAndPoliciesTitle: String
    val termsAndPrivacyNotice: String

    // Custom Other Items
    val otherLabel: String
    val addCustomAllergenTitle: String
    val addCustomExclusionTitle: String
    val addCustomPantryTitle: String
    val addCustomCookwareTitle: String
    val addCustomItemHint: String
    val customItemExample: String
    val zeroTrustSafetyTitle: String
    val zeroTrustSafetyDesc: String
    val analyzingAiLogic: String
    val evaluatingIngredients: String
    val assessmentFailed: String
    val clinicalEvaluationBreakdown: String
    val missingPantryItemsLabel: String
    val icmrValidatedSubstitutions: String
    val verifiedBadge: String
    val hideRecipeDetails: String
    val viewIngredientsInstructions: String
    val chefThinking: String
    val ayurvedicBalance: String
    val ayurvedicAffinity: String

    // Omni Voice Assistant (Recipe Details)
    val omniVoiceTitle: String
    val omniVoiceSubtitle: String
    val omniVoiceAskChefBtn: String
    val omniVoiceListening: String
    val omniVoiceSpeaking: String
    val omniVoiceTapToSpeak: String
    val omniVoiceStopSpeaking: String
    val omniVoiceStopListening: String
    val omniVoiceReplayAudio: String
    val omniVoicePermissionRationale: String
    val omniVoiceInputPlaceholder: String
    val omniVoiceQuickSub: String
    val omniVoiceQuickAyurveda: String
    val omniVoiceQuickStepTip: String
    val omniVoiceWelcomeFmt: String
    val omniVoiceKeyActive: String
    val omniVoiceKeyConfigured: String
    val omniVoiceKeyDialogTitle: String
    val omniVoiceSaveKey: String
    val omniVoiceEditKey: String

    // NutriBites FRD Redesign Keys
    val mealsAndDiaryTitle: String
    val tabMyDiary: String
    val tabFindRecipes: String
    val tabCheckFood: String
    val nutriGuideTitle: String
    val nutriGuideSubtitle: String
    val tabAskMindful: String
    val tabCreateRecipes: String
    val tabUnderstandMeals: String
    val howMindfulWorks: String
    val eatingInsightsTitle: String
    val viewAllInsights: String
    val noMealsLoggedLabel: String
    val recordedZeroKcal: String
    val partialNutritionBadge: String
    val aboveGoalSuffix: String
    val notSetLabel: String
    val moveMealBtn: String
    val deleteMealBtn: String
    val mergeMealsBtn: String
    val themeModeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val understandThisTrend: String
    val reviewTranscriptTitle: String
    val confirmAndSendBtn: String
    val discardBtn: String
    val replaceTotalOption: String
    val addAmountOption: String
}

val EnglishStrings: AppStrings = object : AppStrings {
    override val language = AppLanguage.ENGLISH
    override val appName = "NutriBites"
    override val appTagline = "India-First Wellness & Culturally Rooted Nutrition"
    override val navHome = "Home"
    override val navMeals = "Meals"
    override val navAiStudio = "AI Studio"
    override val navNutriGuide = "Nutri Guide"
    override val navProgress = "Progress"
    override val navProfile = "Profile"
    override val navQuickLog = "Log"

    override val save = "Save"
    override val saveChanges = "Save Changes"
    override val cancel = "Cancel"
    override val cancelBtn = "Cancel"
    override val close = "Close"
    override val update = "Update"
    override val delete = "Delete"
    override val edit = "Edit"
    override val confirm = "Confirm"
    override val back = "Back"
    override val search = "Search"
    override val all = "All"
    override val understood = "Understood"
    override val changeBtn = "Change"
    override val addBtn = "Add"
    override val languageLabel = "Language / भाषा"
    override val selectLanguage = "Select Language / भाषा चुनें"
    override val english = "English"
    override val hindi = "हिन्दी"
    override val syncCloudData = "Sync Cloud Data"
    override val unknown = "Unknown"

    override val namaste = "Namaste"
    override val mindfulNutrition = "Mindful Nutrition"
    override val calories = "Calories"
    override val target = "Target"
    override val targetUnset = "Unset"
    override val consumed = "Consumed"
    override val remaining = "Remaining"
    override val protein = "Protein"
    override val carbs = "Carbs"
    override val fat = "Fat"
    override val fiber = "Fiber"
    override val water = "Water"
    override val steps = "Steps"
    override val quickLogMeal = "Quick Log Meal"
    override val addWater = "+250 ml Water"
    override val updateSteps = "Update Steps"
    override val todaysMeals = "Today's Meals"
    override val noMealsLoggedToday = "No meals logged yet today"
    override val activeDietaryBanner = "Active Dietary Protocol"
    override val aiBannerTitle = "AI Food-Fit & Recipes"
    override val aiBannerSubtitle = "Check dish suitability with ICMR standards or generate customized recipes"
    override val openAiStudio = "Open Studio"
    override val logDailySteps = "Log Daily Steps"
    override val enterStepsPrompt = "Enter steps verified from your pedometer or fitness tracker:"
    override val stepCountLabel = "Step Count"
    override val emptyMealCategory = "No items logged yet for this category."

    override val mealPlannerTitle = "Meal Planner & Food Diary"
    override val breakfast = "Breakfast"
    override val lunch = "Lunch"
    override val dinner = "Dinner"
    override val snack = "Snacks"
    override val addFood = "Add Food"
    override val portion = "Portion"
    override val searchFoodPlaceholder = "Search ICMR Indian foods (e.g. Roti, Dal, Poha)..."
    override val noFoodsFound = "No matching foods found in ICMR database"
    override val foodLogEmpty = "No meals logged for this category"
    override val katori = "Katori"
    override val rotiUnit = "Roti"
    override val gramUnit = "g"
    override val cupUnit = "Cup"
    override val pieceUnit = "Piece"

    override val aiStudioTitle = "AI Nutrition Studio"
    override val aiStudioSubtitle = "Grounded with Google Gemini & ICMR Standards"
    override val tabFoodFit = "Food-Fit Assessment"
    override val tabRecipes = "Personalized Recipes"
    override val tabChefChat = "Ask Mindful Chef"
    override val foodFitSearchPlaceholder = "Enter meal, craving or dish (e.g. Oats Khichdi, Samosa)..."
    override val assessFoodFitBtn = "Assess Food-Fit"
    override val goodFitBadge = "GOOD FIT"
    override val couldAdjustBadge = "COULD ADJUST"
    override val checkFirstBadge = "CHECK FIRST"
    override val generateRecipesBtn = "Generate Personalized Recipes"
    override val prepTimeLabel = "Prep"
    override val cookTimeLabel = "Cook"
    override val servingsLabel = "Servings"
    override val ingredientsLabel = "Ingredients"
    override val instructionsLabel = "Instructions"
    override val cookwareLabel = "Required Cookware"
    override val substitutionsLabel = "Substitutions Applied"
    override val logRecipeToMealsBtn = "Log to Today's Meals"
    override val verifiedNutritionTitle = "Verified ICMR Nutrition"
    override val chefChatTitle = "Mindful Chef Guidance"
    override val chefChatSubtitle = "Ayurvedic & culinary advice grounded in your diet"
    override val chefInputPlaceholder = "Ask Chef about ingredients, Ayurveda, recipes..."
    override val sendBtn = "Send"
    override val promptQuickDinner = "Quick high-protein dinner"
    override val promptPaneerSub = "Substitutions for paneer"
    override val promptJainTips = "Jain digestion tips"
    override val retryAssessment = "Retry Assessment"
    override val retryGeneration = "Retry Generation"
    override val requiredEquipment = "Required Equipment:"
    override val stepByStepInstructions = "Step-by-Step Instructions:"
    override val suggestedSubstitutions = "Suggested Substitutions:"
    override val mins = "mins"
    override val servings = "servings"
    override val pantryMatched = "% pantry"

    override val profileTitle = "Profile & Settings"
    override val profileSubtitle = "Manage your culinary preferences, pantry, safety, and account settings."
    override val dietaryPattern = "Dietary Pattern"
    override val regionalCuisine = "Regional Cuisine"
    override val spiceLevel = "Spice Preference"
    override val allergiesExclusions = "Allergies & Exclusions"
    override val pantryCookware = "Pantry & Cookware"
    override val darkMode = "Dark Mode"
    override val highContrast = "High Contrast Mode"
    override val changePassword = "Change Password"
    override val logOut = "Log Out"
    override val deleteAccount = "Delete Account"
    override val aboutTitle = "About NutriBites"
    override val aboutDescription = "India-First Wellness & Culturally Rooted Nutrition powered by ICMR-NIN & Google Gemini AI"
    override val editName = "Edit Display Name"
    override val activeGoals = "Active Goals"
    override val dailyTargets = "Daily Targets"
    override val appearanceAccessibility = "Appearance & Accessibility"
    override val darkTheme = "Dark Theme"
    override val darkThemeSubtitle = "Comfortable contrast for low light"
    override val highContrastSubtitle = "Strict high contrast for readability"
    override val dietaryWellnessSettings = "Dietary & Wellness Settings"
    override val dietaryPatternCuisinesGoals = "Dietary Pattern, Cuisines & Goals"
    override val bodyMetricsDailyTargets = "Body Metrics & Daily Health Targets"
    override val manageAllergiesExclusions = "Manage Allergies & Exclusions"
    override val managePantryCookware = "Manage Confirmed Pantry & Cookware"
    override val nutritionEstimationMethodology = "Nutrition Estimation Methodology"
    override val runCompleteSetupWizard = "Run Complete Setup Wizard"
    override val consentOverview = "Consent & Data Ownership Overview"
    override val declaredAllergens = "Declared Allergens:"
    override val ingredientExclusions = "Ingredient Exclusions:"
    override val confirmedPantryIngredients = "Confirmed Pantry Ingredients:"
    override val confirmedKitchenCookware = "Confirmed Kitchen Cookware:"
    override val separateMultipleWithCommas = "Separate multiple items with commas if needed."
    override val bodyMetricsPrompt = "Enter body metrics for ICMR calculation:"
    override val ageLabel = "Age"
    override val heightCmLabel = "Height (cm)"
    override val heightFeetLabel = "Feet (ft)"
    override val heightInchesLabel = "Inches (in)"
    override val heightFeetOptionalLabel = "Height (Feet) - Optional"
    override val heightInchesOptionalLabel = "Height (Inches) - Optional"
    override val weightKgLabel = "Weight (kg)"
    override val activityLevelLabel = "Activity Level:"
    override val dailyStepsLabel = "Daily Steps"
    override val waterMlLabel = "Water (ml)"
    override val estimatedIcmrNeed = "Estimated ICMR Calorie Need"
    override val currentPasswordLabel = "Current Password"
    override val newPasswordLabel = "New Password (min 8 chars)"
    override val deleteAccountPrompt = "Permanently Delete Account?"
    override val deleteAccountWarning = "This action is irreversible. All your meal history, water logs, step logs, and profile records will be permanently erased immediately."
    override val yesDeleteEverything = "Yes, Delete Everything"
    override val editDisplayNameTitle = "Edit Display Name"
    override val editDisplayNamePrompt = "Enter your name as you would like it to appear on your profile:"
    override val methodologyIntro = "NutriBites strictly employs deterministic mathematical formulations and official Indian nutrient tables without predictive AI models:"
    override val methodologyBmrTitle = "1. Basal Metabolic Rate (BMR):"
    override val methodologyBmrDesc = "Calculated via the validated Mifflin-St Jeor equation: BMR = 10×Weight(kg) + 6.25×Height(cm) - 5×Age - 78."
    override val methodologyParTitle = "2. Physical Activity Ratios (PAR):"
    override val methodologyParDesc = "ICMR-NIN Activity factors (1.2 for Sedentary up to 1.725 for Heavy Activity)."
    override val methodologyDataTitle = "3. Food Composition Data:"
    override val methodologyDataDesc = "Derived from the Indian Food Composition Tables (IFCT) developed by the National Institute of Nutrition (NIN) and Indian Council of Medical Research (ICMR)."
    override val methodologyPortionTitle = "4. Household Portions:"
    override val methodologyPortionDesc = "Authentic Indian household conversions tailored by item density (e.g. 1 Katori dal = 180g, 1 Katori rice = 150g, 1 Phulka = 30g). Missing values are displayed as 'Unknown', never zeroed or fabricated."
    override val privacyDataOwnershipTitle = "Privacy & Data Ownership"
    override val privacyDataPoint1 = "1. Personal Data Isolation: Your meal logs, water logs, steps, and profile are associated strictly with your user account ID."
    override val privacyDataPoint2 = "2. No External AI API Sharing: NutriBites operates 100% deterministically. Your private food, body, or health habits are NEVER dispatched to external Large Language Models or advertising brokers."
    override val privacyDataPoint3 = "3. Right to Erasure: You have the unconditional right to erase all your logs, profile, and account data instantly at any time."

    override val loginTab = "Login"
    override val registerTab = "Register"
    override val emailLabel = "Email Address"
    override val passwordLabel = "Password"
    override val fullNameLabel = "Full Name"
    override val confirmPasswordLabel = "Confirm Password"
    override val forgotPassword = "Forgot Password?"
    override val continueWithGoogle = "Continue with Google"
    override val orDivider = "or"

    override val quickLogTitle = "Log Food"
    override val selectMealType = "Meal Category"
    override val enterPortion = "Portion Size"
    override val foodDatabaseTab = "Food Database"
    override val manualEntryTab = "Manual Custom Entry"
    override val searchFoodLabel = "Search food (Roti, Dal, Sabzi, Idli...)"
    override val noItemsFoundCategory = "No items found in this category"
    override val noItemsFoundQuery = "No items found for"
    override val addViaManualEntry = "Add via Manual Custom Entry"
    override val portionQuantityMeasurement = "Portion Quantity & Measurement Unit"
    override val estimatedNutritionFor = "Estimated Nutrition for"
    override val mealOrDishName = "Meal or Dish Name"
    override val qtyLabel = "Qty"
    override val unitLabel = "Unit (Katori, Roti...)"
    override val caloriesKcalLabel = "Calories (kcal)"
    override val proteinGLabel = "Protein (g)"
    override val carbsGLabel = "Carbs (g)"
    override val fatGLabel = "Fat (g)"

    override val activeWellnessGoals = "Active Wellness Goals"
    override val progressTrendsTitle = "Progress & Trends"
    override val progressTrendsSubtitle = "Deterministic tracking of meals, hydration, and activity over time."
    override val intelligentFoodAssessment = "Intelligent Food Assessment"
    override val intelligentFoodSubtitle = "Enter a craving, meal name, or dish. Gemini AI analyzes constituents, and our clinical engine strictly verifies your allergens and diet rules."

    override val stepOf = "Step %d of 8"
    override val skipBtn = "Skip"
    override val continueBtn = "Continue"
    override val skipOptional = "Skip Optional Info"
    override val confirmStartDiet = "Confirm & Start NutriBites"
    override val step1Title = "What are your wellness goals?"
    override val step1Subtitle = "Choose up to 3 goals. At least one non-weight goal is included."
    override val step2Title = "Dietary Pattern & Regional Taste"
    override val step2Subtitle = "Tell us about your dietary ethics, favorite regional cuisines, and spice tolerance."
    override val step3Title = "Body Metrics (Optional)"
    override val step3Subtitle = "Used strictly for deterministic ICMR energy calculations. You can leave this blank."
    override val step4Title = "Daily Activity & Hydration"
    override val step4Subtitle = "Set your realistic daily physical movement and hydration targets."
    override val step5Title = "Allergies & Exclusions"
    override val step5Subtitle = "Select any allergens or specific ingredients to exclude. Recipes containing declared allergens will be deterministically blocked."
    override val step6Title = "Confirmed Pantry & Cookware"
    override val step6Subtitle = "Confirm the ingredients and equipment you currently have. Suggested items remain unconfirmed until you explicitly select them."
    override val step7Title = "Calculated ICMR Nutrition Profile"
    override val step7Subtitle = "Based on official Indian Council of Medical Research (ICMR-NIN) dietary guidelines."
    override val step8Title = "Review & Confirm Profile"
    override val step8Subtitle = "Ensure all your dietary preferences, safety limits, and daily targets are accurate."

    override val geminiApiKeyLabel = "Google Gemini API Key"
    override val geminiApiKeyDescription = "Direct fallback when Firebase App Check is unavailable"
    override val setGeminiKey = "Set Gemini Key"
    override val geminiKeyConfigured = "Configured (Active Fallback)"
    override val geminiKeyNotConfigured = "Not Configured"

    override val feedbackSectionTitle = "Feedback & Community"
    override val feedbackSectionSubtitle = "Share suggestions, report issues, and view community feedback"
    override val shareFeedbackBtn = "Share Feedback & Suggestions"
    override val communityFeedbacksTab = "Community Feedback"
    override val shareFeedbackTab = "Submit Feedback"
    override val feedbackRatingLabel = "Overall Experience"
    override val feedbackCategoryLabel = "Category"
    override val feedbackTitleHint = "Brief summary (e.g., More regional recipes)"
    override val feedbackCommentHint = "Tell us what you loved or how we can improve NutriBites..."
    override val submitFeedbackBtn = "Submit Feedback"
    override val feedbackSuccessMsg = "Thank you! Your feedback helps NutriBites improve."
    override val noFeedbacksYet = "No feedback submitted yet. Be the first to share your thoughts!"

    override val privacyPolicyTitle = "Privacy Policy"
    override val termsOfServiceTitle = "Terms of Service"
    override val legalAndPoliciesTitle = "Legal & Policies"
    override val termsAndPrivacyNotice = "By continuing, you agree to our Terms of Service & Privacy Policy"

    override val otherLabel = "Other"
    override val addCustomAllergenTitle = "Add Custom Allergen"
    override val addCustomExclusionTitle = "Add Custom Exclusion"
    override val addCustomPantryTitle = "Add Custom Pantry Item"
    override val addCustomCookwareTitle = "Add Custom Cookware"
    override val addCustomItemHint = "Enter item name here"
    override val customItemExample = "e.g. Shellfish, Oats, Air Fryer"
    override val zeroTrustSafetyTitle = "Zero-Trust Deterministic Safety"
    override val zeroTrustSafetyDesc = "AI proposes dishes, but only our deterministic rule engine can approve allergen safety and dietary compliance."
    override val analyzingAiLogic = "Analyzing with Firebase AI Logic..."
    override val evaluatingIngredients = "Evaluating ingredients against allergens, dietary rules, and Ayurvedic balance."
    override val assessmentFailed = "Assessment Failed"
    override val clinicalEvaluationBreakdown = "Clinical Evaluation Breakdown:"
    override val missingPantryItemsLabel = "Missing pantry items:"
    override val icmrValidatedSubstitutions = "ICMR-Validated Substitutions Diff"
    override val verifiedBadge = "VERIFIED"
    override val hideRecipeDetails = "Hide Recipe Details"
    override val viewIngredientsInstructions = "View Ingredients & Instructions"
    override val chefThinking = "Chef is thinking..."
    override val ayurvedicBalance = "Ayurvedic balance"
    override val ayurvedicAffinity = "Ayurvedic affinity"

    override val omniVoiceTitle = "Mindful Voice AI"
    override val omniVoiceSubtitle = "Interactive Mindful Voice AI chat grounded in this recipe & your diet"
    override val omniVoiceAskChefBtn = "Mindful Voice AI"
    override val omniVoiceListening = "Listening... Speak now"
    override val omniVoiceSpeaking = "Chef is speaking..."
    override val omniVoiceTapToSpeak = "Tap mic to ask Mindful Voice AI"
    override val omniVoiceStopSpeaking = "Stop Audio"
    override val omniVoiceStopListening = "Stop Listening"
    override val omniVoiceReplayAudio = "Replay Voice"
    override val omniVoicePermissionRationale = "Microphone permission is required for voice input. You can also tap a quick prompt or type below."
    override val omniVoiceInputPlaceholder = "Or type a question for Mindful Voice AI..."
    override val omniVoiceQuickSub = "What can I substitute here?"
    override val omniVoiceQuickAyurveda = "Explain Ayurvedic benefits"
    override val omniVoiceQuickStepTip = "Tips for cooking this dish"
    override val omniVoiceWelcomeFmt = "Namaste! I am your Mindful Voice AI. Tap the microphone and ask me about meals, ingredient substitutions, cooking steps, or Ayurvedic balance!"
    override val omniVoiceKeyActive = "Mindful Voice AI Active"
    override val omniVoiceKeyConfigured = "Mindful Voice AI Enabled"
    override val omniVoiceKeyDialogTitle = "Mindful Voice AI Key"
    override val omniVoiceSaveKey = "Save Mindful Voice AI Key"
    override val omniVoiceEditKey = "Edit Key"

    override val mealsAndDiaryTitle = "Meals & Food Diary"
    override val tabMyDiary = "My Diary"
    override val tabFindRecipes = "Find Recipes"
    override val tabCheckFood = "Check Food"
    override val nutriGuideTitle = "Nutri Guide"
    override val nutriGuideSubtitle = "Ask Mindful, create personalized recipes, and understand your logged meals"
    override val tabAskMindful = "Ask Mindful"
    override val tabCreateRecipes = "Create Recipes"
    override val tabUnderstandMeals = "Understand My Meals"
    override val howMindfulWorks = "How Mindful Works"
    override val eatingInsightsTitle = "Eating Insights"
    override val viewAllInsights = "View All"
    override val noMealsLoggedLabel = "No meals logged"
    override val recordedZeroKcal = "0 kcal recorded"
    override val partialNutritionBadge = "Partial nutrition"
    override val aboveGoalSuffix = "above goal"
    override val notSetLabel = "Not set"
    override val moveMealBtn = "Move Meal"
    override val deleteMealBtn = "Delete Meal"
    override val mergeMealsBtn = "Merge into Destination"
    override val themeModeLabel = "App Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val understandThisTrend = "Understand This Trend"
    override val reviewTranscriptTitle = "Review Transcript Before Sending"
    override val confirmAndSendBtn = "Confirm & Send"
    override val discardBtn = "Discard"
    override val replaceTotalOption = "Replace daily total"
    override val addAmountOption = "Add to today's total"
}

val HindiStrings: AppStrings = object : AppStrings {
    override val language = AppLanguage.HINDI
    override val appName = "न्यूट्रीबाइट्स"
    override val appTagline = "भारतीय संस्कृति एवं सचेत पोषण पर आधारित स्वास्थ्य"
    override val navHome = "होम"
    override val navMeals = "भोजन"
    override val navAiStudio = "एआई स्टूडियो"
    override val navNutriGuide = "न्यूट्री गाइड"
    override val navProgress = "प्रगति"
    override val navProfile = "प्रोफ़ाइल"
    override val navQuickLog = "दर्ज करें"

    override val save = "सहेजें"
    override val saveChanges = "बदलाव सहेजें"
    override val cancel = "रद्द करें"
    override val cancelBtn = "रद्द करें"
    override val close = "बंद करें"
    override val update = "अपडेट करें"
    override val delete = "हटाएं"
    override val edit = "बदलें"
    override val confirm = "पुष्टि करें"
    override val back = "पीछे"
    override val search = "खोजें"
    override val all = "सभी"
    override val understood = "समझ गया"
    override val changeBtn = "बदलें"
    override val addBtn = "जोड़ें"
    override val languageLabel = "भाषा / Language"
    override val selectLanguage = "भाषा चुनें / Select Language"
    override val english = "English"
    override val hindi = "हिन्दी"
    override val syncCloudData = "डेटा सिंक करें"
    override val unknown = "अज्ञात"

    override val namaste = "नमस्ते"
    override val mindfulNutrition = "सचेत पोषण"
    override val calories = "कैलोरी"
    override val target = "लक्ष्य"
    override val targetUnset = "सेट नहीं है"
    override val consumed = "सेवन"
    override val remaining = "शेष"
    override val protein = "प्रोटीन"
    override val carbs = "कार्ब्स"
    override val fat = "फैट"
    override val fiber = "फाइबर"
    override val water = "पानी"
    override val steps = "कदम"
    override val quickLogMeal = "भोजन दर्ज करें"
    override val addWater = "+250 मिली पानी"
    override val updateSteps = "कदम दर्ज करें"
    override val todaysMeals = "आज का भोजन"
    override val noMealsLoggedToday = "आज अभी तक कोई भोजन दर्ज नहीं किया गया"
    override val activeDietaryBanner = "सक्रिय आहार नियम"
    override val aiBannerTitle = "एआई खाद्य जांच एवं व्यंजन"
    override val aiBannerSubtitle = "आईसीएमआर मानकों से उपयुक्तता जांचें या अपने अनुसार व्यंजन बनाएं"
    override val openAiStudio = "स्टूडियो खोलें"
    override val logDailySteps = "दैनिक कदम दर्ज करें"
    override val enterStepsPrompt = "अपने पेडोमीटर या फिटनेस ट्रैकर से सत्यापित कदम दर्ज करें:"
    override val stepCountLabel = "कदमों की संख्या"
    override val emptyMealCategory = "इस श्रेणी में अभी कोई भोजन दर्ज नहीं है।"

    override val mealPlannerTitle = "भोजन योजना और डायरी"
    override val breakfast = "नाश्ता"
    override val lunch = "दोपहर का भोजन"
    override val dinner = "रात का भोजन"
    override val snack = "स्नैक्स / जलपान"
    override val addFood = "भोजन जोड़ें"
    override val portion = "मात्रा"
    override val searchFoodPlaceholder = "भारतीय भोजन खोजें (उदा. रोटी, दाल, पोहा)..."
    override val noFoodsFound = "आईसीएमआर डेटाबेस में कोई व्यंजन नहीं मिला"
    override val foodLogEmpty = "इस श्रेणी में कोई भोजन दर्ज नहीं है"
    override val katori = "कटोरी"
    override val rotiUnit = "रोटी"
    override val gramUnit = "ग्राम"
    override val cupUnit = "कप"
    override val pieceUnit = "नग / पीस"

    override val aiStudioTitle = "एआई पोषण स्टूडियो"
    override val aiStudioSubtitle = "गूगल जेमिनी एवं आईसीएमआर मानकों पर आधारित"
    override val tabFoodFit = "खाद्य उपयुक्तता जांच"
    override val tabRecipes = "निजीकृत व्यंजन"
    override val tabChefChat = "माइंडफुल शेफ से पूछें"
    override val foodFitSearchPlaceholder = "भोजन, इच्छा या व्यंजन दर्ज करें (उदा. ओट्स खिचड़ी, समोसा)..."
    override val assessFoodFitBtn = "उपयुक्तता जांचें"
    override val goodFitBadge = "उपयुक्त"
    override val couldAdjustBadge = "बदलाव संभव"
    override val checkFirstBadge = "पहले जांचें"
    override val generateRecipesBtn = "निजीकृत व्यंजन बनाएं"
    override val prepTimeLabel = "तैयारी"
    override val cookTimeLabel = "पकाने का समय"
    override val servingsLabel = "व्यक्ति"
    override val ingredientsLabel = "सामग्री"
    override val instructionsLabel = "विधि"
    override val cookwareLabel = "आवश्यक बर्तन"
    override val substitutionsLabel = "किए गए बदलाव"
    override val logRecipeToMealsBtn = "आज के भोजन में जोड़ें"
    override val verifiedNutritionTitle = "प्रमाणित आईसीएमआर पोषण"
    override val chefChatTitle = "माइंडफुल शेफ मार्गदर्शन"
    override val chefChatSubtitle = "आपकी आहार शैली पर आधारित आयुर्वेदिक एवं पाक सलाह"
    override val chefInputPlaceholder = "शेफ से सामग्री, आयुर्वेद या रेसिपी के बारे में पूछें..."
    override val sendBtn = "भेजें"
    override val promptQuickDinner = "त्वरित उच्च-प्रोटीन डिनर"
    override val promptPaneerSub = "पनीर के विकल्प"
    override val promptJainTips = "जैन पाचन युक्तियाँ"
    override val retryAssessment = "पुनः प्रयास करें"
    override val retryGeneration = "पुनः बनाएं"
    override val requiredEquipment = "आवश्यक बर्तन/उपकरण:"
    override val stepByStepInstructions = "बनाने की विधि:"
    override val suggestedSubstitutions = "सुझाए गए विकल्प:"
    override val mins = "मिनट"
    override val servings = "व्यक्ति"
    override val pantryMatched = "% रसोई सामग्री"

    override val profileTitle = "प्रोफ़ाइल एवं सेटिंग्स"
    override val profileSubtitle = "अपनी आहार प्राथमिकताएं, रसोई सामग्री, सुरक्षा और खाता प्रबंधित करें।"
    override val dietaryPattern = "आहार शैली"
    override val regionalCuisine = "क्षेत्रीय व्यंजन"
    override val spiceLevel = "मसाले की पसंद"
    override val allergiesExclusions = "एलर्जी एवं परहेज"
    override val pantryCookware = "रसोई सामग्री एवं बर्तन"
    override val darkMode = "डार्क मोड"
    override val highContrast = "उच्च कंट्रास्ट मोड"
    override val changePassword = "पासवर्ड बदलें"
    override val logOut = "लॉग आउट"
    override val deleteAccount = "खाता हटाएं"
    override val aboutTitle = "न्यूट्रीबाइट्स के बारे में"
    override val aboutDescription = "भारतीय संस्कृति एवं सचेत पोषण, आईसीएमआर-एनआईएन एवं गूगल जेमिनी एआई द्वारा संचालित"
    override val editName = "नाम बदलें"
    override val activeGoals = "सक्रिय लक्ष्य"
    override val dailyTargets = "दैनिक लक्ष्य"
    override val appearanceAccessibility = "दिखावट एवं सुगमता"
    override val darkTheme = "दार्क थीम"
    override val darkThemeSubtitle = "कम रोशनी में आंखों के लिए आरामदायक"
    override val highContrastSubtitle = "बेहतर पठनीयता के लिए उच्च कंट्रास्ट"
    override val dietaryWellnessSettings = "आहार एवं स्वास्थ्य सेटिंग्स"
    override val dietaryPatternCuisinesGoals = "आहार शैली, व्यंजन और लक्ष्य"
    override val bodyMetricsDailyTargets = "शारीरिक माप एवं दैनिक स्वास्थ्य लक्ष्य"
    override val manageAllergiesExclusions = "एलर्जी एवं परहेज प्रबंधित करें"
    override val managePantryCookware = "रसोई सामग्री एवं बर्तन प्रबंधित करें"
    override val nutritionEstimationMethodology = "पोषण गणना की विधि"
    override val runCompleteSetupWizard = "शुरुआती सेटअप पुनः चलाएं"
    override val consentOverview = "सहमति और डेटा स्वामित्व विवरण"
    override val declaredAllergens = "घोषित एलर्जी:"
    override val ingredientExclusions = "परहेज की गई सामग्री:"
    override val confirmedPantryIngredients = "उपलब्ध रसोई सामग्री:"
    override val confirmedKitchenCookware = "उपलब्ध रसोई के बर्तन:"
    override val separateMultipleWithCommas = "यदि आवश्यक हो तो सामग्री को कॉमा (,) से अलग करें।"
    override val bodyMetricsPrompt = "आईसीएमआर गणना हेतु शारीरिक विवरण दर्ज करें:"
    override val ageLabel = "आयु"
    override val heightCmLabel = "ऊंचाई (सेमी)"
    override val heightFeetLabel = "फीट (ft)"
    override val heightInchesLabel = "इंच (in)"
    override val heightFeetOptionalLabel = "ऊंचाई (फीट) - वैकल्पिक"
    override val heightInchesOptionalLabel = "ऊंचाई (इंच) - वैकल्पिक"
    override val weightKgLabel = "वजन (किग्रा)"
    override val activityLevelLabel = "गतिविधि स्तर:"
    override val dailyStepsLabel = "दैनिक कदम"
    override val waterMlLabel = "पानी (मिली)"
    override val estimatedIcmrNeed = "अनुमानित आईसीएमआर दैनिक कैलोरी"
    override val currentPasswordLabel = "वर्तमान पासवर्ड"
    override val newPasswordLabel = "नया पासवर्ड (न्यूनतम 8 अक्षर)"
    override val deleteAccountPrompt = "क्या आप खाता स्थायी रूप से हटाना चाहते हैं?"
    override val deleteAccountWarning = "यह कार्रवाई पूर्ववत नहीं की जा सकती। आपका भोजन इतिहास, पानी का रिकॉर्ड, कदम और प्रोफ़ाइल डेटा तुरंत स्थायी रूप से हटा दिया जाएगा।"
    override val yesDeleteEverything = "हां, सब कुछ हटा दें"
    override val editDisplayNameTitle = "नाम बदलें"
    override val editDisplayNamePrompt = "अपना नाम दर्ज करें जैसा आप अपनी प्रोफ़ाइल पर देखना चाहते हैं:"
    override val methodologyIntro = "न्यूट्रीबाइट्स बिना किसी काल्पनिक एआई मॉडल के केवल आईसीएमआर के आधिकारिक भारतीय पोषण तालिकाओं और गणितीय सूत्रों का उपयोग करता है:"
    override val methodologyBmrTitle = "1. बेसल मेटाबोलिक दर (BMR):"
    override val methodologyBmrDesc = "सत्यापित मिफलिन-सेंट जियोर समीकरण द्वारा गणना: BMR = 10×वजन(किग्रा) + 6.25×ऊंचाई(सेमी) - 5×आयु - 78।"
    override val methodologyParTitle = "2. शारीरिक गतिविधि अनुपात (PAR):"
    override val methodologyParDesc = "आईसीएमआर-एनआईएन गतिविधि कारक (कम सक्रिय के लिए 1.2 से लेकर भारी गतिविधि के लिए 1.725 तक)।"
    override val methodologyDataTitle = "3. खाद्य संरचना डेटा:"
    override val methodologyDataDesc = "राष्ट्रीय पोषण संस्थान (NIN) और भारतीय चिकित्सा अनुसंधान परिषद (ICMR) द्वारा विकसित भारतीय खाद्य संरचना तालिका (IFCT) से प्राप्त।"
    override val methodologyPortionTitle = "4. घरेलू माप एवं मात्रा:"
    override val methodologyPortionDesc = "भारतीय घरेलू माप (उदा. 1 कटोरी दाल = 180 ग्राम, 1 कटोरी चावल = 150 ग्राम, 1 फुल्का = 30 ग्राम)। अनुपलब्ध मानों को 'अज्ञात' दिखाया जाता है, कभी भी शून्य या काल्पनिक नहीं किया जाता।"
    override val privacyDataOwnershipTitle = "गोपनीयता और डेटा स्वामित्व"
    override val privacyDataPoint1 = "1. व्यक्तिगत डेटा अलगाव: आपका भोजन, पानी, कदम और प्रोफ़ाइल डेटा केवल आपके खाता आईडी से सुरक्षित रूप से जुड़ा है।"
    override val privacyDataPoint2 = "2. कोई बाहरी डेटा शेयरिंग नहीं: आपकी निजी खान-पान या स्वास्थ्य की आदतें कभी भी किसी बाहरी विज्ञापनदाता या असंबंधित एआई मॉडल को नहीं भेजी जाती हैं।"
    override val privacyDataPoint3 = "3. डेटा मिटाने का अधिकार: आप किसी भी समय अपना सारा डेटा तुरंत मिटा सकते हैं।"

    override val loginTab = "लॉग इन"
    override val registerTab = "रजिस्टर"
    override val emailLabel = "ईमेल पता"
    override val passwordLabel = "पासवर्ड"
    override val fullNameLabel = "पूरा नाम"
    override val confirmPasswordLabel = "पासवर्ड की पुष्टि करें"
    override val forgotPassword = "पासवर्ड भूल गए?"
    override val continueWithGoogle = "Google के साथ जारी रखें"
    override val orDivider = "या"

    override val quickLogTitle = "भोजन दर्ज करें"
    override val selectMealType = "भोजन की श्रेणी"
    override val enterPortion = "मात्रा का चयन करें"
    override val foodDatabaseTab = "खाद्य डेटाबेस"
    override val manualEntryTab = "मैन्युअल प्रविष्टि"
    override val searchFoodLabel = "भोजन खोजें (रोटी, दाल, सब्जी, इडली...)"
    override val noItemsFoundCategory = "इस श्रेणी में कोई खाद्य पदार्थ नहीं मिला"
    override val noItemsFoundQuery = "इसके लिए कोई परिणाम नहीं मिला"
    override val addViaManualEntry = "मैन्युअल रूप से भोजन जोड़ें"
    override val portionQuantityMeasurement = "मात्रा एवं माप इकाई"
    override val estimatedNutritionFor = "अनुमानित पोषण"
    override val mealOrDishName = "भोजन या व्यंजन का नाम"
    override val qtyLabel = "मात्रा"
    override val unitLabel = "इकाई (कटोरी, रोटी...)"
    override val caloriesKcalLabel = "कैलोरी (kcal)"
    override val proteinGLabel = "प्रोटीन (g)"
    override val carbsGLabel = "कार्ब्स (g)"
    override val fatGLabel = "फैट (g)"

    override val activeWellnessGoals = "सक्रिय स्वास्थ्य लक्ष्य"
    override val progressTrendsTitle = "प्रगति एवं रुझान"
    override val progressTrendsSubtitle = "भोजन, जल सेवन और शारीरिक गतिविधि की व्यवस्थित ट्रैकिंग।"
    override val intelligentFoodAssessment = "बुद्धिमान खाद्य उपयुक्तता विश्लेषण"
    override val intelligentFoodSubtitle = "कोई भी व्यंजन या इच्छा दर्ज करें। जेमिनी एआई सामग्री का विश्लेषण करेगा और क्लिनिकल इंजन आहार नियमों की पुष्टि करेगा।"

    override val stepOf = "चरण %d / 8"
    override val skipBtn = "छोड़ें"
    override val continueBtn = "आगे बढ़ें"
    override val skipOptional = "वैकल्पिक जानकारी छोड़ें"
    override val confirmStartDiet = "पुष्टि करें एवं शुरू करें"
    override val step1Title = "आपके स्वास्थ्य के क्या लक्ष्य हैं?"
    override val step1Subtitle = "अधिकतम 3 लक्ष्य चुनें। कम से कम एक गैर-वजन लक्ष्य शामिल है।"
    override val step2Title = "आहार शैली एवं क्षेत्रीय पसंद"
    override val step2Subtitle = "अपनी आहार प्राथमिकताओं, पसंदीदा भारतीय क्षेत्रीय व्यंजनों और मसाले की पसंद बताएं।"
    override val step3Title = "शारीरिक माप (वैकल्पिक)"
    override val step3Subtitle = "आईसीएमआर ऊर्जा गणना के लिए उपयोग किया जाता है। आप इसे खाली भी छोड़ सकते हैं।"
    override val step4Title = "दैनिक गतिविधि एवं जल सेवन"
    override val step4Subtitle = "अपने दैनिक गतिविधि और पानी पीने के लक्ष्य निर्धारित करें।"
    override val step5Title = "एलर्जी एवं परहेज"
    override val step5Subtitle = "एलर्जी या परहेज की जाने वाली सामग्री चुनें। इनसे युक्त व्यंजन स्वतः हटा दिए जाएंगे।"
    override val step6Title = "उपलब्ध रसोई सामग्री एवं बर्तन"
    override val step6Subtitle = "वर्तमान में उपलब्ध सामग्री और बर्तनों की पुष्टि करें।"
    override val step7Title = "परिकलित आईसीएमआर पोषण प्रोफ़ाइल"
    override val step7Subtitle = "भारतीय चिकित्सा अनुसंधान परिषद (ICMR-NIN) के दिशा-निर्देशों पर आधारित।"
    override val step8Title = "समीक्षा करें एवं पुष्टि करें"
    override val step8Subtitle = "जांच लें कि आपकी आहार प्राथमिकताएं, सुरक्षा सीमाएं और दैनिक लक्ष्य सही हैं।"

    override val geminiApiKeyLabel = "गूगल जेमिनी एपीआई कुंजी"
    override val geminiApiKeyDescription = "फ़ायरबेस ऐप चेक उपलब्ध न होने पर प्रत्यक्ष बैकअप"
    override val setGeminiKey = "जेमिनी कुंजी दर्ज करें"
    override val geminiKeyConfigured = "सक्रिय बैकअप"
    override val geminiKeyNotConfigured = "दर्ज नहीं है"

    override val feedbackSectionTitle = "प्रतिक्रिया और समुदाय"
    override val feedbackSectionSubtitle = "सुझाव साझा करें, समस्याओं की रिपोर्ट करें और समुदाय के विचार देखें"
    override val shareFeedbackBtn = "प्रतिक्रिया और सुझाव साझा करें"
    override val communityFeedbacksTab = "समुदाय की प्रतिक्रिया"
    override val shareFeedbackTab = "प्रतिक्रिया भेजें"
    override val feedbackRatingLabel = "समग्र अनुभव"
    override val feedbackCategoryLabel = "श्रेणी"
    override val feedbackTitleHint = "संक्षिप्त शीर्षक (जैसे: अधिक क्षेत्रीय व्यंजन)"
    override val feedbackCommentHint = "हमें बताएं कि आपको क्या पसंद आया या हम कैसे सुधार कर सकते हैं..."
    override val submitFeedbackBtn = "प्रतिक्रिया सबमिट करें"
    override val feedbackSuccessMsg = "धन्यवाद! आपकी प्रतिक्रिया न्यूट्रीबाइट्स को बेहतर बनाने में मदद करती है।"
    override val noFeedbacksYet = "अभी तक कोई प्रतिक्रिया नहीं आई है। सबसे पहले अपने विचार साझा करें!"

    override val privacyPolicyTitle = "Privacy Policy"
    override val termsOfServiceTitle = "Terms of Service"
    override val legalAndPoliciesTitle = "कानूनी और नीतियां"
    override val termsAndPrivacyNotice = "जारी रखकर, आप हमारी Terms of Service और Privacy Policy से सहमत होते हैं"

    override val otherLabel = "अन्य"
    override val addCustomAllergenTitle = "अन्य एलर्जी जोड़ें"
    override val addCustomExclusionTitle = "अन्य परहेज सामग्री जोड़ें"
    override val addCustomPantryTitle = "अन्य रसोई सामग्री जोड़ें"
    override val addCustomCookwareTitle = "अन्य बर्तन/उपकरण जोड़ें"
    override val addCustomItemHint = "यहाँ नाम टाइप करें"
    override val customItemExample = "जैसे: झींगा, ओट्स, एयर फ्रायर"
    override val zeroTrustSafetyTitle = "शून्य-विश्वास निश्चित सुरक्षा"
    override val zeroTrustSafetyDesc = "एआई व्यंजनों का प्रस्ताव करता है, लेकिन केवल हमारा निश्चित नियम इंजन ही एलर्जी सुरक्षा और आहार अनुपालन को मंजूरी दे सकता है।"
    override val analyzingAiLogic = "फायरबेस एआई लॉजिक के साथ विश्लेषण कर रहे हैं..."
    override val evaluatingIngredients = "एलर्जी, आहार नियमों और आयुर्वेदिक संतुलन के खिलाफ सामग्री का मूल्यांकन।"
    override val assessmentFailed = "मूल्यांकन विफल"
    override val clinicalEvaluationBreakdown = "नैदानिक मूल्यांकन विवरण:"
    override val missingPantryItemsLabel = "रसोई में अनुपलब्ध सामग्री:"
    override val icmrValidatedSubstitutions = "ICMR-सत्यापित विकल्पों का विवरण"
    override val verifiedBadge = "सत्यापित"
    override val hideRecipeDetails = "व्यंजन का विवरण छिपाएं"
    override val viewIngredientsInstructions = "सामग्री और निर्देश देखें"
    override val chefThinking = "शेफ विचार कर रहे हैं..."
    override val ayurvedicBalance = "आयुर्वेदिक संतुलन"
    override val ayurvedicAffinity = "आयुर्वेदिक संतुलन"

    override val omniVoiceTitle = "माइंडफुल वॉइस एआई"
    override val omniVoiceSubtitle = "इस रेसिपी और आपकी आहार शैली पर आधारित माइंडफुल वॉइस एआई चैट"
    override val omniVoiceAskChefBtn = "माइंडफुल वॉइस एआई"
    override val omniVoiceListening = "सुन रहे हैं... अब बोलें"
    override val omniVoiceSpeaking = "शेफ बोल रहे हैं..."
    override val omniVoiceTapToSpeak = "माइंडफुल वॉइस एआई से बोलकर पूछने के लिए माइक दबाएं"
    override val omniVoiceStopSpeaking = "आवाज़ रोकें"
    override val omniVoiceStopListening = "सुनना बंद करें"
    override val omniVoiceReplayAudio = "फिर से सुनें"
    override val omniVoicePermissionRationale = "बोलकर पूछने के लिए माइक्रोफ़ोन अनुमति आवश्यक है। आप नीचे दिए गए विकल्प भी चुन सकते हैं।"
    override val omniVoiceInputPlaceholder = "या माइंडफुल वॉइस एआई के लिए प्रश्न टाइप करें..."
    override val omniVoiceQuickSub = "मैं इसमें क्या विकल्प उपयोग कर सकता हूँ?"
    override val omniVoiceQuickAyurveda = "इसके आयुर्वेदिक लाभ बताएं"
    override val omniVoiceQuickStepTip = "इसे पकाने के खास टिप्स"
    override val omniVoiceWelcomeFmt = "नमस्ते! मैं आपका माइंडफुल वॉइस एआई हूँ। माइक दबाएं और मुझसे भोजन, सामग्री के विकल्प, पकाने की विधि या आयुर्वेदिक संतुलन के बारे में पूछें!"
    override val omniVoiceKeyActive = "माइंडफुल वॉइस एआई सक्रिय"
    override val omniVoiceKeyConfigured = "माइंडफुल वॉइस एआई सक्रिय"
    override val omniVoiceKeyDialogTitle = "माइंडफुल वॉइस एआई की"
    override val omniVoiceSaveKey = "माइंडफुल वॉइस एआई की सुरक्षित करें"
    override val omniVoiceEditKey = "की बदलें"

    override val mealsAndDiaryTitle = "भोजन और खाद्य डायरी"
    override val tabMyDiary = "मेरी डायरी"
    override val tabFindRecipes = "व्यंजन खोजें"
    override val tabCheckFood = "खाद्य जांच"
    override val nutriGuideTitle = "न्यूट्री गाइड"
    override val nutriGuideSubtitle = "माइंडफुल से पूछें, व्यंजन बनाएं और अपने दर्ज भोजन को समझें"
    override val tabAskMindful = "माइंडफुल से पूछें"
    override val tabCreateRecipes = "व्यंजन बनाएं"
    override val tabUnderstandMeals = "मेरा भोजन समझें"
    override val howMindfulWorks = "माइंडफुल कैसे काम करता है"
    override val eatingInsightsTitle = "आहार अंतर्दृष्टि"
    override val viewAllInsights = "सभी देखें"
    override val noMealsLoggedLabel = "कोई भोजन दर्ज नहीं"
    override val recordedZeroKcal = "0 kcal दर्ज"
    override val partialNutritionBadge = "आंशिक पोषण डेटा"
    override val aboveGoalSuffix = "लक्ष्य से अधिक"
    override val notSetLabel = "सेट नहीं है"
    override val moveMealBtn = "भोजन स्थानांतरित करें"
    override val deleteMealBtn = "भोजन हटाएं"
    override val mergeMealsBtn = "गंतव्य में मिलाएं"
    override val themeModeLabel = "ऐप थीम"
    override val themeSystem = "सिस्टम"
    override val themeLight = "लाइट"
    override val themeDark = "डार्क"
    override val understandThisTrend = "इस रुझान को समझें"
    override val reviewTranscriptTitle = "भेजने से पहले टेक्स्ट जांचें"
    override val confirmAndSendBtn = "पुष्टि करें और भेजें"
    override val discardBtn = "हटाएं"
    override val replaceTotalOption = "दैनिक कुल बदलें"
    override val addAmountOption = "आज के कुल में जोड़ें"
}

val LocalAppStrings = compositionLocalOf { EnglishStrings }

object AppLocalizer {
    fun localizeDietaryPattern(pattern: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return pattern
        return when (pattern.lowercase()) {
            "vegetarian" -> "शाकाहारी"
            "vegan" -> "वीगन"
            "jain" -> "जैन"
            "eggetarian" -> "अंडा युक्त"
            "non-vegetarian" -> "मांसाहारी"
            else -> pattern
        }
    }

    fun localizeSpice(spice: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return spice
        return when (spice.lowercase()) {
            "mild" -> "हल्का"
            "medium" -> "मध्यम"
            "spicy" -> "तीखा"
            else -> spice
        }
    }

    fun localizeGoal(goal: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return goal
        return when (goal) {
            "Balanced eating" -> "संतुलित आहार"
            "Weight management" -> "वजन प्रबंधन"
            "Better meal planning" -> "बेहतर भोजन योजना"
            "Improved dietary variety" -> "विविध आहार"
            "Healthy eating habits" -> "स्वस्थ खान-पान की आदतें"
            else -> goal
        }
    }

    fun localizeRegion(reg: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return reg
        return when (reg) {
            "North Indian" -> "उत्तर भारतीय"
            "South Indian" -> "दक्षिण भारतीय"
            "East Indian" -> "पूर्वी भारतीय"
            "West Indian" -> "पश्चिमी भारतीय"
            "Punjabi" -> "पंजाबी"
            "Bengali" -> "बंगाली"
            "Gujarati" -> "गुजराती"
            "Maharashtrian" -> "महाराष्ट्रीयन"
            "Odia" -> "ओडिया"
            else -> reg
        }
    }

    fun localizeAllergen(a: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return a
        return when (a) {
            "Peanuts" -> "मूंगफली"
            "Tree nuts" -> "सूखे मेवे (अखरोट/बादाम)"
            "Dairy" -> "दूध एवं डेयरी"
            "Gluten" -> "ग्लूटेन"
            "Soy" -> "सोया"
            "Mustard" -> "सरसों"
            "Sesame" -> "तिल"
            "Egg" -> "अंडा"
            else -> a
        }
    }

    fun localizeExclusion(e: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return e
        return when (e) {
            "Onion" -> "प्याज"
            "Garlic" -> "लहसुन"
            "Refined sugar" -> "सफेद चीनी"
            "Deep fried" -> "तला हुआ भोजन"
            "High sodium" -> "अधिक नमक"
            else -> e
        }
    }

    fun localizePantry(p: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return p
        return when (p) {
            "Atta" -> "आटा"
            "Rice" -> "चावल"
            "Moong Dal" -> "मूंग दाल"
            "Toor Dal" -> "तूर/अरहर दाल"
            "Chana" -> "चना"
            "Paneer" -> "पनीर"
            "Mustard Oil" -> "सरसों का तेल"
            "Ghee" -> "घी"
            "Turmeric" -> "हल्दी"
            "Cumin" -> "जीरा"
            "Ginger" -> "अदरक"
            "Curd" -> "दही"
            "Salt" -> "नमक"
            else -> p
        }
    }

    fun localizeCookware(c: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return c
        return when (c) {
            "Kadai" -> "कड़ाही"
            "Tawa" -> "तवा"
            "Pressure Cooker" -> "प्रेशर कुकर"
            "Mixer Grinder" -> "मिक्सर ग्राइंडर"
            "Tadka Pan" -> "तड़का पैन"
            "Steamer" -> "स्टीमर"
            else -> c
        }
    }

    fun localizeActivity(act: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return act
        return when (act) {
            "Sedentary" -> "कम सक्रिय (Sedentary)"
            "Lightly Active" -> "हल्का सक्रिय (Lightly Active)"
            "Moderately Active" -> "मध्यम सक्रिय (Moderately Active)"
            "Very Active" -> "अत्यधिक सक्रिय (Very Active)"
            else -> act
        }
    }

    fun localizeCategory(cat: String, lang: AppLanguage): String {
        if (lang != AppLanguage.HINDI) return cat
        return when (cat) {
            "All" -> "सभी"
            "Grain" -> "अनाज"
            "Dal/Pulse" -> "दाल / दलहन"
            "Vegetable/Sabzi" -> "सब्जी"
            "Dairy" -> "डेयरी"
            "Breakfast" -> "नाश्ता"
            "Snack" -> "स्नैक्स"
            else -> cat
        }
    }
}
