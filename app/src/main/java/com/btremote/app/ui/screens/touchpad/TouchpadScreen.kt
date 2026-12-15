package com.btremote.app.ui.screens.touchpad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.btremote.app.bluetooth.ConsumerUsage
import com.btremote.app.bluetooth.MouseButtonMask
import com.btremote.app.data.AppPreferences
import com.btremote.app.ui.components.MouseButton
import com.btremote.app.ui.components.MouseButtonStyle
import com.btremote.app.ui.components.rememberHapticTrigger
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.theme.synth
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.delay

@Composable
fun TouchpadScreen(
    modifier: Modifier = Modifier,
    viewModel: TouchpadViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val effectiveOs by viewModel.effectiveTargetOs.collectAsStateWithLifecycle()
    val hudEvent by viewModel.gestureHud.collectAsStateWithLifecycle()

    val pointerSpeed = prefs.pointerSpeed.coerceIn(1, 20)
    val scrollSpeed = prefs.scrollSpeed.coerceIn(1, 10)
    val layout = prefs.mouseButtonLayout
    val buttonsAtBottom = prefs.mouseButtonsPosition == "bottom"
    val scrollBarOnLeft = prefs.scrollBarPosition == "left"
    val showAndroidNav = prefs.showAndroidNavButtons
    val showMediaRow = prefs.showMediaButtons

    val pointerMultiplier = pointerSpeed * 0.5f
    val scrollMultiplier = scrollSpeed * 0.4f

    var showGestureGuide by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (!buttonsAtBottom) {
            ButtonsRow(layout, viewModel)
            Spacer(Modifier.height(12.dp))
        }
        TouchSurface(
            pointerMultiplier = pointerMultiplier,
            scrollMultiplier = scrollMultiplier,
            prefs = prefs,
            effectiveOs = effectiveOs,
            hudEvent = hudEvent,
            viewModel = viewModel,
            scrollBarOnLeft = scrollBarOnLeft,
            onShowGuide = { showGestureGuide = true },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        if (buttonsAtBottom) {
            Spacer(Modifier.height(14.dp))
            ButtonsRow(layout, viewModel)
        }
        if (showMediaRow) {
            Spacer(Modifier.height(12.dp))
            MediaRow(viewModel)
        }
        if (showAndroidNav) {
            Spacer(Modifier.height(12.dp))
            AndroidNavRow(viewModel)
        }
    }

    if (showGestureGuide) {
        GestureGuideDialog(
            effectiveOs = effectiveOs,
            prefs = prefs,
            onDismiss = { showGestureGuide = false }
        )
    }
}

private enum class GestureLock {
    NONE,
    ONE_FINGER_MOVE,
    TWO_FINGER,
    THREE_FINGER,
    THREE_FINGER_DRAG,
    FOUR_FINGER
}

