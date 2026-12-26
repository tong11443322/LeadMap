package com.leadmap.app.presentation.leads

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.leadmap.app.domain.model.LeadStatus
import com.leadmap.app.domain.model.SavedLead
import com.leadmap.app.ui.components.EmptyStateView
import com.leadmap.app.ui.components.LeadStatusBadge
import com.leadmap.app.ui.components.ProviderBadge
import com.leadmap.app.ui.components.accentColor
import com.leadmap.app.ui.theme.LeadStatusClosedColor
import com.leadmap.app.ui.theme.LeadStatusContactedColor
import com.leadmap.app.ui.theme.LeadStatusNewColor
import com.leadmap.app.ui.util.IntentActions

@Composable
fun SavedLeadsScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToDiscover: () -> Unit,
    viewModel: SavedLeadsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SavedLeadsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is SavedLeadsEvent.ShareCsv -> {
                    val chooser = Intent.createChooser(event.intent, "ส่งออกไฟล์ CSV / Excel")
                    context.startActivity(chooser)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Lead ที่บันทึกไว้")
                        Text(
                            text = "ทั้งหมด ${uiState.allLeads.size} รายการ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::onExportCsv,
                        enabled = uiState.allLeads.isNotEmpty() && !uiState.isExporting
                    ) {
                        if (uiState.isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = "ส่งออก CSV/Excel")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.allLeads.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::onExportCsv,
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    text = { Text("Export CSV / Excel") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // KPI Pipeline Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PipelineStatCard(
                    label = LeadStatus.NEW.labelTh,
                    count = uiState.newCount,
                    accent = LeadStatusNewColor,
                    selected = uiState.selectedStatusFilter == LeadStatus.NEW,
                    onClick = {
                        viewModel.onStatusFilterSelected(
                            if (uiState.selectedStatusFilter == LeadStatus.NEW) null else LeadStatus.NEW
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                PipelineStatCard(
                    label = LeadStatus.CONTACTED.labelTh,
                    count = uiState.contactedCount,
                    accent = LeadStatusContactedColor,
                    selected = uiState.selectedStatusFilter == LeadStatus.CONTACTED,
                    onClick = {
                        viewModel.onStatusFilterSelected(
                            if (uiState.selectedStatusFilter == LeadStatus.CONTACTED) null else LeadStatus.CONTACTED
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                PipelineStatCard(
                    label = LeadStatus.CLOSED_WON.labelTh,
                    count = uiState.closedWonCount,
                    accent = LeadStatusClosedColor,
                    selected = uiState.selectedStatusFilter == LeadStatus.CLOSED_WON,
                    onClick = {
                        viewModel.onStatusFilterSelected(
                            if (uiState.selectedStatusFilter == LeadStatus.CLOSED_WON) null else LeadStatus.CLOSED_WON
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Search bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onQueryChanged,
                placeholder = { Text("ค้นหาชื่อธุรกิจ หมวดหมู่ หรือโน้ต...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "ล้าง")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Status filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedStatusFilter == null,
                    onClick = { viewModel.onStatusFilterSelected(null) },
                    label = { Text("ทั้งหมด (${uiState.allLeads.size})") }
                )
                LeadStatus.entries.forEach { status ->
                    FilterChip(
                        selected = uiState.selectedStatusFilter == status,
                        onClick = { viewModel.onStatusFilterSelected(status) },
                        label = { Text(status.labelTh) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (uiState.filteredLeads.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        title = if (uiState.allLeads.isEmpty()) {
                            "ยังไม่มีรายชื่อ Lead ที่บันทึกไว้"
                        } else {
                            "ไม่พบ Lead ตามตัวกรองนี้"
                        },
                        subtitle = if (uiState.allLeads.isEmpty()) {
                            "กลับไปที่หน้าแผนที่เพื่อค้นหาธุรกิจเป้าหมายและแตะบันทึกเป็น Lead ได้ทันที"
                        } else {
                            "ลองล้างคำค้นหาหรือเลือกดูสถานะทั้งหมด"
                        },
                        actionLabel = if (uiState.allLeads.isEmpty()) "ไปค้นหาบนแผนที่" else "แสดงทั้งหมด",
                        onAction = {
                            if (uiState.allLeads.isEmpty()) {
                                onNavigateToDiscover()
                            } else {
                                viewModel.onQueryChanged("")
                                viewModel.onStatusFilterSelected(null)
                            }
                        }
                    )
                }
            } else {
                Text(
                    text = "ปัดขวาเพื่อเลื่อนสถานะ • ปัดซ้ายเพื่อลบ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.filteredLeads, key = { it.place.id }) { lead ->
                        val nextStatus = when (lead.status) {
                            LeadStatus.NEW -> LeadStatus.CONTACTED
                            LeadStatus.CONTACTED -> LeadStatus.CLOSED_WON
                            LeadStatus.CLOSED_WON -> LeadStatus.NEW
                        }
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        viewModel.onUpdateLeadStatus(lead.place.id, nextStatus)
                                        false // Keep item in list after updating status
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        viewModel.onDeleteLead(lead)
                                        true
                                    }
                                    SwipeToDismissBoxValue.Settled -> false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val bgColor by animateColorAsState(
                                    targetValue = when (dismissState.targetValue) {
                                        SwipeToDismissBoxValue.StartToEnd -> nextStatus.accentColor().copy(alpha = 0.25f)
                                        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                                        SwipeToDismissBoxValue.Settled -> Color.Transparent
                                    },
                                    label = "swipeBg"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(bgColor)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                ) {
                                    if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = nextStatus.accentColor()
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "→ ${nextStatus.labelTh}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = nextStatus.accentColor()
                                            )
                                        }
                                    } else if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "ลบ Lead",
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        ) {
                            SavedLeadCard(
                                lead = lead,
                                onClick = { onNavigateToDetail(lead.place.id) },
                                onCall = { IntentActions.dialPhone(context, lead.place.phone) },
                                onChangeStatus = { viewModel.onUpdateLeadStatus(lead.place.id, it) },
                                onDelete = { viewModel.onDeleteLead(lead) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStatCard(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SavedLeadCard(
    lead: SavedLead,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onChangeStatus: (LeadStatus) -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = lead.place.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${lead.place.category} • ${lead.place.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!lead.place.phone.isNullOrBlank()) {
                        IconButton(onClick = onCall, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.Call,
                                contentDescription = "โทร",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "ตัวเลือกเพิ่มเติม")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            LeadStatus.entries.forEach { status ->
                                DropdownMenuItem(
                                    text = { Text("สถานะ: ${status.labelTh}") },
                                    trailingIcon = {
                                        if (status == lead.status) {
                                            Icon(Icons.Rounded.Check, contentDescription = null)
                                        }
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onChangeStatus(status)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "ลบออกจากรายการ",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LeadStatusBadge(status = lead.status)
                ProviderBadge(provider = lead.place.providerSource)
            }

            if (lead.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lead.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
