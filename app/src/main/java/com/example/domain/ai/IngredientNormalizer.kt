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

    /**
     * Normalizes ingredient string to a standardized name.
     */
    fun normalizeName(rawName: String): String {
        val clean = rawName.trim().lowercase(Locale.ROOT)
            .replace(Regex("""^\d+([/.]\d+)?\s*(cup|tsp|tbsp|g|gram|katori|piece|pinch|tablespoon|teaspoon)?s?\s*(of)?\s*"""), "")
            .trim()

        for ((key, value) in aliasMap) {
            if (clean == key || clean.contains(key) || key.contains(clean)) {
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
        val normalized = normalizeName(clean).lowercase(Locale.ROOT)

        // 1. Exact match on foodId
        PreloadedData.foods.firstOrNull { it.foodId.equals(rawName.trim(), ignoreCase = true) }?.let { return it }

        // 2. Exact match on food name or regionalNames
        PreloadedData.foods.firstOrNull {
            it.name.equals(normalized, ignoreCase = true) ||
            it.regionalNames.lowercase(Locale.ROOT).split(",").any { r -> r.trim() == clean || r.trim() == normalized }
        }?.let { return it }

        // 3. Substring match
        return PreloadedData.foods.firstOrNull {
            it.name.lowercase(Locale.ROOT).contains(normalized) ||
            normalized.contains(it.name.lowercase(Locale.ROOT)) ||
            it.regionalNames.lowercase(Locale.ROOT).contains(clean)
        }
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
