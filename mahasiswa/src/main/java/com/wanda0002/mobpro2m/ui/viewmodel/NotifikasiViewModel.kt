package com.wanda0002.mobpro2m.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.wanda0002.mobpro2m.data.NotificationItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class NotifikasiViewModel(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotifikasiUiState())
    val uiState: StateFlow<NotifikasiUiState> = _uiState.asStateFlow()

    private val _newNotification = MutableSharedFlow<NotificationItem>(extraBufferCapacity = 5)
    val newNotification: SharedFlow<NotificationItem> = _newNotification.asSharedFlow()

    private var notifListener: ListenerRegistration? = null
    private var favListener: ListenerRegistration? = null

    private var isInitialLoad = true
    private val knownIds = mutableSetOf<String>()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        notifListener?.remove()
        favListener?.remove()
        val uid = firebaseAuth.currentUser?.uid
        if (uid != null) {
            observeNotifications(uid)
            observeFavoriteDeadlines(uid)
        } else {
            knownIds.clear()
            isInitialLoad = true
            _uiState.update {
                it.copy(notifications = emptyList(), isLoading = false, errorMessage = null)
            }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        notifListener?.remove()
        favListener?.remove()
        super.onCleared()
    }

    private fun observeNotifications(uid: String) {
        notifListener?.remove()
        isInitialLoad = true
        knownIds.clear()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        notifListener = firestore.collection("users")
            .document(uid)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.localizedMessage)
                    }
                    return@addSnapshotListener
                }

                val items = snapshot?.documents?.map { doc ->
                    val ts = doc.getTimestamp("createdAt")
                    NotificationItem(
                        id = doc.id,
                        type = doc.getString("type") ?: "pembaruan",
                        tag = doc.getString("tag") ?: "Pembaruan Info",
                        title = doc.getString("title") ?: "",
                        body = doc.getString("body") ?: "",
                        waktuText = formatRelativeTime(ts),
                        eventId = doc.getString("eventId") ?: "",
                        url = doc.getString("url") ?: "",
                        location = doc.getString("location") ?: "",
                        extraInfo = doc.getString("extraInfo") ?: "",
                        organizer = doc.getString("organizer") ?: "",
                        isRead = doc.getBoolean("isRead") ?: false
                    )
                }.orEmpty()

                if (isInitialLoad) {
                    knownIds.addAll(items.map { it.id })
                    isInitialLoad = false
                } else {
                    items.forEach { item ->
                        if (item.id !in knownIds) {
                            knownIds.add(item.id)
                            _newNotification.tryEmit(item)
                        }
                    }
                }

                _uiState.update {
                    it.copy(notifications = items, isLoading = false, errorMessage = null)
                }
            }
    }

    private fun observeFavoriteDeadlines(uid: String) {
        favListener?.remove()
        favListener = firestore.collection("users")
            .document(uid)
            .addSnapshotListener { userDoc, _ ->
                val rawList = userDoc?.get("favoriteEventIds") as? List<*>
                val favoriteIds = rawList?.filterIsInstance<String>()
                    ?.filter { it.isNotBlank() }
                    ?.distinct()
                    .orEmpty()

                favoriteIds.forEach { eventId ->
                    checkEventRegistrationDeadline(uid, eventId)
                }
            }
    }

    private fun checkEventRegistrationDeadline(uid: String, eventId: String) {
        firestore.collection("events")
            .document(eventId)
            .get()
            .addOnSuccessListener { eventDoc ->
                if (!eventDoc.exists()) return@addOnSuccessListener

                val rawCloseDate = eventDoc.getString("tanggalTutup").orEmpty()
                    .ifBlank { eventDoc.getString("registrationClose").orEmpty() }
                    .trim()
                val closeDate = parseEventDate(rawCloseDate) ?: return@addOnSuccessListener

                val today = LocalDate.now()
                val daysLeft = ChronoUnit.DAYS.between(today, closeDate)
                if (daysLeft !in 0L..3L) return@addOnSuccessListener

                val title = eventDoc.getString("title").orEmpty().ifBlank { "Event Favorit" }
                val location = eventDoc.getString("location").orEmpty()
                    .ifBlank { eventDoc.getString("venue").orEmpty() }
                val registrationUrl = eventDoc.getString("linkPendaftaran").orEmpty()
                    .ifBlank { eventDoc.getString("registrationUrl").orEmpty() }
                val organizer = eventDoc.getString("organizer").orEmpty()

                val formattedDate = closeDate.format(
                    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))
                )
                val notifId = "fav_deadline_${eventId}_${closeDate}"
                val notifRef = firestore.collection("users")
                    .document(uid)
                    .collection("notifications")
                    .document(notifId)

                notifRef.get().addOnSuccessListener { existingDoc ->
                    if (existingDoc.exists()) return@addOnSuccessListener

                    val tag = if (daysLeft == 0L) "Hari Terakhir Daftar" else "Pendaftaran Segera Tutup"
                    val body = when (daysLeft) {
                        0L -> "Hari ini adalah batas akhir pendaftaran untuk acara favoritmu \"$title\" ($formattedDate). Segera daftar sebelum ditutup!"
                        1L -> "Pendaftaran acara favoritmu \"$title\" akan berakhir besok ($formattedDate). Jangan sampai terlewat!"
                        else -> "Pendaftaran acara favoritmu \"$title\" akan berakhir dalam $daysLeft hari lagi ($formattedDate)."
                    }

                    val notifData = mapOf(
                        "type" to "pembaruan",
                        "tag" to tag,
                        "title" to "Batas Pendaftaran: $title",
                        "body" to body,
                        "eventId" to eventId,
                        "url" to registrationUrl,
                        "location" to location,
                        "organizer" to organizer,
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    notifRef.set(notifData)
                }
            }
    }

    private fun parseEventDate(raw: String): LocalDate? {
        if (raw.isBlank()) return null
        val patterns = listOf(
            "dd/MM/yyyy",
            "d/M/yyyy",
            "yyyy-MM-dd",
            "dd-MM-yyyy",
            "d MMMM yyyy",
            "dd MMM yyyy"
        )
        for (pattern in patterns) {
            try {
                val formatter = DateTimeFormatter.ofPattern(pattern, Locale("id", "ID"))
                return LocalDate.parse(raw, formatter)
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun markAsRead(notificationId: String) {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("users")
            .document(uid)
            .collection("notifications")
            .document(notificationId)
            .update("isRead", true)
    }

    private fun formatRelativeTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Baru saja"
        val diffMillis = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
        val minutes = diffMillis / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L

        return when {
            minutes < 1 -> "Baru saja"
            minutes < 60 -> "$minutes menit yang lalu"
            hours < 24 -> "$hours jam yang lalu"
            days < 7 -> "$days hari yang lalu"
            else -> SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
        }
    }
}
