package com.rawskinn.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rawskinn.app.model.Product
import com.rawskinn.app.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductViewModel : ViewModel() {
    private val repository = ProductRepository()
    
    // Products state
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    
    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Error state
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        loadProducts()
    }
    
    fun loadProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            val result = repository.getAllProducts()
            result.onSuccess { productList ->
                _products.value = productList
            }.onFailure { exception ->
                _error.value = exception.message ?: "Failed to load products"
            }
            
            _isLoading.value = false
        }
    }
    
    fun getProductById(productId: String): Product? {
        return _products.value.find { it.id == productId }
    }
    
    fun searchProducts(query: String): List<Product> {
        if (query.isBlank()) return _products.value
        
        return _products.value.filter { product ->
            product.name.contains(query, ignoreCase = true) ||
            product.shortDescription.contains(query, ignoreCase = true) ||
            product.category.contains(query, ignoreCase = true)
        }
    }
    
    fun getProductsByCategory(category: String): List<Product> {
        return _products.value.filter { it.category == category }
    }
    
    fun getProductsByIds(ids: List<String>): List<Product> {
        return _products.value.filter { product ->
            ids.contains(product.id)
        }
    }
}
