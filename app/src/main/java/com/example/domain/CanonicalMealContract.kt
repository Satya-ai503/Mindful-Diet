package com.example.domain

import com.example.data.local.entity.MealContainerEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.TargetHistoryEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.ui.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Canonical meal categories for the cross-module Single Meal Logging Contract.
 * At most one canonical saved meal container may exist per (authenticatedUserId, localDate, category).
 */
enum class MealCategory(val storageName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks");

    companion object {
        val ALL_IN_ORDER: List<MealCategory> = listOf(BREAKFAST, LUNCH, DINNER, SNACKS)

        fun normalize(raw: String?): MealCategory {
            val cleaned = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                cleaned == "breakfast" -> BREAKFAST
                cleaned == "lunch" -> LUNCH
                cleaned == "dinner" -> DINNER
                cleaned == "snack" || cleaned == "snacks" || cleaned.contains("snack") -> SNACKS
                else -> LUNCH
            }
        }

        fun normalizeStorageName(raw: String?): String = normalize(raw).storageName

        fun buildCanonicalContainerId(userId: String, dateString: String, category: MealCategory): String {
            return "mc_${userId}_${dateString}_${category.storageName.lowercase(Locale.ROOT)}"
        }
    }
}

/**
 * Local-calendar date helpers that always use the device's local Calendar timezone (never UTC)
 * so midnight rollovers and travel never silently shift a selected local date.
 */
object LocalDateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"

    fun todayLocalDate(calendar: Calendar = Calendar.getInstance()): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
        sdf.timeZone = calendar.timeZone
        return sdf.format(calendar.time)
    }

    fun isValidIsoDate(dateString: String): Boolean {
        return Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateString)
    }

    fun parseLocalCalendar(dateString: String): Calendar {
        val cal = Calendar.getInstance()
        val parts = dateString.split("-")
        if (parts.size == 3) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            val day = parts[2].toIntOrNull()
            if (year != null && month != null && day != null) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
                cal.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
                cal.set(Calendar.HOUR_OF_DAY, 12)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
        }
        return cal
    }

    fun shiftLocalDate(dateString: String, deltaDays: Int): String {
        val cal = parseLocalCalendar(dateString)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return todayLocalDate(cal)
    }

    fun lastNDaysLocalDates(days: Int = 7, anchorDate: String = todayLocalDate()): List<String> {
        val count = days.coerceAtLeast(1)
        val anchor = parseLocalCalendar(anchorDate)
        return ((count - 1) downTo 0).map { offset ->
            val slot = anchor.clone() as Calendar
            slot.add(Calendar.DAY_OF_YEAR, -offset)
            todayLocalDate(slot)
        }
    }

    fun formatShortAxisDate(dateString: String, todayDate: String = todayLocalDate(), language: AppLanguage = AppLanguage.ENGLISH): String {
        if (dateString == todayDate) {
            return if (language == AppLanguage.HINDI) "आज" else "Today"
        }
        val cal = parseLocalCalendar(dateString)
        val locale = if (language == AppLanguage.HINDI) Locale.forLanguageTag("hi-IN") else Locale.US
        val fmt = SimpleDateFormat("d MMM", locale)
        fmt.timeZone = cal.timeZone
        return fmt.format(cal.time)
    }

    fun formatFullDisplayDate(dateString: String, todayDate: String = todayLocalDate(), language: AppLanguage = AppLanguage.ENGLISH): String {
        val cal = parseLocalCalendar(dateString)
        val locale = if (language == AppLanguage.HINDI) Locale.forLanguageTag("hi-IN") else Locale.US
        val fmt = SimpleDateFormat("EEE, d MMM yyyy", locale)
        fmt.timeZone = cal.timeZone
        val formatted = fmt.format(cal.time)
        return if (dateString == todayDate) {
            if (language == AppLanguage.HINDI) "आज • $formatted" else "Today • $formatted"
        } else {
            formatted
        }
    }

    fun formatFriendlyLocalDate(dateString: String, language: AppLanguage = AppLanguage.ENGLISH): String {
        return formatFullDisplayDate(dateString = dateString, todayDate = todayLocalDate(), language = language)
    }
}

