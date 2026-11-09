# Implementation Plan: Gemini-Only AI Integration & Bilingual (English / Hindi) Localization for Mindful Diet

An end-to-end architectural plan enhancing the **Mindful Diet** Android application with a production-grade, Google Gemini-exclusive AI intelligence system, combining **Firebase AI Logic (`gemini-3.8-flash` + `gemini-3.5-flash-lite`)**, a **Deterministic Validation Engine**, the **ICMR-NIN Clinical Nutrition Engine**, and **Seamless Bilingual Support (English & Hindi)**.

---

## 1. Bilingual System Architecture (English & Hindi)

The application provides first-class support for both Hindi and English speaking users:
1. **Device Locale Auto-Detection**:
   - Detects the device system language (`Locale.getDefault().language`). If Hindi (`"hi"`), the app defaults to Hindi (`AppLanguage.HINDI`); otherwise English (`AppLanguage.ENGLISH`).
2. **Persistent Language Preference**:
   - Persisted via `SharedPreferences` (`"mindful_diet_prefs"`, key `"selected_language"`).
   - Dynamic real-time switching without Activity restarts using Jetpack Compose's `CompositionLocalProvider(LocalAppStrings provides appStrings)`.
3. **Multi-Location Quick Switchers**:
   - **Auth Screen**: Top-right interactive language toggle chip (`English ⇌ हिन्दी`).
   - **Profile & Settings**: Dedicated Language Selection Card (`card_language_selector`) with selectable filter chips.
   - **Home Screen Top Bar**: Quick language indicator badge.
4. **Android Resource Localization**:
   - `res/values/strings.xml` for English resources.
   - `res/values-hi/strings.xml` for Hindi system resources.
5. **Comprehensive In-App Localization**:
   - `AppStrings.kt` contains full string sets (`EnglishStrings` and `HindiStrings`) covering Home, Meals, AI Studio, Quick Log, Progress, Profile, and Auth screens.
   - Localized meal categories (नाश्ता, दोपहर का भोजन, रात का भोजन, जलपान), household portion units (कटोरी, रोटी, कप, ग्राम), nutrition metrics (कैलोरी, प्रोटीन, कार्ब्स, फैट), and AI Studio guidance.

---

## 2. Gemini AI Integration Architecture

```
┌────────────────────────────────────────────────────────────────────────┐
│                        User Interface Layer                            │
│  (Bilingual UI: Home, Meals, AI Studio, Progress, Profile & Logging)  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                      AI Orchestration Layer                            │
│  - Sanitized Profile & Context Builder (Data Minimization)             │
│  - Model Router (Primary: gemini-3.8-flash | Fallback: 3.5-flash-lite) │
│  - Task-Specific Prompts & Multi-turn Chat Session Manager             │
└──────────────────┬─────────────────────────────────┬───────────────────┘
                   │                                 │
                   ▼                                 ▼
┌──────────────────────────────────────┐  ┌──────────────────────────────┐
│  Primary: gemini-3.8-flash           │  │ Fallback: 3.5-flash-lite     │
│  (Complex recipe & food reasoning)   │  │ (Low latency & retry backup) │
└──────────────────┬───────────────────┘  └──────────┬───────────────────┘
                   │                                 │
                   └────────────────┬────────────────┘
                                    │ Structured JSON Response (Schema.obj)
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                 Deterministic Validation Engine (Local)                │
│  Rule Precedence:                                                      │
│  1. Declared Allergens & Hard Exclusions (R-01, R-02)                  │
│  2. Eating-Pattern Rules (Vegan, Jain root vegetable restrictions)     │
│  3. Pantry & Cookware Constraints (R-03) (Strict Pantry + Subs Diff)   │
│  4. Explicit User Choice & Missing Biometrics (R-04, R-05)             │
│  5. Regional Taste & Spice                                             │
│  6. Calorie & Macro Budget                                             │
│  7. State Machine: DRAFT → VALIDATING → APPROVED / BLOCKED / INCOMPLETE│
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ Approved Proposals Only
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                 Nutrition Calculation Engine (ICMR-NIN)                │
│  Strict lookup against canonical food composition database.            │
│  Calculates Grams, Calories, Protein, Carbs, Fat, Fiber.               │
│  AI NEVER generates or invents numerical nutritional values.           │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                  Application Presentation & Logging                    │
│  Displays APPROVED items, substitution diffs, and 1-tap Meal Logging.  │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Gemini Model Configuration & Fallback Policy

- **Strict Provider Constraint**: Exclusively Google Gemini models via Firebase AI Logic. No other LLM API or SDK is included.
- **Model Matrix**:
  | Tier | Model ID | Primary Responsibility |
  |---|---|---|
  | **Primary** | `gemini-3.8-flash` | Food-fit assessment, multi-recipe synthesis, and culinary analysis |
  | **Fallback** | `gemini-3.5-flash-lite` | Ultra-fast responsive fallback on timeouts ($>60\text{s}$) or temporary throttling |
  | **Conversational** | `gemini-3.8-flash` | Context-aware Ayurvedic and culinary multi-turn Q&A |
- **Centralized Configuration**: All model IDs, temperature settings, and coroutine timeout windows are consolidated in `GeminiConfigService.kt`.

---

## 4. Feature Specifications

### 4.1 Feature 1: Intelligent Food-Fit Assessment
- Input: User enters dish name, craving, food item, or planned meal in English or Hindi.
- Classifications:
  - **GOOD FIT (उपयुक्त)**: Passes all allergen, dietary pattern, and exclusion validations.
  - **COULD ADJUST (बदलाव संभव)**: Compliant culinary adjustments or lighter ingredient substitutions recommended.
  - **CHECK FIRST (पहले जांचें)**: Unverifiable cross-contact, ambiguous preparation, or declared allergen detected.
- Rules: Never claim guaranteed allergen-free status when unverifiable (R-02); never approve blocked ingredients (R-01).

### 4.2 Feature 2: Personalized Recipe Generation & Substitution Diff
- Generates up to 3 distinct authentic Indian recipes matching confirmed pantry and cookware.
- **Automatic ICMR-Validated Substitutions with Diff Display**:
  - Proposes compliant alternatives (e.g., *Raw Banana* for *Potato* under Jain restrictions, or *Tofu* for *Paneer* under Vegan preferences).
  - UI shows a dedicated **Substitution Diff Card** comparing original vs. substituted ingredients and updating calculated nutrition automatically.

### 4.3 Feature 3: Conversational Food Guidance
- Accessible via the **"Ask Mindful Chef" (माइंडफुल शेफ से पूछें)** tab in the AI Studio.
- Multi-turn conversation grounded in the user's active dietary protocol and pantry inventory.
- Real-time responses in the user's active language choice (English or Hindi).

---

## 5. Verification & Test Results
- All 14 unit test suites passed with 0 errors (`BUILD SUCCESSFUL in 55s, 33 actionable tasks executed`).
- Applet compilation succeeded with 0 errors (`compile_applet` passed cleanly).
