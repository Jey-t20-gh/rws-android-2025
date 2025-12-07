package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.PaymentMethod
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class PaymentMethodRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val paymentMethodsCollection = firestore.collection("paymentMethods")
    private val auth = FirebaseAuth.getInstance()
    
    // Get current user ID
    private fun getCurrentUserId(): String? = auth.currentUser?.uid
    
    // Get current timestamp
    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
    
    // Get all payment methods for user
    suspend fun getAllPaymentMethods(): Result<List<PaymentMethod>> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = paymentMethodsCollection
                .whereEqualTo("userId", userId)
                .get()
                .await()
            val paymentMethods = snapshot.toObjects(PaymentMethod::class.java)
            Result.success(paymentMethods)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe all payment methods
    fun observeAllPaymentMethods(): Flow<List<PaymentMethod>> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = paymentMethodsCollection
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val paymentMethods = snapshot?.toObjects(PaymentMethod::class.java) ?: emptyList()
                trySend(paymentMethods)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get payment method by ID
    suspend fun getPaymentMethodById(paymentMethodId: String): Result<PaymentMethod?> {
        return try {
            val snapshot = paymentMethodsCollection.document(paymentMethodId).get().await()
            val paymentMethod = snapshot.toObject(PaymentMethod::class.java)
            Result.success(paymentMethod)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get default payment method
    suspend fun getDefaultPaymentMethod(): Result<PaymentMethod?> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = paymentMethodsCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isDefault", true)
                .limit(1)
                .get()
                .await()
            val paymentMethod = snapshot.documents.firstOrNull()?.toObject(PaymentMethod::class.java)
            Result.success(paymentMethod)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Add new payment method
    suspend fun addPaymentMethod(paymentMethod: PaymentMethod): Result<String> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            
            val newPaymentMethod = paymentMethod.copy(
                userId = userId,
                createdAt = getCurrentTimestamp()
            )
            
            // If this is set as default, unset other defaults
            if (newPaymentMethod.isDefault) {
                unsetAllDefaults()
            }
            
            val docRef = paymentMethodsCollection.add(newPaymentMethod).await()
            
            // Update the document with its own ID
            docRef.update("id", docRef.id).await()
            
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update payment method
    suspend fun updatePaymentMethod(paymentMethodId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            // If setting as default, unset other defaults
            if (updates["isDefault"] == true) {
                unsetAllDefaults()
            }
            
            paymentMethodsCollection.document(paymentMethodId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Delete payment method
    suspend fun deletePaymentMethod(paymentMethodId: String): Result<Unit> {
        return try {
            paymentMethodsCollection.document(paymentMethodId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Set payment method as default
    suspend fun setAsDefault(paymentMethodId: String): Result<Unit> {
        return try {
            // Unset all defaults first
            unsetAllDefaults()
            
            // Set this payment method as default
            paymentMethodsCollection.document(paymentMethodId)
                .update("isDefault", true)
                .await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Helper function to unset all defaults
    private suspend fun unsetAllDefaults() {
        val userId = getCurrentUserId() ?: return
        val snapshot = paymentMethodsCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isDefault", true)
            .get()
            .await()
        
        val batch = firestore.batch()
        snapshot.documents.forEach { doc ->
            batch.update(doc.reference, "isDefault", false)
        }
        batch.commit().await()
    }
}