/**
 * Explicit validation for portion quantity and numeric inputs so malformed, zero, negative,
 * or out-of-range values are rejected without losing the user's draft text.
 */
sealed interface PortionValidationResult {
    data class Valid(val quantity: Float) : PortionValidationResult
    data class Invalid(val errorMessageEn: String, val errorMessageHi: String) : PortionValidationResult
}

object MealInputValidator {
    fun validatePortionQuantity(rawInput: String, unit: String): PortionValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return PortionValidationResult.Invalid(
                errorMessageEn = "Please enter a quantity greater than 0.",
                errorMessageHi = "कृपया 0 से अधिक मात्रा दर्ज करें।"
            )
        }
        val parsed = trimmed.toFloatOrNull()
        if (parsed == null || parsed.isNaN() || parsed.isInfinite()) {
            return PortionValidationResult.Invalid(
                errorMessageEn = "Enter a valid numeric quantity (e.g., 1 or 1.5).",
                errorMessageHi = "कृपया मान्य संख्यात्मक मात्रा दर्ज करें (जैसे 1 या 1.5)।"
            )
        }
        if (parsed <= 0f) {
            return PortionValidationResult.Invalid(
                errorMessageEn = "Quantity must be greater than 0.",
                errorMessageHi = "मात्रा 0 से अधिक होनी चाहिए।"
            )
        }
        val lowerUnit = unit.lowercase(Locale.ROOT)
        val maxAllowed = if (lowerUnit.contains("gram") || lowerUnit == "g" || lowerUnit.contains("ml")) {
            5000f
        } else {
            50f
        }
        if (parsed > maxAllowed) {
            return PortionValidationResult.Invalid(
                errorMessageEn = "Quantity exceeds allowed range (max ${maxAllowed.toInt()} $unit).",
                errorMessageHi = "मात्रा मान्य सीमा से अधिक है (अधिकतम ${maxAllowed.toInt()} $unit)।"
            )
        }
        return PortionValidationResult.Valid(parsed)
    }

    fun validatePositiveIntTarget(rawInput: String, min: Int, max: Int, labelEn: String, labelHi: String): Pair<Int?, Pair<String, String>?> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Pair(null, null) // Optional / unset
        val parsed = trimmed.toIntOrNull()
            ?: return Pair(null, Pair("Enter a valid whole number for $labelEn.", "$labelHi के लिए मान्य पूर्ण संख्या दर्ज करें।"))
        if (parsed < min || parsed > max) {
            return Pair(null, Pair("$labelEn must be between $min and $max.", "$labelHi का मान $min और $max के बीच होना चाहिए।"))
        }
        return Pair(parsed, null)
    }

    fun validatePortionQuantity(rawInput: String): Result<Float> {
        return when (val res = validatePortionQuantity(rawInput, "serving")) {
            is PortionValidationResult.Valid -> Result.success(res.quantity)
            is PortionValidationResult.Invalid -> Result.failure(IllegalArgumentException(res.errorMessageEn))
        }
    }

    fun validateSteps(rawInput: String): Result<Int> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a valid step count."))
        val parsed = trimmed.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a whole number for steps."))
        if (parsed < 0 || parsed > 200_000) {
            return Result.failure(IllegalArgumentException("Steps must be between 0 and 200,000."))
        }
        return Result.success(parsed)
    }

    fun validateWaterMl(rawInput: String): Result<Int> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a valid water target (ml)."))
        val parsed = trimmed.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a whole number for water (ml)."))
        if (parsed < 50 || parsed > 15_000) {
            return Result.failure(IllegalArgumentException("Water target must be between 50 ml and 15,000 ml."))
        }
        return Result.success(parsed)
    }

    fun validateAge(rawInput: String): Result<Int?> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Result.success(null)
        val parsed = trimmed.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid whole number for age."))
        if (parsed < 10 || parsed > 120) {
            return Result.failure(IllegalArgumentException("Age must be between 10 and 120 years."))
        }
        return Result.success(parsed)
    }

    fun validateWeightKg(rawInput: String): Result<Float?> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Result.success(null)
        val parsed = trimmed.toFloatOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid weight in kg."))
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 20f || parsed > 350f) {
            return Result.failure(IllegalArgumentException("Weight must be between 20 kg and 350 kg."))
        }
        return Result.success(parsed)
    }
}

