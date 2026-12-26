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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BistroSettings
import com.example.data.model.VoiceLanguage
import com.example.ui.theme.VegGreen
import java.util.Locale

@Composable
fun SettingsTab(
    settings: BistroSettings,
    ttsReady: Boolean,
    bengaliAvailable: Boolean,
    onUpdateRestaurantName: (String) -> Unit,
    onToggleVoiceAlerts: () -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onUpdateSpeechSpeed: (Float) -> Unit,
    onToggleRepeat15s: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onUpdateQrBaseUrl: (String) -> Unit,
    onResetDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameDraft by remember(settings.restaurantName) { mutableStateOf(settings.restaurantName) }
    var urlDraft by remember(settings.qrBaseUrl) { mutableStateOf(settings.qrBaseUrl) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Restaurant branding card
        item {
            SettingsCard(
                title = "Restaurant Profile",
                subtitle = "Shown on printable QR cards and the customer menu banner",
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Restaurant Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_restaurant_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateRestaurantName(nameDraft) },
                    enabled = nameDraft.isNotBlank() && nameDraft.trim() != settings.restaurantName,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_restaurant_name_button")
                ) {
                    Text("Save Restaurant Name")
                }
            }
        }

        // Voice Notification System
        item {
            SettingsCard(
                title = "Voice Order Announcements",
                subtitle = if (ttsReady) {
                    "Audio chime + spoken order summary on incoming table orders"
                } else {
                    "Initializing speech engine…"
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Voice Alerts",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (settings.voiceAlertsEnabled) "Active — announcing new orders" else "Muted",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.voiceAlertsEnabled) VegGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.voiceAlertsEnabled,
                        onCheckedChange = { onToggleVoiceAlerts() },
                        modifier = Modifier.testTag("settings_voice_toggle")
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text("Announcement Language", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.voiceLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.displayName) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("voice_lang_${lang.code}")
                        )
                    }
                }
                if (settings.voiceLanguage == VoiceLanguage.BENGALI && !bengaliAvailable) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Bengali voice pack is not installed on this device; announcements will gracefully fall back to English.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Speech Speed", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = String.format(Locale.US, "%.2fx", settings.speechSpeed),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = settings.speechSpeed,
                    onValueChange = onUpdateSpeechSpeed,
                    valueRange = 0.7f..1.5f,
                    steps = 7,
                    modifier = Modifier.testTag("voice_speed_slider")
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Repeat Every 15 Seconds",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Keep reminding until pending orders are confirmed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.repeatEvery15Seconds,
                        onCheckedChange = onToggleRepeat15s,
                        modifier = Modifier.testTag("settings_repeat_toggle")
                    )
                }

                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onTestVoice,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_test_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Test Chime & Voice Announcement")
                }
            }
        }

        // QR Link Base URL
        item {
            SettingsCard(
                title = "QR Code Link Format",
                subtitle = "Appends ?table=X to each table's QR code for direct scanning",
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Base Ordering URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onUpdateQrBaseUrl(urlDraft) },
                    enabled = urlDraft.isNotBlank() && urlDraft.trim() != settings.qrBaseUrl,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Update QR Base URL")
                }
            }
        }

        // Reset Demo Data
        item {
            SettingsCard(
                title = "Demo Data & Architecture",
                subtitle = "Local real-time Room persistence abstracted via BistroRepository — ready to swap in Firebase or Supabase later.",
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                OutlinedButton(
                    onClick = onResetDemoData,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_demo_data_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Default 10 Tables & Menu")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
