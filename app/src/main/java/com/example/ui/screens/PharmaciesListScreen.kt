package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.PharmacyCatalog
import com.example.data.model.Pharmacy
import com.example.data.model.PharmacyOpenFilter
import com.example.data.model.PharmacySchedule
import com.example.data.model.PharmacyScheduleFilter
import com.example.data.model.PharmacySortOption
import com.example.ui.components.BackCircleButton
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.PharmacyListCard
import com.example.ui.components.PharmacyScheduleFilterRow
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MintSoft
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDutyAmber
import com.example.ui.theme.StatusDutyBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PharmaciesListScreen(
    cartCount: Int,
    initialScheduleFilter: PharmacyScheduleFilter = PharmacyScheduleFilter.ALL,
    userCoordinates: Pair<Double, Double>? = null,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenMap: () -> Unit = {},
    onOpenPharmacy: (Pharmacy) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedScheduleFilter by rememberSaveable(initialScheduleFilter) {
        mutableStateOf(initialScheduleFilter)
    }
    var selectedOpenFilter by rememberSaveable { mutableStateOf(PharmacyOpenFilter.ALL) }
    var selectedSortOption by rememberSaveable { mutableStateOf(PharmacySortOption.NEAREST) }

    val filtered = remember(query, selectedScheduleFilter, selectedOpenFilter, selectedSortOption, userCoordinates) {
        val trimmed = query.trim()
        val matched = PharmacyCatalog.pharmacies.filter { pharmacy ->
            val scheduleMatch = when (selectedScheduleFilter) {
                PharmacyScheduleFilter.ALL -> true
                PharmacyScheduleFilter.ALWAYS_24H -> pharmacy.isAlways24h
                PharmacyScheduleFilter.DAY_DUTY -> pharmacy.schedule == PharmacySchedule.DAY_DUTY
            }
            val openMatch = selectedOpenFilter == PharmacyOpenFilter.ALL || pharmacy.openNow
            val queryMatch = trimmed.isBlank() ||
                pharmacy.nameAr.contains(trimmed, ignoreCase = true) ||
                pharmacy.nameEn.contains(trimmed, ignoreCase = true) ||
                pharmacy.areaAr.contains(trimmed, ignoreCase = true) ||
                pharmacy.areaEn.contains(trimmed, ignoreCase = true) ||
                pharmacy.addressAr.contains(trimmed, ignoreCase = true) ||
                pharmacy.addressEn.contains(trimmed, ignoreCase = true)
            scheduleMatch && openMatch && queryMatch
        }
        when (selectedSortOption) {
            PharmacySortOption.NEAREST -> matched.sortedBy { it.effectiveDistanceKm(userCoordinates) }
            PharmacySortOption.TOP_RATED -> matched.sortedByDescending { it.rating }
            PharmacySortOption.OPEN_24H_FIRST -> matched.sortedWith(
                compareByDescending<Pharmacy> { it.isAlways24h }
                    .thenByDescending { it.openNow }
                    .thenBy { it.effectiveDistanceKm(userCoordinates) }
            )
        }
    }
    val always24hPharmacies = filtered.filter { it.isAlways24h }
    val dayDutyPharmacies = filtered.filter { it.schedule == PharmacySchedule.DAY_DUTY }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(NeutralBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 600.dp
        val maxContentWidth = if (isWide) 860.dp else 600.dp

        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackCircleButton(onClick = onBack)
                Text(
                    text = strings.pharmaciesTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenMap,
                        shape = RoundedCornerShape(50),
                        color = MintSoft,
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pharmacies_open_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = strings.map.openMapViewCta,
                                tint = ForestGreen,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = strings.map.openMapViewCta,
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    HeaderCircleIconButton(
                        onClick = onOpenCart,
                        contentDescription = strings.cartTitle,
                        badgeCount = cartCount
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = strings.cartTitle,
                            tint = ForestGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = strings.searchProductsOrPharmacies,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pharmacies_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = strings.clearSearch,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = ForestGreen,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = strings.searchAction,
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PureWhite,
                        unfocusedContainerColor = PureWhite,
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .testTag("pharmacies_search_field")
                )
            }

            item {
                PharmacyScheduleFilterRow(
                    selected = selectedScheduleFilter,
                    onSelect = { selectedScheduleFilter = it }
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val openSelected = selectedOpenFilter == PharmacyOpenFilter.OPEN_NOW
                        FilterChip(
                            selected = openSelected,
                            onClick = {
                                selectedOpenFilter = if (openSelected) {
                                    PharmacyOpenFilter.ALL
                                } else {
                                    PharmacyOpenFilter.OPEN_NOW
                                }
                            },
                            shape = RoundedCornerShape(50),
                            label = { Text(strings.filterOpenNowLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintSoft,
                                selectedLabelColor = ForestGreen
                            ),
                            modifier = Modifier.testTag("filter_open_now_chip")
                        )
                    }
                    val sortChoices = listOf(
                        PharmacySortOption.NEAREST to strings.sortNearestLabel,
                        PharmacySortOption.TOP_RATED to strings.sortTopRatedLabel,
                        PharmacySortOption.OPEN_24H_FIRST to strings.sort24hFirstLabel
                    )
                    items(sortChoices) { (option, label) ->
                        FilterChip(
                            selected = selectedSortOption == option,
                            onClick = { selectedSortOption = option },
                            shape = RoundedCornerShape(50),
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = PureWhite
                            ),
                            modifier = Modifier.testTag("sort_${option.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StatusDutyBg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, StatusDutyAmber.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = StatusDutyAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.gardeAdvisory,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyFilterStateCard(
                        message = strings.noMatchingPharmacies,
                        resetTestTag = "pharmacies_reset_filters",
                        onResetFilters = {
                            query = ""
                            selectedScheduleFilter = PharmacyScheduleFilter.ALL
                            selectedOpenFilter = PharmacyOpenFilter.ALL
                            selectedSortOption = PharmacySortOption.NEAREST
                        }
                    )
                }
            }

            if (always24hPharmacies.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = strings.schedule24h,
                        actionLabel = null,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
                if (isWide) {
                    items(always24hPharmacies.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { pharmacy ->
                                PharmacyListCard(
                                    pharmacy = pharmacy,
                                    onClick = { onOpenPharmacy(pharmacy) },
                                    userCoordinates = userCoordinates,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(always24hPharmacies, key = { it.id }) { pharmacy ->
                        PharmacyListCard(
                            pharmacy = pharmacy,
                            onClick = { onOpenPharmacy(pharmacy) },
                            userCoordinates = userCoordinates,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }

            if (dayDutyPharmacies.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = strings.scheduleDayDuty,
                        actionLabel = null,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
                if (isWide) {
                    items(dayDutyPharmacies.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { pharmacy ->
                                PharmacyListCard(
                                    pharmacy = pharmacy,
                                    onClick = { onOpenPharmacy(pharmacy) },
                                    userCoordinates = userCoordinates,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(dayDutyPharmacies, key = { it.id }) { pharmacy ->
                        PharmacyListCard(
                            pharmacy = pharmacy,
                            onClick = { onOpenPharmacy(pharmacy) },
                            userCoordinates = userCoordinates,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
        }
    }
}
