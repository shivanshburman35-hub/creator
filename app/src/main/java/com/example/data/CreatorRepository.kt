package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CollabNote
import com.example.model.CreatorCategory
import com.example.model.CreatorProfile
import com.example.model.UserPreference
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CreatorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun observePublishedCreators(): Flow<List<CreatorProfile>> = flow {
        val uid = requireUserId()
        val path = "creators"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyCreatorProfile(userId: String): Flow<CreatorProfile?> = flow {
        requireUserId()
        val path = "creators/$userId"
        emitAll(
            db.collection("creators").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CreatorProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCollabNotes(userId: String): Flow<List<CollabNote>> = flow {
        requireUserId()
        val path = "users/$userId/collab_notes"
        emitAll(
            db.collection("users").document(userId).collection("collab_notes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CollabNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCreatorProfile(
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
        latitude: Double,
        longitude: Double,
        isExistingProfile: Boolean
    ): Result<Unit> {
        var docPath = "creators/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            val trimmedCity = city.trim()
            val trimmedArea = areaName.trim()
            val trimmedPin = pinCode.trim()
            val trimmedBio = bio.trim()

            require(trimmedName.length in 2..80) { "Name must be between 2 and 80 characters." }
            require(trimmedCity.length in 2..60) { "City must be between 2 and 60 characters." }
            require(trimmedArea.length in 2..80) { "Area name must be between 2 and 80 characters." }
            require(trimmedPin.matches(Regex("^[1-9][0-9]{5}$"))) { "Enter a valid 6-digit Indian PIN code." }
            require(trimmedBio.length in 5..400) { "Bio must be between 5 and 400 characters." }
            require(followerCount in 0L..1_000_000_000L) { "Follower count must be 0 or higher." }

            val docRef = db.collection("creators").document(uid)
            docPath = docRef.path

            val cleanYoutube = youtubeUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val cleanInstagram = instagramUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val cleanContact = contactHandle?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val cleanPhoto = photoData?.trim()?.takeIf { it.isNotEmpty() }?.take(195_000)

            if (isExistingProfile) {
                val updatePayload = mutableMapOf<String, Any>(
                    "name" to trimmedName,
                    "category" to category.firestoreValue,
                    "city" to trimmedCity,
                    "areaName" to trimmedArea,
                    "pinCode" to trimmedPin,
                    "bio" to trimmedBio,
                    "followerCount" to followerCount,
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "status" to "published",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanYoutube != null) updatePayload["youtubeUrl"] = cleanYoutube
                if (cleanInstagram != null) updatePayload["instagramUrl"] = cleanInstagram
                if (cleanContact != null) updatePayload["contactHandle"] = cleanContact
                if (cleanPhoto != null) updatePayload["photoData"] = cleanPhoto

                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "category" to category.firestoreValue,
                    "city" to trimmedCity,
                    "areaName" to trimmedArea,
                    "pinCode" to trimmedPin,
                    "bio" to trimmedBio,
                    "followerCount" to followerCount,
                    "youtubeUrl" to cleanYoutube,
                    "instagramUrl" to cleanInstagram,
                    "contactHandle" to cleanContact,
                    "photoData" to cleanPhoto,
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "status" to "published",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingProfile) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteMyCreatorProfile(): Result<Unit> {
        var docPath = "creators/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("creators").document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCollabNote(creatorId: String, creatorName: String, message: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collab_notes"
        return try {
            val uid = requireUserId()
            val trimmedMsg = message.trim()
            require(trimmedMsg.length in 2..500) { "Message must be between 2 and 500 characters." }
            val safeCreatorName = creatorName.trim().take(80).ifBlank { "Creator" }
            val docRef = db.collection("users").document(uid).collection("collab_notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "creatorId" to creatorId,
                "creatorName" to safeCreatorName,
                "message" to trimmedMsg,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCollabNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collab_notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("collab_notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncUserPreferences(preferredLanguage: String, darkMode: Boolean, displayName: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val cleanName = displayName?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "preferredLanguage" to preferredLanguage,
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanName != null) updateMap["displayName"] = cleanName
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "preferredLanguage" to preferredLanguage,
                    "darkMode" to darkMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
