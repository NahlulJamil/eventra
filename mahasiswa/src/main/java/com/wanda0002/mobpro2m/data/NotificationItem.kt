package com.wanda0002.mobpro2m.data

data class NotificationItem(
    val id: String = "",
    val type: String = "pembaruan",
    val tag: String = "Pembaruan Info",
    val title: String = "",
    val body: String = "",
    val waktuText: String = "",
    val eventId: String = "",
    val url: String = "",
    val location: String = "",
    val extraInfo: String = "",
    val organizer: String = "",
    val isRead: Boolean = false
)