package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.ui.components.DietBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MenuFoodImage
import com.example.ui.components.formatInr
import com.example.ui.theme.NonVegRed
import com.example.ui.theme.VegGreen

@Composable
fun MenuManagementTab(
    menuItems: List<MenuItem>,
    onSaveItem: (MenuItem) -> Unit,
    onToggleStock: (MenuItem) -> Unit,
    onDeleteItem: (MenuItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(menuItems, searchQuery, selectedCategory) {
        menuItems.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
            matchesCat && matchesSearch
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Search + Add action row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search menu items…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_menu_search")
            )
            Button(
                onClick = {
                    editingItem = null
                    showAddDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("add_menu_item_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Dish")
            }
        }

        // Category pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${menuItems.size})") },
                    modifier = Modifier.height(48.dp)
                )
            }
            items(MenuCategory.entries) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = {
                        selectedCategory = if (selectedCategory == category) null else category
                    },
                    label = { Text(category.displayName) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStatePanel(
                title = "No dishes found",
                subtitle = "Try clearing your search filter or add a new item to the menu.",
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { item ->
                    AdminMenuItemCard(
                        item = item,
                        onToggleStock = { onToggleStock(item) },
                        onEdit = {
                            editingItem = item
                            showAddDialog = true
                        },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        MenuItemEditorDialog(
            initial = editingItem,
            onDismiss = { showAddDialog = false },
            onSave = { item ->
                onSaveItem(item)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AdminMenuItemCard(
    item: MenuItem,
    onToggleStock: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_menu_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MenuFoodImage(
                    item = item,
                    modifier = Modifier.size(72.dp),
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DietBadge(isVeg = item.isVeg, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = item.category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatInr(item.priceInr),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Switch(
                    checked = item.inStock,
                    onCheckedChange = { onToggleStock() },
                    modifier = Modifier.testTag("stock_switch_${item.id}")
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (item.inStock) "In Stock" else "Out of Stock",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.inStock) VegGreen else NonVegRed,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_menu_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit ${item.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_menu_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete ${item.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuItemEditorDialog(
    initial: MenuItem?,
    onDismiss: () -> Unit,
    onSave: (MenuItem) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var priceText by remember { mutableStateOf(initial?.priceInr?.toString() ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: MenuCategory.MAIN_COURSE) }
    var isVeg by remember { mutableStateOf(initial?.isVeg ?: true) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "🍽️") }
    var inStock by remember { mutableStateOf(initial?.inStock ?: true) }

    val parsedPrice = priceText.toIntOrNull()
    val valid = name.isNotBlank() && parsedPrice != null && parsedPrice > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Menu Item" else "Edit Menu Item") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input -> priceText = input.filter { it.isDigit() } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_price_input")
                    )
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(2) },
                        label = { Text("Emoji") },
                        singleLine = true,
                        modifier = Modifier.width(88.dp)
                    )
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MenuCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = isVeg,
                        onClick = { isVeg = true },
                        leadingIcon = { DietBadge(isVeg = true, size = 12.dp) },
                        label = { Text("Veg") }
                    )
                    FilterChip(
                        selected = !isVeg,
                        onClick = { isVeg = false },
                        leadingIcon = { DietBadge(isVeg = false, size = 12.dp) },
                        label = { Text("Non-Veg") }
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Image URL or key (biryani/paneer/cafe_snacks)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                    Spacer(Modifier.width(8.dp))
                    Text(if (inStock) "In Stock" else "Out of Stock")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MenuItem(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            category = category,
                            priceInr = parsedPrice ?: 100,
                            isVeg = isVeg,
                            description = description.trim(),
                            imageUrl = imageUrl.trim(),
                            emoji = emoji.trim().ifBlank { "🍽️" },
                            inStock = inStock
                        )
                    )
                },
                enabled = valid,
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Text(if (initial == null) "Add Item" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
