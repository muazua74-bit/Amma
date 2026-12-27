package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.FxRates
import com.example.data.model.UiState
import com.example.ui.components.CorridorSparkline
import com.example.ui.components.LiveStatusDot
import com.example.ui.components.currencyAccentColor
import com.example.ui.components.currencyBadgeContainer
import com.example.ui.components.formatCompactRate
import com.example.ui.components.formatMinorAmount
import com.example.ui.components.parseMajorToMinor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun ConvertScreen(
    walletsState: UiState<List<CurrencyWallet>>,
    fxRates: FxRates,
    isFxRefreshing: Boolean,
    isBusy: Boolean,
    onRefreshFx: () -> Unit,
    onExecuteSwap: (from: CurrencyCode, to: CurrencyCode, amountMinor: Long, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val wallets = (walletsState as? UiState.Success)?.data.orEmpty()
    val walletMap = remember(wallets) { wallets.associateBy { it.currencyCode } }

    var fromCurrency by remember { mutableStateOf(CurrencyCode.USD) }
    var toCurrency by remember { mutableStateOf(CurrencyCode.NGN) }
    var amountText by remember { mutableStateOf("250") }
    var noteText by remember { mutableStateOf("") }
    var swapAngleTarget by remember { mutableFloatStateOf(0f) }

    val swapRotation by animateFloatAsState(
        targetValue = swapAngleTarget,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "swapRotation"
    )

    val sourceMinor = parseMajorToMinor(amountText) ?: 0L
    val currentRate = fxRates.rate(fromCurrency, toCurrency)
    val convertedMinor = fxRates.convertMinor(sourceMinor, fromCurrency, toCurrency)
    val sourceWallet = walletMap[fromCurrency]
    val sourceBalanceMinor = sourceWallet?.balanceMinor ?: 0L
    val hasEnoughBalance = sourceMinor in 1L..sourceBalanceMinor && convertedMinor > 0L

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
                Column {
                    Text(
                        text = "FX Convert Desk",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Mid-market Naira, Yuan & Dollar planner",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveStatusDot(
                        isLive = fxRates.isLive,
                        label = if (fxRates.isLive) "LIVE" else "REF"
                    )
                    IconButton(
                        onClick = onRefreshFx,
                        enabled = !isFxRefreshing,
                        modifier = Modifier.testTag("convert_refresh_fx_button")
                    ) {
                        if (isFxRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = EmeraldBright,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh exchange rates",
                                tint = EmeraldBright
                            )
                        }
                    }
                }
            }
        }

        // Interactive Conversion Cards + Animated Swap Trigger
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // FROM Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FROM POOL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Available: ${formatMinorAmount(sourceBalanceMinor, fromCurrency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (sourceMinor > sourceBalanceMinor && sourceMinor > 0L) {
                                        CoralNegative
                                    } else TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            CurrencySelectorRow(
                                selected = fromCurrency,
                                onSelect = { picked ->
                                    if (picked == toCurrency) {
                                        toCurrency = fromCurrency
                                    }
                                    fromCurrency = picked
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { raw ->
                                    if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        amountText = raw
                                    }
                                },
                                label = { Text("Amount (${fromCurrency.code})") },
                                prefix = {
                                    Text(
                                        text = "${fromCurrency.symbol} ",
                                        style = MonoAmountStyle.copy(fontSize = 18.sp),
                                        color = currencyAccentColor(fromCurrency)
                                    )
                                },
                                textStyle = MonoAmountStyle.copy(
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedContainerColor = ObsidianSurfaceHigh,
                                    unfocusedContainerColor = ObsidianSurfaceHigh
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("convert_amount_input")
                            )
                        }
                    }

                    // TO Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ESTIMATED RECEIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Pool: ${formatMinorAmount(walletMap[toCurrency]?.balanceMinor ?: 0L, toCurrency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            CurrencySelectorRow(
                                selected = toCurrency,
                                onSelect = { picked ->
                                    if (picked == fromCurrency) {
                                        fromCurrency = toCurrency
                                    }
                                    toCurrency = picked
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = formatMinorAmount(convertedMinor, toCurrency),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = currencyAccentColor(toCurrency),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "1 ${fromCurrency.code} = ${formatCompactRate(currentRate)} ${toCurrency.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Centered Swap Button
                Surface(
                    onClick = {
                        val tmp = fromCurrency
                        fromCurrency = toCurrency
                        toCurrency = tmp
                        swapAngleTarget += 180f
                    },
                    shape = CircleShape,
                    color = EmeraldPrimary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .border(3.dp, ObsidianBg, CircleShape)
                        .testTag("swap_currencies_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Swap currencies",
                            tint = OnEmerald,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(swapRotation)
                        )
                    }
                }
            }
        }

        // Quick Preset Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100", "500", "1000", "5000").forEach { preset ->
                    Surface(
                        onClick = { amountText = preset },
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${fromCurrency.symbol}$preset",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Note + Execute Swap
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 240) noteText = it },
                    label = { Text("Campaign or supplier note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onExecuteSwap(
                            fromCurrency,
                            toCurrency,
                            sourceMinor,
                            noteText.takeIf { it.isNotBlank() }
                        )
                        noteText = ""
                    },
                    enabled = !isBusy && hasEnoughBalance,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = OnEmerald,
                        disabledContainerColor = ObsidianSurfaceHigh,
                        disabledContentColor = TextTertiary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("execute_swap_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = OnEmerald,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = when {
                                sourceMinor <= 0L -> "Enter an amount to swap"
                                !hasEnoughBalance -> "Insufficient ${fromCurrency.code} pool balance"
                                else -> "Record ${fromCurrency.code} → ${toCurrency.code} Pool Swap"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Text(
                    text = "Source: ${fxRates.sourceLabel} • ${fxRates.lastUpdatedLabel}. Internal ledger swap only (0.0% planning fee).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            }
        }

        // Corridor Spread Visual & Rate Matrix
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Corridor Conversion Matrix",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Instant cross-rate table for global marketing quotes",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    // Subtle Canvas curve illustrating live ratio context
                    val baseRatio = currentRate.toFloat()
                    CorridorSparkline(
                        points = listOf(
                            baseRatio * 0.992f,
                            baseRatio * 0.996f,
                            baseRatio * 0.994f,
                            baseRatio * 0.999f,
                            baseRatio * 0.997f,
                            baseRatio * 1.001f,
                            baseRatio
                        ),
                        accentColor = currencyAccentColor(toCurrency),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val pairs = listOf(
                        CurrencyCode.USD to CurrencyCode.NGN,
                        CurrencyCode.USD to CurrencyCode.CNY,
                        CurrencyCode.CNY to CurrencyCode.NGN,
                        CurrencyCode.NGN to CurrencyCode.USD,
                        CurrencyCode.CNY to CurrencyCode.USD,
                        CurrencyCode.NGN to CurrencyCode.CNY
                    )
                    pairs.chunked(2).forEach { rowPairs ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPairs.forEach { (from, to) ->
                                Surface(
                                    onClick = {
                                        fromCurrency = from
                                        toCurrency = to
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianSurfaceHigh,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${from.code}→${to.code}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = formatCompactRate(fxRates.rate(from, to)),
                                            style = MonoAmountStyle.copy(fontSize = 12.sp),
                                            color = if (from == fromCurrency && to == toCurrency) {
                                                ChampagneGold
                                            } else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CurrencySelectorRow(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CurrencyCode.entries.forEach { code ->
            val isSelected = code == selected
            val accent = currencyAccentColor(code)
            Surface(
                onClick = { onSelect(code) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) currencyBadgeContainer(code) else ObsidianSurfaceHigh,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) accent.copy(alpha = 0.7f) else ObsidianBorder
                ),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = code.symbol,
                        color = if (isSelected) accent else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = code.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) accent else TextSecondary
                    )
                }
            }
        }
    }
}
