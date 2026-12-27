package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.FxRates
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.data.model.TransferRecipient
import com.example.data.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.currencyAccentColor
import com.example.ui.components.currencyBadgeContainer
import com.example.ui.components.formatCompactRate
import com.example.ui.components.formatMinorAmount
import com.example.ui.components.parseMajorToMinor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun TransferScreen(
    walletsState: UiState<List<CurrencyWallet>>,
    recipientsState: UiState<List<TransferRecipient>>,
    transactionsState: UiState<List<LedgerEntry>>,
    fxRates: FxRates,
    isBusy: Boolean,
    onSubmitTransfer: (
        recipientName: String,
        referenceTag: String,
        from: CurrencyCode,
        to: CurrencyCode,
        sourceAmountMinor: Long,
        note: String?
    ) -> Unit,
    onAddRecipientClick: () -> Unit,
    onDeleteRecipient: (String) -> Unit,
    onOpenFullLedger: () -> Unit,
    onSelectTransaction: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val wallets = (walletsState as? UiState.Success)?.data.orEmpty()
    val walletMap = remember(wallets) { wallets.associateBy { it.currencyCode } }
    val recipients = (recipientsState as? UiState.Success)?.data.orEmpty()
    val recentTransfers = remember(transactionsState) {
        (transactionsState as? UiState.Success)?.data
            .orEmpty()
            .filter { it.entryType == TransactionType.TRANSFER }
            .take(5)
    }

    var fromCurrency by remember { mutableStateOf(CurrencyCode.USD) }
    var toCurrency by remember { mutableStateOf(CurrencyCode.CNY) }
    var recipientName by remember { mutableStateOf("") }
    var referenceTag by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val sourceMinor = parseMajorToMinor(amountText) ?: 0L
    val appliedRate = fxRates.rate(fromCurrency, toCurrency)
    val convertedMinor = fxRates.convertMinor(sourceMinor, fromCurrency, toCurrency)
    val availableMinor = walletMap[fromCurrency]?.balanceMinor ?: 0L
    val hasEnoughBalance = sourceMinor in 1L..availableMinor && convertedMinor > 0L
    val canSubmit = !isBusy && hasEnoughBalance && recipientName.trim().length >= 2

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fund Transfer Planner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Simulated pool dispatch across NGN, CNY & USD",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onOpenFullLedger,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = "Open full ledger",
                        tint = EmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ledger", color = EmeraldBright, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Compliance Notice Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldContainer,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Workspace Transfer Draft: Deducts from your internal GAPMAN budget pool only. No live bank transfers, wire rails, or real money movement occur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Saved Partner Recipients
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved Partners",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        onClick = onAddRecipientClick,
                        shape = RoundedCornerShape(999.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("add_recipient_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add partner contact",
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add Partner",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                    }
                }

                if (recipients.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Save agencies or suppliers here (using non-sensitive workspace tags) for faster transfer planning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recipients, key = { it.id }) { contact ->
                            Surface(
                                onClick = {
                                    recipientName = contact.name
                                    referenceTag = contact.referenceTag
                                    toCurrency = contact.currencyCode
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (recipientName == contact.name) EmeraldBright.copy(alpha = 0.7f) else ObsidianBorder
                                ),
                                modifier = Modifier.width(176.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(currencyBadgeContainer(contact.currencyCode)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonOutline,
                                                contentDescription = contact.name,
                                                tint = currencyAccentColor(contact.currencyCode),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteRecipient(contact.id) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${contact.name}",
                                                tint = TextTertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${contact.currencyCode.code} • ${contact.referenceTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Transfer Composer Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Dispatch Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { if (it.length <= 60) recipientName = it },
                        label = { Text("Recipient / Agency Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transfer_recipient_input")
                    )

                    OutlinedTextField(
                        value = referenceTag,
                        onValueChange = { if (it.length <= 40) referenceTag = it },
                        label = { Text("Workspace Reference Tag (e.g. SUP-CN-204)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Source Currency Pool
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Debit From Pool", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(
                                text = "Bal: ${formatMinorAmount(availableMinor, fromCurrency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sourceMinor > availableMinor && sourceMinor > 0L) CoralNegative else TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurrencyCode.entries.forEach { code ->
                                val selected = code == fromCurrency
                                Surface(
                                    onClick = { fromCurrency = code },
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
                    }

                    // Recipient Currency
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recipient Quote Currency", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurrencyCode.entries.forEach { code ->
                                val selected = code == toCurrency
                                Surface(
                                    onClick = { toCurrency = code },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) currencyBadgeContainer(code) else ObsidianSurfaceHigh,
                                    border = BorderStroke(1.dp, if (selected) currencyAccentColor(code).copy(alpha = 0.6f) else ObsidianBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${code.symbol} ${code.code}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) currencyAccentColor(code) else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = raw
                        },
                        label = { Text("Transfer Amount (${fromCurrency.code})") },
                        prefix = {
                            Text(
                                text = "${fromCurrency.symbol} ",
                                style = MonoAmountStyle.copy(fontSize = 18.sp),
                                color = currencyAccentColor(fromCurrency)
                            )
                        },
                        textStyle = MonoAmountStyle.copy(fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transfer_amount_input")
                    )

                    if (sourceMinor > 0L && fromCurrency != toCurrency) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurfaceHigh,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Estimated Equivalent", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(
                                        text = "1 ${fromCurrency.code} = ${formatCompactRate(appliedRate)} ${toCurrency.code}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary
                                    )
                                }
                                Text(
                                    text = formatMinorAmount(convertedMinor, toCurrency),
                                    style = MonoAmountStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                    color = currencyAccentColor(toCurrency)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 240) noteText = it },
                        label = { Text("Memo (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSubmitTransfer(
                                recipientName,
                                referenceTag,
                                fromCurrency,
                                toCurrency,
                                sourceMinor,
                                noteText.takeIf { it.isNotBlank() }
                            )
                            amountText = ""
                            noteText = ""
                        },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = OnEmerald,
                            disabledContainerColor = ObsidianSurfaceHigh,
                            disabledContentColor = TextTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_transfer_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnEmerald, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Log transfer draft",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    sourceMinor <= 0L -> "Enter Transfer Amount"
                                    !hasEnoughBalance -> "Insufficient ${fromCurrency.code} Balance"
                                    recipientName.trim().length < 2 -> "Enter Recipient Name"
                                    else -> "Record Transfer Draft"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Recent Transfers
        item {
            Text(
                text = "Recent Transfer Drafts",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (recentTransfers.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    title = "No transfers logged yet",
                    description = "Allocate budget into a currency pool, then log internal transfer drafts to your international marketing partners."
                )
            }
        } else {
            items(recentTransfers, key = { it.id }) { entry ->
                TransactionRowCard(entry = entry, onClick = { onSelectTransaction(entry) })
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
