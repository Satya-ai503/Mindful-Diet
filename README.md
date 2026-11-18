# Mindful Diet

An India-first wellness and nutrition Android application built with Kotlin, Jetpack Compose, Material 3, Room, and Firebase. Mindful Diet pairs personalized Indian meal tracking and hydration/movement habit logging with Gemini-powered culinary intelligence, deterministic dietary safety validation, and the **Mindful Voice AI** assistant.

---

## Features

- **Personalized Onboarding & Wellness Profile**
  - Configure dietary patterns (`Vegetarian`, `Vegan`, `Jain`, `Eggetarian`, `Non-vegetarian`), regional preferences, spice levels, wellness goals, allergens, ingredient exclusions, confirmed pantry items, and available cookware.
  - Bilingual UI support (English and Hindi via `AppLocalizer`).
- **Smart Meal Logging & AI Nutrition Estimation**
  - Search the curated Indian food database (grounded in ICMR/NIN standards) or log custom dishes with quantity and a unified serving unit dropdown (`Katori`, `Roti`, `Bowl`, `Piece`, `Plate`, `Cup`, `Gram`, `Tbsp`, `Glass`).
  - Automatically calculates calories, protein, carbohydrates, and fat for custom meals using AI and deterministic nutritional computation.
- **AI Nutrition Studio**
  - **Food-Fit Assessment**: Evaluates dishes or cravings against your allergens, exclusions, and dietary pattern (`FoodFitEngine` & `DeterministicValidationEngine`).
  - **Personalized Recipes**: Recommends and validates Indian recipes tailored to your pantry, cookware, and dietary constraints with deterministic ingredient substitution diffs.
  - **Ask Mindful Chef**: Conversational nutrition and culinary Q&A grounded in Indian dietary traditions and Ayurveda.
- **Mindful Voice AI**
  - Hands-free voice interaction (`SpeechRecognizer` + pre-warmed `TextToSpeech` / cloud voice routing) for recipe guidance, substitutions, and nutritional questions.
  - Background voice credentials remain hidden from the UI.
- **Habit & Progress Tracking**
  - Daily calorie and macro progress rings, water intake tracking, step counter logging, weekly progress insights, and cloud sync across devices.
- **Authentication & Cloud Persistence**
  - Firebase Authentication (Email/Password and Google Sign-In via Jetpack Credential Manager) paired with offline-first Room caching and Cloud Firestore synchronization.

---

## AI Model Routing

Model selection and fallback routing are centralized in `GeminiConfigService`:

| Role | Model |
| :--- | :--- |
| **Primary Model** | `gemini-4-argon` |
| **Primary Backup** | `gemini-3.8-flash` |
| **Secondary Backup** | `gemini-4-hydrogen` |
| **TTS Audio Model** | `gemini-3.1-flash-tts-preview` |

Inference integrates with Firebase AI Logic (`Firebase.ai`) and App Check, with structured JSON parsing and fail-closed deterministic safety validation (`DeterministicValidationEngine`).

---

## Tech Stack

- **Language & Build**: Kotlin `2.2.10`, Android Gradle Plugin `9.1.1`, KSP `2.3.5`
- **UI**: Jetpack Compose (BOM `2024.09.00`), Material Design 3, Navigation Compose
- **Architecture**: MVVM + Repository pattern (`ViewModel`, `StateFlow`, Kotlin Coroutines)
- **Local Persistence**: Room `2.7.0`
- **Cloud & Auth**: Firebase BOM `34.17.0` (Firebase AI Logic, Firestore, Auth, App Check reCAPTCHA/Debug), Jetpack Credential Manager & Google Identity
- **Testing**: JUnit 4, Kotlinx Coroutines Test, Robolectric `4.16.1`, Compose UI Test
- **SDK Targets**: `minSdk 24`, `compileSdk 36.1`, `targetSdk 36`

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── MindfulDietApplication.kt
├── data/
│   ├── cloud/          # Firestore sync & cloud authentication helpers
│   ├── local/          # Room database, DAOs, entities, preloaded IFCT/Indian data
│   └── repository/     # Offline-first repositories coordinating Room & Firestore
├── domain/
│   ├── FoodFitEngine.kt
│   ├── NutritionCalculator.kt
│   ├── RecipeRecommendationEngine.kt
│   └── ai/             # AiOrchestrator, GeminiConfigService, validation & voice engines
└── ui/
    ├── ai/             # AI Nutrition Studio & Mindful Voice AI overlay
    ├── auth/           # Sign-in / registration flows
    ├── components/     # Reusable Material 3 cards, macro pills, badges
    ├── feedback/       # User feedback dialog
    ├── home/           # Daily dashboard, calorie & hydration rings
    ├── i18n/           # English / Hindi localization strings
    ├── legal/          # Privacy Policy & Terms of Service dialogs
    ├── logging/        # Food logging & hydration modals
    ├── meals/          # Food database & curated recipe browser
    ├── onboarding/     # Multi-step dietary profile setup
    ├── profile/        # Preferences, pantry/cookware management, theme & language
    ├── progress/       # Nutrition & habit analytics
    └── theme/          # Material 3 color scheme, typography & shapes
```

---

## Configuration & Secrets

1. **Firebase**: Ensure `app/google-services.json` is configured for your Firebase project (Authentication, Cloud Firestore, App Check, and Firebase AI Logic). Security rules and schema definitions live in `firestore.rules` and `firebase-blueprint.json`.
2. **Environment Variables**: Secrets are injected into `BuildConfig` via the Secrets Gradle Plugin (`.env` locally or the AI Studio Secrets panel). See `.env.example` for expected keys:
   - `GEMINI_API_KEY` (optional/fallback for direct REST inference when Firebase AI Logic is bypassed)
   - `OMNI_VOICE_API_KEY` (background voice service credential; never displayed in UI)

---

## Building & Testing

Use the system `gradle` command from the workspace root:

```bash
# Build debug APK
gradle :app:assembleDebug

# Run local JVM unit and Robolectric tests
gradle :app:testDebugUnitTest

# Run Android Lint checks
gradle :app:lintDebug
```
