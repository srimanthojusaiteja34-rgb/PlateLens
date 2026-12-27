package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MealEntry
import com.example.data.UiState
import com.example.data.formatDateDisplay
import com.example.ui.components.EditExistingMealSheet
import com.example.ui.components.MealEntryCard

@Composable
fun DiaryScreen(
    mealsState: UiState<List<MealEntry>>,
    onUpdateMeal: (String, MealEntry) -> Unit,
    onDeleteMeal: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allMeals = (mealsState as? UiState.Success)?.data.orEmpty()
    val cuisines = remember(allMeals) {
        listOf("All") + allMeals.map { it.cuisine }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var selectedCuisineFilter by remember { mutableStateOf("All") }
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }

    val filteredMeals = remember(allMeals, selectedCuisineFilter) {
        if (selectedCuisineFilter == "All") allMeals
        else allMeals.filter { it.cuisine.equals(selectedCuisineFilter, ignoreCase = true) }
    }
    val groupedByDate = remember(filteredMeals) {
        filteredMeals.groupBy { it.dateKey }.toSortedMap(reverseOrder())
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Meal Diary",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${allMeals.size} total entry(ies) synced across ${groupedByDate.size} day(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (cuisines.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cuisines) { cuisine ->
                            FilterChip(
                                selected = selectedCuisineFilter == cuisine,
                                onClick = { selectedCuisineFilter = cuisine },
                                label = { Text(cuisine) },
                            )
                        }
                    }
                }
            }

            when (mealsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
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
                    if (groupedByDate.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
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
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text("Your food journal awaits", style = MaterialTheme.typography.headlineSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Every dish you scan or search is stored here by date and cuisine.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        groupedByDate.forEach { (dateKey, entries) ->
                            val dayKcal = entries.sumOf { it.calories }.toInt()
                            item(key = "header_$dateKey") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = formatDateDisplay(dateKey),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "$dayKcal kcal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            items(entries, key = { it.id }) { meal ->
                                MealEntryCard(
                                    meal = meal,
                                    onEdit = { editingMeal = meal },
                                    onDelete = { onDeleteMeal(meal.id, meal.foodName) },
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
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
