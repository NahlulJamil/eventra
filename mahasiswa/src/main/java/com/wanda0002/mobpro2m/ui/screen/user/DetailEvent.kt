package com.wanda0002.mobpro2m.ui.screen.user

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.wanda0002.mobpro2s.ui.components.ProfileAvatarButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.Locale

data class DetailEventState(
    val id: String = "",
    val title: String = "",
    val bannerTitle: String = "",
    val bannerSubtitle: String = "",
    val category: String = "",
    val statusBadge: String = "UPCOMING",
    val dateText: String = "",
    val location: String = "",
    val organizer: String = "",
    val ownerEmail: String = "",
    val deskripsi: String = "",
    val linkMaps: String = "",
    val tanggalBuka: String = "",
    val tanggalTutup: String = "",
    val linkPendaftaran: String = "",
    val persyaratan: String = "",
    val namaKontak: String = "",
    val nomorKontak: String = "",
    val posterUrl: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailEvent(
    eventId: String = "",
    onBackClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    isPreviewOnly: Boolean = false
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    var eventData by remember { mutableStateOf<DetailEventState?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isFavorite by remember { mutableStateOf(false) }

    fun resolvePosterUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed

        val baseUrl = "https://quxshphsvixxmbawrhta.supabase.co/storage/v1/object/public/eventra-poster"
        return "$baseUrl/${trimmed.removePrefix("/")}"
    }

    DisposableEffect(eventId) {
        if (eventId.isBlank()) {
            isLoading = false
            errorMessage = "ID acara tidak ditemukan."
            onDispose { }
        } else {
            val firestore = FirebaseFirestore.getInstance()
            val eventListener = firestore.collection("events")
                .document(eventId)
                .addSnapshotListener { doc, error ->
                    if (error != null) {
                        isLoading = false
                        errorMessage = error.localizedMessage ?: "Gagal memuat detail acara."
                        return@addSnapshotListener
                    }

                    if (doc != null && doc.exists()) {
                        val startDate = doc.getString("startDate").orEmpty()
                        val startTime = doc.getString("startTime").orEmpty()
                        val endTime = doc.getString("endTime").orEmpty()
                        val fallbackDate = if (startTime.isNotBlank() && endTime.isNotBlank()) {
                            "$startDate • $startTime - $endTime"
                        } else {
                            startDate
                        }

                        val title = doc.getString("title").orEmpty()
                        val category = doc.getString("category").orEmpty()
                        val organizer = doc.getString("organizer").orEmpty()
                        val rawPoster = doc.getString("posterUrl").orEmpty()
                            .ifBlank { doc.getString("imageUrl").orEmpty() }
                            .ifBlank { doc.getString("poster").orEmpty() }

                        eventData = DetailEventState(
                            id = doc.id,
                            title = title,
                            bannerTitle = doc.getString("bannerTitle").orEmpty().ifBlank { category.uppercase() },
                            bannerSubtitle = doc.getString("bannerSubtitle").orEmpty().ifBlank { organizer },
                            category = category,
                            statusBadge = doc.getString("statusBadge").orEmpty().ifBlank { "UPCOMING" },
                            dateText = doc.getString("dateText").orEmpty().ifBlank { fallbackDate },
                            location = doc.getString("location").orEmpty().ifBlank { doc.getString("venue").orEmpty() },
                            organizer = organizer,
                            ownerEmail = doc.getString("ownerEmail").orEmpty(),
                            deskripsi = doc.getString("deskripsi").orEmpty().ifBlank { doc.getString("description").orEmpty() },
                            linkMaps = doc.getString("linkMaps").orEmpty().ifBlank { doc.getString("mapsUrl").orEmpty() },
                            tanggalBuka = doc.getString("tanggalBuka").orEmpty().ifBlank { doc.getString("registrationOpen").orEmpty() },
                            tanggalTutup = doc.getString("tanggalTutup").orEmpty().ifBlank { doc.getString("registrationClose").orEmpty() },
                            linkPendaftaran = doc.getString("linkPendaftaran").orEmpty().ifBlank { doc.getString("registrationUrl").orEmpty() },
                            persyaratan = doc.getString("persyaratan").orEmpty().ifBlank { doc.getString("requirements").orEmpty() },
                            namaKontak = doc.getString("namaKontak").orEmpty().ifBlank { doc.getString("contactName").orEmpty() },
                            nomorKontak = doc.getString("nomorKontak").orEmpty().ifBlank { doc.getString("contactPhone").orEmpty() },
                            posterUrl = resolvePosterUrl(rawPoster)
                        )
                        isLoading = false
                        errorMessage = null
                    } else {
                        isLoading = false
                        errorMessage = "Data acara tidak ditemukan."
                    }
                }

            val uid = FirebaseAuth.getInstance().currentUser?.uid
            val favListener = if (uid != null) {
                firestore.collection("users").document(uid)
                    .addSnapshotListener { userDoc, _ ->
                        val favList = userDoc?.get("favoriteEventIds") as? List<*>
                        isFavorite = favList?.contains(eventId) == true
                    }
            } else {
                null
            }

            onDispose {
                eventListener.remove()
                favListener?.remove()
            }
        }
    }

    fun toggleFavorite() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val userRef = FirebaseFirestore.getInstance().collection("users").document(uid)
        val updateOp = if (isFavorite) {
            FieldValue.arrayRemove(eventId)
        } else {
            FieldValue.arrayUnion(eventId)
        }
        userRef.set(mapOf("favoriteEventIds" to updateOp), SetOptions.merge())
    }

    fun openExternalUrl(rawUrl: String, fallbackError: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
            return
        }
        val formattedUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka tautan.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isPreviewOnly) "Pratinjau Acara" else "Detail Acara",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val item = eventData ?: return@IconButton
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Yuk ikut acara ${item.title} (${item.dateText}) di ${item.location}!"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Acara"))
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Bagikan",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    ProfileAvatarButton(
                        onClick = onProfileClick,
                        size = 34.dp
                    )
                }
            )
        },
        bottomBar = {
            val item = eventData
            if (item != null && !isPreviewOnly) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pendaftaran via Formulir Eksternal Panitia",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.tanggalTutup.isNotBlank()) {
                                Text(
                                    text = "Hingga ${item.tanggalTutup}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clickable { toggleFavorite() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorit",
                                        tint = if (isFavorite) Color(0xFFDC2626) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(
                                onClick = {
                                    onRegisterClick()
                                    openExternalUrl(
                                        item.linkPendaftaran,
                                        "Link pendaftaran belum tersedia."
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Daftar melalui Link Eksternal",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pendaftaran diproses langsung oleh panitia melalui formulir eksternal.",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF1E3A8A))
                }
            }

            errorMessage != null || eventData == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage ?: "Data acara tidak tersedia.",
                        color = Color(0xFFB91C1C),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                val item = eventData!!
                val syaratList = remember(item.persyaratan) {
                    item.persyaratan
                        .split("\n", ";")
                        .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                        .filter { it.isNotBlank() }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E3A8A),
                                        Color(0xFF1E1B4B)
                                    )
                                )
                            )
                    ) {
                        if (item.posterUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.posterUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (item.bannerTitle.isNotBlank()) {
                                    Text(
                                        text = item.bannerTitle,
                                        color = Color(0xFF93C5FD),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = item.title.uppercase(),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                if (item.bannerSubtitle.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.bannerSubtitle,
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .align(Alignment.TopStart),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(0xFF1E3A8A),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = item.statusBadge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = Color(0xFFDBEAFE),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        tint = Color(0xFF1D4ED8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = item.category.ifBlank { "Event Kampus" },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D4ED8)
                                    )
                                }
                            }

                            Text(
                                text = item.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                lineHeight = 28.sp
                            )

                            if (item.organizer.isNotBlank()) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Diselenggarakan oleh ${item.organizer}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        if (item.tanggalTutup.isNotBlank()) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "BATAS WAKTU PENDAFTARAN",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF93C5FD),
                                                letterSpacing = 0.5.sp
                                            )
                                        }

                                        Surface(
                                            color = Color(0xFFDCFCE7),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = "Dibuka",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF15803D),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = item.tanggalTutup,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (item.tanggalBuka.isNotBlank()) {
                                        Text(
                                            text = "Dibuka sejak ${item.tanggalBuka}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFCBD5E1)
                                        )
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Jadwal & Tempat Pelaksanaan",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(verticalAlignment = Alignment.Top) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Tanggal & Waktu", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                                        Text(
                                            text = item.dateText.ifBlank { "Jadwal menyusul" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.Top) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Lokasi Acara", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                                        Text(
                                            text = item.location.ifBlank { "Lokasi menyusul" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }

                                if (item.linkMaps.isNotBlank() || item.location.isNotBlank()) {
                                    InteractiveEventMap(
                                        linkMaps = item.linkMaps,
                                        location = item.location,
                                        onOpenExternalMaps = {
                                            val targetUrl = item.linkMaps.ifBlank {
                                                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(item.location)}"
                                            }
                                            openExternalUrl(targetUrl, "Tautan Google Maps tidak tersedia.")
                                        }
                                    )
                                }
                            }
                        }

                        if (item.tanggalBuka.isNotBlank() || item.tanggalTutup.isNotBlank() || item.dateText.isNotBlank()) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Linimasa Pendaftaran",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (item.tanggalBuka.isNotBlank()) {
                                        TimelineItem(
                                            title = "Pembukaan Registrasi",
                                            date = item.tanggalBuka,
                                            detail = "Pendaftaran dibuka melalui formulir panitia",
                                            dotColor = Color(0xFF1E3A8A)
                                        )
                                    }

                                    if (item.tanggalTutup.isNotBlank()) {
                                        TimelineItem(
                                            title = "Penutupan Pendaftaran (Deadline)",
                                            date = item.tanggalTutup,
                                            detail = "Batas akhir pengisian formulir pendaftaran",
                                            dotColor = Color(0xFFDC2626)
                                        )
                                    }

                                    TimelineItem(
                                        title = "Hari Pelaksanaan",
                                        date = item.dateText.ifBlank { "-" },
                                        detail = item.location.ifBlank { "Lokasi acara" },
                                        dotColor = Color(0xFF16A34A),
                                        isLast = true
                                    )
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Deskripsi Acara",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = item.deskripsi.ifBlank { "Tidak ada deskripsi tambahan untuk acara ini." },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        if (syaratList.isNotEmpty()) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Persyaratan Peserta",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    syaratList.forEach { syarat ->
                                        RequirementItem(text = syarat)
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Penyelenggara Acara",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val initials = item.organizer
                                        .split(" ")
                                        .filter { it.isNotBlank() }
                                        .take(3)
                                        .joinToString("") { it.first().uppercase() }
                                        .ifBlank { "ORG" }

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = item.organizer.ifBlank { "Panitia Acara" },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 18.sp
                                        )
                                        if (item.namaKontak.isNotBlank()) {
                                            Text(
                                                text = "Narahubung: ${item.namaKontak}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }

                                if (item.nomorKontak.isNotBlank() || item.ownerEmail.isNotBlank()) {
                                    Text("Hubungi Panitia Resmi:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                if (item.nomorKontak.isNotBlank()) {
                                    ContactButton(
                                        icon = Icons.AutoMirrored.Outlined.Chat,
                                        title = if (item.namaKontak.isNotBlank()) "WhatsApp (${item.namaKontak})" else "WhatsApp Panitia",
                                        detail = item.nomorKontak,
                                        onClick = {
                                            val digits = item.nomorKontak.filter { it.isDigit() }
                                            val waNumber = if (digits.startsWith("0")) {
                                                "62${digits.drop(1)}"
                                            } else {
                                                digits
                                            }
                                            openExternalUrl("https://wa.me/$waNumber", "Nomor WhatsApp tidak valid.")
                                        }
                                    )
                                }

                                if (item.ownerEmail.isNotBlank()) {
                                    ContactButton(
                                        icon = Icons.Outlined.Email,
                                        title = "Email Penyelenggara",
                                        detail = item.ownerEmail,
                                        onClick = {
                                            try {
                                                val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${item.ownerEmail}"))
                                                context.startActivity(emailIntent)
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "Aplikasi email tidak ditemukan.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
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

@Composable
private fun TimelineItem(
    title: String,
    date: String,
    detail: String,
    dotColor: Color,
    isLast: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotColor, CircleShape)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(Color(0xFFE2E8F0))
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
            Text(text = date, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, lineHeight = 17.sp)
            Text(text = detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun RequirementItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ContactButton(
    icon: ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                    Text(text = detail, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, lineHeight = 16.sp)
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun InteractiveEventMap(
    linkMaps: String,
    location: String,
    onOpenExternalMaps: () -> Unit
) {
    val context = LocalContext.current
    var coordinates by remember(linkMaps, location) { mutableStateOf<Pair<Double, Double>?>(null) }
    var isResolving by remember(linkMaps, location) { mutableStateOf(true) }

    LaunchedEffect(linkMaps, location) {
        isResolving = true
        coordinates = withContext(Dispatchers.IO) {
            resolveMapCoordinates(
                context = context,
                linkMaps = linkMaps,
                fallbackLocation = location
            )
        }
        isResolving = false
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .background(Color(0xFFF1F5F9))
    ) {
        val currentCoords = coordinates
        if (isResolving) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF1E3A8A),
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
            }
        } else if (currentCoords != null) {
            val mapKey = "${currentCoords.first},${currentCoords.second},$location"
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        setOnTouchListener { view, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                }
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                            false
                        }
                        tag = mapKey
                        loadLeafletMapHtml(this, currentCoords.first, currentCoords.second, location)
                    }
                },
                update = { webView ->
                    if (webView.tag != mapKey) {
                        webView.tag = mapKey
                        loadLeafletMapHtml(webView, currentCoords.first, currentCoords.second, location)
                    }
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Titik lokasi belum ditemukan. Ketuk Buka Maps untuk melihat lokasi.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )
            }
        }

        Surface(
            onClick = onOpenExternalMaps,
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.95f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = Color(0xFF1E3A8A),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Buka Maps",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E3A8A)
                )
            }
        }
    }
}

