package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties

enum class PaymentType {
    CREDIT_CARD, DEBIT_CARD, UPI, NET_BANKING, COD
}

@IgnoreExtraProperties
data class PaymentMethod(
    val id: String = "",
    val userId: String = "",
    val type: String = PaymentType.CREDIT_CARD.name,
    val lastFourDigits: String = "",
    val expiryDate: String = "",
    val cardHolderName: String = "",
    val isDefault: Boolean = false,
    val createdAt: String = ""
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", PaymentType.CREDIT_CARD.name, "", "", "", false, "")
    
    // Helper property to get display name
    val displayName: String
        get() = when (PaymentType.valueOf(type)) {
            PaymentType.CREDIT_CARD -> "Credit Card •••• $lastFourDigits"
            PaymentType.DEBIT_CARD -> "Debit Card •••• $lastFourDigits"
            PaymentType.UPI -> "UPI: $lastFourDigits"
            PaymentType.NET_BANKING -> "Net Banking"
            PaymentType.COD -> "Cash on Delivery"
        }
}
