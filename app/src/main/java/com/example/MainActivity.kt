package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppMode
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.ui.components.DemoModeSwitcherPill
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.customer.CustomerMenuScreen
import com.example.ui.theme.BistroTheme
import com.example.ui.viewmodel.BistroViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BistroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleDeepLink(intent?.data)

        setContent {
            BistroTheme {
                DemoBistroApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleDeepLink(intent.data)
    }
}

@Composable
fun DemoBistroApp(viewModel: BistroViewModel) {
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
    val tables by viewModel.tables.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTableCode by viewModel.selectedTableCode.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val searchQuery by viewModel.customerSearch.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.customerCategory.collectAsStateWithLifecycle()
    val vegFilter by viewModel.customerVegFilter.collectAsStateWithLifecycle()
    val ttsReady by viewModel.voiceManager.ttsReady.collectAsStateWithLifecycle()
    val bengaliAvailable by viewModel.voiceManager.bengaliAvailable.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentTable = remember(tables, selectedTableCode) {
        tables.find { it.code == selectedTableCode }
            ?: RestaurantTable(code = selectedTableCode, displayName = "Table $selectedTableCode")
    }
    val tableOrders = remember(orders, currentTable.code) {
        orders.filter { it.tableCode == currentTable.code }
    }
    val pendingCount = remember(orders) {
        orders.count { it.status == OrderStatus.PENDING }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = appMode, label = "app_mode_transition") { mode ->
            when (mode) {
                AppMode.ADMIN -> AdminDashboardScreen(
                    selectedTab = adminTab,
                    onSelectTab = viewModel::selectAdminTab,
                    settings = settings,
                    tables = tables,
                    menuItems = menuItems,
                    orders = orders,
                    ttsReady = ttsReady,
                    bengaliAvailable = bengaliAvailable,
                    onToggleVoiceAlerts = viewModel::toggleVoiceAlerts,
                    onTestVoice = viewModel::testVoiceAnnouncement,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onClearCompletedOrders = viewModel::clearCompletedOrders,
                    onAddNextTable = viewModel::addNextTable,
                    onAddCustomTable = viewModel::addCustomTable,
                    onDeleteTable = viewModel::deleteTable,
                    onOpenTableMenu = { table -> viewModel.openCustomerView(table.code) },
                    onSaveMenuItem = viewModel::saveMenuItem,
                    onToggleMenuItemStock = viewModel::toggleMenuItemStock,
                    onDeleteMenuItem = viewModel::deleteMenuItem,
                    onUpdateRestaurantName = viewModel::updateRestaurantName,
                    onUpdateVoiceLanguage = viewModel::updateVoiceLanguage,
                    onUpdateSpeechSpeed = viewModel::updateSpeechSpeed,
                    onUpdateRepeat15s = viewModel::updateRepeatEvery15Seconds,
                    onUpdateQrBaseUrl = viewModel::updateQrBaseUrl,
                    onResetDemoData = viewModel::resetDemoData,
                    onNotify = viewModel::emitSnackbar
                )

                AppMode.CUSTOMER -> CustomerMenuScreen(
                    restaurantName = settings.restaurantName,
                    currentTable = currentTable,
                    allTables = tables,
                    menuItems = menuItems,
                    tableOrders = tableOrders,
                    cartQuantities = cartQuantities,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    vegFilter = vegFilter,
                    onSearchChange = viewModel::updateCustomerSearch,
                    onCategorySelect = viewModel::selectCustomerCategory,
                    onVegFilterSelect = viewModel::selectCustomerVegFilter,
                    onSwitchTable = { code -> viewModel.openCustomerView(code) },
                    onIncrement = viewModel::incrementCart,
                    onDecrement = viewModel::decrementCart,
                    onClearCart = viewModel::clearCart,
                    onPlaceOrder = viewModel::placeOrder,
                    onBackToAdmin = { viewModel.openAdminView() }
                )
            }
        }

        // Persistent Demo Helper Pill for instant switching between Admin POS and Table QR view
        DemoModeSwitcherPill(
            currentMode = appMode,
            currentTableName = currentTable.displayName,
            pendingCount = pendingCount,
            onSelectAdmin = { viewModel.openAdminView() },
            onSelectCustomer = { viewModel.openCustomerView(currentTable.code) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (appMode == AppMode.ADMIN) 86.dp else 12.dp)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 16.dp, end = 16.dp)
        )
    }
}
