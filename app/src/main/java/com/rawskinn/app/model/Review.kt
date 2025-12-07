package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Review(
    val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 0, // 1-5
    val comment: String = "",
    val date: String = "",
    val verified: Boolean = false,
    val helpful: Int = 0
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "", "", 0, "", "", false, 0)
}
