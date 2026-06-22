package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.*
import com.example.data.network.MealAnalysisResult
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.data.repository.DeficiencyItem
import com.example.ui.theme.*
import com.example.ui.viewmodels.*
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: NutriViewModel) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val isPremium by viewModel.premiumSubscribed.collectAsState()

    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val authUiState by viewModel.authUiState.collectAsState()
    val currentUserPhone by viewModel.currentUserPhone.collectAsState()

    val notifications by viewModel.notifications.collectAsState()
    val unreadNotifications = notifications.filter { !it.isRead }
    
    var showOtpDialog by remember { mutableStateOf(false) }
    var showPaywallDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    var activeTab by remember { mutableStateOf("Dashboard") }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showPaywallDialog = true }
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Poshan AI",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPremium) Color(0xFFFFD700) else MaterialTheme.colorScheme.primary
                                    )
                                    if (isPremium) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Stars,
                                            contentDescription = "Premium Subscriber",
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            color = Color(0xFFFFB300),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Text(
                                                text = "GET PRO",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Ready to Publish • v1.2",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Notifications Tray Trigger with unread highlight badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { showNotificationsDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Poshan Notifications",
                                        tint = if (unreadNotifications.isNotEmpty()) Color(0xFFFFB300) else SoftTealGray,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (unreadNotifications.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${unreadNotifications.size}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFB300)
                                        )
                                    }
                                }
                            }

                            // OTP Auth Pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isLoggedIn) SophisticatedEmeraldPrimary.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.secondaryContainer
                                    )
                                    .clickable { showOtpDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLoggedIn) Icons.Default.VerifiedUser else Icons.Default.VpnKey,
                                    contentDescription = "Auth Status",
                                    tint = if (isLoggedIn) SophisticatedEmeraldPrimary else Color(0xFFFF8A65),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isLoggedIn) "Verified" else "Sign In",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLoggedIn) SophisticatedEmeraldPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            // Gamification Pill
                            userProfile?.let { profile ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stars,
                                        contentDescription = "Gamification Level",
                                        tint = SophisticatedEmeraldPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Lv. ${profile.level}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${profile.xp} XP",
                                        fontSize = 9.sp,
                                        color = SophisticatedEmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                val tabs = listOf(
                    NavigationTab("Dashboard", Icons.Default.Dashboard, Icons.Outlined.Dashboard),
                    NavigationTab("Scan", Icons.Default.QrCodeScanner, Icons.Outlined.QrCodeScanner),
                    NavigationTab("Log Food", Icons.Default.AddCircle, Icons.Outlined.AddCircle),
                    NavigationTab("Insights", Icons.Default.Analytics, Icons.Outlined.Analytics),
                    NavigationTab("Coach", Icons.Default.SupportAgent, Icons.Outlined.SupportAgent),
                    NavigationTab("Profile", Icons.Default.Person, Icons.Outlined.Person)
                )

                tabs.forEach { tab ->
                    val selected = activeTab == tab.title
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab.title },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(text = tab.title, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.title.lowercase().replace(" ", "_")}")
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Calendar strip for toggling dates
            DateSelectorStrip(
                selectedDate = selectedDate,
                onPreviousClick = { viewModel.selectPreviousDay() },
                onNextClick = { viewModel.selectNextDay() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)

            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                    },
                    label = "TabContent"
                ) { tab ->
                    when (tab) {
                        "Dashboard" -> DashboardTab(viewModel)
                        "Scan" -> ScanTab(viewModel, isPremium) { showPaywallDialog = true }
                        "Log Food" -> LogFoodTab(viewModel)
                        "Insights" -> InsightsTab(viewModel, isPremium) { showPaywallDialog = true }
                        "Coach" -> CoachTab(viewModel, isPremium) { showPaywallDialog = true }
                        "Profile" -> ProfileTab(viewModel)
                    }
                }
            }
        }
    }

    OtpSignInDialog(
        showDialog = showOtpDialog,
        onDismissRequest = { showOtpDialog = false },
        viewModel = viewModel
    )

    PremiumSubscriptionPaywallDialog(
        showDialog = showPaywallDialog,
        onDismissRequest = { showPaywallDialog = false },
        viewModel = viewModel
    )

    NotificationsCenterDialog(
        showDialog = showNotificationsDialog,
        onDismissRequest = { showNotificationsDialog = false },
        viewModel = viewModel
    )
}

