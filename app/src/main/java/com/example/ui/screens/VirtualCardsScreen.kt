package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CardPurpose
import com.example.data.model.CardStatus
import com.example.data.model.CurrencyCode
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VirtualCardRequest
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.currencyAccentColor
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
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VirtualCardsScreen(
    profileState: UiState<UserProfile?>,
    cardsState: UiState<List<VirtualCardRequest>>,
    isBusy: Boolean,
    onRequestCard: (
        label: String,
        currency: CurrencyCode,
        monthlyLimitMinor: Long,
        purpose: CardPurpose,
        holderName: String,
        notes: String?
    ) -> Unit,
    onToggleCardStatus: (cardId: String, currentStatus: CardStatus) -> Unit,
    onDeleteCard: (cardId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()

    var cardLabel by remember { mutableStateOf("") }
    var holderName by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Gapman Team")
    }
    var currency by remember { mutableStateOf(CurrencyCode.USD) }
    var purpose by remember { mutableStateOf(CardPurpose.DIGITAL_ADS) }
    var limitText by remember { mutableStateOf("2500") }
    var notesText by remember { mutableStateOf("") }

    val limitMinor = parseMajorToMinor(limitText) ?: 0L
    val canApply = !isBusy && cardLabel.trim().length >= 2 && holderName.trim().length >= 2 && limitMinor > 0L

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
            Column {
                Text(
                    text = "Virtual Cards",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Apply & plan multi-currency campaign budget cards",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Compliance Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldContainer,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Virtual Card Request Draft: Plan budget limits and track card requests in Firestore. These are simulated preview cards — not live payment cards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Live Interactive Card Preview
        item {
            VirtualCardVisual(
                label = cardLabel.ifBlank { "Global Ads Reserve" },
                currency = currency,
                holderName = holderName.ifBlank { "Gapman Workspace" },
                monthlyLimitMinor = limitMinor,
                lastFour = "4820",
                status = CardStatus.REQUESTED,
                purpose = purpose
            )
        }

        // Application Form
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
                        text = "Apply for a Virtual Card",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = cardLabel,
                        onValueChange = { if (it.length <= 50) cardLabel = it },
                        label = { Text("Card Label (e.g. Meta Ads Q1)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_label_input")
                    )

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { if (it.length <= 60) holderName = it },
                        label = { Text("Cardholder / Team Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Currency Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Card Currency", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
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
                    }

                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { raw ->
                            if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) limitText = raw
                        },
                        label = { Text("Monthly Spend Limit (${currency.code})") },
                        prefix = {
                            Text(
                                text = "${currency.symbol} ",
                                style = MonoAmountStyle.copy(fontSize = 18.sp),
                                color = currencyAccentColor(currency)
                            )
                        },
                        textStyle = MonoAmountStyle.copy(fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_limit_input")
                    )

                    Text("Campaign Purpose", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardPurpose.entries.forEach { itemPurpose ->
                            val selected = purpose == itemPurpose
                            FilterChip(
                                selected = selected,
                                onClick = { purpose = itemPurpose },
                                label = { Text(itemPurpose.label, style = MaterialTheme.typography.bodySmall) },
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

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { if (it.length <= 200) notesText = it },
                        label = { Text("Notes / approval memo (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onRequestCard(
                                cardLabel,
                                currency,
                                limitMinor,
                                purpose,
                                holderName,
                                notesText.takeIf { it.isNotBlank() }
                            )
                            cardLabel = ""
                            notesText = ""
                        },
                        enabled = canApply,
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
                            .testTag("apply_virtual_card_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnEmerald, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddCard,
                                contentDescription = "Apply for virtual card",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Submit Virtual Card Request", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Saved Card Requests
        item {
            Text(
                text = "Your Card Requests (${cards.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        when {
            cardsState is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
            }
            cards.isEmpty() -> {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CreditCard,
                        title = "No card requests yet",
                        description = "Submit your first virtual campaign card request above to track NGN, CNY, or USD ad budgets."
                    )
                }
            }
            else -> {
                items(cards, key = { it.id }) { card ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VirtualCardVisual(
                            label = card.label,
                            currency = card.currencyCode,
                            holderName = card.holderName,
                            monthlyLimitMinor = card.monthlyLimitMinor,
                            lastFour = card.lastFour,
                            status = card.statusEnum,
                            purpose = card.purposeEnum
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleCardStatus(card.id, card.statusEnum) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (card.statusEnum == CardStatus.REQUESTED) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Toggle card status",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (card.statusEnum == CardStatus.REQUESTED) "Pause Request" else "Resume Request",
                                    color = ChampagneGold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { onDeleteCard(card.id) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.45f)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete card request",
                                    tint = CoralNegative,
                                    modifier = Modifier.size(18.dp)
                                )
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
private fun VirtualCardVisual(
    label: String,
    currency: CurrencyCode,
    holderName: String,
    monthlyLimitMinor: Long,
    lastFour: String,
    status: CardStatus,
    purpose: CardPurpose
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_card_surface_1798333785810)
    } else null
    val accent = currencyAccentColor(currency)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(198.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_card_surface_1798333785810,
            contentDescription = "Virtual card dark titanium surface",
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
                            ObsidianBg.copy(alpha = if (status == CardStatus.PAUSED) 0.85f else 0.55f),
                            ObsidianSurface.copy(alpha = 0.42f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GAPMAN VIRTUAL",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.8.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$label • ${purpose.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (status == CardStatus.PAUSED) ObsidianSurfaceHigh else EmeraldContainer,
                    border = BorderStroke(
                        1.dp,
                        if (status == CardStatus.PAUSED) ObsidianBorder else EmeraldBright.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (status == CardStatus.PAUSED) TextSecondary else EmeraldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "••••   ••••   ••••   $lastFour",
                style = MonoAmountStyle.copy(fontSize = 20.sp, letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onBackground.copy(
                    alpha = if (status == CardStatus.PAUSED) 0.55f else 1f
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "CARDHOLDER",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextTertiary
                    )
                    Text(
                        text = holderName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "MONTHLY LIMIT (${currency.code})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextTertiary
                    )
                    Text(
                        text = formatMinorAmount(monthlyLimitMinor, currency),
                        style = MonoAmountStyle.copy(fontSize = 15.sp),
                        color = accent
                    )
                }
            }
        }
    }
}
