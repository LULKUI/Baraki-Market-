package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ListingType(val raw: String, val labelAr: String, val labelFr: String) {
    CLASSIFIED("classified", "إعلانات مبوبة", "Annonces"),
    SERVICE("service", "خدمات", "Services"),
    OFFER("offer", "عروض وتخفيضات", "Promos"),
    WANTED("wanted", "مطلوب", "Recherché");

    companion object {
        fun fromRaw(raw: String): ListingType =
            entries.firstOrNull { it.raw == raw } ?: CLASSIFIED
    }
}

enum class ListingCondition(val raw: String, val labelAr: String) {
    NEW("new", "جديد"),
    USED("used", "مستعمل"),
    SERVICE("service", "خدمة"),
    WANTED("wanted", "طلب");

    companion object {
        fun fromRaw(raw: String): ListingCondition =
            entries.firstOrNull { it.raw == raw } ?: USED
    }
}

enum class ContactMethod(val raw: String, val labelAr: String) {
    CALL("call", "اتصال هاتفي"),
    WHATSAPP("whatsapp", "واتساب"),
    BOTH("both", "اتصال وواتساب");

    companion object {
        fun fromRaw(raw: String): ContactMethod =
            entries.firstOrNull { it.raw == raw } ?: BOTH
    }
}

enum class ModerationStatus(val raw: String, val labelAr: String) {
    PENDING("pending", "قيد المراجعة"),
    APPROVED("approved", "منشور"),
    REJECTED("rejected", "مرفوض");

    companion object {
        fun fromRaw(raw: String): ModerationStatus =
            entries.firstOrNull { it.raw == raw } ?: PENDING
    }
}

enum class SortOption(val labelAr: String) {
    NEWEST("الأحدث"),
    MOST_VIEWED("الأكثر مشاهدة"),
    PRICE_LOW("الأقل سعرًا"),
    PRICE_HIGH("الأعلى سعرًا"),
}

data class FilterState(
    val query: String = "",
    val type: String? = null, // null = all
    val category: String? = null,
    val neighborhood: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val sort: SortOption = SortOption.NEWEST,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            type,
            category,
            neighborhood,
            minPrice,
            maxPrice,
        ).size + if (sort != SortOption.NEWEST) 1 else 0
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val neighborhood: String = "",
    val role: String = "user",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val priceDzd: Long = 0L,
    val contactOnCall: Boolean = false,
    val neighborhood: String = "",
    val photo: String = "",
    val type: String = "classified",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameFr: String = "",
    val iconKey: String = "category",
    val section: String = "all",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val activityType: String = "",
    val description: String = "",
    val address: String = "",
    val neighborhood: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val hours: String = "",
    val daysOff: String = "",
    val locationHint: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photos: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    val featured: Boolean = false,
    val verified: Boolean = false,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShopReview(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val status: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publisherName: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val title: String = "",
    val description: String = "",
    val type: String = "classified",
    val category: String = "",
    val condition: String = "used",
    val priceDzd: Long = 0L,
    val contactOnCall: Boolean = false,
    val neighborhood: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val contactMethod: String = "both",
    val photos: List<String> = emptyList(),
    val viewsCount: Long = 0L,
    val featured: Boolean = false,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "listing",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
