package com.rawskinn.app.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import com.rawskinn.app.model.Cart
import com.rawskinn.app.model.CartItem
import com.rawskinn.app.model.Product
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class CartRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Get current user ID
    fun getCurrentUserId(): String? = auth.currentUser?.uid

    // Get current timestamp
    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    // Get or create cart for current user (On-Demand creation)
    suspend fun getOrCreateCartForUser(userId: String): Result<Cart> {
        return try {
            val cartRef = firestore.collection("users").document(userId)
                .collection("cart").document("cart")

            val cartDoc = cartRef.get().await()

            if (cartDoc.exists()) {
                val cart = cartDoc.toObject(Cart::class.java)!!
                Result.success(cart)
            } else {
                // Create new cart structure for user
                val newCart = Cart(
                    userId = userId,
                    items = emptyMap(),
                    totalItems = 0,
                    totalAmount = 0.0,
                    lastUpdated = com.google.firebase.Timestamp.now(),
                    isActive = true,
                    guestCartId = null
                )
                cartRef.set(newCart).await()
                Result.success(newCart)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Get current user's cart
    suspend fun getCart(): Result<Cart?> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            getOrCreateCartForUser(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Observe current user's cart
    fun observeCart(): Flow<Cart?> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val cartRef = firestore.collection("users").document(userId)
            .collection("cart").document("cart")

        // First, ensure cart exists by trying to get it
        cartRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                // Create new cart if it doesn't exist
                val newCart = Cart(
                    userId = userId,
                    items = emptyMap(),
                    totalItems = 0,
                    totalAmount = 0.0,
                    lastUpdated = com.google.firebase.Timestamp.now(),
                    isActive = true,
                    guestCartId = null
                )
                cartRef.set(newCart)
            }
        }

        val listener = cartRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            try {
                val cart = snapshot?.toObject(Cart::class.java)
                if (cart != null) {
                    trySend(cart)
                } else {
                    // If cart is still null, create one
                    val newCart = Cart(
                        userId = userId,
                        items = emptyMap(),
                        totalItems = 0,
                        totalAmount = 0.0,
                        lastUpdated = com.google.firebase.Timestamp.now(),
                        isActive = true,
                        guestCartId = null
                    )
                    cartRef.set(newCart)
                    trySend(newCart)
                }
            } catch (e: Exception) {
                // Handle any deserialization errors
                close(e)
            }
        }

        awaitClose {
            listener.remove()
        }
    }

    // Add item to cart
    suspend fun addToCart(cartItem: CartItem): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            addItemToCart(cartItem.productSnapshot!!, cartItem.quantity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Add item to cart with product
    suspend fun addItemToCart(product: Product, quantity: Int = 1): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))

            android.util.Log.d("CartRepository", "Adding ${product.name} to cart for user: $userId")

            val cartRef = firestore.collection("users").document(userId)
                .collection("cart").document("cart")

            // Get current cart
            val cartDoc = cartRef.get().await()
            val currentCart = if (cartDoc.exists()) {
                cartDoc.toObject(Cart::class.java)!!
            } else {
                Cart(userId = userId)
            }

            android.util.Log.d("CartRepository", "Current cart items: ${currentCart.items.size}, totalItems: ${currentCart.totalItems}")

            // Create cart item with product snapshot
            val cartItem = CartItem(
                productId = product.id,
                quantity = quantity,
                productSnapshot = product
            )

            // Update items map
            val updatedItems = currentCart.items.toMutableMap()
            updatedItems[product.id] = cartItem

            // Calculate totals
            val totalItems = updatedItems.values.sumOf { it.quantity }
            val totalAmount = updatedItems.values.sumOf { it.itemTotal }

            android.util.Log.d("CartRepository", "New totals - items: $totalItems, amount: $totalAmount")

            // Update cart
            val updatedCart = currentCart.copy(
                items = updatedItems,
                totalItems = totalItems,
                totalAmount = totalAmount,
                lastUpdated = com.google.firebase.Timestamp.now()
            )

            cartRef.set(updatedCart).await()
            android.util.Log.d("CartRepository", "Successfully updated cart in Firestore")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("CartRepository", "Error adding ${product.name} to cart: ${e.message}")
            Result.failure(e)
        }
    }

    // Update cart item quantity
    suspend fun updateCartItemQuantity(productId: String, quantity: Int): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            updateItemQuantity(userId, productId, quantity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Update item quantity for specific user
    suspend fun updateItemQuantity(userId: String, productId: String, quantity: Int): Result<Unit> {
        return try {
            val cartRef = firestore.collection("users").document(userId)
                .collection("cart").document("cart")

            val cartDoc = cartRef.get().await()
            val currentCart = cartDoc.toObject(Cart::class.java)!!

            val updatedItems = currentCart.items.toMutableMap()
            val existingItem = updatedItems[productId]

            if (existingItem != null) {
                if (quantity <= 0) {
                    updatedItems.remove(productId)
                } else {
                    updatedItems[productId] = existingItem.copy(quantity = quantity)
                }
            }

            // Calculate totals
            val totalItems = updatedItems.values.sumOf { it.quantity }
            val totalAmount = updatedItems.values.sumOf { it.itemTotal }

            val updatedCart = currentCart.copy(
                items = updatedItems,
                totalItems = totalItems,
                totalAmount = totalAmount,
                lastUpdated = com.google.firebase.Timestamp.now()
            )

            cartRef.set(updatedCart).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Remove item from cart
    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        return updateCartItemQuantity(cartItemId, 0)
    }

    // Clear cart
    suspend fun clearCart(): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: return Result.failure(Exception("No user logged in"))
            clearCart(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Clear cart for specific user
    suspend fun clearCart(userId: String): Result<Unit> {
        return try {
            val cartRef = firestore.collection("users").document(userId)
                .collection("cart").document("cart")

            val emptyCart = Cart(
                userId = userId,
                items = emptyMap(),
                totalItems = 0,
                totalAmount = 0.0,
                lastUpdated = com.google.firebase.Timestamp.now(),
                isActive = true
            )

            cartRef.set(emptyCart).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Get cart item count for badge
    fun getCartItemCount(): Flow<Int> = callbackFlow {
        val userId = getCurrentUserId()
        if (userId == null) {
            trySend(0)
            close()
            return@callbackFlow
        }

        val cartRef = firestore.collection("users").document(userId)
            .collection("cart").document("cart")

        // First, ensure cart exists
        cartRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                // Create new cart if it doesn't exist
                val newCart = Cart(
                    userId = userId,
                    items = emptyMap(),
                    totalItems = 0,
                    totalAmount = 0.0,
                    lastUpdated = com.google.firebase.Timestamp.now(),
                    isActive = true,
                    guestCartId = null
                )
                cartRef.set(newCart)
            }
        }

        val listener = cartRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            try {
                val cart = snapshot?.toObject(Cart::class.java)
                trySend(cart?.totalItems ?: 0)
            } catch (e: Exception) {
                // Handle deserialization errors
                trySend(0)
            }
        }

        awaitClose {
            listener.remove()
        }
    }
}
