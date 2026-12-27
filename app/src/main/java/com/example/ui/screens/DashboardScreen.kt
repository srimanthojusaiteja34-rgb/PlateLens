package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DailyNutritionTotals
import com.example.data.MealEntry
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatDateDisplay
import com.example.ui.components.CalorieArcCard
import com.example.ui.components.DailyGoalsDialog
import com.example.ui.components.DateSelectorRow
import com.example.ui.components.EditExistingMealSheet
import com.example.ui.components.MealEntryCard
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.SaffronTerracotta

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile>,
    mealsState: UiState<List<MealEntry>>,
    totals: DailyNutritionTotals,
    selectedDateKey: String,
    onShiftDate: (Int) -> Unit,
    onResetToToday: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenSearch: () -> Unit,
    onUpdateMeal: (String, MealEntry) -> Unit,
    onDeleteMeal: (String, String) -> Unit,
    onSaveGoals: (String, Double, Double, Double, Double, Double, Double) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val allMeals = (mealsState as? UiState.Success)?.data.orEmpty()
    val dayMeals = remember(allMeals, selectedDateKey) {
        allMeals.filter { it.dateKey == selectedDateKey }
    }

    var showGoalsDialog by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }

    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_scan_banner_1798360844206)
    } else null

    val previewEmpty = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_diary_1798360843892)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PlateLens",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "Hello, ${profile.displayName.substringBefore(' ')}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Hero Scan Banner Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(onClick = onOpenScan)
                        .testTag("hero_scan_banner"),
                    shape = RoundedCornerShape(26.dp),
                    color = BotanicalEmerald,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = R.drawable.img_scan_banner_1798360844206,
                            contentDescription = "Fresh culinary ingredients banner",
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xE8176345),
                                        0.55f to Color(0xC2176345),
                                        1.0f to Color(0x22176345),
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(0.68f)) {
                                Text(
                                    text = "Snap any meal",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFFFBF8F3),
                                )
                                Text(
                                    text = "Detects multiple dishes from any world cuisine in one shot.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE5EEE8),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SaffronTerracotta,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CameraAlt,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Scan Meal",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x33FFFFFF),
                                    modifier = Modifier
                                        .clickable(onClick = onOpenSearch)
                                        .testTag("quick_search_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Search",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Date selector
            item {
                DateSelectorRow(
                    dateKey = selectedDateKey,
                    onPreviousDay = { onShiftDate(-1) },
                    onNextDay = { onShiftDate(1) },
                    onToday = onResetToToday,
                )
            }

            // Daily Energy & Macro Breakdown Card
            item {
                CalorieArcCard(
                    totals = totals,
                    profile = profile,
                    onEditGoals = { showGoalsDialog = true },
                )
            }

            // Cuisines Explored Today
            if (totals.cuisinesLogged.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "World Cuisines Logged",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                totals.cuisinesLogged.forEach { cuisine ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = cuisine,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Meals section header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${formatDateDisplay(selectedDateKey)} Meals",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${dayMeals.size} item(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (mealsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = mealsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                else -> {
                    if (dayMeals.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    AsyncImage(
                                        model = R.drawable.img_empty_diary_1798360843892,
                                        contentDescription = "Empty ceramic plate illustration",
                                        placeholder = previewEmpty,
                                        error = previewEmpty,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Nothing logged yet",
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Scan biryani, dosa, sushi, tacos, street food, or search global packaged foods.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Button(
                                        onClick = onOpenScan,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text("Scan Your First Dish")
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        items(dayMeals, key = { it.id }) { meal ->
                            MealEntryCard(
                                meal = meal,
                                onEdit = { editingMeal = meal },
                                onDelete = { onDeleteMeal(meal.id, meal.foodName) },
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    if (showGoalsDialog) {
        DailyGoalsDialog(
            profile = profile,
            onDismiss = { showGoalsDialog = false },
            onSave = { name, cal, prot, carb, fat, fib, sug ->
                onSaveGoals(name, cal, prot, carb, fat, fib, sug)
                showGoalsDialog = false
            },
        )
    }

    editingMeal?.let { meal ->
        EditExistingMealSheet(
            meal = meal,
            onDismiss = { editingMeal = null },
            onSave = { updated ->
                onUpdateMeal(meal.id, updated)
                editingMeal = null
            },
        )
    }
}