data class NavigationTab(
    val title: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

// Top Calendar Toggle Ribbon
@Composable
fun DateSelectorStrip(
    selectedDate: String,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit
) {
    val displayDate = try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = parser.parse(selectedDate) ?: Date()
        val formatter = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
        formatter.format(date)
    } catch (e: Exception) {
        selectedDate
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onPreviousClick,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Previous Day",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = displayDate,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        IconButton(
            onClick = onNextClick,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Next Day",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ---------------- DASHBOARD TAB ----------------
@Composable
fun DashboardTab(viewModel: NutriViewModel) {
    val meals by viewModel.mealLogs.collectAsState()
    val waterLogs by viewModel.waterLogs.collectAsState()
    val activityLog by viewModel.activityLog.collectAsState()
    val profile by viewModel.userProfile.collectAsState()

    val totalCaloriesEaten = meals.sumOf { it.calories }
    val totalWaterMl = waterLogs.sumOf { it.amountMl }
    val steps = activityLog?.steps ?: 0
    val activeCaloriesBurned = activityLog?.activeCalories ?: 0

    val budgetCalories = profile?.targetCalories ?: 2000
    val remainingCalories = budgetCalories - totalCaloriesEaten + activeCaloriesBurned

    val targetProtein = profile?.targetProteinGrams ?: 130
    val targetCarbs = profile?.targetCarbsGrams ?: 240
    val targetFat = profile?.targetFatGrams ?: 70

    val currentProtein = meals.sumOf { it.protein }
    val currentCarbs = meals.sumOf { it.carbs }
    val currentFat = meals.sumOf { it.fat }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Welcome and Streak visual
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Daily Progression Log",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = SophisticatedEmeraldPrimary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Text(
                    text = "Hello, ${profile?.name?.split(" ")?.firstOrNull() ?: "Julian"}",
                    fontSize = 24.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${profile?.streak ?: 3} Day Streak",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFBBF24)
                )
            }
        }

        // Calorie Gauges Visualizer Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Circle Gauge (remaining)
                Box(
                    modifier = Modifier.size(125.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val progressRatio = if (budgetCalories > 0) totalCaloriesEaten.toFloat() / budgetCalories else 0f
                    val sweepAngle = 360f

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Background track
                        drawArc(
                            color = Color(0xFF1E1E20),
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Active track
                        drawArc(
                            color = SophisticatedEmeraldPrimary,
                            startAngle = -90f,
                            sweepAngle = sweepAngle * progressRatio.coerceIn(0f, 1f),
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = remainingCalories.toString(),
                            fontSize = 32.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Remaining",
                            fontSize = 10.sp,
                            color = SlateMutedGray
                        )
                    }
                }

                // Breakdown list
                Column(
                    modifier = Modifier.weight(1f).padding(start = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardMetricRow(
                        label = "Daily Budget",
                        value = "$budgetCalories kcal",
                        color = SlateMutedGray
                    )
                    DashboardMetricRow(
                        label = "Foods Eaten",
                        value = "+$totalCaloriesEaten kcal",
                        color = SophisticatedEmeraldPrimary
                    )
                    DashboardMetricRow(
                        label = "Active Burn",
                        value = "-$activeCaloriesBurned kcal",
                        color = SophisticatedAmberCarbs
                    )
                }
            }
        }

        // Macronutrients Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Daily Macronutrients Target",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateLightWhite,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                MacroProgressBar(
                    label = "Protein",
                    current = currentProtein,
                    target = targetProtein.toDouble(),
                    unit = "g",
                    color = SophisticatedEmeraldPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                MacroProgressBar(
                    label = "Carbohydrates",
                    current = currentCarbs,
                    target = targetCarbs.toDouble(),
                    unit = "g",
                    color = SophisticatedAmberCarbs
                )
                Spacer(modifier = Modifier.height(10.dp))
                MacroProgressBar(
                    label = "Fats",
                    current = currentFat,
                    target = targetFat.toDouble(),
                    unit = "g",
                    color = SophisticatedRoseFat
                )
            }
        }

        // Premium Adaptive Water Intake Widget with Visual Progress & History
        var showWaterHistory by remember { mutableStateOf(false) }
        val waterGoal = profile?.waterGoalMl ?: 2500
        val progressPercent = if (waterGoal > 0) (totalWaterMl.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f) else 0f
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header with icon and stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFF3B82F6).copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalDrink,
                                contentDescription = "Water Tracker",
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(20.dp)
                              )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Daily Hydration Goals",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MintWhite
                            )
                            val statusLabel = when {
                                totalWaterMl < 500 -> "Dehydrated! Sip 1-2 glasses"
                                totalWaterMl < 1500 -> "Keep sipping. Cells hydrating"
                                totalWaterMl < waterGoal -> "Almost at your hydration peak!"
                                else -> "Excellent! Water goal achieved"
                            }
                            Text(
                                text = statusLabel,
                                fontSize = 10.sp,
                                color = SoftTealGray
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$totalWaterMl / $waterGoal ml",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF60A5FA)
                        )
                        Text(
                            text = "${(progressPercent * 100).toInt()}% Done",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftTealGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Visual Progress Track Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E293B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressPercent)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF3B82F6), Color(0xFF60A5FA))
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quick add buttons for common glass sizes
                Text(
                    text = "Quick-add hydration intake size:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftTealGray,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                val waterSizes = listOf(
                    Pair(150, "Cutting Glass"),
                    Pair(250, "Regular Cup"),
                    Pair(500, "Sipper Bottle"),
                    Pair(1000, "Heavy Flask")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    waterSizes.forEach { (size, label) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E3A8A).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .clickable { viewModel.addWater(size) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (size >= 500) Icons.Default.LocalDrink else Icons.Default.LocalCafe,
                                    tint = Color(0xFF60A5FA),
                                    contentDescription = "$size ml",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "+$size ml",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MintWhite
                                )
                                Text(
                                    text = label.split(" ")[0],
                                    fontSize = 8.sp,
                                    color = SoftTealGray
                                )
                            }
                        }
                    }
                }

                // Expandable water logging history check
                if (waterLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showWaterHistory = !showWaterHistory }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (showWaterHistory) "Hide Intakes History ▲" else "View Hydration Log Details (${waterLogs.size}) ▼",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF60A5FA)
                        )
                    }

                    if (showWaterHistory) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            waterLogs.forEach { log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(6.dp))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocalDrink,
                                            tint = Color(0xFF60A5FA).copy(alpha = 0.7f),
                                            contentDescription = "intake",
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Hydration Intake",
                                            fontSize = 10.sp,
                                            color = MintWhite
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${log.amountMl} ml",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF60A5FA)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete log",
                                            tint = CrimsonAlert,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { viewModel.deleteWater(log.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Simple Activity Progress Widget
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Activity Tracker",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateLightWhite
                    )
                    Text(
                        text = "$steps / 10,000 steps",
                        fontSize = 12.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                        color = SophisticatedEmeraldPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (steps.toFloat() / 10000f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = SophisticatedEmeraldPrimary,
                    trackColor = Color(0xFF1E1E20)
                )

                Spacer(modifier = Modifier.height(12.dp))
                // Speed inputs simulator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveSteps(steps + 1500) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.weight(1f).height(38.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("+1.5K Steps", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = {
                            val curExc = activityLog?.exerciseMinutes ?: 0
                            viewModel.saveExerciseMinutes(curExc + 10)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.weight(1f).height(38.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("+10 Min Gym", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily Swasthya (Health Heritage) Challenges Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Virasat Swasthya Tracker",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFFFFB300)
                )
                Text(
                    text = "Daily Wellness Tasks",
                    fontSize = 18.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            TextButton(
                onClick = { viewModel.resetChallenges() }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Challenges",
                        tint = SoftTealGray,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Refresh Tasks", fontSize = 10.sp, color = SoftTealGray)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val currentChallenges by viewModel.challenges.collectAsState()

        currentChallenges.forEach { challenge ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (challenge.isCompleted) Color(0xFF1E281F).copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (challenge.isCompleted) SophisticatedEmeraldPrimary.copy(alpha = 0.2f)
                    else Color.White.copy(alpha = 0.05f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Badge / Icon base
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (challenge.isCompleted) SophisticatedEmeraldPrimary.copy(alpha = 0.15f)
                                else Color(0xFF271a10).copy(alpha = 0.4f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (challenge.iconName) {
                            "home" -> Icons.Default.Home
                            "tea" -> Icons.Default.LocalCafe
                            "yoga" -> Icons.Default.DirectionsRun
                            else -> Icons.Default.Stars
                        }
                        Icon(
                            imageVector = if (challenge.isCompleted) Icons.Default.CheckCircle else icon,
                            contentDescription = challenge.title,
                            tint = if (challenge.isCompleted) SophisticatedEmeraldPrimary else Color(0xFFFFB300),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = challenge.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (challenge.isCompleted) SoftTealGray else Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+${challenge.xpReward} XP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (challenge.isCompleted) SoftTealGray else Color(0xFFFFB300)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = challenge.desc,
                            fontSize = 11.sp,
                            color = SoftTealGray,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Action state
                    if (challenge.isCompleted) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E281F))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Done", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SophisticatedEmeraldPrimary)
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.completeChallenge(challenge.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Claim", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardMetricRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun MacroProgressBar(label: String, current: Double, target: Double, unit: String, color: Color) {
    val progress = if (target > 0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = "${current.toInt()} $unit / ${target.toInt()} $unit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MintIce)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = color,
            trackColor = Color(0xFF182828)
        )
    }
}

// ---------------- SCAN TAB (AI FOOD CAM SCANNER) ----------------
@Composable
fun ScanTab(viewModel: NutriViewModel, isPremium: Boolean, onUnlockPremiumClick: () -> Unit) {
    val scanState by viewModel.scanState.collectAsState()
    var searchInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    // Helper to convert captured bitmap to Base64
    fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    // Camera launcher returning a thumbnail bitmap
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            Toast.makeText(context, "Photo captured! Sending to AI computer vision...", Toast.LENGTH_SHORT).show()
            val base64 = bitmapToBase64(bitmap)
            viewModel.scanCameraImage(base64)
        } else {
            Toast.makeText(context, "Camera snap cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    // Permission launcher for CAMERA
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                cameraLauncher.launch()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to start camera: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Camera permission required for plate photography scan.", Toast.LENGTH_LONG).show()
        }
    }

    // Function to handle camera launch with permissions check
    fun triggerCameraCapture() {
        val permission = Manifest.permission.CAMERA
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            try {
                cameraLauncher.launch()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed opening camera: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } else {
            permissionLauncher.launch(permission)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "AI Multi-Model Scanner",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Advanced plate computer vision, grocery assistant, and barcode database validator.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (!isPremium) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1B0A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(12.dp))
                    .clickable { onUnlockPremiumClick() },
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = "Upgrade Info",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Supercharge Plan with Pro!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB300)
                        )
                        Text(
                            text = "Get unlimited camera lens plate recognitions, sports nutrition coaching and 90-day trajectories forecast reports.",
                            fontSize = 10.sp,
                            color = MintIce
                        )
                    }
                }
            }
        }

        // Text query entry box
        OutlinedTextField(
            value = searchInput,
            onValueChange = { searchInput = it },
            label = { Text("Search food or describe a complex meal...") },
            placeholder = { Text("e.g. 2 whole chapatis with palak paneer") },
            trailingIcon = {
                IconButton(onClick = {
                    if (searchInput.isNotEmpty()) {
                        viewModel.enterScanText(searchInput)
                    }
                }) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search nutrition")
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("scan_input_field"),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Prepackaged Plate scans
        Text(
            text = "Pre-loaded Plate Snaps (AI CV Simulator)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Masala Dosa with Sambar",
                "Idli with coconut chutney",
                "Dal Rice & Mixed Sabji",
                "Gym Protein: Chicken, Avocado, Brown Rice"
            ).forEach { demoMeal ->
                SuggestionChip(
                    onClick = {
                        searchInput = demoMeal
                        viewModel.enterScanText(demoMeal)
                    },
                    label = { Text(demoMeal, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Custom camera option block
        Text(
            text = "Snap Live Food Plate",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Real Device Camera Launcher Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp)
                    .clickable { triggerCameraCapture() },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Trigger Device Camera",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Device Camera",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Trigger camera to snapshot real plate",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp
                    )
                }
            }

            // High-fidelity Simulator bypass for environments without device cameras
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp)
                    .clickable {
                        viewModel.scanCameraImage("demo_base64_plate")
                    },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Camera Simulation",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI Simulator Cam",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Scan demo plate using AI simulation sample",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Multi-Model recognition state response displays
        AnimatedContent(targetState = scanState, label = "ScanStateAnimation") { state ->
            when (state) {
                is ScanUiState.Idle -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Camera,
                            contentDescription = null,
                            tint = SoftTealGray,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Awaiting image or description payload",
                            fontSize = 12.sp,
                            color = SoftTealGray
                        )
                    }
                }
                is ScanUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = ForestTealPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "AI is segmenting plate, estimating volume & cross-checking...",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                is ScanUiState.Success -> {
                    val result = state.result
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PremiumScanResultCard(result = result, onSave = {
                            viewModel.insertMeal(
                                name = result.foodName,
                                calories = result.calories,
                                protein = result.protein,
                                carbs = result.carbs,
                                fat = result.fat,
                                mealType = "Lunch", // defaults to Lunch in code
                                serving = result.servingEstimate,
                                score = result.healthScore,
                                feedback = result.healthyExplanation,
                                suggestions = result.suggestions
                            )
                            viewModel.resetScanState()
                        }, onCancel = {
                            viewModel.resetScanState()
                        })
                    }
                }
                is ScanUiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C1313)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.error,
                            color = CrimsonAlert,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}



