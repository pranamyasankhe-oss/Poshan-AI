package com.example.data.repository

import com.example.data.db.*
import com.example.data.network.GeminiService
import com.example.data.network.MealAnalysisResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.*

class NutriRepository(private val appDao: AppDao) {

    fun getMealsForDate(date: String): Flow<List<MealLog>> = appDao.getMealsByDate(date)

    fun getWaterForDate(date: String): Flow<List<WaterLog>> = appDao.getWaterByDate(date)

    fun getActivityForDate(date: String): Flow<ActivityLog?> = appDao.getActivityByDate(date)

    val weightHistory: Flow<List<WeightLog>> = appDao.getWeightLogs()

    val userProfile: Flow<UserProfile?> = appDao.getUserProfile()

    suspend fun logMeal(meal: MealLog) = appDao.insertMeal(meal)

    suspend fun deleteMeal(id: Int) = appDao.deleteMealById(id)

    suspend fun logWater(water: WaterLog) = appDao.insertWater(water)

    suspend fun deleteWater(id: Int) = appDao.deleteWaterById(id)

    suspend fun saveActivity(activity: ActivityLog) = appDao.insertActivity(activity)

    suspend fun logWeight(weight: WeightLog) = appDao.insertWeight(weight)

    suspend fun saveUserProfile(profile: UserProfile) = appDao.insertUserProfile(profile)

    /**
     * AI scan food from text query/correction
     */
    suspend fun analyzeFoodItem(query: String): MealAnalysisResult {
        return GeminiService.analyzeMeal(query)
    }

    /**
     * AI scan food from plate photograph (Base64)
     */
    suspend fun analyzeFoodCamera(base64Image: String): MealAnalysisResult {
        return GeminiService.analyzeMealImage(base64Image)
    }

    /**
     * Predict future weight trends in 7, 30, and 90 days.
     * Uses actual average calories over the past logs vs target outputs to make an accurate scientific prediction.
     */
    fun calculateWeightForecast(
        currentWeightKg: Double,
        targetCal: Int,
        avgIntakeCal: Int
    ): WeightForecast {
        val dailyDeficit = targetCal - avgIntakeCal
        // 1 kg of fat ~= 7700 kcal
        val kgPerDay = dailyDeficit.toDouble() / 7700.0

        val weight7Days = currentWeightKg - (kgPerDay * 7)
        val weight30Days = currentWeightKg - (kgPerDay * 30)
        val weight90Days = currentWeightKg - (kgPerDay * 90)

        return WeightForecast(
            currentWeight = currentWeightKg,
            forecast7Days = Math.max(40.0, Math.round(weight7Days * 10.0) / 10.0),
            forecast30Days = Math.max(40.0, Math.round(weight30Days * 10.0) / 10.0),
            forecast90Days = Math.max(40.0, Math.round(weight90Days * 10.0) / 10.0),
            dailyKcalDeficitOrSurplus = dailyDeficit
        )
    }

