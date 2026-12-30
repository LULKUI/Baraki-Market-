package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BarakiConstants
import com.example.data.CategoryItem
import com.example.data.Listing
import com.example.data.ReportItem
import com.example.data.Shop
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BarakiPhoto
import com.example.ui.components.StatusBadge
import com.example.ui.theme.SaffronSecondary
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminDashboardScreen(
    listingsState: UiState<List<Listing>>,
    shopsState: UiState<List<Shop>>,
    reportsState: UiState<List<ReportItem>>,
    usersState: UiState<List<UserProfile>>,
    customCategories: List<CategoryItem>,
    onBack: () -> Unit,
    onSetListingStatus: (id: String, status: String) -> Unit,
    onToggleListingFeatured: (id: String, featured: Boolean) -> Unit,
    onDeleteListing: (id: String) -> Unit,
    onModerateShop: (id: String, status: String?, featured: Boolean?, verified: Boolean?) -> Unit,
    onDeleteShop: (id: String) -> Unit,
    onResolveReport: (id: String, status: String) -> Unit,
    onToggleUserSuspended: (userId: String, suspended: Boolean) -> Unit,
    onAddCategory: (nameAr: String, section: String) -> Unit,
    onDeleteCategory: (id: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }

    val listings = (listingsState as? UiState.Success)?.data.orEmpty()
    val shops = (shopsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()

    val pendingListingsCount = listings.count { it.status == "pending" }
    val pendingShopsCount = shops.count { it.status == "pending" }
    val openReportsCount = reports.count { it.status == "open" }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column {
                Text(
                    text = "لوحة تحكم الإدارة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "إدارة الإعلانات، المحلات، البلاغات، المستخدمين والتصنيفات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // KPI Summary Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdminKpi("إعلانات للمراجعة", "$pendingListingsCount", Modifier.weight(1f))
            AdminKpi("محلات للمراجعة", "$pendingShopsCount", Modifier.weight(1f))
            AdminKpi("بلاغات مفتوحة", "$openReportsCount", Modifier.weight(1f))
        }

        Spacer(Modifier.height(10.dp))

        // Tab Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val labels = listOf(
                "الإعلانات (${listings.size})",
                "المحلات (${shops.size})",
                "البلاغات (${reports.size})",
                "المستخدمون (${users.size})",
                "التصنيفات",
            )
            items(labels.size) { idx ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(labels[idx]) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (tab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(listings, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BarakiPhoto(
                                        photoKey = item.photos.firstOrNull(),
                                        contentDescription = item.title,
                                        fallbackPreset = BarakiConstants.defaultPresetForType(item.type),
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${item.publisherName} • ${item.neighborhood}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(item.status)
                                            if (item.featured) {
                                                Surface(color = SaffronSecondary.copy(alpha = 0.2f), shape = RoundedCornerShape(50.dp)) {
                                                    Text(
                                                        "مثبت مميز",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SaffronSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (item.status != "approved") {
                                        Button(
                                            onClick = { onSetListingStatus(item.id, "approved") },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("موافقة")
                                        }
                                    }
                                    if (item.status != "rejected") {
                                        OutlinedButton(
                                            onClick = { onSetListingStatus(item.id, "rejected") },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("رفض")
                                        }
                                    }
                                    IconButton(onClick = { onToggleListingFeatured(item.id, !item.featured) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = "تثبيت مميز",
                                            tint = if (item.featured) SaffronSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteListing(item.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shops, key = { it.id }) { shop ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(shop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${shop.activityType} • ${shop.neighborhood}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    StatusBadge(shop.status)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (shop.status != "approved") {
                                        Button(
                                            onClick = { onModerateShop(shop.id, "approved", null, null) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        ) { Text("موافقة") }
                                    }
                                    if (shop.status != "rejected") {
                                        OutlinedButton(onClick = { onModerateShop(shop.id, "rejected", null, null) }) {
                                            Text("رفض")
                                        }
                                    }
                                    IconButton(onClick = { onModerateShop(shop.id, null, !shop.featured, null) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = "تثبيت مميز",
                                            tint = if (shop.featured) SaffronSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onModerateShop(shop.id, null, null, !shop.verified) }) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = "توثيق المحل",
                                            tint = if (shop.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteShop(shop.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المحل", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(reports, key = { it.id }) { rep ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(rep.targetTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("السبب: ${rep.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                if (rep.details.isNotBlank()) {
                                    Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    "المُبلّغ: ${rep.reporterName} • الحالة: ${rep.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (rep.status == "open") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onResolveReport(rep.id, "resolved") },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        ) { Text("تمت المعالجة") }
                                        OutlinedButton(onClick = { onResolveReport(rep.id, "dismissed") }) {
                                            Text("تجاهل البلاغ")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(users, key = { it.userId }) { u ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (u.suspended) {
                                        Text("الحساب موقوف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onToggleUserSuspended(u.userId, !u.suspended) },
                                ) {
                                    Icon(
                                        imageVector = if (u.suspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (u.suspended) "إعادة تفعيل" else "إيقاف")
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                var newCatName by remember { mutableStateOf("") }
                var newCatSection by remember { mutableStateOf("classified") }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("إضافة تصنيف جديد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = newCatName,
                                    onValueChange = { if (it.length <= 50) newCatName = it },
                                    label = { Text("اسم التصنيف بالعربية") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("classified" to "مبوبة", "service" to "خدمات", "offer" to "عروض", "wanted" to "مطلوب").forEach { (k, label) ->
                                        item {
                                            FilterChip(
                                                selected = newCatSection == k,
                                                onClick = { newCatSection = k },
                                                label = { Text(label) },
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (newCatName.isNotBlank()) {
                                            onAddCategory(newCatName, newCatSection)
                                            newCatName = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("إضافة")
                                }
                            }
                        }
                    }
                    items(customCategories, key = { it.id }) { cat ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(cat.nameAr, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف التصنيف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
