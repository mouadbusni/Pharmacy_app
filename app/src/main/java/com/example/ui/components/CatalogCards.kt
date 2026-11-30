package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PackagingStyle
import com.example.data.model.Pharmacy
import com.example.data.model.PharmacyStockStatus
import com.example.data.model.Product
import com.example.data.model.ResolvedProductOffer
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MintSoft
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusClosedBg
import com.example.ui.theme.StatusClosedRed
import com.example.ui.theme.StatusDutyAmber
import com.example.ui.theme.StatusDutyBg
import com.example.ui.theme.StatusOpenBg
import com.example.ui.theme.StatusOpenGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold

@Composable
fun ProductPackageArt(
    product: Product,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val drawableRes = when (product.packagingStyle) {
        PackagingStyle.DOLIPRANE_CRIMSON -> R.drawable.img_med_doliprane_1795642686983
        PackagingStyle.AUGMENTIN_TEAL -> R.drawable.img_med_augmentin_1795642687518
        PackagingStyle.DOLIGRIPPE_BLUE -> R.drawable.img_med_doligrippe_1795642688470
        PackagingStyle.GLUCOPHAGE_PURPLE -> R.drawable.img_med_glucophage_1795642711277
        PackagingStyle.VENTOLINE_SKY -> R.drawable.img_med_ventoline_1795642689541
        PackagingStyle.VITAC_CITRUS -> R.drawable.img_med_vitac_1795642689580
        PackagingStyle.VOLTAREN_AMBER -> R.drawable.img_med_voltaren_1795642713306
        PackagingStyle.LEVOTHYROX_ROSE -> R.drawable.img_med_levothyrox_1795642712902
        PackagingStyle.LOSEC_INDIGO -> R.drawable.img_med_omeprazole_1795642713391
        PackagingStyle.AUREOMYCINE_EMERALD -> R.drawable.img_med_aureomycine_1795642713154
        PackagingStyle.MAGNEB6_BLUE -> R.drawable.img_med_magneb6_1796012657060
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PureWhite)
            .border(1.dp, BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = product.localizedName(strings.isEnglish),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    stockStatus: PharmacyStockStatus? = null,
    resolvedOffer: ResolvedProductOffer? = null
) {
    val strings = LocalAppStrings.current
    val effectivePrice = resolvedOffer?.effectivePriceMad ?: product.priceUsd
    val effectiveOriginalPrice = resolvedOffer?.effectiveOriginalPriceMad ?: product.originalPriceUsd
    val effectiveDiscount = resolvedOffer?.effectiveDiscountPercent ?: product.discountPercent
    val hasDiscount = effectiveDiscount > 0 && (effectiveOriginalPrice ?: 0.0) > effectivePrice
    val effectivePackSize = resolvedOffer?.localizedPackSize(strings.isEnglish)
        ?.ifBlank { product.localizedPackSize(strings.isEnglish) }
        ?: product.localizedPackSize(strings.isEnglish)
    val effectiveStock = stockStatus ?: resolvedOffer?.stockStatus
    val isRestocking = effectiveStock == PharmacyStockStatus.RESTOCKING

    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.75f)),
        modifier = modifier.testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                ProductPackageArt(
                    product = product,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .minimumInteractiveComponentSize()
                        .testTag("fav_btn_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.94f),
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) strings.removeFavorite else strings.addFavorite,
                                tint = if (isFavorite) StatusClosedRed else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (product.requiresPrescription) StatusClosedBg else MintSoft,
                    border = BorderStroke(
                        0.8.dp,
                        if (product.requiresPrescription) StatusClosedRed.copy(alpha = 0.35f) else ForestGreen.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (product.requiresPrescription) strings.rxShort else strings.otcShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.requiresPrescription) StatusClosedRed else ForestGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (effectivePackSize.isNotBlank() || hasDiscount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (effectivePackSize.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeutralBackground,
                            border = BorderStroke(0.6.dp, BorderSubtle)
                        ) {
                            Text(
                                text = effectivePackSize,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (hasDiscount) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StatusDutyBg,
                            border = BorderStroke(0.6.dp, StatusDutyAmber.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "-$effectiveDiscount%",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusDutyAmber,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
            }

            Text(
                text = product.localizedName(strings.isEnglish),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (effectiveStock != null) {
                Spacer(modifier = Modifier.height(5.dp))
                val (stockBg, stockFg, stockText) = when (effectiveStock) {
                    PharmacyStockStatus.IN_STOCK -> Triple(StatusOpenBg, StatusOpenGreen, strings.inStockLabel)
                    PharmacyStockStatus.LOW_STOCK -> Triple(StatusDutyBg, StatusDutyAmber, strings.lowStockLabel)
                    PharmacyStockStatus.RESTOCKING -> Triple(StatusClosedBg, StatusClosedRed, strings.restockingLabel)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = stockBg
                ) {
                    Text(
                        text = stockText,
                        style = MaterialTheme.typography.labelSmall,
                        color = stockFg,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = strings.ratingLabel,
                            tint = WarmGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = product.rating.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.formatPrice(effectivePrice),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hasDiscount) ForestGreen else TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasDiscount && effectiveOriginalPrice != null) {
                        Text(
                            text = strings.formatPrice(effectiveOriginalPrice),
                            style = MaterialTheme.typography.labelSmall.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = onAddClick,
                        shape = CircleShape,
                        color = if (isRestocking) NeutralBackground else ForestGreen,
                        border = if (isRestocking) BorderStroke(1.dp, BorderSubtle) else null,
                        shadowElevation = if (isRestocking) 0.dp else 2.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("add_cart_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.addToCartShort,
                                tint = if (isRestocking) TextSecondary else PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PharmacyAvatarBadge(
    pharmacy: Pharmacy,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val accent = Color(pharmacy.accentColorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PureWhite)
            .border(1.5.dp, accent.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_pharmacy_cross),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}

@Composable
fun PharmacyListCard(
    pharmacy: Pharmacy,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    userCoordinates: Pair<Double, Double>? = null
) {
    val strings = LocalAppStrings.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.75f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pharmacy_card_${pharmacy.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                PharmacyAvatarBadge(pharmacy = pharmacy, size = 54.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = pharmacy.localizedName(strings.isEnglish),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${pharmacy.localizedArea(strings.isEnglish)} • ${pharmacy.formattedDistance(userCoordinates, strings.isEnglish)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pharmacy.localizedAddress(strings.isEnglish),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val badgeBg = when {
                        !pharmacy.openNow -> StatusClosedBg
                        pharmacy.isAlways24h -> StatusOpenBg
                        else -> StatusDutyBg
                    }
                    val badgeFg = when {
                        !pharmacy.openNow -> StatusClosedRed
                        pharmacy.isAlways24h -> StatusOpenGreen
                        else -> StatusDutyAmber
                    }
                    val badgeLabel = when {
                        !pharmacy.openNow -> strings.closedNow
                        pharmacy.isAlways24h -> strings.schedule24h
                        else -> strings.scheduleDayDuty
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = "• $badgeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = strings.ratingLabel,
                                tint = WarmGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = pharmacy.rating.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MintSoft
            ) {
                Text(
                    text = pharmacy.localizedDeliveryTime(strings.isEnglish),
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
