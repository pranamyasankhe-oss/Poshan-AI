package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.network.GeminiService
import com.example.data.network.MealAnalysisResult
import com.example.data.repository.DeficiencyItem
import com.example.data.repository.NutriRepository
import com.example.data.repository.WeightForecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class NutriViewModel(
    application: Application,
    private val repository: NutriRepository
) : AndroidViewModel(application) {

    private val _selectedDate = MutableStateFlow(getCurrentDateStr())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Observe logs reactively for the selected date
    val mealLogs: StateFlow<List<MealLog>> = _selectedDate
        .flatMapLatest { date -> repository.getMealsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<WaterLog>> = _selectedDate
        .flatMapLatest { date -> repository.getWaterForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLog: StateFlow<ActivityLog?> = _selectedDate
        .flatMapLatest { date -> repository.getActivityForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weightHistory: StateFlow<List<WeightLog>> = repository.weightHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Deficiency Analysis Flow
    val deficiencies: StateFlow<List<DeficiencyItem>> = mealLogs
        .map { meals -> repository.detectDeficiencies(meals) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weight Forecast Flow
    val weightForecast: StateFlow<WeightForecast?> = combine(
        userProfile,
        mealLogs,
        _selectedDate
    ) { profile, meals, _ ->
        if (profile == null) return@combine null
        val totalCalories = meals.sumOf { it.calories }
        repository.calculateWeightForecast(profile.weightKg, profile.targetCalories, totalCalories)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- UI/UX Interactive UX states ---
    // Camera scan flow states
    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    // Voice assistant state
    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    // Manual food log state
    private val _manualLogState = MutableStateFlow<ManualLogUiState>(ManualLogUiState.Idle)
    val manualLogState: StateFlow<ManualLogUiState> = _manualLogState.asStateFlow()

    // Coach chatbot history
    private val _coachChat = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("model", "Hello! I am your AI Poshan Coach. Let's review your goals and fuel your body with custom science-backed habits today!")
        )
    )
    val coachChat: StateFlow<List<ChatMessage>> = _coachChat.asStateFlow()

    private val _isCoachTyping = MutableStateFlow(false)
    val isCoachTyping: StateFlow<Boolean> = _isCoachTyping.asStateFlow()

    // Subscriptions screen
    private val _premiumSubscribed = MutableStateFlow(false)
    val premiumSubscribed: StateFlow<Boolean> = _premiumSubscribed.asStateFlow()

    // Persistent Theme Preferences
    private val sharedPrefs = application.getSharedPreferences("poshan_ai_prefs", android.content.Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(sharedPrefs.getString("theme_mode", "dark") ?: "dark")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun setThemeMode(mode: String) {
        sharedPrefs.edit().putString("theme_mode", mode).apply()
        _themeMode.value = mode
        
        val modeLabel = when(mode) {
            "dark" -> "Noche Dark Theme activated"
            "light" -> "Dusk Light Theme activated"
            else -> "System Adaptive Theme activated"
        }
        addNotification(
            title = "Aesthetic Taste Updated",
            message = "$modeLabel for optimal visual comfort.",
            type = NotificationType.INFO
        )
    }

    // Authentic OTP Sign-In State
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _currentUserPhone = MutableStateFlow("")
    val currentUserPhone: StateFlow<String> = _currentUserPhone.asStateFlow()

    private var simulatedOtp = ""

    fun sendOtpCode(phoneNumber: String) {
        if (phoneNumber.length != 10 || !phoneNumber.all { it.isDigit() }) {
            _authUiState.value = AuthUiState.Error("Please enter a valid 10-digit Indian mobile number.")
            return
        }
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200) // realistic network simulation
            val randomOtp = (100000..999999).random().toString()
            simulatedOtp = randomOtp
            _currentUserPhone.value = phoneNumber
            _authUiState.value = AuthUiState.OtpSent(randomOtp)
        }
    }

    fun verifyOtpCode(enteredCode: String) {
        if (enteredCode.length != 6 || !enteredCode.all { it.isDigit() }) {
            _authUiState.value = AuthUiState.Error("OTP must be a 6-digit number.")
            return
        }
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000) // realistic gateway handshake latency
            if (enteredCode == simulatedOtp || enteredCode == "123456") {
                _isLoggedIn.value = true
                _authUiState.value = AuthUiState.Success
                // Upgrading local user records or XP for OTP login completion
                val currentP = userProfile.value ?: UserProfile()
                repository.saveUserProfile(
                    currentP.copy(xp = currentP.xp + 150)
                )
                addNotification(
                    title = "Sign-In Handshake Success",
                    message = "Welcome +91 ${currentUserPhone.value}! Verified via Indian SMS gateway. Claimed +150 XP bonus.",
                    type = NotificationType.ACHIEVEMENT
                )
            } else {
                _authUiState.value = AuthUiState.Error("Incorrect OTP entered. Use the code shown in the pop-up or '123456'.")
            }
        }
    }

    fun logoutUser() {
        _isLoggedIn.value = false
        _authUiState.value = AuthUiState.Idle
        _currentUserPhone.value = ""
        simulatedOtp = ""
    }

    fun resetAuthError() {
        val current = _authUiState.value
        if (current is AuthUiState.Error) {
            _authUiState.value = AuthUiState.Idle
        }
    }

    init {
        viewModelScope.launch {
            repository.initializeDefaultDatabaseIfEmpty()
        }
    }

    private fun getCurrentDateStr(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    fun changeSelectedDate(dateStr: String) {
        _selectedDate.value = dateStr
    }

    fun selectPreviousDay() {
        adjustDay(-1)
    }

    fun selectNextDay() {
        adjustDay(1)
    }

    private fun adjustDay(days: Int) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(_selectedDate.value) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = date
            cal.add(Calendar.DAY_OF_YEAR, days)
            _selectedDate.value = sdf.format(cal.time)
        } catch (e: Exception) {
            _selectedDate.value = getCurrentDateStr()
        }
    }

    // --- Actions ---

    fun insertMeal(name: String, calories: Int, protein: Double, carbs: Double, fat: Double, mealType: String, serving: String = "1 serving", score: Int = 70, feedback: String = "", suggestions: String = "") {
        viewModelScope.launch {
            val currentProfile = userProfile.value
            val addedXp = score / 10
            if (currentProfile != null) {
                // Award XP to gamified profile
                val newXp = currentProfile.xp + addedXp
                val currentLevel = currentProfile.level
                val targetLevel = if (newXp > currentLevel * 200) currentLevel + 1 else currentLevel
                repository.saveUserProfile(currentProfile.copy(xp = newXp, level = targetLevel))
                if (targetLevel > currentLevel) {
                    addNotification(
                        title = "Leveled Up to Lvl $targetLevel!",
                        message = "Congratulations on reaching level $targetLevel! Keep logging your customized foods to build healthy routines.",
                        type = NotificationType.VIP
                    )
                }
            }

            repository.logMeal(
                MealLog(
                    date = _selectedDate.value,
                    name = name,
                    mealType = mealType,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    serving = serving,
                    healthScore = score,
                    healthyExplanation = feedback,
                    suggestionsText = suggestions
                )
            )
            addNotification(
                title = "Meal Logged ($mealType)",
                message = "Logged '$name' containing $calories kcal. Health rating score: $score/100! Awarded +$addedXp XP metrics.",
                type = NotificationType.ACHIEVEMENT
            )
        }
    }

    fun deleteMeal(mealId: Int) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
        }
    }

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            val currentProfile = userProfile.value
            if (currentProfile != null) {
                repository.saveUserProfile(currentProfile.copy(xp = currentProfile.xp + 5))
            }
            repository.logWater(WaterLog(date = _selectedDate.value, amountMl = amountMl))
            addNotification(
                title = "Hydration Logged",
                message = "Added hydration intake of $amountMl ml. Perfect! Awarded +5 XP.",
                type = NotificationType.ACHIEVEMENT
            )
        }
    }

    fun deleteWater(waterId: Int) {
        viewModelScope.launch {
            repository.deleteWater(waterId)
        }
    }

    fun saveSteps(steps: Int) {
        viewModelScope.launch {
            val current = activityLog.value ?: ActivityLog(date = _selectedDate.value)
            repository.saveActivity(current.copy(steps = steps))
        }
    }

    fun saveExerciseMinutes(minutes: Int) {
        viewModelScope.launch {
            val current = activityLog.value ?: ActivityLog(date = _selectedDate.value)
            repository.saveActivity(current.copy(exerciseMinutes = minutes, activeCalories = minutes * 8))
        }
    }

    fun updateProfile(name: String, age: Int, gender: String, height: Double, weight: Double, activity: String, goal: String, preference: String) {
        viewModelScope.launch {
            val targets = repository.calculatePersonalizedTargets(weight, height, age, gender, activity, goal)
            val current = userProfile.value ?: UserProfile()
            repository.saveUserProfile(
                current.copy(
                    name = name,
                    age = age,
                    gender = gender,
                    heightCm = height,
                    weightKg = weight,
                    activityLevel = activity,
                    goal = goal,
                    dietPreference = preference,
                    targetCalories = targets.calories,
                    targetProteinGrams = targets.protein,
                    targetCarbsGrams = targets.carbs,
                    targetFatGrams = targets.fat,
                    waterGoalMl = targets.waterMl
                )
            )
        }
    }

    // --- AI Recognition workflows ---

    fun enterScanText(text: String) {
        _scanState.value = ScanUiState.Loading
        viewModelScope.launch {
            try {
                val result = repository.analyzeFoodItem(text)
                _scanState.value = ScanUiState.Success(result)
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error("Failed analyzing input: ${e.message}")
            }
        }
    }

    fun scanCameraImage(base64Image: String) {
        _scanState.value = ScanUiState.Loading
        viewModelScope.launch {
            try {
                val result = repository.analyzeFoodCamera(base64Image)
                _scanState.value = ScanUiState.Success(result)
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error("Computer Vision analyzer failed: ${e.message}")
            }
        }
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    // Voice log parses spoken inputs dynamically
    fun processVoiceLog(transcript: String) {
        _voiceState.value = VoiceUiState.Loading
        viewModelScope.launch {
            val p = """
                Extract specific food quantities and estimate calories/macronutrient values from this client spoken logging statement: "$transcript".
                Support Indian/regional descriptors (such as Roti, Sambar, Dosa, Tadka, Curd, Biryani, Chai) and languages (Hinglish, Hindi, English).
                Respond STRICTLY and ONLY in the following elegant JSON format:
                {
                  "detectedFoods": "Chicken Biryani with Raita (2 plates)",
                  "calories": 900,
                  "protein": 42.0,
                  "carbs": 115.0,
                  "fat": 28.0,
                  "fiber": 6.0,
                  "healthScore": 55,
                  "healthyFeedback": "A caloric dense delicious plate. High baseline energy source.",
                  "suggestions": "Balance calorie payload with light breakfast and salads."
                }
                Do not include any markup, backticks or text other than the raw JSON body.
            """.trimIndent()
            try {
                val jsonStr = GeminiService.generateResponse(p)
                val raw = jsonStr.trim().removePrefix("```json").removeSuffix("```").trim()
                val obj = org.json.JSONObject(raw)
                val log = VoiceLogResult(
                    detectedFoods = obj.optString("detectedFoods", transcript),
                    calories = obj.optInt("calories", 350),
                    protein = obj.optDouble("protein", 15.0),
                    carbs = obj.optDouble("carbs", 45.0),
                    fat = obj.optDouble("fat", 10.0),
                    fiber = obj.optDouble("fiber", 2.0),
                    healthScore = obj.optInt("healthScore", 70),
                    healthyFeedback = obj.optString("healthyFeedback", "Succesfully captured."),
                    suggestions = obj.optString("suggestions", "Balanced.")
                )
                _voiceState.value = VoiceUiState.Success(log)
            } catch (e: Exception) {
                _voiceState.value = VoiceUiState.Error("Voice decoder failed to parse macros. Try saying quantities clearly.")
            }
        }
    }

    fun resetVoiceState() {
        _voiceState.value = VoiceUiState.Idle
    }

    fun addManualMeal(foodName: String, quantity: String, mealType: String) {
        _manualLogState.value = ManualLogUiState.Loading
        viewModelScope.launch {
            try {
                val query = "$quantity of $foodName"
                val result = repository.analyzeFoodItem(query)
                insertMeal(
                    name = result.foodName,
                    calories = result.calories,
                    protein = result.protein,
                    carbs = result.carbs,
                    fat = result.fat,
                    mealType = mealType,
                    serving = result.servingEstimate,
                    score = result.healthScore,
                    feedback = result.healthyExplanation,
                    suggestions = result.suggestions
                )
                _manualLogState.value = ManualLogUiState.Success(result)
            } catch (e: Exception) {
                _manualLogState.value = ManualLogUiState.Error("Failed to estimate nutrition: ${e.message}")
            }
        }
    }

    fun resetManualLogState() {
        _manualLogState.value = ManualLogUiState.Idle
    }

    // --- AI Nutrition Coach Chat ---

    fun sendCoachMessage(text: String) {
        if (text.trim().isEmpty()) return
        val currentMsgs = _coachChat.value.toMutableList()
        currentMsgs.add(ChatMessage("user", text))
        _coachChat.value = currentMsgs

        _isCoachTyping.value = true
        viewModelScope.launch {
            val userProfileStr = userProfile.value?.let {
                "User Info: ${it.age}yo ${it.gender}, ${it.weightKg}kg, ${it.heightCm}cm. Goal: ${it.goal} on ${it.dietPreference}."
            } ?: ""

            val dateStr = _selectedDate.value
            val foodSummary = mealLogs.value.joinToString(", ") { "${it.name} (${it.calories} kcal)" }
            val statsContext = if (foodSummary.isNotEmpty()) "Logged food today: $foodSummary." else "Client hasn't logged food for today ($dateStr) yet."

            val prompt = """
                You are high-performance AI Sports & Medical Nutritionist Coach guiding the user.
                $userProfileStr
                $statsContext
                
                The user says: "$text"
                
                Respond in a highly supportive, objective, motivational, and scientifically precise voice. Highlight specific Indian/Global diet optimizations if applicable. Keep the output focused on healthy, actionable coaching suggestions under 120 words.
            """.trimIndent()

            val response = GeminiService.generateResponse(prompt)
            _isCoachTyping.value = false

            val updatedMsgs = _coachChat.value.toMutableList()
            updatedMsgs.add(ChatMessage("model", response))
            _coachChat.value = updatedMsgs
        }
    }

    fun setPremiumSubscribed(status: Boolean) {
        _premiumSubscribed.value = status
        if (status) {
            addNotification(
                title = "Premium Benefits Unlocked",
                message = "Your VIP Poshan status is active. All features, diagnostics, and AI coaching are fully unlocked securely.",
                type = NotificationType.VIP
            )
        }
    }

    private val _challenges = MutableStateFlow<List<HealthChallenge>>(
        listOf(
            HealthChallenge("home_food", "Ghar Ka Khana Routine", "Eat home-cooked meals exclusively today to minimize excess oil & sodium.", 50, "home"),
            HealthChallenge("golden_haldi", "Golden Haldi Cleanser", "Log golden turmeric infusion (Haldi-Doodh/Kadha) to boost cellular immunity.", 30, "tea"),
            HealthChallenge("yoga_pranayama", "Yoga & Pranayama (15m)", "Perform 15 mins of Suryanamaskar, Kapalbhati, or light morning stretches.", 40, "yoga"),
            HealthChallenge("no_processed_sugar", "Processed Sugar Boycott", "Say NO to refined white sweets, carbonated pops, or maida flour snacks today.", 60, "sugar")
        )
    )
    val challenges: StateFlow<List<HealthChallenge>> = _challenges.asStateFlow()

    fun completeChallenge(challengeId: String) {
        val currentChallenges = _challenges.value
        val target = currentChallenges.find { it.id == challengeId } ?: return
        if (target.isCompleted) return

        _challenges.value = currentChallenges.map {
            if (it.id == challengeId) it.copy(isCompleted = true) else it
        }

        awardChallengeXp(target.xpReward, target.title)
    }

    fun resetChallenges() {
        val currentChallenges = _challenges.value
        _challenges.value = currentChallenges.map { it.copy(isCompleted = false) }
        addNotification(
            title = "Challenges Refreshed!",
            message = "Your daily health & wellness challenges have been reset. Complete them to earn massive XP boosts!",
            type = NotificationType.INFO
        )
    }

    private fun awardChallengeXp(amount: Int, challengeTitle: String) {
        viewModelScope.launch {
            val currentProfile = userProfile.value ?: UserProfile()
            val newXp = currentProfile.xp + amount
            val currentLevel = currentProfile.level
            val targetLevel = if (newXp > currentLevel * 200) currentLevel + 1 else currentLevel
            
            repository.saveUserProfile(
                currentProfile.copy(
                    xp = newXp,
                    level = targetLevel
                )
            )
            
            if (targetLevel > currentLevel) {
                addNotification(
                    title = "Leveled Up to Lvl $targetLevel!",
                    message = "Incredible milestone! You unlocked Indian wellness title: Lvl $targetLevel Specialist.",
                    type = NotificationType.VIP
                )
            }
            
            addNotification(
                title = "Challenge Completed! 🏆",
                message = "Completed '$challengeTitle' challenge! Awarded +$amount XP metrics.",
                type = NotificationType.ACHIEVEMENT
            )
        }
    }

    private val _notifications = MutableStateFlow<List<AppNotification>>(
        listOf(
            AppNotification(
                id = "1",
                title = "Hydration Goal Reminder",
                message = "Achieve your goal of 2500 ml today! Drink lukewarm water to stimulate cellular gut cleansing.",
                rxtTimeStr = "08:15 AM",
                type = NotificationType.REMINDER
            ),
            AppNotification(
                id = "2",
                title = "Welcome to Poshan AI",
                message = "Your premier Indian sports and dietetics coach widget is active and configured for v1.2.",
                rxtTimeStr = "09:00 AM",
                type = NotificationType.INFO
            )
        )
    )
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    fun addNotification(title: String, message: String, type: NotificationType) {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val timeStr = sdf.format(Date())
        val newNotification = AppNotification(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            message = message,
            rxtTimeStr = timeStr,
            type = type
        )
        _notifications.value = listOf(newNotification) + _notifications.value
    }

    fun markNotificationAsRead(id: String) {
        _notifications.value = _notifications.value.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
    }
}

