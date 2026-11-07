# Implementation Plan: Gemini-Only AI Integration for Mindful Diet

An end-to-end architectural plan to enhance the existing **Mindful Diet** Android application with a production-grade, Google Gemini-exclusive AI intelligence system, combining **Firebase AI Logic (`gemini-3.8-flash` + `gemini-3.5-flash-lite`)**, a **Deterministic Validation Engine**, and the **ICMR-NIN Clinical Nutrition Engine**.

---

## 1. Existing Application Audit & Component Analysis

Before modifying or adding code, the existing application has been inspected across all layers:

### 1.1 Existing Reusable Components
- **Persistence & Cloud Sync**:
  - `AppDatabase` (Room database with `MealLogEntity`, `FoodEntity`, `UserProfileEntity`, `WaterLogEntity`, `ActivityLogEntity`, `RecipeEntity`).
  - `FirestoreSyncManager`: Offline-first synchronization with Cloud Firestore.
  - `PreloadedData`: Rich dataset of canonical Indian foods based on ICMR/NIN IFCT standards with macro/micro nutritional density per 100g.
- **Authentication**:
  - Google Sign-In via Jetpack `CredentialManager` and `GoogleAuthProvider`.
  - Offline-cached session management in `AuthRepository`.
- **Core Domain & Mathematics**:
  - `NutritionCalculator`: Converts Indian household portion units (Katori, Roti, Piece, Spoon, Cup, Gram) to gram weights and computes exact calories, protein, carbs, fat, and fiber.
  - `FoodFitEngine` & `RecipeRecommendationEngine`: Initial baseline heuristic engines.
- **UI & Presentation**:
  - Material 3 Compose system with dynamic theming and botanical wallpapers (`bg_light_mode.jpg` and `bg_dark_mode.png` in `drawable-nodpi`).
  - Main tab navigation: Home, Meals, AI Studio, Progress, Profile.

### 1.2 Components Requiring Modification
- `AiOrchestrator.kt`: Add fallback model routing (`gemini-3.8-flash` $\rightarrow$ `gemini-3.5-flash-lite`), conversational culinary guidance Q&A session orchestration, and substitution diff extraction.
- `FirebaseAiLogicProvider.kt`: Configure primary model (`gemini-3.8-flash`) and fallback model (`gemini-3.5-flash-lite`), add multi-turn conversation support via `startChat()`, and expand strict JSON schemas with `Schema.obj(...)`.
- `DeterministicValidationEngine.kt`: Codify exception rules R-01 through R-08, re-validation triggers, and automatic substitution safety verification.
- `AiStudioScreen.kt`: Integrate the new **Interactive Conversational Food Guidance Sheet**, allowing users to chat about recipe modifications, Ayurvedic digestion properties, and substitutions.

### 1.3 New Components Required
- `GeminiConfigService.kt`: Centralized configuration management for Gemini models, timeouts, retry backoff policies, and fallback triggers.
- `ConversationalGuidanceService.kt`: Multi-turn chat session manager with conversational history, grounded in the user's approved profile and meal context.
- `IngredientSubstitutionEngine.kt`: Automatic substitution evaluator that pairs missing ingredients with ICMR-validated alternatives and displays visual diff comparisons.

---

## 2. Gemini AI Integration Architecture

