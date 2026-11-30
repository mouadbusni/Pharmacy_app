package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PackagingStyle {
    DOLIPRANE_CRIMSON,
    AUGMENTIN_TEAL,
    DOLIGRIPPE_BLUE,
    GLUCOPHAGE_PURPLE,
    VENTOLINE_SKY,
    VITAC_CITRUS,
    VOLTAREN_AMBER,
    LEVOTHYROX_ROSE,
    LOSEC_INDIGO,
    AUREOMYCINE_EMERALD,
    MAGNEB6_BLUE
}

enum class PharmacySchedule {
    ALWAYS_24H,
    DAY_DUTY
}

enum class PharmacyScheduleFilter {
    ALL,
    ALWAYS_24H,
    DAY_DUTY
}

enum class PharmacyOpenFilter {
    ALL,
    OPEN_NOW
}

enum class PharmacySortOption {
    NEAREST,
    TOP_RATED,
    OPEN_24H_FIRST
}

enum class PharmacyStockStatus {
    IN_STOCK,
    LOW_STOCK,
    RESTOCKING
}

enum class PrescriptionFilter {
    ALL,
    OTC,
    RX_REQUIRED
}

enum class NotificationTarget {
    PROMO_VITAMINS,
    CHATS,
    PHARMACIES,
    ORDERS
}

data class PharmacyCategory(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val accentColorHex: Long
) {
    fun localizedTitle(isEnglish: Boolean): String = if (isEnglish) titleEn else titleAr
}

data class Product(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val categoryId: String,
    val categoryAr: String,
    val categoryEn: String,
    val priceUsd: Double,
    val rating: Double,
    val reviewCount: Int,
    val deliveryTimeAr: String,
    val deliveryTimeEn: String,
    val dosageMorningEvening: String,
    val dosageMorningEveningEn: String,
    val dosageMealTiming: String,
    val dosageMealTimingEn: String,
    val requiresPrescription: Boolean,
    val safetyNoteAr: String,
    val safetyNoteEn: String,
    val isBestSeller: Boolean,
    val packagingStyle: PackagingStyle,
    val originalPriceUsd: Double? = null,
    val discountPercent: Int = 0,
    val packSizeAr: String = "",
    val packSizeEn: String = ""
) {
    val hasDiscount: Boolean
        get() = discountPercent > 0 && (originalPriceUsd ?: 0.0) > priceUsd

    fun localizedName(isEnglish: Boolean): String = if (isEnglish) nameEn else nameAr
    fun localizedSubtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleAr
    fun localizedDescription(isEnglish: Boolean): String = if (isEnglish) descriptionEn else descriptionAr
    fun localizedCategory(isEnglish: Boolean): String = if (isEnglish) categoryEn else categoryAr
    fun localizedDeliveryTime(isEnglish: Boolean): String = if (isEnglish) deliveryTimeEn else deliveryTimeAr
    fun localizedDosageTime(isEnglish: Boolean): String = if (isEnglish) dosageMorningEveningEn else dosageMorningEvening
    fun localizedMealTiming(isEnglish: Boolean): String = if (isEnglish) dosageMealTimingEn else dosageMealTiming
    fun localizedSafetyNote(isEnglish: Boolean): String = if (isEnglish) safetyNoteEn else safetyNoteAr
    fun localizedPackSize(isEnglish: Boolean): String = if (isEnglish) packSizeEn else packSizeAr
}

data class Pharmacy(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val areaAr: String,
    val areaEn: String,
    val addressAr: String,
    val addressEn: String,
    val distanceAr: String,
    val distanceEn: String,
    val rating: Double,
    val deliveryTimeAr: String,
    val deliveryTimeEn: String,
    val openNow: Boolean,
    val schedule: PharmacySchedule,
    val initials: String,
    val accentColorHex: Long,
    val phoneNumber: String,
    val lastMessagePreview: String,
    val lastMessagePreviewEn: String,
    val lastMessageTime: String,
    val latitude: Double = 33.5731,
    val longitude: Double = -7.5898
) {
    val isAlways24h: Boolean get() = schedule == PharmacySchedule.ALWAYS_24H

    fun distanceKmValue(): Double =
        Regex("\\d+(?:\\.\\d+)?").find(distanceEn)?.value?.toDoubleOrNull() ?: 99.0

    fun distanceKmFrom(userLat: Double, userLon: Double): Double =
        haversineDistanceKm(userLat, userLon, latitude, longitude)

    fun effectiveDistanceKm(userCoordinates: Pair<Double, Double>?): Double =
        if (userCoordinates != null) {
            distanceKmFrom(userCoordinates.first, userCoordinates.second)
        } else {
            distanceKmValue()
        }

    fun formattedDistance(userCoordinates: Pair<Double, Double>?, isEnglish: Boolean): String {
        if (userCoordinates == null) return localizedDistance(isEnglish)
        val km = distanceKmFrom(userCoordinates.first, userCoordinates.second)
        val formatted = String.format(java.util.Locale.US, "%.1f", km)
        return if (isEnglish) "$formatted km away" else "$formatted كم"
    }

    fun estimatedFasterEtaMinutes(userCoordinates: Pair<Double, Double>?): Int {
        val km = effectiveDistanceKm(userCoordinates)
        return when {
            km <= 1.2 -> 15
            km <= 2.2 -> 20
            km <= 3.5 -> 25
            km <= 5.0 -> 30
            else -> 35
        }
    }

    fun mapsQuery(): String = "$nameEn, $addressEn"
    fun geoCoordinatesQuery(): String = "$latitude,$longitude"
    fun localizedName(isEnglish: Boolean): String = if (isEnglish) nameEn else nameAr
    fun localizedArea(isEnglish: Boolean): String = if (isEnglish) areaEn else areaAr
    fun localizedAddress(isEnglish: Boolean): String = if (isEnglish) addressEn else addressAr
    fun localizedDistance(isEnglish: Boolean): String = if (isEnglish) distanceEn else distanceAr
    fun localizedDeliveryTime(isEnglish: Boolean): String = if (isEnglish) deliveryTimeEn else deliveryTimeAr
}

