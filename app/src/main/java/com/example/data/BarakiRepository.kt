package com.example.data

import com.google.firebase.auth.FirebaseAuth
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

class BarakiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- Admin Check ---
    suspend fun checkIsAdmin(userId: String): Boolean {
        val current = auth.currentUser
        if (current?.email.equals(BarakiConstants.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) &&
            current?.isEmailVerified == true
        ) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(80)?.ifBlank { null } ?: "مستخدم براقي"),
                    "email" to (user.email?.take(120) ?: ""),
                    "phone" to "",
                    "whatsapp" to "",
                    "neighborhood" to BarakiConstants.NEIGHBORHOODS.first(),
                    "role" to "user",
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateContactProfile(
        displayName: String,
        phone: String,
        whatsapp: String,
        neighborhood: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid"
        return try {
            val email = auth.currentUser?.email?.take(120) ?: ""
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(80).ifBlank { "مستخدم براقي" },
                    "email" to email,
                    "phone" to phone.trim().take(25),
                    "whatsapp" to whatsapp.trim().take(25),
                    "neighborhood" to neighborhood.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Public Streams (Strictly Rule-Aligned Queries!) ---
    fun observeApprovedListings(uid: String): Flow<List<Listing>> = flow {
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "approved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMyListings(uid: String): Flow<List<Listing>> = flow {
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeApprovedShops(uid: String): Flow<List<Shop>> = flow {
        val path = "shops"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "approved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Shop> { it.featured }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMyShops(uid: String): Flow<List<Shop>> = flow {
        val path = "shops"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeFavorites(uid: String): Flow<List<FavoriteItem>> = flow {
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeActiveCategories(uid: String): Flow<List<CategoryItem>> = flow {
        val path = "categories"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeShopReviews(uid: String, shopId: String): Flow<List<ShopReview>> = flow {
        val path = "shops/$shopId/reviews"
        emitAll(
            db.collection("shops").document(shopId).collection("reviews")
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // --- Admin Streams ---
    fun observeAllListingsForAdmin(uid: String): Flow<List<Listing>> = flow {
        val path = "listings"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<Listing> {
                                when (it.status) {
                                    "pending" -> 0
                                    "approved" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAllShopsForAdmin(uid: String): Flow<List<Shop>> = flow {
        val path = "shops"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<Shop> {
                                when (it.status) {
                                    "pending" -> 0
                                    "approved" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAllReportsForAdmin(uid: String): Flow<List<ReportItem>> = flow {
        val path = "reports"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<ReportItem> {
                                if (it.status == "open") 0 else 1
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAllUsersForAdmin(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // --- Listings Mutations ---
    suspend fun createListing(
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
        publisherName: String,
        shopId: String = "",
        shopName: String = "",
        publishAsAdminApproved: Boolean = false,
        featuredByAdmin: Boolean = false,
    ): Result<String> {
        var path = "listings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanPhone = phone.trim()
            require(cleanTitle.length in 3..120) { "عنوان الإعلان يجب أن يكون بين 3 و120 حرفاً." }
            require(cleanDesc.length in 5..1500) { "الوصف يجب أن يكون بين 5 و1500 حرف." }
            require(cleanPhone.length in 6..25) { "يرجى إدخال رقم هاتف صحيح." }

            val docRef = db.collection("listings").document()
            path = docRef.path
            val safePhotos = photos.take(4).ifEmpty { listOf(BarakiConstants.defaultPresetForType(type)) }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "publisherName" to publisherName.trim().take(80).ifBlank { "مستخدم براقي" },
                "title" to cleanTitle,
                "description" to cleanDesc,
                "type" to type,
                "category" to category.trim().take(60).ifBlank { "عام" },
                "condition" to condition,
                "priceDzd" to if (contactOnCall) 0L else priceDzd.coerceIn(0L, 999_999_999L),
                "contactOnCall" to contactOnCall,
                "neighborhood" to neighborhood.trim().take(60),
                "phone" to cleanPhone,
                "contactMethod" to contactMethod,
                "photos" to safePhotos,
                "viewsCount" to 0L,
                "featured" to featuredByAdmin,
                "status" to if (publishAsAdminApproved) "approved" else "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanWhatsapp = whatsapp.trim().take(25)
            if (cleanWhatsapp.isNotBlank()) payload["whatsapp"] = cleanWhatsapp
            if (shopId.isNotBlank()) payload["shopId"] = shopId.take(128)
            if (shopName.isNotBlank()) payload["shopName"] = shopName.take(80)

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateListing(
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
        resetToPending: Boolean = false,
    ): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "معرف الإعلان غير صالح." }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanPhone = phone.trim()
            require(cleanTitle.length in 3..120) { "عنوان الإعلان يجب أن يكون بين 3 و120 حرفاً." }
            require(cleanDesc.length in 5..1500) { "الوصف يجب أن يكون بين 5 و1500 حرف." }
            require(cleanPhone.length in 6..25) { "يرجى إدخال رقم هاتف صحيح." }

            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.trim().take(60),
                "condition" to condition,
                "priceDzd" to if (contactOnCall) 0L else priceDzd.coerceIn(0L, 999_999_999L),
                "contactOnCall" to contactOnCall,
                "neighborhood" to neighborhood.trim().take(60),
                "phone" to cleanPhone,
                "contactMethod" to contactMethod,
                "photos" to photos.take(4),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (whatsapp.isNotBlank()) updates["whatsapp"] = whatsapp.trim().take(25)
            if (resetToPending) updates["status"] = "pending"

            db.collection("listings").document(listingId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementListingView(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId)
                .update("viewsCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Shops Mutations ---
    suspend fun createShop(
        ownerName: String,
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
        publishAsAdminApproved: Boolean = false,
        featuredByAdmin: Boolean = false,
        verifiedByAdmin: Boolean = false,
    ): Result<String> {
        var path = "shops"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanPhone = phone.trim()
            require(cleanName.length in 2..80) { "اسم المحل يجب أن يكون بين حرفين و80 حرفاً." }
            require(cleanDesc.length in 5..1000) { "وصف المحل يجب أن يكون بين 5 و1000 حرف." }
            require(cleanPhone.length in 6..25) { "يرجى إدخال رقم هاتف صحيح." }

            val docRef = db.collection("shops").document()
            path = docRef.path
            val safePhotos = photos.take(4).ifEmpty { listOf(BarakiConstants.defaultPresetForType("shop")) }
            val safeProducts = products.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(20)

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "ownerName" to ownerName.trim().take(80).ifBlank { "صاحب محل" },
                "name" to cleanName,
                "activityType" to activityType.trim().take(60),
                "description" to cleanDesc,
                "address" to address.trim().take(160).ifBlank { neighborhood },
                "neighborhood" to neighborhood.trim().take(60),
                "phone" to cleanPhone,
                "hours" to hours.trim().take(120).ifBlank { "السبت – الخميس: 08:30 – 20:00" },
                "photos" to safePhotos,
                "products" to safeProducts,
                "featured" to featuredByAdmin,
                "verified" to verifiedByAdmin,
                "status" to if (publishAsAdminApproved) "approved" else "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (whatsapp.isNotBlank()) payload["whatsapp"] = whatsapp.trim().take(25)
            if (daysOff.isNotBlank()) payload["daysOff"] = daysOff.trim().take(80)
            if (locationHint.isNotBlank()) payload["locationHint"] = locationHint.trim().take(120)

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShop(shopId: String): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addShopReview(
        shopId: String,
        authorName: String,
        rating: Long,
        comment: String,
    ): Result<Unit> {
        var path = "shops/$shopId/reviews"
        return try {
            val uid = requireUserId()
            val ref = db.collection("shops").document(shopId).collection("reviews").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "shopId" to shopId,
                "userId" to uid,
                "authorName" to authorName.trim().take(80).ifBlank { "زائر من براقي" },
                "rating" to rating.coerceIn(1L, 5L),
                "status" to "published",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val cleanComment = comment.trim().take(500)
            if (cleanComment.isNotBlank()) payload["comment"] = cleanComment
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Favorites ---
    suspend fun toggleFavorite(listing: Listing, currentlyFavorite: Boolean): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid/favorites/${listing.id}"
        return try {
            val ref = db.collection("users").document(uid).collection("favorites").document(listing.id)
            if (currentlyFavorite) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mutableMapOf<String, Any>(
                    "listingId" to listing.id,
                    "title" to listing.title.take(120),
                    "priceDzd" to listing.priceDzd.coerceAtLeast(0L),
                    "contactOnCall" to listing.contactOnCall,
                    "neighborhood" to listing.neighborhood.take(60),
                    "type" to listing.type,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                val firstPhoto = listing.photos.firstOrNull().orEmpty()
                if (firstPhoto.isNotBlank()) payload["photo"] = firstPhoto.take(140_000)
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Reports ---
    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String,
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "reporterId" to uid,
                "reporterName" to reporterName.trim().take(80).ifBlank { "مستخدم" },
                "targetType" to targetType,
                "targetId" to targetId.take(128),
                "targetTitle" to targetTitle.trim().take(120),
                "reason" to reason.trim().take(80),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanDetails = details.trim().take(500)
            if (cleanDetails.isNotBlank()) payload["details"] = cleanDetails
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---
    suspend fun adminSetListingStatus(listingId: String, status: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleListingFeatured(listingId: String, featured: Boolean): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf("featured" to featured, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetShopModeration(
        shopId: String,
        status: String? = null,
        featured: Boolean? = null,
        verified: Boolean? = null,
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (status != null) updates["status"] = status
            if (featured != null) updates["featured"] = featured
            if (verified != null) updates["verified"] = verified
            db.collection("shops").document(shopId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserSuspended(userId: String, suspended: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAddCategory(nameAr: String, section: String, iconKey: String): Result<Unit> {
        var path = "categories"
        return try {
            requireUserId()
            val ref = db.collection("categories").document()
            path = ref.path
            ref.set(
                mapOf(
                    "nameAr" to nameAr.trim().take(50),
                    "nameFr" to "",
                    "iconKey" to iconKey.take(40),
                    "section" to section,
                    "sortOrder" to 100L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
