package com.rawskinn.app.repository

import com.google.firebase.firestore.*
import com.rawskinn.app.model.Category
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CategoryRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val categoriesCollection = firestore.collection("categories")
    
    // Get all categories (temporarily remove isActive filter for debugging)
    suspend fun getAllCategories(): Result<List<Category>> {
        return try {
            // Temporarily get ALL categories to see what's in the collection
            val snapshot = categoriesCollection
                .orderBy("displayOrder", Query.Direction.ASCENDING)
                .get()
                .await()
            val categories = snapshot.toObjects(Category::class.java)
            Result.success(categories)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe all categories (temporarily remove isActive filter for debugging)
    fun observeAllCategories(): Flow<List<Category>> = callbackFlow {
        val listener = categoriesCollection
            .orderBy("displayOrder", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val categories = snapshot?.toObjects(Category::class.java) ?: emptyList()
                trySend(categories)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get category by ID
    suspend fun getCategoryById(categoryId: String): Result<Category?> {
        return try {
            val snapshot = categoriesCollection.document(categoryId).get().await()
            val category = snapshot.toObject(Category::class.java)
            Result.success(category)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
