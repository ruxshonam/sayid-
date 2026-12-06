package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.AiStudioEngine
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.core.AppLanguage
import com.example.core.LanguageManager
import com.example.core.StudioStrings
import com.example.core.configureAppCheck
import com.example.data.StudioRepository
import com.example.model.UiState
import com.example.ui.components.StudioCosmicBackdrop
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MagicAiStudioTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StudioDeepObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.GalleryViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val STUDIO = "studio"
    const val GALLERY = "gallery"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            MagicAiStudioTheme {
                MagicAiStudioApp()
            }
        }
    }
}

@Composable
fun MagicAiStudioApp(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languageManager = remember(context) { LanguageManager(context.applicationContext) }
    val currentLanguage by languageManager.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val strings = remember(currentLanguage) { StudioStrings.forLanguage(currentLanguage) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = currentLanguage,
            strings = strings,
            onLanguageSelected = { lang ->
                scope.launch { languageManager.setLanguage(lang) }
            },
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                user = user,
                language = currentLanguage,
                languageManager = languageManager
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    user: FirebaseUser,
    language: AppLanguage,
    languageManager: LanguageManager
) {
    val uid = user.uid
    val strings = remember(language) { StudioStrings.forLanguage(language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudioViewModel(
                    repository = StudioRepository(db),
                    aiEngine = AiStudioEngine(),
                    currentUserId = uid
                )
            }
        }
    )

    val galleryViewModel: GalleryViewModel = viewModel(
        key = "gallery_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                GalleryViewModel(
                    repository = StudioRepository(db),
                    currentUserId = uid
                )
            }
        }
    )

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ProfileViewModel(
                    repository = StudioRepository(db),
                    languageManager = languageManager,
                    currentUserId = uid
                )
            }
        }
    )

    LaunchedEffect(uid) {
        profileViewModel.syncProfileOnSignIn(user, language)
    }

    val isAdmin by profileViewModel.isAdmin.collectAsStateWithLifecycle()
    val profileUiState by profileViewModel.profileState.collectAsStateWithLifecycle()
    val isSuspended = (profileUiState as? UiState.Success)?.data?.isSuspended == true

    val tabs = remember(strings, isAdmin) {
        buildList {
            add(NavTab(Routes.STUDIO, strings.navStudio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome))
            add(NavTab(Routes.GALLERY, strings.navGallery, Icons.Rounded.Collections, Icons.Outlined.Collections))
            add(NavTab(Routes.PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person))
            if (isAdmin) {
                add(NavTab(Routes.ADMIN, strings.navAdmin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StudioCosmicBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = StudioDeepObsidian.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = ElectricViolet.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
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
                        NavigationRail(
                            containerColor = StudioDeepObsidian.copy(alpha = 0.92f)
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = ElectricViolet.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.STUDIO,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.STUDIO) {
                            StudioScreen(
                                viewModel = studioViewModel,
                                language = language,
                                strings = strings,
                                isSuspended = isSuspended,
                                onLanguageSelected = profileViewModel::selectLanguage,
                                onShowMessage = showMessage
                            )
                        }
                        composable(Routes.GALLERY) {
                            GalleryScreen(
                                viewModel = galleryViewModel,
                                language = language,
                                strings = strings,
                                onEditCreation = { creation ->
                                    studioViewModel.loadCreationForEdit(creation)
                                    navigateTo(Routes.STUDIO)
                                },
                                onShowMessage = showMessage
                            )
                        }
                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                user = user,
                                viewModel = profileViewModel,
                                language = language,
                                strings = strings,
                                isAdmin = isAdmin,
                                onOpenAdmin = {
                                    if (isAdmin) navigateTo(Routes.ADMIN)
                                }
                            )
                        }
                        composable(Routes.ADMIN) {
                            if (isAdmin) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_$uid",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val db = FirebaseFirestore.getInstance(
                                                app.getString(R.string.firestore_database_id)
                                            )
                                            AdminViewModel(
                                                repository = StudioRepository(db),
                                                currentUserId = uid
                                            )
                                        }
                                    }
                                )
                                AdminDashboardScreen(
                                    viewModel = adminViewModel,
                                    language = language,
                                    strings = strings,
                                    onShowMessage = showMessage
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = "Unauthorized",
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
