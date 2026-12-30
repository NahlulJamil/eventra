package com.wanda0002.mobpro2m.ui.viewmodel

import com.wanda0002.mobpro2m.data.EventItem

data class HomeUiState(
    val userName: String = "Mahasiswa",
    val photoUrl: String? = null,
    val events: List<EventItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedCategory: String = "Semua",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)