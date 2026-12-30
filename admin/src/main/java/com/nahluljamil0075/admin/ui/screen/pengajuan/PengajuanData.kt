package com.nahluljamil0075.admin.ui.screen.pengajuan

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.nahluljamil0075.admin.R
import com.nahluljamil0075.admin.data.PengajuanDoc
import java.text.SimpleDateFormat
import java.util.Locale

enum class PengajuanCategory(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val posterStart: Color,
    val posterEnd: Color
) {
    SEMINAR(
        labelRes = R.string.pengajuan_category_seminar,
        icon = Icons.Filled.Groups,
        posterStart = Color(0xFF0EA5A5),
        posterEnd = Color(0xFF0B3B5A)
    ),
    WORKSHOP(
        labelRes = R.string.pengajuan_category_workshop,
        icon = Icons.Filled.Build,
        posterStart = Color(0xFF0EA5E9),
        posterEnd = Color(0xFF0B2A4A)
    ),
    KOMPETISI(
        labelRes = R.string.pengajuan_category_competition,
        icon = Icons.Filled.EmojiEvents,
        posterStart = Color(0xFF1D4ED8),
        posterEnd = Color(0xFF0B1F3A)
    ),
    OLAHRAGA(
        labelRes = R.string.pengajuan_category_sports,
        icon = Icons.Filled.SportsSoccer,
        posterStart = Color(0xFF16A34A),
        posterEnd = Color(0xFF0B3B24)
    ),
    AKADEMIK(
        labelRes = R.string.pengajuan_category_academic,
        icon = Icons.Filled.School,
        posterStart = Color(0xFF7C3AED),
        posterEnd = Color(0xFF2A1153)
    ),
    ORGANISASI(
        labelRes = R.string.pengajuan_category_organization,
        icon = Icons.Filled.Groups,
        posterStart = Color(0xFFEA580C),
        posterEnd = Color(0xFF4A1B04)
    ),
    LAINNYA(
        labelRes = R.string.pengajuan_category_other,
        icon = Icons.Filled.Event,
        posterStart = Color(0xFF475569),
        posterEnd = Color(0xFF0F172A)
    );

    companion object {
        fun fromRaw(raw: String): PengajuanCategory {
            val value = raw.lowercase()
            return when {
                value.contains("seminar") -> SEMINAR
                value.contains("workshop") -> WORKSHOP
                value.contains("kompetisi") || value.contains("competition") -> KOMPETISI
                value.contains("olahraga") || value.contains("sport") -> OLAHRAGA
                value.contains("akademik") || value.contains("academic") -> AKADEMIK
                value.contains("organisasi") || value.contains("organization") -> ORGANISASI
                else -> LAINNYA
            }
        }
    }
}

enum class PengajuanStatus(@StringRes val labelRes: Int) {
    PENDING(R.string.pengajuan_status_pending),
    APPROVED(R.string.pengajuan_status_approved),
    REJECTED(R.string.pengajuan_status_rejected);

    companion object {
        fun fromRaw(raw: String): PengajuanStatus = when (raw.uppercase()) {
            "APPROVED" -> APPROVED
            "REJECTED" -> REJECTED
            else -> PENDING
        }
    }
}

data class PengajuanEvent(
    val id: String,
    val category: PengajuanCategory,
    val status: PengajuanStatus,
    val title: String,
    val applicantName: String,
    val applicantEmail: String,
    val organization: String,
    val schedule: String,
    val scheduleRange: String,
    val scheduleTime: String,
    val registrationRange: String,
    val submittedAt: String,
    val createdAtMillis: Long?,
    val reviewedAt: String,
    val description: String,
    val venueName: String,
    val mapsUrl: String,
    val requirements: List<String>,
    val contactName: String,
    val contactPhone: String,
    val posterUrl: String,
    val proposalUrl: String,
    val registrationUrl: String,
    val rejectionReason: String,
    val source: PengajuanDoc
)

fun PengajuanDoc.toPengajuanEvent(applicantName: String): PengajuanEvent {
    val name = applicantName.ifBlank {
        email.substringBefore("@").ifBlank { "-" }
    }
    val scheduleRange = tanggalEvent.ifBlank { "-" }
    val scheduleTime = listOf(jamMulai, jamSelesai)
        .filter { it.isNotBlank() }
        .joinToString(" - ")
        .let { if (it.isBlank()) "" else "$it WIB" }

    return PengajuanEvent(
        id = id,
        category = PengajuanCategory.fromRaw(kategori),
        status = PengajuanStatus.fromRaw(status),
        title = namaEvent.ifBlank { "-" },
        applicantName = name,
        applicantEmail = email,
        organization = penyelenggara.ifBlank { "-" },
        schedule = listOf(scheduleRange, scheduleTime)
            .filter { it.isNotBlank() }
            .joinToString(" - "),
        scheduleRange = scheduleRange,
        scheduleTime = scheduleTime,
        registrationRange = listOf(tanggalBuka, tanggalTutup)
            .filter { it.isNotBlank() }
            .joinToString(" - "),
        submittedAt = formatDate(createdAt),
        createdAtMillis = createdAt?.toDate()?.time,
        reviewedAt = formatDateTime(reviewedAt),
        description = deskripsi.ifBlank { "-" },
        venueName = lokasi.ifBlank { "-" },
        mapsUrl = linkMaps,
        requirements = persyaratan
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() },
        contactName = namaKontak,
        contactPhone = nomorKontak,
        posterUrl = posterUrl,
        proposalUrl = proposalUrl,
        registrationUrl = linkPendaftaran,
        rejectionReason = rejectionReason,
        source = this
    )
}

private const val SUPABASE_STORAGE_BASE_URL = "https://quxshphsvixxmbawrhta.supabase.co/storage/v1/object/public/eventra-poster/"

fun resolveFileUrl(url: String): String? {
    val cleanUrl = url.trim()
    if (cleanUrl.isBlank()) return null

    if (cleanUrl.contains("drive.google.com")) {
        val fileId = FILE_ID_PATH.find(cleanUrl)?.groupValues?.getOrNull(1)
            ?: FILE_ID_QUERY.find(cleanUrl)?.groupValues?.getOrNull(1)
        return fileId?.let { "https://drive.google.com/thumbnail?id=$it&sz=w1000" }
    }

    if (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
        return cleanUrl
    }

    return "$SUPABASE_STORAGE_BASE_URL${cleanUrl.trimStart('/')}"
}

fun driveImageUrl(url: String): String? = resolveFileUrl(url)

private val FILE_ID_PATH = Regex("""/d/([a-zA-Z0-9_-]+)""")
private val FILE_ID_QUERY = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")
private val DATE_FORMAT = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))
private val DATE_TIME_FORMAT = SimpleDateFormat("d MMMM yyyy, HH.mm", Locale("id", "ID"))

private fun formatDate(timestamp: Timestamp?): String =
    timestamp?.toDate()?.let { DATE_FORMAT.format(it) } ?: "-"

private fun formatDateTime(timestamp: Timestamp?): String =
    timestamp?.toDate()?.let { DATE_TIME_FORMAT.format(it) } ?: "-"

@Composable
fun relativeTimeLabel(millis: Long?): String {
    if (millis == null) return stringResource(R.string.kosong)
    val minutes = ((System.currentTimeMillis() - millis) / 60000).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.time_just_now)
        minutes < 60 -> stringResource(R.string.time_minutes_ago, minutes)
        minutes < 1440 -> stringResource(R.string.time_hours_ago, minutes / 60)
        else -> stringResource(R.string.time_days_ago, minutes / 1440)
    }
}