/**
 * Canonical saved meal container combining container metadata + all confirmed items inside it.
 * Distinguishes no record (container == null && items.isEmpty()) from a recorded zero
 * (items present with 0 kcal) and from unknown/partial nutrient data (null nutrient fields).
 */
data class CanonicalMealContainer(
    val container: MealContainerEntity?,
    val category: MealCategory,
    val dateString: String,
    val items: List<MealLogEntity>
) {
    val confirmedItems: List<MealLogEntity> get() = items.filter { it.isConfirmed }
    val hasRecord: Boolean get() = confirmedItems.isNotEmpty()
    val revision: Long get() = container?.revision ?: 0L

    val missingCaloriesCount: Int get() = confirmedItems.count { it.calories == null }
    val hasPartialNutrients: Boolean
        get() = confirmedItems.any {
            it.calories == null || it.protein == null || it.carbs == null || it.fat == null || it.isNutritionPartial
        }

    val knownCalories: Float?
        get() {
            if (confirmedItems.isEmpty()) return null
            val known = confirmedItems.mapNotNull { it.calories }
            return if (known.isEmpty()) null else known.sum()
        }

    val knownProtein: Float?
        get() = confirmedItems.mapNotNull { it.protein }.takeIf { it.isNotEmpty() }?.sum()

    val knownCarbs: Float?
        get() = confirmedItems.mapNotNull { it.carbs }.takeIf { it.isNotEmpty() }?.sum()

    val knownFat: Float?
        get() = confirmedItems.mapNotNull { it.fat }.takeIf { it.isNotEmpty() }?.sum()

    val knownFiber: Float?
        get() = confirmedItems.mapNotNull { it.fiber }.takeIf { it.isNotEmpty() }?.sum()

    val isRecordedZeroCalories: Boolean
        get() = confirmedItems.isNotEmpty() && knownCalories != null && knownCalories == 0f && missingCaloriesCount == 0

    val totalCalories: Float? get() = knownCalories
}

/**
 * Aggregated daily nutrition summary derived strictly from canonical meal containers.
 */
data class CanonicalDailySummary(
    val dateString: String,
    val containers: List<CanonicalMealContainer>,
    val totalCalories: Float?,
    val totalProtein: Float?,
    val totalCarbs: Float?,
    val totalFat: Float?,
    val totalFiber: Float?,
    val confirmedItemCount: Int,
    val hasNutritionBearingEntries: Boolean,
    val hasPartialNutrients: Boolean,
    val missingNutrientItemCount: Int,
    val effectiveCalorieTarget: Int?,
    val hasValidTarget: Boolean,
    val remainingCalories: Int?, // Always >= 0 when target is valid
    val excessCalories: Int?,    // Positive excess above target when consumed > target, else null
    val percentOfTarget: Int?    // Null when target is missing/invalid
) {
    val totalItemsCount: Int get() = confirmedItemCount
}

enum class StepUpdateMode {
    REPLACE_TOTAL,
    ADD_DELTA
}

enum class MoveConflictStrategy {
    ABORT_IF_OCCUPIED,
    MERGE_INTO_DESTINATION
}

sealed interface MoveContainerResult {
    data class Moved(val destinationContainer: CanonicalMealContainer) : MoveContainerResult
    data class ConflictRequiresConfirmation(
        val source: CanonicalMealContainer,
        val destination: CanonicalMealContainer
    ) : MoveContainerResult
    data class StaleRevision(val currentRevision: Long) : MoveContainerResult
    data class Error(val message: String) : MoveContainerResult
}

sealed interface MealMutationResult {
    data class Success(
        val container: CanonicalMealContainer,
        val item: MealLogEntity?,
        val wasIdempotentReplay: Boolean = false
    ) : MealMutationResult
    data class StaleRevision(val currentRevision: Long) : MealMutationResult
    data class ValidationError(val message: String) : MealMutationResult
    data class Error(val message: String) : MealMutationResult
}

