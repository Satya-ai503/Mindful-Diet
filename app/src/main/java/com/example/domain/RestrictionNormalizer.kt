package com.example.domain

import java.util.Locale

data class NormalizedRestrictions(
    val confirmedAllergies: List<String>,
    val voluntaryExclusions: List<String>,
    val ambiguousItemsNeedingClassification: List<String>
) {
    val allergies: List<String> get() = confirmedAllergies
    val exclusions: List<String> get() = voluntaryExclusions
    val ambiguousLegacyItems: List<String> get() = ambiguousItemsNeedingClassification
}

/**
 * Normalizes synonyms and casing for allergies and voluntary exclusions, prevents duplicates
 * across both lists, and surfaces ambiguous legacy entries for explicit user classification
 * instead of silently promoting or demoting them.
 */
object RestrictionNormalizer {

    private val synonymMap: Map<String, String> = mapOf(
        "peanut" to "Peanuts",
        "peanuts" to "Peanuts",
        "groundnut" to "Peanuts",
        "groundnuts" to "Peanuts",
        "mungfali" to "Peanuts",
        "moongfali" to "Peanuts",
        "dairy" to "Dairy",
        "milk" to "Dairy",
        "lactose" to "Dairy",
        "paneer" to "Dairy",
        "doodh" to "Dairy",
        "gluten" to "Gluten",
        "wheat" to "Gluten",
        "atta" to "Gluten",
        "maida" to "Gluten",
        "egg" to "Eggs",
        "eggs" to "Eggs",
        "anda" to "Eggs",
        "soy" to "Soy",
        "soya" to "Soy",
        "soybean" to "Soy",
        "sesame" to "Sesame",
        "til" to "Sesame",
        "mustard" to "Mustard",
        "sarson" to "Mustard",
        "rai" to "Mustard",
        "tree nut" to "Tree Nuts",
        "tree nuts" to "Tree Nuts",
        "almond" to "Tree Nuts",
        "almonds" to "Tree Nuts",
        "cashew" to "Tree Nuts",
        "cashews" to "Tree Nuts",
        "walnut" to "Tree Nuts",
        "walnuts" to "Tree Nuts",
        "shellfish" to "Shellfish",
        "shrimp" to "Shellfish",
        "prawn" to "Shellfish",
        "prawns" to "Shellfish",
        "crab" to "Shellfish",
        "fish" to "Fish",
        "machli" to "Fish",
        "refined sugar" to "Refined Sugar",
        "white sugar" to "Refined Sugar",
        "sugar" to "Refined Sugar",
        "onion" to "Onion",
        "pyaz" to "Onion",
        "garlic" to "Garlic",
        "lahsun" to "Garlic",
        "mushroom" to "Mushroom",
        "mushrooms" to "Mushroom"
    )

    private val ambiguousLegacyTokens: Set<String> = setOf(
        "seafood",
        "nuts",
        "spices",
        "masala",
        "dairy/lactose",
        "onion/garlic"
    )