fun haversineDistanceKm(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLon / 2.0) * kotlin.math.sin(dLon / 2.0)
    val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
    return earthRadiusKm * c
}

data class AppNotification(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val timeAr: String,
    val timeEn: String,
    val unread: Boolean,
    val target: NotificationTarget,
    val pharmacyId: String? = null
) {
    fun localizedTitle(isEnglish: Boolean): String = if (isEnglish) titleEn else titleAr
    fun localizedBody(isEnglish: Boolean): String = if (isEnglish) bodyEn else bodyAr
    fun localizedTime(isEnglish: Boolean): String = if (isEnglish) timeEn else timeAr
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = "ar",
    val notificationsEnabled: Boolean = true,
    val selectedLocation: String = "الموقع الحالي",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val priceUsd: Double = 0.0,
    val quantity: Long = 1L,
    val rating: Double = 4.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PharmacyOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val paymentMethod: String = "visa",
    val subtotalUsd: Double = 0.0,
    val deliveryUsd: Double = 20.0,
    val totalUsd: Double = 0.0,
    val itemCount: Long = 1L,
    val status: String = "confirmed",
    val deliveryLocation: String = "الموقع الحالي",
    val cardLast4: String? = null,
    val deliveryAddress: String? = null,
    val contactPhone: String? = null,
    val hasPrescription: Boolean = false,
    val prescriptionAttached: Boolean = false,
    val itemsSummary: String? = null,
    val pharmacyId: String? = null,
    val pharmacyName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecentSearch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pharmacyId: String = "",
    val senderType: String = "USER",
    val text: String = "",
    val attachmentUri: String? = null,
    val attachmentLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveCatalogProductOverride(
    @DocumentId val id: String = "",
    val productId: String = "",
    val priceMad: Double? = null,
    val originalPriceMad: Double? = null,
    val discountPercent: Int? = null,
    val packSizeAr: String? = null,
    val packSizeEn: String? = null,
    val requiresPrescription: Boolean? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PharmacyInventoryItem(
    @DocumentId val id: String = "",
    val pharmacyId: String = "",
    val productId: String = "",
    val stockStatus: String = "IN_STOCK",
    val stockCount: Int? = null,
    val overridePriceMad: Double? = null,
    val overrideOriginalPriceMad: Double? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStockStatus(): PharmacyStockStatus = when (stockStatus.uppercase()) {
        "LOW_STOCK" -> PharmacyStockStatus.LOW_STOCK
        "RESTOCKING", "OUT_OF_STOCK" -> PharmacyStockStatus.RESTOCKING
        else -> PharmacyStockStatus.IN_STOCK
    }
}

@Keep
@IgnoreExtraProperties
data class LiveAppConfig(
    @DocumentId val id: String = "",
    val catalogVersion: Long = 1L,
    val latestVersionCode: Int? = null,
    val latestVersionName: String? = null,
    val apkDownloadUrl: String? = null,
    val releaseNotesAr: String? = null,
    val releaseNotesEn: String? = null,
    val promoBadgeAr: String? = null,
    val promoBadgeEn: String? = null,
    val promoTitleAr: String? = null,
    val promoTitleEn: String? = null,
    val promoSubtitleAr: String? = null,
    val promoSubtitleEn: String? = null,
    val githubRepo: String? = null
)

data class ResolvedProductOffer(
    val product: Product,
    val pharmacyId: String,
    val effectivePriceMad: Double,
    val effectiveOriginalPriceMad: Double?,
    val effectiveDiscountPercent: Int,
    val effectivePackSizeAr: String,
    val effectivePackSizeEn: String,
    val stockStatus: PharmacyStockStatus,
    val stockCount: Int? = null,
    val isLiveOverride: Boolean = false
) {
    val hasDiscount: Boolean
        get() = effectiveDiscountPercent > 0 && (effectiveOriginalPriceMad ?: 0.0) > effectivePriceMad

    fun localizedPackSize(isEnglish: Boolean): String =
        if (isEnglish) effectivePackSizeEn.ifBlank { product.packSizeEn }
        else effectivePackSizeAr.ifBlank { product.packSizeAr }
}

