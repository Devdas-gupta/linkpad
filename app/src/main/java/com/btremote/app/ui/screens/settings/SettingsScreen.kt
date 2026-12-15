package com.btremote.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mouse
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.bluetooth.ConnectionState
import com.btremote.app.bluetooth.deviceName
import com.btremote.app.data.AppPreferences
import com.btremote.app.data.HostProfile
import com.btremote.app.data.HostProfilesState
import com.btremote.app.ui.theme.synth

private const val GITHUB_URL = "https://github.com/Devdas-gupta/linkpad"
private const val DEVELOPER_NAME = "Devdas Kumar"

private val tabs = listOf(
    "Controls" to Icons.Outlined.Tune,
    "Mouse" to Icons.Outlined.Mouse,
    "Keyboard" to Icons.Outlined.Keyboard,
    "Profiles" to Icons.Outlined.Devices,
    "Display" to Icons.Outlined.Brightness6,
    "About" to Icons.Outlined.Info
)

private val OsOptions = listOf(
    "Auto" to "auto",
    "Mac" to "mac",
    "Win" to "windows",
    "Linux" to "linux",
    "Steam Deck" to "steamdeck"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    var selected by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        ScrollableTabRow(
            selectedTabIndex = selected,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(icon, label, modifier = Modifier.size(18.dp)) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { -it } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally { -it } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { it } + fadeOut(tween(180)))
                    }
                },
                label = "settingsTabContent"
            ) { sel ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = 28.dp)
                ) {
                    when (sel) {
                        0 -> ControlsTab(prefs, viewModel)
                        1 -> MouseTab(prefs, viewModel)
                        2 -> KeyboardTab(prefs, viewModel)
                        3 -> ProfilesTab(profilesState, viewModel)
                        4 -> DisplayTab(prefs, viewModel)
                        5 -> AboutTab(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsTab(p: AppPreferences, vm: SettingsViewModel) {
    SectionLabel("VISIBLE CONTROLS")
    SettingRow(icon = Icons.Outlined.Tune, title = "Show media controls",
        trailing = { Toggle(p.showMediaButtons, vm::setShowMediaButtons) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Tune, title = "Show Windows shortcuts",
        trailing = { Toggle(p.showShortcutsWin, vm::setShowShortcutsWin) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Tune, title = "Show macOS shortcuts",
        trailing = { Toggle(p.showShortcutsMac, vm::setShowShortcutsMac) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.SportsEsports, title = "Show Steam Deck shortcuts",
        subtitle = "STEAM, Quick Access, Overlay, KRunner, Term Copy/Paste",
        trailing = { Toggle(p.showShortcutsDeck, vm::setShowShortcutsDeck) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Tune, title = "Show Android nav buttons",
        subtitle = "Back, Home, Recents row in Touchpad tab",
        trailing = { Toggle(p.showAndroidNavButtons, vm::setShowAndroidNavButtons) })

    SectionLabel("REMOTE TAB DEFAULT")
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SegmentedRow(
            options = listOf("Auto (Profile)" to "auto", "TV" to "tv", "Steam Deck" to "deck"),
            selectedValue = p.remoteMode,
            onSelect = vm::setRemoteMode
        )
    }

    SectionLabel("VOLUME BUTTONS")
    VolumeButtonOptions(
        selected = p.volumeButtonAction,
        onSelect = vm::setVolumeButtonAction
    )
}

@Composable
private fun MouseTab(p: AppPreferences, vm: SettingsViewModel) {
    SectionLabel("POINTER")
    SliderSetting(icon = Icons.Outlined.Mouse, title = "Pointer speed",
        value = p.pointerSpeed, range = 1..20, onChange = vm::setPointerSpeed)
    DividerThin()
    SliderSetting(icon = Icons.Outlined.Mouse, title = "Scroll speed",
        value = p.scrollSpeed, range = 1..10, onChange = vm::setScrollSpeed)
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Pointer acceleration",
        subtitle = "Precision at slow speed, faster flicks across wide screens",
        trailing = { Toggle(p.pointerAcceleration, vm::setPointerAcceleration) })

    SectionLabel("MAC & MULTI-FINGER GESTURES")
    SettingRow(icon = Icons.Outlined.Gesture, title = "Natural scrolling",
        subtitle = "Content follows finger movement (macOS trackpad feel)",
        trailing = { Toggle(p.naturalScrolling, vm::setNaturalScrolling) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Gesture, title = "2-finger pinch to zoom",
        subtitle = "Pinch / spread sends Zoom Out / Zoom In",
        trailing = { Toggle(p.pinchToZoomEnabled, vm::setPinchToZoomEnabled) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Gesture, title = "3-finger & 4-finger gestures",
        subtitle = "Mission Control, Exposé, Spaces, Spotlight, Launchpad, Deck",
        trailing = { Toggle(p.multiFingerGesturesEnabled, vm::setMultiFingerGesturesEnabled) })
    if (p.multiFingerGesturesEnabled) {
        DividerThin()
        SettingRow(icon = Icons.Outlined.Gesture, title = "3-finger drag (Mac style)",
            subtitle = "Drag windows/selections with 3 fingers instead of 3-finger swipes",
            trailing = { Toggle(p.threeFingerDragEnabled, vm::setThreeFingerDragEnabled) })
        DividerThin()
        SettingRow(icon = Icons.Outlined.Gesture, title = "Natural swipe direction",
            subtitle = "Matches macOS Trackpad space & app-switch direction",
            trailing = { Toggle(p.naturalGestureSwipes, vm::setNaturalGestureSwipes) })

        SectionLabel("3-FINGER TAP ACTION")
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            PillChoiceRow(
                options = listOf(
                    "Middle Click" to "middle_click",
                    "Look Up" to "lookup",
                    "Mission Ctrl" to "mission_control",
                    "Off" to "disabled"
                ),
                selectedValue = p.threeFingerTapAction,
                onSelect = vm::setThreeFingerTapAction
            )
        }

        SectionLabel("4-FINGER TAP ACTION")
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            PillChoiceRow(
                options = listOf(
                    "Spotlight / Menu" to "spotlight",
                    "Screenshot" to "screenshot",
                    "Desktop" to "show_desktop",
                    "Off" to "disabled"
                ),
                selectedValue = p.fourFingerTapAction,
                onSelect = vm::setFourFingerTapAction
            )
        }

        SectionLabel("4-FINGER SWIPE LEFT / RIGHT")
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            PillChoiceRow(
                options = listOf(
                    "App Switch" to "app_switch",
                    "Browser Back/Fwd" to "browser_nav",
                    "Spaces" to "spaces"
                ),
                selectedValue = p.fourFingerHorizontalAction,
                onSelect = vm::setFourFingerHorizontalAction
            )
        }
    }

    SectionLabel("BUTTON LAYOUT")
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SegmentedRow(
            options = listOf("Left+Right" to "left_right", "L+M+R" to "left_middle_right"),
            selectedValue = p.mouseButtonLayout,
            onSelect = vm::setMouseButtonLayout
        )
    }
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SegmentedRow(
            options = listOf("Top" to "top", "Bottom" to "bottom"),
            selectedValue = p.mouseButtonsPosition,
            onSelect = vm::setMouseButtonsPosition
        )
    }

    SectionLabel("SCROLL STRIP SIDE")
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SegmentedRow(
            options = listOf("Left" to "left", "Right" to "right"),
            selectedValue = p.scrollBarPosition,
            onSelect = vm::setScrollBarPosition
        )
    }

    SectionLabel("AIR MOUSE")
    SliderSetting(icon = Icons.Outlined.Mouse, title = "Sensitivity",
        value = p.airMouseSensitivity, range = 1..20, onChange = vm::setAirMouseSensitivity)
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Air mouse enabled",
        subtitle = "Use phone tilt to move pointer",
        trailing = { Toggle(p.airMouseEnabled, vm::setAirMouseEnabled) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Reverse direction",
        subtitle = "Invert tilt for natural feel",
        trailing = { Toggle(p.airMouseInvert, vm::setAirMouseInvert) })
    if (vm.isGameModeAvailable()) {
        DividerThin()
        SettingRow(icon = Icons.Outlined.Mouse, title = "Game mode (no drift)",
            subtitle = "Sensor fusion · drift-free · works on all screens",
            trailing = { Toggle(p.airMouseGameMode, vm::setAirMouseGameMode) })
    }

    SectionLabel("AIR MOUSE BUTTONS")
    SettingRow(icon = Icons.Outlined.Mouse, title = "Show LEFT click",
        trailing = { Toggle(p.airMouseShowLeft, vm::setAirMouseShowLeft) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Show RIGHT click",
        trailing = { Toggle(p.airMouseShowRight, vm::setAirMouseShowRight) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Show MIDDLE click",
        trailing = { Toggle(p.airMouseShowMiddle, vm::setAirMouseShowMiddle) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Mouse, title = "Show RESET",
        trailing = { Toggle(p.airMouseShowReset, vm::setAirMouseShowReset) })
}

@Composable
private fun KeyboardTab(p: AppPreferences, vm: SettingsViewModel) {
    SectionLabel("DEFAULT TARGET OS")
    Text(
        "Used when active profile is set to Auto",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp)
    )
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        PillChoiceRow(
            options = OsOptions,
            selectedValue = p.targetOs,
            onSelect = vm::setTargetOs
        )
    }

    SectionLabel("INPUT")
    SettingRow(icon = Icons.Outlined.Keyboard, title = "Direct input mode",
        subtitle = "Forward hardware keyboard presses as raw HID",
        trailing = { Toggle(p.directInputMode, vm::setDirectInputMode) })

    SectionLabel("KEYBOARD SECTIONS")
    SettingRow(icon = Icons.Outlined.Keyboard, title = "Custom shortcuts",
        subtitle = "My Shortcuts row",
        trailing = { Toggle(p.showCustomShortcuts, vm::setShowCustomShortcuts) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Keyboard, title = "Function keys",
        subtitle = "F1 through F12",
        trailing = { Toggle(p.showFKeys, vm::setShowFKeys) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Keyboard, title = "Edit keys",
        subtitle = "Backspace, Del, Home, End, PgUp, PgDn, Insert",
        trailing = { Toggle(p.showEdit, vm::setShowEdit) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Keyboard, title = "Navigation arrows",
        subtitle = "Arrow cluster",
        trailing = { Toggle(p.showArrows, vm::setShowArrows) })
}

@Composable
private fun ProfilesTab(state: HostProfilesState, vm: SettingsViewModel) {
    SectionLabel("ACTIVE PROFILE")
    Text(
        "Switch profile to remember a different host (Mac / PC / Steam Deck / iPad / TV). Each profile keeps its own target OS and last device for one-tap reconnect.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )

    val hasDeckProfile = state.profiles.any { it.targetOs == "steamdeck" }
    if (!hasDeckProfile) {
        OutlinedButton(
            onClick = { vm.addProfile("Steam Deck", "steamdeck") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Outlined.SportsEsports, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("QUICK ADD STEAM DECK PROFILE", style = MaterialTheme.typography.labelLarge)
        }
    }

    state.profiles.forEach { profile ->
        ProfileRow(
            profile = profile,
            isActive = profile.id == state.activeId,
            canDelete = state.profiles.size > 1,
            onSelect = { vm.setActiveProfile(profile.id) },
            onRename = { vm.renameProfile(profile.id, it) },
            onSetOs = { vm.setProfileTargetOs(profile.id, it) },
            onDelete = { vm.removeProfile(profile.id) }
        )
        DividerThin()
    }

    AddProfileBlock(onAdd = { name, os -> vm.addProfile(name, os) })
}

@Composable
private fun ProfileRow(
    profile: HostProfile,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onRename: (String) -> Unit,
    onSetOs: (String) -> Unit,
    onDelete: () -> Unit
) {
    var editing by remember(profile.id) { mutableStateOf(false) }
    var nameDraft by remember(profile.id) { mutableStateOf(profile.name) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
            )
            Spacer(Modifier.width(12.dp))
            if (editing) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (nameDraft.isNotBlank()) onRename(nameDraft.trim())
                    editing = false
                }) {
                    Icon(Icons.Outlined.Check, "Save", tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    val subtitle = buildString {
                        append("OS: ${profile.targetOs}")
                        if (profile.lastDeviceName.isNotBlank()) append("  ·  Last: ${profile.lastDeviceName}")
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!isActive) {
                    Button(
                        onClick = onSelect,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) { Text("USE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary) }
                } else {
                    Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Outlined.Edit, "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        PillChoiceRow(
            options = OsOptions,
            selectedValue = profile.targetOs,
            onSelect = onSetOs
        )
    }
}

@Composable
private fun AddProfileBlock(onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var os by remember { mutableStateOf("auto") }

    SectionLabel("ADD PROFILE")
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text("Profile name (e.g. Steam Deck, Living Room TV)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        PillChoiceRow(
            options = OsOptions,
            selectedValue = os,
            onSelect = { os = it }
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (name.isNotBlank()) {
                    onAdd(name.trim(), os)
                    name = ""
                    os = "auto"
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Text("ADD PROFILE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun DisplayTab(p: AppPreferences, vm: SettingsViewModel) {
    SectionLabel("THEME")
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SegmentedRow(
            options = listOf("Light" to "light", "Dark" to "dark", "System" to "system"),
            selectedValue = p.themeMode,
            onSelect = vm::setThemeMode
        )
    }

    SectionLabel("BEHAVIOUR")
    SettingRow(icon = Icons.Outlined.Brightness6, title = "Keep screen on",
        trailing = { Toggle(p.keepScreenOn, vm::setKeepScreenOn) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Brightness6, title = "Show over lock screen",
        trailing = { Toggle(p.showOverLockScreen, vm::setShowOverLockScreen) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Brightness6, title = "Touch vibrations",
        trailing = { Toggle(p.touchVibrations, vm::setTouchVibrations) })
    DividerThin()
    SettingRow(icon = Icons.Outlined.Brightness6, title = "Fullscreen mode",
        trailing = { Toggle(p.fullscreenMode, vm::setFullscreenMode) })
    DividerThin()
    SettingRow(
        icon = Icons.Outlined.Brightness6,
        title = "Run in background",
        subtitle = "Keep connected with a status bar notification",
        trailing = { Toggle(p.backgroundServiceNotification, vm::setBackgroundServiceNotification) }
    )
}

@Composable
private fun AboutTab(vm: SettingsViewModel) {
    val context = LocalContext.current
    val palette = MaterialTheme.synth
    val connState by vm.connectionState.collectAsStateWithLifecycle()
    val appRegistered by vm.appRegistered.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column {
                Text("LINKPAD", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                val versionName = remember {
                    runCatching {
                        val info = context.packageManager.getPackageInfo(context.packageName, 0)
                        "v${info.versionName} (Build ${info.longVersionCode})"
                    }.getOrDefault("Unknown version")
                }
                Text(
                    versionName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Wireless keyboard, multi-touch trackpad, Steam Deck & media remote over Bluetooth.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        SectionLabel("CONNECTION DIAGNOSTICS")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagnosticRow("Bluetooth Hardware", if (vm.isBluetoothSupported()) "Supported" else "Missing", vm.isBluetoothSupported())
            DiagnosticRow("Bluetooth Adapter", if (vm.isBluetoothEnabled()) "Enabled" else "Off", vm.isBluetoothEnabled())
            DiagnosticRow(
                "BT Permissions",
                if (vm.hasConnectPermission() && vm.hasScanPermission()) "Granted" else "Missing",
                vm.hasConnectPermission() && vm.hasScanPermission()
            )
            DiagnosticRow("HID Profile", if (appRegistered) "Registered" else "Not registered", appRegistered)
            val linkText = when (val s = connState) {
                is ConnectionState.Connected -> "Connected (${s.deviceName ?: s.device.address})"
                is ConnectionState.Connecting -> "Connecting…"
                is ConnectionState.Error -> s.message
                else -> "Disconnected"
            }
            DiagnosticRow("Active Link", linkText, connState is ConnectionState.Connected)
            DiagnosticRow(
                "Air Mouse Gyro",
                when {
                    vm.isGameModeAvailable() -> "Game Rotation Vector"
                    vm.isSensorAvailable() -> "Classic Gyroscope"
                    else -> "Unavailable"
                },
                vm.isSensorAvailable(),
                neutralColor = palette.cyan
            )
        }

        SectionLabel("DEVELOPER")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(DEVELOPER_NAME, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Author and maintainer", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SectionLabel("SOURCE")
        Text(
            "View the source on GitHub. Open issues for bugs in Touchpad, Deck, Media or any other screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            GitHubMark(tint = MaterialTheme.colorScheme.onPrimary, size = 22.dp)
            Spacer(Modifier.width(10.dp))
            Text("VIEW ON GITHUB", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    ok: Boolean,
    neutralColor: Color? = null
) {
    val palette = MaterialTheme.synth
    val badgeColor = if (ok) (neutralColor ?: palette.green) else palette.error
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = badgeColor,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private val VolumeButtonModes = listOf(
    Triple("remote",             "Host volume",       "Volume keys change the connected computer or TV's volume"),
    Triple("system",             "Phone volume",      "Volume keys control this phone as usual"),
    Triple("left_click",         "Left click",        "Both volume keys send a left mouse click"),
    Triple("right_click",        "Right click",       "Both volume keys send a right mouse click"),
    Triple("up_left_down_right", "Vol\u2191 left \u00b7 Vol\u2193 right", "Volume up left-clicks, volume down right-clicks"),
    Triple("up_right_down_left", "Vol\u2191 right \u00b7 Vol\u2193 left", "Volume up right-clicks, volume down left-clicks"),
    Triple("disabled",           "Do nothing",        "Volume keys are ignored while Linkpad is open")
)

@Composable
private fun VolumeButtonOptions(selected: String, onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VolumeButtonModes.forEach { (value, label, description) ->
            val isSelected = selected == value
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = isSelected, onClick = null)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@Composable
private fun SliderSetting(
    icon: ImageVector,
    title: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    var localValue by remember(value) { mutableFloatStateOf(value.toFloat()) }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                "${localValue.toInt()}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onChange(localValue.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.padding(start = 32.dp)
        )
    }
}

@Composable
private fun Toggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.surface,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
private fun DividerThin() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 48.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SegmentedRow(
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { idx, (label, value) ->
            SegmentedButton(
                selected = selectedValue == value,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillChoiceRow(
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, value) ->
            val selected = selectedValue == value
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val GitHubMarkVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "GitHubMark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.EvenOdd
        ) {
            moveTo(12f, 0.297f)
            curveTo(5.373f, 0.297f, 0f, 5.67f, 0f, 12.297f)
            curveToRelative(0f, 5.302f, 3.438f, 9.8f, 8.205f, 11.387f)
            curveToRelative(0.6f, 0.111f, 0.82f, -0.26f, 0.82f, -0.577f)
            curveToRelative(0f, -0.286f, -0.011f, -1.231f, -0.017f, -2.234f)
            curveToRelative(-3.338f, 0.726f, -4.042f, -1.416f, -4.042f, -1.416f)
            curveToRelative(-0.546f, -1.387f, -1.333f, -1.756f, -1.333f, -1.756f)
            curveToRelative(-1.089f, -0.745f, 0.083f, -0.729f, 0.083f, -0.729f)
            curveToRelative(1.205f, 0.084f, 1.838f, 1.236f, 1.838f, 1.236f)
            curveToRelative(1.07f, 1.835f, 2.807f, 1.305f, 3.492f, 0.998f)
            curveToRelative(0.108f, -0.776f, 0.418f, -1.305f, 0.762f, -1.604f)
            curveToRelative(-2.665f, -0.303f, -5.466f, -1.332f, -5.466f, -5.93f)
            curveToRelative(0f, -1.31f, 0.469f, -2.381f, 1.236f, -3.221f)
            curveToRelative(-0.124f, -0.303f, -0.535f, -1.524f, 0.117f, -3.176f)
            curveToRelative(0f, 0f, 1.008f, -0.322f, 3.301f, 1.23f)
            curveToRelative(0.957f, -0.266f, 1.983f, -0.399f, 3.003f, -0.404f)
            curveToRelative(1.02f, 0.005f, 2.047f, 0.138f, 3.006f, 0.404f)
            curveToRelative(2.291f, -1.552f, 3.297f, -1.23f, 3.297f, -1.23f)
            curveToRelative(0.653f, 1.653f, 0.242f, 2.874f, 0.118f, 3.176f)
            curveToRelative(0.77f, 0.84f, 1.235f, 1.911f, 1.235f, 3.221f)
            curveToRelative(0f, 4.609f, -2.806f, 5.624f, -5.479f, 5.921f)
            curveToRelative(0.43f, 0.372f, 0.814f, 1.103f, 0.814f, 2.222f)
            curveToRelative(0f, 1.606f, -0.014f, 2.898f, -0.014f, 3.293f)
            curveToRelative(0f, 0.319f, 0.216f, 0.694f, 0.825f, 0.576f)
            curveToRelative(4.765f, -1.589f, 8.199f, -6.086f, 8.199f, -11.386f)
            curveToRelative(0f, -6.627f, -5.373f, -12f, -12f, -12f)
            close()
        }
    }.build()
}

@Composable
private fun GitHubMark(tint: Color, size: Dp) {
    Icon(
        imageVector = GitHubMarkVector,
        contentDescription = "GitHub",
        tint = tint,
        modifier = Modifier.size(size)
    )
}
