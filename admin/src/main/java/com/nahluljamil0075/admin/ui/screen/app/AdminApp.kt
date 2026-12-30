package com.nahluljamil0075.admin.ui.screen.app

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.messaging.FirebaseMessaging
import com.nahluljamil0075.admin.data.UserProfile
import com.nahluljamil0075.admin.ui.component.AdminBottomBar
import com.nahluljamil0075.admin.ui.component.AdminTab
import com.nahluljamil0075.admin.ui.screen.auth.AccessCheckingScreen
import com.nahluljamil0075.admin.ui.screen.auth.AccessDeniedScreen
import com.nahluljamil0075.admin.ui.screen.auth.AccessErrorScreen
import com.nahluljamil0075.admin.ui.screen.auth.LoginScreen
import com.nahluljamil0075.admin.ui.screen.event.EventScreen
import com.nahluljamil0075.admin.ui.screen.main.MainScreen
import com.nahluljamil0075.admin.ui.screen.pengajuan.DetailVerifikasiScreen
import com.nahluljamil0075.admin.ui.screen.pengajuan.PengajuanEvent
import com.nahluljamil0075.admin.ui.screen.pengajuan.PengajuanScreen
import com.nahluljamil0075.admin.ui.screen.pengajuan.PengajuanViewModel
import com.nahluljamil0075.admin.ui.screen.pergantian.PergantianRoleScreen
import com.nahluljamil0075.admin.ui.screen.profile.ProfileScreen
import com.nahluljamil0075.admin.util.AdminNotificationHelper
import com.wanda0002.mobpro2s.util.SharedUtil

@Composable
fun AdminApp() {
    val viewModel: AppViewModel = viewModel()
    val pengajuanViewModel: PengajuanViewModel = viewModel()
    val userFlow by viewModel.userFlow.collectAsState()
    val access by viewModel.access.collectAsState()
    val pengajuanState by pengajuanViewModel.state.collectAsState()
    val context = LocalContext.current

    var currentTab by rememberSaveable { mutableStateOf(AdminTab.DASHBOARD) }

    var selectedPengajuanId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedPengajuan = pengajuanState.items.firstOrNull { it.id == selectedPengajuanId }

    var showRoleChange by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val activity = context.findActivity()

    LaunchedEffect(activity?.intent) {
        val navPengajuanId = activity?.intent?.getStringExtra(AdminNotificationHelper.EXTRA_PENGAJUAN_ID)
        if (!navPengajuanId.isNullOrBlank()) {
            selectedPengajuanId = navPengajuanId
            activity.intent?.removeExtra(AdminNotificationHelper.EXTRA_PENGAJUAN_ID)
        }
    }

    LaunchedEffect(userFlow) {
        if (userFlow == null) {
            currentTab = AdminTab.DASHBOARD
            selectedPengajuanId = null
            showRoleChange = false
        } else {
            FirebaseMessaging.getInstance()
                .subscribeToTopic("admin_notifications")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(pengajuanViewModel) {
        pengajuanViewModel.newSubmissionEvent.collect { event ->
            AdminNotificationHelper.showNewSubmissionNotification(
                context = context,
                title = event.title,
                applicantName = event.applicantName,
                pengajuanId = event.id
            )
        }
    }

    val user = userFlow
    if (user == null) {
        Scaffold { innerPadding ->
            LoginScreen(
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    when (access) {
        AdminAccess.Checking -> AccessCheckingScreen()

        AdminAccess.Denied -> AccessDeniedScreen(
            email = user.email,
            onLogout = { SharedUtil.signOut(context) }
        )

        AdminAccess.Error -> AccessErrorScreen(
            onRetry = viewModel::retry,
            onLogout = { SharedUtil.signOut(context) }
        )

        AdminAccess.Granted -> AdminContent(
            user = user,
            currentTab = currentTab,
            selectedPengajuan = selectedPengajuan,
            pengajuanItems = pengajuanState.items,
            usersMap = pengajuanState.usersMap,
            pengajuanLoading = pengajuanState.isLoading,
            pengajuanError = pengajuanState.hasError,
            onRetryPengajuan = pengajuanViewModel::retry,
            onDemoteRole = pengajuanViewModel::demotePanitiaToMahasiswa,
            showRoleChange = showRoleChange,
            onTabSelected = { tab -> currentTab = tab },
            onOpenPengajuanDetail = { id -> selectedPengajuanId = id },
            onClosePengajuanDetail = { selectedPengajuanId = null },
            onShowRoleChange = { showRoleChange = true },
            onHideRoleChange = { showRoleChange = false },
            onOpenProfile = { currentTab = AdminTab.PROFILE },
            onBackToDashboard = { currentTab = AdminTab.DASHBOARD }
        )
    }
}

@Composable
private fun AdminContent(
    user: FirebaseUser,
    currentTab: AdminTab,
    selectedPengajuan: PengajuanEvent?,
    pengajuanItems: List<PengajuanEvent>,
    usersMap: Map<String, UserProfile>,
    pengajuanLoading: Boolean,
    pengajuanError: Boolean,
    onRetryPengajuan: () -> Unit,
    onDemoteRole: (userId: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    showRoleChange: Boolean,
    onTabSelected: (AdminTab) -> Unit,
    onOpenPengajuanDetail: (String) -> Unit,
    onClosePengajuanDetail: () -> Unit,
    onShowRoleChange: () -> Unit,
    onHideRoleChange: () -> Unit,
    onOpenProfile: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (selectedPengajuan == null && !showRoleChange) {
                AdminBottomBar(
                    selectedTab = currentTab,
                    onTabSelected = { tab -> onTabSelected(tab) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                selectedPengajuan != null -> DetailVerifikasiScreen(
                    user = user,
                    pengajuan = selectedPengajuan,
                    onBack = onClosePengajuanDetail,
                    onProfileClick = {
                        onClosePengajuanDetail()
                        onOpenProfile()
                    }
                )

                showRoleChange -> PergantianRoleScreen(
                    user = user,
                    usersMap = usersMap,
                    pengajuanList = pengajuanItems,
                    onDemoteRole = onDemoteRole,
                    onBack = onHideRoleChange,
                    onProfileClick = {
                        onHideRoleChange()
                        onOpenProfile()
                    }
                )

                currentTab == AdminTab.PENGAJUAN -> PengajuanScreen(
                    user = user,
                    items = pengajuanItems,
                    isLoading = pengajuanLoading,
                    hasError = pengajuanError,
                    onRetry = onRetryPengajuan,
                    onProfileClick = onOpenProfile,
                    onBack = onBackToDashboard,
                    onPengajuanClick = { id -> onOpenPengajuanDetail(id) }
                )

                currentTab == AdminTab.EVENT -> EventScreen(
                    user = user,
                    items = pengajuanItems,
                    isLoading = pengajuanLoading,
                    hasError = pengajuanError,
                    onRetry = onRetryPengajuan,
                    onProfileClick = onOpenProfile,
                    onOpenDetail = onOpenPengajuanDetail
                )

                currentTab == AdminTab.PROFILE -> ProfileScreen(
                    user = user,
                    onBack = onBackToDashboard
                )

                else -> MainScreen(
                    user = user,
                    pengajuan = pengajuanItems,
                    usersMap = usersMap,
                    onProfileClick = onOpenProfile,
                    onOpenPengajuan = { onTabSelected(AdminTab.PENGAJUAN) },
                    onOpenPengajuanDetail = { id -> onOpenPengajuanDetail(id) },
                    onProcessRoleChange = onShowRoleChange
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
