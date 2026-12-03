# Ahar Kosh (आहार कोष)

**Ahar Kosh** is an India-first wellness, meal-tracking, and culturally grounded nutrition Android application built with Kotlin, Jetpack Compose, Material Design 3, Room, and Firebase. It combines ICMR-NIN Indian Food Composition Tables (IFCT), deterministic dietary safety validation, canonical meal logging, and the **Mindful Voice AI** culinary assistant in both **English** and **Hindi (हिन्दी)**.

---

## Key Features

- **Personalized 8-Step Onboarding & Wellness Profile**
  - Configure dietary patterns (`Vegetarian`, `Vegan`, `Jain`, `Eggetarian`, `Non-vegetarian`), regional cuisines, spice tolerance, wellness goals, allergens, ingredient exclusions, confirmed pantry items, and available kitchen cookware.
  - Deterministic ICMR-NIN BMR/PAR energy calculations (`NutritionCalculator`) with effective-dated target history (`TargetHistoryResolver`) so updating today's goals preserves historical targets.
  - Full bilingual UI (**English** / **हिन्दी**) and **System / Light / Dark / High-Contrast** accessibility themes.

- **Canonical Meal Logging & Indian Food Diary**
  - Backed by a single **Canonical Meal Logging Contract** (`CanonicalMealContract`, `CanonicalMealService`) enforcing one canonical container per `(userId, localDate, mealCategory)` with optimistic revisions, idempotent mutations, lossless move/merge conflict confirmation, and atomic transaction rollback.
  - Searchable ICMR-NIN Indian food catalog with authentic household units (`Katori`, `Roti`, `Bowl`, `Piece`, `Plate`, `Cup`, `Gram`, `Tbsp`, `Glass`) plus manual custom entry with AI nutrition estimation.
  - Strict separation of unknown/missing nutrients from recorded zero values, with explicit partial-nutrition disclosure.

- **Nutri Guide (AI Nutrition Studio)**
  - **Ask Mindful**: Conversational culinary, nutrition, and Ayurvedic guidance tailored to the active user's profile and language.
  - **Create Recipes**: Personalized Indian recipe generation grounded in confirmed pantry items and cookware, verified through `DeterministicValidationEngine` and `IngredientSubstitutionEngine` (blocking declared allergens and providing verified substitution diffs).
  - **Understand My Meals & Food-Fit Assessment**: Deterministic 3-state fail-closed food assessment (`GOOD FIT`, `COULD ADJUST`, `CHECK FIRST`) via `FoodFitEngine` and multi-day confirmed-meal trend analysis via `MealTrendAnalyzer`.

- **Mindful Voice AI**
  - Cross-OEM Android speech capture (`VoiceAssistantManager`) with automatic Google `RecognitionService` discovery, device-locale and API 31+ on-device fallbacks, native `RecognizerIntent` sheet fallback, and direct `AudioRecord` + Gemini WAV transcription when cloud AI is configured.
  - Mandatory editable transcript confirmation card before sending any voice query, paired with responsive spoken playback (Android `TextToSpeech` + optional Gemini TTS).

- **Habit, Hydration & Progress Analytics**
  - Daily calorie and macronutrient rings, water intake logging, daily step tracking, prioritized deterministic **Eating Insights** (`EatingInsightsEngine`), and eligible-day 7-day trend averages.

- **Account, Privacy & Cloud Synchronization**
  - Firebase Authentication (Email/Password) paired with offline-first Room persistence and per-user Cloud Firestore synchronization (`FirestoreSyncManager`).
  - Built-in Privacy Policy, Terms of Service, non-medical wellness disclaimers, community feedback submission, and instant full account erasure.

---

## Architecture & Tech Stack

