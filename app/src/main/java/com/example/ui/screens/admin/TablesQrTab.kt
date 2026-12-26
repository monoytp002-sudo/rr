package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BistroSettings
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RestaurantTable
import com.example.ui.components.PulsingAlertDot
import com.example.ui.theme.StatusPending
import com.example.util.QrCodeGenerator

@Composable
fun TablesQrTab(
    tables: List<RestaurantTable>,
    orders: List<Order>,
    settings: BistroSettings,
    onAddNextTable: () -> Unit,
    onAddCustomTable: (name: String, code: String, onDone: () -> Unit) -> Unit,
    onDeleteTable: (RestaurantTable) -> Unit,
    onOpenTableMenu: (RestaurantTable) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Controls header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tables.size} Active Tables",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Unique scannable QR codes ready to print",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onAddNextTable,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_next_table_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Table")
                }
                OutlinedButton(
                    onClick = { showCustomDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_custom_table_button")
                ) {
                    Text("Custom")
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 180.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(tables, key = { it.id }) { table ->
                val activeCount = orders.count {
                    it.tableCode == table.code &&
                        it.status != OrderStatus.SERVED &&
                        it.status != OrderStatus.CANCELLED
                }
                val hasPending = orders.any {
                    it.tableCode == table.code && it.status == OrderStatus.PENDING
                }
                val url = remember(settings.qrBaseUrl, table.code) {
                    QrCodeGenerator.buildTableUrl(settings.qrBaseUrl, table.code)
                }
                TableQrCard(
                    restaurantName = settings.restaurantName,
                    table = table,
                    qrUrl = url,
                    activeOrderCount = activeCount,
                    hasPendingOrder = hasPending,
                    onOpenMenu = { onOpenTableMenu(table) },
                    onSavePng = {
                        QrCodeGenerator.saveCardPngToGallery(
                            context = context,
                            restaurantName = settings.restaurantName,
                            tableDisplayName = table.displayName,
                            tableCode = table.code,
                            url = url
                        ).onSuccess { filename ->
                            onNotify("Saved $filename to Pictures/DemoBistro")
                        }.onFailure { err ->
                            onNotify("Could not save PNG: ${err.message}")
                        }
                    },
                    onPrint = {
                        QrCodeGenerator.printQrCard(
                            context = context,
                            restaurantName = settings.restaurantName,
                            tableDisplayName = table.displayName,
                            url = url
                        )
                    },
                    onShare = {
                        QrCodeGenerator.shareQrCard(
                            context = context,
                            restaurantName = settings.restaurantName,
                            tableDisplayName = table.displayName,
                            tableCode = table.code,
                            url = url
                        ).onFailure { err ->
                            onNotify("Could not share QR card: ${err.message}")
                        }
                    },
                    onDelete = { onDeleteTable(table) }
                )
            }
        }
    }

    if (showCustomDialog) {
        AddCustomTableDialog(
            onDismiss = { showCustomDialog = false },
            onAdd = { name, code ->
                onAddCustomTable(name, code) { showCustomDialog = false }
            }
        )
    }
}

@Composable
private fun TableQrCard(
    restaurantName: String,
    table: RestaurantTable,
    qrUrl: String,
    activeOrderCount: Int,
    hasPendingOrder: Boolean,
    onOpenMenu: () -> Unit,
    onSavePng: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val qrBitmap = remember(qrUrl) {
        QrCodeGenerator.generateQrBitmap(qrUrl, 360).asImageBitmap()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasPendingOrder) 2.dp else 1.dp,
            color = if (hasPendingOrder) StatusPending else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("table_qr_card_${table.code}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.TableRestaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = table.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (activeOrderCount > 0) {
                    if (hasPendingOrder) {
                        PulsingAlertDot(size = 8.dp)
                        Spacer(Modifier.width(4.dp))
                    }
                    Surface(
                        color = if (hasPendingOrder) StatusPending else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$activeOrderCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasPendingOrder) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Scannable QR frame
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(10.dp)
            ) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = "${stringResource(R.string.cd_qr_code)} for ${table.displayName}",
                    modifier = Modifier.size(144.dp)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "$restaurantName • ?table=${table.code}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onOpenMenu,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_table_${table.code}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Test Menu", maxLines = 1)
            }

            Spacer(Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onSavePng,
                    modifier = Modifier.testTag("save_qr_${table.code}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Save QR PNG",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onPrint,
                    modifier = Modifier.testTag("print_qr_${table.code}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = "Print QR Card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_qr_${table.code}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share QR Card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_table_${table.code}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Remove table",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCustomTableDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, code: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Create named zones like Rooftop 1, Garden 2, or Table 12.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Table Name") },
                    placeholder = { Text("e.g. Rooftop 1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_table_name_input")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("URL Table Code (optional)") },
                    placeholder = { Text("e.g. rooftop-1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_table_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, code) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_custom_table")
            ) {
                Text("Create Table")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
