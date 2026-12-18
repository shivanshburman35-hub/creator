package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.CreatorCategory
import com.example.model.CreatorProfile
import com.example.ui.components.CreatorCard
import com.example.ui.strings.AppStrings
import com.example.ui.viewmodel.CreatorWithDistance
import com.example.ui.viewmodel.UserCoordinates
import com.google.android.gms.location.LocationServices

@Composable
fun ExploreScreen(
    creators: List<CreatorWithDistance>,
    searchQuery: String,
    selectedCategory: CreatorCategory?,
    userLocation: UserCoordinates?,
    currentUserId: String?,
    isLoadingRemote: Boolean,
    darkMode: Boolean,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (CreatorCategory?) -> Unit,
    onLocationDetected: (Double, Double, String) -> Unit,
    onClearLocation: () -> Unit,
    onResetFilters: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onVisitChannel: (CreatorProfile) -> Unit,
    onCollaborate: (CreatorProfile) -> Unit,
    onViewOnMap: (CreatorProfile) -> Unit
) {
    val context = LocalContext.current
    var locationHint by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCurrentCoordinates(
                context = context,
                onSuccess = { lat, lon ->
                    locationHint = null
                    onLocationDetected(lat, lon, if (strings.isHindi) "मेरा स्थान" else "My Location")
                },
                onUnavailable = {
                    // Fallback to Central MP / Katni coordinates when emulator has no mock GPS fix yet
                    locationHint = if (strings.isHindi) {
                        "GPS सिग्नल नहीं मिला — कटनी/मध्य भारत क्षेत्र से दूरी दिखाई जा रही है।"
                    } else {
                        "GPS fix unavailable — showing distances from Katni, MP."
                    }
                    onLocationDetected(23.8388, 80.3942, "Katni (Demo GPS)")
                }
            )
        } else {
            locationHint = if (strings.isHindi) {
                "लोकेशन अनुमति अस्वीकृत। आप ऊपर शहर या पिन कोड से खोज सकते हैं।"
            } else {
                "Location permission denied. You can still search by city or PIN code."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Header Row + Compact Hero Banner
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.appSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleLanguage,
                                modifier = Modifier.testTag("explore_language_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = "Switch language"
                                )
                            }
                            IconButton(
                                onClick = onToggleDarkMode,
                                modifier = Modifier.testTag("explore_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Toggle dark mode"
                                )
                            }
                        }
                    }

                    // Editorial Hero Strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_discover),
                            contentDescription = "Discover Indian creators banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xD9151845),
                                            Color(0x73151845),
                                            Color(0x22151845)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(
                                    text = if (strings.isHindi) "लोकल क्रिएटर नेटवर्क" else "Local Creator Network",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${creators.size} ${strings.creatorsFound}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFD166)
                                )
                            }
                        }
                    }

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_creator_input"),
                        placeholder = {
                            Text(
                                text = strings.searchPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    // Location Button + Quick City Pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            AssistChip(
                                onClick = {
                                    if (userLocation != null) {
                                        onClearLocation()
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            fetchCurrentCoordinates(
                                                context = context,
                                                onSuccess = { lat, lon ->
                                                    locationHint = null
                                                    onLocationDetected(lat, lon, if (strings.isHindi) "मेरा स्थान" else "My Location")
                                                },
                                                onUnavailable = {
                                                    locationHint = if (strings.isHindi) {
                                                        "GPS सिग्नल नहीं मिला — कटनी से दूरी दिखाई जा रही है।"
                                                    } else {
                                                        "GPS fix unavailable — showing distances from Katni, MP."
                                                    }
                                                    onLocationDetected(23.8388, 80.3942, "Katni (Demo GPS)")
                                                }
                                            )
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (userLocation != null) {
                                            "${strings.locationActive} (${userLocation.label}) ✕"
                                        } else {
                                            strings.useMyLocation
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (userLocation != null) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                modifier = Modifier.testTag("use_my_location_chip")
                            )
                        }
                        items(listOf("Katni", "Jabalpur", "Bhopal", "Indore", "Delhi")) { city ->
                            FilterChip(
                                selected = searchQuery.equals(city, ignoreCase = true),
                                onClick = {
                                    if (searchQuery.equals(city, ignoreCase = true)) {
                                        onSearchChange("")
                                    } else {
                                        onSearchChange(city)
                                    }
                                },
                                label = { Text(city) }
                            )
                        }
                    }

                    if (locationHint != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = locationHint!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Category Filter Tabs
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text(strings.allCategories) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("category_tab_all")
                            )
                        }
                        items(CreatorCategory.entries) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    onSelectCategory(if (selectedCategory == category) null else category)
                                },
                                label = { Text(strings.categoryLabel(category)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("category_tab_${category.name.lowercase()}")
                            )
                        }
                    }

                    if (isLoadingRemote) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (creators.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.noResultsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.noResultsHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onResetFilters) {
                            Text(strings.resetFilters)
                        }
                    }
                }
            } else {
                items(
                    items = creators,
                    key = { it.creator.id.ifBlank { it.creator.userId + it.creator.name } }
                ) { item ->
                    CreatorCard(
                        creator = item.creator,
                        distanceKm = item.distanceKm,
                        isOwnProfile = currentUserId != null && item.creator.userId == currentUserId,
                        strings = strings,
                        onVisitChannel = { onVisitChannel(item.creator) },
                        onCollaborate = { onCollaborate(item.creator) },
                        onViewOnMap = { onViewOnMap(item.creator) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
fun fetchCurrentCoordinates(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onUnavailable: () -> Unit
) {
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    fusedClient.lastLocation
        .addOnSuccessListener { location ->
            if (location != null) {
                onSuccess(location.latitude, location.longitude)
            } else {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val fallback = runCatching {
                    lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        ?: lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                }.getOrNull()
                if (fallback != null) {
                    onSuccess(fallback.latitude, fallback.longitude)
                } else {
                    onUnavailable()
                }
            }
        }
        .addOnFailureListener {
            onUnavailable()
        }
}