@Composable
fun PremiumScanResultCard(result: MealAnalysisResult, onSave: () -> Unit, onCancel: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.foodName,
                    fontSize = 20.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = SlateLightWhite,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.dp, SophisticatedEmeraldPrimary.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Score: ${result.healthScore}/100",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SophisticatedEmeraldPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Serving: ${result.servingEstimate}", fontSize = 11.sp, color = SlateMutedGray)
                Text(text = "Confidence: ${(result.confidenceScore * 100).toInt()}%", fontSize = 11.sp, color = SlateMutedGray)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Numbers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ScanMetricItem("Calories", "${result.calories} kcal", SophisticatedEmeraldPrimary)
                ScanMetricItem("Protein", "${result.protein}g", SophisticatedEmeraldPrimary)
                ScanMetricItem("Carbs", "${result.carbs}g", SophisticatedAmberCarbs)
                ScanMetricItem("Fats", "${result.fat}g", SophisticatedRoseFat)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Explanation & warnings
            Text(
                text = "Health & Preparation Feedback:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SophisticatedEmeraldPrimary
            )
            Text(
                text = result.healthyExplanation,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = SlateIceGray,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            if (result.warnings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Nutrition alert",
                        tint = CrimsonAlert,
                        modifier = Modifier.size(14.dp).padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Alerts: " + result.warnings.joinToString(", "),
                        color = CrimsonAlert,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(text = "💡 Dynamic Diet Swap Recommendation:", fontSize = 10.sp, color = SophisticatedEmeraldPrimary, fontWeight = FontWeight.Bold)
                    Text(text = result.suggestions, fontSize = 11.sp, color = SlateIceGray)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Discard", color = SlateLightWhite)
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("save_meal_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SophisticatedEmeraldPrimary)
                ) {
                    Text("Log to Dairy", color = ForestDeepBg)
                }
            }
        }
    }
}