    /**
     * Detect nutritional deficiencies based on actual meal logs for the given date.
     */
    fun detectDeficiencies(meals: List<MealLog>): List<DeficiencyItem> {
        var totalProtein = 0.0
        var totalFiber = 0.0
        var totalSodium = 0.0
        var avgHealthScore = 0.0

        if (meals.isNotEmpty()) {
            meals.forEach {
                totalProtein += it.protein
                totalFiber += it.fiber
                totalSodium += it.sodium
                avgHealthScore += it.healthScore
            }
            avgHealthScore /= meals.size
        }

        val deficiencies = mutableListOf<DeficiencyItem>()

        // Analyze protein
        if (meals.isNotEmpty() && totalProtein < 45.0) {
            deficiencies.add(
                DeficiencyItem(
                    nutrientName = "Protein",
                    currentValue = "${totalProtein.toInt()}g",
                    targetValue = "60g - 130g",
                    severity = "Moderate",
                    consequence = "Loss of muscle tissue density, slower recovery, hunger spikes.",
                    recommendations = listOf("Paneer (Greek Cottage Cheese)", "Lentils & Chickpeas", "Double-toned milk", "Whey Protein isolate", "Eggs/Lean meats")
                )
            )
        }

        // Analyze fiber
        if (meals.isNotEmpty() && totalFiber < 15.0) {
            deficiencies.add(
                DeficiencyItem(
                    nutrientName = "Dietary Fiber",
                    currentValue = "${totalFiber.round(1)}g",
                    targetValue = "25g - 30g",
                    severity = "High",
                    consequence = "Impaired gut motility, compromised gut microbiome, high glycemic spikes.",
                    recommendations = listOf("Chia seeds / Oats bowl", "Whole wheat roti", "Isabgol (Psyllium husk)", "Broccoli & Salad cucumbers")
                )
            )
        }

        // Analyze micro-nutrients: Calcium & Vitamin D (deduced from diet preference or variety)
        val hasDairy = meals.any { it.name.lowercase().contains("milk") || it.name.lowercase().contains("paneer") || it.name.lowercase().contains("curd") || it.name.lowercase().contains("yogurt") }
        if (meals.isNotEmpty() && !hasDairy) {
            deficiencies.add(
                DeficiencyItem(
                    nutrientName = "Calcium & Vitamin D3",
                    currentValue = "Low Variety",
                    targetValue = "1000mg / 600IU",
                    severity = "Mild",
                    consequence = "Compromised bone density, skeletal aches, or mood fluctuation.",
                    recommendations = listOf("Unsweetened curd / yogurt", "Ragi (Finger Millet) dosa", "Tofu / Fortified Soy milk", "10 minutes morning Sunlight exposure")
                )
            )
        }

        // Analyze potassium / iron
        val hasGreens = meals.any { it.name.lowercase().contains("spinach") || it.name.lowercase().contains("salad") || it.name.lowercase().contains("palak") || it.name.lowercase().contains("broccoli") }
        if (meals.isNotEmpty() && !hasGreens) {
            deficiencies.add(
                DeficiencyItem(
                    nutrientName = "Iron & Potassium",
                    currentValue = "Low intake",
                    targetValue = "18mg / 3500mg",
                    severity = "Mild",
                    consequence = "Sub-optimal hemoglobin, reduced cellular oxygenation, lethargy.",
                    recommendations = listOf("Spinach (Palak) dishes", "Bananas (1-2 daily)", "Pomegranate juice", "Roasted Beetroot", "Sattu mix drinks")
                )
            )
        }

        return deficiencies
    }

    /**
     * Compute scientifically accurate, personalized calorie & macronutrient targets.
     */
    fun calculatePersonalizedTargets(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: String,
        activityLevel: String,
        goal: String
    ): TargetNutrients {
        // Harris-Benedict BMR Formula
        val bmr = if (gender.lowercase() == "male") {
            66.47 + (13.75 * weightKg) + (5.0 * heightCm) - (6.75 * age)
        } else {
            655.1 + (9.56 * weightKg) + (1.85 * heightCm) - (4.68 * age)
        }

        val multiplier = when (activityLevel) {
            "Sedentary" -> 1.2
            "Lightly Active" -> 1.375
            "Moderately Active" -> 1.55
            "Very Active" -> 1.725
            else -> 1.375
        }

        val maintenanceCalories = bmr * multiplier

        val targetCalories = when (goal) {
            "Fat Loss" -> maintenanceCalories - 500
            "Muscle Gain" -> maintenanceCalories + 300
            "Maintenance" -> maintenanceCalories
            "High Protein" -> maintenanceCalories - 200
            else -> maintenanceCalories - 300
        }

        val roundedCalories = Math.max(1200, Math.round(targetCalories).toInt())

        // Macros calculation based on Goal
        val proteinPerKg = when (goal) {
            "Muscle Gain", "High Protein" -> 2.0
            "Fat Loss" -> 1.8
            else -> 1.5
        }
        val targetProtein = Math.round(weightKg * proteinPerKg).toInt()

        // Fat is approx 25% of total calorie intake. 1g fat = 9 kcal
        val targetFat = Math.round((roundedCalories * 0.25) / 9.0).toInt()

        // Carbs represents the remainder. 1g carb = 4 kcal
        val proteinKcal = targetProtein * 4
        val fatKcal = targetFat * 9
        val remainingKcal = Math.max(300, roundedCalories - proteinKcal - fatKcal)
        val targetCarbs = Math.round(remainingKcal / 4.0).toInt()

        return TargetNutrients(
            calories = roundedCalories,
            protein = targetProtein,
            carbs = targetCarbs,
            fat = targetFat,
            waterMl = if (weightKg > 80) 3000 else 2500
        )
    }

