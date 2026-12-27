package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    companion object {
        fun fromRaw(raw: String): MealType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LUNCH
    }
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String): ConfidenceLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class NutritionSource(val label: String) {
    AI_ESTIMATE("AI Estimate"),
    OPEN_FOOD_FACTS("Open Food Facts"),
    USER_EDITED("Edited");

    companion object {
        fun fromRaw(raw: String): NutritionSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AI_ESTIMATE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Food Explorer",
    val calorieGoal: Double = 2100.0,
    val proteinGoalG: Double = 110.0,
    val carbsGoalG: Double = 240.0,
    val fatGoalG: Double = 70.0,
    val fiberGoalG: Double = 30.0,
    val sugarLimitG: Double = 50.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val foodName: String = "",
    val cuisine: String = "Global",
    val mealType: String = MealType.LUNCH.name,
    val dateKey: String = todayDateKey(),
    val servingWeightG: Double = 100.0,
    val portionMultiplier: Double = 1.0,
    val portionLabel: String = "1 serving",
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val confidence: String = ConfidenceLevel.MEDIUM.name,
    val source: String = NutritionSource.AI_ESTIMATE.name,
    val notes: String? = null,
    val hasMissingNutrients: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val mealTypeEnum: MealType get() = MealType.fromRaw(mealType)
    val confidenceEnum: ConfidenceLevel get() = ConfidenceLevel.fromRaw(confidence)
    val sourceEnum: NutritionSource get() = NutritionSource.fromRaw(source)
}

/**
 * Editable nutrition item produced either by AI vision recognition, AI global search,
 * or verified Open Food Facts records. Nullable nutrient fields explicitly preserve
 * missing data instead of fabricating values.
 */
data class FoodAnalysisItem(
    val localId: String,
    val foodName: String,
    val cuisine: String,
    val category: String,
    val portionLabel: String,
    val baseServingWeightG: Double,
    val baseCalories: Double?,
    val baseProteinG: Double?,
    val baseCarbsG: Double?,
    val baseFatG: Double?,
    val baseFiberG: Double?,
    val baseSugarG: Double?,
    val confidence: ConfidenceLevel,
    val confidenceReason: String,
    val source: NutritionSource,
    val brand: String? = null,
    val thumbnailUrl: String? = null,
    val portionMultiplier: Double = 1.0,
    val selectedMealType: MealType = MealType.LUNCH,
) {
    val effectiveWeightG: Double get() = (baseServingWeightG * portionMultiplier).coerceAtLeast(1.0)
    val effectiveCalories: Double? get() = baseCalories?.times(portionMultiplier)
    val effectiveProteinG: Double? get() = baseProteinG?.times(portionMultiplier)
    val effectiveCarbsG: Double? get() = baseCarbsG?.times(portionMultiplier)
    val effectiveFatG: Double? get() = baseFatG?.times(portionMultiplier)
    val effectiveFiberG: Double? get() = baseFiberG?.times(portionMultiplier)
    val effectiveSugarG: Double? get() = baseSugarG?.times(portionMultiplier)
    val hasMissingNutrients: Boolean
        get() = listOf(baseCalories, baseProteinG, baseCarbsG, baseFatG, baseFiberG, baseSugarG).any { it == null }

    fun toMealEntry(dateKey: String, notesOverride: String? = null): MealEntry = MealEntry(
        foodName = foodName.trim().take(120).ifEmpty { "Dish" },
        cuisine = cuisine.trim().take(60).ifEmpty { "Global" },
        mealType = selectedMealType.name,
        dateKey = dateKey,
        servingWeightG = effectiveWeightG.coerceIn(1.0, 10000.0),
        portionMultiplier = portionMultiplier.coerceIn(0.1, 20.0),
        portionLabel = portionLabel.trim().take(80).ifEmpty { "1 serving" },
        calories = (effectiveCalories ?: 0.0).coerceIn(0.0, 15000.0),
        proteinG = (effectiveProteinG ?: 0.0).coerceIn(0.0, 1000.0),
        carbsG = (effectiveCarbsG ?: 0.0).coerceIn(0.0, 2000.0),
        fatG = (effectiveFatG ?: 0.0).coerceIn(0.0, 1000.0),
        fiberG = (effectiveFiberG ?: 0.0).coerceIn(0.0, 500.0),
        sugarG = (effectiveSugarG ?: 0.0).coerceIn(0.0, 1000.0),
        confidence = confidence.name,
        source = source.name,
        notes = (notesOverride ?: confidenceReason).trim().take(300).ifEmpty { null },
        hasMissingNutrients = hasMissingNutrients
    )
}

data class MealScanResult(
    val sceneSummary: String,
    val items: List<FoodAnalysisItem>,
    val modelUsed: String,
)

data class DailyNutritionTotals(
    val dateKey: String,
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val mealCount: Int = 0,
    val cuisinesLogged: Set<String> = emptySet(),
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun formatDateDisplay(dateKey: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parser.parse(dateKey) ?: return dateKey
        if (dateKey == todayDateKey()) {
            "Today"
        } else {
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(parsed)
        }
    } catch (_: Exception) {
        dateKey
    }
}

fun formatMacro(value: Double?, suffix: String = "g"): String {
    return if (value == null) "—" else {
        if (value % 1.0 == 0.0 || value >= 100) "${value.toInt()}$suffix"
        else String.format(Locale.US, "%.1f%s", value, suffix)
    }
}

fun formatKcal(value: Double?): String =
    if (value == null) "—" else "${value.toInt()} kcal"

val WORLD_CUISINE_CHIPS = listOf(
    "All",
    "Indian",
    "Japanese",
    "Chinese",
    "Korean",
    "Italian",
    "Mexican",
    "Thai",
    "Arabic",
    "French",
    "American",
    "Vietnamese",
    "Mediterranean",
    "Ethiopian",
    "Turkish",
)
