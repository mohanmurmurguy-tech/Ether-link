package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.core.designsystem.LocalEtherLinkGlass
import com.example.core.designsystem.LocalEtherLinkStatusColors
import com.example.core.designsystem.MonoTextStyles
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.TrafficSample
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class BadgeTone { POSITIVE, WARNING, ERROR, ACCENT, NEUTRAL }

/**
 * Smoked frosted-glass container card with diagonal light-catching rim border.
 */
@Composable
fun EtherCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp = 16.dp,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = if (borderColor != null) {
        Brush.linearGradient(listOf(borderColor, borderColor))
    } else {
        Brush.linearGradient(
            0f to glass.cardRimStart,
            0.55f to glass.cardRimEnd.copy(alpha = glass.cardRimEnd.alpha * 1.4f),
            1f to glass.cardRimEnd
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, rimBrush, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Signature Indigo-Cobalt liquid-glass hero card with organic aurora glow blobs,
 * subtle '+' grid accent, inner glass rim, and stacked deck depth shadow underneath.
 */
@Composable
fun AuroraHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 26.dp,
    contentPadding: Dp = 20.dp,
    showDeckLayer: Boolean = true,
    showPlusGrid: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier.fillMaxWidth()) {
        if (showDeckLayer) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .matchParentSize()
                    .padding(top = 12.dp)
                    .offsetY(8.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(glass.heroDeckShadow.copy(alpha = if (glass.isDark) 0.72f else 0.25f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (glass.isDark) 0.08f else 0.14f),
                        RoundedCornerShape(cornerRadius)
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 10.dp,
                    shape = shape,
                    ambientColor = glass.heroBaseStart.copy(alpha = 0.45f),
                    spotColor = glass.heroBaseStart.copy(alpha = 0.45f)
                )
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        0f to glass.heroBaseStart,
                        0.48f to glass.heroBaseMid,
                        1f to glass.heroBaseEnd
                    )
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                // Soft aurora light blobs (original procedural mesh)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.heroBlobBright, Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.18f),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.22f, size.height * 0.18f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.heroBlobSoft, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.76f),
                        radius = size.width * 0.56f
                    ),
                    radius = size.width * 0.56f,
                    center = Offset(size.width * 0.85f, size.height * 0.76f)
                )
                // Soft misty inner wave sheen near bottom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.55f, size.height * 1.05f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.55f, size.height * 1.05f)
                )

                if (showPlusGrid) {
                    val step = 16.dp.toPx()
                    val arm = 2.6.dp.toPx()
                    val strokeW = 1.1.dp.toPx()
                    val cols = 5
                    val rows = 4
                    val startX = size.width - (cols * step) - 10.dp.toPx()
                    val startY = 16.dp.toPx()
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            // Subtle fade away from top-right corner
                            val weight = ((c + 1f) / cols) * ((rows - r).toFloat() / rows)
                            if (weight > 0.22f) {
                                val cx = startX + c * step
                                val cy = startY + r * step
                                val pColor = glass.plusPattern.copy(alpha = glass.plusPattern.alpha * (0.4f + 0.6f * weight))
                                drawLine(pColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = strokeW, cap = StrokeCap.Round)
                                drawLine(pColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = strokeW, cap = StrokeCap.Round)
                            }
                        }
                    }
                }
            }

            // Glass rim highlight
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.28f),
                            0.4f to Color.White.copy(alpha = 0.08f),
                            1f to Color.White.copy(alpha = 0.04f)
                        ),
                        shape = shape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

private fun Modifier.offsetY(y: Dp): Modifier = this.offset(y = y)

@Composable
fun GlassIconSquircle(
    icon: ImageVector,
    contentDescription: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 40.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 13.dp,
    backgroundColor: Color? = null
) {
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor ?: glass.squircleBg)
            .border(1.dp, glass.squircleRim, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun FrostedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    fillColor: Color = Color.White.copy(alpha = 0.90f),
    trackColor: Color = Color.White.copy(alpha = 0.16f)
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(fillColor.copy(alpha = 0.72f), fillColor)
                        )
                    )
            )
        }
    }
}

/**
 * Primary Indigo-Cobalt glowing pill button with inner luminous rim.
 */
@Composable
fun GlassActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
) {
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(50)
    val bgBrush = Brush.linearGradient(
        0f to glass.heroBaseStart.copy(alpha = if (enabled) 1f else 0.45f),
        1f to glass.heroBaseMid.copy(alpha = if (enabled) 1f else 0.45f)
    )

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = glass.heroBaseStart.copy(alpha = 0.5f),
                spotColor = glass.heroBaseStart.copy(alpha = 0.5f)
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.34f else 0.10f),
                        Color.White.copy(alpha = if (enabled) 0.08f else 0.02f)
                    )
                ),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (enabled) 1f else 0.6f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.6f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Warm burnt-coral glass pill button for high-attention actions (Cancel Test / Clear).
 */
