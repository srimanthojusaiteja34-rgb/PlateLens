package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConfidenceLevel
import com.example.data.DailyNutritionTotals
import com.example.data.FoodAnalysisItem
import com.example.data.MealEntry
import com.example.data.MealType
import com.example.data.NutritionSource
import com.example.data.UserProfile
import com.example.data.formatDateDisplay
import com.example.data.formatKcal
import com.example.data.formatMacro
import com.example.ui.theme.MacroCarbsColor
import com.example.ui.theme.MacroFatColor
import com.example.ui.theme.MacroFiberColor
import com.example.ui.theme.MacroProteinColor
import com.example.ui.theme.MacroSugarColor
import com.example.ui.theme.SaffronSoft
import com.example.ui.theme.SaffronTerracotta
import com.example.ui.theme.TurmericAmber
import com.example.ui.theme.TurmericSoft
import java.util.Locale

@Composable
fun DateSelectorRow(
    dateKey: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("date_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous day",
                )
            }
            Column(
                modifier = Modifier
                    .clickable(onClick = onToday)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("date_label_button"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = formatDateDisplay(dateKey),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = dateKey,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier.testTag("date_next_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next day",
                )
            }
        }
    }
}

@Composable
fun CalorieArcCard(
    totals: DailyNutritionTotals,
    profile: UserProfile,
    onEditGoals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val goal = profile.calorieGoal.coerceAtLeast(1.0)
    val progress = (totals.calories / goal).toFloat().coerceIn(0f, 1.3f)
    val animatedSweep by animateFloatAsState(
        targetValue = (progress.coerceAtMost(1f)) * 250f,
        animationSpec = spring(stiffness = 220f),
        label = "calorie_arc_sweep",
    )
    val remaining = (goal - totals.calories).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = if (totals.calories > goal) SaffronTerracotta else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Daily Energy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${totals.mealCount} dish(es) logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onEditGoals,
                    modifier = Modifier.testTag("edit_goals_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Targets")
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    val strokeWidth = 16.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 145f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = activeColor,
                        startAngle = 145f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${totals.calories.toInt()}",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "of ${goal.toInt()} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (remaining >= 0) MaterialTheme.colorScheme.primaryContainer else SaffronSoft,
                    ) {
                        Text(
                            text = if (remaining >= 0) "$remaining left" else "${-remaining} over",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remaining >= 0) MaterialTheme.colorScheme.onPrimaryContainer else SaffronTerracotta,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Primary macros row: Protein, Carbs, Fat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MacroProgressColumn(
                    label = "Protein",
                    current = totals.proteinG,
                    goal = profile.proteinGoalG,
                    color = MacroProteinColor,
                    modifier = Modifier.weight(1f),
                )
                MacroProgressColumn(
                    label = "Carbs",
                    current = totals.carbsG,
                    goal = profile.carbsGoalG,
                    color = MacroCarbsColor,
                    modifier = Modifier.weight(1f),
                )
                MacroProgressColumn(
                    label = "Fat",
                    current = totals.fatG,
                    goal = profile.fatGoalG,
                    color = MacroFatColor,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Secondary nutrients row: Fiber & Sugar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MacroProgressColumn(
                    label = "Fiber",
                    current = totals.fiberG,
                    goal = profile.fiberGoalG,
                    color = MacroFiberColor,
                    modifier = Modifier.weight(1f),
                )
                MacroProgressColumn(
                    label = "Sugar",
                    current = totals.sugarG,
                    goal = profile.sugarLimitG,
                    color = MacroSugarColor,
                    subtitlePrefix = "limit ",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MacroProgressColumn(
    label: String,
    current: Double,
    goal: Double,
    color: Color,
    modifier: Modifier = Modifier,
    subtitlePrefix: String = "",
) {
    val ratio = if (goal <= 0.0) 0f else (current / goal).toFloat().coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMacro(current),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "$subtitlePrefix${goal.toInt()}g",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SourceBadge(
    source: NutritionSource,
    modifier: Modifier = Modifier,
) {
    val (container, content, icon) = when (source) {
        NutritionSource.OPEN_FOOD_FACTS -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Outlined.Verified,
        )
        NutritionSource.AI_ESTIMATE -> Triple(
            TurmericSoft,
            Color(0xFF6B4700),
            Icons.Outlined.AutoAwesome,
        )
        NutritionSource.USER_EDITED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.Edit,
        )
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
            Text(text = source.label, style = MaterialTheme.typography.labelSmall, color = content)
        }
    }
}

@Composable
fun ConfidenceBadge(
    confidence: ConfidenceLevel,
    modifier: Modifier = Modifier,
) {
    val (container, content, icon) = when (confidence) {
        ConfidenceLevel.HIGH -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.CheckCircle,
        )
        ConfidenceLevel.MEDIUM -> Triple(
            TurmericSoft,
            Color(0xFF6B4700),
            Icons.Rounded.WarningAmber,
        )
        ConfidenceLevel.LOW -> Triple(
            SaffronSoft,
            Color(0xFF7B2B0D),
            Icons.Rounded.WarningAmber,
        )
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
            Text(
                text = "${confidence.label} conf.",
                style = MaterialTheme.typography.labelSmall,
                color = content,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealEntryCard(
    meal: MealEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("meal_entry_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meal.foodName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${meal.cuisine} • ${meal.portionLabel} (${meal.servingWeightG.toInt()} g)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${meal.calories.toInt()}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NutrientChip("P ${formatMacro(meal.proteinG)}", MacroProteinColor)
                NutrientChip("C ${formatMacro(meal.carbsG)}", MacroCarbsColor)
                NutrientChip("F ${formatMacro(meal.fatG)}", MacroFatColor)
                NutrientChip("Fib ${formatMacro(meal.fiberG)}", MacroFiberColor)
                NutrientChip("Sug ${formatMacro(meal.sugarG)}", MacroSugarColor)
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceBadge(meal.sourceEnum)
                    ConfidenceBadge(meal.confidenceEnum)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_meal_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit ${meal.foodName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_meal_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${meal.foodName}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NutrientChip(label: String, dotColor: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditFoodAnalysisSheet(
    item: FoodAnalysisItem,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (FoodAnalysisItem) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(item.localId) { mutableStateOf(item.foodName) }
    var cuisine by remember(item.localId) { mutableStateOf(item.cuisine) }
    var portionLabel by remember(item.localId) { mutableStateOf(item.portionLabel) }
    var baseWeightText by remember(item.localId) {
        mutableStateOf(item.baseServingWeightG.toInt().toString())
    }
    var multiplier by remember(item.localId) { mutableDoubleStateOf(item.portionMultiplier) }
    var selectedMealType by remember(item.localId) { mutableStateOf(item.selectedMealType) }
    var caloriesText by remember(item.localId) { mutableStateOf(item.baseCalories?.toInt()?.toString() ?: "") }
    var proteinText by remember(item.localId) { mutableStateOf(item.baseProteinG?.let { formatNum(it) } ?: "") }
    var carbsText by remember(item.localId) { mutableStateOf(item.baseCarbsG?.let { formatNum(it) } ?: "") }
    var fatText by remember(item.localId) { mutableStateOf(item.baseFatG?.let { formatNum(it) } ?: "") }
    var fiberText by remember(item.localId) { mutableStateOf(item.baseFiberG?.let { formatNum(it) } ?: "") }
    var sugarText by remember(item.localId) { mutableStateOf(item.baseSugarG?.let { formatNum(it) } ?: "") }

    val parsedWeight = baseWeightText.toDoubleOrNull()?.coerceIn(1.0, 10000.0) ?: item.baseServingWeightG
    val previewKcal = caloriesText.toDoubleOrNull()?.times(multiplier)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Verify & Adjust Dish",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SourceBadge(item.source)
                ConfidenceBadge(item.confidence)
            }

            if (item.confidenceReason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = item.confidenceReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Dish Name (correct if needed)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_food_name_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cuisine,
                    onValueChange = { cuisine = it },
                    label = { Text("Cuisine / Origin") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = baseWeightText,
                    onValueChange = { baseWeightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("1x Weight (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = portionLabel,
                onValueChange = { portionLabel = it },
                label = { Text("Serving Description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Portion scaler
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Portion Size",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.2f", multiplier)}x  •  ${(parsedWeight * multiplier).toInt()} g  •  ${formatKcal(previewKcal)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { multiplier = (multiplier - 0.25).coerceAtLeast(0.25) },
                            modifier = Modifier.testTag("portion_decrease_button"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease portion")
                        }
                        Slider(
                            value = multiplier.toFloat().coerceIn(0.25f, 4f),
                            onValueChange = {
                                multiplier = (Math.round(it * 4f) / 4.0).coerceIn(0.25, 4.0)
                            },
                            valueRange = 0.25f..4f,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { multiplier = (multiplier + 0.25).coerceAtMost(10.0) },
                            modifier = Modifier.testTag("portion_increase_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase portion")
                        }
                    }
                }
            }

            // Meal slot selector
            Text("Meal Slot", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { mealType ->
                    FilterChip(
                        selected = selectedMealType == mealType,
                        onClick = { selectedMealType = mealType },
                        label = { Text(mealType.label) },
                    )
                }
            }

            Text("Base Nutrition (1x serving) — blank if unavailable", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientInputField("kcal", caloriesText, { caloriesText = it }, Modifier.weight(1f))
                NutrientInputField("Protein g", proteinText, { proteinText = it }, Modifier.weight(1f))
                NutrientInputField("Carbs g", carbsText, { carbsText = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientInputField("Fat g", fatText, { fatText = it }, Modifier.weight(1f))
                NutrientInputField("Fiber g", fiberText, { fiberText = it }, Modifier.weight(1f))
                NutrientInputField("Sugar g", sugarText, { sugarText = it }, Modifier.weight(1f))
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val edited = item.copy(
                        foodName = name.trim().ifEmpty { item.foodName },
                        cuisine = cuisine.trim().ifEmpty { "Global" },
                        portionLabel = portionLabel.trim().ifEmpty { "1 serving" },
                        baseServingWeightG = parsedWeight,
                        portionMultiplier = multiplier,
                        selectedMealType = selectedMealType,
                        baseCalories = caloriesText.toDoubleOrNull(),
                        baseProteinG = proteinText.toDoubleOrNull(),
                        baseCarbsG = carbsText.toDoubleOrNull(),
                        baseFatG = fatText.toDoubleOrNull(),
                        baseFiberG = fiberText.toDoubleOrNull(),
                        baseSugarG = sugarText.toDoubleOrNull(),
                    )
                    onConfirm(edited)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_edit_food_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(confirmLabel)
            }
        }
    }
}

@Composable
private fun NutrientInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditExistingMealSheet(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onSave: (MealEntry) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val baseMult = meal.portionMultiplier.coerceAtLeast(0.1)
    var name by remember(meal.id) { mutableStateOf(meal.foodName) }
    var cuisine by remember(meal.id) { mutableStateOf(meal.cuisine) }
    var portionLabel by remember(meal.id) { mutableStateOf(meal.portionLabel) }
    var mealType by remember(meal.id) { mutableStateOf(meal.mealTypeEnum) }
    var multiplier by remember(meal.id) { mutableDoubleStateOf(meal.portionMultiplier) }
    var baseWeight by remember(meal.id) { mutableStateOf((meal.servingWeightG / baseMult).toInt().toString()) }
    var baseCal by remember(meal.id) { mutableStateOf((meal.calories / baseMult).toInt().toString()) }
    var baseProt by remember(meal.id) { mutableStateOf(formatNum(meal.proteinG / baseMult)) }
    var baseCarb by remember(meal.id) { mutableStateOf(formatNum(meal.carbsG / baseMult)) }
    var baseFat by remember(meal.id) { mutableStateOf(formatNum(meal.fatG / baseMult)) }
    var baseFib by remember(meal.id) { mutableStateOf(formatNum(meal.fiberG / baseMult)) }
    var baseSug by remember(meal.id) { mutableStateOf(formatNum(meal.sugarG / baseMult)) }

    val w = (baseWeight.toDoubleOrNull() ?: 100.0).coerceIn(1.0, 10000.0)
    val scaledCal = (baseCal.toDoubleOrNull() ?: 0.0) * multiplier

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Logged Meal", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Dish Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cuisine,
                    onValueChange = { cuisine = it },
                    label = { Text("Cuisine") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = baseWeight,
                    onValueChange = { baseWeight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("1x Weight (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = portionLabel,
                onValueChange = { portionLabel = it },
                label = { Text("Serving Description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Portion: ${String.format(Locale.US, "%.2f", multiplier)}x (${(w * multiplier).toInt()} g • ${scaledCal.toInt()} kcal)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Slider(
                        value = multiplier.toFloat().coerceIn(0.25f, 4f),
                        onValueChange = { multiplier = (Math.round(it * 4f) / 4.0).coerceIn(0.25, 4.0) },
                        valueRange = 0.25f..4f,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { slot ->
                    FilterChip(
                        selected = mealType == slot,
                        onClick = { mealType = slot },
                        label = { Text(slot.label) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientInputField("1x kcal", baseCal, { baseCal = it }, Modifier.weight(1f))
                NutrientInputField("1x Prot", baseProt, { baseProt = it }, Modifier.weight(1f))
                NutrientInputField("1x Carbs", baseCarb, { baseCarb = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutrientInputField("1x Fat", baseFat, { baseFat = it }, Modifier.weight(1f))
                NutrientInputField("1x Fiber", baseFib, { baseFib = it }, Modifier.weight(1f))
                NutrientInputField("1x Sugar", baseSug, { baseSug = it }, Modifier.weight(1f))
            }
            Button(
                onClick = {
                    val updated = meal.copy(
                        foodName = name.trim().ifEmpty { meal.foodName },
                        cuisine = cuisine.trim().ifEmpty { meal.cuisine },
                        portionLabel = portionLabel.trim().ifEmpty { meal.portionLabel },
                        mealType = mealType.name,
                        portionMultiplier = multiplier,
                        servingWeightG = (w * multiplier).coerceIn(1.0, 10000.0),
                        calories = ((baseCal.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 15000.0),
                        proteinG = ((baseProt.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 1000.0),
                        carbsG = ((baseCarb.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 2000.0),
                        fatG = ((baseFat.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 1000.0),
                        fiberG = ((baseFib.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 500.0),
                        sugarG = ((baseSug.toDoubleOrNull() ?: 0.0) * multiplier).coerceIn(0.0, 1000.0),
                        source = NutritionSource.USER_EDITED.name,
                    )
                    onSave(updated)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Save Changes")
            }
        }
    }
}

@Composable
fun DailyGoalsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, Double, Double, Double, Double) -> Unit,
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var calories by remember { mutableStateOf(profile.calorieGoal.toInt().toString()) }
    var protein by remember { mutableStateOf(profile.proteinGoalG.toInt().toString()) }
    var carbs by remember { mutableStateOf(profile.carbsGoalG.toInt().toString()) }
    var fat by remember { mutableStateOf(profile.fatGoalG.toInt().toString()) }
    var fiber by remember { mutableStateOf(profile.fiberGoalG.toInt().toString()) }
    var sugar by remember { mutableStateOf(profile.sugarLimitG.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Nutrition Targets", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NutrientInputField("Calories", calories, { calories = it }, Modifier.weight(1f))
                    NutrientInputField("Protein g", protein, { protein = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NutrientInputField("Carbs g", carbs, { carbs = it }, Modifier.weight(1f))
                    NutrientInputField("Fat g", fat, { fat = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NutrientInputField("Fiber g", fiber, { fiber = it }, Modifier.weight(1f))
                    NutrientInputField("Sugar limit", sugar, { sugar = it }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        displayName.ifBlank { profile.displayName },
                        calories.toDoubleOrNull() ?: profile.calorieGoal,
                        protein.toDoubleOrNull() ?: profile.proteinGoalG,
                        carbs.toDoubleOrNull() ?: profile.carbsGoalG,
                        fat.toDoubleOrNull() ?: profile.fatGoalG,
                        fiber.toDoubleOrNull() ?: profile.fiberGoalG,
                        sugar.toDoubleOrNull() ?: profile.sugarLimitG,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text("Save Targets")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.US, "%.1f", value)