@Composable
fun ScanMetricItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = SoftTealGray)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

// ---------------- LOG FOOD TAB ----------------
@Composable
fun LogFoodTab(viewModel: NutriViewModel) {
    val meals by viewModel.mealLogs.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()

    var manualName by remember { mutableStateOf("") }
    var manualQuantity by remember { mutableStateOf("") }
    var mealTypeSelection by remember { mutableStateOf("Breakfast") }

    var expandedForm by remember { mutableStateOf(false) }

    val manualLogState by viewModel.manualLogState.collectAsState()

    // Process manual log success state to clear fields
    LaunchedEffect(manualLogState) {
        if (manualLogState is ManualLogUiState.Success) {
            manualName = ""
            manualQuantity = ""
            expandedForm = false
            viewModel.resetManualLogState()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Natural Voice Logs & Dairy",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Tap the mic and describe what you ate using normal conversational Hinglish/Hindi/English phrases.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Voice Log Controller Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pulsing/animated mic simulator
                    Box(
                        modifier = Modifier
                            .size(75.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF142D2D))
                            .clickable {
                                // Simulate spoken input
                                val samples = listOf(
                                    "Breakfast was 3 steamed idli with a cup of dal samber.",
                                    "I ate 2 paneer parathas with spicy green chutney and curd for lunch",
                                    "Snacked on a medium raw apple and 1 scoop whey scoop water"
                                )
                                viewModel.processVoiceLog(samples.random())
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Speak meal",
                            modifier = Modifier.size(36.dp),
                            tint = ForestTealPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tap circle to speak (Simulated Speech Input)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports '3 roti and ghee', 'curd Rice', etc.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Voice decoding outputs
                    AnimatedVisibility(visible = voiceState !is VoiceUiState.Idle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(12.dp)
                        ) {
                            when (val state = voiceState) {
                                is VoiceUiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "Translating voice audio to local macros...", fontSize = 11.sp)
                                    }
                                }
                                is VoiceUiState.Success -> {
                                    val r = state.result
                                    Column {
                                        Text(text = "Detected Foods:", fontSize = 11.sp, color = HealthLimeAccent, fontWeight = FontWeight.Bold)
                                        Text(text = r.detectedFoods, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = "${r.calories} kcal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ForestTealPrimary)
                                            Text(text = "P: ${r.protein.toInt()}g", fontSize = 11.sp, color = MintIce)
                                            Text(text = "C: ${r.carbs.toInt()}g", fontSize = 11.sp, color = MintIce)
                                            Text(text = "F: ${r.fat.toInt()}g", fontSize = 11.sp, color = MintIce)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { viewModel.resetVoiceState() },
                                                modifier = Modifier.weight(1f).height(36.dp)
                                            ) {
                                                Text("Discard", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    viewModel.insertMeal(
                                                        name = r.detectedFoods,
                                                        calories = r.calories,
                                                        protein = r.protein,
                                                        carbs = r.carbs,
                                                        fat = r.fat,
                                                        mealType = "Breakfast",
                                                        score = r.healthScore,
                                                        feedback = r.healthyFeedback,
                                                        suggestions = r.suggestions
                                                    )
                                                    viewModel.resetVoiceState()
                                                },
                                                modifier = Modifier.weight(1f).height(36.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ForestTealPrimary)
                                            ) {
                                                Text("Add to list", color = ForestDeepBg, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                                is VoiceUiState.Error -> {
                                    Text(text = state.error, color = CrimsonAlert, fontSize = 11.sp)
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }

        // Expanded/Manual Add form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedForm = !expandedForm },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Or Log Food Manually",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (expandedForm) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = expandedForm) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isLoading = manualLogState is ManualLogUiState.Loading

                            OutlinedTextField(
                                value = manualName,
                                onValueChange = { manualName = it },
                                label = { Text("Food item name (e.g. Chicken Biryani)") },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isLoading,
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = manualQuantity,
                                onValueChange = { manualQuantity = it },
                                label = { Text("Quantity (e.g. 1 plate, 2 roties, 250g)") },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isLoading,
                                singleLine = true
                            )

                            // Meal Type choices
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                                    val selected = mealTypeSelection == type
                                    Button(
                                        onClick = { mealTypeSelection = type },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) ForestTealPrimary else MaterialTheme.colorScheme.background
                                        ),
                                        enabled = !isLoading,
                                        modifier = Modifier.weight(1f).height(36.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(text = type, fontSize = 10.sp, color = if (selected) ForestDeepBg else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }

                            Text(
                                text = "💡 AI will automatically estimate calories, macros, and nutrients based on your quantity and log it instantly.",
                                color = SoftTealGray,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            if (manualLogState is ManualLogUiState.Error) {
                                Text(
                                    text = (manualLogState as ManualLogUiState.Error).error,
                                    color = CrimsonAlert,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    if (manualName.isNotBlank()) {
                                        val qty = if (manualQuantity.isBlank()) "1 serving" else manualQuantity
                                        viewModel.addManualMeal(manualName, qty, mealTypeSelection)
                                    }
                                },
                                enabled = manualName.isNotBlank() && !isLoading,
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestTealPrimary,
                                    disabledContainerColor = SoftTealGray
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = ForestDeepBg,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyzing with AI...", color = ForestDeepBg, fontSize = 13.sp)
                                } else {
                                    Text("Analyze & Log Meal", color = ForestDeepBg)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Today's Logged Items",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        if (meals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.RestaurantMenu,
                        contentDescription = null,
                        tint = SoftTealGray,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "No meals logged for this date. Go ahead and log one!", fontSize = 11.sp, color = SoftTealGray)
                }
            }
        } else {
            items(meals) { meal ->
                MealCardItem(meal = meal, onDeleteClick = { viewModel.deleteMeal(meal.id) })
            }
        }
    }
}

@Composable
fun MealCardItem(meal: MealLog, onDeleteClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = meal.mealType,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestTealPrimary,
                        modifier = Modifier
                            .background(Color(0xFF0C2424))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = meal.serving, fontSize = 10.sp, color = SoftTealGray)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = meal.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MintWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "${meal.calories} kcal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = "P: ${meal.protein.toInt()}g", fontSize = 10.sp, color = SoftTealGray)
                    Text(text = "C: ${meal.carbs.toInt()}g", fontSize = 10.sp, color = SoftTealGray)
                    Text(text = "F: ${meal.fat.toInt()}g", fontSize = 10.sp, color = SoftTealGray)
                }
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete entry",
                    tint = CrimsonAlert.copy(alpha = 0.7f)
                )
            }
        }
    }
}

