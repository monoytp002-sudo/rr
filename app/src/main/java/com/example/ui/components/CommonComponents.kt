package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppMode
import com.example.data.model.MenuItem
import com.example.data.model.OrderStatus
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.StatusCancelled
import com.example.ui.theme.StatusCancelledContainer
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusConfirmedContainer
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingContainer
import com.example.ui.theme.StatusPreparing
import com.example.ui.theme.StatusPreparingContainer
import com.example.ui.theme.StatusServed
import com.example.ui.theme.StatusServedContainer
import com.example.ui.theme.VegGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Standard Indian FSSAI-style Veg (green dot inside square) / Non-Veg (red dot inside square) badge.
 */
@Composable
fun DietBadge(
    isVeg: Boolean,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val badgeColor = if (isVeg) VegGreen else NonVegRed
    val cd = stringResource(if (isVeg) R.string.cd_veg_badge else R.string.cd_nonveg_badge)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .border(1.5.dp, badgeColor, RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.48f)
                .clip(CircleShape)
                .background(badgeColor)
        )
    }
}

@Composable
fun statusColors(status: OrderStatus): Pair<Color, Color> {
    return when (status) {
        OrderStatus.PENDING -> StatusPending to StatusPendingContainer
        OrderStatus.CONFIRMED -> StatusConfirmed to StatusConfirmedContainer
        OrderStatus.PREPARING -> StatusPreparing to StatusPreparingContainer
        OrderStatus.SERVED -> StatusServed to StatusServedContainer
        OrderStatus.CANCELLED -> StatusCancelled to StatusCancelledContainer
    }
}

@Composable
fun OrderStatusChip(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = statusColors(status)
    val isPending = status == OrderStatus.PENDING
    val transition = rememberInfiniteTransition(label = "pulse_status")
    val pulseScale by if (isPending) {
        transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_scale"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = if (isPending) BorderStroke(1.dp, fg.copy(alpha = 0.35f)) else null,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = status.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun PulsingAlertDot(
    color: Color = StatusPending,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "alert_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun MenuFoodImage(
    item: MenuItem,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val localDrawable = when (item.imageUrl.trim().lowercase()) {
        "biryani" -> R.drawable.img_biryani
        "paneer" -> R.drawable.img_paneer
        "cafe_snacks" -> R.drawable.img_cafe_snacks
        "hero" -> R.drawable.img_hero_bistro
        else -> null
    }
    val model: Any? = when {
        localDrawable != null -> localDrawable
        item.imageUrl.startsWith("http://") || item.imageUrl.startsWith("https://") -> item.imageUrl
        else -> null
    }

    val previewPainter = if (LocalInspectionMode.current && localDrawable != null) {
        painterResource(localDrawable)
    } else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = item.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = item.emoji.ifBlank { "🍽️" },
                style = MaterialTheme.typography.headlineMedium
            )
        }
        if (!item.inStock) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
            ) {
                Text(
                    text = "SOLD OUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.Restaurant,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp)
        )
    }
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = CircleShape,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/**
 * Compact persistent Demo Mode Switcher pill allowing instant testing between Admin POS
 * and any Table's Customer QR menu view.
 */
@Composable
fun DemoModeSwitcherPill(
    currentMode: AppMode,
    currentTableName: String,
    pendingCount: Int,
    onSelectAdmin: () -> Unit,
    onSelectCustomer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pending_pill")
    val highlightColor by transition.animateColor(
        initialValue = StatusPending,
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "color"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(4.dp)
        ) {
            Surface(
                onClick = onSelectAdmin,
                shape = RoundedCornerShape(50),
                color = if (currentMode == AppMode.ADMIN) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("demo_switch_admin")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dashboard,
                        contentDescription = null,
                        tint = if (currentMode == AppMode.ADMIN) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (pendingCount > 0 && currentMode != AppMode.ADMIN) "Admin ($pendingCount)" else "Admin",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (currentMode == AppMode.ADMIN) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                        maxLines = 1
                    )
                    if (pendingCount > 0 && currentMode != AppMode.ADMIN) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(highlightColor)
                        )
                    }
                }
            }

            Spacer(Modifier.width(2.dp))

            Surface(
                onClick = onSelectCustomer,
                shape = RoundedCornerShape(50),
                color = if (currentMode == AppMode.CUSTOMER) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("demo_switch_customer")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = if (currentMode == AppMode.CUSTOMER) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = currentTableName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (currentMode == AppMode.CUSTOMER) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun formatTimeShort(millis: Long): String {
    val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatInr(amount: Int): String = "₹$amount"
