package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Product(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val salePrice: Double? = null,
    val imageUrls: List<String> = emptyList(),
    val isOnSale: Boolean = false,
    val isFavorite: Boolean = false,
    val shortDescription: String = "",
    val longDescription: String = "",
    val size: Int = 0,
    val stock: Int = 0,
    val category: String = "",
    val relatedProductIds: List<String> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this(
        "", "", 0.0, null, emptyList(), false, false,
        "", "", 0, 0, "", emptyList(), "", ""
    )
    
    // Helper property to get effective price
    val effectivePrice: Double
        get() = salePrice ?: price
}