    fun canonicalLabel(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return ""
        val lower = cleaned.lowercase(Locale.ROOT)
        return synonymMap[lower] ?: cleaned.split(" ").joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }
    }

    fun isAmbiguousLegacyLabel(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return lower in ambiguousLegacyTokens
    }

    fun parseAndNormalize(rawAllergies: String, rawExclusions: String): NormalizedRestrictions {
        val allergyRawItems = rawAllergies.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val exclusionRawItems = rawExclusions.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        val ambiguous = linkedSetOf<String>()
        val allergies = linkedSetOf<String>()
        val exclusions = linkedSetOf<String>()

        for (item in allergyRawItems) {
            if (isAmbiguousLegacyLabel(item)) {
                ambiguous.add(canonicalLabel(item))
            } else {
                allergies.add(canonicalLabel(item))
            }
        }

        val allergyLowerSet = allergies.map { it.lowercase(Locale.ROOT) }.toSet()
        for (item in exclusionRawItems) {
            val normalized = canonicalLabel(item)
            if (isAmbiguousLegacyLabel(item)) {
                ambiguous.add(normalized)
            } else if (normalized.lowercase(Locale.ROOT) !in allergyLowerSet) {
                exclusions.add(normalized)
            }
        }

        return NormalizedRestrictions(
            confirmedAllergies = allergies.toList(),
            voluntaryExclusions = exclusions.toList(),
            ambiguousItemsNeedingClassification = ambiguous.toList()
        )
    }

    fun normalizeAndDeduplicate(rawAllergies: String?, rawExclusions: String?): NormalizedRestrictions {
        return parseAndNormalize(rawAllergies.orEmpty(), rawExclusions.orEmpty())
    }

    /**
     * Adds an item to allergies or exclusions after canonicalizing and deduplicating.
     * Returns updated (allergiesCsv, exclusionsCsv) and whether it was already present.
     */
    fun addRestriction(
        item: String,
        asAllergy: Boolean,
        existingAllergiesCsv: String,
        existingExclusionsCsv: String
    ): Triple<String, String, Boolean> {
        val canonical = canonicalLabel(item)
        if (canonical.isEmpty()) return Triple(existingAllergiesCsv, existingExclusionsCsv, false)

        val currentAllergies = existingAllergiesCsv.split(",").map { canonicalLabel(it) }.filter { it.isNotEmpty() }.toMutableList()
        val currentExclusions = existingExclusionsCsv.split(",").map { canonicalLabel(it) }.filter { it.isNotEmpty() }.toMutableList()

        val alreadyExists = currentAllergies.any { it.equals(canonical, ignoreCase = true) } ||
            currentExclusions.any { it.equals(canonical, ignoreCase = true) }

        if (asAllergy) {
            currentExclusions.removeAll { it.equals(canonical, ignoreCase = true) }
            if (currentAllergies.none { it.equals(canonical, ignoreCase = true) }) {
                currentAllergies.add(canonical)
            }
        } else {
            // Do not silently demote a confirmed allergy unless user explicitly removes it first
            if (currentAllergies.none { it.equals(canonical, ignoreCase = true) } &&
                currentExclusions.none { it.equals(canonical, ignoreCase = true) }
            ) {
                currentExclusions.add(canonical)
            }
        }

        return Triple(
            currentAllergies.distinctBy { it.lowercase(Locale.ROOT) }.joinToString(","),
            currentExclusions.distinctBy { it.lowercase(Locale.ROOT) }.joinToString(","),
            alreadyExists
        )
    }

    /**
     * Expands a restriction into matching search tokens for deterministic ingredient checks.
     */
    fun matchTokensFor(restriction: String): Set<String> {
        val lower = canonicalLabel(restriction).lowercase(Locale.ROOT)
        return when (lower) {
            "peanuts" -> setOf("peanut", "peanuts", "groundnut", "groundnuts", "mungfali", "moongfali")
            "dairy" -> setOf("dairy", "milk", "paneer", "curd", "yogurt", "dahi", "ghee", "butter", "cream", "cheese", "chaas", "lassi", "khoya", "mawa")
            "gluten" -> setOf("gluten", "wheat", "atta", "maida", "roti", "chapati", "paratha", "naan", "suji", "semolina", "dalia", "barley", "sewai")
            "eggs" -> setOf("egg", "eggs", "anda", "omelette", "bhurji")
            "soy" -> setOf("soy", "soya", "tofu", "edamame", "soybean")
            "sesame" -> setOf("sesame", "til", "tahini")
            "mustard" -> setOf("mustard", "sarson", "rai")
            "tree nuts" -> setOf("almond", "badam", "cashew", "kaju", "walnut", "akhrot", "pistachio", "pista", "hazelnut", "pecan")
            "shellfish" -> setOf("shellfish", "shrimp", "prawn", "prawns", "crab", "lobster")
            "fish" -> setOf("fish", "machli", "salmon", "rohu", "hilsa", "pomfret", "tuna")
            "refined sugar" -> setOf("sugar", "gulab jamun", "jalebi", "halwa", "laddu", "barfi", "mithai", "sweet")
            "onion" -> setOf("onion", "pyaz", "shallot")
            "garlic" -> setOf("garlic", "lahsun")
            else -> setOf(lower)
        }
    }
}