private fun loadLeafletMapHtml(
    webView: WebView,
    lat: Double,
    lng: Double,
    locationLabel: String
) {
    val safeLabel = locationLabel
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", " ")
    val popupScript = if (safeLabel.isNotBlank()) {
        ".bindPopup('<b>$safeLabel</b>')"
    } else {
        ""
    }
    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <style>
                * { box-sizing: border-box; }
                html, body, #map { margin: 0; padding: 0; width: 100vw; height: 100vh; overflow: hidden; background: #F1F5F9; }
                .leaflet-control-attribution { font-size: 9px; background: rgba(255,255,255,0.75) !important; }
                .pin-icon { background: transparent; border: none; }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <script>
                var map = L.map('map', {
                    zoomControl: true,
                    attributionControl: true
                }).setView([$lat, $lng], 17);
                map.attributionControl.setPrefix(false);
                map.attributionControl.setPosition('bottomleft');
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19,
                    attribution: '&copy; OpenStreetMap'
                }).addTo(map);

                L.circle([$lat, $lng], {
                    color: '#1E3A8A',
                    fillColor: '#3B82F6',
                    fillOpacity: 0.18,
                    weight: 1.5,
                    radius: 28
                }).addTo(map);

                var pinIcon = L.divIcon({
                    className: 'pin-icon',
                    html: '<svg xmlns="http://www.w3.org/2000/svg" width="36" height="44" viewBox="0 0 36 44"><path d="M18 0C8.06 0 0 8.06 0 18c0 12.6 18 26 18 26s18-13.4 18-26C36 8.06 27.94 0 18 0z" fill="#DC2626" stroke="#FFFFFF" stroke-width="2.5"/><circle cx="18" cy="17" r="6" fill="#FFFFFF"/></svg>',
                    iconSize: [36, 44],
                    iconAnchor: [18, 44],
                    popupAnchor: [0, -40]
                });

                L.marker([$lat, $lng], { icon: pinIcon }).addTo(map)$popupScript;
            </script>
        </body>
        </html>
    """.trimIndent()
    webView.loadDataWithBaseURL(
        "https://eventra.app/",
        html,
        "text/html",
        "UTF-8",
        null
    )
}

private fun resolveMapCoordinates(
    context: Context,
    linkMaps: String,
    fallbackLocation: String
): Pair<Double, Double>? {
    val trimmedLink = linkMaps.trim()
    val expandedUrlsAndBody = if (trimmedLink.isNotBlank()) {
        expandMapUrlChain(trimmedLink)
    } else {
        emptyList<String>() to ""
    }

    val allUrls = expandedUrlsAndBody.first
    val bodyPreview = expandedUrlsAndBody.second

    for (rawUrl in allUrls) {
        val decoded = safeUriDecode(rawUrl)
        val directCoords = extractCoordinates(rawUrl) ?: extractCoordinates(decoded)
        if (directCoords != null) {
            val lat = directCoords.first.toDoubleOrNull()
            val lng = directCoords.second.toDoubleOrNull()
            if (lat != null && lng != null) return lat to lng
        }
    }

    if (bodyPreview.isNotBlank()) {
        val bodyCoords = extractCoordinates(bodyPreview)
        if (bodyCoords != null) {
            val lat = bodyCoords.first.toDoubleOrNull()
            val lng = bodyCoords.second.toDoubleOrNull()
            if (lat != null && lng != null) return lat to lng
        }
    }

    val candidates = buildList {
        for (rawUrl in allUrls) {
            val queryFromUrl = extractQueryFromMapUrl(safeUriDecode(rawUrl)).trim()
            if (queryFromUrl.isNotBlank()) add(queryFromUrl)
        }
        val trimmedLoc = fallbackLocation.trim()
        if (trimmedLoc.isNotBlank()) {
            add(trimmedLoc)
            if (trimmedLoc.contains(",")) {
                val afterComma = trimmedLoc.substringAfter(",").trim()
                if (afterComma.isNotBlank()) add(afterComma)
                val beforeComma = trimmedLoc.substringBefore(",").trim()
                if (beforeComma.isNotBlank()) add(beforeComma)
            }
            val words = trimmedLoc.split(Regex("""\s+""")).filter { it.isNotBlank() }
            if (words.size > 2) {
                add(words.takeLast(2).joinToString(" "))
            }
        }
    }.distinct()

    for (candidate in candidates) {
        val androidCoords = geocodeWithAndroid(context, candidate)
        if (androidCoords != null) return androidCoords

        val osmCoords = geocodeLocationName(candidate)
        if (osmCoords != null) return osmCoords
    }
    return null
}

@Suppress("DEPRECATION")
private fun geocodeWithAndroid(context: Context, query: String): Pair<Double, Double>? {
    if (!Geocoder.isPresent()) return null
    return try {
        val geocoder = Geocoder(context, Locale("id", "ID"))
        val results = geocoder.getFromLocationName(query, 1)
        val first = results?.firstOrNull()
        if (first != null) first.latitude to first.longitude else null
    } catch (_: Exception) {
        null
    }
}

private fun safeUriDecode(value: String): String {
    return try {
        Uri.decode(value)
    } catch (_: Exception) {
        value
    }
}

private fun geocodeLocationName(query: String): Pair<Double, Double>? {
    return try {
        val client = OkHttpClient()
        val request = Request.Builder()
            .url("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${Uri.encode(query)}")
            .header("User-Agent", "EventraApp/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            val array = JSONArray(body)
            if (array.length() > 0) {
                val obj = array.getJSONObject(0)
                val lat = obj.optString("lat").toDoubleOrNull()
                val lon = obj.optString("lon").toDoubleOrNull()
                if (lat != null && lon != null) lat to lon else null
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun expandMapUrlChain(rawUrl: String): Pair<List<String>, String> {
    val formatted = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
        rawUrl
    } else {
        "https://$rawUrl"
    }

    val collected = mutableListOf(formatted)
    if (
        !formatted.contains("maps.app.goo.gl", ignoreCase = true) &&
        !formatted.contains("goo.gl/maps", ignoreCase = true) &&
        !formatted.contains("g.co/", ignoreCase = true)
    ) {
        return collected to ""
    }

    return try {
        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        var current = formatted
        var lastBody = ""
        repeat(6) {
            val request = Request.Builder()
                .url(current)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                val locationHeader = response.header("Location").orEmpty()
                if (locationHeader.isNotBlank()) {
                    val resolvedNext = response.request.url.resolve(locationHeader)?.toString() ?: locationHeader
                    collected.add(resolvedNext)
                    current = resolvedNext
                } else {
                    lastBody = response.body?.string().orEmpty().take(64_000)
                    return collected to lastBody
                }
            }
        }
        collected to lastBody
    } catch (_: Exception) {
        collected to ""
    }
}

private fun extractCoordinates(url: String): Pair<String, String>? {
    if (url.isBlank()) return null
    val patterns = listOf(
        Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)"""),
        Regex("""[?&](?:q|query|ll|destination|center)=(-?\d+\.\d+)(?:,|%2C)(-?\d+\.\d+)"""),
        Regex("""@(-?\d+\.\d+),(-?\d+\.\d+)""")
    )
    for (pattern in patterns) {
        val match = pattern.find(url)
        if (match != null) {
            return match.groupValues[1] to match.groupValues[2]
        }
    }
    return null
}

private fun extractQueryFromMapUrl(url: String): String {
    if (url.isBlank()) return ""
    return try {
        val uri = Uri.parse(url)
        val paramQuery = uri.getQueryParameter("q")
            ?: uri.getQueryParameter("query")
            ?: ""
        if (paramQuery.isNotBlank()) return paramQuery

        val placeMatch = Regex("""/maps/place/([^/]+)""").find(url)
        if (placeMatch != null) {
            Uri.decode(placeMatch.groupValues[1]).replace("+", " ")
        } else {
            ""
        }
    } catch (_: Exception) {
        ""
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 1800)
@Composable
fun DetailEventPreview() {
    MaterialTheme {
        DetailEvent()
    }
}