```
┌────────────────────────────────────────────────────────────────────────┐
│                        User Interface Layer                            │
│  (AI Studio Hub: Food-Fit, Recipe Generator & Conversational Guidance) │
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
│  State Machine: DRAFT → VALIDATING → APPROVED / BLOCKED / INCOMPLETE   │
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
- **Centralized Configuration**: All model IDs, temperature settings ($0.2$ for deterministic structured outputs, $0.7$ for conversational guidance), and coroutine timeout windows ($60\text{s}$) are consolidated in `GeminiConfigService.kt`.

---

## 4. Feature Specifications

### 4.1 Feature 1: Intelligent Food-Fit Assessment
- Input: User enters dish name, craving, food item, or planned meal.
- Classifications:
  - **GOOD FIT**: Passes all allergen, dietary pattern, and exclusion validations. Explains compatibility with user goals.
  - **COULD ADJUST**: Compliant culinary adjustments or lighter ingredient substitutions recommended.
  - **CHECK FIRST**: Unverifiable cross-contact, ambiguous preparation, or declared allergen detected.
- Rules: Never claim guaranteed allergen-free status when unverifiable (R-02); never approve blocked ingredients (R-01).

### 4.2 Feature 2: Personalized Recipe Generation & Substitution Diff
- Generates up to 3 distinct authentic Indian recipes matching confirmed pantry and cookware.
- **Automatic ICMR-Validated Substitutions with Diff Display**:
  - When non-stocked ingredients are needed, the engine proposes compliant alternatives (e.g., *Raw Banana* for *Potato* under Jain restrictions, or *Tofu* for *Paneer* under Vegan preferences).
  - UI shows a dedicated **Substitution Diff Card** comparing original vs. substituted ingredients and updating calculated nutrition automatically.
- State Machine: `DRAFT` $\rightarrow$ `VALIDATING` $\rightarrow$ `APPROVED` / `BLOCKED` / `INCOMPLETE`. Only `APPROVED` recipes are presented as suitable.

### 4.3 Feature 3: Conversational Food Guidance (New)
- Accessible via a dedicated **"Ask Mindful Chef"** interactive sheet inside the AI Studio.
- Multi-turn conversation grounded in the user's active dietary protocol and pantry inventory.
- Answers questions like:
  - *"How do I make Dal Makhani lighter without heavy cream?"*
  - *"What Ayurvedic spices balance Vata during cold weather?"*
  - *"Can I prepare this recipe using a standard tawa instead of an oven?"*

---

## 5. Deterministic Exception Scenarios (R-01 to R-08)

| Code | Scenario | System Action |
|---|---|---|
| **R-01** | Blocked Ingredient | Rejects recipe immediately. Scans aliases, composites, and proposed substitutions. |
| **R-02** | Unverifiable Cross-Contact | Displays clear uncertainty alert. Never claims allergen-free status. |
| **R-03** | Missing Pantry Item or Cookware | Evaluates compliant substitution with diff display, requests explicit user approval, or withholds recipe. |
| **R-04** | Missing Biometric Information | Allows full usage of app without inventing imaginary calorie targets. |
| **R-05** | Ambiguous Food Information | Requires user review and marks estimates as partial/approximate. |
| **R-06** | Missing Nutritional Mapping | Displays "Partial" or "Unavailable" nutrition rather than inventing numbers. |
| **R-07** | AI Failure / Offline | Activates degraded mode with cached recipes and preserves manual meal logging. |
| **R-08** | Conflicting Preferences | Highlights conflict (e.g., Vegan + Paneer) and offers validated plant-based alternative. |

---

## 6. Implementation Steps

1. **Step 1: Configuration & Fallback Service**
   - Create `com.example.domain.ai.GeminiConfigService.kt` defining primary (`gemini-3.8-flash`) and fallback (`gemini-3.5-flash-lite`) parameters.
2. **Step 2: AI Provider Layer Update**
   - Enhance `FirebaseAiLogicProvider.kt` with automatic fallback execution: if primary model encounters a timeout or network failure, execute fallback on `gemini-3.5-flash-lite`.
   - Add `startConversationalSession()` for multi-turn chat.
3. **Step 3: Substitution & Rule Engine Enhancement**
   - Implement `IngredientSubstitutionEngine.kt` to pair missing pantry ingredients with valid ICMR items and generate visual diffs.
   - Update `DeterministicValidationEngine.kt` to handle substitution diff calculations and ensure 100% adherence to R-01 through R-08.
4. **Step 4: ViewModel & State Architecture**
   - Add conversational guidance state flow (`AiChatUiState`) in `MainViewModel.kt`.
   - Add `sendConversationalMessage(prompt: String)` and `clearChatSession()`.
5. **Step 5: AI Studio UI Expansion**
   - Update `AiStudioScreen.kt` with a 3rd tab or interactive bottom sheet: **"Conversational Food Guidance"**.
   - Render the **Substitution Diff Card** on recipe proposals with pantry differences.
6. **Step 6: Comprehensive Testing & Verification**
   - Add automated test cases covering R-01 to R-08, fallback model invocation, and substitution diff calculations in `ExampleUnitTest.kt`.
   - Run unit tests and `compile_applet`.
