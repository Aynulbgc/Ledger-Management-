package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CategoryFilter
import com.example.model.LedgerRecord
import com.example.model.LedgerStatus
import com.example.model.LedgerType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SheetLedgerThemeExtras
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LedgerScreen(
    uiState: LedgerUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (CategoryFilter) -> Unit,
    onToggleShowSettled: () -> Unit,
    onOpenAdd: () -> Unit,
    onOpenEdit: (LedgerRecord) -> Unit,
    onMarkSettled: (LedgerRecord) -> Unit,
) {
    val ledgerColors = SheetLedgerThemeExtras.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Column {
                        Text(
                            text = "Sheet Ledger",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        val modeLabel = if (uiState.isWriteEnabled) "Read & Write" else "Live Sheet"
                        Text(
                            text = "Tab: ${uiState.config.sheetName} • $modeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = ledgerColors.emeraldBright,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_button"),
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = ledgerColors.emeraldBright,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh ledger",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Google Sheet Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.isWriteEnabled) {
                ExtendedFloatingActionButton(
                    onClick = onOpenAdd,
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                        )
                    },
                    text = {
                        Text(
                            text = "Add Record",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    containerColor = ledgerColors.emerald,
                    contentColor = Color(0xFF022C22),
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("add_record_fab"),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
            ) {
                if (uiState.isLoading && uiState.records.isNotEmpty()) {
                    LinearProgressIndicator(
                        color = ledgerColors.emeraldBright,
                        trackColor = ledgerColors.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = if (uiState.isWriteEnabled) 104.dp else 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "dashboard") {
                        DashboardSection(summary = uiState.summary)
                    }

                    if (!uiState.errorMessage.isNullOrBlank()) {
                        item(key = "error_banner") {
                            Surface(
                                color = ledgerColors.roseContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, ledgerColors.roseBorder),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ledgerColors.roseBright,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = onRefresh,
                                            border = BorderStroke(1.dp, ledgerColors.roseBorder),
                                            modifier = Modifier.height(40.dp),
                                        ) {
                                            Text("Retry", color = ledgerColors.roseBright)
                                        }
                                        TextButton(
                                            onClick = onOpenSettings,
                                            modifier = Modifier.height(40.dp),
                                        ) {
                                            Text("Sheet Settings", color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    stickyHeader(key = "sticky_search_filters") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchChanged,
                                placeholder = {
                                    Text("Search customer code or name…")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchChanged("") },
                                            modifier = Modifier.testTag("clear_search_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Clear search",
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ledgerColors.cardSurface,
                                    unfocusedContainerColor = ledgerColors.cardSurface,
                                    focusedBorderColor = ledgerColors.emerald,
                                    unfocusedBorderColor = ledgerColors.borderSubtle,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input"),
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item(key = "settled_toggle") {
                                    FilterChip(
                                        selected = uiState.showSettled,
                                        onClick = onToggleShowSettled,
                                        label = {
                                            Text(
                                                if (uiState.showSettled) "Showing Settled" else "Show Settled"
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (uiState.showSettled) {
                                                    Icons.Filled.Visibility
                                                } else {
                                                    Icons.Filled.VisibilityOff
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ledgerColors.skyContainer,
                                            selectedLabelColor = ledgerColors.sky,
                                            selectedLeadingIconColor = ledgerColors.sky,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("toggle_settled_chip"),
                                    )
                                }

                                items(
                                    items = CategoryFilter.entries,
                                    key = { it.name },
                                ) { category ->
                                    val selected = uiState.selectedCategory == category
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectCategory(category) },
                                        label = { Text(category.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ledgerColors.emeraldContainer,
                                            selectedLabelColor = ledgerColors.emeraldBright,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("filter_chip_${category.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.isLoading && uiState.records.isEmpty()) {
                        item(key = "initial_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CircularProgressIndicator(color = ledgerColors.emeraldBright)
                                    Text(
                                        text = "Loading Ledger from Google Sheet…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else if (uiState.filteredRecords.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyLedgerCard(
                                hasAnyRecords = uiState.records.isNotEmpty(),
                                isWriteEnabled = uiState.isWriteEnabled,
                                onOpenAdd = onOpenAdd,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                    } else {
                        items(
                            items = uiState.filteredRecords,
                            key = { "${it.rowIndex}_${it.customerCode}_${it.date}" },
                        ) { record ->
                            LedgerRecordCard(
                                record = record,
                                isWriteEnabled = uiState.isWriteEnabled,
                                isSettling = uiState.settlingRowIndex == record.rowIndex,
                                onEdit = { onOpenEdit(record) },
                                onMarkSettled = { onMarkSettled(record) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerRecordCard(
    record: LedgerRecord,
    isWriteEnabled: Boolean,
    isSettling: Boolean,
    onEdit: () -> Unit,
    onMarkSettled: () -> Unit,
) {
    val ledgerColors = SheetLedgerThemeExtras.colors
    val isPayable = record.type == LedgerType.PAYABLE
    val isSettled = record.status == LedgerStatus.SETTLED
    val amountColor = when {
        isSettled -> MaterialTheme.colorScheme.onSurfaceVariant
        isPayable -> ledgerColors.roseBright
        else -> ledgerColors.emeraldBright
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_card_${record.rowIndex}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isSettled) {
                MaterialTheme.colorScheme.surface
            } else {
                ledgerColors.cardSurface
            }
        ),
        border = BorderStroke(1.dp, ledgerColors.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = record.customerName.ifBlank { "Unnamed Party" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSettled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (record.customerCode.isNotBlank()) {
                            Surface(
                                color = ledgerColors.elevatedSurface,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = record.customerCode,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Surface(
                            color = if (isPayable) ledgerColors.roseContainer else ledgerColors.emeraldContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = record.account.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPayable) ledgerColors.roseBright else ledgerColors.emeraldBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatBdt(record.payableAmount),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor,
                    )
                    Text(
                        text = record.type.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = record.date,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AgingBadge(ageDays = record.age, isSettled = isSettled)
                }

                Surface(
                    color = if (isSettled) ledgerColors.elevatedSurface else ledgerColors.skyContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = record.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSettled) MaterialTheme.colorScheme.onSurfaceVariant else ledgerColors.sky,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            if (isWriteEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        border = BorderStroke(1.dp, ledgerColors.borderSubtle),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("edit_button_${record.rowIndex}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }

                    if (!isSettled) {
                        Button(
                            onClick = onMarkSettled,
                            enabled = !isSettling,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ledgerColors.emeraldContainer,
                                contentColor = ledgerColors.emeraldBright,
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(46.dp)
                                .testTag("settle_button_${record.rowIndex}"),
                        ) {
                            if (isSettling) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ledgerColors.emeraldBright,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Settling…")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark Settled")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgingBadge(ageDays: Int, isSettled: Boolean) {
    val ledgerColors = SheetLedgerThemeExtras.colors
    val (bg, fg, label) = when {
        isSettled -> Triple(
            ledgerColors.elevatedSurface,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "${ageDays}d",
        )
        ageDays >= 60 -> Triple(
            ledgerColors.roseContainer,
            ledgerColors.roseBright,
            "${ageDays}d • 60+",
        )
        ageDays >= 30 -> Triple(
            ledgerColors.amberContainer,
            ledgerColors.amberBright,
            "${ageDays}d • 30+",
        )
        else -> Triple(
            ledgerColors.elevatedSurface,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "${ageDays}d",
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun EmptyLedgerCard(
    hasAnyRecords: Boolean,
    isWriteEnabled: Boolean,
    onOpenAdd: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ledgerColors = SheetLedgerThemeExtras.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ledgerColors.cardSurface),
        border = BorderStroke(1.dp, ledgerColors.borderSubtle),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Receipt,
                contentDescription = null,
                tint = ledgerColors.emeraldBright,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = if (hasAnyRecords) "No matching records" else "No records loaded",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when {
                    hasAnyRecords -> "Try clearing your search query, switching category filters, or enabling Show Settled."
                    isWriteEnabled -> "Tap + Add Record below to append your first entry to Google Sheets."
                    else -> "Ensure the Ledger tab has rows under A1:H1 and is shared as 'Anyone with the link → Viewer', or configure Apps Script in Sheet Settings."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasAnyRecords) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = if (isWriteEnabled) onOpenAdd else onOpenSettings,
                    border = BorderStroke(1.dp, ledgerColors.emeraldBorder),
                ) {
                    Icon(
                        imageVector = if (isWriteEnabled) Icons.Filled.Add else Icons.Filled.Settings,
                        contentDescription = null,
                        tint = ledgerColors.emeraldBright,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isWriteEnabled) "Add First Record" else "Sheet Settings",
                        color = ledgerColors.emeraldBright,
                    )
                }
            }
        }
    }
}
