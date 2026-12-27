package com.example

import com.example.data.ConfidenceLevel
import com.example.data.FoodAnalysisItem
import com.example.data.MealType
import com.example.data.NutritionSource
import com.example.data.formatKcal
import com.example.data.formatMacro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateLensModelsTest {

    @Test
    fun portionMultiplierScalesMacrosAndWeight() {
        val item = FoodAnalysisItem(
            localId = "biryani_1",
            foodName = "Hyderabadi Biryani",
            cuisine = "Indian",
            category = "Main Dish",
            portionLabel = "1 bowl",
            baseServingWeightG = 300.0,
            baseCalories = 500.0,
            baseProteinG = 24.0,
            baseCarbsG = 62.0,
            baseFatG = 18.0,
            baseFiberG = 4.0,
            baseSugarG = 3.0,
            confidence = ConfidenceLevel.MEDIUM,
            confidenceReason = "Cooking oil varies.",
            source = NutritionSource.AI_ESTIMATE,
            portionMultiplier = 1.5,
            selectedMealType = MealType.DINNER,
        )

        assertEquals(450.0, item.effectiveWeightG, 0.01)
        assertEquals(750.0, item.effectiveCalories!!, 0.01)
        assertEquals(36.0, item.effectiveProteinG!!, 0.01)
        assertEquals(93.0, item.effectiveCarbsG!!, 0.01)
        assertEquals(27.0, item.effectiveFatG!!, 0.01)
        assertEquals(6.0, item.effectiveFiberG!!, 0.01)
        assertEquals(4.5, item.effectiveSugarG!!, 0.01)
        assertFalse(item.hasMissingNutrients)

        val entry = item.toMealEntry("2026-12-27")
        assertEquals("DINNER", entry.mealType)
        assertEquals(750.0, entry.calories, 0.01)
        assertEquals("2026-12-27", entry.dateKey)
    }

    @Test
    fun missingNutrientsStayNullAndFormatAsDash() {
        val item = FoodAnalysisItem(
            localId = "off_1",
            foodName = "Artisan Miso Paste",
            cuisine = "Japanese",
            category = "Condiment",
            portionLabel = "100 g reference",
            baseServingWeightG = 100.0,
            baseCalories = 199.0,
            baseProteinG = 12.0,
            baseCarbsG = null,
            baseFatG = 6.0,
            baseFiberG = null,
            baseSugarG = null,
            confidence = ConfidenceLevel.MEDIUM,
            confidenceReason = "Missing fields in database.",
            source = NutritionSource.OPEN_FOOD_FACTS,
        )

        assertTrue(item.hasMissingNutrients)
        assertNull(item.effectiveCarbsG)
        assertEquals("—", formatMacro(item.effectiveFiberG))
        assertEquals("199 kcal", formatKcal(item.effectiveCalories))
    }

    @Test
    fun unknownEnumStringsFallBackSafely() {
        assertEquals(MealType.LUNCH, MealType.fromRaw("UNKNOWN_SLOT"))
        assertEquals(ConfidenceLevel.MEDIUM, ConfidenceLevel.fromRaw("SORTA_SURE"))
        assertEquals(NutritionSource.AI_ESTIMATE, NutritionSource.fromRaw("MYSTERY"))
    }
}
