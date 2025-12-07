package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UserRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val usersCollection = firestore.collection("users")
    private val auth = FirebaseAuth.getInstance()
    
    // Get current user ID
    private fun getCurrentUserId(): String? = auth.currentUser?.uid
    
    // Get user by ID
    suspend fun getUserById(userId: String): Result<User?> {
        return try {
            val snapshot = usersCollection.document(userId).get().await()
            val user = snapshot.toObject(User::class.java)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get current user
    suspend fun getCurrentUser(): Result<User?> {
        val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
        return getUserById(userId)
    }
    
    // Observe current user changes
    fun observeCurrentUser(): Flow<User?> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        
        val listener = usersCollection.document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val user = snapshot?.toObject(User::class.java)
                trySend(user)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Update user profile
    suspend fun updateUser(updates: Map<String, Any>): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            usersCollection.document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update user name
    suspend fun updateUserName(name: String): Result<Unit> {
        return updateUser(mapOf("name" to name))
    }
    
    // Update user phone number
    suspend fun updateUserPhoneNumber(phoneNumber: String): Result<Unit> {
        return updateUser(mapOf("phoneNumber" to phoneNumber))
    }
    
    // Update user profile image
    suspend fun updateUserProfileImage(imageUrl: String): Result<Unit> {
        return updateUser(mapOf("profileImageUrl" to imageUrl))
    }
}
