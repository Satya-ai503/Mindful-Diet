package com.example.domain

import com.example.data.local.entity.UserProfileEntity
import com.example.domain.ai.IngredientNormalizer
import java.util.Locale

enum class InsightPriority(val rank: Int) {
    RESTRICTION_CONFLICT(1),
    DIETARY_PATTERN_CONFLICT(2),
    TARGET_COMPARISON(3),
    OPTIONAL_SUGGESTION(4)
}

data class EatingInsight(
    val id: String,
    val priority: InsightPriority,
    val titleEn: String,
    val titleHi: String,
    val explanationEn: String,
    val explanationHi: String,
    val evidenceItems: List<String>,
    val isInformationalOnly: Boolean = false
)

data class EatingInsightsReport(
    val dateString: String,
    val primaryFinding: EatingInsight?,
    val allFindings: List<EatingInsight>,
    val isStale: Boolean = false,
    val isUnavailable: Boolean = false,
    val statusNoteEn: String? = null,
    val statusNoteHi: String? = null
)

/**
 * Deterministic, explainable Eating Insights engine.
 * Rules run strictly over confirmed canonical meal items, saved profile restrictions, and valid targets.
 * Priority order:
 *  1. Known allergy / exclusion conflicts
 *  2. Supported dietary-pattern conflicts
 *  3. Target comparisons (only when a valid saved target exists; neutral tone)
 *  4. Optional completeness / hydration / balance suggestions
 *
 * Never infers safety from missing ingredients, never shames users, never diagnoses medical conditions.
 */
object EatingInsightsEngine {

