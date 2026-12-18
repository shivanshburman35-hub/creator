package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.data.LocalAppPrefs
import com.example.data.LocalPreferencesStore
import com.example.model.AppLanguage
import com.example.model.CreatorProfile
import com.example.ui.components.CollaborateSheet
import com.example.ui.components.openExternalUrl
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddProfileScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.MapScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.CreatorKhojTheme
import com.example.ui.viewmodel.CreatorViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class MainTab {
    EXPLORE, MAP, ADD_PROFILE, ACCOUNT
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CreatorKhojApp()
        }
    }
}

@Composable
fun CreatorKhojApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { LocalPreferencesStore(context) }
    val localPrefs by prefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalAppPrefs())
    val strings = remember(localPrefs.language) { AppStrings.forLanguage(localPrefs.language) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    CreatorKhojTheme(darkTheme = localPrefs.darkMode) {
        val user = currentUser
        if (user == null && !isGuestMode) {
            AuthScreen(
                strings = strings,
                darkMode = localPrefs.darkMode,
                language = localPrefs.language,
                onToggleDarkMode = {
                    scope.launch { prefsStore.setDarkMode(!localPrefs.darkMode) }
                },
                onToggleLanguage = {
                    val next = if (localPrefs.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
                    scope.launch { prefsStore.setLanguage(next) }
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onContinueAsGuest = { isGuestMode = true }
            )
        } else {
            val sessionKey = user?.uid ?: "guest"
            key(sessionKey) {
                MainShell(
                    firebaseUser = user,
                    currentUserId = user?.uid,
                    darkMode = localPrefs.darkMode,
                    language = localPrefs.language,
                    strings = strings,
                    onSetDarkMode = { enabled ->
                        scope.launch { prefsStore.setDarkMode(enabled) }
                    },
                    onSetLanguage = { lang ->
                        scope.launch { prefsStore.setLanguage(lang) }
                    },
                    onAuthSuccess = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onSignedOut = {
                        isGuestMode = false
                        currentUser = null
                    }
                )
            }
        }
    }
}

@Composable
private fun MainShell(
    firebaseUser: FirebaseUser?,
    currentUserId: String?,
    darkMode: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onSetDarkMode: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val viewModel: CreatorViewModel = viewModel(
        key = currentUserId ?: "guest",
        factory = CreatorViewModel.factory(databaseId, currentUserId)
    )

    val creators by viewModel.filteredCreators.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val selectedMapCity by viewModel.selectedMapCity.collectAsStateWithLifecycle()
    val myProfile by viewModel.myCreatorProfile.collectAsStateWithLifecycle()
    val collabNotes by viewModel.collabNotes.collectAsStateWithLifecycle()
    val isLoadingRemote by viewModel.isLoadingRemote.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.EXPLORE) }
    var focusedMapCreatorId by remember { mutableStateOf<String?>(null) }
    var collabTarget by remember { mutableStateOf<CreatorProfile?>(null) }
    var channelChooserTarget by remember { mutableStateOf<CreatorProfile?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != MainTab.EXPLORE) {
        BackHandler {
            currentTab = MainTab.EXPLORE
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    LaunchedEffect(syncError) {
        val err = syncError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(err)
    }

    val navItems = remember(strings) {
        listOf(
            NavItem(MainTab.EXPLORE, strings.navExplore, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
            NavItem(MainTab.MAP, strings.navMap, Icons.Rounded.Map, Icons.Outlined.Map, "nav_map"),
            NavItem(MainTab.ADD_PROFILE, strings.navAddProfile, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_add_profile"),
            NavItem(MainTab.ACCOUNT, strings.navAccount, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_account")
        )
    }

    val handleVisitChannel: (CreatorProfile) -> Unit = { creator ->
        val hasYt = !creator.youtubeUrl.isNullOrBlank()
        val hasIg = !creator.instagramUrl.isNullOrBlank()
        when {
            hasYt && hasIg -> channelChooserTarget = creator
            hasYt -> openExternalUrl(context, creator.youtubeUrl)
            hasIg -> openExternalUrl(context, creator.instagramUrl)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainTab.EXPLORE -> {
                            ExploreScreen(
                                creators = creators,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                userLocation = userLocation,
                                currentUserId = currentUserId,
                                isLoadingRemote = isLoadingRemote,
                                darkMode = darkMode,
                                strings = strings,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onLocationDetected = viewModel::setUserLocation,
                                onClearLocation = viewModel::clearUserLocation,
                                onResetFilters = viewModel::resetFilters,
                                onToggleDarkMode = {
                                    val next = !darkMode
                                    onSetDarkMode(next)
                                    viewModel.syncPreferencesToCloud(language.code, next, firebaseUser?.displayName)
                                },
                                onToggleLanguage = {
                                    val next = if (language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
                                    onSetLanguage(next)
                                    viewModel.syncPreferencesToCloud(next.code, darkMode, firebaseUser?.displayName)
                                },
                                onVisitChannel = handleVisitChannel,
                                onCollaborate = { collabTarget = it },
                                onViewOnMap = { creator ->
                                    focusedMapCreatorId = creator.id.ifBlank { creator.userId }
                                    currentTab = MainTab.MAP
                                }
                            )
                        }

                        MainTab.MAP -> {
                            MapScreen(
                                creators = creators,
                                focusedCreatorId = focusedMapCreatorId,
                                selectedMapCity = selectedMapCity,
                                userLocation = userLocation,
                                darkMode = darkMode,
                                strings = strings,
                                onSelectCity = viewModel::selectMapCity,
                                onClearFocusedCreator = { focusedMapCreatorId = null },
                                onVisitChannel = handleVisitChannel,
                                onCollaborate = { collabTarget = it }
                            )
                        }

                        MainTab.ADD_PROFILE -> {
                            AddProfileScreen(
                                isGuest = viewModel.isGuest,
                                existingProfile = myProfile,
                                isSaving = isSaving,
                                strings = strings,
                                onAuthSuccess = onAuthSuccess,
                                onSaveProfile = { name, cat, city, area, pin, bio, count, yt, ig, contact, photo, lat, lon ->
                                    viewModel.saveProfile(
                                        name = name,
                                        category = cat,
                                        city = city,
                                        areaName = area,
                                        pinCode = pin,
                                        bio = bio,
                                        followerCount = count,
                                        youtubeUrl = yt,
                                        instagramUrl = ig,
                                        contactHandle = contact,
                                        photoData = photo,
                                        customLat = lat,
                                        customLon = lon
                                    ) {
                                        currentTab = MainTab.EXPLORE
                                    }
                                },
                                onDeleteProfile = {
                                    viewModel.deleteMyProfile {
                                        currentTab = MainTab.EXPLORE
                                    }
                                }
                            )
                        }

                        MainTab.ACCOUNT -> {
                            AccountScreen(
                                firebaseUser = firebaseUser,
                                isGuest = viewModel.isGuest,
                                myCreatorProfile = myProfile,
                                collabNotes = collabNotes,
                                darkMode = darkMode,
                                language = language,
                                strings = strings,
                                onToggleDarkMode = { next ->
                                    onSetDarkMode(next)
                                    viewModel.syncPreferencesToCloud(language.code, next, firebaseUser?.displayName)
                                },
                                onSelectLanguage = { next ->
                                    onSetLanguage(next)
                                    viewModel.syncPreferencesToCloud(next.code, darkMode, firebaseUser?.displayName)
                                },
                                onNavigateToAddProfile = { currentTab = MainTab.ADD_PROFILE },
                                onDeleteCollabNote = viewModel::deleteCollabNote,
                                onAuthSuccess = onAuthSuccess,
                                onSignedOut = onSignedOut
                            )
                        }
                    }
                }
            }
        }
    }

    collabTarget?.let { creator ->
        CollaborateSheet(
            creator = creator,
            strings = strings,
            isSaving = isSaving,
            onDismiss = { collabTarget = null },
            onSendPitch = { msg ->
                viewModel.sendCollabPitch(creator, msg) {
                    collabTarget = null
                }
            }
        )
    }

    channelChooserTarget?.let { creator ->
        AlertDialog(
            onDismissRequest = { channelChooserTarget = null },
            title = { Text(creator.name) },
            text = {
                Text(
                    if (strings.isHindi) "कौन-सा चैनल खोलें?" else "Which channel would you like to visit?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        channelChooserTarget = null
                        openExternalUrl(context, creator.youtubeUrl)
                    }
                ) {
                    Text("YouTube")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        channelChooserTarget = null
                        openExternalUrl(context, creator.instagramUrl)
                    }
                ) {
                    Text("Instagram")
                }
            }
        )
    }
}
