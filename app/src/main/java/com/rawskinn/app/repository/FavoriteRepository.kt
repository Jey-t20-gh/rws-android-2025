package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.Favorite
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class FavoriteRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val favoritesCollection = firestore.collection("favorites")
    private val auth = FirebaseAuth.getInstance()
    
    // Get current user ID
    private fun getCurrentUserId(): String? = auth.currentUser?.uid
    
    // Get current timestamp
    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
    
    // Get user's favorites
    suspend fun getFavorites(): Result<List<String>> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = favoritesCollection.document(userId).get().await()
            val data = snapshot.data
            val favoriteIds = data?.keys?.toList() ?: emptyList()
            Result.success(favoriteIds)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe user's favorites
    fun observeFavorites(): Flow<List<String>> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = favoritesCollection.document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val favoriteIds = snapshot?.data?.keys?.toList() ?: emptyList()
                trySend(favoriteIds)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Check if product is favorite
    suspend fun isFavorite(productId: String): Result<Boolean> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = favoritesCollection.document(userId).get().await()
            val isFav = snapshot.data?.containsKey(productId) ?: false
            Result.success(isFav)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Add to favorites
    suspend fun addToFavorites(productId: String): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val favorite = Favorite(productId = productId, addedAt = getCurrentTimestamp())
            favoritesCollection.document(userId)
                .set(mapOf(productId to favorite), SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Remove from favorites
    suspend fun removeFromFavorites(productId: String): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            favoritesCollection.document(userId)
                .update(mapOf(productId to FieldValue.delete()))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Toggle favorite
    suspend fun toggleFavorite(productId: String): Result<Boolean> {
        return try {
            val isFav = isFavorite(productId).getOrNull() ?: false
            if (isFav) {
                removeFromFavorites(productId)
                Result.success(false)
            } else {
                addToFavorites(productId)
                Result.success(true)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
