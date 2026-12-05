package com.example.model

import kotlin.math.roundToInt

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Prefer not to say")
}

enum class FitnessGoal(val label: String, val shortLabel: String, val calorieDelta: Int) {
    FAT_LOSS("Fat Loss (Safe Deficit)", "Fat Loss", -350),
    MAINTENANCE("Maintain & Run Strong", "Maintain", 0),
    LEAN_MUSCLE("Lean Muscle Gain", "Lean Gain", 250),
    ENDURANCE_PERFORMANCE("Endurance Fueling", "Endurance", 150)
}

enum class DietPreference(val label: String, val shortLabel: String) {
    VEG("Vegetarian", "Veg"),
    EGGETARIAN("Eggetarian", "Egg + Veg"),
    NON_VEG("Non-Vegetarian", "Non-Veg")
}

enum class DietBudget(val label: String, val dailyRangeLabel: String) {
    BUDGET_FRIENDLY("Budget Friendly", "₹150–₹220 / day"),
    STANDARD("Balanced", "₹250–₹400 / day"),
    PREMIUM("Performance", "₹450+ / day")
}

enum class MealSlot(val label: String, val shortLabel: String, val timingHint: String, val sortOrder: Int) {
    BREAKFAST("Breakfast", "Breakfast", "7:30 – 9:00 AM", 0),
    PRE_WORKOUT("Pre-Workout", "Pre-Run", "45–60 min before run", 1),
    POST_WORKOUT("Post-Workout", "Post-Run", "Within 45 min after run", 2),
    LUNCH("Lunch", "Lunch", "1:00 – 2:30 PM", 3),
    DINNER("Dinner", "Dinner", "7:30 – 9:00 PM", 4),
    SNACK("Snack / Extra", "Snack", "Anytime", 5)
}

object CommonAllergens {
    val ALL = listOf("Dairy", "Peanuts", "Gluten", "Soy", "Eggs", "Tree Nuts", "Shellfish", "Sesame")
}

data class NutritionProfile(
    val ageYears: Int = 26,
    val sex: BiologicalSex = BiologicalSex.MALE,
    val fitnessGoal: FitnessGoal = FitnessGoal.MAINTENANCE,
    val dietPreference: DietPreference = DietPreference.VEG,
    val budget: DietBudget = DietBudget.BUDGET_FRIENDLY,
    val allergies: Set<String> = emptySet(),
    val dislikedFoods: String = "",
    val sleepGoalHours: Double = 7.5
)

data class DailyNutritionTargets(
    val bmrCalories: Int,
    val baseNonRunCalories: Int,
    val runActivityBonusCalories: Int,
    val goalAdjustmentCalories: Int,
    val totalTargetCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val todayRunDistanceKm: Double,
    val floorApplied: Boolean,
    val estimationLabel: String = "Mifflin-St Jeor + GPS Burn Estimate • Not medical advice"
)

data class IndianFoodItem(
    val id: String,
    val name: String,
    val hindiHint: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val defaultGrams: Int,
    val approxInrPerServing: Int,
    val dietPreference: DietPreference, // minimum diet required (VEG fits all, EGGETARIAN fits Egg+NonVeg, NON_VEG fits NonVeg)
    val isHighProtein: Boolean = false,
    val isBudgetFriendly: Boolean = true,
    val allergens: Set<String> = emptySet(),
    val servingNote: String = ""
) {
    fun caloriesFor(grams: Int): Int = ((caloriesPer100g * grams) / 100.0).roundToInt()
    fun proteinFor(grams: Int): Double = (proteinPer100g * grams) / 100.0
    fun carbsFor(grams: Int): Double = (carbsPer100g * grams) / 100.0
    fun fatFor(grams: Int): Double = (fatPer100g * grams) / 100.0

    fun isCompatibleWith(pref: DietPreference, userAllergies: Set<String>): Boolean {
        val dietOk = when (pref) {
            DietPreference.VEG -> dietPreference == DietPreference.VEG
            DietPreference.EGGETARIAN -> dietPreference == DietPreference.VEG || dietPreference == DietPreference.EGGETARIAN
            DietPreference.NON_VEG -> true
        }
        if (!dietOk) return false
        val loweredAllergies = userAllergies.map { it.trim().lowercase() }.toSet()
        return allergens.none { it.lowercase() in loweredAllergies }
    }
}

