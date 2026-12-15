package com.btremote.app.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.btremote.app.ui.components.rememberHapticTrigger
import com.btremote.app.ui.components.synthPressable
import com.btremote.app.ui.theme.SynthPalette
import com.btremote.app.ui.theme.synth

private data class OnboardPage(
    val icon: ImageVector,
    val accentSelector: (SynthPalette) -> Color,
    val title: String,
    val subtitle: String,
    val detail: String
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val palette = MaterialTheme.synth
    val triggerHaptic = rememberHapticTrigger()
    val finish = {
        viewModel.complete()
        onFinish()
    }

    val pages = remember {
        listOf(
            OnboardPage(
                icon = Icons.Outlined.PlayCircleOutline,
                accentSelector = { it.violet },
                title = "Welcome to Linkpad",
                subtitle = "Your phone, your remote",
                detail = "Turn your Android into a wireless trackpad with 3 & 4-finger Mac gestures, keyboard, Steam Deck controller, Air Mouse, and TV remote."
            ),
            OnboardPage(
                icon = Icons.Outlined.Lock,
                accentSelector = { it.cyan },
                title = "Bluetooth Permissions",
                subtitle = "One-time setup",
                detail = "Linkpad needs Bluetooth access to connect to your devices. Permissions stay strictly offline on your device for HID control."
            ),
            OnboardPage(
                icon = Icons.Outlined.Bluetooth,
                accentSelector = { it.pink },
                title = "Pair Your Host",
                subtitle = "Mac · PC · Steam Deck · iPad · TV",
                detail = "Open the Connect tab, tap Scan, and pick your device. Accept the pairing as \"Linkpad\" — no companion software needed."
            ),
            OnboardPage(
                icon = Icons.Outlined.Check,
                accentSelector = { it.green },
                title = "You're All Set",
                subtitle = "Start controlling",
                detail = "Switch profiles anytime from the top bar. Customize 3 & 4-finger gestures, Deck shortcuts, and Air Mouse in Settings."
            )
        )
    }

    var page by remember { mutableIntStateOf(0) }
    val current = pages[page.coerceIn(pages.indices)]
    val currentColor = current.accentSelector(palette)
    val isLast = page >= pages.lastIndex
    var dragAccumX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.onboardingTop, palette.onboardingBottom)))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragAccumX < -80f && page < pages.lastIndex -> {
                                page++
                                triggerHaptic(HapticFeedbackType.LongPress)
                            }
                            dragAccumX > 80f && page > 0 -> {
                                page--
                                triggerHaptic(HapticFeedbackType.LongPress)
                            }
                        }
                        dragAccumX = 0f
                    },
                    onDragCancel = { dragAccumX = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumX += dragAmount }
                )
            }
    ) {
        TextButton(
            onClick = finish,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(64.dp))

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState > initialState)
                        (slideInHorizontally { it } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally { -it } + fadeOut(tween(200)))
                    else
                        (slideInHorizontally { -it } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally { it } + fadeOut(tween(200)))
                },
                label = "onboardContent"
            ) { p ->
                val pg = pages[p.coerceIn(pages.indices)]
                val pgColor = pg.accentSelector(palette)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        pgColor.copy(alpha = 0.28f),
                                        pgColor.copy(alpha = 0.06f)
                                    )
                                )
                            )
                            .border(1.dp, pgColor.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(pg.icon, null, tint = pgColor, modifier = Modifier.size(52.dp))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            pg.subtitle.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                            color = pgColor.copy(alpha = 0.85f)
                        )
                        Text(
                            pg.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            pg.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { i ->
                    val dotWidth by animateDpAsState(
                        targetValue = if (i == page) 24.dp else 8.dp,
                        animationSpec = tween(300),
                        label = "dotWidth$i"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (i == page) pages[i].accentSelector(palette)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                        animationSpec = tween(300),
                        label = "dotColor$i"
                    )
                    Box(
                        modifier = Modifier
                            .size(dotWidth, 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(dotColor)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .synthPressable(onClick = {
                        if (page >= pages.lastIndex) finish()
                        else page++
                    })
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(currentColor, currentColor.copy(alpha = 0.72f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isLast) "GET STARTED" else "NEXT",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
                    ),
                    color = Color.White
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}