@Composable
fun CoralGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp
) {
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = glass.coralTop.copy(alpha = 0.5f),
                spotColor = glass.coralTop.copy(alpha = 0.5f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    0f to glass.coralTop,
                    1f to glass.coralBottom
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f))
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ExpandableOptionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badgeText: String? = null,
    badgeTone: BadgeTone = BadgeTone.NEUTRAL,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val glass = LocalEtherLinkGlass.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.78f),
        label = "chevron_rotate"
    )
    val shape = RoundedCornerShape(22.dp)
    val rimBrush = Brush.linearGradient(
        0f to if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.48f) else glass.cardRimStart,
        1f to if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else glass.cardRimEnd
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, rimBrush, shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (headerTestTag != null) Modifier.testTag(headerTestTag) else Modifier)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    GlassIconSquircle(
                        icon = icon,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 40.dp,
                        iconSize = 19.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = badgeText, tone = badgeTone, compact = true)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = 320f)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = 360f)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    pulse: Boolean = false,
    compact: Boolean = false
) {
    val statusColors = LocalEtherLinkStatusColors.current
    val (bg, fg) = when (tone) {
        BadgeTone.POSITIVE -> statusColors.connectedContainer to statusColors.connected
        BadgeTone.WARNING -> statusColors.warningContainer to statusColors.warning
        BadgeTone.ERROR -> statusColors.errorContainer to statusColors.error
        BadgeTone.ACCENT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        BadgeTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dotAlpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "status_pulse")
        val a by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        a
    } else 1f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 6.dp else 7.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = dotAlpha))
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun ethernetStatusTone(status: EthernetLinkStatus): BadgeTone = when (status) {
    EthernetLinkStatus.CONNECTED_VALIDATED -> BadgeTone.POSITIVE
    EthernetLinkStatus.CONNECTED_UNVALIDATED -> BadgeTone.WARNING
    EthernetLinkStatus.LINK_NO_INTERNET -> BadgeTone.WARNING
    EthernetLinkStatus.DISCONNECTED -> BadgeTone.ERROR
}

