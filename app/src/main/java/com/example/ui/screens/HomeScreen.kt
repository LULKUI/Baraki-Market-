package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BarakiConstants
import com.example.data.CategoryItem
import com.example.data.Listing
import com.example.data.Shop
import com.example.data.UiState
import com.example.ui.components.BarakiBrandLogo
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ListingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShopCard
import com.example.ui.components.categoryIconForKey
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronSecondary
import com.example.ui.theme.TerracottaTertiary

@Composable
fun HomeScreen(
    listingsState: UiState<List<Listing>>,
    shopsState: UiState<List<Shop>>,
    favoriteIds: Set<String>,
    customCategories: List<CategoryItem>,
    isAdmin: Boolean,
    onSearchClick: () -> Unit,
    onCategoryClick: (categoryName: String, section: String) -> Unit,
    onPublishAdClick: () -> Unit,
    onAddShopClick: () -> Unit,
    onOpenExploreSection: (section: String?) -> Unit,
    onOpenShopsTab: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onShopClick: (Shop) -> Unit,
    onToggleFavorite: (Listing, Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val approvedListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val approvedShops = (shopsState as? UiState.Success)?.data.orEmpty()
    val featuredShops = approvedShops.filter { it.featured }.ifEmpty { approvedShops.take(6) }
    val latestAds = approvedListings.take(6)
    val mostViewedAds = approvedListings.sortedByDescending { it.viewsCount }.take(6)
    val serviceAds = approvedListings.filter { it.type == "service" }.take(6)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Brand Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BarakiBrandLogo()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        IconButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("home_admin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "لوحة تحكم الإدارة",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "براقي",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }

        // Prominent Search Bar
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onSearchClick)
                    .testTag("home_search_bar"),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "بحث",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Hero Banner with prominent CTA
        item {
            val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_baraki) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 9.2f)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_baraki,
                    contentDescription = "سوق براقي ماركت",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xDD052E25),
                                    Color(0x99063B30),
                                    Color(0x33063B30),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .fillMaxWidth(0.86f),
                ) {
                    Surface(
                        color = SaffronBright,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Text(
                            text = "سوق مدينة براقي الأول",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2B1800),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "اكتشف محلات وخدمات وعروض حيك بسهولة",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPublishAdClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronBright,
                                contentColor = Color(0xFF2B1800),
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("home_post_ad_cta"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.cta_post_free),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        FilledTonalButton(
                            onClick = onAddShopClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.22f),
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("home_add_shop_cta"),
                        ) {
                            Text(
                                text = stringResource(R.string.cta_add_shop),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        // Categories Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.section_categories),
                    actionLabel = stringResource(R.string.cta_see_all),
                    onAction = { onOpenExploreSection(null) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val allCategories = BarakiConstants.DEFAULT_CATEGORIES.map {
                    Triple(it.nameAr, it.iconKey, it.section)
                } + customCategories.map { Triple(it.nameAr, it.iconKey, it.section) }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(allCategories, key = { it.first + it.third }) { (name, iconKey, section) ->
                        val tint = when (section) {
                            "service" -> MaterialTheme.colorScheme.primary
                            "offer" -> TerracottaTertiary
                            "wanted" -> Color(0xFF0F6B7A)
                            else -> SaffronSecondary
                        }
                        Column(
                            modifier = Modifier
                                .width(78.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onCategoryClick(name, section) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = categoryIconForKey(iconKey),
                                    contentDescription = name,
                                    tint = tint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Quick Section Gateway Cards (editorial generated imagery)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionPromoCard(
                        drawableRes = R.drawable.img_shop_showcase,
                        title = "المحلات التجارية",
                        subtitle = "تصفح متاجر براقي",
                        onClick = onOpenShopsTab,
                    )
                }
                item {
                    SectionPromoCard(
                        drawableRes = R.drawable.img_service_craft,
                        title = "خدمات وحرفيون",
                        subtitle = "تصليح، كهرباء، توصيل",
                        onClick = { onOpenExploreSection("service") },
                    )
                }
                item {
                    SectionPromoCard(
                        drawableRes = R.drawable.img_classifieds_goods,
                        title = "الإعلانات المبوبة",
                        subtitle = "جديد ومستعمل في براقي",
                        onClick = { onOpenExploreSection("classified") },
                    )
                }
            }
        }

        // Featured Shops Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.section_featured_shops),
                    actionLabel = stringResource(R.string.cta_see_all),
                    onAction = onOpenShopsTab,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                when {
                    shopsState is UiState.Loading -> {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                    featuredShops.isEmpty() -> {
                        EmptySectionCard(
                            icon = Icons.Rounded.Storefront,
                            title = stringResource(R.string.empty_shops_title),
                            body = stringResource(R.string.empty_shops_body),
                            ctaLabel = stringResource(R.string.cta_add_shop),
                            onCta = onAddShopClick,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    else -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(featuredShops, key = { it.id }) { shop ->
                                ShopCard(
                                    shop = shop,
                                    onClick = { onShopClick(shop) },
                                    modifier = Modifier.width(236.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Latest Ads Section (2-column grid rows)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(
                    title = stringResource(R.string.section_latest_ads),
                    actionLabel = stringResource(R.string.cta_see_all),
                    onAction = { onOpenExploreSection(null) },
                )
                when {
                    listingsState is UiState.Loading -> {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                    listingsState is UiState.Error -> {
                        EmptySectionCard(
                            icon = Icons.Rounded.Campaign,
                            title = "تعذر تحميل الإعلانات",
                            body = listingsState.message,
                        )
                    }
                    latestAds.isEmpty() -> {
                        EmptySectionCard(
                            icon = Icons.Rounded.Campaign,
                            title = stringResource(R.string.empty_listings_title),
                            body = stringResource(R.string.empty_listings_body),
                            ctaLabel = stringResource(R.string.cta_post_free),
                            onCta = onPublishAdClick,
                        )
                    }
                    else -> {
                        latestAds.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { item ->
                                    ListingCard(
                                        listing = item,
                                        isFavorite = item.id in favoriteIds,
                                        onClick = { onListingClick(item) },
                                        onToggleFavorite = { onToggleFavorite(item, item.id in favoriteIds) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Most Viewed Ads Carousel
        if (mostViewedAds.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.section_most_viewed),
                        actionLabel = stringResource(R.string.cta_see_all),
                        onAction = { onOpenExploreSection(null) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(mostViewedAds, key = { "mv_${it.id}" }) { item ->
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
        }

        // Services in Baraki Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.section_services),
                    actionLabel = stringResource(R.string.cta_see_all),
                    onAction = { onOpenExploreSection("service") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                if (serviceAds.isEmpty()) {
                    EmptySectionCard(
                        icon = Icons.Rounded.Build,
                        title = "هل تقدم خدمة أو حرفة في براقي؟",
                        body = "اعرض خدمات التصليح، الكهرباء، السباكة، الخياطة، الحلاقة، التوصيل أو الدروس الخصوصية مجاناً.",
                        ctaLabel = "أضف خدمتك الآن",
                        onCta = onPublishAdClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(serviceAds, key = { "srv_${it.id}" }) { item ->
                            ListingCard(
                                listing = item,
                                isFavorite = item.id in favoriteIds,
                                onClick = { onListingClick(item) },
                                onToggleFavorite = { onToggleFavorite(item, item.id in favoriteIds) },
                                modifier = Modifier.width(195.dp),
                            )
                        }
                    }
                }
            }
        }

        // Intermediary Safety Disclaimer
        item {
            DisclaimerBanner(
                text = stringResource(R.string.platform_disclaimer),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun SectionPromoCard(
    drawableRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    Box(
        modifier = Modifier
            .width(184.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = drawableRes,
            contentDescription = title,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x22000000), Color(0xCC063329))
                    )
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
            )
        }
    }
}
