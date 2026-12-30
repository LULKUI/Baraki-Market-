package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarakiConstants
import com.example.data.CategoryItem
import com.example.data.FilterState
import com.example.data.Listing
import com.example.data.ListingType
import com.example.data.SortOption
import com.example.data.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ListingCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    listingsState: UiState<List<Listing>>,
    filteredListings: List<Listing>,
    filterState: FilterState,
    favoriteIds: Set<String>,
    customCategories: List<CategoryItem>,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onResetFilters: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onToggleFavorite: (Listing, Boolean) -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Search + Filter button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "تصفح أقسام براقي ماركت",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterState.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_search_input"),
                )
                Surface(
                    onClick = { showFilterSheet = true },
                    color = if (filterState.activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.testTag("explore_filter_button"),
                ) {
                    Box(
                        modifier = Modifier.size(54.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BadgedBox(
                            badge = {
                                if (filterState.activeFilterCount > 0) {
                                    Badge { Text("${filterState.activeFilterCount}") }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "تصفية النتائج",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Section chips (All / Classifieds / Services / Offers / Wanted)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = filterState.type == null,
                    onClick = { onUpdateFilter { it.copy(type = null) } },
                    label = { Text("الكل") },
                )
            }
            items(ListingType.entries) { type ->
                FilterChip(
                    selected = filterState.type == type.raw,
                    onClick = {
                        onUpdateFilter { it.copy(type = if (it.type == type.raw) null else type.raw) }
                    },
                    label = { Text(type.labelAr) },
                )
            }
        }

        // Active secondary filter pills
        if (filterState.category != null || filterState.neighborhood != null || filterState.minPrice != null || filterState.maxPrice != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = buildString {
                        filterState.category?.let { append("التصنيف: $it  ") }
                        filterState.neighborhood?.let { append("الحي: $it  ") }
                        if (filterState.minPrice != null || filterState.maxPrice != null) {
                            append("السعر: ${filterState.minPrice ?: 0} - ${filterState.maxPrice ?: "∞"} د.ج")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onResetFilters) {
                    Text(stringResource(R.string.cta_reset_filters))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        when (listingsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.padding(16.dp)) {
                    EmptySectionCard(
                        icon = Icons.Rounded.Campaign,
                        title = "تعذر تحميل النتائج",
                        body = listingsState.message,
                    )
                }
            }
            is UiState.Success -> {
                if (filteredListings.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptySectionCard(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.empty_listings_title),
                            body = stringResource(R.string.empty_listings_body),
                            ctaLabel = stringResource(R.string.cta_post_free),
                            onCta = onPublishClick,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text(
                                text = "عدد النتائج: ${filteredListings.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(filteredListings.chunked(2)) { pair ->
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
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftType by remember(filterState) { mutableStateOf(filterState.type) }
        var draftCategory by remember(filterState) { mutableStateOf(filterState.category) }
        var draftNeighborhood by remember(filterState) { mutableStateOf(filterState.neighborhood) }
        var draftMin by remember(filterState) { mutableStateOf(filterState.minPrice?.toString().orEmpty()) }
        var draftMax by remember(filterState) { mutableStateOf(filterState.maxPrice?.toString().orEmpty()) }
        var draftSort by remember(filterState) { mutableStateOf(filterState.sort) }

        val categoryNames = (BarakiConstants.DEFAULT_CATEGORIES.map { it.nameAr } +
            customCategories.map { it.nameAr }).distinct()

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "تصفية وترتيب الإعلانات",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                Text("الترتيب", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortOption.entries.forEach { option ->
                        FilterChip(
                            selected = draftSort == option,
                            onClick = { draftSort = option },
                            label = { Text(option.labelAr) },
                        )
                    }
                }

                Text("نوع الإعلان", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draftType == null,
                        onClick = { draftType = null },
                        label = { Text("الكل") },
                    )
                    ListingType.entries.forEach { type ->
                        FilterChip(
                            selected = draftType == type.raw,
                            onClick = { draftType = type.raw },
                            label = { Text(type.labelAr) },
                        )
                    }
                }

                Text("السعر (بالدينار الجزائري د.ج)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftMin,
                        onValueChange = { draftMin = it.filter(Char::isDigit) },
                        label = { Text("من") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draftMax,
                        onValueChange = { draftMax = it.filter(Char::isDigit) },
                        label = { Text("إلى") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("الحي أو المنطقة داخل براقي", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draftNeighborhood == null,
                        onClick = { draftNeighborhood = null },
                        label = { Text("كل الأحياء") },
                    )
                    BarakiConstants.NEIGHBORHOODS.forEach { area ->
                        FilterChip(
                            selected = draftNeighborhood == area,
                            onClick = { draftNeighborhood = if (draftNeighborhood == area) null else area },
                            label = { Text(area) },
                        )
                    }
                }

                Text("التصنيف", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draftCategory == null,
                        onClick = { draftCategory = null },
                        label = { Text("كل التصنيفات") },
                    )
                    categoryNames.forEach { cat ->
                        FilterChip(
                            selected = draftCategory == cat,
                            onClick = { draftCategory = if (draftCategory == cat) null else cat },
                            label = { Text(cat) },
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            onResetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(stringResource(R.string.cta_reset_filters))
                    }
                    Button(
                        onClick = {
                            onUpdateFilter {
                                it.copy(
                                    type = draftType,
                                    category = draftCategory,
                                    neighborhood = draftNeighborhood,
                                    minPrice = draftMin.toLongOrNull(),
                                    maxPrice = draftMax.toLongOrNull(),
                                    sort = draftSort,
                                )
                            }
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(stringResource(R.string.cta_apply_filters))
                    }
                }
            }
        }
    }
}
