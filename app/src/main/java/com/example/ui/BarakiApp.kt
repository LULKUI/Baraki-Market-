package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.BarakiRepository
import com.example.data.Listing
import com.example.data.Shop
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.ShopDetailScreen
import com.example.ui.screens.ShopsDirectoryScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val index: Int,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val APP_TABS = listOf(
    NavTab(0, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(1, R.string.nav_explore, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_explore"),
    NavTab(2, R.string.nav_publish, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_publish"),
    NavTab(3, R.string.nav_shops, Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_shops"),
    NavTab(4, R.string.nav_account, Icons.Rounded.Person, Icons.Outlined.Person, "nav_account"),
)

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class ListingDetail(val listing: Listing) : OverlayRoute
    data class ShopDetail(val shop: Shop) : OverlayRoute
    data object AdminDashboard : OverlayRoute
}

@Composable
fun BarakiAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: BarakiViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        val repo = BarakiRepository(db, Firebase.auth)
                        BarakiViewModel(
                            repository = repo,
                            currentUserId = uid,
                            currentUserDisplayName = user.displayName ?: "مستخدم براقي",
                            currentUserEmail = user.email.orEmpty(),
                        )
                    }
                },
            )
            BarakiMainScaffold(viewModel = viewModel)
        }
    }
}

