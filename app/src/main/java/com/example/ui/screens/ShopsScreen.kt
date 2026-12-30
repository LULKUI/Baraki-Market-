package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarakiConstants
import com.example.data.Listing
import com.example.data.Shop
import com.example.data.ShopReview
import com.example.data.UiState
import com.example.ui.components.BarakiPhoto
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ListingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShopCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SaffronSecondary
import com.example.ui.theme.WhatsAppGreen

@Composable
fun ShopsDirectoryScreen(
    shopsState: UiState<List<Shop>>,
    onShopClick: (Shop) -> Unit,
    onAddShopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var search by remember { mutableStateOf("") }
    var selectedNeighborhood by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.section_shops),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "دليل محلات ومتاجر مدينة براقي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onAddShopClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("shops_add_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.cta_add_shop))
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث عن محل أو نوع النشاط…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = selectedNeighborhood == null,
                    onClick = { selectedNeighborhood = null },
                    label = { Text("كل الأحياء") },
                )
            }
            items(BarakiConstants.NEIGHBORHOODS) { area ->
                FilterChip(
                    selected = selectedNeighborhood == area,
                    onClick = { selectedNeighborhood = if (selectedNeighborhood == area) null else area },
                    label = { Text(area) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (shopsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.padding(16.dp)) {
                    EmptySectionCard(
                        icon = Icons.Rounded.Storefront,
                        title = "تعذر تحميل المحلات",
                        body = shopsState.message,
                    )
                }
            }
            is UiState.Success -> {
                val q = search.trim().lowercase()
                val filtered = shopsState.data.filter { shop ->
                    val matchesQ = q.isEmpty() ||
                        shop.name.lowercase().contains(q) ||
                        shop.activityType.lowercase().contains(q) ||
                        shop.description.lowercase().contains(q) ||
                        shop.neighborhood.lowercase().contains(q)
                    val matchesArea = selectedNeighborhood == null || shop.neighborhood == selectedNeighborhood
                    matchesQ && matchesArea
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptySectionCard(
                            icon = Icons.Rounded.Storefront,
                            title = stringResource(R.string.empty_shops_title),
                            body = stringResource(R.string.empty_shops_body),
                            ctaLabel = stringResource(R.string.cta_add_shop),
                            onCta = onAddShopClick,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(filtered, key = { it.id }) { shop ->
                            ShopCard(shop = shop, onClick = { onShopClick(shop) })
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopDetailScreen(
    shop: Shop,
    reviewsState: UiState<List<ShopReview>>,
    shopListings: List<Listing>,
    favoriteIds: Set<String>,
    isOwnerOrAdmin: Boolean,
    onBack: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onToggleFavorite: (Listing, Boolean) -> Unit,
    onSubmitReview: (rating: Long, comment: String, onDone: () -> Unit) -> Unit,
    onSubmitReport: (reason: String, details: String, onDone: () -> Unit) -> Unit,
    onDeleteShop: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val photos = shop.photos.ifEmpty { listOf("preset:shop_showcase") }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else 0.0

    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        // Gallery Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    BarakiPhoto(
                        photoKey = photos[page],
                        contentDescription = shop.name,
                        fallbackPreset = "preset:shop_showcase",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    IconButton(onClick = { showReportDialog = true }) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.48f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "إبلاغ عن المحل",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    if (isOwnerOrAdmin) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "حذف المحل",
                                    tint = Color(0xFFFFB4AB),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
                if (photos.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(photos.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 10.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == index) Color.White
                                        else Color.White.copy(alpha = 0.5f)
                                    ),
                            )
                        }
                    }
                }
            }
        }

        // Details
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp),
                        ) {
                            Text(
                                text = shop.activityType,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (isOwnerOrAdmin || shop.status != "approved") {
                            StatusBadge(statusRaw = shop.status)
                        }
                    }
                    if (reviews.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = SaffronSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${"%.1f".format(avgRating)} (${reviews.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (shop.verified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "محل موثق",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Direct Contact Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { BarakiConstants.dialPhone(context, shop.phone) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.cta_call))
                    }
                    Button(
                        onClick = {
                            val wa = shop.whatsapp.ifBlank { shop.phone }
                            BarakiConstants.openWhatsApp(context, wa, "السلام عليكم، وجدت محلكم «${shop.name}» على تطبيق براقي ماركت.")
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.cta_whatsapp))
                    }
                }

                // Info Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InfoRow(Icons.Rounded.LocationOn, "${shop.neighborhood} – ${shop.address}")
                        InfoRow(Icons.Rounded.Schedule, "أوقات العمل: ${shop.hours}")
                        if (shop.daysOff.isNotBlank()) {
                            InfoRow(Icons.Rounded.EventBusy, "أيام العطلة: ${shop.daysOff}")
                        }
                        if (shop.locationHint.isNotBlank()) {
                            InfoRow(Icons.Rounded.Map, shop.locationHint)
                        }
                        OutlinedButton(
                            onClick = {
                                BarakiConstants.openMapLocation(
                                    context,
                                    "${shop.name} ${shop.address} ${shop.neighborhood}",
                                    shop.latitude,
                                    shop.longitude,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.cta_open_map))
                        }
                    }
                }

                // Description
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "عن المحل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = shop.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Products & Services list
                if (shop.products.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "المنتجات والخدمات المتوفرة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            shop.products.forEach { prod ->
                                AssistChip(onClick = {}, label = { Text(prod) })
                            }
                        }
                    }
                }

                // Shop's Published Ads & Offers
                if (shopListings.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "إعلانات وعروض المحل")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(shopListings, key = { it.id }) { item ->
                                ListingCard(
                                    listing = item,
                                    isFavorite = item.id in favoriteIds,
                                    onClick = { onListingClick(item) },
                                    onToggleFavorite = { onToggleFavorite(item, item.id in favoriteIds) },
                                    modifier = Modifier.width(190.dp),
                                )
                            }
                        }
                    }
                }

                // Customer Reviews
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "تقييمات وآراء الزبائن (${reviews.size})",
                        actionLabel = "أضف تقييمك",
                        onAction = { showReviewDialog = true },
                    )
                    if (reviews.isEmpty()) {
                        EmptySectionCard(
                            icon = Icons.Rounded.RateReview,
                            title = "لا توجد تقييمات بعد",
                            body = "شارك تجربتك مع هذا المحل لمساعدة سكان براقي.",
                            ctaLabel = "اكتب أول تقييم",
                            onCta = { showReviewDialog = true },
                        )
                    } else {
                        reviews.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = rev.authorName,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Row {
                                            repeat(5) { idx ->
                                                Icon(
                                                    imageVector = if (idx < rev.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                    contentDescription = null,
                                                    tint = SaffronSecondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = rev.comment,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = BarakiConstants.formatRelativeDate(rev.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                DisclaimerBanner(text = stringResource(R.string.platform_disclaimer))
            }
        }
    }

    if (showReviewDialog) {
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("تقييم ${shop.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        (1L..5L).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star نجوم",
                                    tint = SaffronSecondary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { if (it.length <= 500) comment = it },
                        label = { Text("رأيك في المحل (اختياري)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onSubmitReview(rating, comment) { showReviewDialog = false } }) {
                    Text("نشر التقييم")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text(stringResource(R.string.cta_cancel)) }
            },
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetTitle = shop.name,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details) { showReportDialog = false }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف المحل") },
            text = { Text("هل أنت متأكد من حذف «${shop.name}» نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteShop()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.cta_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cta_cancel)) }
            },
        )
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
