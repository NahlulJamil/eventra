package com.wanda0002.mobpro2m.ui.screen.user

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wanda0002.mobpro2m.ui.viewmodel.NotifikasiUiState
import com.wanda0002.mobpro2m.ui.viewmodel.NotifikasiViewModel
import com.wanda0002.mobpro2m.data.NotificationItem
import com.wanda0002.mobpro2s.ui.components.MainTopAppBar

@Composable
fun NotifikasiRoute(
    viewModel: NotifikasiViewModel = viewModel(),
    onBerandaClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onBukaTautanClick: (String) -> Unit = {},
    onLihatDetailClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    NotifikasiScreen(
        uiState = uiState,
        onBerandaClick = onBerandaClick,
        onFavoriteClick = onFavoriteClick,
        onProfileClick = onProfileClick,
        onNotificationClick = { item ->
            viewModel.markAsRead(item.id)
            if (item.eventId.isNotBlank()) {
                onLihatDetailClick(item.eventId)
            } else if (item.url.isNotBlank()) {
                onBukaTautanClick(item.url)
            }
        },
        onBukaTautanClick = { item ->
            viewModel.markAsRead(item.id)
            onBukaTautanClick(item.url)
        },
        onLihatDetailClick = { item ->
            viewModel.markAsRead(item.id)
            onLihatDetailClick(item.eventId)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifikasiScreen(
    uiState: NotifikasiUiState = NotifikasiUiState(),
    onBerandaClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onBukaTautanClick: (NotificationItem) -> Unit = {},
    onLihatDetailClick: (NotificationItem) -> Unit = {}
) {
    var filter by remember { mutableStateOf("Semua") }

    val filteredNotifications = remember(uiState.notifications, filter) {
        uiState.notifications.filter { item ->
            when (filter) {
                "Pembaruan" -> item.type.equals("pembaruan", ignoreCase = true)
                else -> true
            }
        }
    }

    Scaffold(
        topBar = {
            MainTopAppBar(
                title = "Notifikasi",
                onProfileClick = onProfileClick
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = false,
                    onClick = onBerandaClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Beranda"
                        )
                    },
                    label = { Text("Beranda", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onFavoriteClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorit"
                        )
                    },
                    label = { Text("Favorit", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = true,
                    onClick = { },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifikasi"
                        )
                    },
                    label = { Text("Notifikasi", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onProfileClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profil"
                        )
                    },
                    label = { Text("Profil", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipNotifikasi(
                    label = "Semua (${uiState.notifications.size})",
                    ikon = Icons.Outlined.NotificationsActive,
                    selected = filter == "Semua",
                    onClick = { filter = "Semua" }
                )
                ChipNotifikasi(
                    label = "Pembaruan Info",
                    ikon = Icons.Outlined.Info,
                    selected = filter == "Pembaruan",
                    onClick = { filter = "Pembaruan" }
                )
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Gagal memuat notifikasi: ${uiState.errorMessage}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                filteredNotifications.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada notifikasi untuk kategori ini.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredNotifications, key = { it.id }) { item ->
                            val isDeadline = item.id.startsWith("fav_deadline_")

                            NotifikasiCard(
                                ikon = if (isDeadline) Icons.Outlined.CalendarMonth else Icons.Outlined.Info,
                                ikonBg = MaterialTheme.colorScheme.primaryContainer,
                                ikonWarna = MaterialTheme.colorScheme.primary,
                                tag = item.tag,
                                tagBg = if (isDeadline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                tagWarna = if (isDeadline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                tagDot = if (isDeadline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                waktu = item.waktuText,
                                judul = item.title,
                                judulWarna = MaterialTheme.colorScheme.onSurface,
                                isi = item.body,
                                isUnread = !item.isRead,
                                onCardClick = { onNotificationClick(item) }
                            ) {
                                if (item.url.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FavoriteBorder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Acara Favorit Tersimpan",
                                            modifier = Modifier.weight(1f),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.clickable { onBukaTautanClick(item) },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Buka Tautan Acara",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                } else if (item.location.isNotBlank() || item.eventId.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.location.ifBlank { "Lihat Detail Event" },
                                            modifier = Modifier.weight(1f),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (item.eventId.isNotBlank()) {
                                            Text(
                                                text = "Lihat Detail",
                                                modifier = Modifier.clickable { onLihatDetailClick(item) },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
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
}

@Composable
private fun ChipNotifikasi(
    label: String,
    ikon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val warna = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = warna,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = warna,
            maxLines = 1
        )
    }
}

@Composable
private fun NotifikasiCard(
    ikon: ImageVector,
    ikonBg: Color,
    ikonWarna: Color,
    tag: String,
    tagBg: Color,
    tagWarna: Color,
    tagDot: Color,
    waktu: String,
    judul: String,
    judulWarna: Color,
    isi: String,
    isUnread: Boolean = false,
    onCardClick: () -> Unit = {},
    footer: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (isUnread) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface)
            .clickable { onCardClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(ikonBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = ikonWarna,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tagBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tagDot)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tag,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tagWarna,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = waktu,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = judul,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = judulWarna
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = isi,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            footer()
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun NotifikasiScreenPreview() {
    NotifikasiScreen(
        uiState = NotifikasiUiState(isLoading = false, notifications = emptyList())
    )
}