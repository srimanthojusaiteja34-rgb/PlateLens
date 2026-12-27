package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MealRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireOwnerUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your meal diary.")
        check(uid == expectedUserId) { "Account session changed. Please retry." }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMeals(userId: String): Flow<List<MealEntry>> = flow {
        val path = "users/$userId/meals"
        emitAll(
            db.collection("users").document(userId).collection("meals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<MealEntry> { it.dateKey }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().take(80).ifEmpty { "Food Explorer" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "calorieGoal" to 2100.0,
                    "proteinGoalG" to 110.0,
                    "carbsGoalG" to 240.0,
                    "fatGoalG" to 70.0,
                    "fiberGoalG" to 30.0,
                    "sugarLimitG" to 50.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoals(
        userId: String,
        displayName: String,
        calorieGoal: Double,
        proteinGoalG: Double,
        carbsGoalG: Double,
        fatGoalG: Double,
        fiberGoalG: Double,
        sugarLimitG: Double,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = db.collection("users").document(uid)
            val payload = mapOf(
                "displayName" to displayName.trim().take(80).ifEmpty { "Food Explorer" },
                "calorieGoal" to calorieGoal.coerceIn(500.0, 10000.0),
                "proteinGoalG" to proteinGoalG.coerceIn(10.0, 500.0),
                "carbsGoalG" to carbsGoalG.coerceIn(10.0, 1000.0),
                "fatGoalG" to fatGoalG.coerceIn(10.0, 400.0),
                "fiberGoalG" to fiberGoalG.coerceIn(5.0, 150.0),
                "sugarLimitG" to sugarLimitG.coerceIn(0.0, 300.0),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMeal(userId: String, entry: MealEntry): Result<Unit> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path
            val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(entry.dateKey)) {
                entry.dateKey
            } else {
                todayDateKey()
            }
            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "foodName" to entry.foodName.trim().take(120).ifEmpty { "Dish" },
                "cuisine" to entry.cuisine.trim().take(60).ifEmpty { "Global" },
                "mealType" to MealType.fromRaw(entry.mealType).name,
                "dateKey" to safeDate,
                "servingWeightG" to entry.servingWeightG.coerceIn(1.0, 10000.0),
                "portionMultiplier" to entry.portionMultiplier.coerceIn(0.1, 20.0),
                "portionLabel" to entry.portionLabel.trim().take(80).ifEmpty { "1 serving" },
                "calories" to entry.calories.coerceIn(0.0, 15000.0),
                "proteinG" to entry.proteinG.coerceIn(0.0, 1000.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 2000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 1000.0),
                "fiberG" to entry.fiberG.coerceIn(0.0, 500.0),
                "sugarG" to entry.sugarG.coerceIn(0.0, 1000.0),
                "confidence" to ConfidenceLevel.fromRaw(entry.confidence).name,
                "source" to NutritionSource.fromRaw(entry.source).name,
                "notes" to entry.notes?.trim()?.take(300)?.ifEmpty { null },
                "hasMissingNutrients" to entry.hasMissingNutrients,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val payload = rawMap.filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeal(userId: String, mealId: String, entry: MealEntry): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireOwnerUid(userId)
            require(mealId.isNotBlank()) { "Meal ID must not be blank." }
            val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(entry.dateKey)) {
                entry.dateKey
            } else {
                todayDateKey()
            }
            val rawMap = mutableMapOf<String, Any?>(
                "foodName" to entry.foodName.trim().take(120).ifEmpty { "Dish" },
                "cuisine" to entry.cuisine.trim().take(60).ifEmpty { "Global" },
                "mealType" to MealType.fromRaw(entry.mealType).name,
                "dateKey" to safeDate,
                "servingWeightG" to entry.servingWeightG.coerceIn(1.0, 10000.0),
                "portionMultiplier" to entry.portionMultiplier.coerceIn(0.1, 20.0),
                "portionLabel" to entry.portionLabel.trim().take(80).ifEmpty { "1 serving" },
                "calories" to entry.calories.coerceIn(0.0, 15000.0),
                "proteinG" to entry.proteinG.coerceIn(0.0, 1000.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 2000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 1000.0),
                "fiberG" to entry.fiberG.coerceIn(0.0, 500.0),
                "sugarG" to entry.sugarG.coerceIn(0.0, 1000.0),
                "confidence" to ConfidenceLevel.fromRaw(entry.confidence).name,
                "source" to NutritionSource.USER_EDITED.name,
                "notes" to entry.notes?.trim()?.take(300)?.ifEmpty { null },
                "hasMissingNutrients" to entry.hasMissingNutrients,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val payload = rawMap.filterValues { it != null }
            db.collection("users").document(uid).collection("meals").document(mealId)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        val docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireOwnerUid(userId)
            require(mealId.isNotBlank()) { "Meal ID must not be blank." }
            db.collection("users").document(uid).collection("meals").document(mealId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
