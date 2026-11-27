package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LedgerAccount
import com.example.model.LedgerStatus
import com.example.model.LedgerType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SheetLedgerThemeExtras
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEditorSheet(
    editor: RecordEditorState,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onDateChanged: (String) -> Unit,
    onAgeChanged: (String) -> Unit,
    onResetAge: () -> Unit,
    onCustomerCodeChanged: (String) -> Unit,
    onCustomerNameChanged: (String) -> Unit,
    onTypeChanged: (LedgerType) -> Unit,
    onAccountChanged: (LedgerAccount) -> Unit,
    onAmountChanged: (String) -> Unit,
    onStatusChanged: (LedgerStatus) -> Unit,
    onSave: () -> Unit,
) {
    val ledgerColors = SheetLedgerThemeExtras.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editor.isEditMode) {
                        "Edit Record • Row #${editor.editingRowIndex}"
                    } else {
                        "Add Ledger Record"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (editor.isEditMode) {
                    Surface(
                        color = ledgerColors.skyContainer,
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            text = "IN-PLACE UPDATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ledgerColors.sky,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Date & Age Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = "Date",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        border = BorderStroke(1.dp, ledgerColors.borderSubtle),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("date_picker_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "Select date",
                            tint = ledgerColors.emeraldBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = editor.date,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Column(modifier = Modifier.weight(0.9f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Age (days)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (editor.isAgeManuallyOverridden) {
                            TextButton(
                                onClick = onResetAge,
                                modifier = Modifier.height(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Auto-calculate age",
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Auto", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = editor.ageInput,
                        onValueChange = onAgeChanged,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ledgerColors.emerald,
                            unfocusedBorderColor = ledgerColors.borderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("age_input"),
                    )
                }
            }

            // Customer Code & Customer Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = editor.customerCode,
                    onValueChange = onCustomerCodeChanged,
                    label = { Text("Customer Code") },
                    placeholder = { Text("C-104") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ledgerColors.emerald,
                        unfocusedBorderColor = ledgerColors.borderSubtle,
                    ),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("customer_code_input"),
                )
                OutlinedTextField(
                    value = editor.customerName,
                    onValueChange = onCustomerNameChanged,
                    label = { Text("Customer Name") },
                    placeholder = { Text("Party / Client") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ledgerColors.emerald,
                        unfocusedBorderColor = ledgerColors.borderSubtle,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("customer_name_input"),
                )
            }

            // Type Selector (Payable vs Receivable)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TypeSelectorPill(
                        label = LedgerType.RECEIVABLE.label,
                        selected = editor.type == LedgerType.RECEIVABLE,
                        accentColor = ledgerColors.emeraldBright,
                        containerColor = ledgerColors.emeraldContainer,
                        onClick = { onTypeChanged(LedgerType.RECEIVABLE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_receivable_button"),
                    )
                    TypeSelectorPill(
                        label = LedgerType.PAYABLE.label,
                        selected = editor.type == LedgerType.PAYABLE,
                        accentColor = ledgerColors.roseBright,
                        containerColor = ledgerColors.roseContainer,
                        onClick = { onTypeChanged(LedgerType.PAYABLE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_payable_button"),
                    )
                }
            }

            // Account Sub-category filtered by Type
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Account",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val availableAccounts = LedgerAccount.forType(editor.type)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableAccounts.forEach { account ->
                        val selected = editor.account == account
                        FilterChip(
                            selected = selected,
                            onClick = { onAccountChanged(account) },
                            label = { Text(account.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (editor.type == LedgerType.PAYABLE) {
                                    ledgerColors.roseContainer
                                } else {
                                    ledgerColors.emeraldContainer
                                },
                                selectedLabelColor = if (editor.type == LedgerType.PAYABLE) {
                                    ledgerColors.roseBright
                                } else {
                                    ledgerColors.emeraldBright
                                },
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("account_chip_${account.name.lowercase()}"),
                        )
                    }
                }
            }

            // Payable Amount (BDT)
            OutlinedTextField(
                value = editor.amountInput,
                onValueChange = onAmountChanged,
                label = { Text("Payable Amount (৳)") },
                placeholder = { Text("45000.00") },
                prefix = {
                    Text(
                        text = "৳ ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = ledgerColors.emeraldBright,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ledgerColors.emerald,
                    unfocusedBorderColor = ledgerColors.borderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
            )

            // Status Selector (in Edit mode)
            if (editor.isEditMode) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TypeSelectorPill(
                            label = LedgerStatus.ACTIVE.label,
                            selected = editor.status == LedgerStatus.ACTIVE,
                            accentColor = ledgerColors.emeraldBright,
                            containerColor = ledgerColors.emeraldContainer,
                            onClick = { onStatusChanged(LedgerStatus.ACTIVE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_active_button"),
                        )
                        TypeSelectorPill(
                            label = LedgerStatus.SETTLED.label,
                            selected = editor.status == LedgerStatus.SETTLED,
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            containerColor = ledgerColors.elevatedSurface,
                            onClick = { onStatusChanged(LedgerStatus.SETTLED) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_settled_button"),
                        )
                    }
                }
            }

            if (!editor.validationError.isNullOrBlank()) {
                Surface(
                    color = ledgerColors.roseContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ledgerColors.roseBorder),
                ) {
                    Text(
                        text = editor.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ledgerColors.roseBright,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = onSave,
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ledgerColors.emerald,
                    contentColor = Color(0xFF022C22),
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_record_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = Color(0xFF022C22),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Saving to Google Sheet…", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (editor.isEditMode) "Update Row #${editor.editingRowIndex}" else "Save to Ledger",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = Formatters.isoDateToUtcMillis(editor.date)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateChanged(Formatters.millisToUtcIsoDate(millis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_date_button"),
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TypeSelectorPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ledgerColors = SheetLedgerThemeExtras.colors
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (selected) containerColor else ledgerColors.cardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else ledgerColors.borderSubtle,
        ),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
