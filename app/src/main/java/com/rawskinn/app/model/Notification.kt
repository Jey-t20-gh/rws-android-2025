package com.rawskinn.app.model

import com.google.firebase.firestore.IgnoreExtraProperties


enum class NotificationType {
    ORDER_UPDATE, PROMOTION, GENERAL, DELIVERY, PAYMENT
}

@IgnoreExtraProperties
data class Notification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val timestamp: String = "",
    val isRead: Boolean = false,
    val type: String = NotificationType.GENERAL.name,
    val actionUrl: String? = null,
    val imageUrl: String? = null
) {
    // No-argument constructor for Firebase
    constructor() : this("", "", "", "", "", false, NotificationType.GENERAL.name, null, null)
    
    // Helper property to get notification type enum
    val notificationType: NotificationType
        get() = try {
            NotificationType.valueOf(type)
        } catch (e: IllegalArgumentException) {
            NotificationType.GENERAL
        }
}
