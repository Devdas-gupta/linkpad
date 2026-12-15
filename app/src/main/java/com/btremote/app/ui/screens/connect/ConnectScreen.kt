package com.btremote.app.ui.screens.connect

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.DeviceCategory
import com.btremote.app.bluetooth.DiscoveredDevice
import com.btremote.app.bluetooth.deviceAddress
import com.btremote.app.bluetooth.deviceName
import com.btremote.app.data.PairedDeviceEntry
import com.btremote.app.ui.theme.synth

@Composable
fun ConnectScreen(
    modifier: Modifier = Modifier,
    viewModel: ConnectViewModel = hiltViewModel()
) {
    val results by viewModel.scanResults.collectAsStateWithLifecycle()
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val state by viewModel.connectionState.collectAsStateWithLifecycle()
    val paired by viewModel.pairedHistory.collectAsStateWithLifecycle()
    val btEnabled by viewModel.bluetoothEnabled.collectAsStateWithLifecycle()
    val btSupported = remember { viewModel.supportsBluetooth() }
    val context = LocalContext.current

    fun checkBtPermissions(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
    } else true

    var permissionGranted by remember { mutableStateOf(false) }
    val scanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        permissionGranted = checkBtPermissions()
        if (permissionGranted) viewModel.startScan()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { _ -> viewModel.refreshBluetoothEnabled() }

    LaunchedEffect(Unit) {
        viewModel.refreshBluetoothEnabled()
        permissionGranted = checkBtPermissions()
    }
    DisposableEffect(Unit) { onDispose { viewModel.stopScan() } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (!btSupported) {
            NoBluetoothCard()
            return@Column
        }

        if (!btEnabled) {
            EnableBluetoothCard(onEnable = {
                enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            })
            Spacer(Modifier.height(12.dp))
        }

        if (!permissionGranted) {
            PermissionDeniedCard()
            Spacer(Modifier.height(12.dp))
        }

        when (val s = state) {
            is ConnectionState.Connecting -> {
                ConnectingStatusCard(
                    deviceName = s.deviceName ?: s.device.address,
                    onCancel = viewModel::disconnect
                )
                Spacer(Modifier.height(12.dp))
            }
            is ConnectionState.Error -> {
                ConnectionErrorCard(
                    message = s.message,
                    onOpenBtSettings = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
            else -> Unit
        }

        ScanButton(
            scanning = scanning,
            enabled = btEnabled,
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    scanLauncher.launch(
                        arrayOf(
                            Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.BLUETOOTH_SCAN
                        )
                    )
                } else {
                    viewModel.startScan()
                }
            },
            onStop = viewModel::stopScan
        )

        if (state is ConnectionState.Connected) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = viewModel::disconnect,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    "DISCONNECT ${(state as ConnectionState.Connected).deviceName ?: ""}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (paired.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionLabel("PAIRED HISTORY")
            Spacer(Modifier.height(8.dp))
            paired.forEach { entry ->
                val isActive = state is ConnectionState.Connected &&
                    state.deviceAddress.equals(entry.address, ignoreCase = true)
                PairedRow(
                    entry = entry,
                    isConnected = isActive,
                    onClick = { viewModel.reconnect(entry) },
                    onForget = { viewModel.forget(entry) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        SectionLabel("DISCOVERED")
        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (results.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (scanning) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ScanningRings()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "Scanning for Mac, PC, Steam Deck, TV…",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        Text(
                            "No devices found — tap Scan",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { it.address }) { device ->
                        val isActive = state is ConnectionState.Connected &&
                            state.deviceAddress.equals(device.address, ignoreCase = true)
                        DeviceRow(
                            device = device,
                            isConnected = isActive,
                            onClick = { viewModel.connect(device) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectingStatusCard(deviceName: String, onCancel: () -> Unit) {
    val palette = MaterialTheme.synth
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = palette.violet
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Connecting…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(deviceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onCancel) {
                Text("CANCEL", style = MaterialTheme.typography.labelLarge, color = palette.error)
            }
        }
    }
}

@Composable
private fun ConnectionErrorCard(message: String, onOpenBtSettings: () -> Unit) {
    val palette = MaterialTheme.synth
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.error.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ErrorOutline, null, tint = palette.error, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(message, style = MaterialTheme.typography.titleSmall, color = palette.error)
                Text(
                    "Make sure host Bluetooth is discoverable. If previously paired, Forget Linkpad on host & re-pair.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenBtSettings) {
                Text("BT", style = MaterialTheme.typography.labelLarge, color = palette.cyan)
            }
        }
    }
}

@Composable
private fun ScanningRings() {
    val transition = rememberInfiniteTransition(label = "scanRings")
    val scale1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "ring1"
    )
    val alpha1 by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "ring1a"
    )
    val scale2 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1600, 533, easing = LinearEasing)),
        label = "ring2"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600, 533, easing = LinearEasing)),
        label = "ring2a"
    )
    val scale3 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1600, 1066, easing = LinearEasing)),
        label = "ring3"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600, 1066, easing = LinearEasing)),
        label = "ring3a"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(80.dp)) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .scale(scale3)
                .alpha(alpha3)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(80.dp)
                .scale(scale2)
                .alpha(alpha2)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(80.dp)
                .scale(scale1)
                .alpha(alpha1)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.BluetoothSearching,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ScanButton(scanning: Boolean, enabled: Boolean, onClick: () -> Unit, onStop: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onClick,
            modifier = Modifier.weight(1f).height(54.dp),
            shape = RoundedCornerShape(16.dp),
            enabled = enabled && !scanning,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.AutoMirrored.Outlined.BluetoothSearching, null, tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(10.dp))
            Text(
                when {
                    !enabled -> "BLUETOOTH OFF"
                    scanning -> "SCANNING…"
                    else -> "SCAN FOR DEVICES"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        if (scanning) {
            OutlinedButton(
                onClick = onStop,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("STOP", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EnableBluetoothCard(onEnable: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.BluetoothDisabled, null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Bluetooth is off", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Tap to enable and connect", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("ENABLE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun NoBluetoothCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.BluetoothDisabled, null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Bluetooth not supported",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "This device has no Bluetooth adapter, so Linkpad can't connect to a host.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun DeviceRow(
    device: DiscoveredDevice,
    isConnected: Boolean,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.synth
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isConnected) palette.green.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BluetoothBadge(categoryIcon(device.category), isConnected)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(device.address)
                        if (device.bonded) append(" · Paired")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (device.rssi != 0) {
                SignalStrength(device.rssi)
                Spacer(Modifier.width(8.dp))
            }
            if (isConnected) {
                Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = palette.green)
            } else {
                TextButton(onClick = onClick) {
                    Text("CONNECT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun PairedRow(
    entry: PairedDeviceEntry,
    isConnected: Boolean,
    onClick: () -> Unit,
    onForget: () -> Unit
) {
    val palette = MaterialTheme.synth
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isConnected) palette.green.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BluetoothBadge(Icons.Outlined.Bluetooth, isConnected)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(entry.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onForget) {
                Icon(Icons.Outlined.Delete, "Forget", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isConnected) {
                Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = palette.green)
            } else {
                TextButton(onClick = onClick) {
                    Text("RECONNECT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private fun categoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.COMPUTER -> Icons.Outlined.Computer
    DeviceCategory.TV_AUDIO -> Icons.Outlined.Tv
    DeviceCategory.PHONE -> Icons.Outlined.Smartphone
    DeviceCategory.PERIPHERAL -> Icons.Outlined.SportsEsports
    DeviceCategory.OTHER -> Icons.Outlined.Bluetooth
}

@Composable
private fun BluetoothBadge(icon: ImageVector, isConnected: Boolean) {
    val palette = MaterialTheme.synth
    val tint = if (isConnected) palette.green else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SignalStrength(rssi: Int) {
    val bars = when {
        rssi >= -55 -> 3
        rssi >= -75 -> 2
        rssi >= -90 -> 1
        else -> 0
    }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(6, 10, 14).forEachIndexed { idx, h ->
            val active = idx < bars
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
            )
        }
    }
}

@Composable
private fun PermissionDeniedCard() {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.BluetoothDisabled, null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Bluetooth permission denied",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Open Settings and grant Bluetooth permission to scan for devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .apply { data = Uri.fromParts("package", context.packageName, null) }
                    context.startActivity(intent)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("SETTINGS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onError)
            }
        }
    }
}
