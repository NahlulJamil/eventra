package com.nahluljamil0075.admin.ui.screen.pengajuan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.nahluljamil0075.admin.data.PengajuanDoc
import com.nahluljamil0075.admin.data.PengajuanRepository
import com.nahluljamil0075.admin.data.UserProfile
import com.nahluljamil0075.admin.data.UserRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PengajuanUiState(
    val items: List<PengajuanEvent> = emptyList(),
    val usersMap: Map<String, UserProfile> = emptyMap(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false
)

class PengajuanViewModel : ViewModel() {

    private val pengajuanRepository = PengajuanRepository()
    private val userRepository = UserRepository()

    private val documents = MutableStateFlow<List<PengajuanDoc>>(emptyList())
    private val users = MutableStateFlow<Map<String, UserProfile>>(emptyMap())
    private val isLoading = MutableStateFlow(true)
    private val hasError = MutableStateFlow(false)

    private val _newSubmissionEvent = MutableSharedFlow<PengajuanEvent>(extraBufferCapacity = 5)
    val newSubmissionEvent: SharedFlow<PengajuanEvent> = _newSubmissionEvent.asSharedFlow()

    private var isInitialLoad = true
    private val knownPendingIds = mutableSetOf<String>()

    private var pengajuanListener: ListenerRegistration? = null
    private var userListener: ListenerRegistration? = null

    val state: StateFlow<PengajuanUiState> =
        combine(documents, users, isLoading, hasError) { docs, userMap, loading, error ->
            PengajuanUiState(
                items = docs.map { it.toPengajuanEvent(userMap[it.userId]?.name.orEmpty()) },
                usersMap = userMap,
                isLoading = loading,
                hasError = error
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PengajuanUiState()
        )

    init {
        observe()
    }

    fun retry() {
        observe()
    }

    fun demotePanitiaToMahasiswa(
        userId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        userRepository.demotePanitiaToMahasiswa(userId, onSuccess, onError)
    }

    private fun observe() {
        pengajuanListener?.remove()
        userListener?.remove()
        isLoading.value = true
        hasError.value = false
        isInitialLoad = true
        knownPendingIds.clear()

        pengajuanListener = pengajuanRepository.observePengajuan(
            onData = { data ->
                val pendingDocs = data.filter { it.status == "PENDING" }
                if (isInitialLoad) {
                    knownPendingIds.addAll(pendingDocs.map { it.id })
                    isInitialLoad = false
                } else {
                    pendingDocs.forEach { doc ->
                        if (doc.id !in knownPendingIds) {
                            knownPendingIds.add(doc.id)
                            val event = doc.toPengajuanEvent(users.value[doc.userId]?.name.orEmpty())
                            _newSubmissionEvent.tryEmit(event)
                        }
                    }
                }
                documents.value = data
                isLoading.value = false
            },
            onError = {
                hasError.value = true
                isLoading.value = false
            }
        )

        userListener = userRepository.observeAllUsers(
            onUsers = { users.value = it },
            onError = { }
        )
    }

    override fun onCleared() {
        pengajuanListener?.remove()
        userListener?.remove()
        super.onCleared()
    }
}
