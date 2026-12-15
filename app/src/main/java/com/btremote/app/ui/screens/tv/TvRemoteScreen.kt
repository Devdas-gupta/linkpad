package com.btremote.app.ui.screens.tv

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Input
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.ui.components.rememberHapticTrigger
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.theme.synth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TvRemoteScreen(
    modifier: Modifier = Modifier,
    viewModel: TvRemoteViewModel = hiltViewModel()
) {
    val isDeckMode by viewModel.isDeckMode.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RemoteModeSwitcher(
            isDeckMode = isDeckMode,
            onSelectDeck = { viewModel.setDeckMode(it) }
        )

        AnimatedContent(
            targetState = isDeckMode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "remoteModeContent"
        ) { deck ->
            if (deck) {
                SteamDeckRemoteContent(viewModel)
            } else {
                TvRemoteContent(viewModel)
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun RemoteModeSwitcher(
    isDeckMode: Boolean,
    onSelectDeck: (Boolean) -> Unit
) {
    val palette = MaterialTheme.synth
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ModePill(
            label = "TV Remote",
            icon = Icons.Outlined.Tv,
            selected = !isDeckMode,
            accent = palette.amber,
            modifier = Modifier.weight(1f),
            onClick = { onSelectDeck(false) }
        )
        ModePill(
            label = "Steam Deck",
            icon = Icons.Outlined.SportsEsports,
            selected = isDeckMode,
            accent = palette.cyan,
            modifier = Modifier.weight(1f),
            onClick = { onSelectDeck(true) }
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Steam Deck Companion Controller
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun SteamDeckRemoteContent(viewModel: TvRemoteViewModel) {
    val palette = MaterialTheme.synth
    var useWasd by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── Bumpers + Primary Deck System Buttons (L1 | STEAM | ••• | R1) ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeckPillButton("L1", palette.violet, Modifier.weight(0.75f)) { viewModel.deckL1() }
            DeckHeroButton("STEAM", Icons.Outlined.SportsEsports, palette.cyan, Modifier.weight(1.25f)) {
                viewModel.deckSteamMenu()
            }
            DeckHeroButton("••• QAM", Icons.Outlined.MoreHoriz, palette.pink, Modifier.weight(1.25f)) {
                viewModel.deckQuickAccess()
            }
            DeckPillButton("R1", palette.violet, Modifier.weight(0.75f)) { viewModel.deckR1() }
        }

        // ── D-Pad / WASD + A/B/X/Y Controls ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: D-Pad or WASD Ring
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.size(168.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(palette.cyan.copy(alpha = 0.08f), MaterialTheme.colorScheme.surface)
                                )
                            )
                            .border(1.dp, palette.cyan.copy(alpha = 0.35f), CircleShape)
                    )
                    DPadArrow(
                        Icons.Outlined.ArrowUpward, "Up",
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    ) { if (useWasd) viewModel.deckWasdUp() else viewModel.dpadUp() }
                    DPadArrow(
                        Icons.Outlined.ArrowDownward, "Down",
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    ) { if (useWasd) viewModel.deckWasdDown() else viewModel.dpadDown() }
                    DPadArrow(
                        Icons.Outlined.ChevronLeft, "Left",
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                    ) { if (useWasd) viewModel.deckWasdLeft() else viewModel.dpadLeft() }
                    DPadArrow(
                        Icons.Outlined.ChevronRight, "Right",
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
                    ) { if (useWasd) viewModel.deckWasdRight() else viewModel.dpadRight() }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .synthPressable(onClick = { useWasd = !useWasd })
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, palette.cyan.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (useWasd) "WASD" else "DPAD",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = palette.cyan
                        )
                    }
                }
            }

            // Right: A/B/X/Y Diamond
            Box(
                modifier = Modifier.weight(1f).height(168.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(156.dp)) {
                    FaceButton("Y", "Sort", palette.amber, Modifier.align(Alignment.TopCenter)) {
                        viewModel.deckButtonY()
                    }
                    FaceButton("X", "Filter", palette.cyan, Modifier.align(Alignment.CenterStart)) {
                        viewModel.deckButtonX()
                    }
                    FaceButton("B", "Back", palette.error, Modifier.align(Alignment.CenterEnd)) {
                        viewModel.deckButtonB()
                    }
                    FaceButton("A", "OK", palette.green, Modifier.align(Alignment.BottomCenter)) {
                        viewModel.deckButtonA()
                    }
                }
            }
        }

        // ── Gaming Mode Actions ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvActionButton(Icons.Outlined.Menu, "Options", Modifier.weight(1f)) { viewModel.deckOptions() }
            TvActionButton(Icons.Outlined.SportsEsports, "Overlay", Modifier.weight(1f)) { viewModel.deckOverlay() }
            TvActionButton(Icons.Outlined.CameraAlt, "Shot F12", Modifier.weight(1f)) { viewModel.deckScreenshot() }
            TvActionButton(Icons.Outlined.Fullscreen, "Full", Modifier.weight(1f)) { viewModel.deckFullscreen() }
        }

        // ── Desktop Mode (KDE Plasma) & Power ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeckUtilityChip("KRunner", Modifier.weight(1f)) { viewModel.deckKRunner() }
            DeckUtilityChip("Overview", Modifier.weight(1f)) { viewModel.deckOverview() }
            DeckUtilityChip("Desktop", Modifier.weight(1f)) { viewModel.deckDesktop() }
            DeckUtilityChip("Alt+Tab", Modifier.weight(1f)) { viewModel.deckAppSwitch() }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeckUtilityChip("Super", Modifier.weight(1f)) { viewModel.deckSuper() }
            DeckUtilityChip("Term Copy", Modifier.weight(1f)) { viewModel.deckTermCopy() }
            DeckUtilityChip("Term Paste", Modifier.weight(1f)) { viewModel.deckTermPaste() }
            DeckUtilityChip("Sleep", Modifier.weight(1f)) { viewModel.deckSleep() }
        }

        // ── Volume & Brightness Bar ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvActionButton(Icons.Outlined.BrightnessLow, "Bright –", Modifier.weight(1f)) { viewModel.deckBrightnessDn() }
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeDown, "Vol –", Modifier.weight(1f)) { viewModel.volumeDown() }
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeOff, "Mute", Modifier.weight(1f)) { viewModel.mute() }
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeUp, "Vol +", Modifier.weight(1f)) { viewModel.volumeUp() }
            TvActionButton(Icons.Outlined.BrightnessHigh, "Bright +", Modifier.weight(1f)) { viewModel.deckBrightnessUp() }
        }
    }
}

