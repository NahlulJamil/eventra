package com.wanda0002.mobpro2m.data

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class HasilUpload(
    val posterId: String,
    val proposalId: String,
    val posterPath: String,
    val proposalPath: String
)

class UploadPengajuanApi(
    context: Context,
    private val serverUrl: String = EventraApiConfig.SUPABASE_URL,
    private val anonKey: String = EventraApiConfig.SUPABASE_ANON_KEY,
    private val bucketName: String = EventraApiConfig.POSTER_BUCKET
) {
    private val resolver = context.applicationContext.contentResolver
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    private fun buatFileBody(
        uri: Uri,
        mimeType: String
    ): RequestBody {
        return object : RequestBody() {
            override fun contentType() = mimeType.toMediaType()

            override fun writeTo(sink: BufferedSink) {
                val input = resolver.openInputStream(uri)
                    ?: throw IOException("File tidak dapat dibuka.")

                input.use {
                    sink.writeAll(it.source())
                }
            }
        }
    }

    private fun uploadSatuFile(
        uri: Uri,
        mimeType: String,
        objectPath: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        val uploadUrl = "${serverUrl.trimEnd('/')}/storage/v1/object/$bucketName/$objectPath"

        val request = Request.Builder()
            .url(uploadUrl)
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $anonKey")
            .header("x-upsert", "true")
            .post(buatFileBody(uri, mimeType))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onComplete(Result.failure(IOException(e.message ?: "Gagal mengunggah berkas ke Supabase.")))
            }

            override fun onResponse(call: Call, response: okhttp3.Response) {
                response.use {
                    val bodyText = it.body.string()
                    if (!it.isSuccessful) {
                        val detail = runCatching {
                            JSONObject(bodyText).optString("message").ifBlank { bodyText }
                        }.getOrDefault(bodyText)

                        onComplete(Result.failure(IOException("Upload Supabase gagal (${it.code}): $detail")))
                        return
                    }

                    onComplete(Result.success(Unit))
                }
            }
        })
    }

    fun upload(
        posterUri: Uri,
        proposalUri: Uri,
        onSuccess: (HasilUpload) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            onError("Silakan login terlebih dahulu.")
            return
        }

        if (anonKey.isBlank() || anonKey.startsWith("TEMPEL_")) {
            onError("Supabase anon key belum diisi.")
            return
        }

        val isPng = resolver.getType(posterUri) == "image/png"
        val posterMime = if (isPng) "image/png" else "image/jpeg"
        val ext = if (isPng) "png" else "jpg"

        val posterId = UUID.randomUUID().toString()
        val proposalId = UUID.randomUUID().toString()
        val posterPath = "$uid/poster/$posterId.$ext"
        val proposalPath = "$uid/proposal/$proposalId.pdf"

        uploadSatuFile(
            uri = posterUri,
            mimeType = posterMime,
            objectPath = posterPath
        ) { posterResult ->
            if (posterResult.isFailure) {
                val errMsg = posterResult.exceptionOrNull()?.message ?: "Gagal mengunggah poster."
                mainHandler.post { onError(errMsg) }
                return@uploadSatuFile
            }

            uploadSatuFile(
                uri = proposalUri,
                mimeType = "application/pdf",
                objectPath = proposalPath
            ) { proposalResult ->
                if (proposalResult.isFailure) {
                    val errMsg = proposalResult.exceptionOrNull()?.message ?: "Gagal mengunggah proposal."
                    mainHandler.post { onError(errMsg) }
                    return@uploadSatuFile
                }

                val hasil = HasilUpload(
                    posterId = posterId,
                    proposalId = proposalId,
                    posterPath = posterPath,
                    proposalPath = proposalPath
                )

                mainHandler.post {
                    onSuccess(hasil)
                }
            }
        }
    }
}