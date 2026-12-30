package com.wanda0002.mobpro2m.ui.screen.auth

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.FirebaseAuthUIActivityResultContract
import com.wanda0002.mobpro2m.R
import com.wanda0002.mobpro2m.ui.theme.EventraTheme
import com.wanda0002.mobpro2s.R as SharedR

@Composable
fun RegisterScreen(
    modifier: Modifier = Modifier,
    onNavigateBackToLogin: () -> Unit = {},
) {
    val contract = FirebaseAuthUIActivityResultContract()
    val launcher = rememberLauncherForActivityResult(contract) { }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = SharedR.drawable.logo_eventra),
            contentDescription = stringResource(SharedR.string.logo_aplikasi),
            modifier = Modifier
                .size(130.dp)
                .padding(bottom = 16.dp),
            contentScale = ContentScale.Fit
        )
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(SharedR.string.register_intro),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 20.dp)
        )
        Button(
            onClick = { launcher.launch(getSignIntent()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = stringResource(SharedR.string.register_button),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(SharedR.string.sudah_punya_akun),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onNavigateBackToLogin,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = stringResource(SharedR.string.masuk_di_sini),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CompleteRegistrationScreen(
    emailKampus: String,
    initialNama: String = "",
    initialNim: String = "",
    initialWhatsapp: String = "",
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onSubmit: (namaLengkap: String, nim: String, whatsapp: String) -> Unit = { _, _, _ -> },
    onSwitchAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var namaLengkap by rememberSaveable(emailKampus) { mutableStateOf(initialNama) }
    var nim by rememberSaveable(emailKampus) { mutableStateOf(initialNim) }
    var whatsapp by rememberSaveable(emailKampus) { mutableStateOf(initialWhatsapp) }
    var submitted by rememberSaveable(emailKampus) { mutableStateOf(false) }

    val namaError = submitted && namaLengkap.trim().isEmpty()
    val nimError = submitted && nim.trim().isEmpty()
    val whatsappError = submitted && whatsapp.trim().isEmpty()
    val allFilled = namaLengkap.trim().isNotEmpty() &&
        nim.trim().isNotEmpty() &&
        whatsapp.trim().isNotEmpty() &&
        emailKampus.trim().isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Image(
            painter = painterResource(id = SharedR.drawable.logo_eventra),
            contentDescription = stringResource(SharedR.string.logo_aplikasi),
            modifier = Modifier
                .size(84.dp)
                .padding(bottom = 12.dp),
            contentScale = ContentScale.Fit
        )

        Text(
            text = "Lengkapi Data Mahasiswa",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Isi data diri di bawah untuk menyelesaikan pendaftaran di Eventra.",
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = emailKampus,
            onValueChange = {},
            label = { Text("Email Kampus") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Email, contentDescription = null)
            },
            readOnly = true,
            enabled = false,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = namaLengkap,
            onValueChange = { namaLengkap = it },
            label = { Text("Nama Lengkap") },
            placeholder = { Text("Masukkan nama lengkap") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Person, contentDescription = null)
            },
            isError = namaError,
            supportingText = if (namaError) {
                { Text("Nama lengkap wajib diisi") }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = nim,
            onValueChange = { input ->
                nim = input.filter { it.isDigit() }
            },
            label = { Text("NIM") },
            placeholder = { Text("Contoh: 607062400030") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Badge, contentDescription = null)
            },
            isError = nimError,
            supportingText = if (nimError) {
                { Text("NIM wajib diisi") }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = whatsapp,
            onValueChange = { input ->
                whatsapp = input.filter { it.isDigit() || it == '+' }
            },
            label = { Text("Nomor WhatsApp") },
            placeholder = { Text("Contoh: 081234567890") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Phone, contentDescription = null)
            },
            isError = whatsappError,
            supportingText = if (whatsappError) {
                { Text("Nomor WhatsApp wajib diisi") }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                submitted = true
                if (allFilled) {
                    onSubmit(namaLengkap.trim(), nim.trim(), whatsapp.trim())
                }
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Menyimpan...", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            } else {
                Text(
                    text = "Simpan & Lanjutkan",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onSwitchAccount,
            enabled = !isSaving
        ) {
            Text(
                text = "Ganti Akun Google",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun getSignIntent(): Intent {
    return AuthUI.getInstance()
        .createSignInIntentBuilder()
        .setAvailableProviders(
            arrayListOf(AuthUI.IdpConfig.GoogleBuilder().build())
        )
        .build()
}

@Preview(showBackground = true)
@Composable
fun RegisterScreenPreview() {
    EventraTheme {
        RegisterScreen()
    }
}

@Preview(showBackground = true)
@Composable
fun CompleteRegistrationScreenPreview() {
    EventraTheme {
        CompleteRegistrationScreen(
            emailKampus = "mahasiswa@student.telkomuniversity.ac.id",
            initialNama = "Rasya Maessa"
        )
    }
}