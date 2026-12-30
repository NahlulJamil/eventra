package com.wanda0002.mobpro2m.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.wanda0002.mobpro2m.data.EventItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
class HomeViewModel(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var userListener: ListenerRegistration? = null
    private var favListener: ListenerRegistration? = null
    private var eventsListener: ListenerRegistration? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        val uid = user?.uid
        userListener?.remove()
        favListener?.remove()
        eventsListener?.remove()

        if (uid != null) {
            _uiState.update { it.copy(photoUrl = user.photoUrl?.toString()) }
            observeUserProfile(uid)
            observeFavorites(uid)
            observeEvents()
        } else {
            _uiState.update {
                it.copy(
                    userName = "Mahasiswa",
                    photoUrl = null,
                    favoriteIds = emptySet(),
                    events = emptyList(),
                    isLoading = false,
                    errorMessage = null
                )
            }
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authStateListener)
        userListener?.remove()
        favListener?.remove()
        eventsListener?.remove()
        super.onCleared()
    }

    private fun observeUserProfile(uid: String) {
        userListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, _ ->
                val name = snapshot?.getString("nama")
                    ?: snapshot?.getString("name")
                    ?: auth.currentUser?.displayName
                    ?: "Mahasiswa"
                val photo = snapshot?.getString("photoUrl")
                    ?: snapshot?.getString("profilePicture")
                    ?: auth.currentUser?.photoUrl?.toString()
                _uiState.update { it.copy(userName = name, photoUrl = photo) }
            }
    }

    private fun resolvePosterUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed

        val baseUrl = "https://quxshphsvixxmbawrhta.supabase.co/storage/v1/object/public/eventra-poster"
        return "$baseUrl/${trimmed.removePrefix("/")}"
    }

    private fun observeEvents() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        eventsListener = firestore.collection("events")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.localizedMessage)
                    }
                    return@addSnapshotListener
                }

                val eventList = snapshot?.documents?.mapNotNull { doc ->
                    val baseEvent = doc.toObject(EventItem::class.java) ?: return@mapNotNull null

                    val resolvedDate = baseEvent.dateText.ifBlank {
                        val startDate = doc.getString("startDate").orEmpty()
                        val startTime = doc.getString("startTime").orEmpty()
                        val endTime = doc.getString("endTime").orEmpty()
                        if (startTime.isNotBlank() && endTime.isNotBlank()) {
                            "$startDate • $startTime - $endTime"
                        } else {
                            startDate
                        }
                    }

                    val resolvedLocation = baseEvent.location.ifBlank {
                        doc.getString("venue").orEmpty()
                    }

                    val createdMillis = doc.getTimestamp("createdAt")?.toDate()?.time
                        ?: doc.getTimestamp("approvedAt")?.toDate()?.time
                        ?: 0L

                    val rawPoster = baseEvent.posterUrl.ifBlank {
                        doc.getString("imageUrl")
                            ?: doc.getString("poster")
                            ?: ""
                    }
                    val resolvedPoster = resolvePosterUrl(rawPoster)
                    val resolvedPopular = doc.getBoolean("isPopular") ?: baseEvent.isPopular
                    val resolvedInterestCount = (doc.getLong("interestCount") ?: baseEvent.interestCount.toLong())
                        .toInt()
                        .coerceAtLeast(0)

                    Pair(
                        createdMillis,
                        baseEvent.copy(
                            id = doc.id,
                            dateText = resolvedDate,
                            location = resolvedLocation,
                            posterUrl = resolvedPoster,
                            isPopular = resolvedPopular,
                            interestCount = resolvedInterestCount
                        )
                    )
                }?.sortedByDescending { it.first }
                    ?.map { it.second }
                    .orEmpty()

                _uiState.update {
                    it.copy(events = eventList, isLoading = false, errorMessage = null)
                }
            }
    }

    private fun observeFavorites(uid: String) {
        favListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, _ ->
                val rawList = snapshot?.get("favoriteEventIds") as? List<*>
                val ids = rawList?.filterIsInstance<String>()?.toSet().orEmpty()
                _uiState.update { it.copy(favoriteIds = ids) }
            }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelect(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleFavorite(eventId: String) {
        val uid = auth.currentUser?.uid ?: return
        val isCurrentlyFavorite = _uiState.value.favoriteIds.contains(eventId)
        val userRef = firestore.collection("users").document(uid)
        val eventRef = firestore.collection("events").document(eventId)

        val userOp = if (isCurrentlyFavorite) {
            FieldValue.arrayRemove(eventId)
        } else {
            FieldValue.arrayUnion(eventId)
        }

        val interestDelta = if (isCurrentlyFavorite) -1L else 1L

        userRef.set(mapOf("favoriteEventIds" to userOp), SetOptions.merge())
        eventRef.update("interestCount", FieldValue.increment(interestDelta))
            .addOnFailureListener {
                eventRef.set(
                    mapOf("interestCount" to if (isCurrentlyFavorite) 0 else 1),
                    SetOptions.merge()
                )
            }
    }
}