package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.MenuCategory
import com.example.data.model.VoiceLanguage

@Database(
    entities = [
        TableEntity::class,
        MenuItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        SettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BistroDatabase : RoomDatabase() {
    abstract fun bistroDao(): BistroDao

    companion object {
        @Volatile
        private var INSTANCE: BistroDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN apkDownloadUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): BistroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BistroDatabase::class.java,
                    "demo_bistro.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultTables(count: Int = 10): List<TableEntity> =
            (1..count).map { num ->
                TableEntity(
                    code = num.toString(),
                    displayName = "Table $num",
                    sortOrder = num
                )
            }

        fun defaultMenuItems(): List<MenuItemEntity> = listOf(
            MenuItemEntity(
                name = "Chicken Biryani",
                category = MenuCategory.MAIN_COURSE.name,
                priceInr = 280,
                isVeg = false,
                description = "Aromatic basmati rice slow-cooked with spiced chicken, saffron & fried onions.",
                imageUrl = "biryani",
                emoji = "🍛",
                inStock = true
            ),
            MenuItemEntity(
                name = "Paneer Butter Masala",
                category = MenuCategory.MAIN_COURSE.name,
                priceInr = 240,
                isVeg = true,
                description = "Charred cottage cheese cubes simmered in velvety tomato-cashew butter gravy.",
                imageUrl = "paneer",
                emoji = "🍲",
                inStock = true
            ),
            MenuItemEntity(
                name = "Tandoori Chicken",
                category = MenuCategory.STARTERS.name,
                priceInr = 290,
                isVeg = false,
                description = "Smoky clay-oven roasted chicken marinated in hung curd and Kashmiri chili.",
                imageUrl = "biryani",
                emoji = "🍗",
                inStock = true
            ),
            MenuItemEntity(
                name = "Veg Momos",
                category = MenuCategory.STARTERS.name,
                priceInr = 140,
                isVeg = true,
                description = "Steamed Himalayan dumplings stuffed with crisp veggies, served with fiery chutney.",
                imageUrl = "cafe_snacks",
                emoji = "🥟",
                inStock = true
            ),
            MenuItemEntity(
                name = "Masala French Fries",
                category = MenuCategory.STARTERS.name,
                priceInr = 120,
                isVeg = true,
                description = "Golden crispy potato fries tossed in zesty peri-peri bistro spice mix.",
                imageUrl = "cafe_snacks",
                emoji = "🍟",
                inStock = true
            ),
            MenuItemEntity(
                name = "Butter Naan",
                category = MenuCategory.BREADS.name,
                priceInr = 55,
                isVeg = true,
                description = "Soft tandoor-baked flatbread brushed generously with melted garlic butter.",
                imageUrl = "paneer",
                emoji = "🫓",
                inStock = true
            ),
            MenuItemEntity(
                name = "Cold Coffee",
                category = MenuCategory.DRINKS.name,
                priceInr = 150,
                isVeg = true,
                description = "Thick chilled espresso blend topped with silky froth and dark cocoa dust.",
                imageUrl = "cafe_snacks",
                emoji = "🧋",
                inStock = true
            ),
            MenuItemEntity(
                name = "Masala Chai",
                category = MenuCategory.DRINKS.name,
                priceInr = 60,
                isVeg = true,
                description = "Classic Assam tea brewed with crushed ginger, cardamom & cinnamon.",
                imageUrl = "hero",
                emoji = "☕",
                inStock = true
            ),
            MenuItemEntity(
                name = "Mango Lassi",
                category = MenuCategory.DRINKS.name,
                priceInr = 110,
                isVeg = true,
                description = "Creamy yogurt smoothie whipped with sweet Alphonso mango puree.",
                imageUrl = "hero",
                emoji = "🥭",
                inStock = true
            ),
            MenuItemEntity(
                name = "Gulab Jamun",
                category = MenuCategory.DESSERTS.name,
                priceInr = 100,
                isVeg = true,
                description = "Warm golden milk dumplings soaked in rose & saffron cardamom syrup.",
                imageUrl = "hero",
                emoji = "🍮",
                inStock = true
            )
        )

        fun defaultSettings(): SettingsEntity = SettingsEntity(
            id = 1,
            restaurantName = "Demo Bistro",
            voiceAlertsEnabled = false,
            voiceLanguageCode = VoiceLanguage.ENGLISH.code,
            speechSpeed = 1.0f,
            repeatEvery15Seconds = true,
            qrBaseUrl = "https://demobistro.app/order",
            apkDownloadUrl = ""
        )
    }
}
