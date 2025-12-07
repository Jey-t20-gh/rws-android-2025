package com.rawskinn.app.repository

import com.google.firebase.firestore.*
import com.rawskinn.app.model.Product
import com.rawskinn.app.model.Review
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ProductRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val productsCollection = firestore.collection("products")
    private val reviewsCollection = firestore.collection("reviews")
    
    // Get all products
    suspend fun getAllProducts(): Result<List<Product>> {
        return try {
            val snapshot = productsCollection.get().await()
            val products = snapshot.toObjects(Product::class.java)
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe all products
    fun observeAllProducts(): Flow<List<Product>> = callbackFlow {
        val listener = productsCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val products = snapshot?.toObjects(Product::class.java) ?: emptyList()
                trySend(products)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get product by ID
    suspend fun getProductById(productId: String): Result<Product?> {
        return try {
            val snapshot = productsCollection.document(productId).get().await()
            val product = snapshot.toObject(Product::class.java)
            Result.success(product)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe product by ID
    fun observeProductById(productId: String): Flow<Product?> = callbackFlow {
        val listener = productsCollection.document(productId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val product = snapshot?.toObject(Product::class.java)
                trySend(product)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Get products by category
    suspend fun getProductsByCategory(category: String): Result<List<Product>> {
        return try {
            val snapshot = productsCollection
                .whereEqualTo("category", category)
                .get()
                .await()
            val products = snapshot.toObjects(Product::class.java)
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get products on sale
    suspend fun getProductsOnSale(): Result<List<Product>> {
        return try {
            val snapshot = productsCollection
                .whereEqualTo("isOnSale", true)
                .get()
                .await()
            val products = snapshot.toObjects(Product::class.java)
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Search products by name (client-side filtering for now)
    // For production, consider using Algolia or similar for full-text search
    suspend fun searchProducts(query: String): Result<List<Product>> {
        return try {
            val snapshot = productsCollection.get().await()
            val products = snapshot.toObjects(Product::class.java)
                .filter { product ->
                    product.name.contains(query, ignoreCase = true) ||
                    product.shortDescription.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true)
                }
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get related products
    suspend fun getRelatedProducts(productIds: List<String>): Result<List<Product>> {
        return try {
            if (productIds.isEmpty()) {
                return Result.success(emptyList())
            }
            
            // Firestore 'in' query supports up to 10 items
            val products = mutableListOf<Product>()
            productIds.chunked(10).forEach { chunk ->
                val snapshot = productsCollection
                    .whereIn(FieldPath.documentId(), chunk)
                    .get()
                    .await()
                products.addAll(snapshot.toObjects(Product::class.java))
            }
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get reviews for a product
    suspend fun getProductReviews(productId: String): Result<List<Review>> {
        return try {
            val snapshot = reviewsCollection
                .whereEqualTo("productId", productId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            val reviews = snapshot.toObjects(Review::class.java)
            Result.success(reviews)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Observe reviews for a product
    fun observeProductReviews(productId: String): Flow<List<Review>> = callbackFlow {
        val listener = reviewsCollection
            .whereEqualTo("productId", productId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val reviews = snapshot?.toObjects(Review::class.java) ?: emptyList()
                trySend(reviews)
            }
        
        awaitClose {
            listener.remove()
        }
    }
    
    // Add a review
    suspend fun addReview(review: Review): Result<Unit> {
        return try {
            reviewsCollection.document(review.id).set(review).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get products with pagination
    suspend fun getProductsPaginated(
        limit: Int = 20,
        lastDocument: DocumentSnapshot? = null
    ): Result<Pair<List<Product>, DocumentSnapshot?>> {
        return try {
            var query = productsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.toLong())
            
            lastDocument?.let {
                query = query.startAfter(it)
            }
            
            val snapshot = query.get().await()
            val products = snapshot.toObjects(Product::class.java)
            val lastDoc = if (snapshot.documents.isNotEmpty()) {
                snapshot.documents.last()
            } else null
            
            Result.success(Pair(products, lastDoc))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get products by price range
    suspend fun getProductsByPriceRange(minPrice: Double, maxPrice: Double): Result<List<Product>> {
        return try {
            val snapshot = productsCollection
                .whereGreaterThanOrEqualTo("price", minPrice)
                .whereLessThanOrEqualTo("price", maxPrice)
                .get()
                .await()
            val products = snapshot.toObjects(Product::class.java)
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Get products sorted by price
    suspend fun getProductsSortedByPrice(ascending: Boolean = true): Result<List<Product>> {
        return try {
            val direction = if (ascending) Query.Direction.ASCENDING else Query.Direction.DESCENDING
            val snapshot = productsCollection
                .orderBy("price", direction)
                .get()
                .await()
            val products = snapshot.toObjects(Product::class.java)
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
