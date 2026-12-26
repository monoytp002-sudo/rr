package com.example.data.repository

import com.example.data.local.BistroDao
import com.example.data.local.BistroDatabase
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderWithItems
import com.example.data.local.SettingsEntity
import com.example.data.local.TableEntity
import com.example.data.model.BistroSettings
import com.example.data.model.CartEntry
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.data.model.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Clean repository abstraction so a cloud backend (Firebase Firestore / Supabase)
 * can be plugged in later without changing ViewModel or Compose screens.
 */
interface BistroRepository {
    val tables: Flow<List<RestaurantTable>>
    val menuItems: Flow<List<MenuItem>>
    val orders: Flow<List<Order>>
    val settings: Flow<BistroSettings>

    suspend fun ensureSeeded()
    suspend fun addNextNumberedTable(): RestaurantTable
    suspend fun addCustomTable(displayName: String, code: String): Result<RestaurantTable>
    suspend fun deleteTable(tableId: Long)

    suspend fun saveMenuItem(item: MenuItem)
    suspend fun toggleMenuItemStock(itemId: Long, inStock: Boolean)
    suspend fun deleteMenuItem(itemId: Long)

    suspend fun placeOrder(
        table: RestaurantTable,
        cart: List<CartEntry>,
        note: String
    ): Order

    suspend fun updateOrderStatus(orderId: Long, newStatus: OrderStatus)
    suspend fun clearCompletedOrders()
    suspend fun updateSettings(settings: BistroSettings)
    suspend fun resetDemoData()
}

class RoomBistroRepository(
    private val dao: BistroDao
) : BistroRepository {

    override val tables: Flow<List<RestaurantTable>> = dao.observeTables().map { list ->
        list.map { it.toDomain() }
    }

    override val menuItems: Flow<List<MenuItem>> = dao.observeMenuItems().map { list ->
        list.map { it.toDomain() }
    }

    override val orders: Flow<List<Order>> = dao.observeOrdersWithItems().map { list ->
        list.map { it.toDomain() }
    }

    override val settings: Flow<BistroSettings> = dao.observeSettings().map { entity ->
        entity?.toDomain() ?: BistroSettings()
    }

    override suspend fun ensureSeeded() {
        if (dao.getTableCount() == 0) {
            dao.insertTables(BistroDatabase.defaultTables(10))
        }
        if (dao.getMenuItemCount() == 0) {
            dao.insertMenuItems(BistroDatabase.defaultMenuItems())
        }
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(BistroDatabase.defaultSettings())
        }
    }

    override suspend fun addNextNumberedTable(): RestaurantTable {
        val nextSort = dao.getMaxTableSortOrder() + 1
        val code = nextSort.toString()
        val displayName = "Table $nextSort"
        val id = dao.insertTable(TableEntity(code = code, displayName = displayName, sortOrder = nextSort))
        return RestaurantTable(id = id, code = code, displayName = displayName, sortOrder = nextSort)
    }

    override suspend fun addCustomTable(displayName: String, code: String): Result<RestaurantTable> {
        val trimmedName = displayName.trim()
        val sanitizedCode = code.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9-]+"), "-")
            .trim('-')
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a table name."))
        }
        val finalCode = sanitizedCode.ifBlank {
            trimmedName.lowercase().replace(Regex("[^a-z0-9-]+"), "-").trim('-')
        }.ifBlank { "table-${System.currentTimeMillis() % 10000}" }

        val sortOrder = dao.getMaxTableSortOrder() + 1
        val entity = TableEntity(code = finalCode, displayName = trimmedName, sortOrder = sortOrder)
        val id = dao.insertTable(entity)
        return Result.success(RestaurantTable(id = id, code = finalCode, displayName = trimmedName, sortOrder = sortOrder))
    }

    override suspend fun deleteTable(tableId: Long) {
        dao.deleteTableById(tableId)
    }

    override suspend fun saveMenuItem(item: MenuItem) {
        val entity = item.toEntity()
        if (item.id == 0L) {
            dao.insertMenuItem(entity)
        } else {
            dao.updateMenuItem(entity)
        }
    }

    override suspend fun toggleMenuItemStock(itemId: Long, inStock: Boolean) {
        dao.setMenuItemStock(itemId, inStock)
    }

    override suspend fun deleteMenuItem(itemId: Long) {
        dao.deleteMenuItemById(itemId)
    }

    override suspend fun placeOrder(
        table: RestaurantTable,
        cart: List<CartEntry>,
        note: String
    ): Order {
        val now = System.currentTimeMillis()
        val nextNumber = dao.getMaxOrderNumber() + 1
        val total = cart.sumOf { it.menuItem.priceInr * it.quantity }
        val orderEntity = OrderEntity(
            orderNumber = nextNumber,
            tableCode = table.code,
            tableDisplayName = table.displayName,
            note = note.trim(),
            status = OrderStatus.PENDING.name,
            totalInr = total,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val itemEntities = cart.map { entry ->
            OrderItemEntity(
                orderId = 0,
                menuItemId = entry.menuItem.id,
                name = entry.menuItem.name,
                priceInr = entry.menuItem.priceInr,
                quantity = entry.quantity,
                isVeg = entry.menuItem.isVeg
            )
        }
        val orderId = dao.insertFullOrder(orderEntity, itemEntities)
        return Order(
            id = orderId,
            orderNumber = nextNumber,
            tableCode = table.code,
            tableDisplayName = table.displayName,
            items = itemEntities.map { it.copy(orderId = orderId).toDomain() },
            note = note.trim(),
            status = OrderStatus.PENDING,
            totalInr = total,
            createdAtMillis = now,
            updatedAtMillis = now
        )
    }

    override suspend fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        dao.updateOrderStatus(orderId, newStatus.name, System.currentTimeMillis())
    }

    override suspend fun clearCompletedOrders() {
        dao.deleteCompletedOrders()
    }

    override suspend fun updateSettings(settings: BistroSettings) {
        dao.upsertSettings(settings.toEntity())
    }

    override suspend fun resetDemoData() {
        dao.deleteAllOrders()
        dao.deleteAllMenuItems()
        dao.deleteAllTables()
        dao.insertTables(BistroDatabase.defaultTables(10))
        dao.insertMenuItems(BistroDatabase.defaultMenuItems())
        dao.upsertSettings(BistroDatabase.defaultSettings())
    }
}

