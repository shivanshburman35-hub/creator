package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.auth.GoogleSignInButton
import com.example.model.CreatorCategory
import com.example.model.CreatorProfile
import com.example.model.IndianCities
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.compressImageUriToBase64DataUri
import com.example.ui.strings.AppStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddProfileScreen(
    isGuest: Boolean,
    existingProfile: CreatorProfile?,
    isSaving: Boolean,
    strings: AppStrings,
    onAuthSuccess: () -> Unit,
    onSaveProfile: (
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
        customLon: Double?
    ) -> Unit,
    onDeleteProfile: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (isGuest) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 460.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(36.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = strings.guestLockTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.guestLockDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    var guestAuthError by remember { mutableStateOf<String?>(null) }
                    GoogleSignInButton(
                        label = strings.signInWithGoogle,
                        onAuthSuccess = {
                            guestAuthError = null
                            onAuthSuccess()
                        },
                        onAuthError = { guestAuthError = it }
                    )
                    if (guestAuthError != null) {
                        Text(
                            text = guestAuthError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        return
    }

    var name by remember(existingProfile?.id) { mutableStateOf(existingProfile?.name ?: "") }
    var category by remember(existingProfile?.id) {
        mutableStateOf(existingProfile?.categoryEnum ?: CreatorCategory.YOUTUBER)
    }
    var city by remember(existingProfile?.id) { mutableStateOf(existingProfile?.city ?: "") }
    var areaName by remember(existingProfile?.id) { mutableStateOf(existingProfile?.areaName ?: "") }
    var pinCode by remember(existingProfile?.id) { mutableStateOf(existingProfile?.pinCode ?: "") }
    var bio by remember(existingProfile?.id) { mutableStateOf(existingProfile?.bio ?: "") }
    var followersText by remember(existingProfile?.id) {
        mutableStateOf(existingProfile?.followerCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var youtubeUrl by remember(existingProfile?.id) { mutableStateOf(existingProfile?.youtubeUrl ?: "") }
    var instagramUrl by remember(existingProfile?.id) { mutableStateOf(existingProfile?.instagramUrl ?: "") }
    var contactHandle by remember(existingProfile?.id) { mutableStateOf(existingProfile?.contactHandle ?: "") }
    var photoData by remember(existingProfile?.id) { mutableStateOf(existingProfile?.photoData) }
    var customCoords by remember(existingProfile?.id) {
        mutableStateOf(
            existingProfile?.let { it.latitude to it.longitude }
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(existingProfile) {
        if (existingProfile != null && name.isBlank()) {
            name = existingProfile.name
            category = existingProfile.categoryEnum
            city = existingProfile.city
            areaName = existingProfile.areaName
            pinCode = existingProfile.pinCode
            bio = existingProfile.bio
            followersText = existingProfile.followerCount.toString()
            youtubeUrl = existingProfile.youtubeUrl ?: ""
            instagramUrl = existingProfile.instagramUrl ?: ""
            contactHandle = existingProfile.contactHandle ?: ""
            photoData = existingProfile.photoData
            customCoords = existingProfile.latitude to existingProfile.longitude
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = compressImageUriToBase64DataUri(context, uri)
                if (compressed != null) {
                    photoData = compressed
                }
            }
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCurrentCoordinates(
                context = context,
                onSuccess = { lat, lon -> customCoords = lat to lon },
                onUnavailable = {
                    customCoords = IndianCities.resolveCoordinates(city, pinCode)
                }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingProfile != null) strings.editTitle else strings.registerTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Photo Picker Row
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CreatorAvatar(
                        name = name.ifBlank { "CK" },
                        photoData = photoData,
                        size = 64.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isHindi) "प्रोफ़ाइल फोटो" else "Profile Photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (strings.isHindi) {
                                "गैलरी से चुनें (कोई स्टोरेज अनुमति नहीं)"
                            } else {
                                "Pick from gallery via Android Photo Picker"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickPhoto)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text(strings.labelName) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.labelCategory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CreatorCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.singleCategoryLabel(cat)) }
                        )
                    }
                }
            }

            // Quick City Fill Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Katni", "Jabalpur", "Bhopal", "Indore", "Delhi").forEach { presetCity ->
                    AssistChip(
                        onClick = {
                            val match = IndianCities.presets.first { it.city == presetCity }
                            city = match.city
                            if (pinCode.isBlank()) pinCode = match.defaultPin
                            customCoords = match.latitude to match.longitude
                        },
                        label = { Text(presetCity) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 60) city = it },
                    label = { Text(strings.labelCity) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_city_input")
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(6)
                        pinCode = digits
                    },
                    label = { Text(strings.labelPinCode) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_pincode_input")
                )
            }

            OutlinedTextField(
                value = areaName,
                onValueChange = { if (it.length <= 80) areaName = it },
                label = { Text(strings.labelArea) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_area_input")
            )

            OutlinedButton(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        fetchCurrentCoordinates(
                            context = context,
                            onSuccess = { lat, lon -> customCoords = lat to lon },
                            onUnavailable = {
                                customCoords = IndianCities.resolveCoordinates(city, pinCode)
                            }
                        )
                    } else {
                        gpsLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.MyLocation, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (customCoords != null) {
                        val (lat, lon) = customCoords!!
                        "Map Pin Ready (${String.format("%.2f", lat)}, ${String.format("%.2f", lon)})"
                    } else {
                        strings.useMyLocation
                    }
                )
            }

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 400) bio = it },
                label = { Text(strings.labelBio) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_bio_input")
            )

            OutlinedTextField(
                value = followersText,
                onValueChange = { input ->
                    followersText = input.filter { it.isDigit() }.take(10)
                },
                label = { Text(strings.labelFollowers) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_followers_input")
            )

            OutlinedTextField(
                value = youtubeUrl,
                onValueChange = { if (it.length <= 300) youtubeUrl = it },
                label = { Text(strings.labelYoutube) },
                placeholder = { Text("https://youtube.com/@yourchannel") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_youtube_input")
            )

            OutlinedTextField(
                value = instagramUrl,
                onValueChange = { if (it.length <= 300) instagramUrl = it },
                label = { Text(strings.labelInstagram) },
                placeholder = { Text("https://instagram.com/yourhandle") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_instagram_input")
            )

            OutlinedTextField(
                value = contactHandle,
                onValueChange = { if (it.length <= 100) contactHandle = it },
                label = { Text(strings.labelContact) },
                placeholder = { Text("@yourhandle") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_contact_input")
            )

            if (validationError != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedCity = city.trim()
                    val trimmedArea = areaName.trim()
                    val trimmedPin = pinCode.trim()
                    val trimmedBio = bio.trim()
                    val count = followersText.toLongOrNull()

                    validationError = when {
                        trimmedName.length < 2 -> if (strings.isHindi) "कम से कम 2 अक्षर का नाम लिखें।" else "Enter a creator name (at least 2 characters)."
                        trimmedCity.length < 2 -> if (strings.isHindi) "शहर का नाम दर्ज करें।" else "Enter your city name."
                        trimmedArea.length < 2 -> if (strings.isHindi) "इलाके का नाम दर्ज करें।" else "Enter your area or locality name."
                        !trimmedPin.matches(Regex("^[1-9][0-9]{5}$")) -> if (strings.isHindi) "मान्य 6-अंकीय पिन कोड दर्ज करें।" else "Enter a valid 6-digit Indian PIN code."
                        trimmedBio.length < 5 -> if (strings.isHindi) "कम से कम 5 अक्षरों का बायो लिखें।" else "Write a short bio (at least 5 characters)."
                        count == null -> if (strings.isHindi) "फॉलोअर्स / सब्सक्राइबर्स की संख्या लिखें।" else "Enter your subscriber or follower count."
                        else -> null
                    }

                    if (validationError == null && count != null) {
                        onSaveProfile(
                            trimmedName,
                            category,
                            trimmedCity,
                            trimmedArea,
                            trimmedPin,
                            trimmedBio,
                            count,
                            youtubeUrl.takeIf { it.isNotBlank() },
                            instagramUrl.takeIf { it.isNotBlank() },
                            contactHandle.takeIf { it.isNotBlank() },
                            photoData,
                            customCoords?.first,
                            customCoords?.second
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_profile_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (existingProfile != null) strings.updateProfile else strings.saveProfile,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            if (existingProfile != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_profile_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.deleteProfile,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteProfile) },
            text = {
                Text(
                    if (strings.isHindi) {
                        "क्या आप वाकई अपनी क्रिएटर प्रोफ़ाइल मैप और डिस्कवरी फ़ीड से हटाना चाहते हैं?"
                    } else {
                        "Remove your creator profile from the discovery feed and map?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteProfile()
                    }
                ) {
                    Text(strings.deleteProfile, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (strings.isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}
