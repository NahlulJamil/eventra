package com.nahluljamil0075.admin.ui.screen.pergantian

import androidx.annotation.StringRes
import com.nahluljamil0075.admin.R

enum class PanitiaStatus(@StringRes val labelRes: Int) {
    DONE(R.string.pergantian_status_done),
    ACTIVE(R.string.pergantian_status_active)
}

data class PanitiaAccount(
    val userId: String = "",
    val name: String,
    val email: String = "",
    val photoUrl: String = "",
    val nim: String,
    val programStudy: String,
    val eventTitle: String,
    val eventDate: String,
    val organization: String,
    val status: PanitiaStatus
)

val dummyPanitiaList: List<PanitiaAccount> = listOf(
    PanitiaAccount(
        name = "Nahlul Jamil Azrirrahman",
        nim = "607062400075",
        programStudy = "D3 Rekayasa Perangkat Lunak Aplikasi",
        eventTitle = "National Student AI Innovation Challenge 2025",
        eventDate = "15 Desember 2026",
        organization = "Chevalier",
        status = PanitiaStatus.DONE
    ),
    PanitiaAccount(
        name = "Wanda Margaretha Ujung",
        nim = "607062430002",
        programStudy = "D3 Rekayasa Perangkat Lunak Aplikasi",
        eventTitle = "Workshop Cloud Computing & DevOps Practitioner",
        eventDate = "20 Desember 2026",
        organization = "Hima",
        status = PanitiaStatus.DONE
    )
)
