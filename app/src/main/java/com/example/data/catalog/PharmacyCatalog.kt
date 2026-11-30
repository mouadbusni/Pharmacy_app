package com.example.data.catalog

import com.example.data.model.AppNotification
import com.example.data.model.CartItem
import com.example.data.model.LiveCatalogProductOverride
import com.example.data.model.Pharmacy
import com.example.data.model.PharmacyCategory
import com.example.data.model.PharmacyInventoryItem
import com.example.data.model.PharmacyOrder
import com.example.data.model.PharmacyStockStatus
import com.example.data.model.Product
import com.example.data.model.ResolvedProductOffer
import kotlin.math.abs

object PharmacyCatalog {

    const val DELIVERY_FEE_MAD = 20.0
    const val DEFAULT_PHARMACY_ID = "pharm_du_lys"
    const val DEFAULT_CASABLANCA_LAT = 33.5780
    const val DEFAULT_CASABLANCA_LON = -7.6320

    val deliveryLocations: List<String> = casablancaDeliveryLocations

    fun localizeLocation(locationAr: String, isEnglish: Boolean): String =
        if (isEnglish) casablancaLocationEnMap[locationAr] ?: locationAr else locationAr

    fun sortedByDistanceFrom(
        userCoordinates: Pair<Double, Double>?,
        candidates: List<Pharmacy> = pharmacies
    ): List<Pharmacy> {
        return if (userCoordinates == null) {
            candidates.sortedBy { it.distanceKmValue() }
        } else {
            candidates.sortedBy {
                it.distanceKmFrom(userCoordinates.first, userCoordinates.second)
            }
        }
    }

    fun closestOpenPharmacy(
        userCoordinates: Pair<Double, Double>?,
        only24h: Boolean = false,
        candidates: List<Pharmacy> = pharmacies
    ): Pharmacy {
        val pool = candidates.filter { p ->
            p.openNow && (!only24h || p.isAlways24h)
        }.ifEmpty { candidates.filter { it.openNow }.ifEmpty { candidates } }
        return sortedByDistanceFrom(userCoordinates, pool).first()
    }

    val categories: List<PharmacyCategory> = medicationCategories

    val products: List<Product> = medicationProducts

    val pharmacies: List<Pharmacy> = casablancaPharmacies

    val defaultRecentSearchChips: List<String> = defaultSearchChips

    val sampleNotifications: List<AppNotification> = sampleNotificationsList

    fun seedConversationForPharmacy(pharmacyId: String): List<Pair<String, String>> =
        buildSeedConversationForPharmacy(pharmacyId)

    fun stockStatusFor(pharmacy: Pharmacy, product: Product): PharmacyStockStatus {
        if (!pharmacy.openNow) return PharmacyStockStatus.RESTOCKING
        if (product.isBestSeller && pharmacy.isAlways24h) return PharmacyStockStatus.IN_STOCK
        val bucket = abs((pharmacy.id.hashCode() * 31) + product.id.hashCode()) % 7
        return when {
            bucket == 0 && product.requiresPrescription -> PharmacyStockStatus.RESTOCKING
            bucket <= 2 -> PharmacyStockStatus.LOW_STOCK
            else -> PharmacyStockStatus.IN_STOCK
        }
    }

    fun resolveProductOffer(
        product: Product,
        pharmacy: Pharmacy,
        catalogOverride: LiveCatalogProductOverride? = null,
        inventoryItem: PharmacyInventoryItem? = null
    ): ResolvedProductOffer {
        val basePrice = catalogOverride?.priceMad ?: product.priceUsd
        val baseOrig = catalogOverride?.originalPriceMad ?: product.originalPriceUsd
        val effectivePrice = inventoryItem?.overridePriceMad ?: basePrice
        val effectiveOrig = inventoryItem?.overrideOriginalPriceMad ?: baseOrig
        val effectiveDiscount = when {
            effectiveOrig != null && effectiveOrig > effectivePrice -> {
                (((effectiveOrig - effectivePrice) / effectiveOrig) * 100.0).toInt().coerceIn(1, 90)
            }
            catalogOverride?.discountPercent != null -> catalogOverride.discountPercent
            else -> product.discountPercent
        }
        val effectiveStock = inventoryItem?.parsedStockStatus() ?: stockStatusFor(pharmacy, product)
        return ResolvedProductOffer(
            product = product,
            pharmacyId = pharmacy.id,
            effectivePriceMad = effectivePrice,
            effectiveOriginalPriceMad = effectiveOrig,
            effectiveDiscountPercent = effectiveDiscount,
            effectivePackSizeAr = catalogOverride?.packSizeAr?.takeIf { it.isNotBlank() } ?: product.packSizeAr,
            effectivePackSizeEn = catalogOverride?.packSizeEn?.takeIf { it.isNotBlank() } ?: product.packSizeEn,
            stockStatus = effectiveStock,
            stockCount = inventoryItem?.stockCount,
            isLiveOverride = catalogOverride != null || inventoryItem != null
        )
    }

    fun findInStockPharmacies(
        product: Product,
        inventoryByProduct: Map<String, PharmacyInventoryItem> = emptyMap(),
        excludePharmacyId: String? = null
    ): List<Pharmacy> {
        return pharmacies.filter { pharmacy ->
            if (pharmacy.id == excludePharmacyId) return@filter false
            val status = inventoryByProduct["${pharmacy.id}:${product.id}"]?.parsedStockStatus()
                ?: stockStatusFor(pharmacy, product)
            status != PharmacyStockStatus.RESTOCKING
        }.sortedBy { it.distanceKmValue() }
    }

    fun formatOrderItemsSummary(cartItems: List<CartItem>): String {
        return cartItems
            .filter { it.productId.isNotBlank() }
            .joinToString(separator = ";") { "${it.productId}:${it.quantity.coerceIn(1L, 99L)}" }
            .take(400)
    }

    fun parseOrderItemsSummary(summary: String?): List<Pair<Product, Int>> {
        if (summary.isNullOrBlank()) return emptyList()
        return summary.split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                val prodId = parts.firstOrNull()?.trim().orEmpty()
                val qty = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1
                val prod = products.firstOrNull { it.id == prodId } ?: return@mapNotNull null
                prod to qty.coerceIn(1, 99)
            }
    }

    fun formatLocalizedOrderSummary(
        order: PharmacyOrder,
        isEnglish: Boolean,
        itemsWord: String
    ): String {
        val parsed = parseOrderItemsSummary(order.itemsSummary)
        if (parsed.isEmpty()) return "${order.itemCount} $itemsWord"
        return parsed.joinToString(separator = " • ") { (prod, qty) ->
            "${prod.localizedName(isEnglish)} ×$qty"
        }
    }
}
