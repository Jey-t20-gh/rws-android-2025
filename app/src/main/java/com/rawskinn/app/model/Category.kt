package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties


@IgnoreExtraProperties
data class Category(
    val id: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "", 0, true)
}
