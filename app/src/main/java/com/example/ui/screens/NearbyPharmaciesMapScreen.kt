package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.catalog.PharmacyCatalog
import com.example.data.location.DeviceLocationProvider
import com.example.data.model.Pharmacy
import com.example.data.model.PharmacyScheduleFilter
import com.example.ui.components.BackCircleButton
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.PharmacyAvatarBadge
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MintSoft
import com.example.ui.theme.MintTeal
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
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

@Composable
fun NearbyPharmaciesMapScreen(
    activePharmacy: Pharmacy,
    userCoordinates: Pair<Double, Double>?,
    cartCount: Int,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenPharmacy: (Pharmacy) -> Unit,
    onUpdateUserCoordinates: (Double, Double) -> Unit,
    onSelectPharmacyForFasterDelivery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(DeviceLocationProvider.hasLocationPermission(context))
    }
    var isLocating by remember { mutableStateOf(false) }
    var onlyOpenNow by rememberSaveable { mutableStateOf(true) }
    var scheduleFilter by rememberSaveable { mutableStateOf(PharmacyScheduleFilter.ALL) }

    val refreshLocation: () -> Unit = {
        coroutineScope.launch {
            isLocating = true
            val coords = DeviceLocationProvider.fetchCurrentCoordinates(context)
            if (coords != null) {
                onUpdateUserCoordinates(coords.first, coords.second)
            }
            isLocating = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        hasLocationPermission = granted
        if (granted) {
            refreshLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (DeviceLocationProvider.hasLocationPermission(context) && userCoordinates == null) {
            hasLocationPermission = true
            refreshLocation()
        }
    }

    val referenceCenter = userCoordinates
        ?: (PharmacyCatalog.DEFAULT_CASABLANCA_LAT to PharmacyCatalog.DEFAULT_CASABLANCA_LON)

    val sortedPharmacies = remember(userCoordinates, onlyOpenNow, scheduleFilter) {
        val base = PharmacyCatalog.pharmacies.filter { pharmacy ->
            val openMatch = !onlyOpenNow || pharmacy.openNow
            val scheduleMatch = when (scheduleFilter) {
                PharmacyScheduleFilter.ALL -> true
                PharmacyScheduleFilter.ALWAYS_24H -> pharmacy.isAlways24h
                PharmacyScheduleFilter.DAY_DUTY -> !pharmacy.isAlways24h
            }
            openMatch && scheduleMatch
        }.ifEmpty { PharmacyCatalog.pharmacies }
        PharmacyCatalog.sortedByDistanceFrom(userCoordinates, base)
    }

    val closestOpenPharmacy = remember(userCoordinates, scheduleFilter) {
        PharmacyCatalog.closestOpenPharmacy(
            userCoordinates = userCoordinates,
            only24h = scheduleFilter == PharmacyScheduleFilter.ALWAYS_24H
        )
    }

    var focusedPharmacyId by rememberSaveable {
        mutableStateOf(closestOpenPharmacy.id)
    }
    val focusedPharmacy = sortedPharmacies.firstOrNull { it.id == focusedPharmacyId }
        ?: closestOpenPharmacy

    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val hasMapsApiKey = remember {
        BuildConfig.MAPS_API_KEY.isNotBlank() &&
            BuildConfig.MAPS_API_KEY != "MAPS_API_KEY_DEFAULT_VALUE"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(NeutralBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 600.dp
        val maxContentWidth = if (isWide) 920.dp else 600.dp

        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxSize()
        ) {
            // Pinned Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackCircleButton(onClick = onBack)
                Text(
                    text = strings.map.nearbyMapTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (hasLocationPermission) {
                                refreshLocation()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MintSoft,
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_locate_me_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = ForestGreen
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = strings.map.useMyLocation,
                                    tint = ForestGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (isLocating) strings.map.locatingUser else strings.map.useMyLocation,
                                style = MaterialTheme.typography.labelMedium,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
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

            // Filter & Select Closest row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                item(key = "closest_quick_btn") {
                    Surface(
                        onClick = {
                            focusedPharmacyId = closestOpenPharmacy.id
                        },
                        shape = RoundedCornerShape(50),
                        color = ForestGreen,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_select_closest_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.map.selectClosestFastestBtn,
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item(key = "map_filter_open") {
                    FilterChip(
                        selected = onlyOpenNow,
                        onClick = { onlyOpenNow = !onlyOpenNow },
                        shape = RoundedCornerShape(50),
                        label = { Text(strings.filterOpenNowLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintSoft,
                            selectedLabelColor = ForestGreen
                        ),
                        modifier = Modifier.testTag("map_filter_open_chip")
                    )
                }
                item(key = "map_filter_24h") {
                    val is24h = scheduleFilter == PharmacyScheduleFilter.ALWAYS_24H
                    FilterChip(
                        selected = is24h,
                        onClick = {
                            scheduleFilter = if (is24h) {
                                PharmacyScheduleFilter.ALL
                            } else {
                                PharmacyScheduleFilter.ALWAYS_24H
                            }
                        },
                        shape = RoundedCornerShape(50),
                        label = { Text(strings.schedule24h) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintSoft,
                            selectedLabelColor = ForestGreen
                        ),
                        modifier = Modifier.testTag("map_filter_24h_chip")
                    )
                }
            }

            // Location hint pill when permission not granted yet
            if (!hasLocationPermission) {
                Surface(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MintSoft,
                    border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp)
                        .testTag("map_enable_location_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.map.locationPermissionHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestGreen
                        ) {
                            Text(
                                text = strings.map.enableLocationBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Map Viewport + Nearest Quick Strip + Selected Pharmacy Overlay Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                if (!isRobolectric && hasMapsApiKey) {
                    GoogleMapViewport(
                        pharmacies = sortedPharmacies,
                        focusedPharmacy = focusedPharmacy,
                        closestPharmacyId = closestOpenPharmacy.id,
                        userCoordinates = userCoordinates,
                        hasLocationPermission = hasLocationPermission,
                        onSelectMarker = { focusedPharmacyId = it.id }
                    )
                } else {
                    InteractiveFallbackRadarCanvas(
                        pharmacies = sortedPharmacies.take(6),
                        focusedPharmacy = focusedPharmacy,
                        closestPharmacyId = closestOpenPharmacy.id,
                        userCoordinates = userCoordinates,
                        hasMapsApiKey = hasMapsApiKey,
                        onSelectPharmacy = { focusedPharmacyId = it.id }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Nearby Quick-Pick Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedPharmacies.take(6), key = { it.id }) { pharmacy ->
                    val isFocused = pharmacy.id == focusedPharmacy.id
                    val isClosest = pharmacy.id == closestOpenPharmacy.id
                    Surface(
                        onClick = { focusedPharmacyId = pharmacy.id },
                        shape = RoundedCornerShape(50),
                        color = if (isFocused) ForestGreen else PureWhite,
                        border = BorderStroke(
                            width = if (isFocused || isClosest) 1.5.dp else 1.dp,
                            color = if (isFocused) ForestGreen else if (isClosest) MintTeal else BorderSubtle
                        ),
                        shadowElevation = if (isFocused) 3.dp else 1.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_nearby_chip_${pharmacy.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isClosest) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = if (isFocused) WarmGold else ForestGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = pharmacy.localizedName(strings.isEnglish)
                                    .substringBefore(" ("),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isFocused) PureWhite else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "• ${pharmacy.formattedDistance(userCoordinates, strings.isEnglish)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFocused) PureWhite.copy(alpha = 0.88f) else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected / Closest Pharmacy Action Card
            FocusedPharmacyBottomCard(
                pharmacy = focusedPharmacy,
                isClosest = focusedPharmacy.id == closestOpenPharmacy.id,
                isActive = focusedPharmacy.id == activePharmacy.id,
                userCoordinates = userCoordinates ?: referenceCenter,
                displayUserCoordinates = userCoordinates,
                onSelectForFastDelivery = {
                    onSelectPharmacyForFasterDelivery(focusedPharmacy.id)
                    onBack()
                },
                onOpenPharmacy = { onOpenPharmacy(focusedPharmacy) },
                onDirections = {
                    val coordsQuery = focusedPharmacy.geoCoordinatesQuery()
                    val encodedLabel = Uri.encode(focusedPharmacy.localizedName(strings.isEnglish))
                    val geoIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("geo:$coordsQuery?q=$coordsQuery($encodedLabel)")
                    )
                    val webIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/?api=1&query=$coordsQuery")
                    )
                    val opened = runCatching { context.startActivity(geoIntent) }.isSuccess ||
                        runCatching { context.startActivity(webIntent) }.isSuccess
                    if (!opened) {
                        Toast.makeText(context, strings.mapsUnavailableToast, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun GoogleMapViewport(
    pharmacies: List<Pharmacy>,
    focusedPharmacy: Pharmacy,
    closestPharmacyId: String,
    userCoordinates: Pair<Double, Double>?,
    hasLocationPermission: Boolean,
    onSelectMarker: (Pharmacy) -> Unit
) {
    val strings = LocalAppStrings.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(focusedPharmacy.latitude, focusedPharmacy.longitude),
            13.2f
        )
    }

    LaunchedEffect(focusedPharmacy.id, userCoordinates) {
        val target = LatLng(focusedPharmacy.latitude, focusedPharmacy.longitude)
        runCatching {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(target, 13.8f),
                durationMs = 450
            )
        }
    }

    GoogleMap(
        modifier = Modifier
            .fillMaxSize()
            .testTag("google_map_canvas"),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = true,
            mapToolbarEnabled = false
        )
    ) {
        if (userCoordinates != null) {
            Circle(
                center = LatLng(userCoordinates.first, userCoordinates.second),
                radius = 1200.0,
                fillColor = MintTeal.copy(alpha = 0.14f),
                strokeColor = ForestGreen.copy(alpha = 0.55f),
                strokeWidth = 3f
            )
        }

        pharmacies.forEach { pharmacy ->
            val isFocused = pharmacy.id == focusedPharmacy.id
            val isClosest = pharmacy.id == closestPharmacyId
            val markerState = remember(pharmacy.id) {
                MarkerState(position = LatLng(pharmacy.latitude, pharmacy.longitude))
            }
            val hue = when {
                isFocused || isClosest -> BitmapDescriptorFactory.HUE_GREEN
                !pharmacy.openNow -> BitmapDescriptorFactory.HUE_RED
                pharmacy.isAlways24h -> BitmapDescriptorFactory.HUE_AZURE
                else -> BitmapDescriptorFactory.HUE_ORANGE
            }
            val descriptor = runCatching { BitmapDescriptorFactory.defaultMarker(hue) }.getOrNull()
            val eta = pharmacy.estimatedFasterEtaMinutes(userCoordinates)
            val snippet = "${pharmacy.formattedDistance(userCoordinates, strings.isEnglish)} • ~$eta ${strings.map.minutesSuffix}"

            Marker(
                state = markerState,
                title = pharmacy.localizedName(strings.isEnglish),
                snippet = snippet,
                icon = descriptor,
                onClick = {
                    onSelectMarker(pharmacy)
                    false
                }
            )
        }
    }
}

@Composable
private fun InteractiveFallbackRadarCanvas(
    pharmacies: List<Pharmacy>,
    focusedPharmacy: Pharmacy,
    closestPharmacyId: String,
    userCoordinates: Pair<Double, Double>?,
    hasMapsApiKey: Boolean,
    onSelectPharmacy: (Pharmacy) -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ForestGreenDark.copy(alpha = 0.94f),
                        ForestGreen.copy(alpha = 0.88f)
                    )
                )
            )
            .padding(16.dp)
            .testTag("map_fallback_radar_view")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.24f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalPharmacy,
                            contentDescription = null,
                            tint = MintSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasMapsApiKey) {
                                strings.map.nearbyMapTitle
                            } else {
                                strings.map.mapApiKeyMissingTitle
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!hasMapsApiKey) {
                        Text(
                            text = strings.map.mapApiKeyMissingBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pharmacies.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { pharmacy ->
                            val isSelected = pharmacy.id == focusedPharmacy.id
                            val isClosest = pharmacy.id == closestPharmacyId
                            Surface(
                                onClick = { onSelectPharmacy(pharmacy) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) PureWhite else PureWhite.copy(alpha = 0.15f),
                                border = BorderStroke(
                                    width = if (isSelected || isClosest) 1.5.dp else 1.dp,
                                    color = if (isSelected) WarmGold else PureWhite.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_pin_card_${pharmacy.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isClosest) Icons.Filled.Bolt else Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = if (isSelected) ForestGreen else MintSoft,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = pharmacy.localizedName(strings.isEnglish)
                                                .substringBefore(" ("),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) TextPrimary else PureWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = pharmacy.formattedDistance(userCoordinates, strings.isEnglish),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) ForestGreen else PureWhite.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedPharmacyBottomCard(
    pharmacy: Pharmacy,
    isClosest: Boolean,
    isActive: Boolean,
    userCoordinates: Pair<Double, Double>,
    displayUserCoordinates: Pair<Double, Double>?,
    onSelectForFastDelivery: () -> Unit,
    onOpenPharmacy: () -> Unit,
    onDirections: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val etaMinutes = pharmacy.estimatedFasterEtaMinutes(userCoordinates)
    val distanceLabel = pharmacy.formattedDistance(displayUserCoordinates, strings.isEnglish)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(
            width = if (isClosest || isActive) 1.5.dp else 1.dp,
            color = if (isClosest || isActive) ForestGreen else BorderSubtle
        ),
        modifier = modifier.testTag("map_selected_pharmacy_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isClosest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MintSoft,
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.map.closestPharmacyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StatusOpenBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = StatusOpenGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.map.activeForDeliveryBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusOpenGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                val statusBg = when {
                    !pharmacy.openNow -> StatusClosedBg
                    pharmacy.isAlways24h -> StatusOpenBg
                    else -> StatusDutyBg
                }
                val statusFg = when {
                    !pharmacy.openNow -> StatusClosedRed
                    pharmacy.isAlways24h -> StatusOpenGreen
                    else -> StatusDutyAmber
                }
                val statusLabel = when {
                    !pharmacy.openNow -> strings.closedNow
                    pharmacy.isAlways24h -> strings.schedule24h
                    else -> strings.scheduleDayDuty
                }
                Surface(shape = RoundedCornerShape(50), color = statusBg) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PharmacyAvatarBadge(pharmacy = pharmacy, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pharmacy.localizedName(strings.isEnglish),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pharmacy.localizedArea(strings.isEnglish)} • $distanceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.map.fasterEtaPrefix} $etaMinutes ${strings.map.minutesSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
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
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onSelectForFastDelivery,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("map_confirm_fastest_pharmacy_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.map.selectForFasterDeliveryBtn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPharmacy,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("map_view_store_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storefront,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.map.viewPharmacyStoreCta,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onDirections,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("map_directions_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Directions,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.getDirectionsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
