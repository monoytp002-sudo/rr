package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "tables",
    indices = [Index(value = ["code"], unique = true)]
)
data class TableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val displayName: String,
    val sortOrder: Int
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val priceInr: Int,
    val isVeg: Boolean,
    val description: String,
    val imageUrl: String,
    val emoji: String,
    val inStock: Boolean
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: Int,
    val tableCode: String,
    val tableDisplayName: String,
    val note: String,
    val status: String,
    val totalInr: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val menuItemId: Long,
    val name: String,
    val priceInr: Int,
    val quantity: Int,
    val isVeg: Boolean
)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val restaurantName: String,
    val voiceAlertsEnabled: Boolean,
    val voiceLanguageCode: String,
    val speechSpeed: Float,
    val repeatEvery15Seconds: Boolean,
    val qrBaseUrl: String,
    val apkDownloadUrl: String = ""
)
