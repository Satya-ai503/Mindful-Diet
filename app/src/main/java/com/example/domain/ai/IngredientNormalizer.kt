package com.example.domain.ai

import com.example.data.local.PreloadedData
import com.example.data.local.entity.FoodEntity
import java.util.Locale

object IngredientNormalizer {

    private val aliasMap = mapOf(
        // Dairy & Animal
        "dahi" to "Curd (Whole Milk)",
        "curd" to "Curd (Whole Milk)",
        "yogurt" to "Curd (Whole Milk)",
        "paneer" to "Paneer (Cottage Cheese)",
        "cottage cheese" to "Paneer (Cottage Cheese)",
        "ghee" to "Ghee (Clarified Butter)",
        "clarified butter" to "Ghee (Clarified Butter)",
        "doodh" to "Full Cream Buffalo Milk",
        "milk" to "Full Cream Buffalo Milk",
        "makhan" to "Butter",
        "butter" to "Butter",
        "chaas" to "Buttermilk",
        "buttermilk" to "Buttermilk",

        // Grains & Flours
        "atta" to "Whole Wheat Flour (Atta)",
        "wheat flour" to "Whole Wheat Flour (Atta)",
        "chawal" to "Steamed Basmati Rice",
        "rice" to "Steamed Basmati Rice",
        "basmati rice" to "Steamed Basmati Rice",
        "poha" to "Flattened Rice (Poha)",
        "beaten rice" to "Flattened Rice (Poha)",
        "rava" to "Semolina (Sooji)",
        "sooji" to "Semolina (Sooji)",
        "semolina" to "Semolina (Sooji)",
        "besan" to "Chickpea Flour (Besan)",
        "gram flour" to "Chickpea Flour (Besan)",
        "oats" to "Rolled Oats",
        "bajra" to "Bajra Roti (Pearl Millet Flatbread)",
        "jowar" to "Sorghum (Jowar)",
        "ragi" to "Finger Millet (Ragi)",

        // Dals & Pulses
        "moong dal" to "Yellow Moong Dal (Tadka)",
        "yellow moong" to "Yellow Moong Dal (Tadka)",
        "toor dal" to "Toor Dal (Arhar)",
        "arhar dal" to "Toor Dal (Arhar)",
        "chana dal" to "Bengal Gram Dal (Chana)",
        "urad dal" to "Split Black Gram (Urad)",
        "masoor dal" to "Red Lentil (Masoor)",
        "rajma" to "Kidney Beans (Rajma)",
        "chole" to "Chickpeas (Chole/Kabuli Chana)",
        "chickpeas" to "Chickpeas (Chole/Kabuli Chana)",
        "kala chana" to "Brown Chickpeas (Kala Chana)",

        // Vegetables & Roots
        "aloo" to "Potato (Aloo)",
        "potato" to "Potato (Aloo)",
        "pyaaz" to "Onion",
        "onion" to "Onion",
        "tamatar" to "Tomato",
        "tomato" to "Tomato",
        "palak" to "Spinach (Palak)",
        "spinach" to "Spinach (Palak)",
        "methi" to "Fenugreek Leaves (Methi)",
        "fenugreek leaves" to "Fenugreek Leaves (Methi)",
        "bhindi" to "Okra (Bhindi)",
        "okra" to "Okra (Bhindi)",
        "ladyfinger" to "Okra (Bhindi)",
        "gobi" to "Cauliflower",
        "cauliflower" to "Cauliflower",
        "baingan" to "Eggplant (Baingan)",
        "brinjal" to "Eggplant (Baingan)",
        "matar" to "Green Peas",
        "green peas" to "Green Peas",
        "shimla mirch" to "Capsicum (Bell Pepper)",
        "capsicum" to "Capsicum (Bell Pepper)",
        "bell pepper" to "Capsicum (Bell Pepper)",
        "gajar" to "Carrot",
        "carrot" to "Carrot",
        "mooli" to "Radish",
        "radish" to "Radish",
        "adrak" to "Ginger",
        "ginger" to "Ginger",
        "lehsun" to "Garlic",
        "garlic" to "Garlic",

        // Spices & Condiments
        "haldi" to "Turmeric Powder",
        "turmeric" to "Turmeric Powder",
        "jeera" to "Cumin Seeds",
        "cumin" to "Cumin Seeds",
        "rai" to "Mustard Seeds",
        "mustard seeds" to "Mustard Seeds",
        "dhaniya" to "Coriander",
        "coriander" to "Coriander",
        "hing" to "Asafoetida (Hing)",
        "asafoetida" to "Asafoetida (Hing)",
        "mirchi" to "Green Chilli",
        "green chilli" to "Green Chilli",
        "red chilli" to "Red Chilli Powder",
        "garam masala" to "Garam Masala",
        "salt" to "Iodized Salt",
        "namak" to "Iodized Salt",
        "mustard oil" to "Mustard Oil",
        "sarson tel" to "Mustard Oil",
        "coconut oil" to "Coconut Oil",
        "groundnut oil" to "Groundnut Oil",
        "peanut oil" to "Groundnut Oil",
        "curry leaves" to "Curry Leaves (Kadi Patta)",
        "kadi patta" to "Curry Leaves (Kadi Patta)"
    )

