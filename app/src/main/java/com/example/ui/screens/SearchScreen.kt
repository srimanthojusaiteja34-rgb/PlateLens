package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.FoodAnalysisItem
import com.example.data.MealScanResult
import com.example.data.UiState
import com.example.data.WORLD_CUISINE_CHIPS
import com.example.ui.components.EditFoodAnalysisSheet
import com.example.ui.theme.SaffronTerracotta
import com.example.viewmodel.PlateLensViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    selectedCuisine: String,
    dbSearchState: UiState<List<FoodAnalysisItem>>,
    aiSearchState: UiState<MealScanResult>,
    onQueryChange: (String) -> Unit,
    onSelectCuisine: (String) -> Unit,
    onSearchDatabase: () -> Unit,
    onEstimateWithAi: (String?) -> Unit,
    onLogFoodItem: (FoodAnalysisItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var editingItem by remember { mutableStateOf<FoodAnalysisItem?>(null) }

    val quickExamples = remember {
        listOf(
            "Hyderabadi Biryani",
            "Masala Dosa",
            "Tonkotsu Ramen",
            "Kimchi Bibimbap",
            "Al Pastor Tacos",
            "Pad Thai",
            "Shakshuka",
            "Croissant",
        )
    }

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
                        text = "Global Food Search",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Search Open Food Facts for verified packaged foods, or ask AI to estimate any dish from any cuisine worldwide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search biryani, ramen, tacos, yogurt, snack...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearchDatabase()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input"),
                )
            }

            // Cuisine selector chips (guides open-ended queries without restricting catalog)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WORLD_CUISINE_CHIPS) { cuisine ->
                        FilterChip(
                            selected = selectedCuisine == cuisine,
                            onClick = { onSelectCuisine(cuisine) },
                            label = { Text(cuisine) },
                        )
                    }
                }
            }

            // Action buttons: Open Food Facts DB + AI Open-Ended Dish Estimate
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboard?.hide()
                            onSearchDatabase()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("search_off_db_button"),
                    ) {
                        Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Database Search", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            keyboard?.hide()
                            onEstimateWithAi(null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronTerracotta),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("search_ai_estimate_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Estimate", maxLines = 1)
                    }
                }
            }

            // Quick discovery prompts when both idle
            if (dbSearchState is UiState.Idle && aiSearchState is UiState.Idle) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Try any dish worldwide",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Tap a suggestion below or type any homemade meal, regional street food, fruit, dessert, or branded product.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                quickExamples.forEach { example ->
                                    OutlinedButton(
                                        onClick = { onEstimateWithAi(example) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(example, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    editingItem = PlateLensViewModel.buildDefaultCustomItem(
                                        name = query,
                                        cuisine = if (selectedCuisine == "All") "Global" else selectedCuisine,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_entry_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Custom Food Manually")
                            }
                        }
                    }
                }
            }

            // AI Open-Ended Estimate Results
            when (aiSearchState) {
                is UiState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = "Estimating nutrition for \"$query\"...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = aiSearchState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val result = aiSearchState.data
                    item {
                        Text(
                            text = "AI Dish Estimate (${result.modelUsed})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    items(result.items, key = { it.localId }) { item ->
                        DetectedFoodCard(
                            item = item,
                            onEdit = { editingItem = item },
                            onLog = { onLogFoodItem(item) },
                        )
                    }
                }
                is UiState.Idle -> Unit
            }

            // Open Food Facts Database Results
            when (dbSearchState) {
                is UiState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = "Searching Open Food Facts database...",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Database lookup failed: ${dbSearchState.message}",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val items = dbSearchState.data
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Open Food Facts Results (${items.size})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    if (items.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "No packaged database matches for \"$query\".",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "Homemade, street, and restaurant dishes are often not in packaged databases. Use AI Estimate for open-ended recognition.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(items, key = { it.localId }) { item ->
                            DetectedFoodCard(
                                item = item,
                                onEdit = { editingItem = item },
                                onLog = { onLogFoodItem(item) },
                            )
                        }
                    }
                }
                is UiState.Idle -> Unit
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    editingItem?.let { item ->
        EditFoodAnalysisSheet(
            item = item,
            confirmLabel = "Log to Diary",
            onDismiss = { editingItem = null },
            onConfirm = { adjusted ->
                onLogFoodItem(adjusted)
                editingItem = null
            },
        )
    }
}
