package com.rawskinn.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rawskinn.app.AuthViewModel
import com.rawskinn.app.model.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CartViewModel : ViewModel() {
    // AuthViewModel reference for cart operations
    private lateinit var authViewModel: AuthViewModel

    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Error state
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Cart item count for badge (computed from auth state)
    private val _cartItemCount = MutableStateFlow(0)
    val cartItemCount: StateFlow<Int> = _cartItemCount

    // Initialize with AuthViewModel
    fun initialize(authViewModel: AuthViewModel) {
        this.authViewModel = authViewModel
        observeAuthState(authViewModel)
    }

    // Observe authentication state and manage cart accordingly
    private fun observeAuthState(authViewModel: AuthViewModel) {
        android.util.Log.d("CartViewModel", "Starting auth state observation")
        viewModelScope.launch {
            authViewModel.authState.collect { authState ->
                android.util.Log.d("CartViewModel", "Auth state changed: $authState")
                when (authState) {
                    is com.rawskinn.app.AuthState.Authenticated -> {
                        android.util.Log.d("CartViewModel", "User authenticated: ${authState.user.uid}, updating cart count")
                        // User is authenticated, update cart count
                        _cartItemCount.value = authViewModel.getCartItemCount()
                        _error.value = null
                    }
                    is com.rawskinn.app.AuthState.Unauthenticated -> {
                        android.util.Log.d("CartViewModel", "User unauthenticated, clearing cart")
                        // User logged out, clear cart
                        _cartItemCount.value = 0
                        _error.value = null
                    }
                    is com.rawskinn.app.AuthState.Loading -> {
                        android.util.Log.d("CartViewModel", "Auth state loading")
                        // Authentication is loading, do nothing
                    }
                }
            }
        }
    }

    // Add product to cart with safe error handling
    fun addToCart(product: Product, quantity: Int = 1) {
        if (product.id.isEmpty()) {
            _error.value = "Invalid product"
            return
        }

        viewModelScope.launch {
            _error.value = null

            try {
                // Debug logging
                android.util.Log.d("CartViewModel", "Adding product to cart: ${product.name}")

                // Delegate to AuthViewModel
                authViewModel.addToCart(product.id, maxOf(1, quantity))

                android.util.Log.d("CartViewModel", "Successfully added ${product.name} to cart")
            } catch (e: Exception) {
                android.util.Log.e("CartViewModel", "Exception adding ${product.name} to cart: ${e.message}")
                _error.value = e.message ?: "Failed to add item to cart"
            }
        }
    }

    // Update item quantity with safe values
    fun updateItemQuantity(productId: String, quantity: Int) {
        if (productId.isEmpty()) {
            _error.value = "Invalid product ID"
            return
        }

        viewModelScope.launch {
            _error.value = null

            try {
                authViewModel.updateCartItemQuantity(productId, maxOf(0, quantity))
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to update quantity"
            }
        }
    }

    // Remove item from cart
    fun removeFromCart(productId: String) {
        updateItemQuantity(productId, 0)
    }

    // Clear entire cart
    fun clearCart() {
        viewModelScope.launch {
            _error.value = null

            try {
                authViewModel.clearCart()
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to clear cart"
            }
        }
    }

    // Get cart items
    fun getCartItems(): Map<String, Map<String, Any>> {
        return authViewModel.getCartItems()
    }

    // Get total items (already available via cartItemCount)
    fun getTotalItems(): Int {
        return _cartItemCount.value
    }

    // Check if cart is empty
    fun isCartEmpty(): Boolean {
        return _cartItemCount.value == 0
    }

    // Clear error message
    fun clearError() {
        _error.value = null
    }

    // Refresh cart data (triggered by auth state changes)
    fun refreshCart() {
        _cartItemCount.value = authViewModel.getCartItemCount()
    }
}