// ---------------- INSIGHTS TAB ----------------
@Composable
fun InsightsTab(viewModel: NutriViewModel, isPremium: Boolean, onUnlockPremiumClick: () -> Unit) {
    val deficiencies by viewModel.deficiencies.collectAsState()
    val weightForecast by viewModel.weightForecast.collectAsState()
    val weightLogs by viewModel.weightHistory.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "Nutrition Insights & Trends",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "AI-powered diagnostics, micro-deficiencies analysis, and future physical forecaster models.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // VIP/PRO Shield Banner
        if (!isPremium) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1B0A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = "Premium lock",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Unlock AI Predictive Forecaster",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB300)
                        )
                        Text(
                            text = "Get detailed 90 days weight trajectories, hormonal predictions, and custom chemical reports.",
                            fontSize = 10.sp,
                            color = MintIce
                        )
                    }
                    Button(
                        onClick = onUnlockPremiumClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Unlock Premium", fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 7, 30, 90 Days Weight Predictive Forecast Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "AI Predictive Weight Forecast",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Calculates scientific trajectory based on actual calorie deficits vs daily logs.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                weightForecast?.let { forecast ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ForecastMetric("7 Days Out", "${forecast.forecast7Days} Kg", ForestTealPrimary)
                        ForecastMetric("30 Days Out", "${forecast.forecast30Days} Kg", Color(0xFFFFA726))
                        ForecastMetric("90 Days Out", "${forecast.forecast90Days} Kg", HealthLimeAccent)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.TrendingDown, "Weight target", tint = HealthLimeAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Est. daily deficit is currently ${forecast.dailyKcalDeficitOrSurplus} kcal based on logs.",
                            fontSize = 10.sp,
                            color = MintIce
                        )
                    }
                } ?: Box(
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Insufficient food records logged today to forecast target data.", fontSize = 11.sp, color = SoftTealGray)
                }
            }
        }

        // Deficiency list
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Smart Deficiency detection",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "Real-time diagnostic analysis scanning micronutrients and dietary density patterns.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (deficiencies.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF072118))
                            .padding(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, "Healthy", tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Outstanding! No nutritional deficiencies detected based on today's logged meals.", fontSize = 11.sp, color = Color(0xFFAEEA00))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        deficiencies.forEach { item ->
                            DeficiencyRowItem(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ForecastMetric(label: String, valStr: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, fontSize = 10.sp, color = SoftTealGray)
        Text(text = valStr, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
fun DeficiencyRowItem(item: DeficiencyItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.nutrientName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ForestTealPrimary)
                Text(
                    text = "Risk: ${item.severity}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.severity == "High") CrimsonAlert else Color(0xFFFFB300)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cons: " + item.consequence,
                fontSize = 10.sp,
                color = SoftTealGray,
                lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "Recommended swaps & foods:", fontSize = 9.sp, color = HealthLimeAccent, fontWeight = FontWeight.Bold)
            Text(
                text = item.recommendations.joinToString(", "),
                fontSize = 11.sp,
                color = MintIce
            )
        }
    }
}