@Composable
private fun DeckHeroButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .height(50.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.14f))
            .border(1.dp, if (pressed) accent else accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun DeckPillButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(50.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (pressed) accent else MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (pressed) accent else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FaceButton(
    letter: String,
    hint: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(54.dp)
            .synthPressable(scaleTarget = 0.88f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(CircleShape)
            .background(if (pressed) accent.copy(alpha = 0.30f) else accent.copy(alpha = 0.14f))
            .border(1.5.dp, if (pressed) accent else accent.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                letter,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                hint,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeckUtilityChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(42.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.3.sp),
            color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Classic TV Remote Content
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun TvRemoteContent(viewModel: TvRemoteViewModel) {
    val palette = MaterialTheme.synth
    var isPlaying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── Top system row: Power | Input | Back | Home | Menu ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TvSystemButton(Icons.Outlined.PowerSettingsNew, "Power", palette.error) { viewModel.power() }
            TvSystemButton(Icons.AutoMirrored.Outlined.Input, "Input", palette.cyan) { viewModel.inputSource() }
            TvSystemButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", palette.pink) { viewModel.back() }
            TvSystemButton(Icons.Outlined.Home, "Home", palette.violet) { viewModel.home() }
            TvSystemButton(Icons.Outlined.Menu, "Menu", MaterialTheme.colorScheme.onSurfaceVariant) { viewModel.menu() }
        }

        // ── D-Pad ring ──
        DPadRing(viewModel)

        // ── Volume + Channel row ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeDown, "Vol –", Modifier.weight(1f)) { viewModel.volumeDown() }
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeOff, "Mute", Modifier.weight(1f)) { viewModel.mute() }
            TvActionButton(Icons.AutoMirrored.Outlined.VolumeUp, "Vol +", Modifier.weight(1f)) { viewModel.volumeUp() }
            Spacer(Modifier.width(1.dp))
            TvActionButton(Icons.Outlined.ArrowUpward, "CH+", Modifier.weight(1f)) { viewModel.channelUp() }
            TvActionButton(Icons.Outlined.ArrowDownward, "CH–", Modifier.weight(1f)) { viewModel.channelDown() }
        }

        // ── Playback row ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvActionButton(Icons.Outlined.ChevronLeft, "Prev", Modifier.size(56.dp)) { viewModel.prevTrack() }
            TvPlayPause(isPlaying) {
                isPlaying = !isPlaying
                viewModel.playPause()
            }
            TvActionButton(Icons.Outlined.ChevronRight, "Next", Modifier.size(56.dp)) { viewModel.nextTrack() }
        }

        // ── Colour buttons ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Red" to palette.error,
                "Green" to palette.green,
                "Yellow" to palette.amber,
                "Blue" to palette.cyan
            ).forEachIndexed { idx, (label, color) ->
                val action: () -> Unit = when (idx) {
                    0 -> { { viewModel.colorRed() } }
                    1 -> { { viewModel.colorGreen() } }
                    2 -> { { viewModel.colorYellow() } }
                    else -> { { viewModel.colorBlue() } }
                }
                ColorButton(label = label, color = color, modifier = Modifier.weight(1f), onClick = action)
            }
        }

        // ── Number pad ──
        NumberPad(viewModel)
    }
}

