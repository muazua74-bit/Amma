package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CurrencyCode
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

fun formatMajorAmount(
    amount: Double,
    currency: CurrencyCode,
    includeSymbol: Boolean = true
): String {
    val pattern = if (currency == CurrencyCode.NGN && abs(amount) >= 1000.0) "#,##0.00" else "#,##0.00"
    val formatted = DecimalFormat(pattern).format(amount)
    return if (includeSymbol) "${currency.symbol}$formatted" else formatted
}

fun formatMinorAmount(
    amountMinor: Long,
    currency: CurrencyCode,
    includeSymbol: Boolean = true
): String = formatMajorAmount(amountMinor / 100.0, currency, includeSymbol)

fun formatCompactRate(rate: Double): String {
    return when {
        rate >= 100.0 -> DecimalFormat("#,##0.00").format(rate)
        rate >= 1.0 -> DecimalFormat("#,##0.000").format(rate)
        else -> DecimalFormat("0.00000").format(rate)
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val safe = timestamp ?: return "Just now"
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(safe.toDate())
}

fun parseMajorToMinor(input: String): Long? {
    val normalized = input.trim().replace(",", "")
    if (normalized.isEmpty()) return null
    val value = normalized.toDoubleOrNull() ?: return null
    if (value <= 0.0 || value > 100_000_000_000.0) return null
    return kotlin.math.round(value * 100.0).toLong()
}

fun currencyAccentColor(code: CurrencyCode): Color = when (code) {
    CurrencyCode.USD -> EmeraldBright
    CurrencyCode.NGN -> ChampagneGold
    CurrencyCode.CNY -> SkyInfo
}

fun currencyBadgeContainer(code: CurrencyCode): Color = when (code) {
    CurrencyCode.USD -> EmeraldContainer
    CurrencyCode.NGN -> GoldContainer
    CurrencyCode.CNY -> SkyContainer
}

@Composable
fun GapmanLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_gapman_icon_1798333784882)
    } else null
    AsyncImage(
        model = R.drawable.img_gapman_icon_1798333784882,
        contentDescription = "GAPMAN logo",
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
    )
}

@Composable
fun CurrencyPillBadge(
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    val accent = currencyAccentColor(currency)
    val bg = currencyBadgeContainer(currency)
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = currency.symbol,
            color = accent,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
    }
}

@Composable
fun LiveStatusDot(
    isLive: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isLive) EmeraldBright else ChampagneGold
    val transition = rememberInfiniteTransition(label = "livePulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isLive) EmeraldContainer else GoldContainer)
            .border(1.dp, dotColor.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = if (isLive) pulseAlpha else 0.9f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransactionRowCard(
    entry: LedgerEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon: ImageVector, iconColor: Color, iconBg: Color, prefix: String) = when (entry.entryType) {
        TransactionType.CONVERT -> Quad(Icons.Rounded.CurrencyExchange, SkyInfo, SkyContainer, "")
        TransactionType.INFLOW -> Quad(Icons.Rounded.ArrowDownward, EmeraldBright, EmeraldContainer, "+")
        TransactionType.ALLOCATE -> Quad(Icons.Rounded.Inventory2, ChampagneGold, GoldContainer, "+")
        TransactionType.EXPENSE -> Quad(Icons.Rounded.ArrowUpward, CoralNegative, CoralContainer, "-")
        TransactionType.TRANSFER -> Quad(Icons.AutoMirrored.Rounded.Send, ChampagneGold, GoldContainer, "-")
    }

    val primaryAmountText = when (entry.entryType) {
        TransactionType.CONVERT ->
            "${formatMinorAmount(entry.targetAmountMinor, entry.targetCode)}"
        else ->
            "$prefix${formatMinorAmount(entry.sourceAmountMinor, entry.sourceCode)}"
    }

    val secondaryAmountText = when (entry.entryType) {
        TransactionType.CONVERT ->
            "from ${formatMinorAmount(entry.sourceAmountMinor, entry.sourceCode)}"
        TransactionType.TRANSFER ->
            "${entry.corridor} • ${formatTimestamp(entry.createdAt)}"
        else ->
            "${entry.category} • ${formatTimestamp(entry.createdAt)}"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = entry.entryType.label,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (entry.entryType == TransactionType.CONVERT) {
                        "${entry.corridor} • ${formatTimestamp(entry.createdAt)}"
                    } else {
                        secondaryAmountText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryAmountText,
                    style = MonoAmountStyle.copy(fontSize = 14.sp),
                    color = when (entry.entryType) {
                        TransactionType.EXPENSE -> CoralNegative
                        TransactionType.TRANSFER -> ChampagneGold
                        TransactionType.INFLOW -> EmeraldBright
                        TransactionType.ALLOCATE -> ChampagneGold
                        TransactionType.CONVERT -> MaterialTheme.colorScheme.onSurface
                    }
                )
                if (entry.entryType == TransactionType.CONVERT) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = secondaryAmountText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun CorridorSparkline(
    points: List<Float>,
    accentColor: Color = EmeraldBright,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val range = (maxVal - minVal).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (points.size - 1)
        val topPad = size.height * 0.14f
        val usableH = size.height * 0.72f

        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { i, v ->
            val x = i * stepX
            val normalized = (v - minVal) / range
            val y = topPad + (1f - normalized) * usableH
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = accentColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        val lastY = topPad + (1f - ((points.last() - minVal) / range)) * usableH
        drawCircle(
            color = accentColor,
            radius = 4.dp.toPx(),
            center = Offset(size.width, lastY)
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = actionLabel,
                        tint = EmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
