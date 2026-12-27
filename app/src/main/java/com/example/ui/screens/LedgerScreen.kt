package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCode
import com.example.data.model.FxRates
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.formatMajorAmount
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.TextSecondary

@Composable
fun LedgerScreen(
    transactionsState: UiState<List<LedgerEntry>>,
    displayCurrency: CurrencyCode,
    fxRates: FxRates,
    onOpenLogEntry: () -> Unit,
    onSelectTransaction: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val allEntries = (transactionsState as? UiState.Success)?.data.orEmpty()

    val filteredEntries = remember(allEntries, searchQuery, selectedFilter) {
        allEntries.filter { entry ->
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "FX Swap" -> entry.entryType == TransactionType.CONVERT
                "Transfer" -> entry.entryType == TransactionType.TRANSFER
                else -> entry.category.equals(selectedFilter, ignoreCase = true)
            }
            val matchesQuery = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.corridor.contains(searchQuery, ignoreCase = true) ||
                entry.category.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val totalInflow = remember(allEntries, fxRates, displayCurrency) {
        allEntries
            .filter { it.entryType == TransactionType.INFLOW || it.entryType == TransactionType.ALLOCATE }
            .sumOf { fxRates.convertMajor(it.sourceAmountMinor / 100.0, it.sourceCode, displayCurrency) }
    }

    val totalOutflow = remember(allEntries, fxRates, displayCurrency) {
        allEntries
            .filter { it.entryType == TransactionType.EXPENSE || it.entryType == TransactionType.TRANSFER }
            .sumOf { fxRates.convertMajor(it.sourceAmountMinor / 100.0, it.sourceCode, displayCurrency) }
    }

    val filters = listOf("All", "Transfer", "FX Swap", "Digital Ads", "Sourcing", "Logistics")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trade Ledger",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Cloud-synced history across NGN, CNY & USD",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = onOpenLogEntry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = OnEmerald
                    ),
                    modifier = Modifier.testTag("ledger_add_entry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Log entry",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Flow Summary Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Inflows",
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Inflows & Pools",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatMajorAmount(totalInflow, displayCurrency),
                            style = MonoAmountStyle.copy(fontSize = 15.sp),
                            color = EmeraldBright,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Outflows",
                                tint = CoralNegative,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Campaign Spend",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatMajorAmount(totalOutflow, displayCurrency),
                            style = MonoAmountStyle.copy(fontSize = 15.sp),
                            color = CoralNegative,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search title, corridor, or category") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search ledger",
                        tint = TextSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_search_input")
            )
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceHigh,
                            labelColor = TextSecondary,
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = EmeraldBright.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }

        when {
            transactionsState is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
            }
            filteredEntries.isEmpty() -> {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No matching entries",
                        description = "Record a marketing spend, allocation, or NGN/CNY/USD conversion to populate your ledger."
                    )
                }
            }
            else -> {
                items(filteredEntries, key = { it.id }) { entry ->
                    TransactionRowCard(
                        entry = entry,
                        onClick = { onSelectTransaction(entry) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}
