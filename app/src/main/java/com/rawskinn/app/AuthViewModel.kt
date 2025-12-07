package com.rawskinn.app

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.rawskinn.app.model.Product
import com.rawskinn.app.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String? = null,
    val profileImageUrl: String? = null,
    val dateJoined: String = "",
    val lastLogin: String = "",
    // Profile fields for EditProfileScreen
    val phone: String = "",
    val skinType: String = "",
    val preferences: String = "",
    val emailNotifications: Boolean = true,
    val smsNotifications: Boolean = false,
    val address: Address = Address(),
    // New fields for embedded cart, favorites, orders
    val cartItems: Map<String, Map<String, Any>> = emptyMap(),
    val favorites: List<Map<String, Any>> = emptyList(),
    val orders: List<Map<String, Any>> = emptyList()
)

data class Address(
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val landmark: String = ""
)

sealed class AuthState {
    object Loading : AuthState()
    object Unauthenticated : AuthState()
    data class Authenticated(val user: User) : AuthState()
}

class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState

    // Store auth state listener reference for cleanup
    private val authStateListener: FirebaseAuth.AuthStateListener

    init {
        // Define auth state listener
        authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            viewModelScope.launch {
                val currentUser = firebaseAuth.currentUser
                android.util.Log.d(
                    "AuthViewModel",
                    "Auth state changed - user: ${currentUser?.uid ?: "null"}"
                )

                currentUser?.let { firebaseUser ->
                    android.util.Log.d(
                        "AuthViewModel",
                        "Loading user data for: ${firebaseUser.uid}"
                    )
                    loadUserData(firebaseUser.uid)
                } ?: run {
                    android.util.Log.d("AuthViewModel", "User logged out, setting unauthenticated")
                    _authState.emit(AuthState.Unauthenticated)
                }
            }
        }

        // Add auth state listener to detect login/logout changes
        auth.addAuthStateListener(authStateListener)

        // Also check current state immediately
        checkAuthState()
    }

    private fun checkAuthState() {
        viewModelScope.launch {
            auth.currentUser?.let { firebaseUser ->
                loadUserData(firebaseUser.uid)
            } ?: _authState.emit(AuthState.Unauthenticated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Remove auth state listener to prevent memory leaks
        auth.removeAuthStateListener(authStateListener)
    }

    private suspend fun loadUserData(userId: String) {
        try {
            android.util.Log.d("AuthViewModel", "Loading user data for userId: $userId")
            val document = db.collection("users").document(userId).get().await()

            if (document.exists()) {
                android.util.Log.d("AuthViewModel", "User document exists, loading data")
                val userData = document.data
                val user = User(
                    uid = userId,
                    name = userData?.get("name") as? String ?: "",
                    email = userData?.get("email") as? String ?: "",
                    phoneNumber = userData?.get("phoneNumber") as? String,
                    profileImageUrl = userData?.get("profileImageUrl") as? String,
                    dateJoined = userData?.get("dateJoined") as? String ?: "",
                    lastLogin = userData?.get("lastLogin") as? String ?: "",
                    // Profile fields for EditProfileScreen
                    phone = userData?.get("phone") as? String ?: "",
                    skinType = userData?.get("skinType") as? String ?: "",
                    preferences = userData?.get("preferences") as? String ?: "",
                    emailNotifications = userData?.get("emailNotifications") as? Boolean ?: true,
                    smsNotifications = userData?.get("smsNotifications") as? Boolean ?: false,
                    address = Address(
                        line1 = (userData?.get("address") as? Map<*, *>)?.get("line1") as? String
                            ?: "",
                        line2 = (userData?.get("address") as? Map<*, *>)?.get("line2") as? String
                            ?: "",
                        city = (userData?.get("address") as? Map<*, *>)?.get("city") as? String
                            ?: "",
                        state = (userData?.get("address") as? Map<*, *>)?.get("state") as? String
                            ?: "",
                        pincode = (userData?.get("address") as? Map<*, *>)?.get("pincode") as? String
                            ?: "",
                        landmark = (userData?.get("address") as? Map<*, *>)?.get("landmark") as? String
                            ?: ""
                    ),
                    // Load new fields with default empty values if they don't exist
                    cartItems = (userData?.get("cartItems") as? Map<*, *>)?.let { cartMap ->
                        cartMap as Map<String, Map<String, Any>>
                    } ?: emptyMap(),
                    favorites = (userData?.get("favorites") as? List<*>?)?.let { favList ->
                        favList as List<Map<String, Any>>
                    } ?: emptyList(),
                    orders = (userData?.get("orders") as? List<*>?)?.let { orderList ->
                        orderList as List<Map<String, Any>>
                    } ?: emptyList()
                )
                android.util.Log.d(
                    "AuthViewModel",
                    "User data loaded successfully, emitting Authenticated state"
                )
                _authState.emit(AuthState.Authenticated(user))
            } else {
                android.util.Log.d(
                    "AuthViewModel",
                    "User document doesn't exist, creating basic user"
                )
                // User document doesn't exist in Firestore, create basic user from Auth with new fields
                val firebaseUser = auth.currentUser
                val user = User(
                    uid = userId,
                    name = firebaseUser?.displayName ?: "",
                    email = firebaseUser?.email ?: "",
                    // Initialize new fields as empty
                    cartItems = emptyMap(),
                    favorites = emptyList(),
                    orders = emptyList()
                )
                _authState.emit(AuthState.Authenticated(user))
            }
        } catch (e: Exception) {
            android.util.Log.e("AuthViewModel", "Error loading user data: ${e.message}")
            // Error loading user data, create basic user from Auth
            val firebaseUser = auth.currentUser
            val user = User(
                uid = userId,
                name = firebaseUser?.displayName ?: "",
                email = firebaseUser?.email ?: "",
                // Initialize new fields as empty
                cartItems = emptyMap(),
                favorites = emptyList(),
                orders = emptyList()
            )
            _authState.emit(AuthState.Authenticated(user))
        }
    }

    fun refreshUserData() {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                loadUserData(firebaseUser.uid)
            }
        }
    }

    fun signOut() {
        auth.signOut()
        _authState.value = AuthState.Unauthenticated
    }

    private fun updateUserField(field: String, value: Any) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    db.collection("users").document(firebaseUser.uid)
                        .update(field, value)
                        .await()
                    loadUserData(firebaseUser.uid) // Refresh local data
                } catch (e: Exception) {
                    // Handle error silently for now
                }
            }
        }
    }

    fun addToFavorites(productId: String) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                    val currentFavorites =
                        userDoc.get("favorites") as? List<Map<String, Any>> ?: emptyList()

                    // Check if already in favorites
                    if (currentFavorites.any { it["productId"] == productId }) {
                        return@launch // Already favorited
                    }

                    // Add new favorite
                    val newFavorite = mapOf(
                        "productId" to productId,
                        "addedAt" to Timestamp.now()
                    )

                    val updatedFavorites = currentFavorites + newFavorite
                    db.collection("users").document(firebaseUser.uid)
                        .update("favorites", updatedFavorites)
                        .await()

                    loadUserData(firebaseUser.uid) // Refresh local data
                } catch (e: Exception) {
                    // Handle error silently
                }
            }
        }
    }

    fun removeFromFavorites(productId: String) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                    val currentFavorites =
                        userDoc.get("favorites") as? List<Map<String, Any>> ?: emptyList()

                    // Remove favorite if exists
                    val updatedFavorites =
                        currentFavorites.filterNot { it["productId"] == productId }
                    db.collection("users").document(firebaseUser.uid)
                        .update("favorites", updatedFavorites)
                        .await()

                    loadUserData(firebaseUser.uid) // Refresh local data
                } catch (e: Exception) {
                    // Handle error silently
                }
            }
        }
    }

    fun isFavorite(productId: String): Boolean {
        return when (val currentState = _authState.value) {
            is AuthState.Authenticated -> {
                currentState.user.favorites.any { it["productId"] == productId }
            }

            else -> false
        }
    }

    fun toggleFavorite(productId: String) {
        if (isFavorite(productId)) {
            removeFromFavorites(productId)
        } else {
            addToFavorites(productId)
        }
    }

    fun addToCart(productId: String, quantity: Int = 1) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                    val currentCartItems =
                        userDoc.get("cartItems") as? Map<String, Map<String, Any>> ?: emptyMap()

                    // Check if already in cart
                    if (currentCartItems.containsKey(productId)) {
                        // Update quantity
                        val currentItem = currentCartItems[productId]!!
                        val currentQuantity = (currentItem["quantity"] as? Number)?.toInt() ?: 0
                        val newQuantity = currentQuantity + quantity

                        if (newQuantity <= 0) {
                            removeFromCart(productId)
                            return@launch
                        }

                        val updatedItem = currentItem.toMutableMap()
                        updatedItem["quantity"] = newQuantity
                        updatedItem["addedAt"] = Timestamp.now()

                        val updatedCartItems = currentCartItems.toMutableMap()
                        updatedCartItems[productId] = updatedItem

                        updateCartItems(updatedCartItems)
                    } else {
                        // Add new item
                        val newItem = mapOf(
                            "quantity" to quantity,
                            "addedAt" to Timestamp.now()
                        )

                        val updatedCartItems = currentCartItems.toMutableMap()
                        updatedCartItems[productId] = newItem

                        updateCartItems(updatedCartItems)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AuthViewModel", "Error adding to cart: ${e.message}")
                }
            }
        }
    }

    fun updateCartItemQuantity(productId: String, quantity: Int) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                    val currentCartItems =
                        userDoc.get("cartItems") as? Map<String, Map<String, Any>> ?: emptyMap()

                    if (currentCartItems.containsKey(productId)) {
                        val updatedCartItems = currentCartItems.toMutableMap()
                        if (quantity <= 0) {
                            updatedCartItems.remove(productId)
                        } else {
                            val currentItem = currentCartItems[productId]!!
                            val updatedItem = currentItem.toMutableMap()
                            updatedItem["quantity"] = quantity
                            updatedItem["addedAt"] = Timestamp.now()
                            updatedCartItems[productId] = updatedItem
                        }
                        updateCartItems(updatedCartItems)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AuthViewModel", "Error updating cart item: ${e.message}")
                }
            }
        }
    }

    fun removeFromCart(productId: String) {
        updateCartItemQuantity(productId, 0)
    }

    fun clearCart() {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    db.collection("users").document(firebaseUser.uid)
                        .update("cartItems", emptyMap<String, Map<String, Any>>())
                        .await()
                    loadUserData(firebaseUser.uid) // Refresh local data
                } catch (e: Exception) {
                    android.util.Log.e("AuthViewModel", "Error clearing cart: ${e.message}")
                }
            }
        }
    }

    fun getCartItemCount(): Int {
        return when (val currentState = _authState.value) {
            is AuthState.Authenticated -> currentState.user.cartItems.size
            else -> 0
        }
    }

    fun getCartItems(): Map<String, Map<String, Any>> {
        return when (val currentState = _authState.value) {
            is AuthState.Authenticated -> currentState.user.cartItems
            else -> emptyMap()
        }
    }

    fun updateUserData(updates: Map<String, Any>) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    db.collection("users").document(firebaseUser.uid).update(updates).await()
                    loadUserData(firebaseUser.uid) // Refresh local data
                } catch (e: Exception) {
                    android.util.Log.e("AuthViewModel", "Error updating user data: ${e.message}")
                }
            }
        }
    }

    private fun updateCartItems(cartItems: Map<String, Map<String, Any>>) {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    db.collection("users").document(firebaseUser.uid)
                        .update("cartItems", cartItems)
                        .await()
                    loadUserData(firebaseUser.uid) // Refresh local data
                    android.util.Log.d("AuthViewModel", "Cart updated successfully")
                } catch (e: Exception) {
                    android.util.Log.e("AuthViewModel", "Error updating cart: ${e.message}")
                }
            }
        }
    }

    fun getUserOrders(): List<Map<String, Any>> {
        return when (val currentState = _authState.value) {
            is AuthState.Authenticated -> currentState.user.orders
            else -> emptyList()
        }
    }

    suspend fun getUserOrdersFresh(): List<Map<String, Any>> {
        return try {
            auth.currentUser?.let { firebaseUser ->
                val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                userDoc.get("orders") as? List<Map<String, Any>> ?: emptyList()
            } ?: emptyList()
        } catch (e: Exception) {
            android.util.Log.e("AuthViewModel", "Error fetching fresh orders: ${e.message}")
            emptyList()
        }
    }

    fun createOrderFromCart() {
        auth.currentUser?.let { firebaseUser ->
            viewModelScope.launch {
                try {
                    val userDoc = db.collection("users").document(firebaseUser.uid).get().await()
                    val currentCartItems =
                        userDoc.get("cartItems") as? Map<String, Map<String, Any>> ?: emptyMap()
                    val currentOrders =
                        userDoc.get("orders") as? List<Map<String, Any>> ?: emptyList()

                    if (currentCartItems.isNotEmpty()) {
                        // Get product IDs from cart to fetch actual product details
                        val productIds = currentCartItems.keys.toList()

                        // Fetch actual products using ProductRepository (like CartScreen does)
                        val repository = ProductRepository()
                        val productsResult = repository.getRelatedProducts(productIds)

                        productsResult.onSuccess { products ->
                            android.util.Log.d(
                                "AuthViewModel",
                                "Found ${products.size} products for order calculation"
                            )

                            if (products.isEmpty()) {
                                android.util.Log.w(
                                    "AuthViewModel",
                                    "No products found for cart items: $productIds"
                                )
                                return@launch
                            }

                            // Calculate total amount using actual product prices + shipping (EXACTLY like CartScreen)
                            val subtotalAmount = products.sumOf { product ->
                                val productId = product.id
                                val quantity =
                                    (currentCartItems[productId]?.get("quantity") as? Number)?.toInt()
                                        ?: 0
                                android.util.Log.d(
                                    "AuthViewModel",
                                    "Product $productId: $quantity × ₹${product.effectivePrice}"
                                )
                                product.effectivePrice * quantity
                            }

                            val shippingAmount = 50.00
                            val totalAmount = subtotalAmount + shippingAmount

                            android.util.Log.d(
                                "AuthViewModel",
                                "Order calculation: Subtotal ₹$subtotalAmount + Shipping ₹$shippingAmount = Total ₹$totalAmount"
                            )

                            // Create order object
                            val newOrder = mapOf<String, Any>(
                                "orderId" to "ORD_${System.currentTimeMillis()}",
                                "items" to currentCartItems.map { (productId, itemData) ->
                                    val quantity = (itemData["quantity"] as? Number)?.toInt() ?: 0
                                    val timestamp =
                                        itemData["addedAt"] as? Timestamp ?: Timestamp.now()
                                    val product = products.find { it.id == productId }
                                    mapOf<String, Any>(
                                        "productId" to productId,
                                        "productName" to (product?.name ?: "Unknown Product"),
                                        "productPrice" to (product?.effectivePrice ?: 0.0),
                                        "quantity" to quantity,
                                        "addedAt" to timestamp
                                    )
                                },
                                "totalAmount" to totalAmount,
                                "subtotalAmount" to subtotalAmount,
                                "shippingAmount" to shippingAmount,
                                "orderDate" to Timestamp.now(),
                                "status" to "completed"
                            )

                            // Add order to orders list
                            val updatedOrders: List<Map<String, Any>> = currentOrders + newOrder

                            // Update both orders and clear cart in a transaction-like manner
                            db.collection("users").document(firebaseUser.uid)
                                .update(
                                    mapOf<String, Any>(
                                        "orders" to updatedOrders,
                                        "cartItems" to emptyMap<String, Map<String, Any>>()
                                    )
                                )
                                .await()

                            loadUserData(firebaseUser.uid) // Refresh local data
                            android.util.Log.d("AuthViewModel", "Order created successfully")
                        }.onFailure { exception ->
                            android.util.Log.e(
                                "AuthViewModel",
                                "Error fetching products for order: ${exception.message}"
                            )
                        }

                    }
                } catch (e: Exception) {
                    Log.getStackTraceString(e)
                }
            }
        }
    }
}