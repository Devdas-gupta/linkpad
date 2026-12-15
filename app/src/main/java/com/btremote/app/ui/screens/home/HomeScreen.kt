package com.btremote.app.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Mouse
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.isConnected
import com.btremote.app.data.HostProfile
import com.btremote.app.ui.components.ConnectionBar
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.screens.airmouse.AirMouseScreen
import com.btremote.app.ui.screens.connect.ConnectScreen
import com.btremote.app.ui.screens.keyboard.KeyboardScreen
import com.btremote.app.ui.screens.media.MediaScreen
import com.btremote.app.ui.screens.touchpad.TouchpadScreen
import com.btremote.app.ui.screens.tv.TvRemoteScreen
import com.btremote.app.ui.theme.synth

private enum class Tab {
    Touchpad, Keyboard, AirMouse, Media, Remote, Connect
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.connectionState.collectAsStateWithLifecycle()
    val quick by viewModel.quickPairTarget.collectAsStateWithLifecycle()
    val pairedHistory by viewModel.pairedHistory.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val isDeckMode by viewModel.isDeckModeActive.collectAsStateWithLifecycle()

    var current by remember { mutableStateOf(Tab.Touchpad) }
    var showProfileMenu by remember { mutableStateOf(false) }

    val activeProfile = profilesState.active
    val palette = MaterialTheme.synth

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "LINKPAD",
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                },
                actions = {
                    if (activeProfile != null) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.glassFill)
                                    .border(1.dp, palette.glassBorder, RoundedCornerShape(50))
                                    .clickable { showProfileMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = profileIcon(activeProfile.targetOs),
                                    contentDescription = null,
                                    tint = palette.cyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = activeProfile.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Switch host profile",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showProfileMenu,
                                onDismissRequest = { showProfileMenu = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                profilesState.profiles.forEach { profile ->
                                    val selected = profile.id == profilesState.activeId
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    profile.name,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) palette.cyan else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    profileOsBadge(profile.targetOs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                profileIcon(profile.targetOs),
                                                null,
                                                tint = if (selected) palette.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            { Icon(Icons.Outlined.Check, null, tint = palette.cyan, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            showProfileMenu = false
                                            viewModel.switchProfile(profile.id)
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            SynthNavBar(
                current = current,
                isDeckMode = isDeckMode,
                connectionState = state,
                onSelect = { current = it }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ConnectionBar(
                state = state,
                pairedHistory = pairedHistory,
                onClick = { current = Tab.Connect },
                quickPairLabel = quick?.name,
                onQuickPair = if (quick != null) { { viewModel.quickPair() } } else null,
                onSwitchDevice = { entry -> viewModel.reconnectTo(entry) },
                onScanRequested = { current = Tab.Connect },
                onDisconnect = { viewModel.disconnect() },
                onForgetDevice = { entry -> viewModel.forgetDevice(entry) }
            )
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
                    label = "tabContent"
                ) { tab ->
                    when (tab) {
                        Tab.Touchpad -> TouchpadScreen()
                        Tab.Keyboard -> KeyboardScreen()
                        Tab.AirMouse -> AirMouseScreen()
                        Tab.Media    -> MediaScreen()
                        Tab.Remote   -> TvRemoteScreen()
                        Tab.Connect  -> ConnectScreen()
                    }
                }
            }
        }
    }
}

private fun profileIcon(targetOs: String): ImageVector = when (targetOs.lowercase()) {
    "mac" -> Icons.Outlined.LaptopMac
    "windows", "win" -> Icons.Outlined.Computer
    "steamdeck", "deck" -> Icons.Outlined.SportsEsports
    else -> Icons.Outlined.Devices
}

private fun profileOsBadge(targetOs: String): String = when (targetOs.lowercase()) {
    "mac" -> "macOS"
    "windows", "win" -> "Windows"
    "steamdeck", "deck" -> "Steam Deck"
    "linux" -> "Linux"
    else -> "Auto"
}

// ────────────────────────────────────────────────────────────────────────────
// SoulExtender Synth Nav Bar
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun SynthNavBar(
    current: Tab,
    isDeckMode: Boolean,
    connectionState: ConnectionState,
    onSelect: (Tab) -> Unit
) {
    val palette = MaterialTheme.synth
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(palette.glassFill)
                .border(
                    1.dp,
                    palette.glassBorder,
                    RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Tab.entries.forEach { t ->
                    val label = when (t) {
                        Tab.Touchpad -> "Pad"
                        Tab.Keyboard -> "Keys"
                        Tab.AirMouse -> "Air"
                        Tab.Media -> "Media"
                        Tab.Remote -> if (isDeckMode) "Deck" else "TV"
                        Tab.Connect -> "Connect"
                    }
                    val icon = when (t) {
                        Tab.Touchpad -> Icons.Outlined.Mouse
                        Tab.Keyboard -> Icons.Outlined.Keyboard
                        Tab.AirMouse -> Icons.Outlined.Navigation
                        Tab.Media -> Icons.Outlined.PlayCircleOutline
                        Tab.Remote -> if (isDeckMode) Icons.Outlined.SportsEsports else Icons.Outlined.Tv
                        Tab.Connect -> Icons.Outlined.Bluetooth
                    }
                    val accent = when (t) {
                        Tab.Touchpad -> palette.violet
                        Tab.Keyboard -> palette.cyan
                        Tab.AirMouse -> palette.pink
                        Tab.Media -> palette.green
                        Tab.Remote -> if (isDeckMode) palette.cyan else palette.amber
                        Tab.Connect -> palette.cyan
                    }
                    val disconnectBadge = t == Tab.Connect && !connectionState.isConnected
                    SynthNavItem(
                        label = label,
                        icon = icon,
                        accent = accent,
                        selected = current == t,
                        showBadge = disconnectBadge,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelect(t) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SynthNavItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    showBadge: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.synth
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .synthPressable(scaleTarget = 0.94f, hapticOnDown = false, onClick = onClick)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    if (selected) {
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.08f))
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .then(
                    if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(15.dp))
                    else Modifier
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.4.sp),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showBadge && !selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 4.dp)
                    .clip(CircleShape)
                    .background(palette.error)
            )
        }
    }
}
