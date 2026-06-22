package com.example.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "meal_logs")
data class MealLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // YYYY-MM-DD
    val name: String,
    val mealType: String, // Breakfast, Lunch, Dinner, Snack
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double = 0.0,
    val sugar: Double = 0.0,
    val sodium: Int = 0,
    val serving: String = "1 serving",
    val healthScore: Int = 70,
    val imageUri: String? = null,
    val warningsText: String = "", // Comma-separated warnings
    val healthyExplanation: String = "",
    val suggestionsText: String = ""
) {
    fun getWarningsList(): List<String> {
        if (warningsText.trim().isEmpty()) return emptyList()
        return warningsText.split(",").map { it.trim() }
    }
}

@Entity(tableName = "water_logs")
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val amountMl: Int
)

@Entity(tableName = "activity_logs")
data class ActivityLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val steps: Int = 0,
    val sleepMinutes: Int = 0,
    val exerciseMinutes: Int = 0,
    val activeCalories: Int = 0
)

@Entity(tableName = "weight_logs")
data class WeightLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val weightKg: Double,
    val bodyFatPercent: Double = 15.0,
    val waistSizeCm: Double = 80.0
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 0, // Always 0 for single row
    val name: String = "Pranamya",
    val age: Int = 26,
    val gender: String = "Male",
    val heightCm: Double = 175.0,
    val weightKg: Double = 72.0,
    val activityLevel: String = "Moderately Active", // Sedentary, Lightly Active, Moderately Active, Very Active
    val goal: String = "Fat Loss", // Fat Loss, Muscle Gain, Maintenance, High Protein
    val dietPreference: String = "Indian Diet", // Indian Diet, Vegetarian, Vegan, Keto, Paleo, High Protein
    val xp: Int = 120,
    val level: Int = 1,
    val streak: Int = 5,
    val waterGoalMl: Int = 2500,
    val targetCalories: Int = 2200,
    val targetProteinGrams: Int = 130,
    val targetCarbsGrams: Int = 240,
    val targetFatGrams: Int = 70
)

@Dao
interface AppDao {
    // Meal logs
    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY id DESC")
    fun getMealsByDate(date: String): Flow<List<MealLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealLog)

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun deleteMealById(id: Int)

    // Water logs
    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY id DESC")
    fun getWaterByDate(date: String): Flow<List<WaterLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(water: WaterLog)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterById(id: Int)

    // Activity logs
    @Query("SELECT * FROM activity_logs WHERE date = :date LIMIT 1")
    fun getActivityByDate(date: String): Flow<ActivityLog?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityLog)

    // Weight logs
    @Query("SELECT * FROM weight_logs ORDER BY date DESC")
    fun getWeightLogs(): Flow<List<WeightLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeight(weight: WeightLog)

    // User Profile
    @Query("SELECT * FROM user_profile WHERE id = 0 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)
}

@Database(
    entities = [MealLog::class, WaterLog::class, ActivityLog::class, WeightLog::class, UserProfile::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nutriai_pro_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
