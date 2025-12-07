package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.Timestamp

@IgnoreExtraProperties
data class Cart(
    val userId: String = "",
    val items: Map<String, CartItem> = emptyMap(),
    var totalItems: Int = 0,
    var totalAmount: Double = 0.0,
    val lastUpdated: Timestamp = com.google.firebase.Timestamp.now(),
    val isActive: Boolean = true,
    val guestCartId: String? = null // For guest → user migration
) {
    // No-argument constructor for Firebase
    constructor() : this("", emptyMap(), 0, 0.0, com.google.firebase.Timestamp.now(), true, null)

    // Helper properties for calculations
    val subtotal: Double
        get() = totalAmount

    fun calculateTax(taxRate: Double = 0.18): Double {
        return subtotal * taxRate
    }

    fun calculateTotal(taxRate: Double = 0.18, shippingCost: Double = 50.0): Double {
        return subtotal + calculateTax(taxRate) + shippingCost
    }

    val itemCount: Int
        get() = totalItems
}

@IgnoreExtraProperties
data class CartItem(
    val productId: String = "",
    val quantity: Int = 1,
    val addedAt: Timestamp = com.google.firebase.Timestamp.now(),
    val productSnapshot: Product? = null, // Cached product data for offline use
    val selectedSize: String? = null,
    val specialInstructions: String? = null
) {
    // No-argument constructor for Firebase
    constructor() : this("", 1, com.google.firebase.Timestamp.now(), null, null, null)

    // Helper properties
    val itemTotal: Double
        get() = (productSnapshot?.effectivePrice ?: 0.0) * quantity
}