| Layer | Technologies & Patterns |
| :--- | :--- |
| **Language & Compiler** | Kotlin `2.2.10` (`allWarningsAsErrors = true`), Java 11 bytecode target |
| **Build System** | Android Gradle Plugin `9.1.1`, Kotlin DSL (`.gradle.kts`), Version Catalog (`gradle/libs.versions.toml`), KSP `2.3.5` |
| **UI & Design** | Jetpack Compose (BOM `2024.09.00`), Material Design 3, Edge-to-Edge, Adaptive Light/Dark/High-Contrast themes |
| **State & Navigation** | MVVM (`MainViewModel` + `StateFlow` / `collectAsStateWithLifecycle`), state-driven `AppDestination` routing with `BackHandler`, Kotlin Coroutines |
| **Local Persistence** | Room `2.7.0` (`AppDatabase`, DAOs, Entities, preloaded ICMR-NIN Indian foods & recipes) |
| **Cloud Backend & AI** | Firebase BOM `34.17.0` (`firebase-ai`, `firebase-firestore`, `firebase-auth`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug`) |
| **Testing & Quality** | JUnit 4, Kotlinx Coroutines Test, Robolectric `4.16.1`, Compose UI Test, Android Lint (`checkAllWarnings = true`) |
| **Android SDK Targets** | `minSdk 24` · `compileSdk 36.1` · `targetSdk 36` |
| **Application ID** | `com.aistudio.mindfuldiet.indwlp` |

---

## AI Model Routing & Deterministic Safety

Model selection and fallback ordering are centralized in `GeminiConfigService`:

| Role | Model |
| :--- | :--- |
| **Primary / Conversational Model** | `gemini-4-argon` |
| **Primary Fast / Backup Model** | `gemini-3.8-flash` |
| **Secondary Backup Model** | `gemini-4-hydrogen` |
| **TTS Audio Model** | `gemini-3.1-flash-tts-preview` |

- **Zero-Trust Safety Boundary**: Generative models propose dish breakdowns and recipes, while `DeterministicValidationEngine`, `RestrictionNormalizer`, and `FoodFitEngine` enforce all allergen blocks, dietary pattern rules, and ICMR nutrient calculations locally before content is approved.
- **Resilient Fallback**: Firebase AI Logic (`Firebase.ai`) is used as the primary cloud inference channel protected by Firebase App Check, with optional direct Gemini REST fallback when configured and query-targeted deterministic culinary guidance when cloud attestation is unavailable.

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── drawable/               # Adaptive icon foreground/background layers
│   ├── drawable-nodpi/         # App logo (ic_mindful_logo.webp) & theme backgrounds
│   ├── mipmap-*/               # Adaptive & legacy launcher icons (mdpi–xxxhdpi)
│   ├── values/ & values-hi/    # App name ("Ahar Kosh" / "आहार कोष"), themes & config
│   └── xml/                    # Backup & data extraction rules
└── java/com/example/
    ├── MainActivity.kt
    ├── MindfulDietApplication.kt
    ├── data/
    │   ├── cloud/              # FirestoreSyncManager & cloud helpers
    │   ├── local/              # Room AppDatabase, DAOs, entities & PreloadedData
    │   └── repository/         # Offline-first Auth, Diet & Feedback repositories
    ├── domain/
    │   ├── CanonicalMealContract.kt
    │   ├── CanonicalMealService.kt
    │   ├── EatingInsightsEngine.kt
    │   ├── FoodFitEngine.kt
    │   ├── MealTrendAnalyzer.kt
    │   ├── NutritionCalculator.kt
    │   ├── RecipeRecommendationEngine.kt
    │   ├── RestrictionNormalizer.kt
    │   └── ai/                 # AiOrchestrator, GeminiConfigService, validation & VoiceAssistantManager
    ├── ui/
    │   ├── MainViewModel.kt
    │   ├── ai/                 # Nutri Guide (AiStudioScreen) & VoiceAssistantOverlay
    │   ├── auth/               # Login & Registration screen
    │   ├── components/         # Reusable Material 3 cards, charts & bottom navigation
    │   ├── feedback/           # Community feedback dialog
    │   ├── home/               # Daily dashboard, calorie/macro rings & insights
    │   ├── i18n/               # English & Hindi string tables (AppStrings / AppLocalizer)
    │   ├── legal/              # Privacy Policy & Terms of Service dialogs
    │   ├── logging/            # Quick meal & hydration logging modals
    │   ├── meals/              # Food diary, recipe browser & food-fit checker
    │   ├── onboarding/         # 8-step wellness & dietary setup wizard
    │   ├── profile/            # Profile, pantry/cookware, language & theme settings
    │   ├── progress/           # Weekly trends & meal analysis
    │   └── theme/              # Material 3 typography, shapes & color schemes
    └── util/                   # AppCheckHelper & FirebaseInitializer
```

---

## Security, Permissions & Google Play Compliance

- **Least-Privilege Permissions** (`AndroidManifest.xml`): Only `INTERNET`, `VIBRATE`, and runtime-gated `RECORD_AUDIO` (requested explicitly when tapping the microphone button in Mindful Voice AI). No broad storage or location permissions are requested.
- **Zero-Trust Firestore Rules** (`firestore.rules`): User profiles, meal logs, water logs, and step logs are strictly scoped to `request.auth.uid`; reference food and recipe collections are read-only for authenticated users.
- **App Check Attestation** (`AppCheckHelper.kt`): Uses `RecaptchaAppCheckProviderFactory` in release builds (configured via `recaptcha_site_key`) and `DebugAppCheckProviderFactory` in debug builds.
- **Educational Wellness Disclaimer**: Clearly presented in-app and in Terms of Service; the app does not provide medical diagnoses or clinical advice.

---

## Configuration & Environment Setup

1. **Firebase Configuration**
   - Place your Firebase `google-services.json` in `app/` (or verify `app/src/main/res/values/firebase_applet_config.xml` for `firestore_database_id` and `recaptcha_site_key`).
   - Deploy Firestore security rules defined in `firestore.rules` before going live:
     ```bash
     firebase deploy --only firestore:rules
     ```

2. **Secrets & Environment Variables**
   - Never hardcode secrets or store API keys in `local.properties`.
   - Configure secrets in the **Secrets panel** or a git-ignored `.env` file based on `.env.example` (loaded via the Secrets Gradle Plugin into `BuildConfig`):
     - `GEMINI_API_KEY` — optional direct Gemini REST fallback key.
     - `OMNI_VOICE_API_KEY` — background voice service credential (masked/hidden in UI).

3. **Release Signing Credentials**
   - Release builds in `app/build.gradle.kts` read upload keystore credentials from environment variables:
     - `KEYSTORE_PATH` — path to your `.jks` upload keystore (defaults to `my-upload-key.jks` at project root).
     - `STORE_PASSWORD` — keystore password.
     - `KEY_PASSWORD` — key password for alias `upload`.

---

## Building, Testing & Production Release

Run Gradle commands from the project root (use `gradle` in cloud environments or `./gradlew` on local developer machines):

```bash
# 1. Verify Kotlin compilation & debug APK
gradle :app:assembleDebug

# 2. Run unit & FRD contract test suites
gradle :app:testDebugUnitTest \
  --tests com.example.ExampleUnitTest \
  --tests com.example.NutriBitesContractAndFrdTest

# 3. Run full Android Lint verification (all warnings checked)
gradle :app:lintDebug

# 4. Build signed production Android App Bundle (.aab) for Google Play
KEYSTORE_PATH=/path/to/upload-key.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
gradle :app:bundleRelease

# Optional: Build signed production APK
KEYSTORE_PATH=/path/to/upload-key.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
gradle :app:assembleRelease
```

### Pre-Release Production Checklist

- [ ] Increment `versionCode` and `versionName` in `app/build.gradle.kts` for each Google Play upload.
- [ ] Verify `isMinifyEnabled = true` and `isShrinkResources = true` remain enabled in the `release` build type with `app/proguard-rules.pro`.
- [ ] Confirm `firestore.rules` is deployed to the production Firebase project and App Check enforcement is verified with your release SHA-256 / reCAPTCHA site key.
- [ ] Confirm `:app:lintDebug` reports **0 errors, 0 warnings** and all unit tests pass before tagging a release.
- [ ] Upload `app/build/outputs/bundle/release/app-release.aab` (along with the R8 mapping file from `app/build/outputs/mapping/release/mapping.txt`) to Google Play Console.
