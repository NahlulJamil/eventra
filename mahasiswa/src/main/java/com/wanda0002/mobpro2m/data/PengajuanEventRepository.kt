package com.wanda0002.mobpro2m.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException

data class PengajuanEventData(
    val namaEvent: String,
    val kategori: String,
    val penyelenggara: String,
    val deskripsi: String,
    val lokasi: String,
    val linkMaps: String,
    val tanggalEvent: String,
    val jamMulai: String,
    val jamSelesai: String,
    val tanggalBuka: String,
    val tanggalTutup: String,
    val linkPendaftaran: String,
    val persyaratan: String,
    val namaKontak: String,
    val nomorKontak: String,
    val posterUrl: String,
    val proposalUrl: String
)

class PengajuanEventRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun kirimPengajuan(
        data: PengajuanEventData,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null) {
            onError("Silakan login terlebih dahulu.")
            return
        }

        if (!pathSupabaseValid(data.posterUrl, user.uid, "poster") ||
            !pathSupabaseValid(data.proposalUrl, user.uid, "proposal")
        ) {
            onError("Unggah poster dan proposal terlebih dahulu.")
            return
        }

        firestore.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->

                val role = document.getString("role")

                if (role != "mahasiswa") {
                    onError("Hanya mahasiswa yang dapat mengajukan event.")
                    return@addOnSuccessListener
                }

                val pengajuan = hashMapOf(
                    "userId" to user.uid,
                    "email" to (user.email ?: ""),
                    "namaEvent" to data.namaEvent,
                    "kategori" to data.kategori,
                    "penyelenggara" to data.penyelenggara,
                    "deskripsi" to data.deskripsi,
                    "lokasi" to data.lokasi,
                    "linkMaps" to data.linkMaps,
                    "tanggalEvent" to data.tanggalEvent,
                    "jamMulai" to data.jamMulai,
                    "jamSelesai" to data.jamSelesai,
                    "tanggalBuka" to data.tanggalBuka,
                    "tanggalTutup" to data.tanggalTutup,
                    "linkPendaftaran" to data.linkPendaftaran,
                    "persyaratan" to data.persyaratan,
                    "namaKontak" to data.namaKontak,
                    "nomorKontak" to data.nomorKontak,
                    "posterUrl" to data.posterUrl,
                    "proposalUrl" to data.proposalUrl,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val applicantName = document.getString("name").orEmpty().ifBlank { user.displayName.orEmpty().ifBlank { user.email.orEmpty().substringBefore("@") } }

                firestore.collection("pengajuan_events")
                    .add(pengajuan)
                    .addOnSuccessListener { hasil ->
                        kirimNotifikasiFcmKeAdmin(data.namaEvent, applicantName)
                        onSuccess(hasil.id)
                    }
                    .addOnFailureListener { error ->
                        onError(
                            error.message ?: "Gagal mengirim pengajuan."
                        )
                    }
            }
            .addOnFailureListener { error ->
                onError(
                    error.message ?: "Gagal memeriksa akun."
                )
            }
    }

    private fun kirimNotifikasiFcmKeAdmin(namaEvent: String, namaPengaju: String) {
        val client = OkHttpClient()
        val json = JSONObject().apply {
            put("to", "/topics/admin_notifications")
            put("priority", "high")
            put("notification", JSONObject().apply {
                put("title", "Pengajuan Event Baru! 📋")
                put("body", "Event '$namaEvent' diajukan oleh $namaPengaju")
                put("sound", "default")
            })
            put("data", JSONObject().apply {
                put("title", "Pengajuan Event Baru! 📋")
                put("body", "Event '$namaEvent' diajukan oleh $namaPengaju")
            })
        }

        val requestBody = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("https://fcm.googleapis.com/fcm/send")
            .addHeader("Authorization", "key=AIzaSyCen1dyOmpdWGXKKnAFubpydWj_csXVfS0")
            .post(requestBody)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                response.close()
            }
        })
    }

    private fun pathSupabaseValid(
        path: String,
        userId: String,
        jenisFile: String
    ): Boolean {
        val prefix = "$userId/$jenisFile/"

        if (!path.startsWith(prefix)) {
            return false
        }

        val namaFile = path.removePrefix(prefix)

        val format = when (jenisFile) {
            "poster" -> "(jpg|png)"
            "proposal" -> "pdf"
            else -> return false
        }

        return Regex(
            "^[0-9a-fA-F-]{36}\\.$format$"
        ).matches(namaFile)
    }
}
