package com.example.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConfidenceLevel
import com.example.data.DailyNutritionTotals
import com.example.data.FoodAnalysisItem
import com.example.data.FoodVisionRepository
import com.example.data.MealEntry
import com.example.data.MealRepository
import com.example.data.MealScanResult
import com.example.data.MealType
import com.example.data.NutritionSource
import com.example.data.OpenFoodFactsRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.todayDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppTab(val label: String) {
    TODAY("Today"),
    SCAN("Scan"),
    SEARCH("Search"),
    DIARY("Diary"),
}

class PlateLensViewModel(
    private val mealRepository: MealRepository,
    private val foodVisionRepository: FoodVisionRepository,
    private val openFoodFactsRepository: OpenFoodFactsRepository,
    private val currentUserId: String,
    initialDisplayName: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.TODAY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // Profile stream with two-tier CancellationException unwrapping
    val profileState: StateFlow<UiState<UserProfile>> = mealRepository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(
                profile ?: UserProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "Food Explorer" },
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Profile listener error", root)
            emit(UiState.Error(root.message ?: "Unable to load profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    // Meal history stream with two-tier CancellationException unwrapping
    val mealsState: StateFlow<UiState<List<MealEntry>>> = mealRepository.observeMeals(currentUserId)
        .map<List<MealEntry>, UiState<List<MealEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Meals listener error", root)
            emit(UiState.Error(root.message ?: "Unable to load meal diary."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val selectedDateTotals: StateFlow<DailyNutritionTotals> = combine(
        mealsState,
        selectedDateKey
    ) { state, dateKey ->
        val entries = (state as? UiState.Success)?.data.orEmpty().filter { it.dateKey == dateKey }
        DailyNutritionTotals(
            dateKey = dateKey,
            calories = entries.sumOf { it.calories },
            proteinG = entries.sumOf { it.proteinG },
            carbsG = entries.sumOf { it.carbsG },
            fatG = entries.sumOf { it.fatG },
            fiberG = entries.sumOf { it.fiberG },
            sugarG = entries.sumOf { it.sugarG },
            mealCount = entries.size,
            cuisinesLogged = entries.map { it.cuisine }.filter { it.isNotBlank() }.toSet(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = DailyNutritionTotals(dateKey = todayDateKey()),
    )

    // Scan & Vision Analysis State
    private val _capturedPreviewUri = MutableStateFlow<Uri?>(null)
    val capturedPreviewUri: StateFlow<Uri?> = _capturedPreviewUri.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _scanState = MutableStateFlow<UiState<MealScanResult>>(UiState.Idle)
    val scanState: StateFlow<UiState<MealScanResult>> = _scanState.asStateFlow()

    // Search State (Open Food Facts + AI Global Search)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCuisine = MutableStateFlow("All")
    val selectedCuisine: StateFlow<String> = _selectedCuisine.asStateFlow()

    private val _dbSearchState = MutableStateFlow<UiState<List<FoodAnalysisItem>>>(UiState.Idle)
    val dbSearchState: StateFlow<UiState<List<FoodAnalysisItem>>> = _dbSearchState.asStateFlow()

    private val _aiSearchState = MutableStateFlow<UiState<MealScanResult>>(UiState.Idle)
    val aiSearchState: StateFlow<UiState<MealScanResult>> = _aiSearchState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            mealRepository.ensureDefaultProfile(currentUserId, initialDisplayName)
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftDate(days: Int) {
        val parts = _selectedDateKey.value.split("-")
        if (parts.size != 3) return
        val cal = Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            add(Calendar.DAY_OF_MONTH, days)
        }
        val formatted = String.format(
            java.util.Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        _selectedDateKey.value = formatted
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCuisine(cuisine: String) {
        _selectedCuisine.value = cuisine
    }

    fun onPhotoSelected(bitmap: Bitmap, previewUri: Uri? = null) {
        _capturedBitmap.value = bitmap
        _capturedPreviewUri.value = previewUri
        analyzeCurrentPhoto(bitmap)
    }

    fun clearScan() {
        _capturedBitmap.value = null
        _capturedPreviewUri.value = null
        _scanState.value = UiState.Idle
    }

    fun retryScan() {
        val bmp = _capturedBitmap.value ?: return
        analyzeCurrentPhoto(bmp)
    }

    private fun analyzeCurrentPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = UiState.Loading
            val result = foodVisionRepository.analyzeMealImage(
                bitmap = bitmap,
                defaultMealType = suggestMealTypeByHour(),
            )
            result.fold(
                onSuccess = { scanResult -> _scanState.value = UiState.Success(scanResult) },
                onFailure = { error ->
                    _scanState.value = UiState.Error(
                        error.localizedMessage ?: "Failed to analyze photo. Please try again."
                    )
                }
            )
        }
    }

    fun updateScannedItem(updated: FoodAnalysisItem) {
        val current = (_scanState.value as? UiState.Success)?.data ?: return
        val updatedList = current.items.map { item ->
            if (item.localId == updated.localId) updated else item
        }
        _scanState.value = UiState.Success(current.copy(items = updatedList))
    }

    fun removeScannedItem(localId: String) {
        val current = (_scanState.value as? UiState.Success)?.data ?: return
        _scanState.value = UiState.Success(
            current.copy(items = current.items.filterNot { it.localId == localId })
        )
    }

    fun searchOpenFoodFacts() {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) {
            _messages.tryEmit("Enter a dish, ingredient, or brand to search.")
            return
        }
        viewModelScope.launch {
            _dbSearchState.value = UiState.Loading
            val result = openFoodFactsRepository.search(query, _selectedCuisine.value)
            result.fold(
                onSuccess = { items -> _dbSearchState.value = UiState.Success(items) },
                onFailure = { error ->
                    _dbSearchState.value = UiState.Error(
                        error.localizedMessage ?: "Could not reach Open Food Facts database."
                    )
                }
            )
        }
    }

    fun estimateDishWithAi(overrideQuery: String? = null) {
        val query = (overrideQuery ?: _searchQuery.value).trim()
        if (query.isEmpty()) {
            _messages.tryEmit("Enter any dish name from any cuisine to estimate.")
            return
        }
        if (overrideQuery != null) {
            _searchQuery.value = overrideQuery
        }
        viewModelScope.launch {
            _aiSearchState.value = UiState.Loading
            val result = foodVisionRepository.estimateDishByName(
                query = query,
                cuisineHint = _selectedCuisine.value,
                defaultMealType = suggestMealTypeByHour(),
            )
            result.fold(
                onSuccess = { scanResult -> _aiSearchState.value = UiState.Success(scanResult) },
                onFailure = { error ->
                    _aiSearchState.value = UiState.Error(
                        error.localizedMessage ?: "AI estimation failed. Please try again."
                    )
                }
            )
        }
    }

    fun logFoodItem(item: FoodAnalysisItem, dateKey: String = _selectedDateKey.value) {
        viewModelScope.launch {
            _isSaving.value = true
            val entry = item.toMealEntry(dateKey = dateKey)
            val result = mealRepository.addMeal(currentUserId, entry)
            _isSaving.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Added ${entry.foodName} to ${entry.mealTypeEnum.label}") },
                onFailure = { _messages.tryEmit(it.localizedMessage ?: "Failed to save meal.") }
            )
        }
    }

    fun logAllScannedItems() {
        val current = (_scanState.value as? UiState.Success)?.data ?: return
        if (current.items.isEmpty()) return
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            _isSaving.value = true
            var savedCount = 0
            for (item in current.items) {
                val res = mealRepository.addMeal(currentUserId, item.toMealEntry(dateKey))
                if (res.isSuccess) savedCount++
            }
            _isSaving.value = false
            if (savedCount > 0) {
                _messages.tryEmit("Logged $savedCount dish(es) to your diary.")
                clearScan()
                _selectedTab.value = AppTab.TODAY
            } else {
                _messages.tryEmit("Could not save meals. Please check connection.")
            }
        }
    }

    fun updateExistingMeal(mealId: String, updated: MealEntry) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = mealRepository.updateMeal(currentUserId, mealId, updated)
            _isSaving.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Updated ${updated.foodName}") },
                onFailure = { _messages.tryEmit(it.localizedMessage ?: "Failed to update meal.") }
            )
        }
    }

    fun deleteMeal(mealId: String, foodName: String) {
        viewModelScope.launch {
            val result = mealRepository.deleteMeal(currentUserId, mealId)
            result.fold(
                onSuccess = { _messages.tryEmit("Removed $foodName") },
                onFailure = { _messages.tryEmit(it.localizedMessage ?: "Failed to delete meal.") }
            )
        }
    }

    fun saveDailyGoals(
        displayName: String,
        calorieGoal: Double,
        proteinGoalG: Double,
        carbsGoalG: Double,
        fatGoalG: Double,
        fiberGoalG: Double,
        sugarLimitG: Double,
    ) {
        viewModelScope.launch {
            val result = mealRepository.updateGoals(
                userId = currentUserId,
                displayName = displayName,
                calorieGoal = calorieGoal,
                proteinGoalG = proteinGoalG,
                carbsGoalG = carbsGoalG,
                fatGoalG = fatGoalG,
                fiberGoalG = fiberGoalG,
                sugarLimitG = sugarLimitG,
            )
            result.fold(
                onSuccess = { _messages.tryEmit("Daily goals updated.") },
                onFailure = { _messages.tryEmit(it.localizedMessage ?: "Could not save goals.") }
            )
        }
    }

    private fun suggestMealTypeByHour(): MealType {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> MealType.BREAKFAST
            in 11..15 -> MealType.LUNCH
            in 17..22 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    companion object {
        private const val TAG = "PlateLensVM"
        private const val STOP_TIMEOUT_MS = 5000L

        fun buildDefaultCustomItem(name: String, cuisine: String = "Global"): FoodAnalysisItem =
            FoodAnalysisItem(
                localId = java.util.UUID.randomUUID().toString(),
                foodName = name.ifBlank { "Custom dish" },
                cuisine = cuisine,
                category = "Homemade",
                portionLabel = "1 serving",
                baseServingWeightG = 200.0,
                baseCalories = 300.0,
                baseProteinG = 12.0,
                baseCarbsG = 35.0,
                baseFatG = 12.0,
                baseFiberG = 3.0,
                baseSugarG = 4.0,
                confidence = ConfidenceLevel.LOW,
                confidenceReason = "User-entered custom values.",
                source = NutritionSource.USER_EDITED,
            )
    }
}
