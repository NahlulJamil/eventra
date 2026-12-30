package com.wanda0002.mobpro2m.ui.screen.user

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import com.wanda0002.mobpro2m.data.EventraApiConfig
import com.wanda0002.mobpro2m.data.UploadPengajuanApi
import com.wanda0002.mobpro2m.data.HasilUpload
import com.wanda0002.mobpro2m.data.PengajuanEventData
import com.wanda0002.mobpro2m.data.PengajuanEventRepository

private val Navy = Color(0xFF09264B)
private val Biru = Color(0xFF315FAD)
private val Background = Color(0xFFF8F7FD)
private val BiruMuda = Color(0xFFE8EDFF)
private val TeksUtama = Color(0xFF17233B)
private val TeksSekunder = Color(0xFF657189)
private val Garis = Color(0xFFB8C5D9)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengajuanEventScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uploadApi = remember(context) {
        UploadPengajuanApi(
            context = context,
            serverUrl = EventraApiConfig.SUPABASE_URL,
            anonKey = EventraApiConfig.SUPABASE_ANON_KEY,
            bucketName = EventraApiConfig.POSTER_BUCKET
        )
    }
    val pengajuanRepository = remember {
        PengajuanEventRepository()
    }

    val hasilUploadSaver = remember {
        Saver<HasilUpload?, List<String>>(
            save = { value ->
                if (value == null) emptyList()
                else listOf(value.posterId, value.proposalId, value.posterPath, value.proposalPath)
            },
            restore = { saved ->
                if (saved.size == 4) {
                    HasilUpload(
                        posterId = saved[0],
                        proposalId = saved[1],
                        posterPath = saved[2],
                        proposalPath = saved[3]
                    )
                } else {
                    null
                }
            }
        )
    }

    var namaEvent by rememberSaveable { mutableStateOf("") }
    var kategori by rememberSaveable { mutableStateOf("") }
    var penyelenggara by rememberSaveable { mutableStateOf("") }
    var deskripsi by rememberSaveable { mutableStateOf("") }
    var lokasi by rememberSaveable { mutableStateOf("") }
    var linkMaps by rememberSaveable { mutableStateOf("") }
    var tanggalEvent by rememberSaveable { mutableStateOf("") }
    var jamMulai by rememberSaveable { mutableStateOf("") }
    var jamSelesai by rememberSaveable { mutableStateOf("") }
    var tanggalBuka by rememberSaveable { mutableStateOf("") }
    var tanggalTutup by rememberSaveable { mutableStateOf("") }
    var linkPendaftaran by rememberSaveable { mutableStateOf("") }
    var persyaratan by rememberSaveable { mutableStateOf("") }
    var namaKontak by rememberSaveable { mutableStateOf("") }
    var nomorKontak by rememberSaveable { mutableStateOf("") }

    var posterUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var proposalUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var namaPoster by rememberSaveable {
        mutableStateOf("")
    }

    var namaProposal by rememberSaveable {
        mutableStateOf("")
    }

    var expanded by remember { mutableStateOf(false) }
    var tampilRingkasan by remember { mutableStateOf(false) }
    var sedangUpload by remember { mutableStateOf(false) }
    var sedangKirim by remember { mutableStateOf(false) }
    var pengajuanTerkirim by remember { mutableStateOf(false) }
    var pesanUpload by remember { mutableStateOf("") }
    var hasilUpload by rememberSaveable(stateSaver = hasilUploadSaver) {
        mutableStateOf(null)
    }
    var tampilKesalahan by rememberSaveable { mutableStateOf(false) }

    val pilihPoster = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            hasilUpload = null
            pesanUpload = ""
            posterUri = uri.toString()
            namaPoster = getNamaFile(context, uri)
        }
    }

    val pilihProposal = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            hasilUpload = null
            pesanUpload = ""
            proposalUri = uri.toString()
            namaProposal = getNamaFile(context, uri)
        }
    }

    val kategoriList = listOf(
        "Seminar",
        "Workshop",
        "Kompetisi",
        "Olahraga",
        "Akademik",
        "Organisasi",
        "Lainnya"
    )

    val formatTanggal = remember {
        DateTimeFormatter.ofPattern("dd/MM/uuuu")
    }

    val jadwalValid = try {
        val event = LocalDate.parse(tanggalEvent, formatTanggal)
        val buka = LocalDate.parse(tanggalBuka, formatTanggal)
        val tutup = LocalDate.parse(tanggalTutup, formatTanggal)

        !buka.isAfter(tutup) &&
                !tutup.isAfter(event) &&
                LocalTime.parse(jamMulai)
                    .isBefore(LocalTime.parse(jamSelesai))
    } catch (_: Exception) {
        false
    }

    val masalahForm = buildList {
        if (namaEvent.isBlank()) add("Nama event belum diisi")
        if (kategori.isBlank()) add("Kategori event belum dipilih")
        if (penyelenggara.isBlank()) add("Penyelenggara belum diisi")
        if (deskripsi.isBlank()) add("Deskripsi event belum diisi")
        if (lokasi.isBlank()) add("Lokasi event belum diisi")
        if (persyaratan.isBlank()) add("Persyaratan peserta belum diisi")
        if (namaKontak.isBlank()) add("Nama narahubung belum diisi")
        if (nomorKontak.isBlank()) add("Nomor HP/WhatsApp belum diisi")
        if (!linkValid(linkPendaftaran)) add("Link pendaftaran harus berupa URL https:// yang valid")
        if (linkMaps.isNotBlank() && !linkValid(linkMaps)) {
            add("Link Google Maps harus berupa URL https:// yang valid")
        }
        if (posterUri == null) add("Poster belum dipilih")
        if (proposalUri == null) add("Proposal PDF belum dipilih")

        val event = runCatching {
            LocalDate.parse(tanggalEvent, formatTanggal)
        }.getOrNull()
        val buka = runCatching {
            LocalDate.parse(tanggalBuka, formatTanggal)
        }.getOrNull()
        val tutup = runCatching {
            LocalDate.parse(tanggalTutup, formatTanggal)
        }.getOrNull()
        val mulai = runCatching { LocalTime.parse(jamMulai) }.getOrNull()
        val selesai = runCatching { LocalTime.parse(jamSelesai) }.getOrNull()

        if (event == null) add("Tanggal pelaksanaan event belum dipilih")
        if (buka == null) add("Tanggal buka pendaftaran belum dipilih")
        if (tutup == null) add("Tanggal tutup pendaftaran belum dipilih")
        if (mulai == null) add("Jam mulai event belum dipilih")
        if (selesai == null) add("Jam selesai event belum dipilih")
        if (buka != null && tutup != null && buka.isAfter(tutup)) {
            add("Tanggal buka pendaftaran harus sebelum atau sama dengan tanggal tutup")
        }
        if (tutup != null && event != null && tutup.isAfter(event)) {
            add("Tanggal tutup pendaftaran tidak boleh setelah tanggal event")
        }
        if (mulai != null && selesai != null && !mulai.isBefore(selesai)) {
            add("Jam mulai harus lebih awal daripada jam selesai")
        }
    }

    val formLengkap = masalahForm.isEmpty() && jadwalValid
    val colorScheme = MaterialTheme.colorScheme
    val Navy = colorScheme.primary
    val Biru = colorScheme.primary
    val Background = colorScheme.background
    val BiruMuda = colorScheme.primaryContainer
    val TeksUtama = colorScheme.onSurface
    val TeksSekunder = colorScheme.onSurfaceVariant
    val Garis = colorScheme.outlineVariant

    run {
        val warnaInput = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TeksUtama,
            unfocusedTextColor = TeksUtama,
            focusedContainerColor = colorScheme.surface,
            unfocusedContainerColor = colorScheme.surface,
            focusedLabelColor = Biru,
            unfocusedLabelColor = TeksSekunder,
            focusedBorderColor = Biru,
            unfocusedBorderColor = Garis,
            focusedPlaceholderColor = TeksSekunder,
            unfocusedPlaceholderColor = TeksSekunder,
            cursorColor = Biru
        )

        val warnaTombol = ButtonDefaults.outlinedButtonColors(
            containerColor = colorScheme.surface,
            contentColor = Navy
        )

        if (tampilRingkasan) {
            AlertDialog(
                onDismissRequest = {
                    if (!sedangUpload && !sedangKirim) {
                        tampilRingkasan = false
                    }
                },
                title = {
                    Text(
                        text = "Ringkasan Pengajuan",
                        color = Navy,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Event: $namaEvent")
                        Text("Kategori: $kategori")
                        Text("Penyelenggara: $penyelenggara")
                        Text("Lokasi: $lokasi")
                        Text("Tanggal: $tanggalEvent")
                        Text("Waktu: $jamMulai - $jamSelesai")
                        Text("Pendaftaran: $tanggalBuka - $tanggalTutup")
                        Text("Narahubung: $namaKontak")
                        Text("Nomor Kontak: $nomorKontak")
                        Text("Poster: $namaPoster")
                        Text("Proposal: $namaProposal")
                        Text(
                            text = pesanUpload.ifBlank {
                                "File belum diunggah. Tekan Unggah Berkas untuk " +
                                        "mengunggah poster dan proposal terlebih dahulu."
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val poster = posterUri
                            val proposal = proposalUri

                            if (poster.isNullOrBlank() || proposal.isNullOrBlank()) {
                                pesanUpload = "Pilih poster dan proposal terlebih dahulu."
                            } else {
                                sedangUpload = true
                                pesanUpload = "Mengunggah file..."

                                uploadApi.upload(
                                    posterUri = Uri.parse(poster),
                                    proposalUri = Uri.parse(proposal),
                                    onSuccess = { hasil ->
                                        hasilUpload = hasil
                                        sedangUpload = false
                                        pesanUpload = "Berkas berhasil diunggah."
                                    },
                                    onError = { pesan ->
                                        hasilUpload = null
                                        sedangUpload = false
                                        pesanUpload = "Upload gagal: $pesan"
                                    }
                                )
                            }
                        },
                        enabled = !sedangUpload && !sedangKirim && !pengajuanTerkirim
                    ) {
                        Text(
                            if (sedangUpload) "Mengunggah..." else "Unggah Berkas"
                        )
                    }

                    TextButton(
                        onClick = {
                            val berkas = hasilUpload

                            if (berkas == null) {
                                pesanUpload = "Unggah poster dan proposal terlebih dahulu."
                            } else {
                                sedangKirim = true
                                pesanUpload = "Mengirim pengajuan..."

                                pengajuanRepository.kirimPengajuan(
                                    data = PengajuanEventData(
                                        namaEvent = namaEvent.trim(),
                                        kategori = kategori.trim(),
                                        penyelenggara = penyelenggara.trim(),
                                        deskripsi = deskripsi.trim(),
                                        lokasi = lokasi.trim(),
                                        linkMaps = linkMaps.trim(),
                                        tanggalEvent = tanggalEvent.trim(),
                                        jamMulai = jamMulai.trim(),
                                        jamSelesai = jamSelesai.trim(),
                                        tanggalBuka = tanggalBuka.trim(),
                                        tanggalTutup = tanggalTutup.trim(),
                                        linkPendaftaran = linkPendaftaran.trim(),
                                        persyaratan = persyaratan.trim(),
                                        namaKontak = namaKontak.trim(),
                                        nomorKontak = nomorKontak.trim(),
                                        posterUrl = berkas.posterPath,
                                        proposalUrl = berkas.proposalPath
                                    ),
                                    onSuccess = {
                                        sedangKirim = false
                                        pengajuanTerkirim = true
                                        pesanUpload = "Pengajuan berhasil dikirim. Menunggu verifikasi admin."
                                    },
                                    onError = { pesan ->
                                        sedangKirim = false
                                        pesanUpload = "Gagal mengirim pengajuan: $pesan"
                                    }
                                )
                            }
                        },
                        enabled = hasilUpload != null &&
                                formLengkap &&
                                !sedangUpload &&
                                !sedangKirim &&
                                !pengajuanTerkirim
                    ) {
                        Text(
                            if (sedangKirim) "Mengirim..." else "Kirim Pengajuan"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            tampilRingkasan = false
                        },
                        enabled = !sedangUpload && !sedangKirim
                    ) {
                        Text("Tutup")
                    }
                },
                containerColor = colorScheme.surface,
                titleContentColor = Navy,
                textContentColor = TeksUtama
            )
        }

        Scaffold(
            containerColor = Background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Ajukan Event",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Navy
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Background,
                        titleContentColor = Navy,
                        navigationIconContentColor = Navy
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Informasi Dasar Event",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    text = "Lengkapi informasi event yang akan diajukan.",
                    fontSize = 14.sp,
                    color = TeksSekunder
                )

                OutlinedTextField(
                    value = namaEvent,
                    onValueChange = { namaEvent = it },
                    label = { Text("Nama Event") },
                    placeholder = { Text("Masukkan nama event") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            expanded = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = warnaTombol
                    ) {
                        Text(
                            text = if (kategori.isEmpty()) {
                                "Pilih Kategori Event"
                            } else {
                                kategori
                            },
                            color = Navy
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        },
                        containerColor = colorScheme.surface
                    ) {
                        kategoriList.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = item,
                                        color = TeksUtama
                                    )
                                },
                                onClick = {
                                    kategori = item
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = penyelenggara,
                    onValueChange = { penyelenggara = it },
                    label = { Text("Penyelenggara") },
                    placeholder = { Text("Nama organisasi atau panitia") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Deskripsi Event") },
                    placeholder = { Text("Jelaskan kegiatan event") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    minLines = 4,
                    maxLines = 6
                )

                OutlinedTextField(
                    value = lokasi,
                    onValueChange = { lokasi = it },
                    label = { Text("Lokasi Event") },
                    placeholder = { Text("Masukkan lokasi kegiatan") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                OutlinedTextField(
                    value = linkMaps,
                    onValueChange = { linkMaps = it },
                    label = { Text("Link Google Maps (opsional)") },
                    placeholder = { Text("https://maps.google.com/...") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                HorizontalDivider(
                    color = Color(0xFFE1E7F3)
                )

                Text(
                    text = "Jadwal Pelaksanaan",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                OutlinedButton(
                    onClick = {
                        bukaKalender(context) {
                            tanggalEvent = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaTombol
                ) {
                    Text(
                        text = if (tanggalEvent.isEmpty()) {
                            "Pilih Tanggal Event"
                        } else {
                            tanggalEvent
                        },
                        color = Navy
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            bukaJam(context) {
                                jamMulai = it
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = warnaTombol
                    ) {
                        Text(
                            text = if (jamMulai.isEmpty()) {
                                "Jam Mulai"
                            } else {
                                jamMulai
                            },
                            color = Navy
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            bukaJam(context) {
                                jamSelesai = it
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = warnaTombol
                    ) {
                        Text(
                            text = if (jamSelesai.isEmpty()) {
                                "Jam Selesai"
                            } else {
                                jamSelesai
                            },
                            color = Navy
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0xFFE1E7F3)
                )

                Text(
                    text = "Pendaftaran Event",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                OutlinedButton(
                    onClick = {
                        bukaKalender(context) {
                            tanggalBuka = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaTombol
                ) {
                    Text(
                        text = if (tanggalBuka.isEmpty()) {
                            "Pilih Tanggal Buka Pendaftaran"
                        } else {
                            "Buka: $tanggalBuka"
                        },
                        color = Navy
                    )
                }

                OutlinedButton(
                    onClick = {
                        bukaKalender(context) {
                            tanggalTutup = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaTombol
                ) {
                    Text(
                        text = if (tanggalTutup.isEmpty()) {
                            "Pilih Tanggal Tutup Pendaftaran"
                        } else {
                            "Tutup: $tanggalTutup"
                        },
                        color = Navy
                    )
                }

                OutlinedTextField(
                    value = linkPendaftaran,
                    onValueChange = { linkPendaftaran = it },
                    label = { Text("Link Pendaftaran") },
                    placeholder = { Text("https://...") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                OutlinedTextField(
                    value = persyaratan,
                    onValueChange = { persyaratan = it },
                    label = { Text("Persyaratan Peserta") },
                    placeholder = { Text("Tuliskan persyaratan peserta") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    minLines = 3
                )

                HorizontalDivider(
                    color = Color(0xFFE1E7F3)
                )

                Text(
                    text = "Kontak Panitia",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                OutlinedTextField(
                    value = namaKontak,
                    onValueChange = { namaKontak = it },
                    label = { Text("Nama Narahubung") },
                    placeholder = { Text("Masukkan nama narahubung") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                OutlinedTextField(
                    value = nomorKontak,
                    onValueChange = { nomorKontak = it },
                    label = { Text("Nomor HP / WhatsApp") },
                    placeholder = { Text("Contoh: 081234567890") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaInput,
                    singleLine = true
                )

                HorizontalDivider(
                    color = Color(0xFFE1E7F3)
                )

                Text(
                    text = "Dokumen Pendukung",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    text = "Pilih poster dan proposal event dari perangkat.",
                    fontSize = 14.sp,
                    color = TeksSekunder
                )

                Text(
                    text = "Poster Event",
                    fontWeight = FontWeight.SemiBold,
                    color = Navy
                )

                OutlinedButton(
                    onClick = {
                        pilihPoster.launch(
                            arrayOf("image/jpeg", "image/png")
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaTombol
                ) {
                    Text(
                        text = if (posterUri == null) {
                            "Pilih Poster"
                        } else {
                            "Ganti Poster"
                        },
                        color = Navy
                    )
                }

                if (posterUri != null) {
                    Text(
                        text = namaPoster,
                        fontSize = 13.sp,
                        color = TeksUtama
                    )

                    TextButton(
                        onClick = {
                            posterUri = null
                            namaPoster = ""
                            hasilUpload = null
                            pesanUpload = ""
                            pengajuanTerkirim = false
                        }
                    ) {
                        Text(
                            text = "Hapus Poster",
                            color = Biru
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0xFFE1E7F3)
                )

                Text(
                    text = "Proposal Event",
                    fontWeight = FontWeight.SemiBold,
                    color = Navy
                )

                OutlinedButton(
                    onClick = {
                        pilihProposal.launch(
                            arrayOf("application/pdf")
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = warnaTombol
                ) {
                    Text(
                        text = if (proposalUri == null) {
                            "Pilih Proposal PDF"
                        } else {
                            "Ganti Proposal"
                        },
                        color = Navy
                    )
                }

                if (proposalUri != null) {
                    Text(
                        text = namaProposal,
                        fontSize = 13.sp,
                        color = TeksUtama
                    )

                    TextButton(
                        onClick = {
                            proposalUri = null
                            namaProposal = ""
                            hasilUpload = null
                            pesanUpload = ""
                            pengajuanTerkirim = false
                        }
                    ) {
                        Text(
                            text = "Hapus Proposal",
                            color = Biru
                        )
                    }
                }

                Text(
                    text = "Format poster JPG/PNG dan proposal PDF.",
                    fontSize = 12.sp,
                    color = TeksSekunder
                )

                if (tampilKesalahan && masalahForm.isNotEmpty()) {
                    Text(
                        text = "Periksa formulir:\n" +
                                masalahForm.joinToString("\n") { "• $it" },
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        if (formLengkap) {
                            tampilKesalahan = false
                            tampilRingkasan = true
                        } else {
                            tampilKesalahan = true
                        }
                    },
                    enabled = !sedangUpload && !sedangKirim,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Navy,
                        contentColor = colorScheme.onPrimary,
                        disabledContainerColor = colorScheme.surfaceVariant,
                        disabledContentColor = TeksSekunder
                    )
                ) {
                    Text(
                        text = "Ajukan Event",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Poster dan proposal siap diunggah. " +
                            "Pastikan poster dan proposal yang dipilih sudah sesuai.",
                    color = TeksSekunder,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun bukaKalender(
    context: Context,
    onSelected: (String) -> Unit
) {
    val kalender = Calendar.getInstance()

    DatePickerDialog(
        context,
        { _, tahun, bulan, hari ->
            onSelected(
                String.format(
                    Locale.US,
                    "%02d/%02d/%04d",
                    hari,
                    bulan + 1,
                    tahun
                )
            )
        },
        kalender.get(Calendar.YEAR),
        kalender.get(Calendar.MONTH),
        kalender.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun bukaJam(
    context: Context,
    onSelected: (String) -> Unit
) {
    val kalender = Calendar.getInstance()

    TimePickerDialog(
        context,
        { _, jam, menit ->
            onSelected(
                String.format(
                    Locale.US,
                    "%02d:%02d",
                    jam,
                    menit
                )
            )
        },
        kalender.get(Calendar.HOUR_OF_DAY),
        kalender.get(Calendar.MINUTE),
        true
    ).show()
}

private fun linkValid(link: String): Boolean {
    val uri = Uri.parse(link.trim())

    return uri.scheme == "https" &&
            !uri.host.isNullOrBlank()
}

private fun getNamaFile(
    context: Context,
    uri: Uri
): String {
    context.contentResolver.query(
        uri,
        null,
        null,
        null,
        null
    )?.use { cursor ->
        val index = cursor.getColumnIndex(
            OpenableColumns.DISPLAY_NAME
        )

        if (index >= 0 && cursor.moveToFirst()) {
            return cursor.getString(index) ?: "File dipilih"
        }
    }

    return uri.lastPathSegment ?: "File dipilih"
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun PengajuanEventScreenPreview() {
    PengajuanEventScreen(
        onBackClick = {}
    )
}