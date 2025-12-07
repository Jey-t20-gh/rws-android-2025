package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties


@IgnoreExtraProperties
data class Favorite(
    val productId: String = "",
    val addedAt: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this("", "")
}
