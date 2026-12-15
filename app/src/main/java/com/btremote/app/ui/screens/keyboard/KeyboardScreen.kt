package com.btremote.app.ui.screens.keyboard

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.bluetooth.HidKeyCode
import com.btremote.app.bluetooth.MODIFIER_LEFT_ALT
import com.btremote.app.bluetooth.MODIFIER_LEFT_CTRL
import com.btremote.app.bluetooth.MODIFIER_LEFT_GUI
import com.btremote.app.bluetooth.MODIFIER_LEFT_SHIFT
import com.btremote.app.data.CustomShortcut
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.theme.synth

private const val SENTINEL = "\u200B" // zero-width space anchor

@Composable
fun KeyboardScreen(
    modifier: Modifier = Modifier,
    viewModel: KeyboardViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val showShortcutsWin = prefs.showShortcutsWin
    val showShortcutsMac = prefs.showShortcutsMac
    val showShortcutsDeck = prefs.showShortcutsDeck
    val showFKeys = prefs.showFKeys
    val showArrows = prefs.showArrows
    val showEdit = prefs.showEdit
    val showCustomShortcuts = prefs.showCustomShortcuts
    val targetOs by viewModel.effectiveTargetOs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val customShortcuts = prefs.customShortcuts
    val palette = MaterialTheme.synth

    var showEditor by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<CustomShortcut?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (prefs.directInputMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.cyan.copy(alpha = 0.12f))
                    .border(1.dp, palette.cyan.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.Keyboard,
                    null,
                    tint = palette.cyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Direct Input Mode active — hardware keyboard keys forward directly as raw HID",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.cyan
                )
            }
        }

        LiveTypingField(viewModel, context)

        if (showCustomShortcuts) {
            SectionLabel("MY SHORTCUTS")
            CustomShortcutRow(
                shortcuts = customShortcuts,
                targetOs = targetOs,
                onFire = { viewModel.pressCustomShortcut(it) },
                onAdd = { editingShortcut = null; showEditor = true },
                onEdit = { editingShortcut = it; showEditor = true },
                onDelete = { viewModel.removeCustomShortcut(it.id) }
            )
        }

        if (showShortcutsDeck || targetOs == "steamdeck") {
            SectionLabel("STEAM DECK SHORTCUTS")
            SteamDeckShortcuts(viewModel)
        }
        if (showShortcutsWin) {
            SectionLabel("WINDOWS SHORTCUTS")
            ShortcutChips(viewModel, "windows")
        }
        if (showShortcutsMac) {
            SectionLabel("MACOS SHORTCUTS")
            ShortcutChips(viewModel, "mac")
        }
        if (showFKeys) {
            SectionLabel("FUNCTION KEYS")
            FKeyChips(viewModel)
        }
        if (showEdit) {
            SectionLabel("EDIT")
            EditChips(viewModel)
        }
        if (showArrows) {
            SectionLabel("NAVIGATION")
            ArrowCluster(viewModel)
        }
    }

    if (showEditor) {
        CustomShortcutEditorDialog(
            existing = editingShortcut,
            onSave = { sc ->
                if (editingShortcut == null) viewModel.addCustomShortcut(sc)
                else viewModel.updateCustomShortcut(sc)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// Live Typing Field
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun LiveTypingField(viewModel: KeyboardViewModel, context: Context) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var value by remember { mutableStateOf(TextFieldValue(SENTINEL, androidx.compose.ui.text.TextRange(SENTINEL.length))) }
    var prev by remember { mutableStateOf(SENTINEL) }
    var hasFocus by remember { mutableStateOf(false) }

    fun clearLocal() {
        val reset = TextFieldValue(SENTINEL, androidx.compose.ui.text.TextRange(SENTINEL.length))
        prev = SENTINEL
        value = reset
    }

    fun showKb() {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun hideKb() { keyboardController?.hide() }

    fun pasteFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: return
        if (text.isNotEmpty()) viewModel.typeText(text)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp, max = 140.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    if (hasFocus) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(18.dp)
                )
                .padding(16.dp)
        ) {
            if (!hasFocus && prev == SENTINEL) {
                Text(
                    "Tap KEYBOARD below to type live to host…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { new ->
                    val newText = new.text
                    val oldText = prev

                    if (oldText == newText) { value = new; return@BasicTextField }

                    val oldClean = oldText.removePrefix(SENTINEL)
                    val newClean = newText.removePrefix(SENTINEL)

                    if (newText.isEmpty() || !newText.startsWith(SENTINEL)) {
                        val delete = oldClean.length + 1
                        repeat(delete) { viewModel.pressKey(HidKeyCode.BACKSPACE) }
                        clearLocal()
                        return@BasicTextField
                    }

                    var common = 0
                    val min = minOf(oldClean.length, newClean.length)
                    while (common < min && oldClean[common] == newClean[common]) common++

                    val deletions = oldClean.length - common
                    val toType = newClean.substring(common)

                    repeat(deletions) { viewModel.pressKey(HidKeyCode.BACKSPACE) }
                    for (c in toType) viewModel.typeChar(c)

                    value = new
                    prev = newText
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { hasFocus = it.isFocused }
                    .onPreviewKeyEvent { ev ->
                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (ev.key) {
                            Key.Enter, Key.NumPadEnter -> { viewModel.pressKey(HidKeyCode.ENTER); true }
                            Key.Tab -> { viewModel.pressKey(HidKeyCode.TAB); true }
                            Key.Escape -> { viewModel.pressKey(HidKeyCode.ESCAPE); true }
                            Key.Delete -> { viewModel.pressKey(HidKeyCode.DELETE); true }
                            Key.DirectionUp -> { viewModel.pressKey(HidKeyCode.UP_ARROW); true }
                            Key.DirectionDown -> { viewModel.pressKey(HidKeyCode.DOWN_ARROW); true }
                            Key.DirectionLeft -> { viewModel.pressKey(HidKeyCode.LEFT_ARROW); true }
                            Key.DirectionRight -> { viewModel.pressKey(HidKeyCode.RIGHT_ARROW); true }
                            else -> {
                                val code = ev.utf16CodePoint
                                if (code in 32..126) { viewModel.typeChar(code.toChar()); true } else false
                            }
                        }
                    },
                singleLine = false,
                maxLines = 4,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                ),
                keyboardOptions = KeyboardOptions(
                    autoCorrect = false,
                    capitalization = KeyboardCapitalization.None,
                    imeAction = ImeAction.None
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionPill(
                icon = Icons.Outlined.Clear,
                label = "CLEAR",
                modifier = Modifier.weight(1f),
                onClick = { clearLocal() }
            )
            ActionPill(
                icon = Icons.Outlined.ContentPaste,
                label = "PASTE",
                modifier = Modifier.weight(1f),
                onClick = { pasteFromClipboard() }
            )
            ActionPill(
                icon = if (hasFocus) Icons.Outlined.KeyboardHide else Icons.Outlined.Keyboard,
                label = if (hasFocus) "HIDE" else "KEYBOARD",
                modifier = Modifier.weight(1.25f),
                primary = !hasFocus,
                onClick = { if (hasFocus) hideKb() else showKb() }
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// Components
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(46.dp)
            .synthPressable(onClick = onClick)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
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
private fun SteamDeckShortcuts(viewModel: KeyboardViewModel) {
    val items = listOf(
        "STEAM" to { viewModel.pressKey(HidKeyCode.NUM_1, MODIFIER_LEFT_CTRL) },
        "••• QAM" to { viewModel.pressKey(HidKeyCode.NUM_2, MODIFIER_LEFT_CTRL) },
        "Overlay" to { viewModel.pressKey(HidKeyCode.TAB, MODIFIER_LEFT_SHIFT) },
        "Shot F12" to { viewModel.pressKey(HidKeyCode.F12) },
        "Full" to { viewModel.pressKey(HidKeyCode.ENTER, MODIFIER_LEFT_ALT) },
        "KRunner" to { viewModel.pressKey(HidKeyCode.SPACE, MODIFIER_LEFT_ALT) },
        "Overview" to { viewModel.pressKey(HidKeyCode.W, MODIFIER_LEFT_GUI) },
        "Desktop" to { viewModel.pressKey(HidKeyCode.D, MODIFIER_LEFT_GUI) },
        "Term Copy" to { viewModel.pressKey(HidKeyCode.C, MODIFIER_LEFT_CTRL or MODIFIER_LEFT_SHIFT) },
        "Term Paste" to { viewModel.pressKey(HidKeyCode.V, MODIFIER_LEFT_CTRL or MODIFIER_LEFT_SHIFT) },
        "L1" to { viewModel.pressKey(HidKeyCode.NUM_4, MODIFIER_LEFT_CTRL) },
        "R1" to { viewModel.pressKey(HidKeyCode.NUM_5, MODIFIER_LEFT_CTRL) },
        "Menu" to { viewModel.pressKey(HidKeyCode.F10, MODIFIER_LEFT_SHIFT) },
        "Esc" to { viewModel.pressKey(HidKeyCode.ESCAPE) }
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { (label, action) -> Chip(label, onClick = action) }
    }
}

@Composable
private fun ShortcutChips(viewModel: KeyboardViewModel, targetOs: String) {
    val isMac = targetOs == "mac"
    val primaryMod = if (isMac) MODIFIER_LEFT_GUI else MODIFIER_LEFT_CTRL
    val modLabel = if (isMac) "⌘" else "Ctrl"
    val baseItems = listOf(
        "Esc" to { viewModel.pressKey(HidKeyCode.ESCAPE) },
        "Tab" to { viewModel.pressKey(HidKeyCode.TAB) },
        "Enter" to { viewModel.pressKey(HidKeyCode.ENTER) },
        "Caps Lock" to { viewModel.pressKey(HidKeyCode.CAPS_LOCK) },
        "$modLabel+C" to { viewModel.pressKey(HidKeyCode.C, primaryMod) },
        "$modLabel+V" to { viewModel.pressKey(HidKeyCode.V, primaryMod) },
        "$modLabel+X" to { viewModel.pressKey(HidKeyCode.X, primaryMod) },
        "$modLabel+Z" to { viewModel.pressKey(HidKeyCode.Z, primaryMod) },
        "$modLabel+A" to { viewModel.pressKey(HidKeyCode.A, primaryMod) }
    )
    val osItems = if (isMac) {
        listOf(
            "Spotlight" to { viewModel.pressKey(HidKeyCode.SPACE, MODIFIER_LEFT_GUI) },
            "Mission Ctrl" to { viewModel.pressKey(HidKeyCode.UP_ARROW, MODIFIER_LEFT_CTRL) },
            "Exposé" to { viewModel.pressKey(HidKeyCode.DOWN_ARROW, MODIFIER_LEFT_CTRL) },
            "Space ←" to { viewModel.pressKey(HidKeyCode.LEFT_ARROW, MODIFIER_LEFT_CTRL) },
            "Space →" to { viewModel.pressKey(HidKeyCode.RIGHT_ARROW, MODIFIER_LEFT_CTRL) },
            "⌘+Tab" to { viewModel.pressKey(HidKeyCode.TAB, MODIFIER_LEFT_GUI) },
            "⌘+Q" to { viewModel.pressKey(HidKeyCode.Q, MODIFIER_LEFT_GUI) },
            "⌘+W" to { viewModel.pressKey(HidKeyCode.W, MODIFIER_LEFT_GUI) },
            "Shot" to { viewModel.pressKey(HidKeyCode.NUM_4, MODIFIER_LEFT_GUI or MODIFIER_LEFT_SHIFT) },
            "⌘" to { viewModel.pressKey(HidKeyCode.NONE, MODIFIER_LEFT_GUI) }
        )
    } else {
        listOf(
            "Task View" to { viewModel.pressKey(HidKeyCode.TAB, MODIFIER_LEFT_GUI) },
            "Desktop" to { viewModel.pressKey(HidKeyCode.D, MODIFIER_LEFT_GUI) },
            "Alt+Tab" to { viewModel.pressKey(HidKeyCode.TAB, MODIFIER_LEFT_ALT) },
            "Alt+F4" to { viewModel.pressKey(HidKeyCode.F4, MODIFIER_LEFT_ALT) },
            "Task Mgr" to { viewModel.pressKey(HidKeyCode.ESCAPE, MODIFIER_LEFT_CTRL or MODIFIER_LEFT_SHIFT) },
            "Snip" to { viewModel.pressKey(HidKeyCode.S, MODIFIER_LEFT_GUI or MODIFIER_LEFT_SHIFT) },
            "Win" to { viewModel.pressKey(HidKeyCode.NONE, MODIFIER_LEFT_GUI) }
        )
    }
    val items = baseItems + osItems
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { (label, action) -> Chip(label, onClick = action) }
    }
}

@Composable
private fun FKeyChips(viewModel: KeyboardViewModel) {
    val keys = listOf(
        "F1" to HidKeyCode.F1, "F2" to HidKeyCode.F2, "F3" to HidKeyCode.F3, "F4" to HidKeyCode.F4,
        "F5" to HidKeyCode.F5, "F6" to HidKeyCode.F6, "F7" to HidKeyCode.F7, "F8" to HidKeyCode.F8,
        "F9" to HidKeyCode.F9, "F10" to HidKeyCode.F10, "F11" to HidKeyCode.F11, "F12" to HidKeyCode.F12
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(keys) { (label, code) -> Chip(label, onClick = { viewModel.pressKey(code) }) }
    }
}

@Composable
private fun EditChips(viewModel: KeyboardViewModel) {
    val rows = listOf(
        listOf("Backspace" to HidKeyCode.BACKSPACE, "Del" to HidKeyCode.DELETE, "Home" to HidKeyCode.HOME, "End" to HidKeyCode.END),
        listOf("PgUp" to HidKeyCode.PAGE_UP, "PgDn" to HidKeyCode.PAGE_DOWN, "Insert" to HidKeyCode.INSERT)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, code) ->
                    Chip(label, modifier = Modifier.weight(1f), onClick = { viewModel.pressKey(code) })
                }
            }
        }
    }
}

@Composable
private fun ArrowCluster(viewModel: KeyboardViewModel) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Chip("↑", modifier = Modifier.size(72.dp, 56.dp), onClick = { viewModel.pressKey(HidKeyCode.UP_ARROW) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("←", modifier = Modifier.size(72.dp, 56.dp), onClick = { viewModel.pressKey(HidKeyCode.LEFT_ARROW) })
            Chip("↓", modifier = Modifier.size(72.dp, 56.dp), onClick = { viewModel.pressKey(HidKeyCode.DOWN_ARROW) })
            Chip("→", modifier = Modifier.size(72.dp, 56.dp), onClick = { viewModel.pressKey(HidKeyCode.RIGHT_ARROW) })
        }
    }
}

@Composable
private fun Chip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        targetValue = if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else MaterialTheme.colorScheme.surface,
        animationSpec = tween(80),
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (pressed) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(80),
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = textColor
        )
    }
}
