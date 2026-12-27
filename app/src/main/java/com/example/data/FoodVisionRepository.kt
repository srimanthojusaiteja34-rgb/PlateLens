package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

class FoodVisionRepository {

    private val detectedFoodItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Specific dish or food name in English (include traditional name if applicable)"),
            "cuisine" to Schema.string(description = "Country or world cuisine origin, e.g., Indian, Japanese, Mexican, Korean, Italian, Thai, Arabic, French, American, Homemade, Street Food"),
            "category" to Schema.string(description = "Category like Main Dish, Side Dish, Street Food, Dessert, Fruit, Vegetable, Beverage, Snack, Packaged Food"),
            "portionLabel" to Schema.string(description = "Visible or standard serving description, e.g., '1 medium bowl', '2 pieces', '1 tall glass'"),
            "estimatedWeightG" to Schema.double(description = "Estimated edible serving weight in grams"),
            "caloriesKcal" to Schema.double(description = "Estimated energy in kcal; null if impossible to estimate reliably", nullable = true),
            "proteinG" to Schema.double(description = "Estimated protein in grams; null if uncertain/unavailable", nullable = true),
            "carbsG" to Schema.double(description = "Estimated carbohydrates in grams; null if uncertain/unavailable", nullable = true),
            "fatG" to Schema.double(description = "Estimated total fat in grams; null if uncertain/unavailable", nullable = true),
            "fiberG" to Schema.double(description = "Estimated dietary fiber in grams; null if uncertain/unavailable", nullable = true),
            "sugarG" to Schema.double(description = "Estimated total sugars in grams; null if uncertain/unavailable", nullable = true),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "HIGH for clearly visible simple items or known labels; MEDIUM for standard mixed dishes; LOW for ambiguous or obscured foods"
            ),
            "confidenceReason" to Schema.string(description = "Short honest explanation of the estimate uncertainty or hidden ingredients (e.g., cooking oil, sauce, portion depth)"),
        ),
        optionalProperties = listOf(
            "caloriesKcal", "proteinG", "carbsG", "fatG", "fiberG", "sugarG"
        )
    )

    private val mealAnalysisSchema = Schema.obj(
        properties = mapOf(
            "sceneSummary" to Schema.string(description = "Brief 1-sentence description of the meal or packaged item(s) detected"),
            "items" to Schema.array(
                items = detectedFoodItemSchema,
                description = "Every distinct visible food, side dish, condiment, dessert, or drink detected separately. Return empty array if no food is visible."
            )
        )
    )

    private fun visionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealAnalysisSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            """
            You are an expert global culinary nutritionist and food vision analyst.
            Recognize foods from EVERY country, culture, and cuisine worldwide — Indian, Chinese,
            Japanese, Korean, Italian, Mexican, American, Thai, Arabic, Middle Eastern, French,
            Vietnamese, African, Latin American, European, homemade meals, street food, restaurant
            dishes, snacks, desserts, fruits, vegetables, beverages, and packaged foods.
            Do NOT limit recognition to a predefined catalog. Use visual cues, plating, spices,
            textures, utensils, garnishes, and packaging text to identify unfamiliar dishes.
            If MULTIPLE foods appear in one image (e.g. a thali, bento box, taco platter, salad with
            drink), list EACH visible food item separately.
            If NO food is visible in the image, return an empty items array and explain politely in sceneSummary.
            Be honest and never fabricate fake precision: label hidden fats/sauces/portion uncertainty
            in confidenceReason, and set a nutrient field to null if it genuinely cannot be estimated.
            """.trimIndent()
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH thinking and rejects MINIMAL with HTTP 400.
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = visionConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = visionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    suspend fun analyzeMealImage(
        bitmap: Bitmap,
        defaultMealType: MealType,
    ): Result<MealScanResult> {
        return try {
            val scaled = scaleBitmapSafely(bitmap, maxDimension = 1280)
            val prompt = content {
                image(scaled)
                text(
                    "Identify every distinct food, side dish, dessert, snack, or beverage in this photo. " +
                        "Estimate portion size, gram weight, calories, protein, carbs, fat, fiber, and sugar " +
                        "for each item separately, with honest confidence levels and uncertainty notes."
                )
            }
            val (rawJson, modelName) = runStreamWithFallback(prompt)
            val parsed = parseMealScanResult(rawJson, modelName, defaultMealType)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image analysis timed out after fallback", e)
            Result.failure(Exception("AI food analysis timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun estimateDishByName(
        query: String,
        cuisineHint: String?,
        defaultMealType: MealType,
    ): Result<MealScanResult> {
        return try {
            val cuisineClause = if (!cuisineHint.isNullOrBlank() && cuisineHint != "All") {
                " (likely $cuisineHint cuisine)"
            } else ""
            val prompt = content {
                text(
                    "Provide a detailed nutritional estimate for a typical serving of: \"$query\"$cuisineClause. " +
                        "If this describes a multi-component meal or platter, break it into its main distinct food items. " +
                        "State realistic portion size, gram weight, calories, protein, carbs, fat, fiber, and sugar, " +
                        "and include honest confidence notes about preparation variance. Return null for any nutrient " +
                        "that cannot be responsibly estimated."
                )
            }
            val (rawJson, modelName) = runStreamWithFallback(prompt)
            val parsed = parseMealScanResult(rawJson, modelName, defaultMealType)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Dish lookup timed out after fallback", e)
            Result.failure(Exception("AI dish lookup timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Dish lookup failed", e)
            Result.failure(e)
        }
    }

    private suspend fun runStreamWithFallback(
        prompt: com.google.firebase.ai.type.Content
    ): Pair<String, String> {
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primaryModel, prompt) }
            if (text.isBlank()) throw Exception("AI returned an empty response.")
            return text to "gemini-4-hydrogen"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back to flash-lite", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallbackModel, prompt) }
        if (fallbackText.isBlank()) throw Exception("AI returned an empty response.")
        return fallbackText to "gemini-3.5-flash-lite"
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        prompt: com.google.firebase.ai.type.Content
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_STATUS.containsMatchIn(msg)) return false
            return TRANSIENT_STATUS.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private fun parseMealScanResult(
        rawJson: String,
        modelUsed: String,
        defaultMealType: MealType,
    ): MealScanResult {
        val root = JSONObject(rawJson)
        val summary = root.optString("sceneSummary", "Detected food items").trim()
        val array = root.optJSONArray("items")
        val items = mutableListOf<FoodAnalysisItem>()
        if (array != null) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                items.add(
                    FoodAnalysisItem(
                        localId = UUID.randomUUID().toString(),
                        foodName = name,
                        cuisine = obj.optString("cuisine", "Global").trim().ifEmpty { "Global" },
                        category = obj.optString("category", "Meal").trim().ifEmpty { "Meal" },
                        portionLabel = obj.optString("portionLabel", "1 serving").trim().ifEmpty { "1 serving" },
                        baseServingWeightG = obj.optDouble("estimatedWeightG", 150.0)
                            .takeIf { it.isFinite() && it > 0.0 } ?: 150.0,
                        baseCalories = optNullableDouble(obj, "caloriesKcal"),
                        baseProteinG = optNullableDouble(obj, "proteinG"),
                        baseCarbsG = optNullableDouble(obj, "carbsG"),
                        baseFatG = optNullableDouble(obj, "fatG"),
                        baseFiberG = optNullableDouble(obj, "fiberG"),
                        baseSugarG = optNullableDouble(obj, "sugarG"),
                        confidence = ConfidenceLevel.fromRaw(obj.optString("confidence", "MEDIUM")),
                        confidenceReason = obj.optString(
                            "confidenceReason",
                            "AI visual estimate; cooking methods and exact ingredients may vary."
                        ).trim(),
                        source = NutritionSource.AI_ESTIMATE,
                        selectedMealType = defaultMealType,
                    )
                )
            }
        }
        return MealScanResult(sceneSummary = summary, items = items, modelUsed = modelUsed)
    }

    private fun optNullableDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.optDouble(key, Double.NaN)
        return value.takeIf { it.isFinite() && it >= 0.0 }
    }

    private fun scaleBitmapSafely(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxOf(width, height).toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private companion object {
        const val TAG = "FoodVisionRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_STATUS = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_STATUS = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted",
            "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
