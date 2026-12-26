package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminTab
import com.example.data.model.BistroSettings
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.data.model.VoiceLanguage
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusConfirmedContainer
import com.example.ui.theme.StatusPending

@Composable
fun AdminDashboardScreen(
    selectedTab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
    settings: BistroSettings,
    tables: List<RestaurantTable>,
    menuItems: List<MenuItem>,
    orders: List<Order>,
    ttsReady: Boolean,
    bengaliAvailable: Boolean,
    onToggleVoiceAlerts: () -> Unit,
    onTestVoice: () -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus) -> Unit,
    onClearCompletedOrders: () -> Unit,
    onAddNextTable: () -> Unit,
    onAddCustomTable: (String, String, () -> Unit) -> Unit,
    onDeleteTable: (RestaurantTable) -> Unit,
    onOpenTableMenu: (RestaurantTable) -> Unit,
    onSaveMenuItem: (MenuItem) -> Unit,
    onToggleMenuItemStock: (MenuItem) -> Unit,
    onDeleteMenuItem: (MenuItem) -> Unit,
    onUpdateRestaurantName: (String) -> Unit,
    onUpdateVoiceLanguage: (VoiceLanguage) -> Unit,
    onUpdateSpeechSpeed: (Float) -> Unit,
    onUpdateRepeat15s: (Boolean) -> Unit,
    onUpdateQrBaseUrl: (String) -> Unit,
    onResetDemoData: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingCount = orders.count { it.status == OrderStatus.PENDING }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 720.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Restaurant Name + Enable Voice Alerts toggle + Test Voice button
            AdminTopBar(
                restaurantName = settings.restaurantName,
                voiceEnabled = settings.voiceAlertsEnabled,
                pendingCount = pendingCount,
                onToggleVoice = onToggleVoiceAlerts,
                onTestVoice = onTestVoice
            )

            Row(modifier = Modifier.weight(1f)) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AdminTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = { AdminTabIcon(tab, selected, pendingCount) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("admin_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        AdminTab.ORDERS -> LiveOrdersTab(
                            orders = orders,
                            onUpdateStatus = onUpdateOrderStatus,
                            onClearCompleted = onClearCompletedOrders,
                            onSimulateCustomerOrder = {
                                val firstTable = tables.firstOrNull()
                                    ?: RestaurantTable(code = "1", displayName = "Table 1")
                                onOpenTableMenu(firstTable)
                            }
                        )

                        AdminTab.TABLES -> TablesQrTab(
                            tables = tables,
                            orders = orders,
                            settings = settings,
                            onAddNextTable = onAddNextTable,
                            onAddCustomTable = onAddCustomTable,
                            onDeleteTable = onDeleteTable,
                            onOpenTableMenu = onOpenTableMenu,
                            onNotify = onNotify
                        )

                        AdminTab.MENU -> MenuManagementTab(
                            menuItems = menuItems,
                            onSaveItem = onSaveMenuItem,
                            onToggleStock = onToggleMenuItemStock,
                            onDeleteItem = onDeleteMenuItem
                        )

                        AdminTab.SETTINGS -> SettingsTab(
                            settings = settings,
                            ttsReady = ttsReady,
                            bengaliAvailable = bengaliAvailable,
                            onUpdateRestaurantName = onUpdateRestaurantName,
                            onToggleVoiceAlerts = onToggleVoiceAlerts,
                            onSelectLanguage = onUpdateVoiceLanguage,
                            onUpdateSpeechSpeed = onUpdateSpeechSpeed,
                            onToggleRepeat15s = onUpdateRepeat15s,
                            onTestVoice = onTestVoice,
                            onUpdateQrBaseUrl = onUpdateQrBaseUrl,
                            onResetDemoData = onResetDemoData
                        )
                    }
                }
            }

            if (!isWide) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    AdminTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { AdminTabIcon(tab, selected, pendingCount) },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTopBar(
    restaurantName: String,
    voiceEnabled: Boolean,
    pendingCount: Int,
    onToggleVoice: () -> Unit,
    onTestVoice: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = restaurantName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pendingCount > 0) "$pendingCount order(s) awaiting confirmation" else "Kitchen & QR POS Dashboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pendingCount > 0) StatusPending else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Enable Voice Alerts toggle pill
            Surface(
                onClick = onToggleVoice,
                shape = RoundedCornerShape(50),
                color = if (voiceEnabled) StatusConfirmedContainer else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (voiceEnabled) StatusConfirmed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("top_voice_toggle_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (voiceEnabled) StatusConfirmed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (voiceEnabled) "Voice On" else "Enable Voice",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (voiceEnabled) StatusConfirmed else MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = onTestVoice,
                modifier = Modifier.testTag("top_test_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = "Test Voice Announcement",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AdminTabIcon(
    tab: AdminTab,
    selected: Boolean,
    pendingCount: Int
) {
    val icon = when (tab) {
        AdminTab.ORDERS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
        AdminTab.TABLES -> if (selected) Icons.Rounded.QrCode2 else Icons.Outlined.QrCode2
        AdminTab.MENU -> if (selected) Icons.Rounded.RestaurantMenu else Icons.Outlined.RestaurantMenu
        AdminTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    if (tab == AdminTab.ORDERS && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = StatusPending, contentColor = Color.White) {
                    Text(pendingCount.toString())
                }
            }
        ) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}
