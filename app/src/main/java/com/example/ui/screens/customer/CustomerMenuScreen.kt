package com.example.ui.screens.customer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CartEntry
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.ui.components.DietBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MenuFoodImage
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PulsingAlertDot
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPreparing
import com.example.ui.theme.VegGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerMenuScreen(
    restaurantName: String,
    currentTable: RestaurantTable,
    allTables: List<RestaurantTable>,
    menuItems: List<MenuItem>,
    tableOrders: List<Order>,
    cartQuantities: Map<Long, Int>,
    searchQuery: String,
    selectedCategory: MenuCategory?,
    vegFilter: Boolean?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (MenuCategory?) -> Unit,
    onVegFilterSelect: (Boolean?) -> Unit,
    onSwitchTable: (String) -> Unit,
    onIncrement: (MenuItem) -> Unit,
    onDecrement: (MenuItem) -> Unit,
    onClearCart: () -> Unit,
    onPlaceOrder: (note: String, onPlaced: (Order) -> Unit) -> Unit,
    onBackToAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToAdmin() }

    var showCartSheet by remember { mutableStateOf(false) }
    var showTrackerSheet by remember { mutableStateOf(false) }
    var showTablePicker by remember { mutableStateOf(false) }

    val cartEntries = remember(menuItems, cartQuantities) {
        val byId = menuItems.associateBy { it.id }
        cartQuantities.mapNotNull { (id, qty) ->
            val item = byId[id]
            if (item != null && qty > 0) CartEntry(item, qty) else null
        }
    }
    val cartCount = cartEntries.sumOf { it.quantity }
    val cartTotal = cartEntries.sumOf { it.menuItem.priceInr * it.quantity }

    val activeOrders = remember(tableOrders) {
        tableOrders.filter { it.status != OrderStatus.CANCELLED }
    }
    val latestOrder = activeOrders.firstOrNull()

    val filteredMenu = remember(menuItems, searchQuery, selectedCategory, vegFilter) {
        menuItems.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val matchesVeg = vegFilter == null || item.isVeg == vegFilter
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.displayName.lowercase().contains(q)
            matchesCat && matchesVeg && matchesSearch
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = if (cartCount > 0) 168.dp else 108.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Editorial Hero Banner: "Demo Bistro — Table #X"
            item {
                CustomerHeroBanner(
                    restaurantName = restaurantName,
                    currentTable = currentTable,
                    allTables = allTables,
                    showTablePicker = showTablePicker,
                    onTogglePicker = { showTablePicker = !showTablePicker },
                    onDismissPicker = { showTablePicker = false },
                    onPickTable = { code ->
                        showTablePicker = false
                        onSwitchTable(code)
                    },
                    onBackToAdmin = onBackToAdmin
                )
            }

            // Live Order Status Banner if table has placed an order
            if (latestOrder != null) {
                item {
                    LiveOrderMiniBanner(
                        order = latestOrder,
                        onOpenTracker = { showTrackerSheet = true },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(stringResource(R.string.search_menu_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("customer_search_input")
                )
            }

            // Veg / Non-Veg + Category Filters
            item {
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        FilterChip(
                            selected = vegFilter == null,
                            onClick = { onVegFilterSelect(null) },
                            label = { Text("All") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_diet_all")
                        )
                        FilterChip(
                            selected = vegFilter == true,
                            onClick = { onVegFilterSelect(if (vegFilter == true) null else true) },
                            leadingIcon = { DietBadge(isVeg = true, size = 12.dp) },
                            label = { Text("Veg") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_diet_veg")
                        )
                        FilterChip(
                            selected = vegFilter == false,
                            onClick = { onVegFilterSelect(if (vegFilter == false) null else false) },
                            leadingIcon = { DietBadge(isVeg = false, size = 12.dp) },
                            label = { Text("Non-Veg") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_diet_nonveg")
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onCategorySelect(null) },
                                label = { Text("Full Menu") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                        items(MenuCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onCategorySelect(if (selectedCategory == cat) null else cat) },
                                label = { Text(cat.displayName) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            if (filteredMenu.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No matching dishes",
                        subtitle = "Try switching categories or clearing your search."
                    )
                }
            } else {
                items(filteredMenu, key = { it.id }) { dish ->
                    val qty = cartQuantities[dish.id] ?: 0
                    CustomerDishCard(
                        item = dish,
                        quantity = qty,
                        onIncrement = { onIncrement(dish) },
                        onDecrement = { onDecrement(dish) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Sticky Bottom Cart Bar (sits cleanly above the demo switcher pill)
        AnimatedVisibility(
            visible = cartCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 76.dp)
                .widthIn(max = 600.dp)
        ) {
            Surface(
                onClick = { showCartSheet = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("sticky_cart_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$cartCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "View Order Cart",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentTable.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = formatInr(cartTotal),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Cart Bottom Sheet
    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState
        ) {
            CartSheetContent(
                restaurantName = restaurantName,
                tableName = currentTable.displayName,
                cartEntries = cartEntries,
                totalInr = cartTotal,
                onIncrement = onIncrement,
                onDecrement = onDecrement,
                onClearCart = {
                    onClearCart()
                    showCartSheet = false
                },
                onPlaceOrder = { note ->
                    onPlaceOrder(note) {
                        showCartSheet = false
                        showTrackerSheet = true
                    }
                }
            )
        }
    }

    // Live Order Status Tracker Bottom Sheet
    if (showTrackerSheet && latestOrder != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTrackerSheet = false },
            sheetState = sheetState
        ) {
            OrderTrackerSheetContent(
                orders = tableOrders,
                tableName = currentTable.displayName,
                onClose = { showTrackerSheet = false }
            )
        }
    }
}

@Composable
private fun CustomerHeroBanner(
    restaurantName: String,
    currentTable: RestaurantTable,
    allTables: List<RestaurantTable>,
    showTablePicker: Boolean,
    onTogglePicker: () -> Unit,
    onDismissPicker: () -> Unit,
    onPickTable: (String) -> Unit,
    onBackToAdmin: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_bistro)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_bistro,
            contentDescription = stringResource(R.string.cd_restaurant_hero),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        // Top controls inside safe status bar area
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                onClick = onBackToAdmin,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.48f),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("customer_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Admin",
                        tint = Color.White
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box {
                Surface(
                    onClick = onTogglePicker,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("customer_table_picker")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableRestaurant,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = currentTable.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Switch Table",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showTablePicker,
                    onDismissRequest = onDismissPicker
                ) {
                    allTables.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.displayName) },
                            leadingIcon = {
                                if (t.code == currentTable.code) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            },
                            onClick = { onPickTable(t.code) }
                        )
                    }
                }
            }
        }

        // Bottom Title Banner: "Demo Bistro — Table #X"
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "QR TABLE ORDERING",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$restaurantName — ${currentTable.displayName}",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap items to order directly to our kitchen",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun LiveOrderMiniBanner(
    order: Order,
    onOpenTracker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenTracker,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (order.status == OrderStatus.PENDING) StatusPending.copy(alpha = 0.6f)
            else StatusConfirmed.copy(alpha = 0.55f)
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_order_mini_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (order.status == OrderStatus.PENDING) {
                PulsingAlertDot(size = 10.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = StatusConfirmed,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Order #${order.orderNumber} • ${order.status.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap to track live kitchen progress",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OrderStatusChip(status = order.status)
        }
    }
}

@Composable
private fun CustomerDishCard(
    item: MenuItem,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (item.inStock) 1f else 0.72f)
            .testTag("customer_dish_card_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DietBadge(isVeg = item.isVeg, size = 15.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (item.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = formatInr(item.priceInr),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuFoodImage(
                    item = item,
                    modifier = Modifier.size(96.dp),
                    cornerRadius = 14.dp
                )

                AnimatedContent(targetState = quantity, label = "qty_stepper") { qty ->
                    if (!item.inStock) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "Sold Out",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NonVegRed
                                )
                            }
                        }
                    } else if (qty <= 0) {
                        OutlinedButton(
                            onClick = onIncrement,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_dish_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("ADD", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onDecrement,
                                    modifier = Modifier.testTag("dec_dish_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Remove one ${item.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = qty.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = onIncrement,
                                    modifier = Modifier.testTag("inc_dish_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add one more ${item.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartSheetContent(
    restaurantName: String,
    tableName: String,
    cartEntries: List<CartEntry>,
    totalInr: Int,
    onIncrement: (MenuItem) -> Unit,
    onDecrement: (MenuItem) -> Unit,
    onClearCart: () -> Unit,
    onPlaceOrder: (note: String) -> Unit
) {
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your Order — $tableName",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = restaurantName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onClearCart,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Clear")
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        cartEntries.forEach { entry ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                DietBadge(isVeg = entry.menuItem.isVeg, size = 14.dp)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.menuItem.name,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = formatInr(entry.menuItem.priceInr),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onDecrement(entry.menuItem) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = "${entry.quantity}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onIncrement(entry.menuItem) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                    }
                }
                Text(
                    text = formatInr(entry.menuItem.priceInr * entry.quantity),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(56.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            leadingIcon = { Icon(Icons.Rounded.StickyNote2, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.cooking_note_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cart_cooking_note_input")
        )

        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Total Payable", style = MaterialTheme.typography.titleMedium)
            Text(
                text = formatInr(totalInr),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { onPlaceOrder(note) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("place_order_button")
        ) {
            Text(
                text = "Place Order • ${formatInr(totalInr)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OrderTrackerSheetContent(
    orders: List<Order>,
    tableName: String,
    onClose: () -> Unit
) {
    val steps = listOf(
        OrderStatus.PENDING to Icons.Rounded.ReceiptLong,
        OrderStatus.CONFIRMED to Icons.Rounded.Check,
        OrderStatus.PREPARING to Icons.Rounded.LocalFireDepartment,
        OrderStatus.SERVED to Icons.Rounded.RoomService
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Live Order Status — $tableName",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Updates automatically in real time as the kitchen progresses your order",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        orders.take(3).forEach { order ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Order #${order.orderNumber} • ${formatTimeShort(order.createdAtMillis)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OrderStatusChip(status = order.status)
                    }

                    Spacer(Modifier.height(12.dp))

                    if (order.status != OrderStatus.CANCELLED) {
                        val currentIndex = steps.indexOfFirst { it.first == order.status }.coerceAtLeast(0)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            steps.forEachIndexed { idx, (status, icon) ->
                                val reached = idx <= currentIndex
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (reached) {
                                                    when (status) {
                                                        OrderStatus.PENDING -> StatusPending
                                                        OrderStatus.CONFIRMED -> StatusConfirmed
                                                        OrderStatus.PREPARING -> StatusPreparing
                                                        else -> MaterialTheme.colorScheme.primary
                                                    }
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            )
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = status.displayName,
                                            tint = if (reached) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = status.displayName.replace("Order ", ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text(
                            text = "This order was cancelled by the kitchen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NonVegRed
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = order.items.joinToString(" • ") { "${it.quantity}× ${it.name}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (order.note.isNotBlank()) {
                        Text(
                            text = "Note: ${order.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VegGreen
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Total: ${formatInr(order.totalInr)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Button(
            onClick = onClose,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Back to Menu")
        }
        Spacer(Modifier.height(14.dp))
    }
}