private fun TableEntity.toDomain() = RestaurantTable(
    id = id,
    code = code,
    displayName = displayName,
    sortOrder = sortOrder
)

private fun MenuItemEntity.toDomain() = MenuItem(
    id = id,
    name = name,
    category = runCatching { MenuCategory.valueOf(category) }.getOrDefault(MenuCategory.MAIN_COURSE),
    priceInr = priceInr,
    isVeg = isVeg,
    description = description,
    imageUrl = imageUrl,
    emoji = emoji,
    inStock = inStock
)

private fun MenuItem.toEntity() = MenuItemEntity(
    id = id,
    name = name,
    category = category.name,
    priceInr = priceInr,
    isVeg = isVeg,
    description = description,
    imageUrl = imageUrl,
    emoji = emoji,
    inStock = inStock
)

private fun OrderItemEntity.toDomain() = OrderItem(
    id = id,
    orderId = orderId,
    menuItemId = menuItemId,
    name = name,
    priceInr = priceInr,
    quantity = quantity,
    isVeg = isVeg
)

private fun OrderWithItems.toDomain() = Order(
    id = order.id,
    orderNumber = order.orderNumber,
    tableCode = order.tableCode,
    tableDisplayName = order.tableDisplayName,
    items = items.map { it.toDomain() },
    note = order.note,
    status = runCatching { OrderStatus.valueOf(order.status) }.getOrDefault(OrderStatus.PENDING),
    totalInr = order.totalInr,
    createdAtMillis = order.createdAtMillis,
    updatedAtMillis = order.updatedAtMillis
)

private fun SettingsEntity.toDomain() = BistroSettings(
    restaurantName = restaurantName,
    voiceAlertsEnabled = voiceAlertsEnabled,
    voiceLanguage = VoiceLanguage.entries.find { it.code == voiceLanguageCode } ?: VoiceLanguage.ENGLISH,
    speechSpeed = speechSpeed,
    repeatEvery15Seconds = repeatEvery15Seconds,
    qrBaseUrl = qrBaseUrl,
    apkDownloadUrl = apkDownloadUrl
)

private fun BistroSettings.toEntity() = SettingsEntity(
    id = 1,
    restaurantName = restaurantName,
    voiceAlertsEnabled = voiceAlertsEnabled,
    voiceLanguageCode = voiceLanguage.code,
    speechSpeed = speechSpeed,
    repeatEvery15Seconds = repeatEvery15Seconds,
    qrBaseUrl = qrBaseUrl,
    apkDownloadUrl = apkDownloadUrl
)
