package com.wanda0002.mobpro2m.ui.screen.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import com.wanda0002.mobpro2m.R
import com.wanda0002.mobpro2s.auth.ui.AppBarWithLogout
import com.wanda0002.mobpro2s.auth.ui.UserProfileCard

@Composable
fun MainScreen(user: FirebaseUser) {
    Scaffold(
        topBar = { AppBarWithLogout(appName = R.string.app_name)}
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            UserProfileCard(user)
        }
    }
}