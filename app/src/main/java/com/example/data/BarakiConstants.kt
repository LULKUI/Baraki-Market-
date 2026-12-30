package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import com.example.R
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object BarakiConstants {
    const val BOOTSTRAP_ADMIN_EMAIL = "hasibkhettouf@gmail.com"
    const val BARAKI_CITY_LABEL = "براقي – الجزائر"

    val NEIGHBORHOODS = listOf(
        "وسط مدينة براقي",
        "حي بن طلحة",
        "حي 1200 مسكن",
        "حي 2004 مسكن",
        "حي 600 مسكن",
        "حي 800 مسكن",
        "حي المرج",
        "حي حوش الميهوب",
        "حي ديار الخمسة",
        "حي القواسم",
        "طريق الأربعاء",
        "حي السلام",
    )

    data class BuiltInCategory(
        val key: String,
        val nameAr: String,
        val nameFr: String,
        val iconKey: String,
        val section: String,
    )

    val DEFAULT_CATEGORIES = listOf(
        BuiltInCategory("phones", "هواتف", "Téléphones", "phone", "classified"),
        BuiltInCategory("electronics", "إلكترونيات", "Électronique", "devices", "classified"),
        BuiltInCategory("furniture", "أثاث وديكور", "Meubles", "chair", "classified"),
        BuiltInCategory("fashion", "ملابس وأحذية", "Mode", "checkroom", "classified"),
        BuiltInCategory("cars", "سيارات ودراجات", "Auto & Moto", "directions_car", "classified"),
        BuiltInCategory("realestate", "عقارات", "Immobilier", "home", "classified"),
        BuiltInCategory("home_tools", "أدوات منزلية", "Maison", "kitchen", "classified"),
        BuiltInCategory("repair", "تصليح الهواتف", "Réparation", "build", "service"),
        BuiltInCategory("home_services", "كهرباء وسباكة", "Électricité/Plomberie", "handyman", "service"),
        BuiltInCategory("crafts", "نجارة وخياطة", "Artisanat", "content_cut", "service"),
        BuiltInCategory("beauty", "حلاقة وتجميل", "Coiffure", "face", "service"),
        BuiltInCategory("delivery", "توصيل ونقل", "Livraison", "local_shipping", "service"),
        BuiltInCategory("tutoring", "دروس خصوصية", "Cours", "school", "service"),
        BuiltInCategory("offers", "تخفيضات وعروض", "Promos", "local_offer", "offer"),
        BuiltInCategory("wanted", "مطلوب", "Recherché", "search", "wanted"),
    )

    val SHOP_ACTIVITIES = listOf(
        "هواتف وإكسسوارات",
        "إلكترونيات وأجهزة",
        "ملابس وأحذية",
        "مواد غذائية وسوبرماركت",
        "أثاث وتجهيز منزلي",
        "صيدلية وشبه صيدلي",
        "مقهى ومطعم",
        "مكتبة وأدوات مدرسية",
        "قطع غيار وخدمات سيارات",
        "حلاقة وتجميل",
        "ورشة تصليح وحرف",
        "تجارة عامة",
    )

    val REPORT_REASONS = listOf(
        "إعلان مضلل أو غير صحيح",
        "سعر وهمي أو احتيال",
        "محتوى مخالف أو غير لائق",
        "معلومات اتصال خاطئة",
        "إعلان مكرر",
        "سبب آخر",
    )

    val PRESET_IMAGES = listOf(
        "preset:hero_baraki" to "سوق براقي",
        "preset:shop_showcase" to "متجر حديث",
        "preset:service_craft" to "ورشة وخدمات",
        "preset:classifieds_goods" to "منتجات متنوعة",
    )

    fun resolvePresetDrawable(presetKey: String?): Int? = when (presetKey) {
        "preset:hero_baraki" -> R.drawable.img_hero_baraki
        "preset:shop_showcase" -> R.drawable.img_shop_showcase
        "preset:service_craft" -> R.drawable.img_service_craft
        "preset:classifieds_goods" -> R.drawable.img_classifieds_goods
        else -> null
    }

    fun defaultPresetForType(type: String): String = when (type) {
        "service" -> "preset:service_craft"
        "offer" -> "preset:hero_baraki"
        "wanted" -> "preset:classifieds_goods"
        "shop" -> "preset:shop_showcase"
        else -> "preset:classifieds_goods"
    }

    fun formatDzd(price: Long, contactOnCall: Boolean): String {
        if (contactOnCall || price <= 0L) return "السعر عند الاتصال"
        val nf = NumberFormat.getNumberInstance(Locale.US)
        return "${nf.format(price)} د.ج"
    }

    fun formatRelativeDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "الآن"
        val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val days = TimeUnit.MILLISECONDS.toDays(diffMs)
        return when {
            minutes < 2 -> "الآن"
            minutes < 60 -> "منذ $minutes دقيقة"
            hours < 24 -> "منذ $hours ساعة"
            days == 1L -> "أمس"
            days < 7 -> "منذ $days أيام"
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
        }
    }

    fun normalizeAlgerianPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("213") -> digits
            digits.startsWith("0") && digits.length >= 9 -> "213${digits.drop(1)}"
            else -> digits
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح تطبيق الاتصال", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val clean = normalizeAlgerianPhone(phone)
        if (clean.isBlank()) return
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$clean?text=$encoded")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح قائمة المشاركة", Toast.LENGTH_SHORT).show()
        }
    }

    fun openMapLocation(context: Context, query: String, lat: Double? = null, lng: Double? = null) {
        val uri = if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(query)})")
        } else {
            Uri.parse("geo:36.6666,3.0961?q=${Uri.encode("$query براقي الجزائر")}")
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode("$query براقي الجزائر")}")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: Exception) {
                Toast.makeText(context, "تعذر فتح الخريطة", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Compresses a user-selected image URI into a bounded JPEG data URL (<= 95KB decoded)
     * so it fits safely within Firestore document limits without requiring Firebase Storage.
     */
    suspend fun compressUriToDataUrl(context: Context, uri: Uri, maxDim: Int = 640): String? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

                var sampleSize = 1
                var w = boundsOpts.outWidth
                var h = boundsOpts.outHeight
                while (w / 2 >= maxDim || h / 2 >= maxDim) {
                    w /= 2
                    h /= 2
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext null

                val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else decoded

                var quality = 72
                var bytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 12
                } while (bytes.size > 90_000 && quality >= 28)

                if (scaled !== decoded) decoded.recycle()
                scaled.recycle()

                if (bytes.size > 98_000) return@withContext null
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val dataUrl = "data:image/jpeg;base64,$b64"
                if (dataUrl.length <= 135_000) dataUrl else null
            } catch (_: Exception) {
                null
            }
        }
}
