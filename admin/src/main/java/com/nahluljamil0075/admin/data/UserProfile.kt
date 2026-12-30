package com.nahluljamil0075.admin.data

import com.google.firebase.firestore.DocumentSnapshot

object UserRole {
    const val ADMIN = "admin"
    const val PANITIA = "panitia"
    const val MAHASISWA = "mahasiswa"
}

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "",
    val activeEventId: String? = null
)

fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
    uid = id,
    name = getString("name").orEmpty(),
    email = getString("email").orEmpty(),
    photoUrl = getString("photoUrl").orEmpty(),
    role = getString("role").orEmpty(),
    activeEventId = getString("activeEventId")
)
