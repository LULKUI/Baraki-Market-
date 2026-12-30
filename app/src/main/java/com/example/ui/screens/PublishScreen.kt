package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarakiConstants
import com.example.data.CategoryItem
import com.example.data.ContactMethod
import com.example.data.Listing
import com.example.data.ListingCondition
import com.example.data.ListingType
import com.example.data.Shop
import com.example.data.UserProfile
import com.example.ui.components.BarakiPhoto
import com.example.ui.components.DisclaimerBanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishScreen(
    initialMode: Int, // 0 = ad, 1 = shop
    editingListing: Listing?,
    userProfile: UserProfile?,
    myShops: List<Shop>,
    customCategories: List<CategoryItem>,
    onSubmitListing: (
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
        shopId: String,
        shopName: String,
        onDone: (Boolean) -> Unit,
    ) -> Unit,
    onUpdateListing: (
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
    ) -> Unit,
    onSubmitShop: (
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
    ) -> Unit,
    onCancelEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember(initialMode, editingListing?.id) {
        mutableIntStateOf(if (editingListing != null) 0 else initialMode.coerceIn(0, 1))
    }

    // --- Ad Form State ---
    var adTitle by remember(editingListing?.id) { mutableStateOf(editingListing?.title.orEmpty()) }
    var adDescription by remember(editingListing?.id) { mutableStateOf(editingListing?.description.orEmpty()) }
    var adType by remember(editingListing?.id) { mutableStateOf(editingListing?.type ?: "classified") }
    var adCategory by remember(editingListing?.id) {
        mutableStateOf(editingListing?.category ?: BarakiConstants.DEFAULT_CATEGORIES.first().nameAr)
    }
    var adCondition by remember(editingListing?.id) { mutableStateOf(editingListing?.condition ?: "used") }
    var adPrice by remember(editingListing?.id) {
        mutableStateOf(editingListing?.priceDzd?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var adContactOnCall by remember(editingListing?.id) { mutableStateOf(editingListing?.contactOnCall ?: false) }
    var adNeighborhood by remember(editingListing?.id) {
        mutableStateOf(editingListing?.neighborhood ?: userProfile?.neighborhood?.ifBlank { null } ?: BarakiConstants.NEIGHBORHOODS.first())
    }
    var adPhone by remember(editingListing?.id) {
        mutableStateOf(editingListing?.phone ?: userProfile?.phone.orEmpty())
    }
    var adWhatsapp by remember(editingListing?.id) {
        mutableStateOf(editingListing?.whatsapp ?: userProfile?.whatsapp.orEmpty())
    }
    var adContactMethod by remember(editingListing?.id) { mutableStateOf(editingListing?.contactMethod ?: "both") }
    var adPhotos by remember(editingListing?.id) {
        mutableStateOf(editingListing?.photos ?: listOf(BarakiConstants.defaultPresetForType("classified")))
    }
    var selectedShopId by remember(editingListing?.id) { mutableStateOf(editingListing?.shopId.orEmpty()) }

    // --- Shop Form State ---
    var shopName by remember { mutableStateOf("") }
    var shopActivity by remember { mutableStateOf(BarakiConstants.SHOP_ACTIVITIES.first()) }
    var shopDescription by remember { mutableStateOf("") }
    var shopAddress by remember { mutableStateOf("") }
    var shopNeighborhood by remember {
        mutableStateOf(userProfile?.neighborhood?.ifBlank { null } ?: BarakiConstants.NEIGHBORHOODS.first())
    }
    var shopPhone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
    var shopWhatsapp by remember { mutableStateOf(userProfile?.whatsapp.orEmpty()) }
    var shopHours by remember { mutableStateOf("السبت – الخميس: 08:30 – 20:00") }
    var shopDaysOff by remember { mutableStateOf("الجمعة") }
    var shopLocationHint by remember { mutableStateOf("") }
    var shopProductsText by remember { mutableStateOf("") }
    var shopPhotos by remember { mutableStateOf(listOf("preset:shop_showcase")) }

    var isSubmitting by remember { mutableStateOf(false) }
    var isPickingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val adPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isPickingPhoto = true
        scope.launch {
            val encoded = uris.mapNotNull { BarakiConstants.compressUriToDataUrl(context, it) }
            if (encoded.isNotEmpty()) {
                adPhotos = (adPhotos.filterNot { it.startsWith("preset:") } + encoded).take(4)
            }
            isPickingPhoto = false
        }
    }

    val shopPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isPickingPhoto = true
        scope.launch {
            val encoded = uris.mapNotNull { BarakiConstants.compressUriToDataUrl(context, it) }
            if (encoded.isNotEmpty()) {
                shopPhotos = (shopPhotos.filterNot { it.startsWith("preset:") } + encoded).take(4)
            }
            isPickingPhoto = false
        }
    }

    val allCategories = (BarakiConstants.DEFAULT_CATEGORIES.map { it.nameAr } +
        customCategories.map { it.nameAr }).distinct()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = when {
                editingListing != null -> "تعديل الإعلان"
                mode == 0 -> "أضف إعلانك مجانًا"
                else -> "أضف محلك إلى الدليل"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        if (editingListing == null) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0; validationError = null },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) },
                ) { Text("إعلان / خدمة / طلب") }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1; validationError = null },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp)) },
                ) { Text("محل تجاري") }
            }
        }

        DisclaimerBanner(text = stringResource(R.string.moderation_notice))

        if (validationError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (mode == 0) {
            // --- AD / SERVICE / OFFER / WANTED FORM ---
            OutlinedTextField(
                value = adTitle,
                onValueChange = { if (it.length <= 120) adTitle = it },
                label = { Text("عنوان الإعلان *") },
                placeholder = { Text("مثال: هاتف Samsung Galaxy A55 جديد") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_ad_title_input"),
            )

            if (editingListing == null) {
                Text("القسم", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListingType.entries.forEach { t ->
                        FilterChip(
                            selected = adType == t.raw,
                            onClick = {
                                adType = t.raw
                                adCondition = when (t) {
                                    ListingType.SERVICE -> "service"
                                    ListingType.WANTED -> "wanted"
                                    else -> if (adCondition in listOf("service", "wanted")) "used" else adCondition
                                }
                            },
                            label = { Text(t.labelAr) },
                        )
                    }
                }
            }

            Text("التصنيف", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allCategories) { cat ->
                    FilterChip(
                        selected = adCategory == cat,
                        onClick = { adCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }

            if (adType == "classified" || adType == "offer") {
                Text("حالة المنتج", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ListingCondition.NEW, ListingCondition.USED).forEach { cond ->
                        FilterChip(
                            selected = adCondition == cond.raw,
                            onClick = { adCondition = cond.raw },
                            label = { Text(cond.labelAr) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("السعر عند الاتصال", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = adContactOnCall,
                    onCheckedChange = { adContactOnCall = it },
                )
            }

            if (!adContactOnCall) {
                OutlinedTextField(
                    value = adPrice,
                    onValueChange = { adPrice = it.filter(Char::isDigit).take(9) },
                    label = { Text("السعر بالدينار الجزائري (د.ج)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_ad_price_input"),
                )
            }

            OutlinedTextField(
                value = adDescription,
                onValueChange = { if (it.length <= 1500) adDescription = it },
                label = { Text("الوصف التفصيلي *") },
                placeholder = { Text("اذكر المواصفات، الحالة، الضمان أو تفاصيل الخدمة…") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_ad_desc_input"),
            )

            Text("الحي أو المنطقة داخل براقي", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BarakiConstants.NEIGHBORHOODS) { area ->
                    FilterChip(
                        selected = adNeighborhood == area,
                        onClick = { adNeighborhood = area },
                        label = { Text(area) },
                    )
                }
            }

            if (myShops.isNotEmpty() && editingListing == null) {
                Text("ربط الإعلان بأحد محلاتك (اختياري)", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedShopId.isBlank(),
                            onClick = { selectedShopId = "" },
                            label = { Text("إعلان شخصي") },
                        )
                    }
                    items(myShops) { s ->
                        FilterChip(
                            selected = selectedShopId == s.id,
                            onClick = { selectedShopId = s.id },
                            label = { Text(s.name) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = adPhone,
                onValueChange = { if (it.length <= 25) adPhone = it },
                label = { Text("رقم الهاتف *") },
                placeholder = { Text("05XX XX XX XX") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_ad_phone_input"),
            )

            OutlinedTextField(
                value = adWhatsapp,
                onValueChange = { if (it.length <= 25) adWhatsapp = it },
                label = { Text("رقم WhatsApp (اختياري)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("وسيلة التواصل المناسبة", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContactMethod.entries.forEach { method ->
                    FilterChip(
                        selected = adContactMethod == method.raw,
                        onClick = { adContactMethod = method.raw },
                        label = { Text(method.labelAr) },
                    )
                }
            }

            PhotoPickerSection(
                photos = adPhotos,
                isPicking = isPickingPhoto,
                onPickFromGallery = {
                    adPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onTogglePreset = { preset ->
                    adPhotos = if (preset in adPhotos && adPhotos.size > 1) adPhotos - preset
                    else (listOf(preset) + adPhotos.filterNot { it == preset }).take(4)
                },
                onRemovePhoto = { key ->
                    if (adPhotos.size > 1) adPhotos = adPhotos - key
                },
            )

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (editingListing != null) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) { Text(stringResource(R.string.cta_cancel)) }
                }
                Button(
                    onClick = {
                        validationError = when {
                            adTitle.trim().length < 3 -> "يرجى كتابة عنوان واضح (3 أحرف على الأقل)."
                            adDescription.trim().length < 5 -> "يرجى كتابة وصف تفصيلي للإعلان."
                            adPhone.trim().length < 6 -> "يرجى إدخال رقم هاتف صحيح للتواصل."
                            else -> null
                        }
                        if (validationError != null) return@Button
                        isSubmitting = true
                        val priceVal = adPrice.toLongOrNull() ?: 0L
                        val linkedShop = myShops.firstOrNull { it.id == selectedShopId }
                        if (editingListing != null) {
                            onUpdateListing(
                                editingListing.id,
                                adTitle,
                                adDescription,
                                adCategory,
                                adCondition,
                                priceVal,
                                adContactOnCall,
                                adNeighborhood,
                                adPhone,
                                adWhatsapp,
                                adContactMethod,
                                adPhotos,
                            ) { ok ->
                                isSubmitting = false
                                if (ok) onCancelEdit()
                            }
                        } else {
                            onSubmitListing(
                                adTitle,
                                adDescription,
                                adType,
                                adCategory,
                                adCondition,
                                priceVal,
                                adContactOnCall,
                                adNeighborhood,
                                adPhone,
                                adWhatsapp,
                                adContactMethod,
                                adPhotos,
                                linkedShop?.id.orEmpty(),
                                linkedShop?.name.orEmpty(),
                            ) { ok ->
                                isSubmitting = false
                                if (ok) {
                                    adTitle = ""
                                    adDescription = ""
                                    adPrice = ""
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("publish_submit_ad_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(Modifier.size(20.dp), MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text(if (editingListing != null) "حفظ التعديلات" else "إرسال الإعلان للمراجعة")
                    }
                }
            }
        } else {
            // --- SHOP REGISTRATION FORM ---
            OutlinedTextField(
                value = shopName,
                onValueChange = { if (it.length <= 80) shopName = it },
                label = { Text("اسم المحل *") },
                placeholder = { Text("مثال: متجر النور للهواتف") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_shop_name_input"),
            )

            Text("نوع النشاط التجاري", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BarakiConstants.SHOP_ACTIVITIES) { activity ->
                    FilterChip(
                        selected = shopActivity == activity,
                        onClick = { shopActivity = activity },
                        label = { Text(activity) },
                    )
                }
            }

            OutlinedTextField(
                value = shopDescription,
                onValueChange = { if (it.length <= 1000) shopDescription = it },
                label = { Text("وصف النشاط التجاري *") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("الحي في براقي", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BarakiConstants.NEIGHBORHOODS) { area ->
                    FilterChip(
                        selected = shopNeighborhood == area,
                        onClick = { shopNeighborhood = area },
                        label = { Text(area) },
                    )
                }
            }

            OutlinedTextField(
                value = shopAddress,
                onValueChange = { if (it.length <= 160) shopAddress = it },
                label = { Text("العنوان التفصيلي *") },
                placeholder = { Text("الشارع، قرب المسجد أو الساحة…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopLocationHint,
                onValueChange = { if (it.length <= 120) shopLocationHint = it },
                label = { Text("مَعلم قريب / الموقع الجغرافي (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopPhone,
                onValueChange = { if (it.length <= 25) shopPhone = it },
                label = { Text("رقم الهاتف *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopWhatsapp,
                onValueChange = { if (it.length <= 25) shopWhatsapp = it },
                label = { Text("رقم WhatsApp (اختياري)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopHours,
                onValueChange = { if (it.length <= 120) shopHours = it },
                label = { Text("أوقات العمل *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopDaysOff,
                onValueChange = { if (it.length <= 80) shopDaysOff = it },
                label = { Text("أيام العطلة (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = shopProductsText,
                onValueChange = { shopProductsText = it },
                label = { Text("أهم المنتجات والخدمات (افصل بينها بفاصلة)") },
                placeholder = { Text("هواتف، إكسسوارات، تصليح شاشات، شواحن") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            PhotoPickerSection(
                photos = shopPhotos,
                isPicking = isPickingPhoto,
                onPickFromGallery = {
                    shopPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onTogglePreset = { preset ->
                    shopPhotos = if (preset in shopPhotos && shopPhotos.size > 1) shopPhotos - preset
                    else (listOf(preset) + shopPhotos.filterNot { it == preset }).take(4)
                },
                onRemovePhoto = { key ->
                    if (shopPhotos.size > 1) shopPhotos = shopPhotos - key
                },
            )

            Button(
                onClick = {
                    validationError = when {
                        shopName.trim().length < 2 -> "يرجى إدخال اسم المحل."
                        shopDescription.trim().length < 5 -> "يرجى إدخال وصف مختصر لنشاط المحل."
                        shopPhone.trim().length < 6 -> "يرجى إدخال رقم هاتف صحيح."
                        else -> null
                    }
                    if (validationError != null) return@Button
                    isSubmitting = true
                    val productsList = shopProductsText.split(",", "،", "\n")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(20)
                    onSubmitShop(
                        shopName,
                        shopActivity,
                        shopDescription,
                        shopAddress.ifBlank { shopNeighborhood },
                        shopNeighborhood,
                        shopPhone,
                        shopWhatsapp,
                        shopHours,
                        shopDaysOff,
                        shopLocationHint,
                        shopPhotos,
                        productsList,
                    ) { ok ->
                        isSubmitting = false
                        if (ok) {
                            shopName = ""
                            shopDescription = ""
                            shopAddress = ""
                            shopProductsText = ""
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_submit_shop_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(Modifier.size(20.dp), MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("إرسال ملف المحل للمراجعة")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhotoPickerSection(
    photos: List<String>,
    isPicking: Boolean,
    onPickFromGallery: () -> Unit,
    onTogglePreset: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("الصور (حتى 4 صور)", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = onPickFromGallery,
                enabled = !isPicking,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                if (isPicking) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("من المعرض")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(photos) { p ->
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    BarakiPhoto(
                        photoKey = p,
                        contentDescription = "صورة مرفقة",
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (photos.size > 1) {
                        IconButton(
                            onClick = { onRemovePhoto(p) },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "حذف الصورة",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "أو اختر غلافاً جاهزاً:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BarakiConstants.PRESET_IMAGES) { (key, label) ->
                val selected = key in photos
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTogglePreset(key) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
