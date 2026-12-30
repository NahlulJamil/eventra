package com.wanda0002.mobpro2m.ui.screen.app

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.firebase.ui.auth.AuthUI
import com.wanda0002.mobpro2m.ui.screen.auth.CompleteRegistrationScreen
import com.wanda0002.mobpro2m.ui.screen.auth.LoginScreen
import com.wanda0002.mobpro2m.ui.screen.auth.RegisterScreen
import com.wanda0002.mobpro2m.ui.screen.main.DashboardScreen
import com.wanda0002.mobpro2m.ui.screen.user.DetailEvent
import com.wanda0002.mobpro2m.ui.screen.user.FavoriteScreen
import com.wanda0002.mobpro2m.ui.screen.user.HomeRoute
import com.wanda0002.mobpro2m.ui.screen.user.NotifikasiRoute
import com.wanda0002.mobpro2s.auth.ui.ProfileScreen
import com.wanda0002.mobpro2m.ui.screen.user.PengajuanEventScreen
import com.wanda0002.mobpro2m.ui.screen.user.StatusProposalScreen
import com.wanda0002.mobpro2m.ui.viewmodel.NotifikasiViewModel
import com.wanda0002.mobpro2m.util.PengajuanNotificationHelper

@Composable
fun MahasiswaApp() {

    val viewModel: AppViewModel = viewModel()
    val userFlow by viewModel.userFlow.collectAsState()
    val role by viewModel.role.collectAsState()
    val roleError by viewModel.roleError.collectAsState()
    val needsRegistration by viewModel.needsRegistration.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val isSavingProfile by viewModel.isSavingProfile.collectAsState()
    val registrationError by viewModel.errorMessage.collectAsState()
    val notifikasiViewModel: NotifikasiViewModel = viewModel()
    val context = LocalContext.current

    var showProfile by rememberSaveable {
        mutableStateOf(false)
    }

    var isRegisterScreen by rememberSaveable {
        mutableStateOf(false)
    }

    var selectedEventId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var showPengajuanEvent by rememberSaveable {
        mutableStateOf(false)
    }

    var showStatusProposal by rememberSaveable {
        mutableStateOf(false)
    }

    var showFavorite by rememberSaveable {
        mutableStateOf(false)
    }

    var showNotifikasi by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(userFlow) {
        if (userFlow == null) {
            showProfile = false
            isRegisterScreen = false
            selectedEventId = null
            showPengajuanEvent = false
            showStatusProposal = false
            showFavorite = false
            showNotifikasi = false
        }
    }

    LaunchedEffect(role) {
        if (role == "panitia") {
            selectedEventId = null
            showProfile = false
            showPengajuanEvent = false
            showStatusProposal = false
            showFavorite = false
            showNotifikasi = false
        }
    }

    LaunchedEffect(notifikasiViewModel) {
        notifikasiViewModel.newNotification.collect { item ->
            PengajuanNotificationHelper.showStatusNotification(
                context = context,
                title = item.title,
                body = item.body,
                notificationKey = item.id
            )
        }
    }

    val user = userFlow

    when {
        user == null -> {
            Scaffold { innerPadding ->
                if (isRegisterScreen) {
                    RegisterScreen(
                        modifier = Modifier.padding(innerPadding),
                        onNavigateBackToLogin = {
                            isRegisterScreen = false
                        }
                    )
                } else {
                    LoginScreen(
                        modifier = Modifier.padding(innerPadding),
                        onNavigateToRegister = {
                            isRegisterScreen = true
                        }
                    )
                }
            }
        }

        roleError -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Gagal membaca role pengguna.")
                Text("Periksa koneksi atau akses Firestore.")

                TextButton(
                    onClick = {
                        AuthUI.getInstance().signOut(context)
                    }
                ) {
                    Text("Logout")
                }
            }
        }

        needsRegistration == null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        needsRegistration == true -> {
            Scaffold { innerPadding ->
                CompleteRegistrationScreen(
                    emailKampus = userProfile.email.ifBlank { user.email.orEmpty() },
                    initialNama = userProfile.nama.ifBlank { user.displayName.orEmpty() },
                    initialNim = userProfile.nim,
                    initialWhatsapp = userProfile.whatsapp,
                    isSaving = isSavingProfile,
                    errorMessage = registrationError,
                    onSubmit = { namaLengkap, nim, whatsapp ->
                        viewModel.completeRegistration(
                            namaLengkap = namaLengkap,
                            nim = nim,
                            whatsapp = whatsapp
                        )
                    },
                    onSwitchAccount = {
                        viewModel.clearError()
                        AuthUI.getInstance().signOut(context)
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        role == null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        role == "mahasiswa" && showStatusProposal -> {
            StatusProposalScreen(
                onBack = {
                    showStatusProposal = false
                    showProfile = true
                },
                onProfileClick = {
                    showStatusProposal = false
                    showProfile = true
                }
            )
        }

        role == "mahasiswa" && showProfile -> {
            ProfileScreen(
                nama = userProfile.nama.ifBlank { user.displayName ?: "Mahasiswa" },
                email = userProfile.email.ifBlank { user.email ?: "-" },
                nim = userProfile.nim.ifBlank { "-" },
                whatsapp = userProfile.whatsapp.ifBlank { "-" },
                photoUrl = userProfile.photoUrl ?: user.photoUrl?.toString(),
                onStatusPengajuanClick = {
                    showProfile = false
                    showStatusProposal = true
                },
                onBack = {
                    showProfile = false
                }
            ) {
                AuthUI.getInstance().signOut(context)
            }
        }

        role == "mahasiswa" && showPengajuanEvent -> {
            PengajuanEventScreen(
                onBackClick = {
                    showPengajuanEvent = false
                }
            )
        }

        role == "mahasiswa" && selectedEventId != null -> {
            DetailEvent(
                eventId = selectedEventId!!,
                onBackClick = {
                    selectedEventId = null
                },
                onProfileClick = {
                    selectedEventId = null
                    showProfile = true
                },
                onRegisterClick = { }
            )
        }

        role == "mahasiswa" && showFavorite -> {
            BackHandler { showFavorite = false }

            FavoriteScreen(
                onEventClick = { eventId ->
                    selectedEventId = eventId
                },
                onBerandaClick = {
                    showFavorite = false
                },
                onNotificationClick = {
                    showFavorite = false
                    showNotifikasi = true
                },
                onProfileClick = {
                    showProfile = true
                }
            )
        }

        role == "mahasiswa" && showNotifikasi -> {
            BackHandler { showNotifikasi = false }

            NotifikasiRoute(
                viewModel = notifikasiViewModel,
                onBerandaClick = {
                    showNotifikasi = false
                },
                onFavoriteClick = {
                    showNotifikasi = false
                    if (role == "mahasiswa") {
                        showFavorite = true
                    }
                },
                onProfileClick = {
                    showProfile = true
                },
                onBukaTautanClick = { url ->
                    if (url.isNotBlank()) {
                        val tabsIntent = CustomTabsIntent.Builder().build()
                        tabsIntent.launchUrl(context, Uri.parse(url))
                    }
                },
                onLihatDetailClick = { eventId ->
                    if (eventId.isNotBlank()) {
                        showNotifikasi = false
                        selectedEventId = eventId
                    }
                }
            )
        }

        role == "panitia" -> {
            DashboardScreen(
                user = user,
                onNotificationClick = {
                    selectedEventId = null
                    showProfile = false
                    showNotifikasi = true
                }
            )
        }

        role == "mahasiswa" -> {
            HomeRoute(
                onEventClick = { eventId ->
                    selectedEventId = eventId
                },
                onFavoriteClick = {
                    showFavorite = true
                },
                onNotificationClick = {
                    showNotifikasi = true
                },
                onProfileClick = {
                    showProfile = true
                },
                onAjukanEventClick = {
                    showPengajuanEvent = true
                }
            )
        }

        else -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Role akun tidak dikenali.")
                Text("UID login: ${user.uid}")
                Text("Role terbaca: ${role ?: "-"}")

                TextButton(
                    onClick = {
                        AuthUI.getInstance().signOut(context)
                    }
                ) {
                    Text("Logout")
                }
            }
        }
    }
}