// ── D-Pad ─────────────────────────────────────────────────────────────────────

@Composable
private fun DPadRing(viewModel: TvRemoteViewModel) {
    val palette = MaterialTheme.synth
    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.violet.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .border(1.dp, palette.violet.copy(alpha = 0.3f), CircleShape)
        )

        DPadArrow(
            icon = Icons.Outlined.ArrowUpward, label = "Up",
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
        ) { viewModel.dpadUp() }

        DPadArrow(
            icon = Icons.Outlined.ArrowDownward, label = "Down",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
        ) { viewModel.dpadDown() }

        DPadArrow(
            icon = Icons.Outlined.ChevronLeft, label = "Left",
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
        ) { viewModel.dpadLeft() }

        DPadArrow(
            icon = Icons.Outlined.ChevronRight, label = "Right",
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
        ) { viewModel.dpadRight() }

        var okPressed by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .size(72.dp)
                .synthPressable(scaleTarget = 0.90f, onPressedChange = { okPressed = it }) {
                    viewModel.dpadOk()
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (okPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "OK",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
                ),
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun DPadArrow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val triggerHaptic = rememberHapticTrigger()
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = tween(80),
        label = "dpadArrowScale"
    )

    Box(
        modifier = modifier
            .size(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(pass = PointerEventPass.Main)
                    pressed = true
                    triggerHaptic(HapticFeedbackType.LongPress)
                    currentOnClick()
                    val repeatJob = scope.launch {
                        delay(400L)
                        while (pressed) {
                            currentOnClick()
                            delay(140L)
                        }
                    }
                    try {
                        waitForUpOrCancellation(PointerEventPass.Main)
                    } finally {
                        pressed = false
                        repeatJob.cancel()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, label,
            tint = if (pressed) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun TvPlayPause(isPlaying: Boolean, onClick: () -> Unit) {
    val palette = MaterialTheme.synth
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(72.dp)
            .synthPressable(scaleTarget = 0.90f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        if (pressed) palette.cyan.copy(alpha = 0.55f) else palette.cyan.copy(alpha = 0.30f),
                        palette.cyan.copy(alpha = 0.08f)
                    )
                )
            )
            .border(1.dp, palette.cyan.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
            contentDescription = "Play/Pause",
            tint = palette.cyan,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun TvSystemButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .synthPressable(scaleTarget = 0.88f, onPressedChange = { pressed = it }, onClick = onClick)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (pressed) accentColor.copy(alpha = 0.28f)
                    else accentColor.copy(alpha = 0.12f)
                )
                .border(
                    1.dp,
                    if (pressed) accentColor.copy(alpha = 0.8f) else accentColor.copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = accentColor, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TvActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(52.dp)
            .synthPressable(scaleTarget = 0.92f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon, label,
                tint = if (pressed) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.3.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorButton(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(40.dp)
            .synthPressable(scaleTarget = 0.92f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(50))
            .background(if (pressed) color.copy(alpha = 0.40f) else color.copy(alpha = 0.20f))
            .border(1.dp, if (pressed) color else color.copy(alpha = 0.6f), RoundedCornerShape(50)),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun NumberPad(viewModel: TvRemoteViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6),
            listOf(7, 8, 9),
            listOf(-1, 0, -1)
        ).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { num ->
                    if (num < 0) {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    } else {
                        NumberKey(num = num, modifier = Modifier.weight(1f)) { viewModel.numKey(num) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberKey(num: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(48.dp)
            .synthPressable(scaleTarget = 0.92f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = num.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (pressed) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        )
    }
}
