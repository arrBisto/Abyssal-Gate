package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AbyssalTypography
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.Bone
import com.example.ui.theme.BoneMuted
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinzelDecorativeFamily
import com.example.ui.theme.Crimson
import com.example.ui.theme.NumericTextStyle

@Composable
fun FiligreeCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AntiqueGold,
    glowColor: Color? = null,
    surfaceBrush: Brush = Brush.verticalGradient(listOf(CharcoalElevated, Charcoal)),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(surfaceBrush)
            .drawBehind {
                if (glowColor != null) {
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.14f),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                        style = Stroke(width = 4.dp.toPx()),
                    )
                }
                // Beveled wrought-iron & aged-bronze outer trim
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.65f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                drawRoundRect(
                    color = AntiqueGoldDark.copy(alpha = 0.40f),
                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx()),
                )
                // Four corner bronze diamond studs
                val d = 3.5.dp.toPx()
                val inset = 5.dp.toPx()
                val corners = listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset),
                )
                corners.forEach { c ->
                    val path = Path().apply {
                        moveTo(c.x, c.y - d)
                        lineTo(c.x + d, c.y)
                        lineTo(c.x, c.y + d)
                        lineTo(c.x - d, c.y)
                        close()
                    }
                    drawPath(path, borderColor.copy(alpha = 0.85f))
                }
            }
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun OrnateButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AntiqueGold,
    enabled: Boolean = true,
    testTag: String = "",
    subtitle: String? = null,
) {
    val bgTop = if (enabled) CharcoalElevated else AbyssNavy
    val bgBot = if (enabled) Charcoal else AbyssNavy
    val border = if (enabled) accentColor else AntiqueGoldDark.copy(alpha = 0.35f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .height(if (subtitle != null) 54.dp else 48.dp)
            .background(
                Brush.verticalGradient(listOf(bgTop, bgBot)),
                RoundedCornerShape(8.dp),
            )
            .drawBehind {
                if (enabled) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.35f),
                        start = Offset(8.dp.toPx(), 2.dp.toPx()),
                        end = Offset(size.width - 8.dp.toPx(), 2.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = text,
                style = AbyssalTypography.labelLarge.copy(
                    color = if (enabled) Bone else BoneMuted.copy(alpha = 0.5f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = NumericTextStyle.copy(
                        fontSize = 11.sp,
                        color = if (enabled) accentColor else BoneMuted.copy(alpha = 0.45f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun GothicScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = AntiqueGold,
) {
    val info = listState.layoutInfo
    val total = info.totalItemsCount
    if (total <= 1) return
    val visibleCount = info.visibleItemsInfo.size.coerceAtLeast(1)
    if (visibleCount >= total) return

    val firstIndex = listState.firstVisibleItemIndex.toFloat()
    val fraction = (firstIndex / (total - visibleCount).coerceAtLeast(1)).coerceIn(0f, 1f)
    val thumbFraction = (visibleCount.toFloat() / total.toFloat()).coerceIn(0.12f, 0.7f)

    Canvas(
        modifier = modifier
            .width(8.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp),
    ) {
        drawRoundRect(
            color = CharcoalElevated.copy(alpha = 0.7f),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
        val thumbH = size.height * thumbFraction
        val thumbY = (size.height - thumbH) * fraction
        drawRoundRect(
            color = thumbColor.copy(alpha = 0.85f),
            topLeft = Offset(1.dp.toPx(), thumbY),
            size = Size(size.width - 2.dp.toPx(), thumbH),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
    }
}

@Composable
fun WingedPortraitMedallion(
    @DrawableRes portraitRes: Int,
    contentDescription: String,
    accentColor: Color,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.9f)
                .clip(CircleShape)
                .background(AbyssNavy)
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), CircleShape),
        )
        Image(
            painter = painterResource(portraitRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun GothicTopBar(
    title: String,
    koins: Long,
    souls: Long,
    level: Int,
    isMuted: Boolean,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    trailingContent: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(AbyssNavy, Charcoal.copy(alpha = 0.88f)))
            )
            .border(width = 1.dp, color = AntiqueGoldDark.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = AntiqueGold,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            style = AbyssalTypography.headlineMedium.copy(color = AntiqueGold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        trailingContent()
        Spacer(Modifier.width(8.dp))
        CurrencyPill(label = "LV", value = level.toString(), color = Bone)
        Spacer(Modifier.width(6.dp))
        CurrencyPill(label = "SOULS", value = formatCompact(souls), color = com.example.ui.theme.ManaCyan)
        Spacer(Modifier.width(6.dp))
        CurrencyPill(label = "KOINS", value = "${formatCompact(koins)}K", color = AntiqueGold)
        Spacer(Modifier.width(6.dp))
        MuteControlButton(isMuted = isMuted, onToggleMute = onToggleMute)
    }
}

@Composable
fun CurrencyPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC0A0E17))
            .border(1.dp, AntiqueGoldDark.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = AbyssalTypography.labelMedium.copy(color = BoneMuted, fontSize = 10.sp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = value,
            style = NumericTextStyle.copy(color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
fun MuteControlButton(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onToggleMute,
        modifier = modifier.testTag("mute_button"),
    ) {
        Icon(
            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isMuted) "Unmute Audio" else "Mute Audio",
            tint = if (isMuted) Crimson else AntiqueGold,
            modifier = Modifier.size(22.dp),
        )
    }
}

fun formatCompact(value: Long): String = when {
    value >= 1_000_000_000L -> String.format(java.util.Locale.US, "%.2fB", value / 1_000_000_000.0)
    value >= 1_000_000L -> String.format(java.util.Locale.US, "%.2fM", value / 1_000_000.0)
    value >= 10_000L -> String.format(java.util.Locale.US, "%.1fK", value / 1_000.0)
    else -> java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(value)
}

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(java.util.Locale.US, "%02d:%02d", m, s)
}

@Composable
fun SectionDividerLabel(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(AntiqueGoldDark.copy(alpha = 0.5f)))
        Text(
            text = text,
            style = AbyssalTypography.labelMedium.copy(color = AntiqueGold, fontFamily = CinzelDecorativeFamily),
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Box(Modifier.weight(1f).height(1.dp).background(AntiqueGoldDark.copy(alpha = 0.5f)))
    }
}
