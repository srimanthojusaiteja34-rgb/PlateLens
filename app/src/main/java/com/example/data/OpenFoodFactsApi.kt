package com.example.data

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenFoodFactsSearchResponse(
    val count: Int? = null,
    val products: List<OffProduct>? = null,
)

@JsonClass(generateAdapter = true)
data class OffProduct(
    val code: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    @Json(name = "serving_size") val servingSize: String? = null,
    @Json(name = "serving_quantity") val servingQuantity: Double? = null,
    @Json(name = "countries_tags") val countriesTags: List<String>? = null,
    @Json(name = "image_small_url") val imageSmallUrl: String? = null,
    val nutriments: OffNutriments? = null,
)

@JsonClass(generateAdapter = true)
data class OffNutriments(
    @Json(name = "energy-kcal_serving") val energyKcalServing: Double? = null,
    @Json(name = "energy-kcal_100g") val energyKcal100g: Double? = null,
    @Json(name = "proteins_serving") val proteinsServing: Double? = null,
    @Json(name = "proteins_100g") val proteins100g: Double? = null,
    @Json(name = "carbohydrates_serving") val carbsServing: Double? = null,
    @Json(name = "carbohydrates_100g") val carbs100g: Double? = null,
    @Json(name = "fat_serving") val fatServing: Double? = null,
    @Json(name = "fat_100g") val fat100g: Double? = null,
    @Json(name = "fiber_serving") val fiberServing: Double? = null,
    @Json(name = "fiber_100g") val fiber100g: Double? = null,
    @Json(name = "sugars_serving") val sugarsServing: Double? = null,
    @Json(name = "sugars_100g") val sugars100g: Double? = null,
)

interface OpenFoodFactsService {
    @GET("cgi/search.pl")
    suspend fun searchFoods(
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 18,
        @Query("fields") fields: String =
            "code,product_name,brands,categories,serving_size,serving_quantity,countries_tags,image_small_url,nutriments",
    ): OpenFoodFactsSearchResponse
}

class OpenFoodFactsRepository {
    private val userAgentInterceptor = Interceptor { chain ->
        val req = chain.request().newBuilder()
            .header("User-Agent", "PlateLensAndroid/1.0 (https://platelens.app)")
            .build()
        chain.proceed(req)
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(userAgentInterceptor)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val service: OpenFoodFactsService by lazy {
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenFoodFactsService::class.java)
    }

    /**
     * Queries the free public Open Food Facts nutrition database without inventing missing fields.
     */
    suspend fun search(query: String, cuisineHint: String? = null): Result<List<FoodAnalysisItem>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        val effectiveQuery = if (!cuisineHint.isNullOrBlank() && cuisineHint != "All" &&
            !trimmed.contains(cuisineHint, ignoreCase = true)
        ) {
            "$cuisineHint $trimmed"
        } else {
            trimmed
        }
        return try {
            val response = service.searchFoods(query = effectiveQuery)
            val mapped = response.products.orEmpty()
                .filter { !it.productName.isNullOrBlank() }
                .map { product -> mapProduct(product, cuisineHint) }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Open Food Facts search failed for '$effectiveQuery'", e)
            Result.failure(e)
        }
    }

    private fun mapProduct(product: OffProduct, cuisineHint: String?): FoodAnalysisItem {
        val n = product.nutriments
        val hasServing = product.servingQuantity != null && product.servingQuantity > 0.0
        val useServing = hasServing && (n?.energyKcalServing != null)
        val weightG = when {
            useServing -> product.servingQuantity ?: 100.0
            hasServing -> 100.0
            else -> 100.0
        }
        val portionLabel = when {
            useServing && !product.servingSize.isNullOrBlank() -> product.servingSize
            useServing -> "1 serving (${weightG.toInt()} g)"
            else -> "100 g reference"
        }
        val countryLabel = product.countriesTags?.firstOrNull()
            ?.removePrefix("en:")
            ?.replace("-", " ")
            ?.replaceFirstChar { it.uppercase() }
        val cuisine = when {
            !cuisineHint.isNullOrBlank() && cuisineHint != "All" -> cuisineHint
            !countryLabel.isNullOrBlank() -> countryLabel
            else -> "Packaged / Global"
        }
        val kcal = if (useServing) n?.energyKcalServing else n?.energyKcal100g
        val protein = if (useServing) n?.proteinsServing else n?.proteins100g
        val carbs = if (useServing) n?.carbsServing else n?.carbs100g
        val fat = if (useServing) n?.fatServing else n?.fat100g
        val fiber = if (useServing) n?.fiberServing else n?.fiber100g
        val sugar = if (useServing) n?.sugarsServing else n?.sugars100g

        val missingCount = listOf(kcal, protein, carbs, fat, fiber, sugar).count { it == null }
        val confidence = when {
            missingCount == 0 -> ConfidenceLevel.HIGH
            missingCount <= 2 -> ConfidenceLevel.MEDIUM
            else -> ConfidenceLevel.LOW
        }
        val reason = if (missingCount == 0) {
            "Verified nutrition record from Open Food Facts."
        } else {
            "Open Food Facts record is missing $missingCount field(s); blank fields are marked —."
        }

        return FoodAnalysisItem(
            localId = product.code ?: UUID.randomUUID().toString(),
            foodName = product.productName!!.trim(),
            cuisine = cuisine.take(60),
            category = product.categories?.split(",")?.firstOrNull()?.trim()?.take(40) ?: "Packaged food",
            portionLabel = portionLabel.take(80),
            baseServingWeightG = weightG.coerceIn(1.0, 5000.0),
            baseCalories = kcal?.coerceAtLeast(0.0),
            baseProteinG = protein?.coerceAtLeast(0.0),
            baseCarbsG = carbs?.coerceAtLeast(0.0),
            baseFatG = fat?.coerceAtLeast(0.0),
            baseFiberG = fiber?.coerceAtLeast(0.0),
            baseSugarG = sugar?.coerceAtLeast(0.0),
            confidence = confidence,
            confidenceReason = reason,
            source = NutritionSource.OPEN_FOOD_FACTS,
            brand = product.brands?.split(",")?.firstOrNull()?.trim()?.take(60),
            thumbnailUrl = product.imageSmallUrl,
        )
    }

    private companion object {
        const val TAG = "OpenFoodFactsRepo"
    }
}
