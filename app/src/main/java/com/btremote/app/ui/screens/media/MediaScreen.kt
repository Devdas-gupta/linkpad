package com.btremote.app.ui.screens.media

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.ui.components.rememberHapticTrigger
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.theme.synth
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = hiltViewModel()
) {
    val palette = MaterialTheme.synth
    var isPlaying by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "MEDIA CONTROL",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
            color = palette.violet.copy(alpha = 0.85f),
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
        )

        // ── Volume & Brightness row ──────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickControlButton(
                icon = Icons.Outlined.BrightnessLow,
                label = "BRIGHT –",
                accentColor = palette.cyan,
                modifier = Modifier.weight(1f)
            ) { viewModel.send(ConsumerUsage.BRIGHTNESS_DOWN) }
            QuickControlButton(
                icon = Icons.AutoMirrored.Outlined.VolumeDown,
                label = "VOL –",
                accentColor = palette.violet,
                modifier = Modifier.weight(1f)
            ) { viewModel.send(ConsumerUsage.VOLUME_DOWN) }
            QuickControlButton(
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                label = "VOL +",
                accentColor = palette.violet,
                modifier = Modifier.weight(1f)
            ) { viewModel.send(ConsumerUsage.VOLUME_UP) }
            QuickControlButton(
                icon = Icons.Outlined.BrightnessHigh,
                label = "BRIGHT +",
                accentColor = palette.cyan,
                modifier = Modifier.weight(1f)
            ) { viewModel.send(ConsumerUsage.BRIGHTNESS_UP) }
        }

        Spacer(Modifier.weight(1f, fill = true))

        // ── Play / Pause big button centred ─────────────────────────
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            PlayPauseButton(isPlaying = isPlaying) {
                isPlaying = !isPlaying
                viewModel.send(ConsumerUsage.PLAY_PAUSE)
            }
        }

        Spacer(Modifier.weight(1f, fill = true))

        // ── Transport row ── PREV | RW | FF | NEXT ───────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(
                icon = Icons.Outlined.SkipPrevious,
                label = "PREV",
                accentColor = palette.pink,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.send(ConsumerUsage.PREV_TRACK) }
            )

            TransportButton(
                icon = Icons.Outlined.FastRewind,
                label = "RW",
                accentColor = palette.pink,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seekBackward() },
                onPressStart = { viewModel.seekBackwardStart() },
                onPressEnd = { viewModel.seekStop() }
            )

            TransportButton(
                icon = Icons.Outlined.FastForward,
                label = "FF",
                accentColor = palette.pink,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seekForward() },
                onPressStart = { viewModel.seekForwardStart() },
                onPressEnd = { viewModel.seekStop() }
            )

            TransportButton(
                icon = Icons.Outlined.SkipNext,
                label = "NEXT",
                accentColor = palette.pink,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.send(ConsumerUsage.NEXT_TRACK) }
            )
        }

        // ── Mute pill ────────────────────────────────────────────────
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            MutePill { viewModel.send(ConsumerUsage.MUTE) }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    val palette = MaterialTheme.synth
    val pulse: Float = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "playPulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(900), repeatMode = RepeatMode.Reverse),
            label = "pulseScale"
        ).value
    } else {
        1f
    }
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(108.dp)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
            .synthPressable(scaleTarget = 0.93f, onPressedChange = { pressed = it }, onClick = onClick)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        palette.violet.copy(alpha = if (pressed) 0.45f else 0.28f),
                        palette.violet.copy(alpha = if (pressed) 0.15f else 0.08f)
                    )
                )
            )
            .border(
                width = 2.dp,
                color = palette.violet.copy(alpha = if (pressed) 0.85f else 0.55f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
            contentDescription = "Play/Pause",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(48.dp)
        )
    }
}

private const val HOLD_THRESHOLD_MS = 180L

@Composable
private fun TransportButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 60.dp,
    onClick: (() -> Unit)? = null,
    onPressStart: (() -> Unit)? = null,
    onPressEnd: (() -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }
    val triggerHaptic = rememberHapticTrigger()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPressStart by rememberUpdatedState(onPressStart)
    val currentOnPressEnd by rememberUpdatedState(onPressEnd)

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) accentColor.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.dp,
                color = if (pressed) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    triggerHaptic(HapticFeedbackType.LongPress)

                    val startSeek = currentOnPressStart
                    if (startSeek != null) {
                        var seekStarted = false
                        try {
                            val earlyUp = withTimeoutOrNull(HOLD_THRESHOLD_MS) {
                                waitForUpOrCancellation(PointerEventPass.Main) != null
                            }
                            if (earlyUp == true) {
                                currentOnClick?.invoke()
                            } else if (earlyUp == null) {
                                seekStarted = true
                                startSeek.invoke()
                                waitForUpOrCancellation(PointerEventPass.Main)
                            }
                        } finally {
                            if (seekStarted) currentOnPressEnd?.invoke()
                            pressed = false
                        }
                    } else {
                        val up = waitForUpOrCancellation(PointerEventPass.Main)
                        pressed = false
                        if (up != null) currentOnClick?.invoke()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (pressed) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    fontSize = 9.sp
                ),
                color = if (pressed) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickControlButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .height(64.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (pressed) accentColor.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.dp,
                color = if (pressed) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (pressed) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp, fontSize = 8.sp),
            color = if (pressed) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MutePill(onClick: () -> Unit) {
    val palette = MaterialTheme.synth
    var pressed by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(50))
            .background(
                if (pressed) palette.error.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.dp,
                color = if (pressed) palette.error.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 32.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.VolumeOff,
            contentDescription = "Mute",
            tint = if (pressed) palette.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "MUTE",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
            color = if (pressed) palette.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )
    }
}
