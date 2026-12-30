package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BarakiRepository
import com.example.data.CategoryItem
import com.example.data.FavoriteItem
import com.example.data.FilterState
import com.example.data.Listing
import com.example.data.ReportItem
import com.example.data.Shop
import com.example.data.ShopReview
import com.example.data.SortOption
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.userFriendlyFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BarakiViewModel(
    private val repository: BarakiRepository,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _selectedShopIdForReviews = MutableStateFlow<String?>(null)

    private val _viewedListingIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(userFriendlyFirestoreError(firestoreError ?: error)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val approvedListings: StateFlow<UiState<List<Listing>>> =
        repository.observeApprovedListings(currentUserId).toUiStateFlow()

    val myListings: StateFlow<UiState<List<Listing>>> =
        repository.observeMyListings(currentUserId).toUiStateFlow()

    val approvedShops: StateFlow<UiState<List<Shop>>> =
        repository.observeApprovedShops(currentUserId).toUiStateFlow()

    val myShops: StateFlow<UiState<List<Shop>>> =
        repository.observeMyShops(currentUserId).toUiStateFlow()

    val favorites: StateFlow<UiState<List<FavoriteItem>>> =
        repository.observeFavorites(currentUserId).toUiStateFlow()

    val customCategories: StateFlow<List<CategoryItem>> =
        repository.observeActiveCategories(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeShopReviews: StateFlow<UiState<List<ShopReview>>> =
        _selectedShopIdForReviews
            .flatMapLatest { shopId ->
                if (shopId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeShopReviews(currentUserId, shopId)
            }
            .toUiStateFlow()

    // Admin-only streams gated strictly by _isAdmin
    val adminListings: StateFlow<UiState<List<Listing>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllListingsForAdmin(currentUserId)
        }.toUiStateFlow()

    val adminShops: StateFlow<UiState<List<Shop>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllShopsForAdmin(currentUserId)
        }.toUiStateFlow()

    val adminReports: StateFlow<UiState<List<ReportItem>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllReportsForAdmin(currentUserId)
        }.toUiStateFlow()

    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllUsersForAdmin(currentUserId)
        }.toUiStateFlow()

    fun updateFilter(transform: (FilterState) -> FilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun resetFilters() {
        _filterState.value = FilterState()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun selectShopForReviews(shopId: String?) {
        _selectedShopIdForReviews.value = shopId
    }

    fun recordListingView(listing: Listing) {
        if (listing.id.isBlank() || listing.status != "approved") return
        if (listing.userId == currentUserId) return
        if (!_viewedListingIds.add(listing.id)) return
        viewModelScope.launch {
            repository.incrementListingView(listing.id)
        }
    }

    fun filterListings(items: List<Listing>, filter: FilterState): List<Listing> {
        val q = filter.query.trim().lowercase()
        val filtered = items.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.neighborhood.lowercase().contains(q) ||
                item.shopName.lowercase().contains(q) ||
                item.publisherName.lowercase().contains(q)
            val matchesType = filter.type == null || item.type == filter.type
            val matchesCategory = filter.category == null || item.category == filter.category
            val matchesNeighborhood = filter.neighborhood == null || item.neighborhood == filter.neighborhood
            val matchesMin = filter.minPrice == null || (!item.contactOnCall && item.priceDzd >= filter.minPrice)
            val matchesMax = filter.maxPrice == null || (!item.contactOnCall && item.priceDzd <= filter.maxPrice)
            matchesQuery && matchesType && matchesCategory && matchesNeighborhood && matchesMin && matchesMax
        }
        return when (filter.sort) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.MOST_VIEWED -> filtered.sortedByDescending { it.viewsCount }
            SortOption.PRICE_LOW -> filtered.sortedBy { if (it.contactOnCall || it.priceDzd == 0L) Long.MAX_VALUE else it.priceDzd }
            SortOption.PRICE_HIGH -> filtered.sortedByDescending { if (it.contactOnCall) -1L else it.priceDzd }
        }
    }

    // --- Actions ---
    fun toggleFavorite(listing: Listing, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(listing, currentlyFavorite)
            result.onSuccess { added ->
                _snackbarMessage.value = if (added) "تمت إضافة الإعلان إلى المفضلة" else "تمت إزالة الإعلان من المفضلة"
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
            }
        }
    }

    fun updateProfile(
        displayName: String,
        phone: String,
        whatsapp: String,
        neighborhood: String,
        onDone: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.updateContactProfile(displayName, phone, whatsapp, neighborhood)
            result.onSuccess {
                _snackbarMessage.value = "تم حفظ معلومات التواصل بنجاح"
                onDone(true)
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
                onDone(false)
            }
        }
    }

    fun createListing(
        title: String,
        description: String,
        type: String,
        category: String,
        condition: String,
        priceDzd: Long,
        contactOnCall: Boolean,
        neighborhood: String,
        phone: String,
        whatsapp: String,
        contactMethod: String,
        photos: List<String>,
        shopId: String = "",
        shopName: String = "",
        onDone: (Boolean) -> Unit,
    ) {
        val publisher = userProfile.value?.displayName?.ifBlank { null } ?: currentUserDisplayName
        val autoApprove = _isAdmin.value
        viewModelScope.launch {
            val result = repository.createListing(
                title = title,
                description = description,
                type = type,
                category = category,
                condition = condition,
                priceDzd = priceDzd,
                contactOnCall = contactOnCall,
                neighborhood = neighborhood,
                phone = phone,
                whatsapp = whatsapp,
                contactMethod = contactMethod,
                photos = photos,
                publisherName = publisher,
                shopId = shopId,
                shopName = shopName,
                publishAsAdminApproved = autoApprove,
            )
            result.onSuccess {
                _snackbarMessage.value = if (autoApprove) {
                    "تم نشر الإعلان مباشرة في براقي ماركت!"
                } else {
                    "تم إرسال إعلانك بنجاح وهو الآن قيد المراجعة قبل النشر."
                }
                onDone(true)
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
                onDone(false)
            }
        }
    }

    fun updateListing(
        listingId: String,
        title: String,
        description: String,
        category: String,
        condition: String,
        priceDzd: Long,
        contactOnCall: Boolean,
        neighborhood: String,
        phone: String,
        whatsapp: String,
        contactMethod: String,
        photos: List<String>,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.updateListing(
                listingId = listingId,
                title = title,
                description = description,
                category = category,
                condition = condition,
                priceDzd = priceDzd,
                contactOnCall = contactOnCall,
                neighborhood = neighborhood,
                phone = phone,
                whatsapp = whatsapp,
                contactMethod = contactMethod,
                photos = photos,
            )
            result.onSuccess {
                _snackbarMessage.value = "تم تحديث الإعلان بنجاح"
                onDone(true)
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
                onDone(false)
            }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            val result = repository.deleteListing(listingId)
            result.onSuccess {
                _snackbarMessage.value = "تم حذف الإعلان"
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
            }
        }
    }

    fun createShop(
        name: String,
        activityType: String,
        description: String,
        address: String,
        neighborhood: String,
        phone: String,
        whatsapp: String,
        hours: String,
        daysOff: String,
        locationHint: String,
        photos: List<String>,
        products: List<String>,
        onDone: (Boolean) -> Unit,
    ) {
        val ownerName = userProfile.value?.displayName?.ifBlank { null } ?: currentUserDisplayName
        val autoApprove = _isAdmin.value
        viewModelScope.launch {
            val result = repository.createShop(
                ownerName = ownerName,
                name = name,
                activityType = activityType,
                description = description,
                address = address,
                neighborhood = neighborhood,
                phone = phone,
                whatsapp = whatsapp,
                hours = hours,
                daysOff = daysOff,
                locationHint = locationHint,
                photos = photos,
                products = products,
                publishAsAdminApproved = autoApprove,
            )
            result.onSuccess {
                _snackbarMessage.value = if (autoApprove) {
                    "تمت إضافة محلك ونشره مباشرة!"
                } else {
                    "تم إرسال ملف محلك بنجاح وهو الآن قيد المراجعة."
                }
                onDone(true)
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
                onDone(false)
            }
        }
    }

    fun deleteShop(shopId: String) {
        viewModelScope.launch {
            val result = repository.deleteShop(shopId)
            result.onSuccess {
                _snackbarMessage.value = "تم حذف المحل"
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
            }
        }
    }

    fun submitShopReview(shopId: String, rating: Long, comment: String, onDone: () -> Unit = {}) {
        val author = userProfile.value?.displayName?.ifBlank { null } ?: currentUserDisplayName
        viewModelScope.launch {
            val result = repository.addShopReview(shopId, author, rating, comment)
            result.onSuccess {
                _snackbarMessage.value = "شكراً لك! تم إضافة تقييمك بنجاح."
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
            }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String,
        onDone: () -> Unit = {},
    ) {
        val reporter = userProfile.value?.displayName?.ifBlank { null } ?: currentUserDisplayName
        viewModelScope.launch {
            val result = repository.submitReport(reporter, targetType, targetId, targetTitle, reason, details)
            result.onSuccess {
                _snackbarMessage.value = "تم استلام بلاغك وسيتولى الفريق مراجعته."
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = userFriendlyFirestoreError(err)
            }
        }
    }

    // --- Admin Controls ---
    fun adminSetListingStatus(id: String, status: String) {
        viewModelScope.launch {
            repository.adminSetListingStatus(id, status)
                .onSuccess {
                    _snackbarMessage.value = when (status) {
                        "approved" -> "تمت الموافقة على الإعلان ونشره"
                        "rejected" -> "تم رفض الإعلان"
                        else -> "تم تحديث حالة الإعلان"
                    }
                }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminToggleListingFeatured(id: String, featured: Boolean) {
        viewModelScope.launch {
            repository.adminToggleListingFeatured(id, featured)
                .onSuccess {
                    _snackbarMessage.value = if (featured) "تم تثبيت الإعلان كمميز" else "تم إلغاء تمييز الإعلان"
                }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminModerateShop(id: String, status: String? = null, featured: Boolean? = null, verified: Boolean? = null) {
        viewModelScope.launch {
            repository.adminSetShopModeration(id, status, featured, verified)
                .onSuccess { _snackbarMessage.value = "تم تحديث حالة المحل" }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminResolveReport(id: String, status: String) {
        viewModelScope.launch {
            repository.adminResolveReport(id, status)
                .onSuccess { _snackbarMessage.value = "تم تحديث حالة البلاغ" }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminToggleUserSuspended(userId: String, suspended: Boolean) {
        viewModelScope.launch {
            repository.adminToggleUserSuspended(userId, suspended)
                .onSuccess {
                    _snackbarMessage.value = if (suspended) "تم إيقاف الحساب" else "تم إعادة تفعيل الحساب"
                }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminAddCategory(nameAr: String, section: String, iconKey: String = "category") {
        if (nameAr.isBlank()) return
        viewModelScope.launch {
            repository.adminAddCategory(nameAr, section, iconKey)
                .onSuccess { _snackbarMessage.value = "تمت إضافة التصنيف الجديد" }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }

    fun adminDeleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.adminDeleteCategory(categoryId)
                .onSuccess { _snackbarMessage.value = "تم حذف التصنيف" }
                .onFailure { _snackbarMessage.value = userFriendlyFirestoreError(it) }
        }
    }
}
