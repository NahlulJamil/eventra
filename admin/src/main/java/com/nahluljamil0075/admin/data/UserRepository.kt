package com.nahluljamil0075.admin.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class UserRepository {

    private val firestore = FirebaseFirestore.getInstance()

    fun observeUser(
        uid: String,
        onUser: (UserProfile?) -> Unit,
        onError: () -> Unit
    ): ListenerRegistration =
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError()
                    return@addSnapshotListener
                }
                onUser(snapshot?.takeIf { it.exists() }?.toUserProfile())
            }

    fun observeAllUsers(
        onUsers: (Map<String, UserProfile>) -> Unit,
        onError: () -> Unit
    ): ListenerRegistration =
        firestore.collection(COLLECTION_USERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError()
                    return@addSnapshotListener
                }
                val users = snapshot?.documents
                    ?.filter { it.exists() }
                    ?.map { it.toUserProfile() }
                    ?.associateBy { it.uid }
                    .orEmpty()
                onUsers(users)
            }

    fun demotePanitiaToMahasiswa(
        userId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_USERS).document(userId)
            .update(
                mapOf(
                    "role" to UserRole.MAHASISWA,
                    "activeEventId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onError(error.message ?: "Gagal mengubah role pengguna.")
            }
    }

    private companion object {
        const val COLLECTION_USERS = "users"
    }
}
