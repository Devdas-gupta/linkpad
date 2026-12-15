package com.btremote.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.btremote.app.ui.theme.LocalHapticsEnabled

/**
 * Returns a haptic trigger lambda that respects the user's "Touch vibrations" setting.
 */
@Composable
fun rememberHapticTrigger(): (HapticFeedbackType) -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    val currentEnabled by rememberUpdatedState(enabled)
    return remember(haptic) {
        { type ->
            if (currentEnabled) {
                haptic.performHapticFeedback(type)
            }
        }
    }
}

/**
 * Tactile GPU-scaled press modifier that respects [LocalHapticsEnabled] and cancels safely
 * when a gesture is stolen by an enclosing scroll container (prevents accidental clicks while scrolling).
 */
fun Modifier.synthPressable(
    enabled: Boolean = true,
    scaleTarget: Float = 0.94f,
    hapticOnDown: Boolean = true,
    onPressedChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleTarget else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "synthPressScale"
    )
    val triggerHaptic = rememberHapticTrigger()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPressed by rememberUpdatedState(onPressedChange)

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                pressed = true
                currentOnPressed?.invoke(true)
                if (hapticOnDown) triggerHaptic(HapticFeedbackType.LongPress)
                val up = waitForUpOrCancellation(pass = PointerEventPass.Main)
                pressed = false
                currentOnPressed?.invoke(false)
                if (up != null) {
                    currentOnClick()
                }
            }
        }
}
