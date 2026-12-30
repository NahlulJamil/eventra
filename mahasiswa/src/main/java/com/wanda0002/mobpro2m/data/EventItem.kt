package com.wanda0002.mobpro2m.data

data class EventItem(
    val id: String = "",
    val title: String = "",
    val bannerTitle: String = "",
    val bannerSubtitle: String = "",
    val category: String = "",
    val categoryBadge: String = "",
    val dateText: String = "",
    val location: String = "",
    val organizer: String = "",
    val statusBadge: String = "UPCOMING",
    val isPopular: Boolean = false,
    val interestCount: Int = 0,
    val deskripsi: String = "",
    val linkMaps: String = "",
    val tanggalBuka: String = "",
    val tanggalTutup: String = "",
    val linkPendaftaran: String = "",
    val persyaratan: String = "",
    val namaKontak: String = "",
    val nomorKontak: String = "",
    val posterUrl: String = ""
)