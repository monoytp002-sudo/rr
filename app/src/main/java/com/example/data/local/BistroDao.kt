package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BistroDao {

    // Tables
    @Query("SELECT * FROM tables ORDER BY sortOrder ASC, id ASC")
    fun observeTables(): Flow<List<TableEntity>>

    @Query("SELECT COUNT(*) FROM tables")
    suspend fun getTableCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM tables")
    suspend fun getMaxTableSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTable(table: TableEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTables(tables: List<TableEntity>)

    @Query("DELETE FROM tables WHERE id = :id")
    suspend fun deleteTableById(id: Long)

    @Query("DELETE FROM tables")
    suspend fun deleteAllTables()

    // Menu Items
    @Query("SELECT * FROM menu_items ORDER BY category ASC, name ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getMenuItemCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("UPDATE menu_items SET inStock = :inStock WHERE id = :id")
    suspend fun setMenuItemStock(id: Long, inStock: Boolean)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItemById(id: Long)

    @Query("DELETE FROM menu_items")
    suspend fun deleteAllMenuItems()

    // Orders
    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrdersWithItems(): Flow<List<OrderWithItems>>

    @Query("SELECT COALESCE(MAX(orderNumber), 100) FROM orders")
    suspend fun getMaxOrderNumber(): Int

    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Transaction
    suspend fun insertFullOrder(order: OrderEntity, items: List<OrderItemEntity>): Long {
        val orderId = insertOrder(order)
        insertOrderItems(items.map { it.copy(orderId = orderId) })
        return orderId
    }

    @Query("UPDATE orders SET status = :status, updatedAtMillis = :updatedAt WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM orders WHERE status IN ('SERVED', 'CANCELLED')")
    suspend fun deleteCompletedOrders()

    @Query("DELETE FROM orders")
    suspend fun deleteAllOrders()

    // Settings
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)
}