    fun evaluate(
        dateString: String,
        containers: List<CanonicalMealContainer>,
        profile: UserProfileEntity?,
        effectiveTargets: EffectiveTargets?,
        totalWaterMl: Int,
        isStale: Boolean = false,
        refreshFailed: Boolean = false
    ): EatingInsightsReport {
        val confirmedItems = containers.flatMap { it.confirmedItems }
        val findings = mutableListOf<EatingInsight>()

        if (confirmedItems.isEmpty()) {
            val emptyInsight = EatingInsight(
                id = "no_meals_$dateString",
                priority = InsightPriority.OPTIONAL_SUGGESTION,
                titleEn = "Log your first meal to unlock daily insights",
                titleHi = "दैनिक सुझाव देखने के लिए अपना पहला भोजन दर्ज करें",
                explanationEn = "Insights are computed strictly from confirmed meal logs and your saved preferences.",
                explanationHi = "सुझाव केवल आपके पुष्ट भोजन रिकॉर्ड और सहेजी गई प्राथमिकताओं के आधार पर बनाए जाते हैं।",
                evidenceItems = emptyList(),
                isInformationalOnly = true
            )
            return EatingInsightsReport(
                dateString = dateString,
                primaryFinding = emptyInsight,
                allFindings = listOf(emptyInsight),
                isStale = isStale,
                isUnavailable = refreshFailed,
                statusNoteEn = if (refreshFailed) "Showing local data; cloud refresh unavailable." else if (isStale) "Insights may be out of date." else null,
                statusNoteHi = if (refreshFailed) "स्थानीय डेटा दिखाया जा रहा है; क्लाउड रिफ्रेश उपलब्ध नहीं है।" else if (isStale) "सुझाव पुराने हो सकते हैं।" else null
            )
        }

        // 1. Saved Allergy & Voluntary Exclusion Conflicts
        val normalizedRestrictions = if (profile != null) {
            RestrictionNormalizer.parseAndNormalize(profile.allergies, profile.exclusions)
        } else {
            NormalizedRestrictions(emptyList(), emptyList(), emptyList())
        }

        for (allergy in normalizedRestrictions.confirmedAllergies) {
            val tokens = RestrictionNormalizer.matchTokensFor(allergy)
            val matchedItems = confirmedItems.filter { item ->
                val text = item.foodName.lowercase(Locale.ROOT)
                tokens.any { token -> matchesWord(text, token) }
            }
            if (matchedItems.isNotEmpty()) {
                val names = matchedItems.map { it.foodName }.distinct()
                findings.add(
                    EatingInsight(
                        id = "allergy_${allergy.lowercase(Locale.ROOT)}_$dateString",
                        priority = InsightPriority.RESTRICTION_CONFLICT,
                        titleEn = "Saved allergen match: $allergy",
                        titleHi = "सहेजी गई एलर्जी से मेल: $allergy",
                        explanationEn = "Logged item(s) (${names.joinToString(", ")}) may contain your saved allergen ($allergy). Verify actual preparation ingredients.",
                        explanationHi = "दर्ज भोजन (${names.joinToString(", ")}) में आपकी सहेजी गई एलर्जी ($allergy) हो सकती है। कृपया वास्तविक सामग्री की जांच करें।",
                        evidenceItems = names
                    )
                )
            }
        }

        for (exclusion in normalizedRestrictions.voluntaryExclusions) {
            val tokens = RestrictionNormalizer.matchTokensFor(exclusion)
            val matchedItems = confirmedItems.filter { item ->
                val text = item.foodName.lowercase(Locale.ROOT)
                tokens.any { token -> matchesWord(text, token) }
            }
            if (matchedItems.isNotEmpty()) {
                val names = matchedItems.map { it.foodName }.distinct()
                findings.add(
                    EatingInsight(
                        id = "exclusion_${exclusion.lowercase(Locale.ROOT)}_$dateString",
                        priority = InsightPriority.RESTRICTION_CONFLICT,
                        titleEn = "Saved exclusion noted: $exclusion",
                        titleHi = "सहेजा गया परिहार मिला: $exclusion",
                        explanationEn = "Logged item(s) (${names.joinToString(", ")}) match your saved exclusion ($exclusion).",
                        explanationHi = "दर्ज भोजन (${names.joinToString(", ")}) आपके सहेजे गए परिहार ($exclusion) से मेल खाते हैं।",
                        evidenceItems = names
                    )
                )
            }
        }

        // 2. Supported Dietary-Pattern Conflicts
        val dietPattern = profile?.dietaryPattern?.trim().orEmpty()
        if (dietPattern.isNotEmpty()) {
            val lowerDiet = dietPattern.lowercase(Locale.ROOT)
            val conflictingItems = confirmedItems.filter { item ->
                val name = item.foodName
                when {
                    lowerDiet.contains("vegan") ->
                        IngredientNormalizer.isMeatOrSeafood(name) ||
                            IngredientNormalizer.isEgg(name) ||
                            IngredientNormalizer.isDairy(name) ||
                            IngredientNormalizer.isHoney(name)
                    lowerDiet.contains("jain") ->
                        IngredientNormalizer.isMeatOrSeafood(name) ||
                            IngredientNormalizer.isEgg(name) ||
                            IngredientNormalizer.isRootVegetable(name)
                    lowerDiet.contains("vegetarian") && !lowerDiet.contains("non") && !lowerDiet.contains("egg") ->
                        IngredientNormalizer.isMeatOrSeafood(name) || IngredientNormalizer.isEgg(name)
                    lowerDiet.contains("eggetarian") ->
                        IngredientNormalizer.isMeatOrSeafood(name)
                    else -> false
                }
            }
            if (conflictingItems.isNotEmpty()) {
                val names = conflictingItems.map { it.foodName }.distinct()
                findings.add(
                    EatingInsight(
                        id = "diet_conflict_$dateString",
                        priority = InsightPriority.DIETARY_PATTERN_CONFLICT,
                        titleEn = "Dietary pattern check ($dietPattern)",
                        titleHi = "आहार शैली जांच ($dietPattern)",
                        explanationEn = "Logged item(s) (${names.joinToString(", ")}) appear to conflict with your saved $dietPattern dietary pattern. Verify recipe ingredients.",
                        explanationHi = "दर्ज भोजन (${names.joinToString(", ")}) आपकी सहेजी गई $dietPattern आहार शैली से मेल नहीं खाते। कृपया सामग्री की पुष्टि करें।",
                        evidenceItems = names
                    )
                )
            }
        }

        // 3. Target Comparisons (only when valid saved target exists; neutral tone)
        val summary = CanonicalNutritionAggregator.summarizeDay(
            dateString = dateString,
            containers = containers,
            effectiveCalorieTarget = effectiveTargets?.calorieTarget
        )

        if (summary.hasValidTarget && summary.totalCalories != null && summary.effectiveCalorieTarget != null) {
            val consumed = summary.totalCalories.toInt()
            val target = summary.effectiveCalorieTarget
            val partialSuffixEn = if (summary.hasPartialNutrients) " Totals are partial because ${summary.missingNutrientItemCount} item(s) have incomplete nutrient data." else ""
            val partialSuffixHi = if (summary.hasPartialNutrients) " कुल मान आंशिक है क्योंकि ${summary.missingNutrientItemCount} आइटम का पोषण डेटा अधूरा है।" else ""

            if (summary.excessCalories != null && summary.excessCalories > 0) {
                findings.add(
                    EatingInsight(
                        id = "target_above_$dateString",
                        priority = InsightPriority.TARGET_COMPARISON,
                        titleEn = "Logged calories are ${summary.excessCalories} kcal above target",
                        titleHi = "दर्ज कैलोरी लक्ष्य से ${summary.excessCalories} kcal अधिक है",
                        explanationEn = "Recorded intake is $consumed kcal against your saved target of $target kcal (+${summary.excessCalories} kcal).$partialSuffixEn",
                        explanationHi = "दर्ज सेवन $consumed kcal है, जबकि आपका सहेजा गया लक्ष्य $target kcal है (+${summary.excessCalories} kcal)।$partialSuffixHi",
                        evidenceItems = listOf("$consumed kcal / $target kcal")
                    )
                )
            } else if (summary.remainingCalories != null) {
                findings.add(
                    EatingInsight(
                        id = "target_progress_$dateString",
                        priority = InsightPriority.TARGET_COMPARISON,
                        titleEn = "${summary.remainingCalories} kcal remaining toward your saved target",
                        titleHi = "आपके सहेजे गए लक्ष्य में ${summary.remainingCalories} kcal शेष हैं",
                        explanationEn = "Recorded intake is $consumed kcal of your $target kcal daily target (${summary.percentOfTarget ?: 0}%).$partialSuffixEn",
                        explanationHi = "दर्ज सेवन आपके $target kcal दैनिक लक्ष्य में से $consumed kcal (${summary.percentOfTarget ?: 0}%) है।$partialSuffixHi",
                        evidenceItems = listOf("$consumed kcal / $target kcal")
                    )
                )
            }
        }

        // 4. Optional Evidence-Backed Suggestions (Completeness & Hydration)
        if (summary.hasPartialNutrients) {
            val unknownNames = confirmedItems
                .filter { it.calories == null || it.protein == null || it.carbs == null || it.fat == null || it.isNutritionPartial }
                .map { it.foodName }
                .distinct()
            findings.add(
                EatingInsight(
                    id = "partial_nutrients_$dateString",
                    priority = InsightPriority.OPTIONAL_SUGGESTION,
                    titleEn = "Partial nutrition data on ${unknownNames.size} item(s)",
                    titleHi = "${unknownNames.size} आइटम का पोषण डेटा आंशिक है",
                    explanationEn = "Missing nutrient values for ${unknownNames.joinToString(", ")} are kept as unknown (not zero). Safety and full macro totals cannot be inferred from incomplete entries.",
                    explanationHi = "${unknownNames.joinToString(", ")} के अनुपलब्ध पोषण मान 'अज्ञात' रखे गए हैं (शून्य नहीं)। अधूरे विवरण से पूर्ण पोषण या सुरक्षा का अनुमान नहीं लगाया जा सकता।",
                    evidenceItems = unknownNames,
                    isInformationalOnly = true
                )
            )
        }

        val waterTarget = effectiveTargets?.waterTargetMl
        if (waterTarget != null && waterTarget > 0 && totalWaterMl < waterTarget) {
            val remainingMl = waterTarget - totalWaterMl
            findings.add(
                EatingInsight(
                    id = "water_reminder_$dateString",
                    priority = InsightPriority.OPTIONAL_SUGGESTION,
                    titleEn = "$remainingMl ml remaining to reach your hydration goal",
                    titleHi = "जल लक्ष्य पूरा करने में $remainingMl ml शेष है",
                    explanationEn = "Recorded hydration is $totalWaterMl ml of your saved $waterTarget ml daily goal.",
                    explanationHi = "आपने सहेजे गए $waterTarget ml दैनिक लक्ष्य में से $totalWaterMl ml जल दर्ज किया है।",
                    evidenceItems = listOf("$totalWaterMl ml / $waterTarget ml"),
                    isInformationalOnly = true
                )
            )
        }

        val sorted = findings.sortedBy { it.priority.rank }
        val statusNoteEn = when {
            refreshFailed -> "Refresh unavailable — showing last confirmed local data."
            isStale -> "Insights may be out of date — refresh to update."
            else -> null
        }
        val statusNoteHi = when {
            refreshFailed -> "रिफ्रेश उपलब्ध नहीं — अंतिम पुष्ट स्थानीय डेटा दिखाया जा रहा है।"
            isStale -> "सुझाव पुराने हो सकते हैं — अपडेट करने के लिए रिफ्रेश करें।"
            else -> null
        }

        return EatingInsightsReport(
            dateString = dateString,
            primaryFinding = sorted.firstOrNull(),
            allFindings = sorted,
            isStale = isStale,
            isUnavailable = refreshFailed,
            statusNoteEn = statusNoteEn,
            statusNoteHi = statusNoteHi
        )
    }

    private fun matchesWord(haystackLower: String, tokenLower: String): Boolean {
        if (tokenLower.isBlank()) return false
        return Regex("\\b${Regex.escape(tokenLower)}\\b").containsMatchIn(haystackLower)
    }
}
