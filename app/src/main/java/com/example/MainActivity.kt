package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FoodVisionRepository
import com.example.data.MealRepository
import com.example.data.OpenFoodFactsRepository
import com.example.data.signOutUser
import com.example.data.todayDateKey
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.PlateLensTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.PlateLensViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            PlateLensTheme {
                PlateLensAppRoot()
            }
        }
    }
}

@Composable
private fun PlateLensAppRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            PlateLensMainShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Food Explorer",
            )
        }
    }
}

@Composable
private fun PlateLensMainShell(
    currentUserId: String,
    displayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PlateLensViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PlateLensViewModel(
                    mealRepository = MealRepository(db),
                    foodVisionRepository = FoodVisionRepository(),
                    openFoodFactsRepository = OpenFoodFactsRepository(),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealsState.collectAsStateWithLifecycle()
    val totals by viewModel.selectedDateTotals.collectAsStateWithLifecycle()
    val capturedBitmap by viewModel.capturedBitmap.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCuisine by viewModel.selectedCuisine.collectAsStateWithLifecycle()
    val dbSearchState by viewModel.dbSearchState.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back gesture from secondary tabs returns to Today dashboard
    BackHandler(enabled = selectedTab != AppTab.TODAY) {
        viewModel.selectTab(AppTab.TODAY)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        val handleSignOut: () -> Unit = {
            signOutUser(credentialManager = credentialManager, scope = scope)
        }

        val tabContent: @Composable (Modifier) -> Unit = { contentModifier ->
            when (selectedTab) {
                AppTab.TODAY -> DashboardScreen(
                    profileState = profileState,
                    mealsState = mealsState,
                    totals = totals,
                    selectedDateKey = selectedDateKey,
                    onShiftDate = viewModel::shiftDate,
                    onResetToToday = { viewModel.selectDate(todayDateKey()) },
                    onOpenScan = { viewModel.selectTab(AppTab.SCAN) },
                    onOpenSearch = { viewModel.selectTab(AppTab.SEARCH) },
                    onUpdateMeal = viewModel::updateExistingMeal,
                    onDeleteMeal = viewModel::deleteMeal,
                    onSaveGoals = viewModel::saveDailyGoals,
                    onSignOut = handleSignOut,
                    modifier = contentModifier,
                )
                AppTab.SCAN -> ScanScreen(
                    capturedBitmap = capturedBitmap,
                    scanState = scanState,
                    isSaving = isSaving,
                    onPhotoReady = viewModel::onPhotoSelected,
                    onClearScan = viewModel::clearScan,
                    onRetryScan = viewModel::retryScan,
                    onUpdateItem = viewModel::updateScannedItem,
                    onRemoveItem = viewModel::removeScannedItem,
                    onLogSingleItem = { item -> viewModel.logFoodItem(item) },
                    onLogAllItems = viewModel::logAllScannedItems,
                    modifier = contentModifier,
                )
                AppTab.SEARCH -> SearchScreen(
                    query = searchQuery,
                    selectedCuisine = selectedCuisine,
                    dbSearchState = dbSearchState,
                    aiSearchState = aiSearchState,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSelectCuisine = viewModel::selectCuisine,
                    onSearchDatabase = viewModel::searchOpenFoodFacts,
                    onEstimateWithAi = viewModel::estimateDishWithAi,
                    onLogFoodItem = { item -> viewModel.logFoodItem(item) },
                    modifier = contentModifier,
                )
                AppTab.DIARY -> DiaryScreen(
                    mealsState = mealsState,
                    onUpdateMeal = viewModel::updateExistingMeal,
                    onDeleteMeal = viewModel::deleteMeal,
                    modifier = contentModifier,
                )
            }
        }

        if (useNavRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    tabContent(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            ) { innerPadding ->
                tabContent(Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.TODAY -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
        AppTab.SCAN -> if (selected) Icons.Rounded.CameraAlt else Icons.Outlined.CameraAlt
        AppTab.SEARCH -> if (selected) Icons.Rounded.Search else Icons.Outlined.Search
        AppTab.DIARY -> if (selected) Icons.Rounded.Book else Icons.Outlined.Book
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
