package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.ui.components.formatCompactRate
import com.example.ui.components.formatMinorAmount
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseMajorToMinor
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEntrySheet(
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onSubmit: (
        type: TransactionType,
        currency: CurrencyCode,
        amountMinor: Long,
        title: String,
        category: String,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember {
        mutableStateOf(
            if (initialType == TransactionType.CONVERT) TransactionType.ALLOCATE else initialType
        )
    }
    var currency by remember { mutableStateOf(CurrencyCode.USD) }
    var amountText by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Digital Ads") }
    var note by remember { mutableStateOf("") }

    val amountMinor = parseMajorToMinor(amountText)
    val categories = listOf("Digital Ads", "Sourcing", "Logistics", "Trade Credit", "Content")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Log Ledger Entry",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Type Toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TransactionType.ALLOCATE, TransactionType.INFLOW, TransactionType.EXPENSE).forEach { opt ->
                    val selected = type == opt
                    Surface(
                        onClick = { type = opt },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (opt) {
                                    TransactionType.ALLOCATE -> "Add Pool"
                                    TransactionType.INFLOW -> "Inflow"
                                    else -> "Spend"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) EmeraldBright else TextSecondary
                            )
                        }
                    }
                }
            }

            // Currency Selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurrencyCode.entries.forEach { code ->
                    val selected = currency == code
                    Surface(
                        onClick = { currency = code },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) EmeraldBright else TextSecondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Title (e.g. Lagos Campaign Launch)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = raw
                },
                label = { Text("Amount (${currency.code})") },
                prefix = { Text("${currency.symbol} ", style = MonoAmountStyle) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_amount_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { cat ->
                    val selected = cat == category
                    FilterChip(
                        selected = selected,
                        onClick = { category = cat },
                        label = { Text(cat, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceHigh,
                            labelColor = TextSecondary,
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 240) note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val safeMinor = amountMinor ?: return@Button
                    onSubmit(type, currency, safeMinor, title, category, note.takeIf { it.isNotBlank() })
                    onDismiss()
                },
                enabled = amountMinor != null && title.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_entry_button")
            ) {
                Text("Save to Cloud Ledger", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWalletSheet(
    wallet: CurrencyWallet,
    onDismiss: () -> Unit,
    onSave: (label: String, monthlyBudgetMinor: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(wallet.label.ifEmpty { wallet.currencyCode.defaultLabel }) }
    var budgetText by remember { mutableStateOf((wallet.monthlyBudgetMinor / 100.0).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    val budgetMinor = parseMajorToMinor(budgetText) ?: 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Configure ${wallet.currencyCode.displayName} Pool",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 40) label = it },
                label = { Text("Pool Label") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = budgetText,
                onValueChange = { raw ->
                    if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) budgetText = raw
                },
                label = { Text("Monthly Target Budget (${wallet.currency})") },
                prefix = { Text("${wallet.currencyCode.symbol} ", style = MonoAmountStyle) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(label, budgetMinor)
                    onDismiss()
                },
                enabled = label.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Update Pool Settings", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    entry: LedgerEntry,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${entry.entryType.label} • ${formatTimestamp(entry.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            HorizontalDivider(color = ObsidianBorder)
            DetailLine("Corridor", entry.corridor)
            DetailLine("Category", entry.category)
            DetailLine(
                "Source",
                formatMinorAmount(entry.sourceAmountMinor, entry.sourceCode)
            )
            if (entry.entryType == TransactionType.CONVERT) {
                DetailLine(
                    "Converted",
                    formatMinorAmount(entry.targetAmountMinor, entry.targetCode)
                )
                DetailLine(
                    "Applied Rate",
                    "1 ${entry.sourceCode.code} = ${formatCompactRate(entry.rateApplied)} ${entry.targetCode.code}"
                )
            }
            if (!entry.note.isNullOrBlank()) {
                DetailLine("Note", entry.note)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    onDelete()
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_transaction_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete entry",
                    tint = CoralNegative,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Remove Entry from Ledger", color = CoralNegative)
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MonoAmountStyle.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileSheet(
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (displayName: String, businessName: String, defaultCurrency: CurrencyCode) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember { mutableStateOf(profile?.displayName ?: "Gapman") }
    var businessName by remember { mutableStateOf(profile?.businessName ?: "GAPMAN Global Trade") }
    var currency by remember {
        mutableStateOf(CurrencyCode.fromCode(profile?.defaultCurrency ?: CurrencyCode.USD.code))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Workspace Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 60) displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = businessName,
                onValueChange = { if (it.length <= 80) businessName = it },
                label = { Text("Business Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurrencyCode.entries.forEach { code ->
                    val selected = code == currency
                    Surface(
                        onClick = { currency = code },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) EmeraldBright else TextSecondary
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onSave(displayName, businessName, currency)
                    onDismiss()
                },
                enabled = displayName.trim().isNotEmpty() && businessName.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save Workspace", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecipientSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, roleLabel: String, currency: CurrencyCode, referenceTag: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var roleLabel by remember { mutableStateOf("Media Agency") }
    var currency by remember { mutableStateOf(CurrencyCode.CNY) }
    var referenceTag by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Save Partner Contact",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Use a non-sensitive workspace tag (no bank account or routing numbers).",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 60) name = it },
                label = { Text("Partner / Agency Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = roleLabel,
                onValueChange = { if (it.length <= 40) roleLabel = it },
                label = { Text("Role (e.g. Supplier, Ads Partner)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = referenceTag,
                onValueChange = { if (it.length <= 40) referenceTag = it },
                label = { Text("Reference Tag (e.g. SUP-CN-204)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurrencyCode.entries.forEach { code ->
                    val selected = code == currency
                    Surface(
                        onClick = { currency = code },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) EmeraldBright else TextSecondary
                            )
                        }
                    }
                }
            }
            val valid = name.trim().length >= 2 && roleLabel.trim().length >= 2 && referenceTag.trim().length >= 2
            Button(
                onClick = {
                    onSave(name, roleLabel, currency, referenceTag)
                    onDismiss()
                },
                enabled = valid,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save Partner", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
