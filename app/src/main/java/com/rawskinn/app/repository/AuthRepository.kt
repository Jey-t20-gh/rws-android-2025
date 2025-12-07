package com.rawskinn.app.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val usersCollection = firestore.collection("users")
    
    // Get current user
    fun getCurrentUser(): FirebaseUser? = auth.currentUser
    
    // Check if user is logged in
    fun isUserLoggedIn(): Boolean = auth.currentUser != null
    
    // Sign up with email and password
    suspend fun signUp(email: String, password: String, name: String): Result<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user
            
            if (firebaseUser != null) {
                // Update display name
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
                
                // Create complete user profile in Firestore with new fields
                _createUserDocument(firebaseUser.uid, email, name)
                
                Result.success(firebaseUser)
            } else {
                Result.failure(Exception("User creation failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Sign in with email and password
    suspend fun signIn(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user
            
            if (firebaseUser != null) {
                // Check if user document exists, create if not
                val userDoc = usersCollection.document(firebaseUser.uid).get().await()
                if (!userDoc.exists()) {
                    _createUserDocument(firebaseUser.uid, email, firebaseUser.displayName ?: "")
                }

                // Update last login
                usersCollection.document(firebaseUser.uid)
                    .update("lastLogin", getCurrentTimestamp())
                    .await()

                Result.success(firebaseUser)
            } else {
                Result.failure(Exception("Sign in failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Sign out
    fun signOut() {
        auth.signOut()
    }
    
    // Send password reset email
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update user profile
    suspend fun updateUserProfile(name: String? = null, photoUrl: String? = null): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            
            val profileUpdates = UserProfileChangeRequest.Builder().apply {
                name?.let { setDisplayName(it) }
                photoUrl?.let { setPhotoUri(android.net.Uri.parse(it)) }
            }.build()
            
            user.updateProfile(profileUpdates).await()
            
            // Update in database
            val updates = mutableMapOf<String, Any>()
            name?.let { updates["name"] = it }
            photoUrl?.let { updates["profileImageUrl"] = it }
            
            if (updates.isNotEmpty()) {
                usersCollection.document(user.uid).update(updates).await()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Delete account
    suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            
            // Delete user data from Firestore
            usersCollection.document(user.uid).delete().await()
            
            // Delete authentication account
            user.delete().await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Helper function to create complete user document with all fields
    private suspend fun _createUserDocument(userId: String, email: String, name: String) {
        val currentTime = getCurrentTimestamp()
        val userData = mapOf(
            "id" to userId,
            "name" to name,
            "email" to email,
            "phoneNumber" to null,
            "profileImageUrl" to null,
            "dateJoined" to currentTime,
            "lastLogin" to currentTime,
            // Profile fields for EditProfileScreen
            "phone" to "",
            "skinType" to "",
            "preferences" to "",
            "emailNotifications" to true,
            "smsNotifications" to false,
            "address" to mapOf(
                "line1" to "",
                "line2" to "",
                "city" to "",
                "state" to "",
                "pincode" to "",
                "landmark" to ""
            ),
            // Initialize new fields with empty values
            "cartItems" to emptyMap<String, Any>(),
            "favorites" to emptyList<Any>(),
            "orders" to emptyList<Any>()
        )
        usersCollection.document(userId).set(userData).await()
    }

    // Helper function to get current timestamp
    private fun getCurrentTimestamp(): Timestamp {
        return Timestamp.now()
    }
}
