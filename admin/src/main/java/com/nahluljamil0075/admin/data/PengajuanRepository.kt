package com.nahluljamil0075.admin.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class PengajuanRepository {

    private val firestore = FirebaseFirestore.getInstance()

    fun observePengajuan(
        onData: (List<PengajuanDoc>) -> Unit,
        onError: () -> Unit
    ): ListenerRegistration =
        firestore.collection(COLLECTION_PENGAJUAN)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError()
                    return@addSnapshotListener
                }
                onData(snapshot?.documents?.map { it.toPengajuanDoc() }.orEmpty())
            }

    fun approve(
        pengajuan: PengajuanDoc,
        adminUid: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (pengajuan.userId.isBlank()) {
            onError("Data pengaju tidak lengkap.")
            return
        }

        val pengajuanRef = firestore.collection(COLLECTION_PENGAJUAN).document(pengajuan.id)
        val userRef = firestore.collection(COLLECTION_USERS).document(pengajuan.userId)
        val eventRef = firestore.collection(COLLECTION_EVENTS).document()
        val notificationRef = firestore
            .collection(COLLECTION_USERS)
            .document(pengajuan.userId)
            .collection(COLLECTION_NOTIFICATIONS)
            .document()

        firestore.runTransaction { transaction ->
            val pengajuanSnapshot = transaction.get(pengajuanRef)
            if (pengajuanSnapshot.getString("status") != STATUS_PENDING) {
                throw IllegalStateException("Pengajuan ini sudah diproses.")
            }

            val userSnapshot = transaction.get(userRef)
            if (!userSnapshot.exists()) {
                throw IllegalStateException("Akun pengaju tidak ditemukan.")
            }
            if (userSnapshot.getString("role") != UserRole.MAHASISWA) {
                throw IllegalStateException("Pengaju bukan mahasiswa.")
            }
            if (!userSnapshot.getString("activeEventId").isNullOrBlank()) {
                throw IllegalStateException("Pengaju sedang memegang event lain.")
            }

            transaction.update(
                pengajuanRef,
                mapOf(
                    "status" to STATUS_APPROVED,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "reviewedBy" to adminUid,
                    "eventId" to eventRef.id
                )
            )

            transaction.update(
                userRef,
                mapOf(
                    "role" to UserRole.PANITIA,
                    "activeEventId" to eventRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            transaction.set(eventRef, eventDocument(pengajuan))

            transaction.set(
                notificationRef,
                notificationDocument(
                    title = "Pengajuan Event Disetujui! \uD83C\uDF89",
                    body = "Selamat! Pengajuan event '${pengajuan.namaEvent}' Anda telah disetujui. Peran Anda telah diperbarui menjadi Panitia.",
                    eventId = eventRef.id
                )
            )
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onError(error.message ?: "Gagal menyetujui pengajuan.")
            }
    }

    fun reject(
        pengajuan: PengajuanDoc,
        adminUid: String,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (pengajuan.userId.isBlank()) {
            onError("Data pengaju tidak lengkap.")
            return
        }

        val pengajuanRef = firestore.collection(COLLECTION_PENGAJUAN).document(pengajuan.id)
        val notificationRef = firestore
            .collection(COLLECTION_USERS)
            .document(pengajuan.userId)
            .collection(COLLECTION_NOTIFICATIONS)
            .document()

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(pengajuanRef)
            if (snapshot.getString("status") != STATUS_PENDING) {
                throw IllegalStateException("Pengajuan ini sudah diproses.")
            }

            transaction.update(
                pengajuanRef,
                mapOf(
                    "status" to STATUS_REJECTED,
                    "rejectionReason" to reason,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "reviewedBy" to adminUid
                )
            )

            val reasonText = if (reason.isNotBlank()) "Alasan: $reason" else ""
            transaction.set(
                notificationRef,
                notificationDocument(
                    title = "Pengajuan Event Ditolak \u274C",
                    body = "Mohon maaf, pengajuan event '${pengajuan.namaEvent}' belum dapat disetujui. $reasonText".trim(),
                    eventId = ""
                )
            )
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onError(error.message ?: "Gagal menolak pengajuan.")
            }
    }

    private fun notificationDocument(
        title: String,
        body: String,
        eventId: String
    ): Map<String, Any?> = mapOf(
        "title" to title,
        "body" to body,
        "type" to "pembaruan",
        "tag" to "Pembaruan Status",
        "eventId" to eventId,
        "createdAt" to FieldValue.serverTimestamp(),
        "isRead" to false,
        "isCancelled" to false
    )

    private fun eventDocument(pengajuan: PengajuanDoc): Map<String, Any?> {
        val dateText = if (pengajuan.jamMulai.isNotBlank() && pengajuan.jamSelesai.isNotBlank()) {
            "${pengajuan.tanggalEvent} \u2022 ${pengajuan.jamMulai} - ${pengajuan.jamSelesai}"
        } else {
            pengajuan.tanggalEvent
        }

        return mapOf(
            "pengajuanId" to pengajuan.id,
            "ownerId" to pengajuan.userId,
            "ownerEmail" to pengajuan.email,
            "status" to "ACTIVE",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
            "title" to pengajuan.namaEvent,
            "bannerTitle" to pengajuan.kategori.uppercase(),
            "bannerSubtitle" to pengajuan.penyelenggara,
            "category" to pengajuan.kategori,
            "categoryBadge" to pengajuan.kategori,
            "dateText" to dateText,
            "location" to pengajuan.lokasi,
            "organizer" to pengajuan.penyelenggara,
            "statusBadge" to "UPCOMING",
            "isPopular" to false,
            "interestCount" to 0,
            "deskripsi" to pengajuan.deskripsi,
            "linkMaps" to pengajuan.linkMaps,
            "tanggalBuka" to pengajuan.tanggalBuka,
            "tanggalTutup" to pengajuan.tanggalTutup,
            "linkPendaftaran" to pengajuan.linkPendaftaran,
            "persyaratan" to pengajuan.persyaratan,
            "namaKontak" to pengajuan.namaKontak,
            "nomorKontak" to pengajuan.nomorKontak,
            "posterUrl" to pengajuan.posterUrl,
            "proposalUrl" to pengajuan.proposalUrl,
            "description" to pengajuan.deskripsi,
            "venue" to pengajuan.lokasi,
            "mapsUrl" to pengajuan.linkMaps,
            "startDate" to pengajuan.tanggalEvent,
            "startTime" to pengajuan.jamMulai,
            "endTime" to pengajuan.jamSelesai,
            "registrationOpen" to pengajuan.tanggalBuka,
            "registrationClose" to pengajuan.tanggalTutup,
            "registrationUrl" to pengajuan.linkPendaftaran,
            "requirements" to pengajuan.persyaratan,
            "contactName" to pengajuan.namaKontak,
            "contactPhone" to pengajuan.nomorKontak
        )
    }

    private companion object {
        const val COLLECTION_PENGAJUAN = "pengajuan_events"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_EVENTS = "events"
        const val COLLECTION_NOTIFICATIONS = "notifications"
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
    }
}
