package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CreatorRepository
import com.example.data.SampleCreators
import com.example.model.CollabNote
import com.example.model.CreatorCategory
import com.example.model.CreatorProfile
import com.example.model.IndianCities
import com.example.model.haversineKm
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CreatorWithDistance(
    val creator: CreatorProfile,
    val distanceKm: Double? = null
)

data class UserCoordinates(
    val latitude: Double,
    val longitude: Double,
    val label: String
)

class CreatorViewModel(
    private val repository: CreatorRepository?,
    private val currentUserId: String?
) : ViewModel() {

    val isGuest: Boolean = currentUserId.isNullOrBlank() || repository == null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<CreatorCategory?>(null)
    val selectedCategory: StateFlow<CreatorCategory?> = _selectedCategory.asStateFlow()

    private val _userLocation = MutableStateFlow<UserCoordinates?>(null)
    val userLocation: StateFlow<UserCoordinates?> = _userLocation.asStateFlow()

    private val _selectedMapCity = MutableStateFlow<String?>(null)
    val selectedMapCity: StateFlow<String?> = _selectedMapCity.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val remoteCreatorsState: StateFlow<UiState<List<CreatorProfile>>> =
        if (repository == null || currentUserId.isNullOrBlank()) {
            MutableStateFlow(UiState.Success(emptyList()))
        } else {
            repository.observePublishedCreators()
                .map<List<CreatorProfile>, UiState<List<CreatorProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing creators", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load creators"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        }

    val myCreatorProfile: StateFlow<CreatorProfile?> =
        if (repository == null || currentUserId.isNullOrBlank()) {
            MutableStateFlow(null)
        } else {
            repository.observeMyCreatorProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing my creator profile", firestoreError ?: error)
                    emit(null)
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = null
                )
        }

    val collabNotes: StateFlow<List<CollabNote>> =
        if (repository == null || currentUserId.isNullOrBlank()) {
            MutableStateFlow(emptyList())
        } else {
            repository.observeCollabNotes(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing collab notes", firestoreError ?: error)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList()
                )
        }

    val syncError: StateFlow<String?> = remoteCreatorsState
        .map { (it as? UiState.Error)?.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val isLoadingRemote: StateFlow<Boolean> = remoteCreatorsState
        .map { it is UiState.Loading }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val filteredCreators: StateFlow<List<CreatorWithDistance>> = combine(
        remoteCreatorsState,
        _searchQuery,
        _selectedCategory,
        _userLocation
    ) { remoteState, query, category, location ->
        val remoteList = (remoteState as? UiState.Success)?.data ?: emptyList()
        val combined = (remoteList + SampleCreators.profiles).distinctBy { it.id.ifBlank { it.userId + it.name } }

        val q = query.trim().lowercase()
        val filtered = combined.filter { creator ->
            val matchesCategory = category == null ||
                creator.category.equals(category.firestoreValue, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                creator.name.lowercase().contains(q) ||
                creator.city.lowercase().contains(q) ||
                creator.areaName.lowercase().contains(q) ||
                creator.pinCode.contains(q) ||
                creator.bio.lowercase().contains(q) ||
                creator.category.lowercase().contains(q)
            matchesCategory && matchesQuery
        }

        val withDistance = filtered.map { creator ->
            val dist = location?.let {
                haversineKm(it.latitude, it.longitude, creator.latitude, creator.longitude)
            }
            CreatorWithDistance(creator = creator, distanceKm = dist)
        }

        if (location != null) {
            withDistance.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
        } else {
            withDistance.sortedByDescending { if (it.creator.id == currentUserId) Long.MAX_VALUE else it.creator.followerCount }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SampleCreators.profiles.map { CreatorWithDistance(it) }
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: CreatorCategory?) {
        _selectedCategory.value = category
    }

    fun setUserLocation(latitude: Double, longitude: Double, label: String) {
        _userLocation.value = UserCoordinates(latitude, longitude, label)
        _selectedMapCity.value = null
    }

    fun clearUserLocation() {
        _userLocation.value = null
    }

    fun selectMapCity(city: String?) {
        _selectedMapCity.value = city
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
        _userLocation.value = null
        _selectedMapCity.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun saveProfile(
        name: String,
        category: CreatorCategory,
        city: String,
        areaName: String,
        pinCode: String,
        bio: String,
        followerCount: Long,
        youtubeUrl: String?,
        instagramUrl: String?,
        contactHandle: String?,
        photoData: String?,
        customLat: Double?,
        customLon: Double?,
        onSuccess: () -> Unit
    ) {
        val repo = repository ?: return
        val existing = myCreatorProfile.value != null
        val (resolvedLat, resolvedLon) = if (customLat != null && customLon != null) {
            customLat to customLon
        } else {
            IndianCities.resolveCoordinates(city, pinCode)
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.saveCreatorProfile(
                name = name,
                category = category,
                city = city,
                areaName = areaName,
                pinCode = pinCode,
                bio = bio,
                followerCount = followerCount,
                youtubeUrl = youtubeUrl,
                instagramUrl = instagramUrl,
                contactHandle = contactHandle,
                photoData = photoData,
                latitude = resolvedLat,
                longitude = resolvedLon,
                isExistingProfile = existing
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (existing) "Creator profile updated!" else "Creator profile published!"
                    onSuccess()
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to save profile"
                }
            )
        }
    }

    fun deleteMyProfile(onSuccess: () -> Unit) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.deleteMyCreatorProfile()
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Creator profile removed"
                    onSuccess()
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to remove profile"
                }
            )
        }
    }

    fun sendCollabPitch(creator: CreatorProfile, message: String, onSaved: () -> Unit) {
        val repo = repository
        if (repo == null || currentUserId.isNullOrBlank()) {
            _actionMessage.value = "Pitch copied! Sign in with Google to save collab history."
            onSaved()
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.saveCollabNote(
                creatorId = creator.id.ifBlank { creator.userId },
                creatorName = creator.name,
                message = message
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Collab pitch saved for ${creator.name}!"
                    onSaved()
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not save collab pitch"
                }
            )
        }
    }

    fun deleteCollabNote(noteId: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteCollabNote(noteId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete note"
            }
        }
    }

    fun syncPreferencesToCloud(languageCode: String, darkMode: Boolean, displayName: String?) {
        val repo = repository ?: return
        if (currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            repo.syncUserPreferences(languageCode, darkMode, displayName)
        }
    }

    companion object {
        private const val TAG = "CreatorVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun factory(databaseId: String, currentUserId: String?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val repo = if (currentUserId.isNullOrBlank()) {
                        null
                    } else {
                        CreatorRepository(FirebaseFirestore.getInstance(databaseId))
                    }
                    CreatorViewModel(repository = repo, currentUserId = currentUserId)
                }
            }
    }
}
