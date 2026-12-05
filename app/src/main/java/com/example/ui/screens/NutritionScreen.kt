package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FoodLogEntry
import com.example.model.IndianFoodItem
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.NutritionProfile
import com.example.ui.components.AddFoodDialog
import com.example.ui.components.BodyWeightProgressCard
import com.example.ui.components.CalorieMacroHeroCard
import com.example.ui.components.CustomizeMealDialog
import com.example.ui.components.LogSleepDialog
import com.example.ui.components.LogWeightDialog
import com.example.ui.components.NeonCard
import com.example.ui.components.NutritionPreferencesDialog
import com.example.ui.components.WeeklyNutritionReportCard
import com.example.ui.components.WellnessRecoveryStripCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import com.example.viewmodel.AiCoachChatState
import com.example.viewmodel.AiPlanUiState
import com.example.viewmodel.NutritionUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(
    uiState: NutritionUiState,
    onGenerateAiPlan: (String) -> Unit,
    onApplyOfflinePlan: () -> Unit,
    onAskCoach: (String) -> Unit,
    onLogCatalogFood: (IndianFoodItem, Int, MealSlot) -> Unit,
    onLogCustomFood: (String, Int, Int, Double, Double, Double, MealSlot) -> Unit,
    onLogMealPlanItem: (MealPlanItem) -> Unit,
    onDeleteFoodLog: (Long) -> Unit,
    onUpdateCustomMeal: (MealPlanItem) -> Unit,
    onUpdatePreferences: (NutritionProfile, Double, Double) -> Unit,
    onLogSleep: (Double, Int, String) -> Unit,
    onLogBodyWeight: (Double) -> Unit,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Today, 1 = Diet Plan, 2 = Reports
    var showAddFoodDialog by remember { mutableStateOf(false) }
    var preselectedFood by remember { mutableStateOf<IndianFoodItem?>(null) }
    var editingMeal by remember { mutableStateOf<MealPlanItem?>(null) }
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var coachQuestion by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item(key = "nutrition_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI NUTRITION COACH",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkWhite
                    )
                    Text(
                        text = "${uiState.nutritionProfile.dietPreference.shortLabel} • ${uiState.nutritionProfile.budget.label} • ${uiState.nutritionProfile.fitnessGoal.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonVolt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SurfaceStroke),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showPreferencesDialog = true }
                        .testTag("open_nutrition_preferences")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit diet preferences and allergies",
                            tint = NeonVolt,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // 3-Segment Section Switcher (Today / Indian Diet Plan / Weekly Reports)
        item(key = "nutrition_segments") {
            val tabs = listOf("Today", "Diet Plan", "Reports")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SurfaceStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedSection == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) NeonVolt else ObsidianVoid.copy(alpha = 0f))
                                .clickable { selectedSection = idx }
                                .testTag("nutrition_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) OnNeonDark else InkSecondary
                            )
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // SECTION 0: TODAY OVERVIEW, REMAINING MACROS, HIGH-PROTEIN PICKS, FOOD LOG, WELLNESS
                item(key = "hero_macros") {
                    CalorieMacroHeroCard(
                        targets = uiState.targets,
                        consumedCalories = uiState.consumedCalories,
                        consumedProtein = uiState.consumedProtein,
                        consumedCarbs = uiState.consumedCarbs,
                        consumedFat = uiState.consumedFat,
                        remainingCalories = uiState.remainingCalories,
                        remainingProtein = uiState.remainingProtein
                    )
                }

                // Quick Actions Row (Log Food + Open AI Diet Plan)
                item(key = "quick_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                preselectedFood = null
                                showAddFoodDialog = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonVolt,
                                contentColor = OnNeonDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("log_food_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Food", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 1 },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("view_diet_plan_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Diet Plan", color = NeonVolt, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Affordable High-Protein Indian Foods Carousel (exact grams & INR cost)
                item(key = "affordable_protein_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "AFFORDABLE HIGH-PROTEIN PICKS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonVolt
                                )
                                Text(
                                    text = "Exact gram portions filtered for ${uiState.nutritionProfile.dietPreference.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.affordableProteinPicks, key = { it.id }) { food ->
                                AffordableProteinCard(
                                    food = food,
                                    onQuickLog = {
                                        preselectedFood = food
                                        showAddFoodDialog = true
                                    }
                                )
                            }
                        }
                    }
                }

                // Today's Logged Food Tracker Card
                item(key = "today_food_log_card") {
                    TodayFoodLogCard(
                        logs = uiState.todayFoodLogs,
                        onAddClick = {
                            preselectedFood = null
                            showAddFoodDialog = true
                        },
                        onDelete = onDeleteFoodLog
                    )
                }

                // Water, Sleep & Recovery Unified Strip
                item(key = "wellness_strip") {
                    WellnessRecoveryStripCard(
                        todayWaterMl = uiState.todayWaterMl,
                        waterGoalMl = uiState.userProfile.dailyWaterGoalMl,
                        todaySleep = uiState.todaySleep,
                        sleepGoalHours = uiState.nutritionProfile.sleepGoalHours,
                        recovery = uiState.recoveryRecommendation,
                        onAddWater = onAddWater,
                        onUndoWater = onUndoWater,
                        onOpenSleepDialog = { showSleepDialog = true }
                    )
                }
            }

            1 -> {
                // SECTION 1: COMPLETE 5-MEAL INDIAN DIET PLAN + AI COACH
                item(key = "ai_plan_banner") {
                    AiDietPlanHeaderCard(
                        uiState = uiState,
                        onGenerateAiPlan = { onGenerateAiPlan("") },
                        onApplyOfflinePlan = onApplyOfflinePlan,
                        onEditPreferences = { showPreferencesDialog = true }
                    )
                }

                items(uiState.mealPlan, key = { it.mealSlot.name }) { meal ->
                    MealPlanSlotCard(
                        meal = meal,
                        onLogMeal = { onLogMealPlanItem(meal) },
                        onCustomize = { editingMeal = meal }
                    )
                }

                // AI Nutrition Coach Interactive Q&A Box
                item(key = "ai_coach_chat_card") {
                    AiNutritionCoachChatCard(
                        question = coachQuestion,
                        onQuestionChange = { coachQuestion = it },
                        chatState = uiState.aiCoachState,
                        onAsk = { q ->
                            coachQuestion = q
                            onAskCoach(q)
                        }
                    )
                }
            }

            else -> {
                // SECTION 2: WEEKLY NUTRITION REPORT + BODY WEIGHT PROGRESS + PREFERENCES SUMMARY
                item(key = "weekly_report_card") {
                    WeeklyNutritionReportCard(report = uiState.weeklyReport)
                }

                item(key = "weight_progress_card") {
                    BodyWeightProgressCard(
                        currentWeightKg = uiState.userProfile.weightKg,
                        weightLogs = uiState.weightLogs,
                        onLogWeightClick = { showWeightDialog = true }
                    )
                }

                item(key = "profile_allergies_summary") {
                    NutritionProfileSummaryCard(
                        uiState = uiState,
                        onEditClick = { showPreferencesDialog = true }
                    )
                }
            }
        }
    }

    // Dialogs
    if (showAddFoodDialog) {
        AddFoodDialog(
            dietPreference = uiState.nutritionProfile.dietPreference,
            allergies = uiState.nutritionProfile.allergies,
            initialFood = preselectedFood,
            onDismiss = { showAddFoodDialog = false },
            onLogCatalogFood = onLogCatalogFood,
            onLogCustomFood = onLogCustomFood
        )
    }

    editingMeal?.let { meal ->
        CustomizeMealDialog(
            meal = meal,
            onDismiss = { editingMeal = null },
            onSave = onUpdateCustomMeal
        )
    }

    if (showPreferencesDialog) {
        NutritionPreferencesDialog(
            currentProfile = uiState.nutritionProfile,
            currentWeightKg = uiState.userProfile.weightKg,
            currentHeightCm = uiState.userProfile.heightCm,
            onDismiss = { showPreferencesDialog = false },
            onSave = onUpdatePreferences
        )
    }

    if (showSleepDialog) {
        LogSleepDialog(
            initialHours = uiState.todaySleep?.durationHours ?: uiState.nutritionProfile.sleepGoalHours,
            initialQuality = uiState.todaySleep?.qualityRating ?: 4,
            onDismiss = { showSleepDialog = false },
            onSave = onLogSleep
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            currentWeightKg = uiState.userProfile.weightKg,
            onDismiss = { showWeightDialog = false },
            onSave = onLogBodyWeight
        )
    }
}

