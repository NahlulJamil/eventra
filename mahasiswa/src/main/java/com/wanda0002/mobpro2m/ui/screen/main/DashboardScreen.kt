package com.wanda0002.mobpro2m.ui.screen.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.firebase.ui.auth.AuthUI
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.wanda0002.mobpro2m.ui.screen.user.DetailEvent
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.wanda0002.mobpro2s.ui.components.MainTopAppBar
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wanda0002.mobpro2m.ui.viewmodel.NotifikasiViewModel
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import com.google.firebase.firestore.FieldValue
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val PanitiaNavy = Color(0xFF102A4C)
private val PanitiaBlue = Color(0xFF1462A8)
private val PanitiaBackground = Color(0xFFF8F8FE)
private val PanitiaLight = Color(0xFFEEF2FF)
private val PanitiaMuted = Color(0xFF64748B)

private data class PanitiaEvent(
    val id: String,
    val title: String,
    val category: String,
    val organizer: String,
    val location: String,
    val description: String,
    val startDate: String,
    val startTime: String,
    val endTime: String,
    val registrationOpen: String,
    val registrationClose: String,
    val statusBadge: String
)

private fun DocumentSnapshot.toPanitiaEvent() = PanitiaEvent(
    id = id,
    title = getString("title").orEmpty().ifBlank { "Acara Kampus" },
    category = getString("category").orEmpty().ifBlank { "Kegiatan" },
    organizer = getString("organizer").orEmpty(),
    location = getString("location").orEmpty().ifBlank { getString("venue").orEmpty() },
    description = getString("description").orEmpty().ifBlank { getString("deskripsi").orEmpty() },
    startDate = getString("startDate").orEmpty(),
    startTime = getString("startTime").orEmpty(),
    endTime = getString("endTime").orEmpty(),
    registrationOpen = getString("registrationOpen").orEmpty(),
    registrationClose = getString("registrationClose").orEmpty(),
    statusBadge = getString("statusBadge").orEmpty().ifBlank { "UPCOMING" }
)

private fun tanggalRapi(tanggal: String): String {
    return try {
        val awal = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))
        awal.isLenient = false
        val hasil = awal.parse(tanggal) ?: return tanggal.ifBlank { "Belum ditentukan" }
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(hasil)
    } catch (_: Exception) {
        tanggal.ifBlank { "Belum ditentukan" }
    }
}

