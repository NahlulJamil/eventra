package com.nahluljamil0075.admin.ui.screen.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.nahluljamil0075.admin.data.UserRepository
import com.nahluljamil0075.admin.data.UserRole
import com.wanda0002.mobpro2s.util.SharedUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AdminAccess {
    data object Checking : AdminAccess
    data object Granted : AdminAccess
    data object Denied : AdminAccess
    data object Error : AdminAccess
}

class AppViewModel : ViewModel() {

    val userFlow = SharedUtil.getUserFlow(viewModelScope)

    private val userRepository = UserRepository()

    private val _access = MutableStateFlow<AdminAccess>(AdminAccess.Checking)
    val access: StateFlow<AdminAccess> = _access.asStateFlow()

    private var accessListener: ListenerRegistration? = null

    init {
        viewModelScope.launch {
            userFlow.collect { user ->
                if (user == null) {
                    accessListener?.remove()
                    accessListener = null
                    _access.value = AdminAccess.Checking
                } else {
                    observeAccess(user.uid)
                }
            }
        }
    }

    fun retry() {
        val uid = userFlow.value?.uid ?: return
        observeAccess(uid)
    }

    private fun observeAccess(uid: String) {
        accessListener?.remove()
        _access.value = AdminAccess.Checking
        accessListener = userRepository.observeUser(
            uid = uid,
            onUser = { profile ->
                _access.value = if (profile?.role == UserRole.ADMIN) {
                    AdminAccess.Granted
                } else {
                    AdminAccess.Denied
                }
            },
            onError = { _access.value = AdminAccess.Error }
        )
    }

    override fun onCleared() {
        accessListener?.remove()
        super.onCleared()
    }
}
