package com.nahluljamil0075.admin.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

data class PengajuanDoc(
    val id: String = "",
    val userId: String = "",
    val email: String = "",
    val namaEvent: String = "",
    val kategori: String = "",
    val penyelenggara: String = "",
    val deskripsi: String = "",
    val lokasi: String = "",
    val linkMaps: String = "",
    val tanggalEvent: String = "",
    val jamMulai: String = "",
    val jamSelesai: String = "",
    val tanggalBuka: String = "",
    val tanggalTutup: String = "",
    val linkPendaftaran: String = "",
    val persyaratan: String = "",
    val namaKontak: String = "",
    val nomorKontak: String = "",
    val posterUrl: String = "",
    val proposalUrl: String = "",
    val status: String = "PENDING",
    val rejectionReason: String = "",
    val reviewedBy: String = "",
    val createdAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

fun DocumentSnapshot.toPengajuanDoc(): PengajuanDoc = PengajuanDoc(
    id = id,
    userId = getString("userId").orEmpty(),
    email = getString("email").orEmpty(),
    namaEvent = getString("namaEvent").orEmpty(),
    kategori = getString("kategori").orEmpty(),
    penyelenggara = getString("penyelenggara").orEmpty(),
    deskripsi = getString("deskripsi").orEmpty(),
    lokasi = getString("lokasi").orEmpty(),
    linkMaps = getString("linkMaps").orEmpty(),
    tanggalEvent = getString("tanggalEvent").orEmpty(),
    jamMulai = getString("jamMulai").orEmpty(),
    jamSelesai = getString("jamSelesai").orEmpty(),
    tanggalBuka = getString("tanggalBuka").orEmpty(),
    tanggalTutup = getString("tanggalTutup").orEmpty(),
    linkPendaftaran = getString("linkPendaftaran").orEmpty(),
    persyaratan = getString("persyaratan").orEmpty(),
    namaKontak = getString("namaKontak").orEmpty(),
    nomorKontak = getString("nomorKontak").orEmpty(),
    posterUrl = getString("posterUrl").orEmpty(),
    proposalUrl = getString("proposalUrl").orEmpty(),
    status = getString("status").orEmpty().ifBlank { "PENDING" },
    rejectionReason = getString("rejectionReason").orEmpty(),
    reviewedBy = getString("reviewedBy").orEmpty(),
    createdAt = getTimestamp("createdAt"),
    reviewedAt = getTimestamp("reviewedAt")
)