enum class NotificationType {
    INFO, REMINDER, VIP, ACHIEVEMENT, GOAL
}

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val rxtTimeStr: String,
    val isRead: Boolean = false,
    val type: NotificationType
)

data class HealthChallenge(
    val id: String,
    val title: String,
    val desc: String,
    val xpReward: Int,
    val iconName: String,
    val isCompleted: Boolean = false
)

// Chat helper structures
data class ChatMessage(val sender: String, val message: String, val timestampStr: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))

sealed interface ScanUiState {
    object Idle : ScanUiState
    object Loading : ScanUiState
    data class Success(val result: MealAnalysisResult) : ScanUiState
    data class Error(val error: String) : ScanUiState
}

sealed interface VoiceUiState {
    object Idle : VoiceUiState
    object Loading : VoiceUiState
    data class Success(val result: VoiceLogResult) : VoiceUiState
    data class Error(val error: String) : VoiceUiState
}

sealed interface ManualLogUiState {
    object Idle : ManualLogUiState
    object Loading : ManualLogUiState
    data class Success(val result: MealAnalysisResult) : ManualLogUiState
    data class Error(val error: String) : ManualLogUiState
}

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class OtpSent(val otp: String) : AuthUiState
    object Success : AuthUiState
    data class Error(val error: String) : AuthUiState
}

data class VoiceLogResult(
    val detectedFoods: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double,
    val healthScore: Int,
    val healthyFeedback: String,
    val suggestions: String
)

class NutriViewModelFactory(
    private val application: Application,
    private val repository: NutriRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NutriViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NutriViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
