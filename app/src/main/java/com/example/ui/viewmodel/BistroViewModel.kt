package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BistroDatabase
import com.example.data.model.AdminTab
import com.example.data.model.AppMode
import com.example.data.model.BistroSettings
import com.example.data.model.CartEntry
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.data.model.VoiceLanguage
import com.example.data.repository.BistroRepository
import com.example.data.repository.RoomBistroRepository
import com.example.service.VoiceAlertManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BistroViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BistroRepository = RoomBistroRepository(
        BistroDatabase.getInstance(application).bistroDao()
    )

    val voiceManager = VoiceAlertManager(application)

    val tables: StateFlow<List<RestaurantTable>> = repository.tables
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuItems: StateFlow<List<MenuItem>> = repository.menuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val orders: StateFlow<List<Order>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<BistroSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BistroSettings())

    private val _appMode = MutableStateFlow(AppMode.ADMIN)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _adminTab = MutableStateFlow(AdminTab.ORDERS)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _selectedTableCode = MutableStateFlow("1")
    val selectedTableCode: StateFlow<String> = _selectedTableCode.asStateFlow()

    // Customer cart state keyed by menuItemId
    private val _cartQuantities = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<Long, Int>> = _cartQuantities.asStateFlow()

    // Track last order ID placed by customer on current table to highlight status tracker
    private val _latestCustomerOrderId = MutableStateFlow<Long?>(null)
    val latestCustomerOrderId: StateFlow<Long?> = _latestCustomerOrderId.asStateFlow()

    // Customer menu filters
    private val _customerSearch = MutableStateFlow("")
    val customerSearch: StateFlow<String> = _customerSearch.asStateFlow()

    private val _customerCategory = MutableStateFlow<MenuCategory?>(null)
    val customerCategory: StateFlow<MenuCategory?> = _customerCategory.asStateFlow()

    private val _customerVegFilter = MutableStateFlow<Boolean?>(null) // null = All, true = Veg, false = Non-Veg
    val customerVegFilter: StateFlow<Boolean?> = _customerVegFilter.asStateFlow()

    // Snackbar messages
    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val knownOrderIds = mutableSetOf<Long>()
    private var initialOrdersLoaded = false
    private var repeatAlertJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        observeIncomingOrdersForVoice()
        observeSettingsForRepeatAlerts()
    }

    private fun observeIncomingOrdersForVoice() {
        viewModelScope.launch {
            orders.collect { orderList ->
                if (!initialOrdersLoaded) {
                    // Only treat orders created after startup as "newly arrived"
                    orderList.forEach { knownOrderIds.add(it.id) }
                    initialOrdersLoaded = true
                } else {
                    val newPending = orderList.filter {
                        it.id !in knownOrderIds && it.status == OrderStatus.PENDING
                    }
                    orderList.forEach { knownOrderIds.add(it.id) }
                    if (newPending.isNotEmpty() && settings.value.voiceAlertsEnabled) {
                        val newest = newPending.first()
                        voiceManager.announceOrder(
                            order = newest,
                            language = settings.value.voiceLanguage,
                            speed = settings.value.speechSpeed
                        )
                    }
                }
                syncRepeatAlertLoop(orderList, settings.value)
            }
        }
    }

    private fun observeSettingsForRepeatAlerts() {
        viewModelScope.launch {
            settings.collect { currentSettings ->
                syncRepeatAlertLoop(orders.value, currentSettings)
            }
        }
    }

    private fun syncRepeatAlertLoop(currentOrders: List<Order>, currentSettings: BistroSettings) {
        val pendingOrders = currentOrders.filter { it.status == OrderStatus.PENDING }
        val shouldRepeat = currentSettings.voiceAlertsEnabled &&
            currentSettings.repeatEvery15Seconds &&
            pendingOrders.isNotEmpty()

        if (shouldRepeat && repeatAlertJob?.isActive != true) {
            repeatAlertJob = viewModelScope.launch {
                while (isActive) {
                    delay(15_000L)
                    val latestSettings = settings.value
                    val stillPending = orders.value.filter { it.status == OrderStatus.PENDING }
                    if (!latestSettings.voiceAlertsEnabled || !latestSettings.repeatEvery15Seconds || stillPending.isEmpty()) {
                        break
                    }
                    // Announce the oldest unconfirmed order as a reminder
                    val oldest = stillPending.minByOrNull { it.createdAtMillis } ?: break
                    voiceManager.announceOrder(oldest, latestSettings.voiceLanguage, latestSettings.speechSpeed)
                }
            }
        } else if (!shouldRepeat) {
            repeatAlertJob?.cancel()
            repeatAlertJob = null
        }
    }

    fun handleDeepLink(uri: Uri?) {
        val tableParam = uri?.getQueryParameter("table")?.trim()
        if (!tableParam.isNullOrBlank()) {
            openCustomerView(tableParam)
            emitSnackbar("Opened menu for table $tableParam from QR link")
        }
    }

    fun openAdminView(tab: AdminTab = _adminTab.value) {
        _adminTab.value = tab
        _appMode.value = AppMode.ADMIN
    }

    fun selectAdminTab(tab: AdminTab) {
        _adminTab.value = tab
    }

    fun openCustomerView(tableCode: String = _selectedTableCode.value) {
        val previous = _selectedTableCode.value
        _selectedTableCode.value = tableCode
        if (previous != tableCode) {
            _cartQuantities.value = emptyMap()
            _latestCustomerOrderId.value = null
        }
        _appMode.value = AppMode.CUSTOMER
    }

    // Customer filters
    fun updateCustomerSearch(query: String) {
        _customerSearch.value = query
    }

    fun selectCustomerCategory(category: MenuCategory?) {
        _customerCategory.value = category
    }

    fun selectCustomerVegFilter(isVeg: Boolean?) {
        _customerVegFilter.value = isVeg
    }

    // Cart operations
    fun incrementCart(item: MenuItem) {
        if (!item.inStock) {
            emitSnackbar("${item.name} is currently out of stock")
            return
        }
        val current = _cartQuantities.value.toMutableMap()
        current[item.id] = (current[item.id] ?: 0) + 1
        _cartQuantities.value = current
    }

    fun decrementCart(item: MenuItem) {
        val current = _cartQuantities.value.toMutableMap()
        val qty = (current[item.id] ?: 0) - 1
        if (qty <= 0) current.remove(item.id) else current[item.id] = qty
        _cartQuantities.value = current
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun getCartEntries(): List<CartEntry> {
        val quantities = _cartQuantities.value
        val byId = menuItems.value.associateBy { it.id }
        return quantities.mapNotNull { (id, qty) ->
            val item = byId[id]
            if (item != null && qty > 0) CartEntry(item, qty) else null
        }
    }

    fun placeOrder(note: String, onSuccess: (Order) -> Unit = {}) {
        val cart = getCartEntries()
        if (cart.isEmpty()) {
            emitSnackbar("Your cart is empty")
            return
        }
        val currentCode = _selectedTableCode.value
        val table = tables.value.find { it.code == currentCode }
            ?: RestaurantTable(code = currentCode, displayName = "Table $currentCode")
        viewModelScope.launch {
            val placed = repository.placeOrder(table, cart, note)
            _cartQuantities.value = emptyMap()
            _latestCustomerOrderId.value = placed.id
            emitSnackbar("Order #${placed.orderNumber} sent to kitchen!")
            onSuccess(placed)
        }
    }

    // Admin Order Actions
    fun updateOrderStatus(order: Order, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order.id, newStatus)
            emitSnackbar("Order #${order.orderNumber} (${order.tableDisplayName}) → ${newStatus.shortLabel}")
        }
    }

    fun clearCompletedOrders() {
        viewModelScope.launch {
            repository.clearCompletedOrders()
            emitSnackbar("Cleared served & cancelled orders")
        }
    }

    // Admin Table Actions
    fun addNextTable() {
        viewModelScope.launch {
            val table = repository.addNextNumberedTable()
            emitSnackbar("Added ${table.displayName}")
        }
    }

    fun addCustomTable(displayName: String, code: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addCustomTable(displayName, code)
                .onSuccess { table ->
                    emitSnackbar("Created ${table.displayName}")
                    onComplete()
                }
                .onFailure { err ->
                    emitSnackbar(err.message ?: "Could not add table")
                }
        }
    }

    fun deleteTable(table: RestaurantTable) {
        viewModelScope.launch {
            if (tables.value.size <= 1) {
                emitSnackbar("Keep at least one table")
                return@launch
            }
            repository.deleteTable(table.id)
            emitSnackbar("Removed ${table.displayName}")
        }
    }

    // Admin Menu CRUD
    fun saveMenuItem(item: MenuItem) {
        viewModelScope.launch {
            repository.saveMenuItem(item)
            val action = if (item.id == 0L) "Added" else "Updated"
            emitSnackbar("$action ${item.name}")
        }
    }

    fun toggleMenuItemStock(item: MenuItem) {
        viewModelScope.launch {
            repository.toggleMenuItemStock(item.id, !item.inStock)
            emitSnackbar("${item.name} marked ${if (!item.inStock) "In Stock" else "Out of Stock"}")
        }
    }

    fun deleteMenuItem(item: MenuItem) {
        viewModelScope.launch {
            repository.deleteMenuItem(item.id)
            emitSnackbar("Deleted ${item.name}")
        }
    }

    // Settings & Voice
    fun toggleVoiceAlerts() {
        val current = settings.value
        val enabled = !current.voiceAlertsEnabled
        viewModelScope.launch {
            repository.updateSettings(current.copy(voiceAlertsEnabled = enabled))
            if (enabled) {
                voiceManager.playChimeThenSpeak(
                    message = "Voice alerts enabled for ${current.restaurantName}.",
                    language = current.voiceLanguage,
                    speed = current.speechSpeed
                )
                emitSnackbar("Voice alerts enabled — new orders will announce aloud")
            } else {
                emitSnackbar("Voice alerts muted")
            }
        }
    }

    fun testVoiceAnnouncement() {
        val current = settings.value
        voiceManager.testVoice(
            restaurantName = current.restaurantName,
            language = current.voiceLanguage,
            speed = current.speechSpeed
        )
        emitSnackbar("Playing test voice announcement…")
    }

    fun updateRestaurantName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(restaurantName = trimmed))
            emitSnackbar("Restaurant name updated to $trimmed")
        }
    }

    fun updateVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(voiceLanguage = language))
            if (language == VoiceLanguage.BENGALI && !voiceManager.bengaliAvailable.value) {
                emitSnackbar("Bengali TTS voice pack not installed on device — using English fallback")
            } else {
                emitSnackbar("Voice language set to ${language.displayName}")
            }
        }
    }

    fun updateSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(speechSpeed = speed))
        }
    }

    fun updateRepeatEvery15Seconds(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(repeatEvery15Seconds = enabled))
        }
    }

    fun updateQrBaseUrl(url: String) {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.updateSettings(settings.value.copy(qrBaseUrl = trimmed))
            emitSnackbar("QR URL updated")
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            _cartQuantities.value = emptyMap()
            repository.resetDemoData()
            emitSnackbar("Demo data restored (10 tables, 10 dishes)")
        }
    }

    fun emitSnackbar(message: String) {
        viewModelScope.launch {
            _snackbar.emit(message)
        }
    }

    override fun onCleared() {
        repeatAlertJob?.cancel()
        voiceManager.release()
        super.onCleared()
    }
}
