
package com.wanda0002.mobpro2m.ui.screen.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.wanda0002.mobpro2s.util.SharedUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UserAccountProfile(
    val nama: String = "",
    val nim: String = "",
    val email: String = "",
    val whatsapp: String = "",
    val photoUrl: String? = null
)

class AppViewModel : ViewModel() {

    val userFlow = SharedUtil.getUserFlow(viewModelScope)

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _role = MutableStateFlow<String?>(null)
    val role: StateFlow<String?> = _role.asStateFlow()

    private val _roleError = MutableStateFlow(false)
    val roleError: StateFlow<Boolean> = _roleError.asStateFlow()

    private val _needsRegistration = MutableStateFlow<Boolean?>(null)
    val needsRegistration: StateFlow<Boolean?> = _needsRegistration.asStateFlow()

    private val _userProfile = MutableStateFlow(UserAccountProfile())
    val userProfile: StateFlow<UserAccountProfile> = _userProfile.asStateFlow()

    private var roleListener: ListenerRegistration? = null

    init {
        viewModelScope.launch {
            userFlow.collect { user ->

                roleListener?.remove()
                roleListener = null
                _role.value = null
                _roleError.value = false
                _needsRegistration.value = null
                _errorMessage.value = null

                if (user != null) {
                    _userProfile.value = UserAccountProfile(
                        nama = user.displayName.orEmpty(),
                        email = user.email.orEmpty(),
                        photoUrl = user.photoUrl?.toString()
                    )

                    roleListener = FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(user.uid)
                        .addSnapshotListener { document, error ->

                            if (error != null) {
                                _roleError.value = true
                                _role.value = null
                                _needsRegistration.value = false
                            } else {
                                _roleError.value = false

                                val exists = document != null && document.exists()
                                val docNama = document?.getString("nama")?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: document?.getString("name")?.trim().orEmpty()
                                val docNim = document?.getString("nim")?.trim().orEmpty()
                                val docWhatsapp = document?.getString("whatsapp")?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: document?.getString("phone")?.trim().orEmpty()
                                val docEmail = document?.getString("email")?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: user.email.orEmpty()
                                val docPhoto = document?.getString("photoUrl")?.trim()
                                    ?.takeIf { it.isNotBlank() }
                                    ?: user.photoUrl?.toString()
                                val docRole = document?.getString("role")
                                    ?.trim()
                                    ?.lowercase()
                                    .orEmpty()

                                _userProfile.value = UserAccountProfile(
                                    nama = docNama.ifBlank { user.displayName.orEmpty() },
                                    nim = docNim,
                                    email = docEmail,
                                    whatsapp = docWhatsapp,
                                    photoUrl = docPhoto
                                )

                                if (docRole == "panitia") {
                                    _needsRegistration.value = false
                                    _role.value = "panitia"
                                } else {
                                    val isProfileComplete = exists &&
                                        docNama.isNotBlank() &&
                                        docNim.isNotBlank() &&
                                        docWhatsapp.isNotBlank() &&
                                        docRole.isNotBlank()

                                    if (isProfileComplete) {
                                        _needsRegistration.value = false
                                        _role.value = docRole
                                    } else {
                                        _needsRegistration.value = true
                                        _role.value = docRole.ifBlank { null }
                                    }
                                }
                            }
                        }
                } else {
                    _userProfile.value = UserAccountProfile()
                }
            }
        }
    }

    fun completeRegistration(
        namaLengkap: String,
        nim: String,
        whatsapp: String
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            _errorMessage.value = "Sesi login tidak ditemukan. Silakan login ulang."
            return
        }

        val cleanNama = namaLengkap.trim()
        val cleanNim = nim.trim()
        val cleanWhatsapp = whatsapp.trim()
        val cleanEmail = currentUser.email?.trim().orEmpty()

        if (cleanNama.isBlank() || cleanNim.isBlank() || cleanWhatsapp.isBlank() || cleanEmail.isBlank()) {
            _errorMessage.value = "Semua data wajib diisi."
            return
        }

        _isSavingProfile.value = true
        _errorMessage.value = null

        val data = mapOf(
            "name" to cleanNama,
            "nama" to cleanNama,
            "nim" to cleanNim,
            "whatsapp" to cleanWhatsapp,
            "email" to cleanEmail,
            "photoUrl" to (currentUser.photoUrl?.toString().orEmpty()),
            "role" to "mahasiswa",
            "profileCompleted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(currentUser.uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                _isSavingProfile.value = false
                _errorMessage.value = null
            }
            .addOnFailureListener { e ->
                _isSavingProfile.value = false
                _errorMessage.value = e.localizedMessage ?: "Gagal menyimpan data pendaftaran."
            }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    override fun onCleared() {
        roleListener?.remove()
        super.onCleared()
    }
}