@Composable
private fun BarakiMainScaffold(
    viewModel: BarakiViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var publishInitialMode by remember { mutableIntStateOf(0) }
    var editingListing by remember { mutableStateOf<Listing?>(null) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }

    val approvedListingsState by viewModel.approvedListings.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListings.collectAsStateWithLifecycle()
    val approvedShopsState by viewModel.approvedShops.collectAsStateWithLifecycle()
    val myShopsState by viewModel.myShops.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favorites.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val activeShopReviews by viewModel.activeShopReviews.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val adminListings by viewModel.adminListings.collectAsStateWithLifecycle()
    val adminShops by viewModel.adminShops.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val favoriteIds = remember(favoritesState) {
        (favoritesState as? UiState.Success)?.data?.map { it.listingId }?.toSet().orEmpty()
    }
    val allApprovedListings = remember(approvedListingsState) {
        (approvedListingsState as? UiState.Success)?.data.orEmpty()
    }
    val allApprovedShops = remember(approvedShopsState) {
        (approvedShopsState as? UiState.Success)?.data.orEmpty()
    }
    val myShopsList = remember(myShopsState) {
        (myShopsState as? UiState.Success)?.data.orEmpty()
    }
    val filteredListings = remember(allApprovedListings, filterState) {
        viewModel.filterListings(allApprovedListings, filterState)
    }

    val openListingDetail: (Listing) -> Unit = { item ->
        viewModel.recordListingView(item)
        overlay = OverlayRoute.ListingDetail(item)
    }
    val openShopDetail: (Shop) -> Unit = { shop ->
        viewModel.selectShopForReviews(shop.id)
        overlay = OverlayRoute.ShopDetail(shop)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail && overlay is OverlayRoute.None) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.index != 2) editingListing = null
                                    selectedTab = tab.index
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && overlay is OverlayRoute.None) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.index != 2) editingListing = null
                                    selectedTab = tab.index
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.testTag}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (val currentOverlay = overlay) {
                        is OverlayRoute.ListingDetail -> {
                            val latest = allApprovedListings.firstOrNull { it.id == currentOverlay.listing.id }
                                ?: currentOverlay.listing
                            val similar = allApprovedListings.filter {
                                it.id != latest.id && (it.category == latest.category || it.type == latest.type)
                            }.take(6)
                            ListingDetailScreen(
                                listing = latest,
                                similarListings = similar,
                                isFavorite = latest.id in favoriteIds,
                                favoriteIds = favoriteIds,
                                isOwner = latest.userId == viewModel.currentUserId,
                                isAdmin = isAdmin,
                                onBack = { overlay = OverlayRoute.None },
                                onToggleFavorite = { viewModel.toggleFavorite(latest, latest.id in favoriteIds) },
                                onEditClick = {
                                    editingListing = latest
                                    overlay = OverlayRoute.None
                                    selectedTab = 2
                                },
                                onDeleteClick = {
                                    viewModel.deleteListing(latest.id)
                                    overlay = OverlayRoute.None
                                },
                                onListingClick = openListingDetail,
                                onToggleSimilarFavorite = { item, fav -> viewModel.toggleFavorite(item, fav) },
                                onOpenLinkedShop = { shopId ->
                                    val found = (allApprovedShops + myShopsList).firstOrNull { it.id == shopId }
                                    if (found != null) openShopDetail(found)
                                },
                                onSubmitReport = { reason, details, onDone ->
                                    viewModel.submitReport("listing", latest.id, latest.title, reason, details, onDone)
                                },
                            )
                        }

                        is OverlayRoute.ShopDetail -> {
                            val latestShop = allApprovedShops.firstOrNull { it.id == currentOverlay.shop.id }
                                ?: myShopsList.firstOrNull { it.id == currentOverlay.shop.id }
                                ?: currentOverlay.shop
                            val shopListings = allApprovedListings.filter { it.shopId == latestShop.id }
                            ShopDetailScreen(
                                shop = latestShop,
                                reviewsState = activeShopReviews,
                                shopListings = shopListings,
                                favoriteIds = favoriteIds,
                                isOwnerOrAdmin = latestShop.userId == viewModel.currentUserId || isAdmin,
                                onBack = {
                                    viewModel.selectShopForReviews(null)
                                    overlay = OverlayRoute.None
                                },
                                onListingClick = openListingDetail,
                                onToggleFavorite = { item, fav -> viewModel.toggleFavorite(item, fav) },
                                onSubmitReview = { rating, comment, onDone ->
                                    viewModel.submitShopReview(latestShop.id, rating, comment, onDone)
                                },
                                onSubmitReport = { reason, details, onDone ->
                                    viewModel.submitReport("shop", latestShop.id, latestShop.name, reason, details, onDone)
                                },
                                onDeleteShop = {
                                    viewModel.deleteShop(latestShop.id)
                                    overlay = OverlayRoute.None
                                },
                            )
                        }

                        is OverlayRoute.AdminDashboard -> {
                            AdminDashboardScreen(
                                listingsState = adminListings,
                                shopsState = adminShops,
                                reportsState = adminReports,
                                usersState = adminUsers,
                                customCategories = customCategories,
                                onBack = { overlay = OverlayRoute.None },
                                onSetListingStatus = { id, status -> viewModel.adminSetListingStatus(id, status) },
                                onToggleListingFeatured = { id, f -> viewModel.adminToggleListingFeatured(id, f) },
                                onDeleteListing = { id -> viewModel.deleteListing(id) },
                                onModerateShop = { id, s, f, v -> viewModel.adminModerateShop(id, s, f, v) },
                                onDeleteShop = { id -> viewModel.deleteShop(id) },
                                onResolveReport = { id, s -> viewModel.adminResolveReport(id, s) },
                                onToggleUserSuspended = { uid, sus -> viewModel.adminToggleUserSuspended(uid, sus) },
                                onAddCategory = { name, sec -> viewModel.adminAddCategory(name, sec) },
                                onDeleteCategory = { id -> viewModel.adminDeleteCategory(id) },
                            )
                        }

                        is OverlayRoute.None -> {
                            when (selectedTab) {
                                0 -> HomeScreen(
                                    listingsState = approvedListingsState,
                                    shopsState = approvedShopsState,
                                    favoriteIds = favoriteIds,
                                    customCategories = customCategories,
                                    isAdmin = isAdmin,
                                    onSearchClick = { selectedTab = 1 },
                                    onCategoryClick = { catName, section ->
                                        viewModel.updateFilter {
                                            it.copy(
                                                category = catName,
                                                type = section.takeIf { s -> s != "all" && s != "shops" },
                                            )
                                        }
                                        selectedTab = 1
                                    },
                                    onPublishAdClick = {
                                        editingListing = null
                                        publishInitialMode = 0
                                        selectedTab = 2
                                    },
                                    onAddShopClick = {
                                        editingListing = null
                                        publishInitialMode = 1
                                        selectedTab = 2
                                    },
                                    onOpenExploreSection = { section ->
                                        viewModel.updateFilter { it.copy(type = section, category = null) }
                                        selectedTab = 1
                                    },
                                    onOpenShopsTab = { selectedTab = 3 },
                                    onListingClick = openListingDetail,
                                    onShopClick = openShopDetail,
                                    onToggleFavorite = { item, fav -> viewModel.toggleFavorite(item, fav) },
                                    onOpenAdmin = { overlay = OverlayRoute.AdminDashboard },
                                )

                                1 -> ExploreScreen(
                                    listingsState = approvedListingsState,
                                    filteredListings = filteredListings,
                                    filterState = filterState,
                                    favoriteIds = favoriteIds,
                                    customCategories = customCategories,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onResetFilters = viewModel::resetFilters,
                                    onListingClick = openListingDetail,
                                    onToggleFavorite = { item, fav -> viewModel.toggleFavorite(item, fav) },
                                    onPublishClick = {
                                        editingListing = null
                                        publishInitialMode = 0
                                        selectedTab = 2
                                    },
                                )

                                2 -> PublishScreen(
                                    initialMode = publishInitialMode,
                                    editingListing = editingListing,
                                    userProfile = userProfile,
                                    myShops = myShopsList,
                                    customCategories = customCategories,
                                    onSubmitListing = { title, desc, type, cat, cond, price, onCall, area, phone, wa, method, photos, sId, sName, onDone ->
                                        viewModel.createListing(
                                            title, desc, type, cat, cond, price, onCall, area, phone, wa, method, photos, sId, sName,
                                        ) { ok ->
                                            onDone(ok)
                                            if (ok) selectedTab = 4
                                        }
                                    },
                                    onUpdateListing = { id, title, desc, cat, cond, price, onCall, area, phone, wa, method, photos, onDone ->
                                        viewModel.updateListing(
                                            id, title, desc, cat, cond, price, onCall, area, phone, wa, method, photos,
                                        ) { ok ->
                                            onDone(ok)
                                            if (ok) {
                                                editingListing = null
                                                selectedTab = 4
                                            }
                                        }
                                    },
                                    onSubmitShop = { name, act, desc, addr, area, phone, wa, hrs, off, hint, photos, prods, onDone ->
                                        viewModel.createShop(
                                            name, act, desc, addr, area, phone, wa, hrs, off, hint, photos, prods,
                                        ) { ok ->
                                            onDone(ok)
                                            if (ok) selectedTab = 4
                                        }
                                    },
                                    onCancelEdit = {
                                        editingListing = null
                                        selectedTab = 4
                                    },
                                )

                                3 -> ShopsDirectoryScreen(
                                    shopsState = approvedShopsState,
                                    onShopClick = openShopDetail,
                                    onAddShopClick = {
                                        editingListing = null
                                        publishInitialMode = 1
                                        selectedTab = 2
                                    },
                                )

                                4 -> AccountScreen(
                                    displayName = viewModel.currentUserDisplayName,
                                    email = viewModel.currentUserEmail,
                                    userProfile = userProfile,
                                    isAdmin = isAdmin,
                                    myListingsState = myListingsState,
                                    myShopsState = myShopsState,
                                    favoritesState = favoritesState,
                                    onSaveProfile = viewModel::updateProfile,
                                    onEditListing = { item ->
                                        editingListing = item
                                        selectedTab = 2
                                    },
                                    onDeleteListing = viewModel::deleteListing,
                                    onOpenListing = openListingDetail,
                                    onOpenFavoriteById = { id ->
                                        val found = allApprovedListings.firstOrNull { it.id == id }
                                        if (found != null) openListingDetail(found)
                                        else viewModel.showMessage("هذا الإعلان لم يعد متوفراً حالياً.")
                                    },
                                    onOpenShop = openShopDetail,
                                    onPublishAdClick = {
                                        editingListing = null
                                        publishInitialMode = 0
                                        selectedTab = 2
                                    },
                                    onAddShopClick = {
                                        editingListing = null
                                        publishInitialMode = 1
                                        selectedTab = 2
                                    },
                                    onOpenAdmin = { overlay = OverlayRoute.AdminDashboard },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
