package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

enum class OrderStatus {
    PENDING, PROCESSING, SHIPPED, DELIVERED, CANCELLED, REFUNDED
}

@IgnoreExtraProperties
data class Order(
    val id: String = "",
    val userId: String = "",
    val orderDate: String = "",
    val status: String = OrderStatus.PENDING.name,
    val items: Map<String, OrderItem> = emptyMap(),
    val shippingAddress: Address? = null,
    val paymentMethod: PaymentMethod? = null,
    val subtotal: Double = 0.0,
    val tax: Double = 0.0,
    val shippingCost: Double = 0.0,
    val totalAmount: Double = 0.0,
    val trackingNumber: String? = null,
    val estimatedDelivery: String? = null,
    val deliveredAt: String? = null,
    val notes: String? = null
) {
    // No-argument constructor for Firebase
    constructor() : this(
        "", "", "", OrderStatus.PENDING.name, emptyMap(), null, null,
        0.0, 0.0, 0.0, 0.0, null, null, null, null
    )
    
    // Helper property to get order status enum
    val orderStatus: OrderStatus
        get() = try {
            OrderStatus.valueOf(status)
        } catch (e: IllegalArgumentException) {
            OrderStatus.PENDING
        }
    
    // Helper property to check if order can be cancelled
    val canBeCancelled: Boolean
        get() = orderStatus in listOf(OrderStatus.PENDING, OrderStatus.PROCESSING)
}
