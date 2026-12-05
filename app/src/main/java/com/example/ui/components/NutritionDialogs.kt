package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BiologicalSex
import com.example.model.CommonAllergens
import com.example.model.DietBudget
import com.example.model.DietPreference
import com.example.model.FitnessGoal
import com.example.model.IndianFoodCatalog
import com.example.model.IndianFoodItem
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.NutritionProfile
import com.example.ui.theme.CyberMint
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

@Composable
fun AddFoodDialog(
    dietPreference: DietPreference,
    allergies: Set<String>,
    initialFood: IndianFoodItem? = null,
    onDismiss: () -> Unit,
    onLogCatalogFood: (IndianFoodItem, Int, MealSlot) -> Unit,
    onLogCustomFood: (String, Int, Int, Double, Double, Double, MealSlot) -> Unit
) {
    var isCustomTab by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var highProteinOnly by remember { mutableStateOf(false) }
    var selectedSlot by remember { mutableStateOf(MealSlot.LUNCH) }
    var selectedFood by remember { mutableStateOf(initialFood) }
    var gramsText by remember(initialFood) { mutableStateOf((initialFood?.defaultGrams ?: 100).toString()) }

    // Custom entry fields
    var customName by remember { mutableStateOf("") }
    var customGrams by remember { mutableStateOf("150") }
    var customCal by remember { mutableStateOf("250") }
    var customProt by remember { mutableStateOf("15") }
    var customCarb by remember { mutableStateOf("30") }
    var customFat by remember { mutableStateOf("6") }

    val filteredFoods = remember(searchQuery, highProteinOnly, dietPreference, allergies) {
        IndianFoodCatalog.ALL_FOODS.filter { item ->
            val matchesCompat = item.isCompatibleWith(dietPreference, allergies)
            val matchesProtein = !highProteinOnly || item.isHighProtein
            val matchesQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.hindiHint.contains(searchQuery, ignoreCase = true)
            matchesCompat && matchesProtein && matchesQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        titleContentColor = InkWhite,
        textContentColor = InkSecondary,
        title = {
            Column {
                Text("Log Food Intake", style = MaterialTheme.typography.titleLarge, color = InkWhite)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isCustomTab,
                        onClick = { isCustomTab = false },
                        label = { Text("Indian Foods") },
                        colors = neonChipColors()
                    )
                    FilterChip(
                        selected = isCustomTab,
                        onClick = { isCustomTab = true },
                        label = { Text("Custom Entry") },
                        colors = neonChipColors()
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Meal Slot Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = neonChipColors()
                        )
                    }
                }

                if (!isCustomTab) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search soya, paneer, dal, eggs, roti...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonVolt) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = highProteinOnly,
                            onClick = { highProteinOnly = !highProteinOnly },
                            label = { Text("High-Protein Only") },
                            colors = neonChipColors()
                        )
                    }

                    if (selectedFood != null) {
                        val item = selectedFood!!
                        val grams = gramsText.toIntOrNull()?.coerceIn(5, 2000) ?: item.defaultGrams
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianVoid,
                            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = InkWhite)
                                        Text(item.hindiHint, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    TextButton(onClick = { selectedFood = null }) {
                                        Text("Change", color = CyberMint)
                                    }
                                }
                                OutlinedTextField(
                                    value = gramsText,
                                    onValueChange = { gramsText = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Quantity (grams)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = darkFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(50, 100, 150, 200).forEach { g ->
                                        FilterChip(
                                            selected = grams == g,
                                            onClick = { gramsText = g.toString() },
                                            label = { Text("${g}g") },
                                            colors = neonChipColors()
                                        )
                                    }
                                }
                                Text(
                                    text = "Est: ${item.caloriesFor(grams)} kcal • P ${String.format(Locale.US, "%.1f", item.proteinFor(grams))}g • C ${String.format(Locale.US, "%.1f", item.carbsFor(grams))}g • F ${String.format(Locale.US, "%.1f", item.fatFor(grams))}g",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = NeonVolt
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredFoods, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ElevatedCardHigh,
                                    border = BorderStroke(1.dp, SurfaceStroke),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedFood = item
                                            gramsText = item.defaultGrams.toString()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.bodyMedium, color = InkWhite)
                                            Text(
                                                text = "${item.defaultGrams}g • ~₹${item.approxInrPerServing} • ${item.hindiHint}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${item.caloriesFor(item.defaultGrams)} kcal",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = NeonVolt
                                            )
                                            Text(
                                                text = "${String.format(Locale.US, "%.1f", item.proteinFor(item.defaultGrams))}g P",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = CyberMint
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Food / Dish Name") },
                            placeholder = { Text("e.g. Homemade Dal Chawal") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customGrams,
                                onValueChange = { customGrams = it.filter(Char::isDigit).take(4) },
                                label = { Text("Grams") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customCal,
                                onValueChange = { customCal = it.filter(Char::isDigit).take(4) },
                                label = { Text("Calories") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customProt,
                                onValueChange = { customProt = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Protein (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customCarb,
                                onValueChange = { customCarb = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Carbs (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customFat,
                                onValueChange = { customFat = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Fat (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isCustomTab) {
                        val food = selectedFood ?: return@Button
                        val g = gramsText.toIntOrNull()?.coerceIn(5, 2000) ?: food.defaultGrams
                        onLogCatalogFood(food, g, selectedSlot)
                        onDismiss()
                    } else {
                        onLogCustomFood(
                            customName,
                            customGrams.toIntOrNull() ?: 150,
                            customCal.toIntOrNull() ?: 250,
                            customProt.toDoubleOrNull() ?: 10.0,
                            customCarb.toDoubleOrNull() ?: 30.0,
                            customFat.toDoubleOrNull() ?: 6.0,
                            selectedSlot
                        )
                        onDismiss()
                    }
                },
                enabled = isCustomTab || selectedFood != null,
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                modifier = Modifier.testTag("confirm_log_food_button")
            ) {
                Text("Log Food", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        }
    )
}

@Composable
fun CustomizeMealDialog(
    meal: MealPlanItem,
    onDismiss: () -> Unit,
    onSave: (MealPlanItem) -> Unit
) {
    var title by remember { mutableStateOf(meal.title) }
    var items by remember { mutableStateOf(meal.itemsWithGrams) }
    var calories by remember { mutableStateOf(meal.calories.toString()) }
    var protein by remember { mutableStateOf(String.format(Locale.US, "%.1f", meal.proteinGrams)) }
    var carbs by remember { mutableStateOf(String.format(Locale.US, "%.1f", meal.carbsGrams)) }
    var fat by remember { mutableStateOf(String.format(Locale.US, "%.1f", meal.fatGrams)) }
    var cost by remember { mutableStateOf(meal.approxInrCost.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text("Customize ${meal.mealSlot.label}", style = MaterialTheme.typography.titleLarge, color = InkWhite)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Meal Name") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = items,
                    onValueChange = { items = it },
                    label = { Text("Ingredients & Exact Grams") },
                    minLines = 2,
                    maxLines = 4,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter(Char::isDigit).take(4) },
                        label = { Text("Kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cost,
                        onValueChange = { cost = it.filter(Char::isDigit).take(4) },
                        label = { Text("Est ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Prot (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Carb (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        meal.copy(
                            title = title.trim().ifEmpty { meal.title },
                            itemsWithGrams = items.trim().ifEmpty { meal.itemsWithGrams },
                            calories = calories.toIntOrNull()?.coerceIn(50, 2500) ?: meal.calories,
                            proteinGrams = protein.toDoubleOrNull()?.coerceIn(0.0, 180.0) ?: meal.proteinGrams,
                            carbsGrams = carbs.toDoubleOrNull()?.coerceIn(0.0, 350.0) ?: meal.carbsGrams,
                            fatGrams = fat.toDoubleOrNull()?.coerceIn(0.0, 120.0) ?: meal.fatGrams,
                            approxInrCost = cost.toIntOrNull()?.coerceIn(5, 1000) ?: meal.approxInrCost,
                            notes = "Customized by you • Saved offline",
                            isAiGenerated = false
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark)
            ) {
                Text("Save Meal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionPreferencesDialog(
    currentProfile: NutritionProfile,
    currentWeightKg: Double,
    currentHeightCm: Double,
    onDismiss: () -> Unit,
    onSave: (NutritionProfile, Double, Double) -> Unit
) {
    var ageText by remember { mutableStateOf(currentProfile.ageYears.toString()) }
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }
    var heightText by remember { mutableStateOf(String.format(Locale.US, "%.0f", currentHeightCm)) }
    var sex by remember { mutableStateOf(currentProfile.sex) }
    var goal by remember { mutableStateOf(currentProfile.fitnessGoal) }
    var diet by remember { mutableStateOf(currentProfile.dietPreference) }
    var budget by remember { mutableStateOf(currentProfile.budget) }
    var allergies by remember { mutableStateOf(currentProfile.allergies) }
    var dislikes by remember { mutableStateOf(currentProfile.dislikedFoods) }
    var sleepGoal by remember { mutableDoubleStateOf(currentProfile.sleepGoalHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text("Nutrition Profile & Allergies", style = MaterialTheme.typography.titleLarge, color = InkWhite)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Weight kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Height cm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("BIOLOGICAL SEX (FOR BMR)", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BiologicalSex.entries.forEach { option ->
                        FilterChip(
                            selected = sex == option,
                            onClick = { sex = option },
                            label = { Text(option.label) },
                            colors = neonChipColors()
                        )
                    }
                }

                Text("FITNESS GOAL", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessGoal.entries.forEach { g ->
                        FilterChip(
                            selected = goal == g,
                            onClick = { goal = g },
                            label = { Text(g.shortLabel) },
                            colors = neonChipColors()
                        )
                    }
                }

                Text("DIET PREFERENCE", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DietPreference.entries.forEach { d ->
                        FilterChip(
                            selected = diet == d,
                            onClick = { diet = d },
                            label = { Text(d.label) },
                            colors = neonChipColors()
                        )
                    }
                }

                Text("DAILY BUDGET TIER", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DietBudget.entries.forEach { b ->
                        FilterChip(
                            selected = budget == b,
                            onClick = { budget = b },
                            label = { Text("${b.label} (${b.dailyRangeLabel})") },
                            colors = neonChipColors()
                        )
                    }
                }

                Text("ALLERGIES (STRICTLY EXCLUDED)", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommonAllergens.ALL.forEach { allergen ->
                        val active = allergen in allergies
                        FilterChip(
                            selected = active,
                            onClick = {
                                allergies = if (active) allergies - allergen else allergies + allergen
                            },
                            leadingIcon = if (active) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(allergen) },
                            colors = neonChipColors()
                        )
                    }
                }

                OutlinedTextField(
                    value = dislikes,
                    onValueChange = { dislikes = it },
                    label = { Text("Disliked Foods / Custom Notes") },
                    placeholder = { Text("e.g. bitter gourd, mushrooms, spicy curry") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "SLEEP GOAL: ${String.format(Locale.US, "%.1f", sleepGoal)} hours",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonVolt
                )
                Slider(
                    value = sleepGoal.toFloat(),
                    onValueChange = { sleepGoal = ((it * 2).toInt() / 2.0) },
                    valueRange = 6f..10f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = NeonVolt, activeTrackColor = NeonVolt)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = NutritionProfile(
                        ageYears = ageText.toIntOrNull()?.coerceIn(16, 85) ?: currentProfile.ageYears,
                        sex = sex,
                        fitnessGoal = goal,
                        dietPreference = diet,
                        budget = budget,
                        allergies = allergies,
                        dislikedFoods = dislikes.trim(),
                        sleepGoalHours = sleepGoal
                    )
                    onSave(
                        updated,
                        weightText.toDoubleOrNull()?.coerceIn(30.0, 220.0) ?: currentWeightKg,
                        heightText.toDoubleOrNull()?.coerceIn(110.0, 230.0) ?: currentHeightCm
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                modifier = Modifier.testTag("save_nutrition_preferences_button")
            ) {
                Text("Save Profile", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

@Composable
fun LogSleepDialog(
    initialHours: Double,
    initialQuality: Int,
    onDismiss: () -> Unit,
    onSave: (Double, Int, String) -> Unit
) {
    var hours by remember { mutableDoubleStateOf(initialHours) }
    var quality by remember { mutableIntStateOf(initialQuality) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Log Last Night's Sleep", style = MaterialTheme.typography.titleLarge, color = InkWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Duration: ${String.format(Locale.US, "%.1f", hours)} hours",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = NeonVolt
                )
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { hours = ((it * 2).toInt() / 2.0) },
                    valueRange = 3f..12f,
                    steps = 17,
                    colors = SliderDefaults.colors(thumbColor = NeonVolt, activeTrackColor = NeonVolt)
                )
                Text("Sleep Quality (1 = Poor, 5 = Deep Recovery)", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { rating ->
                        FilterChip(
                            selected = quality == rating,
                            onClick = { quality = rating },
                            label = { Text("$rating") },
                            colors = neonChipColors()
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Recovery note (optional)") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(hours, quality, note)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark)
            ) {
                Text("Save Sleep", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

@Composable
fun LogWeightDialog(
    currentWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Log Body Weight", style = MaterialTheme.typography.titleLarge, color = InkWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Updating your weight also syncs your running calorie burn and daily nutrition targets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Body Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toDoubleOrNull()?.coerceIn(30.0, 220.0) ?: return@Button
                    onSave(w)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark)
            ) {
                Text("Save Weight", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

@Composable
private fun neonChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianVoid,
    labelColor = InkSecondary,
    selectedContainerColor = NeonVoltContainer,
    selectedLabelColor = NeonVolt,
    selectedLeadingIconColor = NeonVolt
)

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonVolt,
    unfocusedBorderColor = SurfaceStroke,
    focusedLabelColor = NeonVolt,
    unfocusedLabelColor = InkMuted,
    focusedTextColor = InkWhite,
    unfocusedTextColor = InkWhite,
    cursorColor = NeonVolt
)
