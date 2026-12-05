package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BudgetFoodSwap
import com.example.model.CoachPreferences
import com.example.model.DietPreference
import com.example.model.DualOptionMeal
import com.example.model.FitnessGoal
import com.example.model.MealOptionDetail
import com.example.model.MealSlot
import com.example.model.WorkoutIntensity
import com.example.ui.theme.AmberFlame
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
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shows BOTH Vegetarian and Non-Vegetarian Indian meal options with exact gram quantities,
 * estimated calories, protein, INR cost, and one-tap logging.
 */
@Composable
fun DualDietPlanMealCard(
    meal: DualOptionMeal,
    defaultShowNonVeg: Boolean,
    onLogOption: (MealSlot, MealOptionDetail) -> Unit
) {
    var showNonVeg by remember(meal.mealSlot, defaultShowNonVeg) { mutableStateOf(defaultShowNonVeg) }
    val active = if (showNonVeg) meal.nonVegOption else meal.vegOption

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
                Surface(shape = RoundedCornerShape(8.dp), color = NeonVoltContainer) {
                    Text(
                        text = meal.mealSlot.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonVolt,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (meal.isAiGenerated) {
                    Surface(shape = RoundedCornerShape(8.dp), color = CyberMintContainer) {
                        Text(
                            text = "AI FRESH",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = CyberMint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Instant Veg / Non-Veg Dual Option Switcher
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianVoid)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (!showNonVeg) NeonVolt else ObsidianVoid)
                        .clickable { showNonVeg = false }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Veg",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (!showNonVeg) OnNeonDark else InkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (showNonVeg) AmberFlame else ObsidianVoid)
                        .clickable { showNonVeg = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Non-Veg",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (showNonVeg) OnNeonDark else InkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = active.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = active.itemsWithGrams,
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${active.calories} kcal • ${active.proteinGrams.roundToInt()}g Protein",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = NeonVolt
            )
            Text(
                text = "C ${active.carbsGrams.roundToInt()}g • F ${active.fatGrams.roundToInt()}g • ~₹${active.approxInrCost}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = AmberFlame
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = meal.timingTip,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onLogOption(meal.mealSlot, active) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonVoltContainer, contentColor = NeonVolt),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun MonthlyBudgetSwapsCard(
    monthlyBudgetInr: Int,
    dailyBudgetInr: Int,
    swaps: List<BudgetFoodSwap>,
    onEditBudgetClick: () -> Unit,
    onLogSwap: (BudgetFoodSwap) -> Unit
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
                Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = AmberFlame, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "MONTHLY BUDGET SWAPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonVolt
                    )
                    Text(
                        text = "Budget: ₹$monthlyBudgetInr / mo (~₹$dailyBudgetInr / day)",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = InkWhite
                    )
                }
            }
            OutlinedButton(
                onClick = onEditBudgetClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Adjust ₹", style = MaterialTheme.typography.labelSmall, color = AmberFlame)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            swaps.forEach { swap ->
                val saving = (swap.expensiveCostInr - swap.affordableCostInr).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, SurfaceStroke)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = CyberMint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Instead of ${swap.expensiveItem} (₹${swap.expensiveCostInr})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = NeonVoltContainer) {
                                Text(
                                    text = "SAVE ₹$saving",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NeonVolt,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = swap.affordableAlternative,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkWhite
                                )
                                Text(
                                    text = "${swap.exactGrams}g • ${swap.calories} kcal • ${swap.proteinGrams}g P • ~₹${swap.affordableCostInr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CyberMint
                                )
                            }
                            OutlinedButton(
                                onClick = { onLogSwap(swap) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+ Log", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                            }
                        }

                        Text(
                            text = swap.whyItWorks,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachPreferencesDialog(
    currentGoal: FitnessGoal,
    currentDiet: DietPreference,
    currentPrefs: CoachPreferences,
    onDismiss: () -> Unit,
    onSave: (FitnessGoal, DietPreference, WorkoutIntensity, Int, Boolean) -> Unit
) {
    var goal by remember { mutableStateOf(currentGoal) }
    var diet by remember { mutableStateOf(currentDiet) }
    var intensity by remember { mutableStateOf(currentPrefs.workoutIntensity) }
    var monthlyBudget by remember { mutableIntStateOf(currentPrefs.monthlyFoodBudgetInr) }
    var aiEnabled by remember { mutableStateOf(currentPrefs.aiAssistanceEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Customize Fitness Coach", style = MaterialTheme.typography.titleLarge, color = InkWhite) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("TRAINING & BODY GOAL", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessGoal.entries.forEach { g ->
                        FilterChip(
                            selected = goal == g,
                            onClick = { goal = g },
                            label = {
                                Text(
                                    when (g) {
                                        FitnessGoal.FAT_LOSS -> "Fat Loss"
                                        FitnessGoal.LEAN_MUSCLE -> "Muscle Gain"
                                        FitnessGoal.ENDURANCE_PERFORMANCE -> "Stamina"
                                        FitnessGoal.MAINTENANCE -> "Balanced"
                                    }
                                )
                            },
                            colors = coachChipColors()
                        )
                    }
                }

                Text("DEFAULT INDIAN DIET PREFERENCE", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DietPreference.entries.forEach { d ->
                        FilterChip(
                            selected = diet == d,
                            onClick = { diet = d },
                            label = { Text(d.label) },
                            colors = coachChipColors()
                        )
                    }
                }

                Text("WORKOUT INTENSITY", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkoutIntensity.entries.forEach { w ->
                        FilterChip(
                            selected = intensity == w,
                            onClick = { intensity = w },
                            label = { Text(w.label) },
                            colors = coachChipColors()
                        )
                    }
                }
                Text(intensity.subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)

                Text(
                    text = "MONTHLY FOOD BUDGET: ₹$monthlyBudget (~₹${monthlyBudget / 30}/day)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = AmberFlame
                )
                Slider(
                    value = monthlyBudget.toFloat(),
                    onValueChange = { monthlyBudget = ((it / 500f).roundToInt() * 500).coerceIn(3000, 15000) },
                    valueRange = 3000f..15000f,
                    steps = 23,
                    colors = SliderDefaults.colors(thumbColor = NeonVolt, activeTrackColor = NeonVolt)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianVoid)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional AI Coach Assistance", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                        Text(
                            text = "Offline rule-based coach always works. Enable AI for custom fresh recipes & deep reports.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = aiEnabled,
                        onCheckedChange = { aiEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OnNeonDark, checkedTrackColor = NeonVolt)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(goal, diet, intensity, monthlyBudget, aiEnabled)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                modifier = Modifier.testTag("save_coach_preferences_button")
            ) {
                Text("Save Settings", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

@Composable
private fun coachChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianVoid,
    labelColor = InkSecondary,
    selectedContainerColor = NeonVoltContainer,
    selectedLabelColor = NeonVolt
)
