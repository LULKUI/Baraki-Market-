package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarakiConstants
import com.example.data.FavoriteItem
import com.example.data.Listing
import com.example.data.Shop
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BarakiPhoto
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ShopCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SaffronSecondary

@Composable
fun AccountScreen(
    displayName: String,
    email: String,
    userProfile: UserProfile?,
    isAdmin: Boolean,
    myListingsState: UiState<List<Listing>>,
    myShopsState: UiState<List<Shop>>,
    favoritesState: UiState<List<FavoriteItem>>,
    onSaveProfile: (name: String, phone: String, whatsapp: String, neighborhood: String, onDone: (Boolean) -> Unit) -> Unit,
    onEditListing: (Listing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onOpenListing: (Listing) -> Unit,
    onOpenFavoriteById: (String) -> Unit,
    onOpenShop: (Shop) -> Unit,
    onPublishAdClick: () -> Unit,
    onAddShopClick: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }

    val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val myShops = (myShopsState as? UiState.Success)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val resolvedName = userProfile?.displayName?.ifBlank { null } ?: displayName.ifBlank { "مستخدم براقي" }
    val totalViews = myListings.sumOf { it.viewsCount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = resolvedName.firstOrNull()?.toString() ?: "ب",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (isAdmin) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = SaffronSecondary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(50.dp),
                                    ) {
                                        Text(
                                            text = "إدارة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronSecondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!userProfile?.phone.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = userProfile?.phone.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل معلومات التواصل")
                        }
                    }

                    // Mini Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatMiniBox("إعلاناتي", "${myListings.size}", Modifier.weight(1f))
                        StatMiniBox("محلاتي", "${myShops.size}", Modifier.weight(1f))
                        StatMiniBox("المشاهدات", "$totalViews", Modifier.weight(1f))
                        StatMiniBox("المفضلة", "${favorites.size}", Modifier.weight(1f))
                    }
                }
            }
        }

        // Admin Panel Entry (for Admins Only)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdmin,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronSecondary,
                        contentColor = Color(0xFF2B1800),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("account_admin_button"),
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "فتح لوحة تحكم الإدارة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Segmented Tabs
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("إعلاناتي", "محلاتي", "المفضلة")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    ) { Text(label) }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (myListings.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.Campaign,
                            title = "لم تنشر أي إعلان بعد",
                            body = "انشر منتجاتك أو خدماتك أو عروضك ليصل إعلانك إلى سكان براقي مجاناً.",
                            ctaLabel = stringResource(R.string.cta_post_free),
                            onCta = onPublishAdClick,
                        )
                    }
                } else {
                    items(myListings, key = { it.id }) { item ->
                        MyListingRow(
                            listing = item,
                            onOpen = { onOpenListing(item) },
                            onEdit = { onEditListing(item) },
                            onDelete = { onDeleteListing(item.id) },
                        )
                    }
                }
            }
            1 -> {
                if (myShops.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.Storefront,
                            title = "لا تملك صفحة محل مسجلة بعد",
                            body = "أنشئ صفحة خاصة بمحلك مع الصور، الموقع، أوقات العمل، وأرقام التواصل.",
                            ctaLabel = stringResource(R.string.cta_add_shop),
                            onCta = onAddShopClick,
                        )
                    }
                } else {
                    items(myShops, key = { it.id }) { shop ->
                        ShopCard(
                            shop = shop,
                            showStatusBadge = true,
                            onClick = { onOpenShop(shop) },
                        )
                    }
                }
            }
            2 -> {
                if (favorites.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.Favorite,
                            title = "قائمة المفضلة فارغة",
                            body = "اضغط على أيقونة القلب لحفظ الإعلانات التي تهمك والعودة إليها لاحقاً.",
                        )
                    }
                } else {
                    items(favorites, key = { it.listingId }) { fav ->
                        Card(
                            onClick = { onOpenFavoriteById(fav.listingId) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BarakiPhoto(
                                    photoKey = fav.photo,
                                    contentDescription = fav.title,
                                    fallbackPreset = BarakiConstants.defaultPresetForType(fav.type),
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        BarakiConstants.formatDzd(fav.priceDzd, fav.contactOnCall),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(fav.neighborhood, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Language readiness info
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${stringResource(R.string.language_label)}: ${stringResource(R.string.language_ar_active)}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.language_fr_ready),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            DisclaimerBanner(text = stringResource(R.string.platform_disclaimer))
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.cta_sign_out))
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showEditProfile) {
        var name by remember(userProfile) { mutableStateOf(resolvedName) }
        var phone by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
        var whatsapp by remember(userProfile) { mutableStateOf(userProfile?.whatsapp.orEmpty()) }
        var neighborhood by remember(userProfile) {
            mutableStateOf(userProfile?.neighborhood?.ifBlank { null } ?: BarakiConstants.NEIGHBORHOODS.first())
        }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("تعديل معلومات التواصل") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 25) phone = it },
                        label = { Text("رقم الهاتف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { if (it.length <= 25) whatsapp = it },
                        label = { Text("رقم WhatsApp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("الحي المفضل في براقي", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BarakiConstants.NEIGHBORHOODS) { area ->
                            FilterChip(
                                selected = neighborhood == area,
                                onClick = { neighborhood = area },
                                label = { Text(area) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(name, phone, whatsapp, neighborhood) { ok ->
                            if (ok) showEditProfile = false
                        }
                    },
                ) { Text(stringResource(R.string.cta_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text(stringResource(R.string.cta_cancel)) }
            },
        )
    }
}

@Composable
private fun StatMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MyListingRow(
    listing: Listing,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarakiPhoto(
                photoKey = listing.photos.firstOrNull(),
                contentDescription = listing.title,
                fallbackPreset = BarakiConstants.defaultPresetForType(listing.type),
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                StatusBadge(statusRaw = listing.status)
                Text(listing.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    text = BarakiConstants.formatDzd(listing.priceDzd, listing.contactOnCall),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(3.dp))
                    Text("${listing.viewsCount} مشاهدة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل الإعلان", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف الإعلان", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