data class FoodLogEntry(
    val id: Long = 0L,
    val dateKey: String,
    val mealSlot: MealSlot,
    val foodName: String,
    val quantityGrams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class MealPlanItem(
    val id: Long = 0L,
    val mealSlot: MealSlot,
    val title: String,
    val itemsWithGrams: String,
    val totalGrams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val approxInrCost: Int,
    val notes: String = "",
    val isAiGenerated: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class SleepLogEntry(
    val dateKey: String,
    val durationHours: Double,
    val qualityRating: Int, // 1..5
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class WeightLogEntry(
    val id: Long = 0L,
    val dateKey: String,
    val weightKg: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class DailyNutritionDayPoint(
    val dateKey: String,
    val dayLabel: String,
    val caloriesConsumed: Int,
    val calorieTarget: Int,
    val proteinConsumed: Double,
    val proteinTarget: Int,
    val runDistanceKm: Double,
    val runCaloriesBurned: Int
)

data class WeeklyNutritionReport(
    val days: List<DailyNutritionDayPoint>,
    val avgDailyCalories: Int,
    val avgDailyProtein: Double,
    val proteinGoalDaysHit: Int,
    val totalRunCaloriesEarned: Int,
    val totalWeeklyRunKm: Double,
    val avgSleepHours: Double
)

object NutritionCalculator {

    /**
     * Computes safe, evidence-based daily nutrition targets using Mifflin-St Jeor BMR * 1.25
     * (sedentary/light daily non-running baseline) + exact tracked GPS running calories burned today.
     * Separating non-running NEAT from tracked GPS running burn guarantees zero double-counting.
     */
    fun calculateDailyTargets(
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile,
        todayRunDistanceKm: Double,
        todayRunCaloriesBurned: Double
    ): DailyNutritionTargets {
        val weightKg = userProfile.weightKg.coerceIn(35.0, 200.0)
        val heightCm = userProfile.heightCm.coerceIn(120.0, 225.0)
        val age = nutritionProfile.ageYears.coerceIn(16, 85)

        val sexOffset = when (nutritionProfile.sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER -> -78.0
        }

        val bmr = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + sexOffset
        // Non-running lifestyle baseline (excludes runs completely to prevent double counting)
        val baseNonRun = (bmr * 1.25).roundToInt()
        val runBonus = todayRunCaloriesBurned.roundToInt().coerceIn(0, 2500)
        val goalDelta = nutritionProfile.fitnessGoal.calorieDelta

        // Safe minimum daily intake floors — never recommend unsafe starvation targets
        val safeFloor = when (nutritionProfile.sex) {
            BiologicalSex.MALE -> 1500
            BiologicalSex.FEMALE -> 1250
            BiologicalSex.OTHER -> 1400
        }

        val rawTarget = baseNonRun + runBonus + goalDelta
        val safeTarget = rawTarget.coerceAtLeast(safeFloor)
        val floorApplied = rawTarget < safeFloor

        // Sports-nutrition macro distribution for runners
        val proteinPerKg = when (nutritionProfile.fitnessGoal) {
            FitnessGoal.FAT_LOSS -> 1.9
            FitnessGoal.LEAN_MUSCLE -> 1.85
            FitnessGoal.ENDURANCE_PERFORMANCE -> 1.65
            FitnessGoal.MAINTENANCE -> 1.6
        }
        val proteinGrams = (weightKg * proteinPerKg).roundToInt().coerceIn(55, 220)
        val proteinKcal = proteinGrams * 4

        val minFatGrams = (weightKg * 0.7).roundToInt().coerceAtLeast(38)
        val targetFatGrams = ((safeTarget * 0.25) / 9.0).roundToInt().coerceAtLeast(minFatGrams)
        val fatKcal = targetFatGrams * 9

        val remainingCarbKcal = (safeTarget - proteinKcal - fatKcal).coerceAtLeast(320)
        val carbsGrams = (remainingCarbKcal / 4.0).roundToInt()

        return DailyNutritionTargets(
            bmrCalories = bmr.roundToInt(),
            baseNonRunCalories = baseNonRun,
            runActivityBonusCalories = runBonus,
            goalAdjustmentCalories = goalDelta,
            totalTargetCalories = safeTarget,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = targetFatGrams,
            todayRunDistanceKm = todayRunDistanceKm,
            floorApplied = floorApplied
        )
    }

    /**
     * Deterministic offline Indian starter meal plan builder respecting veg/egg/non-veg,
     * allergies, budget tier, and scaled to daily calorie/protein targets.
     */
    fun buildOfflineStarterPlan(
        targets: DailyNutritionTargets,
        profile: NutritionProfile
    ): List<MealPlanItem> {
        val noDairy = profile.allergies.any { it.equals("Dairy", ignoreCase = true) }
        val noSoy = profile.allergies.any { it.equals("Soy", ignoreCase = true) }
        val noPeanuts = profile.allergies.any { it.equals("Peanuts", ignoreCase = true) }
        val noGluten = profile.allergies.any { it.equals("Gluten", ignoreCase = true) }
        val noEggs = profile.allergies.any { it.equals("Eggs", ignoreCase = true) }

        val canEatEgg = (profile.dietPreference == DietPreference.EGGETARIAN || profile.dietPreference == DietPreference.NON_VEG) && !noEggs
        val canEatMeat = profile.dietPreference == DietPreference.NON_VEG
        val scale = (targets.totalTargetCalories / 2100.0).coerceIn(0.78, 1.35)

        fun scaled(v: Int): Int = (v * scale).roundToInt()
        fun scaledD(v: Double): Double = ((v * scale) * 10.0).roundToInt() / 10.0

        val breakfast = when {
            canEatEgg -> MealPlanItem(
                mealSlot = MealSlot.BREAKFAST,
                title = "Masala Omelette & Oats Poha Bowl",
                itemsWithGrams = if (noGluten) "3 Whole Eggs (150g), 2 Egg Whites (66g), Poha (60g), Onion-Tomato (50g)"
                else "3 Whole Eggs (150g), 2 Egg Whites (66g), Rolled Oats (50g), 1 Banana (100g)",
                totalGrams = 366,
                calories = scaled(495),
                proteinGrams = scaledD(32.5),
                carbsGrams = scaledD(49.0),
                fatGrams = scaledD(17.5),
                approxInrCost = 42,
                notes = "Offline starter • High-leucine morning protein + steady oats carbs",
                isAiGenerated = false
            )
            !noDairy -> MealPlanItem(
                mealSlot = MealSlot.BREAKFAST,
                title = "Paneer Besan Chilla & Curd",
                itemsWithGrams = "Besan / Chickpea Flour (70g), Low-Fat Paneer (100g), Homemade Dahi (150g), Spinach & Spices (40g)",
                totalGrams = 360,
                calories = scaled(510),
                proteinGrams = scaledD(34.0),
                carbsGrams = scaledD(48.0),
                fatGrams = scaledD(18.0),
                approxInrCost = 52,
                notes = "Offline starter • Gluten-free Indian protein breakfast",
                isAiGenerated = false
            )
            else -> MealPlanItem(
                mealSlot = MealSlot.BREAKFAST,
                title = "Sprouted Moong & Besan Chilla",
                itemsWithGrams = "Besan (80g), Sprouted Green Moong (100g), Poha (50g), Mint Chutney (20g)",
                totalGrams = 250,
                calories = scaled(480),
                proteinGrams = scaledD(25.5),
                carbsGrams = scaledD(76.0),
                fatGrams = scaledD(7.0),
                approxInrCost = 34,
                notes = "Offline starter • Dairy-free plant protein breakfast",
                isAiGenerated = false
            )
        }

        val preWorkout = MealPlanItem(
            mealSlot = MealSlot.PRE_WORKOUT,
            title = if (noPeanuts) "Banana & Roasted Chana Fuel" else "Banana, Dates & Peanut Fuel",
            itemsWithGrams = if (noPeanuts) "1 Large Banana (120g), Roasted Chana (35g), Black Coffee / Water (250ml)"
            else "1 Large Banana (120g), Roasted Peanuts (20g), 2 Dates (16g), Water (250ml)",
            totalGrams = 155,
            calories = scaled(240),
            proteinGrams = scaledD(7.5),
            carbsGrams = scaledD(42.0),
            fatGrams = scaledD(5.5),
            approxInrCost = 18,
            notes = "Offline starter • Quick digestible carbs 45 min before running",
            isAiGenerated = false
        )

        val postWorkout = when {
            !noSoy && profile.budget == DietBudget.BUDGET_FRIENDLY -> MealPlanItem(
                mealSlot = MealSlot.POST_WORKOUT,
                title = "Spiced Soya Chunks & Sattu Cooler",
                itemsWithGrams = "Boiled Soya Chunks dry weight (50g), Chana Sattu (40g), Lemon & Black Salt in 350ml Water",
                totalGrams = 90,
                calories = scaled(330),
                proteinGrams = scaledD(34.5),
                carbsGrams = scaledD(42.0),
                fatGrams = scaledD(2.5),
                approxInrCost = 24,
                notes = "Offline starter • Ultra-affordable 34g recovery protein + electrolytes",
                isAiGenerated = false
            )
            canEatEgg -> MealPlanItem(
                mealSlot = MealSlot.POST_WORKOUT,
                title = "Boiled Egg Whites & Sattu Recovery Drink",
                itemsWithGrams = "5 Boiled Egg Whites (165g), 1 Whole Egg (50g), Chana Sattu (40g) in 350ml Water",
                totalGrams = 255,
                calories = scaled(315),
                proteinGrams = scaledD(33.0),
                carbsGrams = scaledD(26.0),
                fatGrams = scaledD(7.5),
                approxInrCost = 44,
                notes = "Offline starter • Rapid amino acids for muscle repair",
                isAiGenerated = false
            )
            else -> MealPlanItem(
                mealSlot = MealSlot.POST_WORKOUT,
                title = "Sattu & Roasted Chana Protein Shake",
                itemsWithGrams = "Chana Sattu (60g), Roasted Chana (40g), 1 Banana (100g), Lemon & Pinch of Salt",
                totalGrams = 200,
                calories = scaled(410),
                proteinGrams = scaledD(22.0),
                carbsGrams = scaledD(68.0),
                fatGrams = scaledD(5.5),
                approxInrCost = 28,
                notes = "Offline starter • Clean plant glycogen + protein replenishment",
                isAiGenerated = false
            )
        }

        val carbBase = if (noGluten) "Steamed Rice (200g cooked)" else "2 Whole Wheat Rotis (80g) + Steamed Rice (120g cooked)"
        val lunch = when {
            canEatMeat -> MealPlanItem(
                mealSlot = MealSlot.LUNCH,
                title = "Home-Style Chicken Curry, Rice & Salad",
                itemsWithGrams = "Chicken Breast raw weight (150g), $carbBase, Yellow Moong Dal (100g cooked), Cucumber-Tomato Salad (100g)",
                totalGrams = 550,
                calories = scaled(610),
                proteinGrams = scaledD(48.0),
                carbsGrams = scaledD(72.0),
                fatGrams = scaledD(12.0),
                approxInrCost = 78,
                notes = "Offline starter • Complete Indian athlete lunch thali",
                isAiGenerated = false
            )
            !noDairy -> MealPlanItem(
                mealSlot = MealSlot.LUNCH,
                title = "Rajma / Dal, Curd & Roti-Rice Thali",
                itemsWithGrams = "Rajma dry weight (60g), $carbBase, Homemade Curd (150g), Cucumber-Carrot Salad (100g)",
                totalGrams = 510,
                calories = scaled(585),
                proteinGrams = scaledD(25.0),
                carbsGrams = scaledD(94.0),
                fatGrams = scaledD(11.0),
                approxInrCost = 45,
                notes = "Offline starter • Complete amino profile from dal + grains + dahi",
                isAiGenerated = false
            )
            else -> MealPlanItem(
                mealSlot = MealSlot.LUNCH,
                title = "Moong Dal, Rajma & Rice Power Bowl",
                itemsWithGrams = "Rajma dry weight (65g), Yellow Moong Dal dry weight (40g), $carbBase, Green Salad (100g)",
                totalGrams = 405,
                calories = scaled(575),
                proteinGrams = scaledD(26.0),
                carbsGrams = scaledD(102.0),
                fatGrams = scaledD(6.5),
                approxInrCost = 40,
                notes = "Offline starter • High-fiber, dairy-free Indian runner lunch",
                isAiGenerated = false
            )
        }

        val dinner = when {
            canEatMeat -> MealPlanItem(
                mealSlot = MealSlot.DINNER,
                title = "Grilled Tandoori Chicken & Stir-Fry Veggies",
                itemsWithGrams = "Chicken Breast raw weight (140g), ${if (noGluten) "Boiled Sweet Potato (150g)" else "2 Phulka Rotis (70g)"}, Mixed Sabzi (150g)",
                totalGrams = 360,
                calories = scaled(440),
                proteinGrams = scaledD(40.0),
                carbsGrams = scaledD(42.0),
                fatGrams = scaledD(11.0),
                approxInrCost = 68,
                notes = "Offline starter • Light, high-protein dinner for overnight recovery",
                isAiGenerated = false
            )
            !noDairy -> MealPlanItem(
                mealSlot = MealSlot.DINNER,
                title = "Low-Fat Paneer Bhurji & Moong Dal",
                itemsWithGrams = "Low-Fat Paneer (120g), Yellow Moong Dal dry weight (40g), ${if (noGluten) "Steamed Rice (120g cooked)" else "2 Phulka Rotis (70g)"}, Salad (100g)",
                totalGrams = 330,
                calories = scaled(475),
                proteinGrams = scaledD(32.5),
                carbsGrams = scaledD(48.0),
                fatGrams = scaledD(16.0),
                approxInrCost = 58,
                notes = "Offline starter • Slow-digesting casein protein aids sleep recovery",
                isAiGenerated = false
            )
            !noSoy -> MealPlanItem(
                mealSlot = MealSlot.DINNER,
                title = "Tofu / Soya Matar Sabzi & Moong Dal",
                itemsWithGrams = "Firm Tofu (150g), Yellow Moong Dal dry weight (40g), ${if (noGluten) "Steamed Rice (120g cooked)" else "2 Phulka Rotis (70g)"}, Salad (100g)",
                totalGrams = 360,
                calories = scaled(455),
                proteinGrams = scaledD(29.0),
                carbsGrams = scaledD(52.0),
                fatGrams = scaledD(13.5),
                approxInrCost = 46,
                notes = "Offline starter • High-protein plant dinner",
                isAiGenerated = false
            )
            else -> MealPlanItem(
                mealSlot = MealSlot.DINNER,
                title = "Dal Khichdi & Sprouted Chana Bowl",
                itemsWithGrams = "Moong Dal dry (60g), Rice dry (50g), Boiled Kala Chana (100g), Stir-Fried Vegetables (150g)",
                totalGrams = 360,
                calories = scaled(485),
                proteinGrams = scaledD(24.5),
                carbsGrams = scaledD(86.0),
                fatGrams = scaledD(5.0),
                approxInrCost = 36,
                notes = "Offline starter • Gentle gut-friendly dinner for runners",
                isAiGenerated = false
            )
        }

        return listOf(breakfast, preWorkout, postWorkout, lunch, dinner)
    }
}

/**
 * Reliable IFCT 2017 (Indian Food Composition Tables) & USDA grounded Indian food reference database.
 * Values represent standard edible raw/dry or explicitly labeled cooked portions per 100g.
 */
object IndianFoodCatalog {

    val ALL_FOODS: List<IndianFoodItem> = listOf(
        // Affordable High-Protein Stars
        IndianFoodItem(
            id = "soya_chunks",
            name = "Soya Chunks (Dry)",
            hindiHint = "Nutrela / Soyabean Badi",
            caloriesPer100g = 345.0,
            proteinPer100g = 52.0,
            carbsPer100g = 33.0,
            fatPer100g = 0.5,
            defaultGrams = 50,
            approxInrPerServing = 12,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Soy"),
            servingNote = "50g dry yields ~150g boiled"
        ),
        IndianFoodItem(
            id = "roasted_chana",
            name = "Roasted Chana (Bhuna Chana)",
            hindiHint = "Split roasted Bengal gram",
            caloriesPer100g = 369.0,
            proteinPer100g = 19.5,
            carbsPer100g = 58.0,
            fatPer100g = 5.5,
            defaultGrams = 60,
            approxInrPerServing = 14,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            servingNote = "Ready-to-eat pocket protein"
        ),
        IndianFoodItem(
            id = "chana_sattu",
            name = "Chana Sattu Powder",
            hindiHint = "Roasted gram flour drink",
            caloriesPer100g = 380.0,
            proteinPer100g = 21.0,
            carbsPer100g = 62.0,
            fatPer100g = 5.0,
            defaultGrams = 50,
            approxInrPerServing = 13,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            servingNote = "Mix in 350ml water + lemon"
        ),
        IndianFoodItem(
            id = "low_fat_paneer",
            name = "Low-Fat Paneer (Cottage Cheese)",
            hindiHint = "Malai-free toned milk paneer",
            caloriesPer100g = 185.0,
            proteinPer100g = 20.5,
            carbsPer100g = 4.0,
            fatPer100g = 9.5,
            defaultGrams = 100,
            approxInrPerServing = 42,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Dairy"),
            servingNote = "100g fresh cubes"
        ),
        IndianFoodItem(
            id = "regular_paneer",
            name = "Regular Paneer",
            hindiHint = "Full-cream Indian cottage cheese",
            caloriesPer100g = 265.0,
            proteinPer100g = 18.3,
            carbsPer100g = 3.6,
            fatPer100g = 20.8,
            defaultGrams = 100,
            approxInrPerServing = 38,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Dairy")
        ),
        IndianFoodItem(
            id = "firm_tofu",
            name = "Firm Tofu (Soya Paneer)",
            hindiHint = "Dairy-free protein block",
            caloriesPer100g = 144.0,
            proteinPer100g = 15.8,
            carbsPer100g = 3.5,
            fatPer100g = 8.0,
            defaultGrams = 120,
            approxInrPerServing = 35,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Soy")
        ),
        IndianFoodItem(
            id = "moong_dal_dry",
            name = "Yellow Moong Dal (Raw/Dry)",
            hindiHint = "Easy-digest split lentils",
            caloriesPer100g = 348.0,
            proteinPer100g = 24.0,
            carbsPer100g = 59.0,
            fatPer100g = 1.3,
            defaultGrams = 60,
            approxInrPerServing = 11,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            servingNote = "60g dry = 1 generous katori cooked"
        ),
        IndianFoodItem(
            id = "sprouted_moong",
            name = "Sprouted Green Moong",
            hindiHint = "Ankurit Moong",
            caloriesPer100g = 115.0,
            proteinPer100g = 8.4,
            carbsPer100g = 19.5,
            fatPer100g = 0.5,
            defaultGrams = 120,
            approxInrPerServing = 10,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "rajma_dry",
            name = "Rajma / Kidney Beans (Dry)",
            hindiHint = "Red kidney beans",
            caloriesPer100g = 337.0,
            proteinPer100g = 22.9,
            carbsPer100g = 60.6,
            fatPer100g = 1.3,
            defaultGrams = 60,
            approxInrPerServing = 12,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "kala_chana_dry",
            name = "Kala Chana (Dry)",
            hindiHint = "Black chickpeas",
            caloriesPer100g = 360.0,
            proteinPer100g = 20.5,
            carbsPer100g = 60.0,
            fatPer100g = 5.3,
            defaultGrams = 60,
            approxInrPerServing = 10,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "besan",
            name = "Besan (Chickpea Flour)",
            hindiHint = "For high-protein chilla",
            caloriesPer100g = 387.0,
            proteinPer100g = 22.4,
            carbsPer100g = 57.8,
            fatPer100g = 6.7,
            defaultGrams = 70,
            approxInrPerServing = 10,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "peanuts_roasted",
            name = "Roasted Peanuts (Moongfali)",
            hindiHint = "Healthy fats + protein",
            caloriesPer100g = 585.0,
            proteinPer100g = 25.8,
            carbsPer100g = 16.1,
            fatPer100g = 49.2,
            defaultGrams = 30,
            approxInrPerServing = 8,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Peanuts")
        ),
        IndianFoodItem(
            id = "dahi_curd",
            name = "Homemade Dahi / Toned Curd",
            hindiHint = "Probiotic gut recovery",
            caloriesPer100g = 62.0,
            proteinPer100g = 3.5,
            carbsPer100g = 4.7,
            fatPer100g = 3.1,
            defaultGrams = 200,
            approxInrPerServing = 16,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true,
            allergens = setOf("Dairy")
        ),
        IndianFoodItem(
            id = "greek_dahi",
            name = "Hung Curd / High-Protein Dahi",
            hindiHint = "Strained thick curd",
            caloriesPer100g = 97.0,
            proteinPer100g = 9.0,
            carbsPer100g = 4.0,
            fatPer100g = 5.0,
            defaultGrams = 150,
            approxInrPerServing = 35,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Dairy")
        ),
        IndianFoodItem(
            id = "skimmed_milk",
            name = "Double-Toned Milk",
            hindiHint = "Low-fat daily milk",
            caloriesPer100g = 46.0,
            proteinPer100g = 3.3,
            carbsPer100g = 4.8,
            fatPer100g = 1.5,
            defaultGrams = 250,
            approxInrPerServing = 15,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true,
            allergens = setOf("Dairy")
        ),
        IndianFoodItem(
            id = "whey_protein",
            name = "Whey Protein Concentrate",
            hindiHint = "1 scoop = 30g",
            caloriesPer100g = 390.0,
            proteinPer100g = 78.0,
            carbsPer100g = 8.0,
            fatPer100g = 5.0,
            defaultGrams = 30,
            approxInrPerServing = 65,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = false,
            allergens = setOf("Dairy")
        ),
        // Eggetarian & Non-Veg Protein Powerhouses
        IndianFoodItem(
            id = "whole_egg",
            name = "Boiled Whole Eggs",
            hindiHint = "1 large egg ≈ 50g",
            caloriesPer100g = 155.0,
            proteinPer100g = 12.6,
            carbsPer100g = 1.1,
            fatPer100g = 10.6,
            defaultGrams = 150,
            approxInrPerServing = 21,
            dietPreference = DietPreference.EGGETARIAN,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Eggs"),
            servingNote = "150g = 3 whole eggs"
        ),
        IndianFoodItem(
            id = "egg_whites",
            name = "Boiled Egg Whites",
            hindiHint = "Pure lean protein (1 white ≈ 33g)",
            caloriesPer100g = 52.0,
            proteinPer100g = 10.9,
            carbsPer100g = 0.7,
            fatPer100g = 0.2,
            defaultGrams = 165,
            approxInrPerServing = 35,
            dietPreference = DietPreference.EGGETARIAN,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Eggs"),
            servingNote = "165g = 5 egg whites"
        ),
        IndianFoodItem(
            id = "chicken_breast",
            name = "Chicken Breast (Raw Weight)",
            hindiHint = "Skinless boneless",
            caloriesPer100g = 120.0,
            proteinPer100g = 22.5,
            carbsPer100g = 0.0,
            fatPer100g = 2.6,
            defaultGrams = 150,
            approxInrPerServing = 55,
            dietPreference = DietPreference.NON_VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            servingNote = "150g raw ≈ 34g lean protein"
        ),
        IndianFoodItem(
            id = "rohu_fish",
            name = "Rohu / Indian River Fish (Raw)",
            hindiHint = "Omega-3 + lean protein",
            caloriesPer100g = 105.0,
            proteinPer100g = 19.5,
            carbsPer100g = 0.0,
            fatPer100g = 2.8,
            defaultGrams = 150,
            approxInrPerServing = 52,
            dietPreference = DietPreference.NON_VEG,
            isHighProtein = true,
            isBudgetFriendly = true
        ),
        // Core Indian Runner Carbs & Everyday Staples
        IndianFoodItem(
            id = "wheat_roti",
            name = "Whole Wheat Roti / Phulka",
            hindiHint = "1 medium roti ≈ 35g",
            caloriesPer100g = 264.0,
            proteinPer100g = 9.0,
            carbsPer100g = 55.0,
            fatPer100g = 1.4,
            defaultGrams = 70,
            approxInrPerServing = 8,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true,
            allergens = setOf("Gluten"),
            servingNote = "70g = 2 medium phulkas"
        ),
        IndianFoodItem(
            id = "steamed_rice",
            name = "Steamed White Rice (Cooked)",
            hindiHint = "Clean glycogen fuel",
            caloriesPer100g = 130.0,
            proteinPer100g = 2.7,
            carbsPer100g = 28.2,
            fatPer100g = 0.3,
            defaultGrams = 180,
            approxInrPerServing = 10,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "rolled_oats",
            name = "Rolled Oats (Dry)",
            hindiHint = "Sustained endurance energy",
            caloriesPer100g = 389.0,
            proteinPer100g = 13.5,
            carbsPer100g = 66.3,
            fatPer100g = 6.9,
            defaultGrams = 60,
            approxInrPerServing = 14,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "poha_cooked",
            name = "Vegetable Poha (Cooked)",
            hindiHint = "Light pre/post run carbs",
            caloriesPer100g = 130.0,
            proteinPer100g = 2.8,
            carbsPer100g = 25.5,
            fatPer100g = 2.2,
            defaultGrams = 200,
            approxInrPerServing = 18,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "idli_plain",
            name = "Steamed Idli (Plain)",
            hindiHint = "1 medium idli ≈ 45g",
            caloriesPer100g = 146.0,
            proteinPer100g = 4.4,
            carbsPer100g = 30.2,
            fatPer100g = 0.4,
            defaultGrams = 135,
            approxInrPerServing = 22,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true,
            servingNote = "135g = 3 idlis"
        ),
        IndianFoodItem(
            id = "dal_tadka_cooked",
            name = "Cooked Toor / Moong Dal",
            hindiHint = "1 katori ≈ 150g",
            caloriesPer100g = 116.0,
            proteinPer100g = 6.8,
            carbsPer100g = 18.0,
            fatPer100g = 2.0,
            defaultGrams = 180,
            approxInrPerServing = 18,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "banana",
            name = "Ripe Banana (Kela)",
            hindiHint = "1 large banana ≈ 115g",
            caloriesPer100g = 89.0,
            proteinPer100g = 1.1,
            carbsPer100g = 22.8,
            fatPer100g = 0.3,
            defaultGrams = 115,
            approxInrPerServing = 8,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "sweet_potato",
            name = "Boiled Sweet Potato (Shakarkandi)",
            hindiHint = "Complex runner carbs",
            caloriesPer100g = 86.0,
            proteinPer100g = 1.6,
            carbsPer100g = 20.1,
            fatPer100g = 0.1,
            defaultGrams = 150,
            approxInrPerServing = 15,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "almonds",
            name = "Soaked Almonds (Badam)",
            hindiHint = "10 almonds ≈ 14g",
            caloriesPer100g = 579.0,
            proteinPer100g = 21.2,
            carbsPer100g = 21.6,
            fatPer100g = 49.9,
            defaultGrams = 20,
            approxInrPerServing = 22,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = false,
            allergens = setOf("Tree Nuts")
        ),
        IndianFoodItem(
            id = "peanut_butter",
            name = "Unsweetened Peanut Butter",
            hindiHint = "1 tbsp ≈ 16g",
            caloriesPer100g = 588.0,
            proteinPer100g = 25.0,
            carbsPer100g = 20.0,
            fatPer100g = 50.0,
            defaultGrams = 32,
            approxInrPerServing = 16,
            dietPreference = DietPreference.VEG,
            isHighProtein = true,
            isBudgetFriendly = true,
            allergens = setOf("Peanuts")
        ),
        IndianFoodItem(
            id = "mixed_veg_sabzi",
            name = "Home-Style Mixed Veg Sabzi",
            hindiHint = "Low-oil seasonal sabzi",
            caloriesPer100g = 85.0,
            proteinPer100g = 2.6,
            carbsPer100g = 10.5,
            fatPer100g = 3.5,
            defaultGrams = 150,
            approxInrPerServing = 20,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true
        ),
        IndianFoodItem(
            id = "dalia_cooked",
            name = "Broken Wheat Dalia (Cooked)",
            hindiHint = "High-fiber porridge",
            caloriesPer100g = 112.0,
            proteinPer100g = 3.8,
            carbsPer100g = 22.4,
            fatPer100g = 0.8,
            defaultGrams = 200,
            approxInrPerServing = 12,
            dietPreference = DietPreference.VEG,
            isHighProtein = false,
            isBudgetFriendly = true,
            allergens = setOf("Gluten")
        )
    )

    fun affordableHighProteinFor(
        pref: DietPreference,
        allergies: Set<String>
    ): List<IndianFoodItem> = ALL_FOODS
        .filter { it.isHighProtein && it.isBudgetFriendly && it.isCompatibleWith(pref, allergies) }
        .sortedByDescending { it.proteinFor(it.defaultGrams) }
}
