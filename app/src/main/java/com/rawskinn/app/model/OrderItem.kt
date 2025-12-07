package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class OrderItem(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val price: Double = 0.0,
    val imageUrl: String = "",
    val size: Int = 0
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "", 1, 0.0, "", 0)
    
    // Helper property to calculate item total
    val itemTotal: Double
        get() = price * quantity
}
