package com.example.domain

import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.TargetHistoryEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.ui.i18n.AppLanguage

data class DayProgressPoint(
    val dateString: String,
    val shortDateLabel: String,
    val containers: List<CanonicalMealContainer>,
    val hasMealRecord: Boolean,
    val isRecordedZeroCalories: Boolean,
    val calories: Float?,
    val hasPartialCalories: Boolean,
    val missingNutrientItemCount: Int,
    val hasWaterRecord: Boolean,
    val waterMl: Int,
    val waterEntriesCount: Int,
    val hasStepRecord: Boolean,
    val steps: Int,
    val effectiveTargets: EffectiveTargets
)

data class SevenDayTrendSummary(
    val days: List<DayProgressPoint>,
    val recordedCalorieDays: Int,
    val averageCaloriesAcrossRecordedDays: Float?,
    val recordedWaterDays: Int,
    val averageWaterAcrossRecordedDays: Int?,
    val recordedStepDays: Int,
    val averageStepsAcrossRecordedDays: Int?,
    val totalPartialCalorieDays: Int,
    val isStale: Boolean = false
)

enum class MealAnalysisRange {
    TODAY,
    LAST_7_DAYS
}

data class MealAnalysisFinding(
    val titleEn: String,
    val titleHi: String,
    val detailEn: String,
    val detailHi: String,
    val evidenceLabel: String
)

data class MealAnalysisReport(
    val range: MealAnalysisRange,
    val startDate: String,
    val endDate: String,
    val totalDaysInRange: Int,
    val recordedDaysCount: Int,
    val totalConfirmedItems: Int,
    val partialItemsCount: Int,
    val averageKnownCaloriesPerRecordedDay: Float?,
    val findings: List<MealAnalysisFinding>,
    val dataCoverageNoteEn: String,
    val dataCoverageNoteHi: String
)

/**
 * Pure deterministic analyzer powering both Progress & Trends and Nutri Guide -> Understand My Meals.
 * - Evaluates each day against its effective target from [TargetHistoryEntity]
 * - Excludes unrecorded days from average denominators and discloses exact coverage
 * - Distinguishes no record vs recorded zero vs partial nutrient data
 * - Never infers missed meals, nutrient deficiencies, or allergen safety from missing data
 */
object MealTrendAnalyzer {

    fun buildSevenDaySummary(
        dates: List<String>,
        todayDate: String,
        mealLogs: List<MealLogEntity>,
        waterLogs: List<WaterLogEntity>,
        activityLogs: List<ActivityLogEntity>,
        targetHistory: List<TargetHistoryEntity>,
        profile: UserProfileEntity?,
        language: AppLanguage = AppLanguage.ENGLISH,
        isStale: Boolean = false
    ): SevenDayTrendSummary {
        val mealsByDate = mealLogs.filter { it.isConfirmed }.groupBy { it.dateString }
        val waterByDate = waterLogs.groupBy { it.dateString }
        val activityByDate = activityLogs.associateBy { it.dateString }

        val points = dates.map { dateStr ->
            val dayMeals = mealsByDate[dateStr].orEmpty()
            val byCategory = dayMeals.groupBy { MealCategory.normalize(it.mealType) }
            val containers = MealCategory.ALL_IN_ORDER.map { cat ->
                CanonicalMealContainer(
                    container = null,
                    category = cat,
                    dateString = dateStr,
                    items = byCategory[cat].orEmpty().sortedBy { it.consumedAt }
                )
            }
            val effectiveTargets = TargetHistoryResolver.resolveForDate(dateStr, targetHistory, profile)
            val dailySummary = CanonicalNutritionAggregator.summarizeDay(
                dateString = dateStr,
                containers = containers,
                effectiveCalorieTarget = effectiveTargets.calorieTarget
            )
            val isZeroRecorded = dailySummary.confirmedItemCount > 0 &&
                dailySummary.totalCalories != null &&
                dailySummary.totalCalories == 0f &&
                !dailySummary.hasPartialNutrients

            val dayWaterLogs = waterByDate[dateStr].orEmpty()
            val dayActivity = activityByDate[dateStr]

            DayProgressPoint(
                dateString = dateStr,
                shortDateLabel = LocalDateUtils.formatShortAxisDate(dateStr, todayDate, language),
                containers = containers,
                hasMealRecord = dailySummary.confirmedItemCount > 0,
                isRecordedZeroCalories = isZeroRecorded,
                calories = dailySummary.totalCalories,
                hasPartialCalories = dailySummary.hasPartialNutrients,
                missingNutrientItemCount = dailySummary.missingNutrientItemCount,
                hasWaterRecord = dayWaterLogs.isNotEmpty(),
                waterMl = dayWaterLogs.sumOf { it.amountMl },
                waterEntriesCount = dayWaterLogs.size,
                hasStepRecord = dayActivity != null,
                steps = dayActivity?.steps ?: 0,
                effectiveTargets = effectiveTargets
            )
        }

        val calorieDays = points.filter { it.hasMealRecord && it.calories != null }
        val avgCal = if (calorieDays.isNotEmpty()) {
            calorieDays.mapNotNull { it.calories }.average().toFloat()
        } else {
            null
        }

        val waterDays = points.filter { it.hasWaterRecord }
        val avgWater = if (waterDays.isNotEmpty()) {
            waterDays.map { it.waterMl }.average().toInt()
        } else {
            null
        }

        val stepDays = points.filter { it.hasStepRecord }
        val avgSteps = if (stepDays.isNotEmpty()) {
            stepDays.map { it.steps }.average().toInt()
        } else {
            null
        }

        return SevenDayTrendSummary(
            days = points,
            recordedCalorieDays = calorieDays.size,
            averageCaloriesAcrossRecordedDays = avgCal,
            recordedWaterDays = waterDays.size,
            averageWaterAcrossRecordedDays = avgWater,
            recordedStepDays = stepDays.size,
            averageStepsAcrossRecordedDays = avgSteps,
            totalPartialCalorieDays = points.count { it.hasPartialCalories },
            isStale = isStale
        )
    }