private fun sisaHari(tanggal: String): Long? {
    return try {
        val bagian = tanggal.split("/")
        val batas = LocalDate.of(bagian[2].toInt(), bagian[1].toInt(), bagian[0].toInt())
        ChronoUnit.DAYS.between(LocalDate.now(), batas)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun DashboardScreen(
    user: FirebaseUser,
    onNotificationClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var bukaEditTimeline by remember { mutableStateOf(false) }
    var sedangSimpanTimeline by remember { mutableStateOf(false) }
    val notifikasiViewModel: NotifikasiViewModel = viewModel()
    val keadaanNotifikasi by notifikasiViewModel.uiState.collectAsState()
    var halaman by rememberSaveable(user.uid) { mutableStateOf("dashboard") }
    var pilihanEventId by rememberSaveable(user.uid) { mutableStateOf("") }
    var halamanAsalDetail by rememberSaveable(user.uid) { mutableStateOf("dashboard") }
    var eventAktif by remember { mutableStateOf<PanitiaEvent?>(null) }
    var eventLain by remember { mutableStateOf<List<PanitiaEvent>>(emptyList()) }
    var sedangMemuat by remember { mutableStateOf(true) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var jumlahFavorit by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(user.uid) {
        val firestore = FirebaseFirestore.getInstance()
        var listenerEvent: ListenerRegistration? = null
        var listenerFavorit: ListenerRegistration? = null

        val listenerUser = firestore.collection("users").document(user.uid)
            .addSnapshotListener { snapshot, error ->
                listenerEvent?.remove()
                listenerFavorit?.remove()
                listenerEvent = null
                listenerFavorit = null
                jumlahFavorit = null

                if (error != null) {
                    sedangMemuat = false
                    pesanError = "Gagal membaca akun panitia: ${error.localizedMessage}"
                    return@addSnapshotListener
                }

                val activeEventId = snapshot?.getString("activeEventId").orEmpty()
                if (activeEventId.isBlank()) {
                    sedangMemuat = false
                    eventAktif = null
                    pesanError = "Belum ada acara aktif untuk akun ini."
                    return@addSnapshotListener
                }

                sedangMemuat = true
                listenerEvent = firestore.collection("events").document(activeEventId)
                    .addSnapshotListener { eventSnapshot, eventError ->
                        sedangMemuat = false
                        if (eventError != null) {
                            eventAktif = null
                            pesanError = eventError.localizedMessage ?: "Gagal memuat acara."
                        } else if (eventSnapshot == null || !eventSnapshot.exists()) {
                            eventAktif = null
                            pesanError = "Acara yang disetujui belum ditemukan."
                        } else if (eventSnapshot.getString("ownerId") != user.uid) {
                            eventAktif = null
                            pesanError = "Acara ini bukan milik akun yang sedang login."
                        } else {
                            eventAktif = eventSnapshot.toPanitiaEvent()
                            pesanError = null
                        }
                    }

                listenerFavorit = firestore.collection("users")
                    .whereArrayContains("favoriteEventIds", activeEventId)
                    .addSnapshotListener { snapshotFavorit, errorFavorit ->
                        jumlahFavorit = if (errorFavorit == null) snapshotFavorit?.size() else null
                    }
            }

        val listenerDaftar = firestore.collection("events")
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    eventLain = snapshot?.documents?.map { it.toPanitiaEvent() }.orEmpty()
                }
            }

        onDispose {
            listenerUser.remove()
            listenerEvent?.remove()
            listenerFavorit?.remove()
            listenerDaftar.remove()
        }
    }


    val nama = user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")
        ?: "Panitia"

    if (halaman == "detail") {
        DetailEvent(
            eventId = pilihanEventId,
            onBackClick = { halaman = halamanAsalDetail },
            onProfileClick = { halaman = "profil" },
            onRegisterClick = {},
            isPreviewOnly = true
        )
        return
    }

    BackHandler(enabled = halaman != "dashboard") {
        halaman = "dashboard"
    }

    Scaffold(
        containerColor = PanitiaBackground,
        topBar = {
            MainTopAppBar(
                title = when (halaman) {
                    "jelajahi" -> "Jelajahi Event"
                    "timeline" -> "Timeline Acara"
                    "statistik" -> "Statistik Favorit"
                    "kelola" -> "Kelola Event"
                    "notifikasi" -> "Notifikasi"
                    "profil" -> "Profil Panitia"
                    else -> "Dashboard"
                },
                subtitle = "PANITIA KAMPUS",
                onProfileClick = { halaman = "profil" },
                onBackClick = if (halaman == "dashboard") null else {
                    { halaman = "dashboard" }
                }
            )
        },
        bottomBar = {
            PanitiaBottomBar(
                aktif = halaman,
                onPilih = { tujuan ->
                    halaman = tujuan
                }
            )
        }
    ) { padding ->
        when (halaman) {
            "dashboard" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Halo, $nama 👋",
                                    color = PanitiaNavy,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                PanitiaStatus("● PANITIA AKTIF", Color(0xFFD9E8FF), PanitiaNavy)
                            }
                            Text(
                                text = "Kelola acara yang sudah disetujui Kemahasiswaan.",
                                color = PanitiaMuted,
                                fontSize = 13.sp
                            )
                        }
                    }

                    item {
                        when {
                            sedangMemuat -> Box(
                                modifier = Modifier.fillMaxWidth().height(215.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(color = PanitiaBlue) }
                            eventAktif != null -> PanitiaEventUtama(eventAktif!!, jumlahFavorit)
                            else -> PanitiaInfoKosong(pesanError ?: "Belum ada acara yang dapat dikelola.")
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Aksi Cepat Panitia", fontWeight = FontWeight.Bold, color = PanitiaNavy, fontSize = 16.sp)
                                Text("4 Pintasan", color = PanitiaMuted, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PanitiaAksi(
                                    "Kelola Event", "Lihat data & deskripsi", Icons.Filled.Event,
                                    Color(0xFFD9E8FF), Modifier.weight(1f),
                                    eventAktif != null
                                ) { halaman = "kelola" }
                                PanitiaAksi(
                                    "Atur Timeline", "Lihat jadwal acara", Icons.Filled.EditCalendar,
                                    Color(0xFFD9E8FF), Modifier.weight(1f),
                                    eventAktif != null
                                ) { halaman = "timeline" }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PanitiaAksi(
                                    "Statistik Favorit", "Lihat jumlah penyimpan", Icons.Filled.Analytics,
                                    Color(0xFFABF8DF), Modifier.weight(1f),
                                    eventAktif != null
                                ) { halaman = "statistik" }
                                PanitiaAksi(
                                    "Pratinjau Event", "Lihat tampilan publik", Icons.Filled.Visibility,
                                    Color(0xFFDCE5FF), Modifier.weight(1f),
                                    eventAktif != null
                                ) {
                                    pilihanEventId = eventAktif?.id.orEmpty()
                                    halamanAsalDetail = halaman
                                    halaman = "detail"
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Jelajahi Event Lain", fontWeight = FontWeight.Bold, color = PanitiaNavy, fontSize = 16.sp)
                                TextButton(onClick = { halaman = "jelajahi" }) {
                                    Text("Eksplorasi", fontSize = 12.sp, color = PanitiaBlue)
                                    Icon(Icons.Filled.ArrowForward, null, modifier = Modifier.size(15.dp), tint = PanitiaBlue)
                                }
                            }
                            Text(
                                "Temukan acara kampus lainnya tanpa meninggalkan dashboard panitia.",
                                color = PanitiaMuted,
                                fontSize = 12.sp
                            )
                        }
                    }

                    val acaraLain = eventLain.filter { it.id != eventAktif?.id }.take(2)
                    if (acaraLain.isEmpty()) {
                        item { Text("Belum ada acara lain untuk ditampilkan.", fontSize = 12.sp, color = PanitiaMuted) }
                    } else {
                        items(acaraLain, key = { it.id }) { event ->
                            PanitiaEventMini(event) {
                                pilihanEventId = event.id
                                halamanAsalDetail = halaman
                                halaman = "detail"

                            }
                        }
                    }

                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFE9EDFF)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Shield, null, tint = PanitiaBlue)
                                Text(
                                    "Akun panitia bisa mengelola informasi kegiatan sesuai hak akses yang diberikan admin.",
                                    fontSize = 11.sp,
                                    color = PanitiaMuted
                                )
                            }
                        }
                    }
                }
            }

            "jelajahi" -> {
                val daftar = eventLain.filter { it.id != eventAktif?.id }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("Event Kampus", color = PanitiaNavy, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    if (daftar.isEmpty()) {
                        item { PanitiaInfoKosong("Belum ada event lain di Firestore.") }
                    } else {
                        items(daftar, key = { it.id }) { event ->
                            PanitiaEventMini(event) {
                                pilihanEventId = event.id
                                halamanAsalDetail = halaman
                                halaman = "detail"
                            }
                        }
                    }
                }
            }

            "kelola" -> {
                PanitiaHalamanInfo(
                    modifier = Modifier.padding(padding),
                    judul = "Informasi Event",
                    event = eventAktif,
                    baris = listOf(
                        "Nama event" to eventAktif?.title.orEmpty(),
                        "Kategori" to eventAktif?.category.orEmpty(),
                        "Penyelenggara" to eventAktif?.organizer.orEmpty(),
                        "Lokasi" to eventAktif?.location.orEmpty(),
                        "Deskripsi" to eventAktif?.description.orEmpty()
                    ),
                    catatan = "Data ini berasal dari event yang telah disetujui admin. Pengeditan belum diaktifkan karena aturan Firestore saat ini hanya mengizinkan admin mengubah event.",
                    tombol = "Pratinjau Event",
                    onTombol = {
                        pilihanEventId = eventAktif?.id.orEmpty()
                        halamanAsalDetail = halaman
                        halaman = "detail"
                    }
                )
            }

            "timeline" -> {
                PanitiaHalamanInfo(
                    modifier = Modifier.padding(padding),
                    judul = "Jadwal Kegiatan",
                    event = eventAktif,
                    baris = listOf(
                        "Pendaftaran dibuka" to tanggalRapi(eventAktif?.registrationOpen.orEmpty()),
                        "Pendaftaran ditutup" to tanggalRapi(eventAktif?.registrationClose.orEmpty()),
                        "Tanggal event" to tanggalRapi(eventAktif?.startDate.orEmpty()),
                        "Waktu" to "${eventAktif?.startTime.orEmpty()} - ${eventAktif?.endTime.orEmpty()} WIB"
                    ),
                    catatan = "Jadwal yang ditampilkan mengikuti data pengajuan yang sudah di-ACC.",
                    tombol = "Lihat Detail Event",
                    onTombol = {
                        pilihanEventId = eventAktif?.id.orEmpty()
                        halamanAsalDetail = halaman
                        halaman = "detail"
                    },
                    tombolKedua = "Edit Jadwal",
                    onTombolKedua = {
                        bukaEditTimeline = true
                    }
                )
                if (bukaEditTimeline) {
                    eventAktif?.let { event ->
                        PanitiaDialogEditTimeline(
                            event = event,
                            sedangSimpan = sedangSimpanTimeline,
                            onTutup = {
                                if (!sedangSimpanTimeline) {
                                    bukaEditTimeline = false
                                }
                            },
                            onSimpan = { perubahan ->
                                sedangSimpanTimeline = true
                                FirebaseFirestore.getInstance()
                                    .collection("events")
                                    .document(event.id)
                                    .update(perubahan)
                                    .addOnSuccessListener {
                                        sedangSimpanTimeline = false
                                        bukaEditTimeline = false
                                        Toast.makeText(
                                            context,
                                            "Jadwal berhasil diperbarui",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .addOnFailureListener { error ->
                                        sedangSimpanTimeline = false
                                        Toast.makeText(
                                            context,
                                            error.localizedMessage ?: "Gagal menyimpan jadwal",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        )
                    }
                }
            }

            "statistik" -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Statistik Favorit", color = PanitiaNavy, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 2.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE54855), modifier = Modifier.size(38.dp))
                            Text(jumlahFavorit?.toString() ?: "-", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = PanitiaNavy)
                            Text("Mahasiswa menyimpan event ini", color = PanitiaMuted, fontSize = 13.sp)
                        }
                    }
                    Text(
                        "Jumlah ini dihitung dari daftar favorit pengguna di Firestore, bukan jumlah pendaftar resmi.",
                        color = PanitiaMuted,
                        fontSize = 12.sp
                    )
                }
            }

            "notifikasi" -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Notifikasi Panitia",
                            color = PanitiaNavy,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    when {
                        keadaanNotifikasi.isLoading -> {
                            item {
                                CircularProgressIndicator(color = PanitiaBlue)
                            }
                        }

                        keadaanNotifikasi.errorMessage != null -> {
                            item {
                                PanitiaInfoKosong("Gagal memuat notifikasi.")
                            }
                        }

                        keadaanNotifikasi.notifications.isEmpty() -> {
                            item {
                                PanitiaInfoKosong("Belum ada notifikasi.")
                            }
                        }

                        else -> {
                            items(
                                keadaanNotifikasi.notifications,
                                key = { it.id }
                            ) { notifikasi ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            notifikasiViewModel.markAsRead(notifikasi.id)

                                            if (
                                                notifikasi.eventId.isNotBlank() &&
                                                notifikasi.eventId == eventAktif?.id
                                            ) {
                                                halaman = "kelola"
                                            }
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (notifikasi.isRead) {
                                            Color.White
                                        } else {
                                            PanitiaLight
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = notifikasi.title,
                                            color = PanitiaNavy,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Text(
                                            text = notifikasi.body,
                                            color = PanitiaMuted,
                                            fontSize = 13.sp
                                        )

                                        Text(
                                            text = notifikasi.waktuText,
                                            color = PanitiaMuted,
                                            fontSize = 11.sp
                                        )

                                        if (!notifikasi.isRead) {
                                            Text(
                                                text = "Baru",
                                                color = PanitiaBlue,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "profil" -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 2.dp) {
                        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AccountCircle, null, modifier = Modifier.size(52.dp), tint = PanitiaBlue)
                            Text(nama, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PanitiaNavy)
                            Text(user.email.orEmpty(), fontSize = 13.sp, color = PanitiaMuted)
                            PanitiaStatus("PANITIA AKTIF", Color(0xFFD9E8FF), PanitiaNavy)
                        }
                    }
                    OutlinedButton(
                        onClick = { AuthUI.getInstance().signOut(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Logout")
                    }
                }
            }
        }
    }
}

@Composable
private fun PanitiaBottomBar(aktif: String, onPilih: (String) -> Unit) {
    NavigationBar(containerColor = Color.White) {
        val menu = listOf(
            Triple("dashboard", "Dashboard", Icons.Filled.Home),
            Triple("jelajahi", "Jelajahi", Icons.Filled.Explore),
            Triple("notifikasi", "Notifikasi", Icons.Filled.Notifications),
            Triple("profil", "Profil", Icons.Filled.Person)
        )
        menu.forEach { (tujuan, label, icon) ->
            NavigationBarItem(
                selected = aktif == tujuan,
                onClick = { onPilih(tujuan) },
                icon = { Icon(icon, label) },
                label = { Text(label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PanitiaNavy,
                    selectedTextColor = PanitiaNavy,
                    indicatorColor = Color(0xFFD9E8FF),
                    unselectedIconColor = PanitiaMuted,
                    unselectedTextColor = PanitiaMuted
                )
            )
        }
    }
}

@Composable
private fun PanitiaStatus(label: String, latar: Color, teks: Color) {
    Surface(shape = RoundedCornerShape(50), color = latar) {
        Text(
            label,
            color = teks,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PanitiaEventUtama(event: PanitiaEvent, jumlahFavorit: Int?) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(188.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF9BC1DD), Color(0xFF1C507A), PanitiaNavy)))
            ) {
                Icon(
                    Icons.Filled.Event,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.CenterEnd).size(155.dp).padding(end = 18.dp),
                    tint = Color.White.copy(alpha = 0.18f)
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(13.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PanitiaStatus(event.statusBadge.uppercase(), Color(0xFF76F7C5), PanitiaNavy)
                        PanitiaStatus(event.category, Color.White.copy(alpha = 0.94f), PanitiaNavy)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            event.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(shape = RoundedCornerShape(50), color = Color.White) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CalendarMonth, null, tint = PanitiaBlue, modifier = Modifier.size(15.dp))
                                Text(
                                    "${tanggalRapi(event.startDate)}  •  ${event.startTime} - ${event.endTime} WIB",
                                    color = PanitiaNavy,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("ACARA YANG DIKELOLA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PanitiaBlue)
                Text(event.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PanitiaNavy, lineHeight = 23.sp)
                PanitiaInfoRow(Icons.Filled.LocationOn, event.location.ifBlank { "Lokasi belum ditentukan" }, Color(0xFFF0F2FF))
                val sisa = sisaHari(event.registrationClose)
                Surface(shape = RoundedCornerShape(12.dp), color = PanitiaLight) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Schedule, null, tint = PanitiaNavy, modifier = Modifier.size(25.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Batas akhir pendaftaran", fontSize = 11.sp, color = PanitiaMuted)
                            Text(tanggalRapi(event.registrationClose), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PanitiaNavy)
                        }
                        if (sisa != null) {
                            Text(
                                when {
                                    sisa < 0 -> "Ditutup"
                                    sisa == 0L -> "Hari ini"
                                    else -> "Sisa $sisa hari"
                                },
                                color = Color(0xFFC32626),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF6F7FF)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE54855), modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                "${jumlahFavorit?.toString() ?: "-"} mahasiswa menyimpan",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = PanitiaNavy
                            )
                            Text("Favorit di aplikasi, bukan pendaftar resmi", fontSize = 10.sp, color = PanitiaMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanitiaInfoRow(icon: ImageVector, teks: String, warna: Color) {
    Surface(shape = RoundedCornerShape(10.dp), color = warna) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = PanitiaNavy, modifier = Modifier.size(19.dp))
            Text(teks, color = PanitiaNavy, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PanitiaAksi(
    judul: String,
    keterangan: String,
    ikon: ImageVector,
    latarIkon: Color,
    modifier: Modifier = Modifier,
    aktif: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(124.dp).clickable(enabled = aktif, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(shape = CircleShape, color = latarIkon) {
                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(ikon, null, tint = PanitiaNavy, modifier = Modifier.size(20.dp))
                }
            }
            Text(judul, color = PanitiaNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(keterangan, color = PanitiaMuted, fontSize = 10.sp, maxLines = 2)
        }
    }
}

@Composable
private fun PanitiaEventMini(event: PanitiaEvent, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF87C7DF), PanitiaNavy))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Event, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(event.category, color = PanitiaBlue, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(event.title, color = PanitiaNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(event.location, color = PanitiaMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tanggalRapi(event.startDate), color = PanitiaMuted, fontSize = 10.sp)
            }
            Icon(Icons.Filled.ArrowForward, "Buka detail", tint = PanitiaMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PanitiaInfoKosong(pesan: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.Info, null, tint = PanitiaBlue, modifier = Modifier.size(30.dp))
            Text(pesan, color = PanitiaMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PanitiaHalamanInfo(
    modifier: Modifier,
    judul: String,
    event: PanitiaEvent?,
    baris: List<Pair<String, String>>,
    catatan: String,
    tombol: String,
    onTombol: () -> Unit,
    tombolKedua: String? = null,
    onTombolKedua: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Text(judul, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PanitiaNavy)
        if (event == null) {
            PanitiaInfoKosong("Belum ada event aktif.")
        } else {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    baris.forEachIndexed { index, (label, isi) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(label, color = PanitiaMuted, fontSize = 11.sp)
                            Text(isi.ifBlank { "-" }, color = PanitiaNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (index < baris.lastIndex) HorizontalDivider(color = Color(0xFFEEF0F5))
                    }
                }
            }
            Text(catatan, color = PanitiaMuted, fontSize = 11.sp)
            Button(
                onClick = onTombol,
                colors = ButtonDefaults.buttonColors(containerColor = PanitiaNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tombol,
                    color = Color.White
                )
            }
            if (tombolKedua != null && onTombolKedua != null) {
                OutlinedButton(
                    onClick = onTombolKedua,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = tombolKedua, color = PanitiaNavy)
                }
            }
        }
    }
}

@Composable
private fun PanitiaHalamanKosong(modifier: Modifier, icon: ImageVector, judul: String, deskripsi: String) {
    Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, modifier = Modifier.size(42.dp), tint = PanitiaBlue)
            Text(judul, color = PanitiaNavy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(deskripsi, color = PanitiaMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PanitiaDialogEditTimeline(
    event: PanitiaEvent,
    sedangSimpan: Boolean,
    onTutup: () -> Unit,
    onSimpan: (Map<String, Any>) -> Unit
) {
    var tanggalBuka by remember(event.id, event.registrationOpen) {
        mutableStateOf(event.registrationOpen)
    }
    var tanggalTutup by remember(event.id, event.registrationClose) {
        mutableStateOf(event.registrationClose)
    }
    var tanggalEvent by remember(event.id, event.startDate) {
        mutableStateOf(event.startDate)
    }
    var jamMulai by remember(event.id, event.startTime) {
        mutableStateOf(event.startTime)
    }
    var jamSelesai by remember(event.id, event.endTime) {
        mutableStateOf(event.endTime)
    }
    var pesanError by remember { mutableStateOf("") }

    val formatTanggal = remember {
        DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT)
    }

    AlertDialog(
        onDismissRequest = {
            if (!sedangSimpan) onTutup()
        },
        title = {
            Text(
                text = "Edit Jadwal Kegiatan",
                color = PanitiaNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .height(370.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = event.title,
                    color = PanitiaMuted,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = tanggalBuka,
                    onValueChange = { tanggalBuka = it },
                    label = { Text("Pendaftaran dibuka") },
                    placeholder = { Text("dd/MM/yyyy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tanggalTutup,
                    onValueChange = { tanggalTutup = it },
                    label = { Text("Pendaftaran ditutup") },
                    placeholder = { Text("dd/MM/yyyy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tanggalEvent,
                    onValueChange = { tanggalEvent = it },
                    label = { Text("Tanggal event") },
                    placeholder = { Text("dd/MM/yyyy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jamMulai,
                    onValueChange = { jamMulai = it },
                    label = { Text("Jam mulai") },
                    placeholder = { Text("08:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jamSelesai,
                    onValueChange = { jamSelesai = it },
                    label = { Text("Jam selesai") },
                    placeholder = { Text("16:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (pesanError.isNotBlank()) {
                    Text(
                        text = pesanError,
                        color = Color(0xFFC32626),
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !sedangSimpan,
                colors = ButtonDefaults.buttonColors(containerColor = PanitiaNavy),
                onClick = {
                    val buka = runCatching {
                        LocalDate.parse(tanggalBuka.trim(), formatTanggal)
                    }.getOrNull()
                    val tutup = runCatching {
                        LocalDate.parse(tanggalTutup.trim(), formatTanggal)
                    }.getOrNull()
                    val pelaksanaan = runCatching {
                        LocalDate.parse(tanggalEvent.trim(), formatTanggal)
                    }.getOrNull()
                    val mulai = runCatching {
                        LocalTime.parse(jamMulai.trim())
                    }.getOrNull()
                    val selesai = runCatching {
                        LocalTime.parse(jamSelesai.trim())
                    }.getOrNull()

                    when {
                        buka == null || tutup == null || pelaksanaan == null ||
                            mulai == null || selesai == null -> {
                            pesanError = "Periksa format tanggal dan jam."
                        }
                        buka.isAfter(tutup) -> {
                            pesanError = "Tanggal buka tidak boleh setelah tanggal tutup."
                        }
                        tutup.isAfter(pelaksanaan) -> {
                            pesanError = "Pendaftaran harus ditutup sebelum atau pada tanggal event."
                        }
                        !mulai.isBefore(selesai) -> {
                            pesanError = "Jam selesai harus setelah jam mulai."
                        }
                        else -> {
                            pesanError = ""
                            val tanggalBukaBaru = tanggalBuka.trim()
                            val tanggalTutupBaru = tanggalTutup.trim()
                            val tanggalEventBaru = tanggalEvent.trim()
                            val jamMulaiBaru = jamMulai.trim()
                            val jamSelesaiBaru = jamSelesai.trim()

                            onSimpan(
                                mapOf(
                                    "registrationOpen" to tanggalBukaBaru,
                                    "registrationClose" to tanggalTutupBaru,
                                    "startDate" to tanggalEventBaru,
                                    "startTime" to jamMulaiBaru,
                                    "endTime" to jamSelesaiBaru,
                                    "tanggalBuka" to tanggalBukaBaru,
                                    "tanggalTutup" to tanggalTutupBaru,
                                    "dateText" to "$tanggalEventBaru • $jamMulaiBaru - $jamSelesaiBaru",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            ) {
                Text(
                    text = if (sedangSimpan) "Menyimpan..." else "Simpan",
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !sedangSimpan,
                onClick = onTutup
            ) {
                Text("Batal", color = PanitiaNavy)
            }
        }
    )
}