@Composable
private fun TouchSurface(
    pointerMultiplier: Float,
    scrollMultiplier: Float,
    prefs: AppPreferences,
    effectiveOs: String,
    hudEvent: Pair<Long, String>?,
    viewModel: TouchpadViewModel,
    onShowGuide: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBarOnLeft: Boolean = false
) {
    val palette = MaterialTheme.synth
    val density = LocalDensity.current
    val triggerHaptic = rememberHapticTrigger()
    val currentPrefs by rememberUpdatedState(prefs)

    val touchpadColors = listOf(palette.touchpadStart, palette.touchpadEnd)
    val activeFingerPoints = remember { mutableStateListOf<Offset>() }
    var hudVisible by remember { mutableStateOf(false) }
    var hudLabel by remember { mutableStateOf("") }

    LaunchedEffect(hudEvent?.first) {
        if (hudEvent != null) {
            hudLabel = hudEvent.second
            hudVisible = true
            delay(1100L)
            hudVisible = false
        }
    }

    val tapSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
    val moveSlopPx = remember(density) { with(density) { 3.5.dp.toPx() } }
    val swipeThresholdPx = remember(density) { with(density) { 34.dp.toPx() } }
    val twoFingerPinchStepPx = remember(density) { with(density) { 26.dp.toPx() } }
    val fourFingerPinchThresholdPx = remember(density) { with(density) { 34.dp.toPx() } }

    Row(modifier = modifier) {
        if (scrollBarOnLeft) {
            ScrollStrip(
                scrollMultiplier = scrollMultiplier,
                naturalScrolling = prefs.naturalScrolling,
                viewModel = viewModel,
                modifier = Modifier.width(40.dp).fillMaxHeight()
            )
            Spacer(Modifier.width(8.dp))
        }

        // Main touch surface
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = touchpadColors,
                        center = Offset.Unspecified,
                        radius = 1000f
                    )
                )
                .border(1.dp, palette.glassBorder, RoundedCornerShape(24.dp))
                .pointerInput(pointerMultiplier, scrollMultiplier) {
                    var lastTapEndTime = 0L
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false)
                        val downTime = first.uptimeMillis
                        val fingerPos = mutableMapOf<PointerId, Offset>(first.id to first.position)
                        activeFingerPoints.clear()
                        activeFingerPoints.add(first.position)

                        var residualX = 0f
                        var residualY = 0f
                        var residualScroll = 0f
                        var residualHScroll = 0f
                        var totalDistance = 0f
                        var peakPointers = 1
                        var lastEventTime = downTime
                        var gestureLock = GestureLock.NONE
                        var multiCentroidAccum = Offset.Zero
                        var multiInitialSpan = -1f
                        var multiPrevSpan = -1f
                        var pinchAccum = 0f
                        var multiGestureFired = false
                        var twoFingerMoved = false
                        var dragLeftDown = false

                        // Tap-to-drag: second touch within 280 ms of last single-tap end → hold LEFT
                        val tapDragWindowMs = 280L
                        val isTapDragMode = lastTapEndTime != 0L && (downTime - lastTapEndTime) < tapDragWindowMs
                        if (isTapDragMode) {
                            viewModel.buttonPress(MouseButtonMask.LEFT, true)
                            dragLeftDown = true
                            gestureLock = GestureLock.ONE_FINGER_MOVE
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val pressedChanges = event.changes.filter { it.pressed }
                                activeFingerPoints.clear()
                                pressedChanges.forEach {
                                    fingerPos[it.id] = it.position
                                    activeFingerPoints.add(it.position)
                                }

                                val activeCount = pressedChanges.size
                                lastEventTime = event.changes.firstOrNull()?.uptimeMillis ?: lastEventTime

                                if (activeCount == 0) break

                                if (activeCount > peakPointers) {
                                    peakPointers = activeCount
                                    // Reset multi-finger accumulators cleanly when a 3rd or 4th finger joins
                                    if (activeCount >= 2 && !isTapDragMode) {
                                        multiCentroidAccum = Offset.Zero
                                        val spanNow = computeSpan(pressedChanges.map { it.position })
                                        multiInitialSpan = spanNow
                                        multiPrevSpan = spanNow
                                        pinchAccum = 0f
                                    }
                                }

                                val p = currentPrefs
                                val elapsed = lastEventTime - downTime

                                // Promote lock once multi-finger touches settle
                                if (!isTapDragMode && gestureLock == GestureLock.NONE) {
                                    when {
                                        peakPointers >= 4 -> gestureLock = GestureLock.FOUR_FINGER
                                        peakPointers == 3 -> gestureLock =
                                            if (p.threeFingerDragEnabled) GestureLock.THREE_FINGER_DRAG
                                            else GestureLock.THREE_FINGER
                                        peakPointers == 2 -> gestureLock = GestureLock.TWO_FINGER
                                    }
                                } else if (!isTapDragMode && gestureLock == GestureLock.TWO_FINGER && peakPointers >= 3) {
                                    // Escalate cleanly if 3rd/4th finger lands slightly after 2nd
                                    gestureLock = when {
                                        peakPointers >= 4 -> GestureLock.FOUR_FINGER
                                        p.threeFingerDragEnabled -> GestureLock.THREE_FINGER_DRAG
                                        else -> GestureLock.THREE_FINGER
                                    }
                                } else if (!isTapDragMode && gestureLock == GestureLock.THREE_FINGER && peakPointers >= 4) {
                                    gestureLock = GestureLock.FOUR_FINGER
                                }

                                when (gestureLock) {
                                    GestureLock.FOUR_FINGER -> {
                                        if (activeCount >= 3 && !multiGestureFired && p.multiFingerGesturesEnabled) {
                                            val avgDelta = averagePositionChange(pressedChanges)
                                            multiCentroidAccum += avgDelta
                                            totalDistance += hypot(avgDelta.x, avgDelta.y)

                                            val spanNow = computeSpan(pressedChanges.map { it.position })
                                            if (multiInitialSpan < 0f) multiInitialSpan = spanNow
                                            val spanDeltaFromStart = spanNow - multiInitialSpan

                                            if (abs(spanDeltaFromStart) > fourFingerPinchThresholdPx &&
                                                hypot(multiCentroidAccum.x, multiCentroidAccum.y) < swipeThresholdPx
                                            ) {
                                                val g = if (spanDeltaFromStart < 0f) {
                                                    TrackpadGesture.FOUR_FINGER_PINCH_IN
                                                } else {
                                                    TrackpadGesture.FOUR_FINGER_SPREAD_OUT
                                                }
                                                if (viewModel.triggerGesture(g) != null) {
                                                    triggerHaptic(HapticFeedbackType.LongPress)
                                                }
                                                multiGestureFired = true
                                            } else if (abs(multiCentroidAccum.x) > swipeThresholdPx ||
                                                abs(multiCentroidAccum.y) > swipeThresholdPx
                                            ) {
                                                val g = if (abs(multiCentroidAccum.x) >= abs(multiCentroidAccum.y)) {
                                                    if (multiCentroidAccum.x < 0f) TrackpadGesture.FOUR_FINGER_SWIPE_LEFT
                                                    else TrackpadGesture.FOUR_FINGER_SWIPE_RIGHT
                                                } else {
                                                    if (multiCentroidAccum.y < 0f) TrackpadGesture.FOUR_FINGER_SWIPE_UP
                                                    else TrackpadGesture.FOUR_FINGER_SWIPE_DOWN
                                                }
                                                if (viewModel.triggerGesture(g) != null) {
                                                    triggerHaptic(HapticFeedbackType.LongPress)
                                                }
                                                multiGestureFired = true
                                            }
                                        }
                                        event.changes.forEach { it.consume() }
                                    }

                                    GestureLock.THREE_FINGER_DRAG -> {
                                        if (!dragLeftDown) {
                                            viewModel.buttonPress(MouseButtonMask.LEFT, true)
                                            dragLeftDown = true
                                            triggerHaptic(HapticFeedbackType.LongPress)
                                        }
                                        if (activeCount >= 2) {
                                            val avgDelta = averagePositionChange(pressedChanges)
                                            val stepMag = hypot(avgDelta.x, avgDelta.y)
                                            val accel = if (p.pointerAcceleration) {
                                                1f + (stepMag / 22f).coerceIn(0f, 1.35f)
                                            } else 1f
                                            residualX += avgDelta.x * pointerMultiplier * accel
                                            residualY += avgDelta.y * pointerMultiplier * accel
                                            val ix = residualX.toInt()
                                            val iy = residualY.toInt()
                                            if (ix != 0 || iy != 0) {
                                                viewModel.move(ix, iy)
                                                residualX -= ix
                                                residualY -= iy
                                            }
                                            totalDistance += stepMag
                                        }
                                        event.changes.forEach { it.consume() }
                                    }

                                    GestureLock.THREE_FINGER -> {
                                        if (activeCount >= 2 && !multiGestureFired && p.multiFingerGesturesEnabled) {
                                            val avgDelta = averagePositionChange(pressedChanges)
                                            multiCentroidAccum += avgDelta
                                            totalDistance += hypot(avgDelta.x, avgDelta.y)
                                            if (abs(multiCentroidAccum.x) > swipeThresholdPx ||
                                                abs(multiCentroidAccum.y) > swipeThresholdPx
                                            ) {
                                                val g = if (abs(multiCentroidAccum.x) >= abs(multiCentroidAccum.y)) {
                                                    if (multiCentroidAccum.x < 0f) TrackpadGesture.THREE_FINGER_SWIPE_LEFT
                                                    else TrackpadGesture.THREE_FINGER_SWIPE_RIGHT
                                                } else {
                                                    if (multiCentroidAccum.y < 0f) TrackpadGesture.THREE_FINGER_SWIPE_UP
                                                    else TrackpadGesture.THREE_FINGER_SWIPE_DOWN
                                                }
                                                if (viewModel.triggerGesture(g) != null) {
                                                    triggerHaptic(HapticFeedbackType.LongPress)
                                                }
                                                multiGestureFired = true
                                            }
                                        }
                                        event.changes.forEach { it.consume() }
                                    }

                                    GestureLock.TWO_FINGER -> {
                                        if (activeCount >= 2) {
                                            val avgDelta = averagePositionChange(pressedChanges)
                                            val spanNow = computeSpan(pressedChanges.map { it.position })
                                            val prevSpan = if (multiPrevSpan > 0f) multiPrevSpan else spanNow
                                            val spanDelta = spanNow - prevSpan
                                            multiPrevSpan = spanNow

                                            val moveMag = hypot(avgDelta.x, avgDelta.y)
                                            totalDistance += moveMag

                                            if (p.pinchToZoomEnabled && abs(spanDelta) > 2.5f && abs(spanDelta) > moveMag * 1.15f) {
                                                twoFingerMoved = true
                                                pinchAccum += spanDelta
                                                if (pinchAccum >= twoFingerPinchStepPx) {
                                                    if (viewModel.triggerGesture(TrackpadGesture.TWO_FINGER_PINCH_OUT) != null) {
                                                        triggerHaptic(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    pinchAccum -= twoFingerPinchStepPx
                                                } else if (pinchAccum <= -twoFingerPinchStepPx) {
                                                    if (viewModel.triggerGesture(TrackpadGesture.TWO_FINGER_PINCH_IN) != null) {
                                                        triggerHaptic(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    pinchAccum += twoFingerPinchStepPx
                                                }
                                            } else if (moveMag > 0.25f) {
                                                if (totalDistance > tapSlopPx * 0.6f) twoFingerMoved = true
                                                val scrollSign = if (p.naturalScrolling) 1f else -1f
                                                residualScroll += scrollSign * avgDelta.y * scrollMultiplier * 0.06f
                                                residualHScroll += -scrollSign * avgDelta.x * scrollMultiplier * 0.06f
                                                val s = residualScroll.toInt()
                                                val h = residualHScroll.toInt()
                                                if (s != 0) {
                                                    viewModel.scroll(s)
                                                    residualScroll -= s
                                                }
                                                if (h != 0) {
                                                    viewModel.hScroll(h)
                                                    residualHScroll -= h
                                                }
                                            }
                                        }
                                        // Consume even if activeCount temporarily dropped to 1 before lift
                                        event.changes.forEach { it.consume() }
                                    }

                                    GestureLock.ONE_FINGER_MOVE, GestureLock.NONE -> {
                                        val change = pressedChanges.firstOrNull()
                                        if (change != null) {
                                            val d = change.positionChange()
                                            val stepMag = hypot(d.x, d.y)
                                            totalDistance += stepMag

                                            // Brief settle guard (45ms) while distance is tiny lets 2/3/4 fingers land cleanly
                                            val settledForMove = isTapDragMode || totalDistance > moveSlopPx || elapsed > 45L
                                            if (settledForMove && (isTapDragMode || totalDistance > moveSlopPx)) {
                                                gestureLock = GestureLock.ONE_FINGER_MOVE
                                                val accel = if (p.pointerAcceleration) {
                                                    1f + (stepMag / 22f).coerceIn(0f, 1.35f)
                                                } else 1f
                                                residualX += d.x * pointerMultiplier * accel
                                                residualY += d.y * pointerMultiplier * accel
                                                val ix = residualX.toInt()
                                                val iy = residualY.toInt()
                                                if (ix != 0 || iy != 0) {
                                                    viewModel.move(ix, iy)
                                                    residualX -= ix
                                                    residualY -= iy
                                                }
                                                change.consume()
                                            }
                                        }
                                    }
                                }
                            }
                        } finally {
                            activeFingerPoints.clear()
                            if (dragLeftDown) {
                                viewModel.buttonPress(MouseButtonMask.LEFT, false)
                            }
                        }

                        val durationMs = lastEventTime - downTime

                        if (isTapDragMode || gestureLock == GestureLock.THREE_FINGER_DRAG) {
                            lastTapEndTime = 0L
                        } else if (!multiGestureFired && !twoFingerMoved && totalDistance < tapSlopPx * 1.8f && durationMs < 280L) {
                            when (peakPointers) {
                                1 -> {
                                    viewModel.tapClick(MouseButtonMask.LEFT)
                                    lastTapEndTime = lastEventTime
                                }
                                2 -> {
                                    viewModel.tapClick(MouseButtonMask.RIGHT)
                                    lastTapEndTime = 0L
                                }
                                3 -> {
                                    if (viewModel.triggerGesture(TrackpadGesture.THREE_FINGER_TAP) != null) {
                                        triggerHaptic(HapticFeedbackType.LongPress)
                                    }
                                    lastTapEndTime = 0L
                                }
                                else -> {
                                    if (viewModel.triggerGesture(TrackpadGesture.FOUR_FINGER_TAP) != null) {
                                        triggerHaptic(HapticFeedbackType.LongPress)
                                    }
                                    lastTapEndTime = 0L
                                }
                            }
                        } else {
                            lastTapEndTime = 0L
                        }
                    }
                }
        ) {
            // Subtle dot grid + active finger glow canvas
            val outlineColor = MaterialTheme.colorScheme.outline
            val glowColor = palette.violet
            val cyanGlow = palette.cyan
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle tactile corner markers
                val dotAlpha = if (palette.isDark) 0.14f else 0.22f
                val step = 36.dp.toPx()
                val pad = 28.dp.toPx()
                var y = pad
                while (y < size.height - pad) {
                    var x = pad
                    while (x < size.width - pad) {
                        drawCircle(outlineColor.copy(alpha = dotAlpha), 1.1.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                }

                // Live multi-finger glow halos while touching
                activeFingerPoints.forEachIndexed { idx, pt ->
                    val col = if (idx % 2 == 0) glowColor else cyanGlow
                    drawCircle(col.copy(alpha = 0.14f), 32.dp.toPx(), pt)
                    drawCircle(col.copy(alpha = 0.45f), 14.dp.toPx(), pt, style = Stroke(1.5.dp.toPx()))
                    drawCircle(col.copy(alpha = 0.85f), 4.dp.toPx(), pt)
                }
            }

            // Top row: label + active OS badge + Gesture guide button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "TOUCHPAD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    if (prefs.multiFingerGesturesEnabled) {
                        val osTag = when (TrackpadGestureMapper.normalizeOs(effectiveOs)) {
                            "windows" -> "WIN"
                            "steamdeck" -> "DECK"
                            "linux" -> "LINUX"
                            else -> "MAC"
                        }
                        Text(
                            osTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.cyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.cyan.copy(alpha = 0.12f))
                                .border(1.dp, palette.cyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.glassFill)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(50))
                        .clickable { onShowGuide() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "Gesture guide",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "Gestures",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Animated Gesture HUD pill
            androidx.compose.animation.AnimatedVisibility(
                visible = hudVisible,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 52.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.violet.copy(alpha = 0.22f))
                        .border(1.dp, palette.violet.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        hudLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Icon(
                imageVector = Icons.Outlined.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                modifier = Modifier.size(56.dp).align(Alignment.Center)
            )
            Text(
                if (prefs.multiFingerGesturesEnabled) "1F Move · 2F Scroll/Pinch · 3F/4F Mac Gestures"
                else "1F Move/Tap · 2F Scroll/Right-Click",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }

        if (!scrollBarOnLeft) {
            Spacer(Modifier.width(8.dp))
            ScrollStrip(
                scrollMultiplier = scrollMultiplier,
                naturalScrolling = prefs.naturalScrolling,
                viewModel = viewModel,
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight()
            )
        }
    }
}

private fun averagePositionChange(changes: List<androidx.compose.ui.input.pointer.PointerInputChange>): Offset {
    if (changes.isEmpty()) return Offset.Zero
    var sx = 0f
    var sy = 0f
    for (c in changes) {
        val d = c.positionChange()
        sx += d.x
        sy += d.y
    }
    val n = changes.size.toFloat()
    return Offset(sx / n, sy / n)
}

private fun computeSpan(points: List<Offset>): Float {
    if (points.size < 2) return 0f
    var cx = 0f
    var cy = 0f
    for (pt in points) {
        cx += pt.x
        cy += pt.y
    }
    cx /= points.size
    cy /= points.size
    var sum = 0f
    for (pt in points) {
        sum += hypot(pt.x - cx, pt.y - cy)
    }
    return sum / points.size
}

// ── Gesture Guide Dialog ─────────────────────────────────────────────────────

@Composable
private fun GestureGuideDialog(
    effectiveOs: String,
    prefs: AppPreferences,
    onDismiss: () -> Unit
) {
    val palette = MaterialTheme.synth
    val normalizedOs = TrackpadGestureMapper.normalizeOs(effectiveOs)
    val osTitle = when (normalizedOs) {
        "windows" -> "Windows"
        "steamdeck" -> "Steam Deck"
        "linux" -> "Linux"
        else -> "macOS"
    }

    val rows = remember(normalizedOs, prefs) {
        listOf(
            "1-Finger Drag / Tap" to "Move pointer · Tap = Left click",
            "Tap + Tap & Drag" to "Hold Left button & drag",
            "2-Finger Drag" to "Vertical & horizontal scroll" + if (prefs.naturalScrolling) " (Natural)" else "",
            "2-Finger Tap" to "Right click",
            "2-Finger Pinch / Spread" to "Zoom Out / Zoom In",
            "3-Finger Tap" to when (prefs.threeFingerTapAction) {
                "lookup" -> if (normalizedOs == "mac") "Look Up (⌃⌘D)" else "Middle Click"
                "mission_control" -> TrackpadGestureMapper.resolve(TrackpadGesture.THREE_FINGER_SWIPE_UP, normalizedOs, prefs)
                    ?.let { (it as? GestureHidAction.KeyCombo)?.label } ?: "Mission Control"
                "disabled" -> "Disabled"
                else -> "Middle Click"
            },
            "3-Finger Swipe ↑ / ↓" to if (prefs.threeFingerDragEnabled) {
                "3-Finger Window Drag (Hold Left)"
            } else when (normalizedOs) {
                "mac" -> "Mission Control / App Exposé"
                "windows" -> "Task View / Show Desktop"
                "steamdeck" -> "Overview / Show Desktop"
                else -> "Activities / Show Desktop"
            },
            "3-Finger Swipe ← / →" to when (normalizedOs) {
                "mac" -> "Switch Spaces (⌃← / ⌃→)"
                "windows" -> "Virtual Desktops"
                else -> "Switch Workspaces"
            },
            "4-Finger Tap" to when (normalizedOs) {
                "mac" -> "Spotlight (⌘ Space)"
                "windows" -> "Start Menu"
                "steamdeck" -> "Steam Menu (Ctrl+1)"
                else -> "App Launcher"
            },
            "4-Finger Swipe ↑ / ↓" to when (normalizedOs) {
                "mac" -> "Fullscreen / Show Desktop"
                "steamdeck" -> "Quick Access (•••) / Desktop"
                else -> "Fullscreen / Show Desktop"
            },
            "4-Finger Swipe ← / →" to when (prefs.fourFingerHorizontalAction) {
                "browser_nav" -> "Browser Back / Forward"
                "spaces" -> "Switch Spaces / Desktops"
                else -> "App Switcher"
            },
            "4-Finger Pinch / Spread" to when (normalizedOs) {
                "steamdeck" -> "Steam Menu / Show Desktop"
                else -> "Launchpad / Show Desktop"
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, palette.cyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$osTitle Trackpad Gestures",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Customize directions & actions in Settings → Mouse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                rows.forEach { (gesture, action) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            gesture,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.cyan,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            action,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

// ── Inline Media Row ─────────────────────────────────────────────────────────

/** Compact transport strip shown under the pad when "Show media controls" is on. */
@Composable
private fun MediaRow(viewModel: TouchpadViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AndroidNavButton(Icons.Outlined.SkipPrevious, "Prev", Modifier.weight(1f)) { viewModel.sendConsumer(ConsumerUsage.PREV_TRACK) }
        AndroidNavButton(Icons.AutoMirrored.Outlined.VolumeDown,   "Vol -", Modifier.weight(1f)) { viewModel.sendConsumer(ConsumerUsage.VOLUME_DOWN) }
        AndroidNavButton(Icons.Outlined.PlayArrow,    "Play", Modifier.weight(1f)) { viewModel.sendConsumer(ConsumerUsage.PLAY_PAUSE) }
        AndroidNavButton(Icons.AutoMirrored.Outlined.VolumeUp,     "Vol +", Modifier.weight(1f)) { viewModel.sendConsumer(ConsumerUsage.VOLUME_UP) }
        AndroidNavButton(Icons.Outlined.SkipNext,     "Next", Modifier.weight(1f)) { viewModel.sendConsumer(ConsumerUsage.NEXT_TRACK) }
    }
}

// ── Android Nav Buttons Row ──────────────────────────────────────────────────

@Composable
private fun AndroidNavRow(viewModel: TouchpadViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AndroidNavButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            label = "Back",
            modifier = Modifier.weight(1f)
        ) { viewModel.sendConsumer(ConsumerUsage.AC_BACK) }
        AndroidNavButton(
            icon = Icons.Outlined.Home,
            label = "Home",
            modifier = Modifier.weight(1f)
        ) { viewModel.sendConsumer(ConsumerUsage.AC_HOME) }
        AndroidNavButton(
            icon = Icons.Outlined.ViewCarousel,
            label = "Recents",
            modifier = Modifier.weight(1f)
        ) { viewModel.recentApps() }
    }
}

@Composable
private fun AndroidNavButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(52.dp)
            .synthPressable(onPressedChange = { pressed = it }, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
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
                imageVector = icon,
                contentDescription = label,
                tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScrollStrip(
    scrollMultiplier: Float,
    naturalScrolling: Boolean,
    viewModel: TouchpadViewModel,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.synth
    var active by remember { mutableStateOf(false) }
    val scrollSign = if (naturalScrolling) 1f else -1f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (active) palette.violet.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (active) palette.violet.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(20.dp)
            )
            .pointerInput(scrollMultiplier, naturalScrolling) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    active = true
                    var residualScroll = 0f
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            if (event.changes.none { it.pressed }) break
                            val change = event.changes.firstOrNull { it.pressed } ?: continue
                            val dy = change.positionChange().y
                            residualScroll += scrollSign * dy * scrollMultiplier * 0.06f
                            val s = residualScroll.toInt()
                            if (s != 0) {
                                viewModel.scroll(s)
                                residualScroll -= s
                            }
                            change.consume()
                        }
                    } finally {
                        active = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Outlined.KeyboardArrowUp,
                "Scroll up",
                tint = if (active) palette.violet else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(60.dp)
                    .background(
                        if (active) palette.violet.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
            )
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                "Scroll down",
                tint = if (active) palette.violet else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ButtonsRow(layout: String, viewModel: TouchpadViewModel) {
    val showMiddle = layout == "left_middle_right"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MouseButton(
            label = "LEFT",
            style = MouseButtonStyle.PRIMARY,
            modifier = Modifier.weight(1f),
            onPressChange = { viewModel.buttonPress(MouseButtonMask.LEFT, it) }
        )
        if (showMiddle) {
            MiddleButton(viewModel)
        }
        MouseButton(
            label = "RIGHT",
            style = MouseButtonStyle.NEUTRAL,
            modifier = Modifier.weight(1f),
            onPressChange = { viewModel.buttonPress(MouseButtonMask.RIGHT, it) }
        )
    }
}

@Composable
private fun MiddleButton(viewModel: TouchpadViewModel) {
    var pressed by remember { mutableStateOf(false) }
    val triggerHaptic = rememberHapticTrigger()
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(elevation = if (pressed) 0.dp else 3.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                1.dp,
                if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    triggerHaptic(HapticFeedbackType.LongPress)
                    viewModel.buttonPress(MouseButtonMask.MIDDLE, true)
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) break
                        }
                    } finally {
                        pressed = false
                        viewModel.buttonPress(MouseButtonMask.MIDDLE, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            "·",
            color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge
        )
    }
}
