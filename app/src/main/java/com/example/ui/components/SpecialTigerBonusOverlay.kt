package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.SpecialMultiplierShowcaseState
import com.example.ui.theme.LocalTigreColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SpecialTigerBonusOverlay(
    showcase: SpecialMultiplierShowcaseState?,
    onMultiplierStrike: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = showcase != null,
        enter = fadeIn(animationSpec = tween(180)) + scaleIn(
            initialScale = 0.94f,
            animationSpec = tween(220, easing = FastOutSlowInEasing)
        ),
        exit = fadeOut(animationSpec = tween(200)) + scaleOut(
            targetScale = 0.96f,
            animationSpec = tween(180)
        ),
        modifier = modifier
    ) {
        if (showcase != null) {
            SpecialTigerBonusStage(
                showcase = showcase,
                onMultiplierStrike = onMultiplierStrike,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun SpecialTigerBonusStage(
    showcase: SpecialMultiplierShowcaseState,
    onMultiplierStrike: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    val cardEntry = remember(showcase.id) { Animatable(0f) }
    val stampScale = remember(showcase.id) { Animatable(0f) }
    val shockwave = remember(showcase.id) { Animatable(0f) }
    val countProgress = remember(showcase.id) { Animatable(0f) }
    val spinsBadgeAlpha = remember(showcase.id) { Animatable(0f) }
    var canTapToDismiss by remember(showcase.id) { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "triple_tiger_ambient")
    val rayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "triple_tiger_ray_rotation"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "triple_tiger_glow_pulse"
    )

    LaunchedEffect(showcase.id) {
        canTapToDismiss = false
        cardEntry.snapTo(0f)
        stampScale.snapTo(0f)
        shockwave.snapTo(0f)
        countProgress.snapTo(0f)
        spinsBadgeAlpha.snapTo(0f)

        // Stage 1: Entrance + base prize reveal
        cardEntry.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        delay(260L)

        // Stage 2: ×10 stamp strike + shockwave + audio/haptic crescendo
        onMultiplierStrike()
        stampScale.snapTo(2.15f)
        launch {
            stampScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.44f,
                    stiffness = 380f
                )
            )
        }
        launch {
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
            )
        }
        delay(440L)

        // Stage 3: Smooth accelerated count-up from baseCredits to baseCredits * 10
        countProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1120, easing = FastOutSlowInEasing)
        )

        // Stage 4: Reveal free spins pill and enable tap-to-continue
        spinsBadgeAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220)
        )
        canTapToDismiss = true
    }

    val p = countProgress.value
    val easedCount = 1f - (1f - p).pow(2.4f)
    val displayedCredits = (showcase.baseCredits +
        (showcase.finalCredits - showcase.baseCredits) * easedCount).roundToInt()
    val numberPulseScale = 1f + 0.12f * sin(p * PI).toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (canTapToDismiss) {
                        onDismiss()
                    }
                }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("special_tiger_bonus_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Theatrical rotating golden sunbeams, shockwave rings, and outward spark particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = maxOf(size.width, size.height) * 0.62f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.winFlashGlow.copy(alpha = 0.24f * glowPulse),
                        colors.amber.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * 0.82f
                ),
                radius = maxRadius * 0.82f,
                center = center
            )

            // Subtle rotating golden sunbeams
            rotate(degrees = rayRotation, pivot = center) {
                val rayCount = 12
                val rayLength = maxRadius * 0.92f
                for (i in 0 until rayCount) {
                    val angleRad = (i * (360.0 / rayCount)) * (PI / 180.0)
                    val end = Offset(
                        x = center.x + (cos(angleRad) * rayLength).toFloat(),
                        y = center.y + (sin(angleRad) * rayLength).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.winFlashCore.copy(alpha = 0.14f * glowPulse),
                                Color.Transparent
                            ),
                            start = center,
                            end = end
                        ),
                        start = center,
                        end = end,
                        strokeWidth = 22.dp.toPx()
                    )
                }
            }

            // Shockwave ring + sparks triggered when ×10 slams in
            val sw = shockwave.value
            if (sw > 0f && sw < 1f) {
                val ringRadius = (48.dp.toPx()) + maxRadius * 0.72f * sw
                val ringAlpha = (1f - sw).coerceIn(0f, 1f)
                drawCircle(
                    color = colors.winFlashCore.copy(alpha = 0.68f * ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = (8f * (1f - sw) + 2f).dp.toPx())
                )
                drawCircle(
                    color = colors.amber.copy(alpha = 0.42f * ringAlpha),
                    radius = ringRadius * 0.76f,
                    center = center,
                    style = Stroke(width = (5f * (1f - sw) + 1f).dp.toPx())
                )

                val sparkCount = 16
                for (i in 0 until sparkCount) {
                    val angle = (i * (360.0 / sparkCount) + 11.0) * (PI / 180.0)
                    val dist = 36.dp.toPx() + maxRadius * (0.38f + (i % 3) * 0.12f) * sw
                    val sparkCenter = Offset(
                        x = center.x + (cos(angle) * dist).toFloat(),
                        y = center.y + (sin(angle) * dist).toFloat()
                    )
                    val radius = ((5.5f - (i % 2) * 1.6f) * (1f - sw * 0.6f)).dp.toPx()
                    drawCircle(
                        color = if (i % 2 == 0) {
                            colors.winFlashCore.copy(alpha = ringAlpha)
                        } else {
                            colors.winFlashGlow.copy(alpha = ringAlpha)
                        },
                        radius = radius,
                        center = sparkCenter
                    )
                }
            }
        }

        // Main theatrical card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .scale(0.86f + 0.14f * cardEntry.value),
            shape = RoundedCornerShape(24.dp),
            color = colors.celebrationBg.copy(alpha = 0.96f),
            border = BorderStroke(2.dp, colors.amber)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.amber.copy(alpha = 0.16f),
                                Color.Transparent,
                                colors.ink.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Kicker pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.amber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = colors.winFlashGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.triple_tiger_kicker),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.amber,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.triple_tiger_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.paper,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Hero Tiger Victory artwork with golden halo + ×10 metallic medallion stamp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tiger_victory),
                        contentDescription = stringResource(R.string.cd_tiger_victory),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(124.dp)
                            .scale(0.95f + 0.05f * glowPulse)
                    )

                    if (stampScale.value > 0.02f) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 18.dp, bottom = 2.dp)
                                .scale(stampScale.value)
                                .testTag("triple_tiger_multiplier_stamp"),
                            shape = CircleShape,
                            color = colors.amber,
                            border = BorderStroke(3.dp, colors.winFlashCore),
                            shadowElevation = 8.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.triple_tiger_multiplier_badge),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = colors.amberInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Base → Multiplied formula hint
                Text(
                    text = if (stampScale.value > 0.02f) {
                        if (showcase.jackpotCredits > 0) {
                            "+${ptBrFormatter.format(showcase.baseCredits)} × ${showcase.multiplier} + Cofre ${ptBrFormatter.format(showcase.jackpotCredits)}"
                        } else {
                            "+${ptBrFormatter.format(showcase.baseCredits)}  ×  ${showcase.multiplier}"
                        }
                    } else {
                        stringResource(R.string.triple_tiger_base_label)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.amber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Animated prize counter (+24 -> +240)
                Text(
                    text = "+" + ptBrFormatter.format(displayedCredits),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 46.sp,
                        lineHeight = 52.sp
                    ),
                    color = colors.winFlashCore,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .scale(numberPulseScale)
                        .testTag("triple_tiger_credits_value")
                )

                if (showcase.bonusSpinsAwarded > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.alpha(spinsBadgeAlpha.value),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.raised,
                        border = BorderStroke(1.dp, colors.mint.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = stringResource(
                                R.string.triple_tiger_spins_unlocked,
                                freeSpinsLabel(showcase.bonusSpinsAwarded)
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.mint,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.triple_tiger_tap_continue),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedInk,
                    modifier = Modifier.alpha(if (canTapToDismiss) 0.9f else 0f)
                )
            }
        }
    }
}
