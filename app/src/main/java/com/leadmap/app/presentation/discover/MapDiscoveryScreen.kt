package com.leadmap.app.presentation.discover

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.model.SearchFilters
import com.leadmap.app.domain.util.GeoMath
import com.leadmap.app.ui.components.EmptyStateView
import com.leadmap.app.ui.components.InteractiveMapCanvas
import com.leadmap.app.ui.components.OpenStatusPill
import com.leadmap.app.ui.components.PlaceListSkeleton
import com.leadmap.app.ui.components.ProviderBadge
import com.leadmap.app.ui.components.RatingRow
import com.leadmap.app.ui.components.SavedBadge

@Composable
fun MapDiscoveryScreen(
    isExpanded: Boolean,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: MapDiscoveryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is MapDiscoveryEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (isExpanded) {
        ExpandedDiscoveryLayout(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel,
            onNavigateToDetail = onNavigateToDetail,
            onNavigateToSettings = onNavigateToSettings
        )
    } else {
        CompactDiscoveryLayout(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel,
            onNavigateToDetail = onNavigateToDetail,
            onNavigateToSettings = onNavigateToSettings
        )
    }
}

@Composable
private fun CompactDiscoveryLayout(
    uiState: MapDiscoveryUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: MapDiscoveryViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        sheetPeekHeight = 228.dp,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        sheetTonalElevation = 3.dp,
        sheetContent = {
            PlacesSheetContent(
                uiState = uiState,
                onPlaceClick = { viewModel.onPlaceSelected(it) },
                onOpenDetail = { onNavigateToDetail(it.id) },
                onToggleSave = viewModel::onQuickToggleSaveLead,
                onResetFilters = viewModel::onResetFilters,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            InteractiveMapCanvas(
                places = uiState.places,
                selectedPlace = uiState.selectedPlace,
                savedLeadIds = uiState.savedLeadIds,
                provider = uiState.activeProvider,
                apiKey = uiState.activeApiKey,
                centerLat = uiState.filters.centerLat,
                centerLng = uiState.filters.centerLng,
                radiusKm = uiState.filters.radiusKm,
                routePreview = uiState.routePreview,
                onPlaceClick = { viewModel.onPlaceSelected(it) },
                onRecenter = viewModel::onRecenterCenter
            )

            FloatingSearchHeader(
                uiState = uiState,
                onQueryChange = viewModel::onQueryChanged,
                onSubmitSearch = viewModel::onSubmitSearch,
                onClearQuery = viewModel::onClearQuery,
                onCategorySelected = viewModel::onCategorySelected,
                onRadiusSelected = viewModel::onRadiusSelected,
                onToggleOpenNow = viewModel::onToggleOpenNow,
                onQuickSwitchProvider = viewModel::onQuickSwitchProvider,
                onNavigateToSettings = onNavigateToSettings,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(WindowInsets.statusBars.asPaddingValues())
                    .padding(top = 8.dp)
            )
        }
    }

    // Modal Bottom Sheet preview when a business pin is tapped
    val previewPlace = uiState.selectedPlace
    if (uiState.isPreviewSheetOpen && previewPlace != null) {
        val modalState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissPreview,
            sheetState = modalState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            PlacePreviewModalBody(
                place = previewPlace,
                centerLat = uiState.filters.centerLat,
                centerLng = uiState.filters.centerLng,
                isSaved = previewPlace.id in uiState.savedLeadIds,
                onOpenDetail = {
                    viewModel.onDismissPreview()
                    onNavigateToDetail(previewPlace.id)
                },
                onDirections = {
                    viewModel.onRequestDirections(previewPlace)
                    viewModel.onDismissPreview()
                },
                onToggleSave = { viewModel.onQuickToggleSaveLead(previewPlace) }
            )
        }
    }
}