    private val leadingQuantityRegex = Regex(
        """^\d+([/.]\d+)?\s*(cup|tsp|tbsp|g|gram|katori|piece|pinch|tablespoon|teaspoon)?s?\s*(of)?\s*"""
    )

    private val foodsById: Map<String, FoodEntity> by lazy {
        PreloadedData.foods.associateBy { it.foodId.lowercase(Locale.ROOT) }
    }

    private val foodsByExactName: Map<String, FoodEntity> by lazy {
        PreloadedData.foods.associateBy { it.name.lowercase(Locale.ROOT) }
    }

    private val foodsByRegionalAlias: Map<String, FoodEntity> by lazy {
        buildMap {
            for (food in PreloadedData.foods) {
                food.regionalNames.lowercase(Locale.ROOT).split(",").forEach { alias ->
                    val trimmed = alias.trim()
                    if (trimmed.isNotEmpty()) putIfAbsent(trimmed, food)
                }
            }
        }
    }

    /**
     * Normalizes ingredient string to a standardized name.
     */
    fun normalizeName(rawName: String): String {
        val clean = rawName.trim().lowercase(Locale.ROOT)
            .replace(leadingQuantityRegex, "")
            .trim()

        aliasMap[clean]?.let { return it }
        for ((key, value) in aliasMap) {
            if (clean.contains(key) || key.contains(clean)) {
                return value
            }
        }
        return rawName.trim().replaceFirstChar { it.uppercase() }
    }

    /**
     * Attempts to find a canonical FoodEntity in PreloadedData for strict ICMR nutritional calculation.
     */
    fun findCanonicalFood(rawName: String): FoodEntity? {
        val clean = rawName.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null
        val normalized = normalizeName(clean).lowercase(Locale.ROOT)

        // 1. O(1) exact match on foodId
        foodsById[clean]?.let { return it }

        // 2. O(1) exact match on canonical name or regional alias
        foodsByExactName[normalized]?.let { return it }
        foodsByRegionalAlias[clean]?.let { return it }
        foodsByRegionalAlias[normalized]?.let { return it }

        // 3. Fallback substring match
        return PreloadedData.foods.firstOrNull {
            val lowerName = it.name.lowercase(Locale.ROOT)
            lowerName.contains(normalized) ||
                normalized.contains(lowerName) ||
                it.regionalNames.lowercase(Locale.ROOT).contains(clean)
        }
    }

    private val meatOrSeafoodRegex = Regex(
        """\b(chicken|murgh|murg|mutton|lamb|goat|gosht|keema|kheema|fish|machli|machh|maach|rohu|hilsa|ilish|pomfret|salmon|tuna|mackerel|sardine|prawn|prawns|shrimp|jhinga|chingri|crab|lobster|seafood|beef|pork|bacon|ham|sausage|salami|pepperoni|turkey|duck|meat|non[- ]?veg|non[- ]?vegetarian|bone broth|chicken stock|fish sauce|oyster sauce|gelatin|lard)\b""",
        RegexOption.IGNORE_CASE
    )

    private val eggRegex = Regex(
        """\b(egg|eggs|anda|ande|muttai|omelette|omelet|mayonnaise|mayo)\b""",
        RegexOption.IGNORE_CASE
    )

    private val honeyRegex = Regex(
        """\b(honey|shehad|shahad)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Determines whether an ingredient or dish text contains meat, poultry, fish, or seafood.
     */
    fun isMeatOrSeafood(rawName: String): Boolean {
        return meatOrSeafoodRegex.containsMatchIn(rawName)
    }

    /**
     * Determines whether an ingredient or dish text contains egg (without false-matching eggplant).
     */
    fun isEgg(rawName: String): Boolean {
        return eggRegex.containsMatchIn(rawName)
    }

    /**
     * Determines whether an ingredient or dish text contains honey.
     */
    fun isHoney(rawName: String): Boolean {
        return honeyRegex.containsMatchIn(rawName)
    }

    /**
     * Determines whether an ingredient is a root vegetable (forbidden in Jain diet).
     */
    fun isRootVegetable(rawName: String): Boolean {
        val clean = rawName.lowercase(Locale.ROOT)
        val roots = listOf("aloo", "potato", "pyaaz", "onion", "lehsun", "garlic", "gajar", "carrot", "mooli", "radish", "beetroot", "turnip", "arbi", "colocasia", "yam", "suran", "ginger", "adrak")
        return roots.any { clean.contains(it) }
    }

    /**
     * Determines whether an ingredient contains dairy.
     */
    fun isDairy(rawName: String): Boolean {
        val clean = rawName.lowercase(Locale.ROOT)
        val dairy = listOf("ghee", "paneer", "dahi", "curd", "yogurt", "milk", "doodh", "butter", "makhan", "cream", "malai", "cheese", "chaas", "buttermilk", "khoya", "mawa")
        return dairy.any { clean.contains(it) }
    }

    /**
     * Determines whether an ingredient contains gluten.
     */
    fun isGluten(rawName: String): Boolean {
        val clean = rawName.lowercase(Locale.ROOT)
        val gluten = listOf("wheat", "atta", "maida", "sooji", "rava", "semolina", "roti", "paratha", "bread", "seviyan", "vermicelli")
        return gluten.any { clean.contains(it) }
    }
}