// ---------------- COACH CHAT TAB ----------------
@Composable
fun CoachTab(viewModel: NutriViewModel, isPremium: Boolean, onUnlockPremiumClick: () -> Unit) {
    val messages by viewModel.coachChat.collectAsState()
    val isTyping by viewModel.isCoachTyping.collectAsState()
    var chatInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Scroll to bottom when new messages show up
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "AI Sports Poshan Coach",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Science-backed feedback on muscle gain, fat loss and healthy habits.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!isPremium) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1B0A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(12.dp))
                    .clickable { onUnlockPremiumClick() },
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = "Upgrade Info",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Consult with Certified AI Sports Coach in Pro!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB300)
                        )
                        Text(
                            text = "Get 24/7 unlimited access to our Advanced Sports Poshan expert to customized muscle targets.",
                            fontSize = 10.sp,
                            color = MintIce
                        )
                    }
                }
            }
        }

        // Quick Query Helperpills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Review My Diet Today",
                "How to boost Vitamin B12",
                "High-Protein Dinner ideas",
                "Pre-Workout snacks"
            ).forEach { query ->
                SuggestionChip(
                    onClick = { viewModel.sendCoachMessage(query) },
                    label = { Text(query, fontSize = 10.sp) }
                )
            }
        }

        // Conversational bubbles list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                ChatBubble(msg)
            }

            if (isTyping) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Coach is evaluating micro-targets...", fontSize = 11.sp, color = SoftTealGray)
                    }
                }
            }
        }

        // Input Box Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = { Text("Ask your AI advisor...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_chat_input"),
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        if (chatInput.trim().isNotEmpty()) {
                            viewModel.sendCoachMessage(chatInput)
                            chatInput = ""
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send text",
                            tint = ForestTealPrimary
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.sender == "user"
    val align = if (isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val textColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MintIce

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = align
    ) {
        Row(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 12.dp,
                        bottomStart = if (isUser) 12.dp else 2.dp,
                        bottomEnd = if (isUser) 2.dp else 12.dp
                    )
                )
                .background(bubbleColor)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .widthIn(max = 280.dp)
        ) {
            Column {
                Text(
                    text = msg.message,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = msg.timestampStr,
                    fontSize = 9.sp,
                    color = SoftTealGray,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------- USER PROFILE TAB ----------------
@Composable
fun ProfileTab(viewModel: NutriViewModel) {
    val profile by viewModel.userProfile.collectAsState()

    var nameVal by remember { mutableStateOf("") }
    var ageVal by remember { mutableStateOf("") }
    var heightVal by remember { mutableStateOf("") }
    var weightVal by remember { mutableStateOf("") }
    var genderSelection by remember { mutableStateOf("Male") }
    var activitySelection by remember { mutableStateOf("Moderately Active") }
    var goalSelection by remember { mutableStateOf("Fat Loss") }
    var preferenceSelection by remember { mutableStateOf("Indian Diet") }

    LaunchedEffect(profile) {
        profile?.let { p ->
            nameVal = p.name
            ageVal = p.age.toString()
            heightVal = p.heightCm.toInt().toString()
            weightVal = p.weightKg.toInt().toString()
            genderSelection = p.gender
            activitySelection = p.activityLevel
            goalSelection = p.goal
            preferenceSelection = p.dietPreference
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Activity & Physical Targets",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameVal,
                    onValueChange = { nameVal = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_field")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageVal,
                        onValueChange = { ageVal = it },
                        label = { Text("Age (yrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightVal,
                        onValueChange = { heightVal = it },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightVal,
                        onValueChange = { weightVal = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(text = "Gender", fontSize = 11.sp, color = SoftTealGray, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Male", "Female").forEach { g ->
                        val selected = g == genderSelection
                        Button(
                            onClick = { genderSelection = g },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ForestTealPrimary else MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(text = g, fontSize = 11.sp, color = if (selected) ForestDeepBg else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Text(text = "Active Multiplier Factor", fontSize = 11.sp, color = SoftTealGray, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active").forEach { act ->
                        val selected = act == activitySelection
                        Button(
                            onClick = { activitySelection = act },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ForestTealPrimary else MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.weight(1f).height(32.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(text = act.split(" ")[0], fontSize = 10.sp, color = if (selected) ForestDeepBg else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Text(text = "Personal Weight Target", fontSize = 11.sp, color = SoftTealGray, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Fat Loss", "Maintenance", "Muscle Gain").forEach { goal ->
                        val selected = goal == goalSelection
                        Button(
                            onClick = { goalSelection = goal },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ForestTealPrimary else MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.weight(1f).height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(text = goal, fontSize = 11.sp, color = if (selected) ForestDeepBg else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Text(text = "Dietary Preferences", fontSize = 11.sp, color = SoftTealGray, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Indian Diet", "High Protein", "Vegetarian", "Vegan").forEach { pref ->
                        val selected = pref == preferenceSelection
                        Button(
                            onClick = { preferenceSelection = pref },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) ForestTealPrimary else MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.weight(1f).height(32.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(text = pref, fontSize = 9.sp, color = if (selected) ForestDeepBg else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.updateProfile(
                            name = nameVal,
                            age = ageVal.toIntOrNull() ?: 26,
                            gender = genderSelection,
                            height = heightVal.toDoubleOrNull() ?: 175.0,
                            weight = weightVal.toDoubleOrNull() ?: 72.0,
                            activity = activitySelection,
                            goal = goalSelection,
                            preference = preferenceSelection
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HealthLimeAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                ) {
                    Text(text = "Recalculate & Save Targets", color = ForestDeepBg, fontWeight = FontWeight.Bold)
                }
            }
        }

        // App Visual Settings Comfort segment
        Text(
            text = "App Visual Settings",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Screen Mode & Comfort",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Configure light or dark comfort preferences to ease eye fatigue during logging.",
                    fontSize = 11.sp,
                    color = SoftTealGray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                val activeMode by viewModel.themeMode.collectAsState()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        Triple("light", "Dusk Light", Icons.Default.LightMode),
                        Triple("dark", "Noche Dark", Icons.Default.DarkMode),
                        Triple("system", "Auto System", Icons.Default.Settings)
                    )

                    modes.forEach { (modeKey, label, icon) ->
                        val isSelected = activeMode == modeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.setThemeMode(modeKey) }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else SoftTealGray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Gamification streak and achievements ribbon
        Text(
            text = "Gamified Badges & Streaks",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Unlocking Badges", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Completed: 3 unlocked", fontSize = 11.sp, color = SoftTealGray)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BadgeItem("Satiety Chef", Icons.Default.Kitchen, "Locked protein ratio")
                    BadgeItem("Hydration Pro", Icons.Default.LocalDrink, "7 consecutive water goals")
                    BadgeItem("Plate Expert", Icons.Default.Camera, "Did 10 computer scans")
                }
            }
        }
    }
}

@Composable
fun BadgeItem(title: String, icon: ImageVector, desc: String) {
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(10.dp)
            .clip(RoundedCornerShape(8.dp))
            .width(95.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = HealthLimeAccent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MintWhite, textAlign = TextAlign.Center)
        Text(text = desc, fontSize = 8.sp, color = SoftTealGray, textAlign = TextAlign.Center, lineHeight = 10.sp)
    }
}

@Composable
fun OtpSignInDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    viewModel: NutriViewModel
) {
    if (!showDialog) return
    val context = LocalContext.current
    val authUiState by viewModel.authUiState.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val currentUserPhone by viewModel.currentUserPhone.collectAsState()

    var phoneInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VpnKey,
                    contentDescription = "Authenticator Logo",
                    tint = ForestTealPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Indian SMS Gateway Sign-In", 
                    fontSize = 16.sp, 
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isLoggedIn) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Logged In Successfully",
                            tint = SophisticatedEmeraldPrimary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Log In Verified!",
                            fontWeight = FontWeight.Bold,
                            color = SophisticatedEmeraldPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Account: +91 $currentUserPhone",
                            fontSize = 12.sp,
                            color = SoftTealGray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "🎁 You received +150 XP achievements bonus!",
                            fontSize = 11.sp,
                            color = HealthLimeAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    when (val state = authUiState) {
                        is AuthUiState.Idle -> {
                            Text(
                                text = "Enter your 10-digit Indian phone number to log in. We will send a secure 6-digit OTP code.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // India Flag representation
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("🇮🇳", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+91", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = {
                                        if (it.length <= 10 && it.all { ch -> ch.isDigit() }) {
                                            phoneInput = it
                                        }
                                    },
                                    placeholder = { Text("Mobile (10 digits)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                        is AuthUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = ForestTealPrimary, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Connecting to gateway API...", fontSize = 11.sp, color = SoftTealGray)
                            }
                        }
                        is AuthUiState.OtpSent -> {
                            Text(
                                text = "OTP code has been successfully transmitted. Enter the 6-digit code to complete verification.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E281F)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.Sms, contentDescription = "SMS Code Alert", tint = SophisticatedEmeraldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("SMS Code Received (Simulation):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SophisticatedEmeraldPrimary)
                                    }
                                    Text(
                                        text = "Login request verification OTP: ${state.otp}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MintWhite,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                        codeInput = it
                                    }
                                },
                                label = { Text("Enter OTP Code") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                        is AuthUiState.Error -> {
                            Text(
                                text = "Authentication Error:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonAlert
                            )
                            Text(
                                text = state.error,
                                fontSize = 11.sp,
                                color = CrimsonAlert,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Button(
                                onClick = { viewModel.resetAuthError() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Retry", fontSize = 11.sp)
                            }
                        }
                        is AuthUiState.Success -> {
                            // Already handled by the isLoggedIn condition outward, but required for exhaustiveness
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isLoggedIn) {
                    Button(
                        onClick = {
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SophisticatedEmeraldPrimary)
                    ) {
                        Text("Continue", color = ForestDeepBg)
                    }
                } else {
                    when (val state = authUiState) {
                        is AuthUiState.Idle -> {
                            Button(
                                onClick = {
                                    viewModel.sendOtpCode(phoneInput)
                                },
                                enabled = phoneInput.length == 10,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestTealPrimary)
                            ) {
                                Text("Get OTP Code", color = ForestDeepBg)
                            }
                        }
                        is AuthUiState.OtpSent -> {
                            Button(
                                onClick = {
                                    viewModel.verifyOtpCode(codeInput)
                                    codeInput = ""
                                },
                                enabled = codeInput.length == 6,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestTealPrimary)
                            ) {
                                Text("Verify Otp", color = ForestDeepBg)
                            }
                        }
                        else -> {}
                    }
                }
            }
        },
        dismissButton = {
            if (isLoggedIn) {
                TextButton(
                    onClick = {
                        viewModel.logoutUser()
                        Toast.makeText(context, "Logged out", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Logout Session", color = CrimsonAlert)
                }
            } else {
                TextButton(onClick = onDismissRequest) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
fun PremiumSubscriptionPaywallDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    viewModel: NutriViewModel
) {
    if (!showDialog) return
    val context = LocalContext.current
    val isPremium by viewModel.premiumSubscribed.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    
    var selectedPlan by remember { mutableStateOf(1) } // 0 = ₹99, 1 = ₹349 (Popular), 2 = ₹699
    var checkoutScreen by remember { mutableStateOf(false) } // show simulated checkout page
    var paymentProcessing by remember { mutableStateOf(false) }
    var paymentCompleted by remember { mutableStateOf(false) }
    var selectedUpiApp by remember { mutableStateOf("GPay") }

    val plans = listOf(
        Triple("Pro Monthly Lite", "₹99 / Mo", "Best for temporary diet checkups"),
        Triple("Pro Indian Saver", "₹349 / 6 Mos", "Most-Loved Choice (Only ₹58/Mo)"),
        Triple("Pro Elite Annual", "₹699 / Yr", "Ultimate deal + direct 24/7 AI Coach")
    )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Diamond,
                    contentDescription = "Subscription Shield",
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPremium) "Premium Member Badge" else "Unlock Premium Subscription",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB300)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isPremium) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stars,
                            contentDescription = "Premium Crown",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Welcome to Poshan VIP!",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700),
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Your active subscription is live and fully configured for Indian Play Store publication! Your features are fully unlocked.",
                            fontSize = 11.sp,
                            color = SoftTealGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.setPremiumSubscribed(false)
                                Toast.makeText(context, "Mock membership cancelled", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FF3D00)),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Text("Reset Premium (Test Mode)", color = Color.Red, fontSize = 11.sp)
                        }
                    }
                } else if (paymentCompleted) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Payment Cleared",
                            tint = SophisticatedEmeraldPrimary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Payment Captured Successfully!",
                            fontWeight = FontWeight.Bold,
                            color = SophisticatedEmeraldPrimary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Receipt generated for plan: ${plans[selectedPlan].first}.",
                            fontSize = 11.sp,
                            color = SoftTealGray,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Thanks to secure Indian gateway processing.",
                            fontSize = 9.sp,
                            color = SoftTealGray,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (checkoutScreen) {
                    if (paymentProcessing) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = ForestTealPrimary, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Contacting UPI Bank Server & processing...", fontSize = 11.sp, color = SoftTealGray)
                        }
                    } else {
                        Text(
                            text = "Secure Unified Payments Interface (UPI) Gateways:",
                            fontSize = 11.sp,
                            color = SoftTealGray
                        )

                        listOf("GPay", "PhonePe", "Paytm", "BHIM").forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selectedUpiApp == app) ForestTealPrimary.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.background
                                    )
                                    .clickable { selectedUpiApp = app }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = app,
                                        tint = if (selectedUpiApp == app) ForestTealPrimary else SoftTealGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "$app Direct UPI Transfer",
                                        fontSize = 12.sp,
                                        color = if (selectedUpiApp == app) MintWhite else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                RadioButton(
                                    selected = selectedUpiApp == app,
                                    onClick = { selectedUpiApp = app }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF271a10)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Merchant UPI Address:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFB300)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "7020971653@yespop",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MintWhite
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "All subscription proceeds are routed safely to our verified corporate merchant handle.",
                                    fontSize = 9.sp,
                                    color = SoftTealGray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🔒 Payment with Razorpay SSL Encrypted certification.",
                            fontSize = 9.sp,
                            color = SoftTealGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "Take complete control of your fitness targets with top-tier premium benefits:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Ben", tint = HealthLimeAccent, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Unlimited instant AI Plate photographic recognition", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Ben", tint = HealthLimeAccent, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Advanced 90 days diagnostics future-forecast charts", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Ben", tint = HealthLimeAccent, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Unlimited support conversations with expert AI Coach", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    plans.forEachIndexed { idx, plan ->
                        val isChosen = selectedPlan == idx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) Color(0xFFFFB300) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .background(
                                    if (isChosen) Color(0xFFFFB300).copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedPlan = idx }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = plan.first,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChosen) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = plan.third,
                                    fontSize = 9.sp,
                                    color = SoftTealGray
                                )
                            }
                            Text(
                                text = plan.second,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isChosen) Color(0xFFFFB300) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isPremium) {
                Button(
                    onClick = onDismissRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300))
                ) {
                    Text("OK", color = Color.Black)
                }
            } else if (paymentCompleted) {
                Button(
                    onClick = {
                        paymentCompleted = false
                        viewModel.setPremiumSubscribed(true)
                        onDismissRequest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SophisticatedEmeraldPrimary)
                ) {
                    Text("Unlock VIP Now", color = ForestDeepBg)
                }
            } else {
                Button(
                    onClick = {
                        if (checkoutScreen) {
                            paymentProcessing = true
                            coroutineScope.launch {
                                delay(1500)
                                paymentProcessing = false
                                paymentCompleted = true
                                checkoutScreen = false
                            }
                        } else {
                            checkoutScreen = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (checkoutScreen) SophisticatedEmeraldPrimary else Color(0xFFFFB300)
                    )
                ) {
                    Text(
                        text = if (checkoutScreen) "Pay Securely" else "Proceed to Payment",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            if (!isPremium && !paymentCompleted) {
                TextButton(
                    onClick = {
                        if (checkoutScreen) {
                            checkoutScreen = false
                        } else {
                            onDismissRequest()
                        }
                    }
                ) {
                    Text(if (checkoutScreen) "Back" else "Cancel")
                }
            }
        }
    )
}

@Composable
fun NotificationsCenterDialog(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    viewModel: NutriViewModel
) {
    if (!showDialog) return
    val notifications by viewModel.notifications.collectAsState()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Alerts Indicator",
                        tint = ForestTealPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Poshan Alerts & Logs",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (notifications.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearAllNotifications() }
                    ) {
                        Text("Clear All", fontSize = 11.sp, color = CrimsonAlert)
                    }
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp)
            ) {
                if (notifications.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "No alerts",
                            tint = SoftTealGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "All Caught Up!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MintWhite
                        )
                        Text(
                            text = "You do not have any pending health alerts or milestones.",
                            fontSize = 11.sp,
                            color = SoftTealGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(notifications) { notif ->
                            val itemColor = when (notif.type) {
                                NotificationType.REMINDER -> Color(0xFFF59E0B) // Reminder
                                NotificationType.VIP -> Color(0xFFFFD700) // VIP
                                NotificationType.ACHIEVEMENT -> SophisticatedEmeraldPrimary // Achievement
                                NotificationType.GOAL -> HealthLimeAccent // Goal
                                else -> ForestTealPrimary // Info
                            }
                            val icon = when (notif.type) {
                                NotificationType.REMINDER -> Icons.Default.Notifications
                                NotificationType.VIP -> Icons.Default.Stars
                                NotificationType.ACHIEVEMENT -> Icons.Default.VerifiedUser
                                NotificationType.GOAL -> Icons.Default.TrendingUp
                                else -> Icons.Default.Info
                            }

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.markNotificationAsRead(notif.id) }
                                    .border(
                                        width = if (notif.isRead) 0.dp else 1.dp,
                                        color = itemColor.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(itemColor.copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = notif.title,
                                            tint = itemColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = notif.title,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (notif.isRead) SoftTealGray else MintWhite
                                            )
                                            Text(
                                                text = notif.rxtTimeStr,
                                                fontSize = 8.sp,
                                                color = SoftTealGray
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = notif.message,
                                            fontSize = 10.sp,
                                            color = if (notif.isRead) SoftTealGray.copy(alpha = 0.8f) else MintWhite.copy(alpha = 0.9f)
                                        )
                                    }
                                    if (!notif.isRead) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(itemColor, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismissRequest
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}
