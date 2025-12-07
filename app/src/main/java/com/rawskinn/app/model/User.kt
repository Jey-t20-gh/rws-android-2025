package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String? = null,
    val profileImageUrl: String? = null,
    val dateJoined: String = "",
    val lastLogin: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "", null, null, "", "")
}
