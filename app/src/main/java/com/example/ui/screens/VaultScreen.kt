package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.FxRates
import com.example.data.model.KycStatus
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CurrencyPillBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GapmanLogoBadge
import com.example.ui.components.LiveStatusDot
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.currencyAccentColor
import com.example.ui.components.formatCompactRate
import com.example.ui.components.formatMajorAmount
import com.example.ui.components.formatMinorAmount
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun VaultScreen(
    profileState: UiState<UserProfile?>,
    walletsState: UiState<List<CurrencyWallet>>,
    transactionsState: UiState<List<LedgerEntry>>,
    fxRates: FxRates,
    isFxRefreshing: Boolean,
    isBalanceVisible: Boolean,
    isAdmin: Boolean = false,
    onToggleBalanceVisibility: () -> Unit,
    onRefreshFx: () -> Unit,
    onSelectDisplayCurrency: (CurrencyCode) -> Unit,
    onOpenConvert: () -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenLogEntry: (TransactionType) -> Unit,
    onOpenKyc: () -> Unit,
    onOpenLedger: () -> Unit,
    onEditWallet: (CurrencyWallet) -> Unit,
    onSelectTransaction: (LedgerEntry) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val displayCurrency = CurrencyCode.fromCode(profile?.defaultCurrency ?: CurrencyCode.USD.code)
    val kycStatus = KycStatus.fromWire(profile?.kycStatus ?: KycStatus.UNVERIFIED.wire)
    val wallets = (walletsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    val totalInDisplayCurrency = wallets.sumOf { wallet ->
        fxRates.convertMajor(wallet.balanceMajor, wallet.currencyCode, displayCurrency)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GapmanLogoBadge(size = 40.dp)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "GAPMAN",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.6.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (isAdmin) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = GoldContainer,
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "ADMIN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = ChampagneGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = profile?.displayName ?: "Gapman Workspace",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onOpenKyc,
                        shape = RoundedCornerShape(999.dp),
                        color = if (kycStatus == KycStatus.PENDING) GoldContainer else ObsidianSurfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (kycStatus == KycStatus.PENDING) ChampagneGold.copy(alpha = 0.5f) else ObsidianBorder
                        ),
                        modifier = Modifier.testTag("kyc_header_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Verification status",
                                tint = if (kycStatus == KycStatus.PENDING) ChampagneGold else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (kycStatus == KycStatus.PENDING) "Pending" else "Verify",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kycStatus == KycStatus.PENDING) ChampagneGold else TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("vault_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Hero Multi-Currency Vault Card
        item {
            HeroPortfolioCard(
                totalAmount = totalInDisplayCurrency,
                displayCurrency = displayCurrency,
                isBalanceVisible = isBalanceVisible,
                fxRates = fxRates,
                onToggleVisibility = onToggleBalanceVisibility,
                onSelectCurrency = onSelectDisplayCurrency
            )
        }

        // Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickActionItem(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    label = "Transfer",
                    accent = ChampagneGold,
                    tag = "quick_transfer_button",
                    onClick = onOpenTransfer,
                    modifier = Modifier.weight(1f)
                )
                QuickActionItem(
                    icon = Icons.Rounded.CurrencyExchange,
                    label = "Convert",
                    accent = EmeraldBright,
                    tag = "quick_convert_button",
                    onClick = onOpenConvert,
                    modifier = Modifier.weight(1f)
                )
                QuickActionItem(
                    icon = Icons.Rounded.CreditCard,
                    label = "Cards",
                    accent = SkyInfo,
                    tag = "quick_cards_button",
                    onClick = onOpenCards,
                    modifier = Modifier.weight(1f)
                )
                QuickActionItem(
                    icon = Icons.Rounded.Add,
                    label = "Add Pool",
                    accent = MaterialTheme.colorScheme.onSurface,
                    tag = "quick_allocate_button",
                    onClick = { onOpenLogEntry(TransactionType.ALLOCATE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Currency Pools (USD, NGN, CNY)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeaderRow(title = "Currency Pools")
                if (walletsState is UiState.Loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary, strokeWidth = 2.dp)
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(wallets, key = { it.currency }) { wallet ->
                            WalletPoolCard(
                                wallet = wallet,
                                isBalanceVisible = isBalanceVisible,
                                equivalentUsd = fxRates.convertMajor(
                                    wallet.balanceMajor,
                                    wallet.currencyCode,
                                    CurrencyCode.USD
                                ),
                                onClick = { onEditWallet(wallet) }
                            )
                        }
                    }
                }
            }
        }

        // Live FX Market Ticker
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Live Corridor Rates",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = fxRates.lastUpdatedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary
                            )
                        }
                        IconButton(
                            onClick = onRefreshFx,
                            enabled = !isFxRefreshing,
                            modifier = Modifier.testTag("vault_refresh_fx_button")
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
                                    contentDescription = "Refresh live rates",
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FxRateTile(
                            pair = "USD / NGN",
                            rate = formatCompactRate(fxRates.ngnPerUsd),
                            accent = ChampagneGold,
                            onClick = onOpenConvert,
                            modifier = Modifier.weight(1f)
                        )
                        FxRateTile(
                            pair = "USD / CNY",
                            rate = formatCompactRate(fxRates.cnyPerUsd),
                            accent = SkyInfo,
                            onClick = onOpenConvert,
                            modifier = Modifier.weight(1f)
                        )
                        FxRateTile(
                            pair = "CNY / NGN",
                            rate = formatCompactRate(fxRates.rate(CurrencyCode.CNY, CurrencyCode.NGN)),
                            accent = EmeraldBright,
                            onClick = onOpenConvert,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Recent Activity
        item {
            SectionHeaderRow(
                title = "Recent Ledger",
                actionLabel = if (transactions.isNotEmpty()) "All (${transactions.size})" else null,
                onActionClick = onOpenLedger
            )
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Your ledger is ready",
                    description = "Tap Add Pool to allocate NGN, CNY, or USD marketing budget, then convert across corridors with live rates."
                )
            }
        } else {
            items(transactions.take(4), key = { it.id }) { entry ->
                TransactionRowCard(
                    entry = entry,
                    onClick = { onSelectTransaction(entry) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroPortfolioCard(
    totalAmount: Double,
    displayCurrency: CurrencyCode,
    isBalanceVisible: Boolean,
    fxRates: FxRates,
    onToggleVisibility: () -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_card_surface_1798333785810)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_card_surface_1798333785810,
            contentDescription = "Portfolio vault surface texture",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.68f),
                            ObsidianSurface.copy(alpha = 0.45f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL MARKETING POOLS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                LiveStatusDot(
                    isLive = fxRates.isLive,
                    label = if (fxRates.isLive) "LIVE FX" else "REF RATE"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isBalanceVisible) {
                        formatMajorAmount(totalAmount, displayCurrency)
                    } else {
                        "${displayCurrency.symbol} •••••••"
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = onToggleVisibility,
                    modifier = Modifier.testTag("toggle_balance_visibility")
                ) {
                    Icon(
                        imageVector = if (isBalanceVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isBalanceVisible) "Hide balances" else "Show balances",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyCode.entries.forEach { code ->
                        val selected = code == displayCurrency
                        Surface(
                            onClick = { onSelectCurrency(code) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) EmeraldContainer else ObsidianBg.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) EmeraldBright.copy(alpha = 0.7f) else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("hero_currency_${code.code.lowercase()}")
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) EmeraldBright else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(ObsidianSurfaceHigh)
                .border(1.dp, ObsidianBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun WalletPoolCard(
    wallet: CurrencyWallet,
    isBalanceVisible: Boolean,
    equivalentUsd: Double,
    onClick: () -> Unit
) {
    val accent = currencyAccentColor(wallet.currencyCode)
    val progress = if (wallet.monthlyBudgetMinor > 0L) {
        (wallet.balanceMinor.toFloat() / wallet.monthlyBudgetMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .width(214.dp)
            .testTag("wallet_card_${wallet.currency.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CurrencyPillBadge(currency = wallet.currencyCode)
                Text(
                    text = wallet.currency,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = wallet.label.ifEmpty { wallet.currencyCode.defaultLabel },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isBalanceVisible) {
                    formatMinorAmount(wallet.balanceMinor, wallet.currencyCode)
                } else {
                    "${wallet.currencyCode.symbol} •••••"
                },
                style = MonoAmountStyle.copy(fontSize = 18.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (wallet.currencyCode != CurrencyCode.USD && isBalanceVisible) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "≈ ${formatMajorAmount(equivalentUsd, CurrencyCode.USD)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = ObsidianSurfaceHigh
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "Target: ${formatMinorAmount(wallet.monthlyBudgetMinor, wallet.currencyCode)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FxRateTile(
    pair: String,
    rate: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Text(
                text = pair,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = rate,
                style = MonoAmountStyle.copy(fontSize = 13.sp),
                color = accent,
                maxLines = 1
            )
        }
    }
}