data class EffectiveTargets(
    val dateString: String,
    val calorieTarget: Int?,
    val waterTargetMl: Int?,
    val stepTarget: Int?
)

object TargetHistoryResolver {
    /**
     * Resolves the effective targets for [dateString] without retroactively altering earlier dates.
     * Picks the latest TargetHistoryEntity with effectiveFromDate <= dateString, falling back to
     * current profile targets only if no dated history exists yet.
     */
    fun resolveForDate(
        dateString: String,
        history: List<TargetHistoryEntity>,
        currentProfile: UserProfileEntity?
    ): EffectiveTargets {
        val effectiveRecord = history
            .filter { it.effectiveFromDate <= dateString }
            .maxByOrNull { it.effectiveFromDate }

        return if (effectiveRecord != null) {
            EffectiveTargets(
                dateString = dateString,
                calorieTarget = effectiveRecord.targetCalories?.takeIf { it > 0 },
                waterTargetMl = effectiveRecord.dailyWaterTargetMl?.takeIf { it > 0 },
                stepTarget = effectiveRecord.dailyStepTarget?.takeIf { it > 0 }
            )
        } else {
            EffectiveTargets(
                dateString = dateString,
                calorieTarget = currentProfile?.targetCalories?.takeIf { it > 0 },
                waterTargetMl = currentProfile?.dailyWaterTargetMl?.takeIf { it > 0 },
                stepTarget = currentProfile?.dailyStepTarget?.takeIf { it > 0 }
            )
        }
    }
}

object CanonicalNutritionAggregator {
    fun summarizeDay(
        dateString: String,
        containers: List<CanonicalMealContainer>,
        effectiveCalorieTarget: Int?
    ): CanonicalDailySummary {
        val confirmedItems = containers.flatMap { it.confirmedItems }
        val knownCalValues = confirmedItems.mapNotNull { it.calories }
        val knownProteinValues = confirmedItems.mapNotNull { it.protein }
        val knownCarbValues = confirmedItems.mapNotNull { it.carbs }
        val knownFatValues = confirmedItems.mapNotNull { it.fat }
        val knownFiberValues = confirmedItems.mapNotNull { it.fiber }

        val totalCalories = if (knownCalValues.isNotEmpty()) knownCalValues.sum() else null
        val totalProtein = if (knownProteinValues.isNotEmpty()) knownProteinValues.sum() else null
        val totalCarbs = if (knownCarbValues.isNotEmpty()) knownCarbValues.sum() else null
        val totalFat = if (knownFatValues.isNotEmpty()) knownFatValues.sum() else null
        val totalFiber = if (knownFiberValues.isNotEmpty()) knownFiberValues.sum() else null

        val missingCount = confirmedItems.count {
            it.calories == null || it.protein == null || it.carbs == null || it.fat == null || it.isNutritionPartial
        }
        val hasNutritionBearing = confirmedItems.any {
            it.calories != null || it.protein != null || it.carbs != null || it.fat != null || it.fiber != null
        }

        val validTarget = effectiveCalorieTarget?.takeIf { it > 0 }
        val consumedInt = totalCalories?.toInt() ?: 0
        val remaining = validTarget?.let { (it - consumedInt).coerceAtLeast(0) }
        val excess = validTarget?.let { if (consumedInt > it) consumedInt - it else null }
        val percent = validTarget?.let { ((consumedInt.toFloat() / it.toFloat()) * 100f).toInt() }

        return CanonicalDailySummary(
            dateString = dateString,
            containers = containers,
            totalCalories = totalCalories,
            totalProtein = totalProtein,
            totalCarbs = totalCarbs,
            totalFat = totalFat,
            totalFiber = totalFiber,
            confirmedItemCount = confirmedItems.size,
            hasNutritionBearingEntries = hasNutritionBearing,
            hasPartialNutrients = missingCount > 0,
            missingNutrientItemCount = missingCount,
            effectiveCalorieTarget = validTarget,
            hasValidTarget = validTarget != null,
            remainingCalories = remaining,
            excessCalories = excess,
            percentOfTarget = percent
        )
    }
}
