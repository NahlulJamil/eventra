package com.wanda0002.mobpro2m.data

data class ProposalStatusItem(
    val id: String = "",
    val namaEvent: String = "",
    val status: String = "PENDING",
    val tanggalDiajukan: String = "-",
    val createdAtMillis: Long = 0L,
    val posterFileName: String = "",
    val proposalFileName: String = "",
    val rejectionReason: String = ""
)