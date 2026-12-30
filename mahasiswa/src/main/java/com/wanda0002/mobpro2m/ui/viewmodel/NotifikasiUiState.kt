package com.wanda0002.mobpro2m.ui.viewmodel

import com.wanda0002.mobpro2m.data.NotificationItem

data class NotifikasiUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)