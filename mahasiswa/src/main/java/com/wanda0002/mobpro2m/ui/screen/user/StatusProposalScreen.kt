package com.wanda0002.mobpro2m.ui.screen.user

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale
import com.wanda0002.mobpro2m.data.ProposalStatusItem
import com.wanda0002.mobpro2s.ui.components.ProfileAvatarButton

@Composable
fun StatusProposalScreen(
    onBack: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var filter by remember { mutableStateOf("Semua") }
    var proposals by remember { mutableStateOf<List<ProposalStatusItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            isLoading = false
            errorMessage = "Silakan login terlebih dahulu."
            onDispose { }
        } else {
            val dateFormat = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))
            val listener = FirebaseFirestore.getInstance()
                .collection("pengajuan_events")
                .whereEqualTo("userId", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        isLoading = false
                        errorMessage = error.localizedMessage ?: "Gagal memuat status proposal."
                        return@addSnapshotListener
                    }

                    val list = snapshot?.documents?.map { doc ->
                        val timestamp = doc.getTimestamp("createdAt")?.toDate()
                        val posterPath = doc.getString("posterUrl").orEmpty()
                        val proposalPath = doc.getString("proposalUrl").orEmpty()
                        val rawStatus = doc.getString("status").orEmpty().trim().uppercase()
                        val normalizedStatus = when (rawStatus) {
                            "APPROVED", "DISETUJUI", "ACC" -> "APPROVED"
                            "REJECTED", "DITOLAK" -> "REJECTED"
                            else -> "PENDING"
                        }

                        ProposalStatusItem(
                            id = doc.id,
                            namaEvent = doc.getString("namaEvent").orEmpty().ifBlank { "Tanpa Judul" },
                            status = normalizedStatus,
                            tanggalDiajukan = if (timestamp != null) {
                                "Diajukan ${dateFormat.format(timestamp)}"
                            } else {
                                "Baru saja diajukan"
                            },
                            createdAtMillis = timestamp?.time ?: 0L,
                            posterFileName = posterPath.substringAfterLast("/").ifBlank { "poster.jpg" },
                            proposalFileName = proposalPath.substringAfterLast("/").ifBlank { "proposal.pdf" },
                            rejectionReason = doc.getString("rejectionReason").orEmpty()
                        )
                    }?.sortedByDescending { it.createdAtMillis }.orEmpty()

                    proposals = list
                    isLoading = false
                    errorMessage = null
                }

            onDispose {
                listener.remove()
            }
        }
    }

    val pendingCount = proposals.count { it.status == "PENDING" }
    val approvedCount = proposals.count { it.status == "APPROVED" }
    val rejectedCount = proposals.count { it.status == "REJECTED" }

    val filteredProposals = remember(proposals, filter) {
        when (filter) {
            "Pending" -> proposals.filter { it.status == "PENDING" }
            "Approved" -> proposals.filter { it.status == "APPROVED" }
            "Rejected" -> proposals.filter { it.status == "REJECTED" }
            else -> proposals
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Status Proposal",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ProfileAvatarButton(
                    onClick = onProfileClick,
                    size = 34.dp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipFilter(
                    label = "Semua (${proposals.size})",
                    selected = filter == "Semua",
                    ikon = Icons.Filled.AllInclusive,
                    onClick = { filter = "Semua" }
                )
                ChipFilter(
                    label = "Pending ($pendingCount)",
                    selected = filter == "Pending",
                    warnaDot = Color(0xFFF59E0B),
                    onClick = { filter = "Pending" }
                )
                ChipFilter(
                    label = "Approved ($approvedCount)",
                    selected = filter == "Approved",
                    warnaDot = Color(0xFF22C55E),
                    onClick = { filter = "Approved" }
                )
                ChipFilter(
                    label = "Rejected ($rejectedCount)",
                    selected = filter == "Rejected",
                    warnaDot = Color(0xFFEF4444),
                    onClick = { filter = "Rejected" }
                )
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF0B1F44))
                    }
                }

                errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorMessage ?: "Terjadi kesalahan.",
                            color = Color(0xFFB91C1C),
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                    }
                }

                filteredProposals.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (proposals.isEmpty()) {
                                "Belum ada pengajuan event.\nSilakan ajukan event melalui tombol + Ajukan Event di Beranda."
                            } else {
                                "Tidak ada proposal dengan status $filter."
                            },
                            color = Color(0xFF5F6368),
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredProposals, key = { it.id }) { item ->
                            when (item.status) {
                                "APPROVED" -> {
                                    ProposalCard(
                                        tanggal = item.tanggalDiajukan,
                                        judul = item.namaEvent,
                                        badge = {
                                            BadgeStatus(
                                                label = "APPROVED",
                                                ikon = Icons.Filled.CheckCircle,
                                                bg = Color(0xFFD7F5E1),
                                                warna = Color(0xFF047857)
                                            )
                                        }
                                    ) {
                                        LampiranBox(
                                            labelPoster = "Poster Resmi",
                                            namaPoster = item.posterFileName,
                                            infoPoster = "Terunggah",
                                            posterBg = Color(0xFF0B1F44),
                                            posterIkon = Icons.Filled.Image,
                                            labelDokumen = "Dokumen ACC",
                                            namaDokumen = item.proposalFileName,
                                            infoDokumen = "Disetujui Admin",
                                            infoDokumenWarna = Color(0xFF047857),
                                            dokumenIkon = Icons.Filled.VerifiedUser,
                                            dokumenIkonWarna = Color(0xFF047857),
                                            dokumenIkonBg = Color(0xFFE6F7EC)
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        CatatanBox(
                                            judul = "Notifikasi Sistem",
                                            tag = "Live di Beranda",
                                            isi = "Selamat! Proposal acaramu telah disetujui dan dipublikasikan ke Beranda KampusEvents. Peranmu kini telah ditingkatkan menjadi 'Panitia' untuk acara ini.",
                                            ikon = Icons.Filled.Celebration,
                                            bg = Color(0xFFE6F7EC),
                                            aksen = Color(0xFF047857),
                                            teksIsi = Color(0xFF065F46)
                                        )
                                    }
                                }

                                "REJECTED" -> {
                                    ProposalCard(
                                        tanggal = item.tanggalDiajukan,
                                        judul = item.namaEvent,
                                        badge = {
                                            BadgeStatus(
                                                label = "REJECTED",
                                                ikon = Icons.Outlined.Cancel,
                                                bg = Color(0xFFFDE8E8),
                                                warna = Color(0xFFB91C1C)
                                            )
                                        }
                                    ) {
                                        LampiranBox(
                                            labelPoster = "Poster Terunggah",
                                            namaPoster = item.posterFileName,
                                            infoPoster = "Diarsipkan",
                                            posterBg = Color(0xFF8A8F9C),
                                            posterIkon = Icons.Filled.Block,
                                            labelDokumen = "Dokumen Pengajuan",
                                            namaDokumen = item.proposalFileName,
                                            infoDokumen = "Ditolak Permanen",
                                            infoDokumenWarna = Color(0xFFB91C1C),
                                            dokumenIkon = Icons.Filled.PictureAsPdf,
                                            dokumenIkonWarna = Color(0xFF5F6368),
                                            dokumenIkonBg = Color(0xFFE3E6EF)
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        CatatanBox(
                                            judul = "Alasan Penolakan Admin",
                                            tag = "Final",
                                            isi = item.rejectionReason.ifBlank {
                                                "Pengajuan tidak memenuhi ketentuan verifikasi admin."
                                            },
                                            ikon = Icons.Outlined.ErrorOutline,
                                            bg = Color(0xFFFDE8E8),
                                            aksen = Color(0xFFB91C1C),
                                            teksIsi = Color(0xFFB91C1C)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFEEF0FA))
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RemoveCircleOutline,
                                                contentDescription = null,
                                                tint = Color(0xFF5F6368),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Proposal ini telah ditutup dan tidak dapat diedit ulang. Untuk konsep kegiatan baru, silakan ajukan proposal terpisah.",
                                                fontSize = 12.sp,
                                                color = Color(0xFF5F6368)
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    ProposalCard(
                                        tanggal = item.tanggalDiajukan,
                                        judul = item.namaEvent,
                                        badge = {
                                            BadgeStatus(
                                                label = "PENDING",
                                                ikon = Icons.Filled.HourglassTop,
                                                bg = Color(0xFFFFEFB8),
                                                warna = Color(0xFFB45309)
                                            )
                                        }
                                    ) {
                                        LampiranBox(
                                            labelPoster = "Poster Acara",
                                            namaPoster = item.posterFileName,
                                            infoPoster = "Terunggah",
                                            posterBg = Color(0xFF0B1F44),
                                            posterIkon = Icons.Filled.Image,
                                            labelDokumen = "Dokumen Proposal",
                                            namaDokumen = item.proposalFileName,
                                            infoDokumen = "Menunggu Verifikasi",
                                            infoDokumenWarna = Color(0xFF5F6368),
                                            dokumenIkon = Icons.Filled.PictureAsPdf,
                                            dokumenIkonWarna = Color(0xFFEF4444),
                                            dokumenIkonBg = Color(0xFFFDE8E8)
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        CatatanBox(
                                            judul = "Status Verifikasi Admin",
                                            tag = "Dalam Antrean",
                                            isi = "Proposal dan berkas lampiran sedang dalam proses peninjauan oleh Admin Kemahasiswaan.",
                                            ikon = Icons.Filled.RateReview,
                                            bg = Color(0xFFFFF8DC),
                                            aksen = Color(0xFFB45309),
                                            teksIsi = Color(0xFF7A3E00)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = buildAnnotatedString {
                                                append("Status akan tetap ")
                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                                    append("PENDING")
                                                }
                                                append(" hingga verifikasi diselesaikan oleh admin.")
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Center,
                                            fontSize = 12.sp,
                                            color = Color(0xFF5F6368)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    ikon: ImageVector? = null,
    warnaDot: Color? = null
) {
    val warnaTeks = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ikon != null) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = warnaTeks,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (warnaDot != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(warnaDot)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = warnaTeks,
            maxLines = 1
        )
    }
}

@Composable
private fun ProposalCard(
    tanggal: String,
    judul: String,
    badge: @Composable () -> Unit,
    isi: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tanggal,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            badge()
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = judul,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(14.dp))
        isi()
    }
}

@Composable
private fun BadgeStatus(
    label: String,
    ikon: ImageVector,
    bg: Color,
    warna: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = warna,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = warna
        )
    }
}

@Composable
private fun LampiranBox(
    labelPoster: String,
    namaPoster: String,
    infoPoster: String,
    posterBg: Color,
    posterIkon: ImageVector,
    labelDokumen: String,
    namaDokumen: String,
    infoDokumen: String,
    infoDokumenWarna: Color,
    dokumenIkon: ImageVector,
    dokumenIkonWarna: Color,
    dokumenIkonBg: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(posterBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = posterIkon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = labelPoster, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = namaPoster,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = infoPoster, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dokumenIkonBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = dokumenIkon,
                    contentDescription = null,
                    tint = dokumenIkonWarna,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = labelDokumen, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = namaDokumen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = infoDokumen, fontSize = 12.sp, color = infoDokumenWarna)
            }
        }
    }
}

@Composable
private fun CatatanBox(
    judul: String,
    tag: String,
    isi: String,
    ikon: ImageVector,
    bg: Color,
    aksen: Color,
    teksIsi: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(aksen.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = aksen,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = judul,
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1B1B1F)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tag,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(aksen.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = aksen,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = isi,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = teksIsi
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
fun StatusProposalScreenPreview() {
    MaterialTheme {
        StatusProposalScreen()
    }
}