    fun analyzeConfirmedMeals(
        range: MealAnalysisRange,
        dates: List<String>,
        mealLogs: List<MealLogEntity>,
        waterLogs: List<WaterLogEntity>,
        targetHistory: List<TargetHistoryEntity>,
        profile: UserProfileEntity?
    ): MealAnalysisReport {
        val dateSet = dates.toSet()
        val scopedMeals = mealLogs.filter { it.isConfirmed && it.dateString in dateSet }
        val mealsByDate = scopedMeals.groupBy { it.dateString }
        val waterByDate = waterLogs.filter { it.dateString in dateSet }.groupBy { it.dateString }

        val recordedDates = dates.filter { mealsByDate[it].orEmpty().isNotEmpty() }
        val partialItemsCount = scopedMeals.count {
            it.calories == null || it.protein == null || it.carbs == null || it.fat == null || it.isNutritionPartial
        }

        val dailyCalorieTotals = recordedDates.mapNotNull { d ->
            val known = mealsByDate[d].orEmpty().mapNotNull { it.calories }
            if (known.isNotEmpty()) known.sum() else null
        }
        val avgKnownCalories = if (dailyCalorieTotals.isNotEmpty()) {
            dailyCalorieTotals.average().toFloat()
        } else {
            null
        }

        val findings = mutableListOf<MealAnalysisFinding>()

        if (scopedMeals.isEmpty()) {
            findings.add(
                MealAnalysisFinding(
                    titleEn = "No confirmed meal records in this range",
                    titleHi = "इस अवधि में कोई पुष्ट भोजन रिकॉर्ड नहीं है",
                    detailEn = "Only confirmed diary entries are analyzed. Unrecorded days are not treated as skipped meals or nutrient deficiencies.",
                    detailHi = "केवल पुष्ट डायरी प्रविष्टियों का विश्लेषण किया जाता है। अनदर्ज दिनों को छूटे हुए भोजन या पोषण कमी के रूप में नहीं माना जाता।",
                    evidenceLabel = "0 / ${dates.size} days recorded"
                )
            )
        } else {
            // 1. Check restriction / dietary-pattern findings across the range using EatingInsightsEngine
            val conflictTitles = linkedSetOf<String>()
            val conflictEvidence = linkedSetOf<String>()
            for (d in recordedDates) {
                val dayItems = mealsByDate[d].orEmpty()
                val byCat = dayItems.groupBy { MealCategory.normalize(it.mealType) }
                val containers = MealCategory.ALL_IN_ORDER.map { cat ->
                    CanonicalMealContainer(null, cat, d, byCat[cat].orEmpty())
                }
                val report = EatingInsightsEngine.evaluate(
                    dateString = d,
                    containers = containers,
                    profile = profile,
                    effectiveTargets = TargetHistoryResolver.resolveForDate(d, targetHistory, profile),
                    totalWaterMl = waterByDate[d].orEmpty().sumOf { it.amountMl }
                )
                report.allFindings
                    .filter { it.priority == InsightPriority.RESTRICTION_CONFLICT || it.priority == InsightPriority.DIETARY_PATTERN_CONFLICT }
                    .forEach { finding ->
                        conflictTitles.add(finding.titleEn)
                        conflictEvidence.addAll(finding.evidenceItems)
                    }
            }
            if (conflictEvidence.isNotEmpty()) {
                findings.add(
                    MealAnalysisFinding(
                        titleEn = "Restriction or dietary pattern items to verify",
                        titleHi = "जांचने योग्य आहार या प्रतिबंध संबंधी आइटम",
                        detailEn = "Confirmed entries (${conflictEvidence.joinToString(", ")}) matched your saved restrictions or dietary pattern. Always verify prepared ingredients.",
                        detailHi = "पुष्ट प्रविष्टियाँ (${conflictEvidence.joinToString(", ")}) आपकी सहेजी गई पाबंदियों या आहार शैली से मेल खाती हैं। कृपया तैयार सामग्री की पुष्टि करें।",
                        evidenceLabel = conflictTitles.take(2).joinToString(" • ")
                    )
                )
            }

            // 2. Calorie target comparison across recorded days with valid effective targets
            var daysWithTargetAndCalories = 0
            var daysAboveTarget = 0
            var daysWithinTarget = 0
            for (d in recordedDates) {
                val target = TargetHistoryResolver.resolveForDate(d, targetHistory, profile).calorieTarget
                val knownCal = mealsByDate[d].orEmpty().mapNotNull { it.calories }.takeIf { it.isNotEmpty() }?.sum()
                if (target != null && knownCal != null) {
                    daysWithTargetAndCalories++
                    if (knownCal > target) daysAboveTarget++ else daysWithinTarget++
                }
            }
            if (daysWithTargetAndCalories > 0) {
                val avgStr = avgKnownCalories?.toInt()?.toString() ?: "—"
                findings.add(
                    MealAnalysisFinding(
                        titleEn = "Calorie intake vs saved daily target",
                        titleHi = "सहेजे गए दैनिक लक्ष्य की तुलना में कैलोरी सेवन",
                        detailEn = "Across $daysWithTargetAndCalories recorded day(s) with a saved target, average recorded energy was $avgStr kcal/day ($daysWithinTarget at or below target, $daysAboveTarget above target). Lower intake is not automatically healthier.",
                        detailHi = "सहेजे गए लक्ष्य वाले $daysWithTargetAndCalories दर्ज दिन(ओं) में औसत ऊर्जा सेवन $avgStr kcal/दिन रहा ($daysWithinTarget लक्ष्य के भीतर, $daysAboveTarget लक्ष्य से अधिक)। कम कैलोरी अपने-आप अधिक स्वास्थ्यकर नहीं होती।",
                        evidenceLabel = "$daysWithTargetAndCalories day(s) compared"
                    )
                )
            }

            // 3. Category distribution (neutral factual count)
            val categoryCounts = MealCategory.ALL_IN_ORDER.map { cat ->
                cat.storageName to scopedMeals.count { MealCategory.normalize(it.mealType) == cat }
            }.filter { it.second > 0 }
            if (categoryCounts.isNotEmpty()) {
                val breakdown = categoryCounts.joinToString(", ") { "${it.first}: ${it.second}" }
                findings.add(
                    MealAnalysisFinding(
                        titleEn = "Logged meal category distribution",
                        titleHi = "दर्ज भोजन श्रेणियों का वितरण",
                        detailEn = "Confirmed items by category: $breakdown. Categories without entries mean no items were logged, not that a meal was skipped.",
                        detailHi = "श्रेणी के अनुसार पुष्ट आइटम: $breakdown। खाली श्रेणी का अर्थ है कि कोई प्रविष्टि दर्ज नहीं की गई, न कि भोजन छोड़ा गया।",
                        evidenceLabel = "${scopedMeals.size} confirmed item(s)"
                    )
                )
            }

            // 4. Data completeness disclosure
            if (partialItemsCount > 0) {
                findings.add(
                    MealAnalysisFinding(
                        titleEn = "Incomplete nutrient entries disclosed",
                        titleHi = "अधूरे पोषण विवरण की जानकारी",
                        detailEn = "$partialItemsCount confirmed item(s) had missing nutrient values, kept as unknown (never zero). Totals reflect only available values.",
                        detailHi = "$partialItemsCount पुष्ट आइटम में पोषण मान अनुपलब्ध थे जिन्हें अज्ञात रखा गया है (शून्य नहीं)। कुल मान केवल उपलब्ध डेटा दर्शाते हैं।",
                        evidenceLabel = "$partialItemsCount partial item(s)"
                    )
                )
            }
        }

        val startDate = dates.firstOrNull().orEmpty()
        val endDate = dates.lastOrNull().orEmpty()
        val coverageEn = "Coverage: ${recordedDates.size} of ${dates.size} day(s) with confirmed logs • ${scopedMeals.size} item(s)" +
            if (partialItemsCount > 0) " • $partialItemsCount item(s) with partial nutrients" else ""
        val coverageHi = "डेटा कवरेज: ${dates.size} में से ${recordedDates.size} दिन पुष्ट लॉग • ${scopedMeals.size} आइटम" +
            if (partialItemsCount > 0) " • $partialItemsCount आंशिक पोषण आइटम" else ""

        return MealAnalysisReport(
            range = range,
            startDate = startDate,
            endDate = endDate,
            totalDaysInRange = dates.size,
            recordedDaysCount = recordedDates.size,
            totalConfirmedItems = scopedMeals.size,
            partialItemsCount = partialItemsCount,
            averageKnownCaloriesPerRecordedDay = avgKnownCalories,
            findings = findings,
            dataCoverageNoteEn = coverageEn,
            dataCoverageNoteHi = coverageHi
        )
    }
}
