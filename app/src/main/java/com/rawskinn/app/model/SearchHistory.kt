package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class SearchHistory(
    val id: String = "",
    val query: String = "",
    val timestamp: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "")
}
