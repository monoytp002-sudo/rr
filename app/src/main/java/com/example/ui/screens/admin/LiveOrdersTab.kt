package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.DietBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PulsingAlertDot
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingContainer
import com.example.ui.theme.StatusPreparing

private enum class OrderBucket(val label: String) {
    PENDING("New / Pending"),
    CONFIRMED("Confirmed"),
    PREPARING("Preparing"),
    COMPLETED("Completed")
}

@Composable
fun LiveOrdersTab(
    orders: List<Order>,
    onUpdateStatus: (Order, OrderStatus) -> Unit,
    onClearCompleted: () -> Unit,
    onSimulateCustomerOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedBucket by remember { mutableStateOf(OrderBucket.PENDING) }

    val pendingOrders = remember(orders) { orders.filter { it.status == OrderStatus.PENDING } }
    val confirmedOrders = remember(orders) { orders.filter { it.status == OrderStatus.CONFIRMED } }
    val preparingOrders = remember(orders) { orders.filter { it.status == OrderStatus.PREPARING } }
    val completedOrders = remember(orders) {
        orders.filter { it.status == OrderStatus.SERVED || it.status == OrderStatus.CANCELLED }
    }

    val activeList = when (selectedBucket) {
        OrderBucket.PENDING -> pendingOrders
        OrderBucket.CONFIRMED -> confirmedOrders
        OrderBucket.PREPARING -> preparingOrders
        OrderBucket.COMPLETED -> completedOrders
    }

    Column(modifier = modifier.fillMaxSize()) {
        // KPI summary strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OrderKpiCard(
                label = "New",
                count = pendingOrders.size,
                accent = StatusPending,
                highlight = pendingOrders.isNotEmpty(),
                onClick = { selectedBucket = OrderBucket.PENDING },
                modifier = Modifier.weight(1f)
            )
            OrderKpiCard(
                label = "Confirmed",
                count = confirmedOrders.size,
                accent = StatusConfirmed,
                highlight = false,
                onClick = { selectedBucket = OrderBucket.CONFIRMED },
                modifier = Modifier.weight(1f)
            )
            OrderKpiCard(
                label = "Preparing",
                count = preparingOrders.size,
                accent = StatusPreparing,
                highlight = false,
                onClick = { selectedBucket = OrderBucket.PREPARING },
                modifier = Modifier.weight(1f)
            )
            OrderKpiCard(
                label = "Done",
                count = completedOrders.size,
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                highlight = false,
                onClick = { selectedBucket = OrderBucket.COMPLETED },
                modifier = Modifier.weight(1f)
            )
        }

        // Filter tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            items(OrderBucket.entries) { bucket ->
                val count = when (bucket) {
                    OrderBucket.PENDING -> pendingOrders.size
                    OrderBucket.CONFIRMED -> confirmedOrders.size
                    OrderBucket.PREPARING -> preparingOrders.size
                    OrderBucket.COMPLETED -> completedOrders.size
                }
                val selected = selectedBucket == bucket
                Surface(
                    onClick = { selectedBucket = bucket },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("order_bucket_${bucket.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        if (bucket == OrderBucket.PENDING && count > 0 && !selected) {
                            PulsingAlertDot(size = 8.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = "${bucket.label} ($count)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (selectedBucket == OrderBucket.COMPLETED && completedOrders.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                TextButton(
                    onClick = onClearCompleted,
                    modifier = Modifier.testTag("clear_completed_orders_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Clear History")
                }
            }
        }

        if (activeList.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyStatePanel(
                        title = when (selectedBucket) {
                            OrderBucket.PENDING -> "No new orders waiting"
                            OrderBucket.CONFIRMED -> "No confirmed orders right now"
                            OrderBucket.PREPARING -> "Nothing cooking at the moment"
                            OrderBucket.COMPLETED -> "No completed orders yet"
                        },
                        subtitle = if (selectedBucket == OrderBucket.PENDING) {
                            "Place a test order from the Customer QR menu to hear the live voice alert."
                        } else {
                            "Orders will appear here automatically as you update their status."
                        },
                        icon = {
                            Icon(
                                imageVector = if (selectedBucket == OrderBucket.PENDING) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.ReceiptLong
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    )
                    if (selectedBucket == OrderBucket.PENDING) {
                        Button(
                            onClick = onSimulateCustomerOrder,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("simulate_scan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Simulate QR Table Order")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(activeList, key = { it.id }) { order ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(220)) + slideInVertically { it / 6 }
                    ) {
                        OrderTicketCard(
                            order = order,
                            onConfirm = { onUpdateStatus(order, OrderStatus.CONFIRMED) },
                            onStartPreparing = { onUpdateStatus(order, OrderStatus.PREPARING) },
                            onMarkServed = { onUpdateStatus(order, OrderStatus.SERVED) },
                            onCancel = { onUpdateStatus(order, OrderStatus.CANCELLED) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderKpiCard(
    label: String,
    count: Int,
    accent: Color,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) StatusPendingContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlight) 1.5.dp else 1.dp,
            color = if (highlight) StatusPending.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.height(68.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OrderTicketCard(
    order: Order,
    onConfirm: () -> Unit,
    onStartPreparing: () -> Unit,
    onMarkServed: () -> Unit,
    onCancel: () -> Unit
) {
    val isPending = order.status == OrderStatus.PENDING
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPending) 3.dp else 1.dp,
        border = BorderStroke(
            width = if (isPending) 2.dp else 1.dp,
            color = if (isPending) StatusPending.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row: table badge + order # + status chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = if (isPending) StatusPending else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = order.tableDisplayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isPending) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order #${order.orderNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formatTimeShort(order.createdAtMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OrderStatusChip(status = order.status)
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            // Items list
            order.items.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    DietBadge(isVeg = item.isVeg, size = 14.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${item.quantity} ×",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(34.dp)
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatInr(item.priceInr * item.quantity),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Cooking note if present
            if (order.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StickyNote2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Note: ${order.note}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            // Total row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${order.items.sumOf { it.quantity }} item(s) total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatInr(order.totalInr),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            // Action Buttons
            if (order.status != OrderStatus.SERVED && order.status != OrderStatus.CANCELLED) {
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cancel_order_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel order",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel")
                    }

                    when (order.status) {
                        OrderStatus.PENDING -> Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusConfirmed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_order_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Confirm Order")
                        }

                        OrderStatus.CONFIRMED -> Button(
                            onClick = onStartPreparing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusPreparing,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("prepare_order_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Start Preparing")
                        }

                        OrderStatus.PREPARING -> Button(
                            onClick = onMarkServed,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("serve_order_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RoomService,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Mark Served")
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}