@Composable
private fun AffordableProteinCard(
    food: IndianFoodItem,
    onQuickLog: () -> Unit
) {
    val grams = food.defaultGrams
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SurfaceStroke),
        modifier = Modifier
            .width(178.dp)
            .clickable(onClick = onQuickLog)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonVoltContainer
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.0f", food.proteinFor(grams))}g PRO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeonVolt,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "~₹${food.approxInrPerServing}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = AmberFlame
                )
            }
            Text(
                text = food.name,
                style = MaterialTheme.typography.titleSmall,
                color = InkWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${grams}g • ${food.caloriesFor(grams)} kcal",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = CyberMint
            )
            Text(
                text = "Tap to log exact grams",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = InkMuted
            )
        }
    }
}

@Composable
private fun TodayFoodLogCard(
    logs: List<FoodLogEntry>,
    onAddClick: () -> Unit,
    onDelete: (Long) -> Unit
) {
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.LocalDining, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                Text(
                    text = "TODAY'S FOOD LOG (${logs.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonVolt
                )
            }
            OutlinedButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("+ Add", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Text(
                text = "No meals logged today yet. Tap \"Log Food\" or log directly from your Indian Diet Plan.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                logs.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.foodName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.mealSlot.shortLabel} • ${entry.quantityGrams}g • P ${entry.proteinGrams.roundToInt()}g • C ${entry.carbsGrams.roundToInt()}g • F ${entry.fatGrams.roundToInt()}g",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = InkSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${entry.calories} kcal",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NeonVolt
                                )
                                IconButton(
                                    onClick = { onDelete(entry.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete food entry",
                                        tint = InkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiDietPlanHeaderCard(
    uiState: NutritionUiState,
    onGenerateAiPlan: () -> Unit,
    onApplyOfflinePlan: () -> Unit,
    onEditPreferences: () -> Unit
) {
    val totalPlanCal = uiState.mealPlan.sumOf { it.calories }
    val totalPlanProt = uiState.mealPlan.sumOf { it.proteinGrams }
    val totalPlanCost = uiState.mealPlan.sumOf { it.approxInrCost }

    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INDIAN RUNNER DIET PLAN",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonVolt
                )
                Text(
                    text = "Plan Est: $totalPlanCal kcal • ${totalPlanProt.roundToInt()}g P • ~₹$totalPlanCost/day",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = InkWhite
                )
            }
            Text(
                text = "Edit Prefs",
                style = MaterialTheme.typography.labelMedium,
                color = CyberMint,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditPreferences)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onGenerateAiPlan,
                enabled = uiState.aiPlanState !is AiPlanUiState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonVolt,
                    contentColor = OnNeonDark
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("generate_ai_diet_plan_button")
            ) {
                if (uiState.aiPlanState is AiPlanUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = OnNeonDark,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate AI Plan", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onApplyOfflinePlan,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SurfaceStroke),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("offline_starter_plan_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh offline starter plan", tint = InkSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Offline", color = InkSecondary)
            }
        }

        when (val state = uiState.aiPlanState) {
            is AiPlanUiState.Success -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyberMintContainer,
                    border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CyberMint, modifier = Modifier.size(16.dp))
                        Text(text = state.coachNote, style = MaterialTheme.typography.bodySmall, color = InkWhite)
                    }
                }
            }
            is AiPlanUiState.Error -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonContainer,
                    border = BorderStroke(1.dp, CrimsonStop.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonStop, modifier = Modifier.size(16.dp))
                        Text(text = state.message, style = MaterialTheme.typography.bodySmall, color = InkWhite)
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun MealPlanSlotCard(
    meal: MealPlanItem,
    onLogMeal: () -> Unit,
    onCustomize: () -> Unit
) {
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonVoltContainer
                ) {
                    Text(
                        text = meal.mealSlot.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonVolt,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = meal.mealSlot.timingHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            Text(
                text = "~₹${meal.approxInrCost}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = AmberFlame
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = meal.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = meal.itemsWithGrams,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${meal.calories} kcal (est)",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = NeonVolt
            )
            Text(
                text = "P ${meal.proteinGrams.roundToInt()}g • C ${meal.carbsGrams.roundToInt()}g • F ${meal.fatGrams.roundToInt()}g",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = InkWhite
            )
        }

        if (meal.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = meal.notes,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onLogMeal,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonVoltContainer, contentColor = NeonVolt),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log Meal", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
            OutlinedButton(
                onClick = onCustomize,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SurfaceStroke),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Customize", color = InkSecondary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AiNutritionCoachChatCard(
    question: String,
    onQuestionChange: (String) -> Unit,
    chatState: AiCoachChatState,
    onAsk: (String) -> Unit
) {
    val quickPrompts = listOf(
        "Best budget Indian post-run protein?",
        "What to eat before a 5K morning run?",
        "How to hit my remaining protein today?"
    )

    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
            Text("ASK AI DIET COACH", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Get personalized Indian meal swaps, pre/post-run timing, and budget protein guidance.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { preset ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, SurfaceStroke),
                    modifier = Modifier.clickable { onAsk(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = onQuestionChange,
                placeholder = { Text("Ask about Indian diet, macros, recovery...") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonVolt,
                    unfocusedBorderColor = SurfaceStroke,
                    focusedTextColor = InkWhite,
                    unfocusedTextColor = InkWhite,
                    cursorColor = NeonVolt
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_coach_question_input")
            )
            Button(
                onClick = { onAsk(question) },
                enabled = question.isNotBlank() && chatState !is AiCoachChatState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_coach_send_button")
            ) {
                if (chatState is AiCoachChatState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnNeonDark, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send question to AI coach")
                }
            }
        }

        when (chatState) {
            is AiCoachChatState.Streaming -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = chatState.answer,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            is AiCoachChatState.Success -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "COACH RESPONSE (ESTIMATED GUIDANCE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberMint
                        )
                        Text(
                            text = chatState.answer,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkWhite
                        )
                    }
                }
            }
            is AiCoachChatState.Error -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonContainer,
                    border = BorderStroke(1.dp, CrimsonStop.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = chatState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkWhite,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun NutritionProfileSummaryCard(
    uiState: NutritionUiState,
    onEditClick: () -> Unit
) {
    val p = uiState.nutritionProfile
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("DIET PROFILE & ALLERGIES", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
            OutlinedButton(
                onClick = onEditClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Customize", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Age ${p.ageYears} • ${p.sex.label} • ${String.format(Locale.US, "%.1f", uiState.userProfile.weightKg)} kg • ${String.format(Locale.US, "%.0f", uiState.userProfile.heightCm)} cm",
            style = MaterialTheme.typography.bodyMedium,
            color = InkWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Goal: ${p.fitnessGoal.label}\nDiet: ${p.dietPreference.label} • Budget: ${p.budget.label} (${p.budget.dailyRangeLabel})",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Allergies excluded: ${if (p.allergies.isEmpty()) "None" else p.allergies.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = if (p.allergies.isEmpty()) InkMuted else AmberFlame
        )
        if (p.dislikedFoods.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dislikes: ${p.dislikedFoods}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AmberContainer,
            border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.35f))
        ) {
            Text(
                text = "All calorie and macro figures are estimates for general running fitness and are saved locally on your device. Consult a registered dietitian or physician for medical dietary needs.",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}