    /**
     * Prefill profile with standard metrics if database is blank.
     */
    suspend fun initializeDefaultDatabaseIfEmpty() {
        val today = SimpleDateFormat("yyyy-MM-DD", Locale.getDefault()).format(Date())
        // Log generic meal logs to show visual cues as baseline
        val existingProfile = userProfile.firstOrNull()
        if (existingProfile == null) {
            val defaultProfile = UserProfile(
                id = 0,
                name = "Pranamya",
                age = 26,
                gender = "Male",
                heightCm = 175.0,
                weightKg = 72.0,
                activityLevel = "Moderately Active",
                goal = "Fat Loss",
                dietPreference = "Indian Diet",
                xp = 180,
                level = 1,
                streak = 5,
                waterGoalMl = 2500,
                targetCalories = 2100,
                targetProteinGrams = 130,
                targetCarbsGrams = 225,
                targetFatGrams = 68
            )
            saveUserProfile(defaultProfile)

            // Feed beautiful baseline Indian meals for today so dashboard is colorful immediately!
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            logMeal(
                MealLog(
                    date = todayStr,
                    name = "Steamed Idli with Sambar",
                    mealType = "Breakfast",
                    calories = 240,
                    protein = 8.0,
                    carbs = 48.0,
                    fat = 1.5,
                    fiber = 3.6,
                    sodium = 380,
                    serving = "2 medium pieces",
                    healthScore = 92,
                    healthyExplanation = "Fermented and steamed, making it extremely easy on digestion and light on fats.",
                    suggestionsText = "Add a spoonful of roasted flaxseeds on the side."
                )
            )
            logMeal(
                MealLog(
                    date = todayStr,
                    name = "Whole Wheat Roti with Paneer Masala and Cucumber Salad",
                    mealType = "Lunch",
                    calories = 520,
                    protein = 24.0,
                    carbs = 62.0,
                    fat = 18.0,
                    fiber = 6.8,
                    sodium = 520,
                    serving = "2 roti + 1 cup paneer",
                    healthScore = 82,
                    healthyExplanation = "Rich source of proteins and complex whole-wheat carbs. Solves major fiber guidelines.",
                    suggestionsText = "Swap cream for low-fat yogurt to keep dietary fats light."
                )
            )
            logWater(WaterLog(date = todayStr, amountMl = 1250))
            saveActivity(ActivityLog(date = todayStr, steps = 6420, sleepMinutes = 440, exerciseMinutes = 35, activeCalories = 280))
            logWeight(WeightLog(date = todayStr, weightKg = 72.0, bodyFatPercent = 14.8, waistSizeCm = 81.0))
        }
    }

    private fun Double.round(decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return Math.round(this * multiplier) / multiplier
    }
}

data class WeightForecast(
    val currentWeight: Double,
    val forecast7Days: Double,
    val forecast30Days: Double,
    val forecast90Days: Double,
    val dailyKcalDeficitOrSurplus: Int
)

data class DeficiencyItem(
    val nutrientName: String,
    val currentValue: String,
    val targetValue: String,
    val severity: String, // Mild, Moderate, High
    val consequence: String,
    val recommendations: List<String>
)

data class TargetNutrients(
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val waterMl: Int
)