fun ethernetStatusLabel(status: EthernetLinkStatus): String = when (status) {
    EthernetLinkStatus.CONNECTED_VALIDATED -> "Connected"
    EthernetLinkStatus.CONNECTED_UNVALIDATED -> "Verifying"
    EthernetLinkStatus.LINK_NO_INTERNET -> "No Internet"
    EthernetLinkStatus.DISCONNECTED -> "Disconnected"
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    unit: String? = null,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    EtherCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 16.dp,
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            GlassIconSquircle(
                icon = icon,
                contentDescription = label,
                tint = accent,
                size = 32.dp,
                iconSize = 16.dp,
                cornerRadius = 10.dp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MonoTextStyles.MetricMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!unit.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InfoKeyValueRow(
    key: String,
    value: String,
    mono: Boolean = true,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.44f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (mono) MonoTextStyles.TechnicalValue else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.56f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val glass = LocalEtherLinkGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(glass.cardRimStart, glass.cardRimEnd)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Signature Circular Ring Speed Gauge with glowing indigo center orb,
 * frosted silver-white arc, and 3D glossy spherical thumb knob.
 */
@Composable
fun SpeedGauge(
    valueMbps: Double?,
    progressFraction: Float,
    phaseLabel: String,
    unitLabel: String = "Mbps",
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalEtherLinkGlass.current
    val maxScale = when {
        (valueMbps ?: 0.0) > 500 -> 1000f
        (valueMbps ?: 0.0) > 200 -> 500f
        (valueMbps ?: 0.0) > 100 -> 250f
        else -> 150f
    }
    val targetSweep = if (isActive || valueMbps != null) {
        (((valueMbps ?: 0.0).toFloat() / maxScale).coerceIn(0.02f, 1f)) * 270f
    } else {
        progressFraction.coerceIn(0f, 1f) * 270f
    }
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(stiffness = 150f, dampingRatio = 0.85f),
        label = "gauge_sweep"
    )
    val startAngle = 135f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 17.dp.toPx()
            val inset = strokeWidth / 2f + 16.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = arcSize.width / 2f
            val innerOrbRadius = radius - strokeWidth * 0.96f

            // Ambient outer halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    center = center,
                    radius = radius + 24.dp.toPx()
                ),
                radius = radius + 24.dp.toPx(),
                center = center
            )

            // Recessed dark frosted ring track
            drawArc(
                color = Color.Black.copy(alpha = 0.28f),
                startAngle = startAngle,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth + 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = startAngle,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Glowing indigo inner orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.gaugeOrbTop,
                        glass.gaugeOrbBottom
                    ),
                    center = Offset(center.x, center.y - innerOrbRadius * 0.35f),
                    radius = innerOrbRadius * 1.45f
                ),
                radius = innerOrbRadius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.20f),
                radius = innerOrbRadius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Subtle inner sheen arc
            drawArc(
                color = Color.White.copy(alpha = 0.18f),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(center.x - innerOrbRadius + 4.dp.toPx(), center.y - innerOrbRadius + 4.dp.toPx()),
                size = Size((innerOrbRadius - 4.dp.toPx()) * 2, (innerOrbRadius - 4.dp.toPx()) * 2),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active frosted silver-white sweep arc
            if (animatedSweep > 1f) {
                drawArc(
                    color = glass.silverArc.copy(alpha = 0.28f),
                    startAngle = startAngle,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(
                            glass.silverArc.copy(alpha = 0.80f),
                            glass.silverArc
                        )
                    ),
                    startAngle = startAngle,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Signature 3D glossy spherical thumb knob
                val tipRad = (startAngle + animatedSweep) * (PI / 180.0)
                val tipX = center.x + (radius * cos(tipRad)).toFloat()
                val tipY = center.y + (radius * sin(tipRad)).toFloat()
                val knobR = 13.5.dp.toPx()

                // Soft shadow ring
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = knobR + 2.dp.toPx(),
                    center = Offset(tipX, tipY + 2.dp.toPx())
                )
                // Metallic white sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFDDE3F2),
                            Color(0xFFA8B3CF)
                        ),
                        center = Offset(tipX - knobR * 0.3f, tipY - knobR * 0.3f),
                        radius = knobR * 1.4f
                    ),
                    radius = knobR,
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = knobR,
                    center = Offset(tipX, tipY),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (valueMbps != null) Formatters.formatMbps(valueMbps) else "0.0",
                style = MonoTextStyles.MetricLarge.copy(
                    fontSize = TextUnit(36f, TextUnitType.Sp),
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFDDE4FF)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "0–${maxScale.toInt()} Mbps",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun LiveTrafficChart(
    samples: List<TrafficSample>,
    modifier: Modifier = Modifier
) {
    val downloadColor = MaterialTheme.colorScheme.primary
    val uploadColor = Color(0xFFC2CEFF)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    if (samples.size < 2) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Collecting live TrafficStats samples…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(8.dp)
    ) {
        val w = size.width
        val h = size.height
        val maxVal = max(
            1024f,
            samples.maxOf { max(it.downloadBytesPerSec, it.uploadBytesPerSec) }.toFloat() * 1.15f
        )

        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        val dlPath = Path()
        val dlFill = Path()
        val ulPath = Path()

        samples.forEachIndexed { idx, sample ->
            val x = idx * stepX
            val dlY = h - (sample.downloadBytesPerSec / maxVal) * h
            val ulY = h - (sample.uploadBytesPerSec / maxVal) * h
            if (idx == 0) {
                dlPath.moveTo(x, dlY)
                dlFill.moveTo(x, h)
                dlFill.lineTo(x, dlY)
                ulPath.moveTo(x, ulY)
            } else {
                dlPath.lineTo(x, dlY)
                dlFill.lineTo(x, dlY)
                ulPath.lineTo(x, ulY)
            }
            if (idx == samples.lastIndex) {
                dlFill.lineTo(x, h)
                dlFill.close()
            }
        }

        drawPath(
            path = dlFill,
            brush = Brush.verticalGradient(
                listOf(downloadColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = dlPath,
            color = downloadColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = ulPath,
            color = uploadColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ThroughputSparkline(
    points: List<Float>,
    modifier: Modifier = Modifier
) {
    val lineColor = LocalEtherLinkGlass.current.silverArc
    val bgColor = Color.White.copy(alpha = 0.08f)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val maxVal = max(1f, points.maxOrNull() ?: 1f) * 1.15f
        val stepX = w / (points.size - 1)
        val path = Path()
        val fill = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = h - (value / maxVal) * h
            if (idx == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, h)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fill.lineTo(x, h)
                fill.close()
            }
        }
        drawPath(
            fill,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path,
            color = lineColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
