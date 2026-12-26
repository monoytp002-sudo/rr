package com.example.data.model

enum class MenuCategory(val displayName: String) {
    STARTERS("Starters"),
    MAIN_COURSE("Main Course"),
    BREADS("Breads"),
    DRINKS("Drinks"),
    DESSERTS("Desserts")
}

enum class OrderStatus(val displayName: String, val shortLabel: String) {
    PENDING("Order Placed", "New"),
    CONFIRMED("Confirmed", "Confirmed"),
    PREPARING("Preparing", "Preparing"),
    SERVED("Served", "Served"),
    CANCELLED("Cancelled", "Cancelled")
}

enum class VoiceLanguage(val code: String, val displayName: String, val localeTag: String) {
    ENGLISH("en", "English", "en-IN"),
    BENGALI("bn", "বাংলা (Bengali)", "bn-IN")
}

enum class AppMode {
    ADMIN,
    CUSTOMER
}

enum class AdminTab(val label: String) {
    ORDERS("Orders"),
    TABLES("Tables"),
    MENU("Menu"),
    SETTINGS("Settings")
}

data class RestaurantTable(
    val id: Long = 0,
    val code: String, // e.g., "1", "2", "rooftop-1"
    val displayName: String, // e.g., "Table 1", "Rooftop 1"
    val sortOrder: Int = 0
)

data class MenuItem(
    val id: Long = 0,
    val name: String,
    val category: MenuCategory,
    val priceInr: Int,
    val isVeg: Boolean,
    val description: String,
    val imageUrl: String = "", // optional HTTP URL or local key: "biryani", "paneer", "cafe_snacks", "hero"
    val emoji: String = "🍽️",
    val inStock: Boolean = true
)

data class OrderItem(
    val id: Long = 0,
    val orderId: Long = 0,
    val menuItemId: Long,
    val name: String,
    val priceInr: Int,
    val quantity: Int,
    val isVeg: Boolean
)

data class Order(
    val id: Long = 0,
    val orderNumber: Int,
    val tableCode: String,
    val tableDisplayName: String,
    val items: List<OrderItem>,
    val note: String,
    val status: OrderStatus,
    val totalInr: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class BistroSettings(
    val restaurantName: String = "Demo Bistro",
    val voiceAlertsEnabled: Boolean = false,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val speechSpeed: Float = 1.0f,
    val repeatEvery15Seconds: Boolean = true,
    val qrBaseUrl: String = "https://demobistro.app/order",
    val apkDownloadUrl: String = ""
)

data class CartEntry(
    val menuItem: MenuItem,
    val quantity: Int
)