@Composable
private fun ExpandedDiscoveryLayout(
    uiState: MapDiscoveryUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: MapDiscoveryViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Side panel for tablet/landscape adaptive layout
            Surface(
                modifier = Modifier
                    .width(380.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(WindowInsets.statusBars.asPaddingValues())
                        .padding(top = 8.dp)
                ) {
                    FloatingSearchHeader(
                        uiState = uiState,
                        onQueryChange = viewModel::onQueryChanged,
                        onSubmitSearch = viewModel::onSubmitSearch,
                        onClearQuery = viewModel::onClearQuery,
                        onCategorySelected = viewModel::onCategorySelected,
                        onRadiusSelected = viewModel::onRadiusSelected,
                        onToggleOpenNow = viewModel::onToggleOpenNow,
                        onQuickSwitchProvider = viewModel::onQuickSwitchProvider,
                        onNavigateToSettings = onNavigateToSettings
                    )
                    Spacer(Modifier.height(8.dp))
                    PlacesSheetContent(
                        uiState = uiState,
                        onPlaceClick = { viewModel.onPlaceSelected(it) },
                        onOpenDetail = { onNavigateToDetail(it.id) },
                        onToggleSave = viewModel::onQuickToggleSaveLead,
                        onResetFilters = viewModel::onResetFilters,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                InteractiveMapCanvas(
                    places = uiState.places,
                    selectedPlace = uiState.selectedPlace,
                    savedLeadIds = uiState.savedLeadIds,
                    provider = uiState.activeProvider,
                    apiKey = uiState.activeApiKey,
                    centerLat = uiState.filters.centerLat,
                    centerLng = uiState.filters.centerLng,
                    radiusKm = uiState.filters.radiusKm,
                    routePreview = uiState.routePreview,
                    onPlaceClick = { viewModel.onPlaceSelected(it) },
                    onRecenter = viewModel::onRecenterCenter
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
private fun FloatingSearchHeader(
    uiState: MapDiscoveryUiState,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onRadiusSelected: (Int) -> Unit,
    onToggleOpenNow: () -> Unit,
    onQuickSwitchProvider: (ProviderType) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var showProviderMenu by remember { mutableStateOf(false) }
    var showRadiusMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Floating Pill Search Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 6.dp,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.filters.query.isEmpty()) {
                        Text(
                            text = "ค้นหาธุรกิจ คาเฟ่ คลินิก หรือย่าน...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = uiState.filters.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            onSubmitSearch()
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                AnimatedVisibility(
                    visible = uiState.filters.query.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    IconButton(onClick = onClearQuery, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ล้างคำค้นหา",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Provider Switcher pill button
                Box {
                    Surface(
                        onClick = { showProviderMenu = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "สลับผู้ให้บริการแผนที่",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = uiState.activeProvider.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showProviderMenu,
                        onDismissRequest = { showProviderMenu = false }
                    ) {
                        ProviderType.entries.forEach { provider ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = provider.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (provider == uiState.activeProvider) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = if (provider.requiresApiKey) "ต้องใช้ API Key" else "ฟรี ไม่ต้องใช้คีย์",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (provider == uiState.activeProvider) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    showProviderMenu = false
                                    onQuickSwitchProvider(provider)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "จัดการ API Key & ตั้งค่า...",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showProviderMenu = false
                                onNavigateToSettings()
                            }
                        )
                    }
                }
            }
        }

        // Horizontally scrollable Filter Chips (Radius, Open Now, Categories)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Distance chip dropdown
            Box {
                FilterChip(
                    selected = uiState.filters.radiusKm != 5,
                    onClick = { showRadiusMenu = true },
                    label = { Text("รัศมี ${uiState.filters.radiusKm} กม.") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
                    )
                )
                DropdownMenu(
                    expanded = showRadiusMenu,
                    onDismissRequest = { showRadiusMenu = false }
                ) {
                    SearchFilters.RADIUS_OPTIONS.forEach { km ->
                        DropdownMenuItem(
                            text = { Text("ภายใน $km กม.") },
                            trailingIcon = {
                                if (km == uiState.filters.radiusKm) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            },
                            onClick = {
                                showRadiusMenu = false
                                onRadiusSelected(km)
                            }
                        )
                    }
                }
            }

            // Open Now filter chip
            FilterChip(
                selected = uiState.filters.openNowOnly,
                onClick = onToggleOpenNow,
                label = { Text("เปิดอยู่ตอนนี้") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
                )
            )

            // Category chips
            SearchFilters.CATEGORIES.forEach { category ->
                val selected = uiState.filters.category == category
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
                    )
                )
            }
        }
    }
}

@Composable
private fun PlacesSheetContent(
    uiState: MapDiscoveryUiState,
    onPlaceClick: (NormalizedPlace) -> Unit,
    onOpenDetail: (NormalizedPlace) -> Unit,
    onToggleSave: (NormalizedPlace) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (uiState.isLoading) "กำลังค้นหาธุรกิจ..." else "พบ ${uiState.places.size} ธุรกิจในพื้นที่",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        append("แหล่งข้อมูล: ${uiState.activeProvider.displayName}")
                        if (uiState.fromCache) append(" (แคชออฟไลน์)")
                        else if (uiState.usedSampleData) append(" (ข้อมูลตัวอย่าง)")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ProviderBadge(provider = uiState.activeProvider)
        }

        AnimatedVisibility(visible = !uiState.noticeBanner.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = uiState.noticeBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        when {
            uiState.isLoading -> {
                PlaceListSkeleton(itemCount = 4)
            }
            uiState.places.isEmpty() -> {
                EmptyStateView(
                    title = "ไม่พบธุรกิจตามเงื่อนไขที่เลือก",
                    subtitle = "ลองขยายรัศมีการค้นหา ปิดตัวกรอง \"เปิดอยู่ตอนนี้\" หรือเปลี่ยนคำค้นหาใหม่",
                    actionLabel = "ล้างตัวกรองทั้งหมด",
                    onAction = onResetFilters
                )
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(uiState.places, key = { it.id }) { place ->
                        val distance = GeoMath.distanceMeters(
                            uiState.filters.centerLat,
                            uiState.filters.centerLng,
                            place.lat,
                            place.lng
                        )
                        BusinessListCard(
                            place = place,
                            distanceText = GeoMath.formatDistance(distance),
                            isSelected = uiState.selectedPlace?.id == place.id,
                            isSaved = place.id in uiState.savedLeadIds,
                            onCardClick = { onOpenDetail(place) },
                            onFocusMap = { onPlaceClick(place) },
                            onToggleSave = { onToggleSave(place) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessListCard(
    place: NormalizedPlace,
    distanceText: String,
    isSelected: Boolean,
    isSaved: Boolean,
    onCardClick: () -> Unit,
    onFocusMap: () -> Unit,
    onToggleSave: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = MaterialTheme.shapes.medium,
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onFocusMap),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${place.category} • $distanceText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpenStatusPill(status = place.openStatus)
                    RatingRow(rating = place.rating, reviewCount = place.reviewCount)
                    if (isSaved) SavedBadge()
                }
            }

            IconButton(onClick = onToggleSave) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "ลบ Lead" else "บันทึก Lead",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlacePreviewModalBody(
    place: NormalizedPlace,
    centerLat: Double,
    centerLng: Double,
    isSaved: Boolean,
    onOpenDetail: () -> Unit,
    onDirections: () -> Unit,
    onToggleSave: () -> Unit
) {
    val dist = GeoMath.formatDistance(
        GeoMath.distanceMeters(centerLat, centerLng, place.lat, place.lng)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProviderBadge(provider = place.providerSource)
                OpenStatusPill(status = place.openStatus)
                if (isSaved) SavedBadge()
            }
            Text(
                text = dist,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = place.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = place.category,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            RatingRow(rating = place.rating, reviewCount = place.reviewCount)
            Text(
                text = place.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenDetail,
                modifier = Modifier.weight(1f)
            ) {
                Text("ดูรายละเอียด")
            }
            OutlinedButton(
                onClick = onDirections,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("เส้นทาง")
            }
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSaved) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "บันทึก Lead",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
