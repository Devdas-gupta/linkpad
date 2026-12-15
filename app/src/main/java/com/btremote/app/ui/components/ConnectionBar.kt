package com.btremote.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.deviceAddress
import com.btremote.app.bluetooth.deviceName
import com.btremote.app.bluetooth.isConnected
import com.btremote.app.data.PairedDeviceEntry
import com.btremote.app.ui.theme.synth

/**
 * Connection bar with a drop-down device switcher and 1-tap Quick Reconnect.
 */
@Composable
fun ConnectionBar(
    state: ConnectionState,
    modifier: Modifier = Modifier,
    pairedHistory: List<PairedDeviceEntry> = emptyList(),
    onClick: () -> Unit = {},
    quickPairLabel: String? = null,
    onQuickPair: (() -> Unit)? = null,
    onSwitchDevice: ((PairedDeviceEntry) -> Unit)? = null,
    onScanRequested: (() -> Unit)? = null,
    onDisconnect: (() -> Unit)? = null,
    onForgetDevice: ((PairedDeviceEntry) -> Unit)? = null
) {
    val palette = MaterialTheme.synth
    val connected = state.isConnected
    val connecting = state is ConnectionState.Connecting
    val connectedAddress = state.deviceAddress
    var expanded by remember { mutableStateOf(false) }

    val dotColor = when (state) {
        is ConnectionState.Connected  -> palette.green
        is ConnectionState.Connecting -> palette.violet
        is ConnectionState.Error      -> palette.error
        else                          -> MaterialTheme.colorScheme.outline
    }

    val label = when (state) {
        is ConnectionState.Connected  -> state.deviceName ?: "Connected"
        is ConnectionState.Connecting -> "Connecting to ${state.deviceName ?: "device"}…"
        is ConnectionState.Error      -> "Error: ${state.message}"
        else                          -> "Not connected"
    }

    val barBorderColor by animateColorAsState(
        targetValue = when {
            connected -> palette.green.copy(alpha = 0.42f)
            connecting -> palette.violet.copy(alpha = 0.42f)
            state is ConnectionState.Error -> palette.error.copy(alpha = 0.45f)
            else -> palette.glassBorder
        },
        animationSpec = tween(400),
        label = "barBorder"
    )

    val glowBrush = if (connected) {
        Brush.verticalGradient(listOf(palette.green.copy(alpha = 0.06f), Color.Transparent))
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (expanded) {
            BackHandler { expanded = false }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glowBrush)
                .background(palette.glassFill)
                .border(1.dp, barBorderColor, RoundedCornerShape(0.dp))
                .height(50.dp)
                .clickable {
                    if (connected || pairedHistory.isNotEmpty()) {
                        expanded = !expanded
                    } else {
                        onClick()
                    }
                }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (connecting) {
                val connectingTransition = rememberInfiniteTransition(label = "dotPulse")
                val dotPulseAlpha by connectingTransition.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                    label = "dotPulseAlpha"
                )
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp).graphicsLayer { alpha = dotPulseAlpha },
                    strokeWidth = 2.dp,
                    color = palette.violet
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Spacer(Modifier.width(10.dp))

            Text(
                text = label,
                color = when {
                    connected -> MaterialTheme.colorScheme.onSurface
                    state is ConnectionState.Error -> palette.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // 1-tap Quick Reconnect pill visible whenever disconnected & a target exists
            if (!connected && !connecting && onQuickPair != null && !quickPairLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.cyan.copy(alpha = 0.14f))
                        .border(1.dp, palette.cyan.copy(alpha = 0.40f), RoundedCornerShape(50))
                        .clickable {
                            expanded = false
                            onQuickPair()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Bolt, null, tint = palette.cyan, modifier = Modifier.size(14.dp))
                    Text(
                        "QUICK",
                        color = palette.cyan,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            if (!connected && pairedHistory.isEmpty()) {
                TextButton(onClick = onClick) {
                    Text("CONNECT", color = palette.violet, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (connected || pairedHistory.isNotEmpty()) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Expand device list",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            DeviceDropdown(
                currentDeviceName = if (connected) label else null,
                currentDeviceAddress = if (connected) connectedAddress else null,
                pairedHistory = pairedHistory,
                quickPairLabel = quickPairLabel,
                onQuickPair = onQuickPair,
                onScanRequested = {
                    expanded = false
                    onScanRequested?.invoke() ?: onClick()
                },
                onSwitchDevice = { entry ->
                    expanded = false
                    onSwitchDevice?.invoke(entry)
                },
                onDismiss = { expanded = false },
                onDisconnect = if ((connected || connecting) && onDisconnect != null) {
                    { expanded = false; onDisconnect.invoke() }
                } else null,
                onForgetDevice = onForgetDevice
            )
        }
    }
}

@Composable
private fun DeviceDropdown(
    currentDeviceName: String?,
    currentDeviceAddress: String?,
    pairedHistory: List<PairedDeviceEntry>,
    quickPairLabel: String?,
    onQuickPair: (() -> Unit)?,
    onScanRequested: () -> Unit,
    onSwitchDevice: (PairedDeviceEntry) -> Unit,
    onDismiss: () -> Unit,
    onDisconnect: (() -> Unit)? = null,
    onForgetDevice: ((PairedDeviceEntry) -> Unit)? = null
) {
    val palette = MaterialTheme.synth
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .border(1.dp, palette.glassBorder, RoundedCornerShape(0.dp))
            .padding(vertical = 6.dp)
    ) {
        if (currentDeviceName != null) {
            DropdownRow(
                label = currentDeviceName,
                sublabel = currentDeviceAddress ?: "Connected",
                isActive = true,
                onClick = onDismiss
            ) {
                Icon(Icons.Outlined.Check, null, tint = palette.green, modifier = Modifier.size(16.dp))
            }
        }
        if (onDisconnect != null) {
            DropdownRow(
                label = if (currentDeviceName != null) "Disconnect" else "Cancel connecting",
                sublabel = "End current session",
                isActive = false,
                onClick = { onDisconnect() }
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.error.copy(alpha = 0.14f))
                        .border(1.dp, palette.error.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.BluetoothDisabled, null, tint = palette.error, modifier = Modifier.size(14.dp))
                }
            }
        }

        pairedHistory.forEach { entry ->
            if (currentDeviceAddress != null && entry.address.equals(currentDeviceAddress, ignoreCase = true)) {
                return@forEach
            }
            DropdownRow(
                label = entry.name,
                sublabel = entry.address,
                isActive = false,
                onClick = { onSwitchDevice(entry) },
                trailingContent = if (onForgetDevice != null) {
                    {
                        IconButton(
                            onClick = { onForgetDevice(entry) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                "Forget",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.violet.copy(alpha = 0.14f))
                        .border(1.dp, palette.violet.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Bluetooth, null, tint = palette.violet, modifier = Modifier.size(14.dp))
                }
            }
        }

        if (onQuickPair != null && !quickPairLabel.isNullOrBlank()) {
            DropdownRow(
                label = "Quick Reconnect",
                sublabel = quickPairLabel,
                isActive = false,
                onClick = { onQuickPair(); onDismiss() }
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.cyan.copy(alpha = 0.14f))
                        .border(1.dp, palette.cyan.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Bolt, null, tint = palette.cyan, modifier = Modifier.size(15.dp))
                }
            }
        }

        DropdownRow(
            label = "Scan for devices",
            sublabel = "Discover new Bluetooth hosts",
            isActive = false,
            onClick = onScanRequested
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.cyan.copy(alpha = 0.14f))
                    .border(1.dp, palette.cyan.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Search, null, tint = palette.cyan, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun DropdownRow(
    label: String,
    sublabel: String,
    isActive: Boolean,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
    leadingIcon: @Composable () -> Unit
) {
    val palette = MaterialTheme.synth
    var pressed by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (pressed) palette.violet.copy(alpha = 0.08f)
                else Color.Transparent
            )
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leadingIcon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isActive) palette.green else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sublabel.isNotBlank()) {
                Text(
                    sublabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailingContent?.invoke()
    }
}
