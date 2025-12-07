package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.Address
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class AddressRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val addressesCollection = firestore.collection("addresses")
    private val auth = FirebaseAuth.getInstance()
    
    // Get current user ID
    private fun getCurrentUserId(): String? = auth.currentUser?.uid
    
    // Get current timestamp
    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
    
    // Get all addresses for user
    suspend fun getAllAddresses(): Result<List<Address>> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = addressesCollection
                .whereEqualTo("userId", userId)
                .get()
                .await()
            val addresses = snapshot.toObjects(Address::class.java)
            Result.success(addresses)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe all addresses
    fun observeAllAddresses(): Flow<List<Address>> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = addressesCollection
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val addresses = snapshot?.toObjects(Address::class.java) ?: emptyList()
                trySend(addresses)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get address by ID
    suspend fun getAddressById(addressId: String): Result<Address?> {
        return try {
            val snapshot = addressesCollection.document(addressId).get().await()
            val address = snapshot.toObject(Address::class.java)
            Result.success(address)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get default address
    suspend fun getDefaultAddress(): Result<Address?> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            val snapshot = addressesCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isDefault", true)
                .limit(1)
                .get()
                .await()
            val address = snapshot.documents.firstOrNull()?.toObject(Address::class.java)
            Result.success(address)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Add new address
    suspend fun addAddress(address: Address): Result<String> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            
            val newAddress = address.copy(
                userId = userId,
                createdAt = getCurrentTimestamp()
            )
            
            // If this is set as default, unset other defaults
            if (newAddress.isDefault) {
                unsetAllDefaults()
            }
            
            val docRef = addressesCollection.add(newAddress).await()
            
            // Update the document with its own ID
            docRef.update("id", docRef.id).await()
            
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Update address
    suspend fun updateAddress(addressId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            // If setting as default, unset other defaults
            if (updates["isDefault"] == true) {
                unsetAllDefaults()
            }
            
            addressesCollection.document(addressId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Delete address
    suspend fun deleteAddress(addressId: String): Result<Unit> {
        return try {
            addressesCollection.document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Set address as default
    suspend fun setAsDefault(addressId: String): Result<Unit> {
        return try {
            // Unset all defaults first
            unsetAllDefaults()
            
            // Set this address as default
            addressesCollection.document(addressId)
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
        val snapshot = addressesCollection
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
