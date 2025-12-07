package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

enum class AddressType {
    HOME, WORK, OTHER
}

@IgnoreExtraProperties
data class Address(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val addressLine1: String = "",
    val addressLine2: String? = null,
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = "India",
    val phoneNumber: String = "",
    val isDefault: Boolean = false,
    val type: String = AddressType.HOME.name,
    val createdAt: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this(
        "", "", "", "", null, "", "", "", "India",
        "", false, AddressType.HOME.name, ""
    )
    
    // Helper property to get formatted address
    val formattedAddress: String
        get() = buildString {
            append(addressLine1)
            if (!addressLine2.isNullOrBlank()) {
                append(", $addressLine2")
            }
            append("\n$city, $state $postalCode")
            append("\n$country")
        }
}
