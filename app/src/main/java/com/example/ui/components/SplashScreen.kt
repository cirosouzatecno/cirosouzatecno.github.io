package com.example.ui.components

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalTigreColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitSymbolSpec(
    val drawableRes: Int,
    val offsetX: Dp,
    val offsetY: Dp,
    val size: Dp,
    val phaseOffset: Float,
    val enterDelayMs: Long
)

private val SplashOrbitSymbols = listOf(
    OrbitSymbolSpec(R.drawable.sym_lingote, (-112).dp, (-84).dp, 54.dp, 0.0f, 180L),
    OrbitSymbolSpec(R.drawable.sym_amuleto, 114.dp, (-78).dp, 52.dp, 1.3f, 250L),
    OrbitSymbolSpec(R.drawable.sym_moeda, (-124).dp, 38.dp, 50.dp, 2.5f, 320L),
    OrbitSymbolSpec(R.drawable.sym_fogos, 122.dp, 46.dp, 50.dp, 3.8f, 390L),
    OrbitSymbolSpec(R.drawable.sym_laranja, 0.dp, (-132).dp, 46.dp, 5.1f, 450L)
)

@Composable
fun TigreSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current

    val backdropAlpha = remember { Animatable(0f) }
    val backdropScale = remember { Animatable(1.10f) }
    val heroScale = remember { Animatable(0.45f) }
    val heroAlpha = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val loadProgress = remember { Animatable(0f) }
    var canSkip by remember { mutableStateOf(false) }

    val symbolScales = remember { SplashOrbitSymbols.map { Animatable(0f) } }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient_transition")
    val rayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_rays"
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_particles"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_pulse"
    )
    val bobAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_bob"
    )

    LaunchedEffect(Unit) {
        launch {
            backdropAlpha.animateTo(1f, tween(durationMillis = 420))
        }
        launch {
            backdropScale.animateTo(1.0f, tween(durationMillis = 2700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(80L)
            launch { heroAlpha.animateTo(1f, tween(durationMillis = 320)) }
            launch {
                heroScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.52f,
                        stiffness = 280f
                    )
                )
            }
            launch {
                shockwave.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
            }
        }
        SplashOrbitSymbols.forEachIndexed { index, spec ->
            launch {
                delay(spec.enterDelayMs)
                symbolScales[index].animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        launch {
            delay(260L)
            launch { titleAlpha.animateTo(1f, tween(durationMillis = 420)) }
            launch { titleOffsetY.animateTo(0f, tween(durationMillis = 460, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(750L)
            canSkip = true
        }

        loadProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2450, easing = FastOutSlowInEasing)
        )
        delay(220L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ink)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (canSkip) onFinished()
                }
            )
            .testTag("splash_screen")
    ) {
        // Layer 1: Atmospheric Jade Temple Backdrop with Ken Burns zoom
        Image(
            painter = painterResource(id = R.drawable.img_splash_backdrop_1798677189984),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(backdropScale.value)
                .alpha(backdropAlpha.value * 0.88f)
        )

        // Subtle dark emerald radial vignette to make central emblem and text pop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.ink.copy(alpha = 0.58f),
                        0.45f to colors.ink.copy(alpha = 0.34f),
                        0.78f to colors.ink.copy(alpha = 0.78f),
                        1.0f to colors.ink.copy(alpha = 0.96f)
                    )
                )
        )

        // Layer 2: Rotating golden sunbeams, expanding shockwave rings & rising gold ember sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.41f)
            val maxRadius = maxOf(size.width, size.height) * 0.60f

            // Radiant golden core halo behind the medallion
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.winFlashGlow.copy(alpha = 0.24f + 0.12f * pulse),
                        colors.amber.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * 0.72f
                ),
                radius = maxRadius * 0.72f,
                center = center
            )

            // Rotating golden light rays
            rotate(degrees = rayRotation, pivot = center) {
                val rayCount = 12
                val rayLen = maxRadius * 0.92f
                for (i in 0 until rayCount) {
                    val angleRad = (i * (360.0 / rayCount)) * (PI / 180.0)
                    val end = Offset(
                        x = center.x + (cos(angleRad) * rayLen).toFloat(),
                        y = center.y + (sin(angleRad) * rayLen).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.winFlashCore.copy(alpha = 0.14f + 0.08f * pulse),
                                Color.Transparent
                            ),
                            start = center,
                            end = end
                        ),
                        start = center,
                        end = end,
                        strokeWidth = 20.dp.toPx()
                    )
                }
            }

            // Opening shockwave rings when tiger bursts in
            val sw = shockwave.value
            if (sw > 0f && sw < 1f) {
                val ringAlpha = (1f - sw).coerceIn(0f, 1f)
                val ringRadius = 56.dp.toPx() + maxRadius * 0.68f * sw
                drawCircle(
                    color = colors.winFlashCore.copy(alpha = 0.58f * ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = (6f * (1f - sw) + 1.5f).dp.toPx())
                )
                drawCircle(
                    color = colors.amber.copy(alpha = 0.35f * ringAlpha),
                    radius = ringRadius * 0.74f,
                    center = center,
                    style = Stroke(width = (3.5f * (1f - sw) + 1f).dp.toPx())
                )
            }

            // Rising golden sparkles & embers
            val particleCount = 26
            for (i in 0 until particleCount) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val seedOffset = ((i * 37) % 100) / 100f
                val yProgress = (particlePhase + seedOffset) % 1f
                val sway = sin((yProgress * 2.0 * PI) + i).toFloat() * 14.dp.toPx()
                val px = size.width * seedX + sway
                val py = size.height * (1.05f - yProgress * 1.15f)
                val edgeFade = sin(yProgress * PI).toFloat().coerceIn(0f, 1f)
                val radius = (1.6f + (i % 4) * 0.9f).dp.toPx()
                val color = if (i % 3 == 0) colors.winFlashCore else colors.amber
                drawCircle(
                    color = color.copy(alpha = 0.75f * edgeFade),
                    radius = radius,
                    center = Offset(px, py)
                )
            }
        }

        // Layer 3 & 4: Foreground Emblem Stage + Title + Progress Bar
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle pill badge
            Surface(
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(999.dp),
                color = colors.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.splash_badge),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = colors.amber,
                        maxLines = 1
                    )
                }
            }

            // Centerpiece: Orbiting lucky symbols + Hero Golden Tiger Medallion
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier.size(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Orbiting lucky symbol badges floating gently around the hero
                    SplashOrbitSymbols.forEachIndexed { index, spec ->
                        val entryScale = symbolScales[index].value
                        if (entryScale > 0.02f) {
                            val bobY = (sin(bobAngle + spec.phaseOffset) * 6f).dp
                            Surface(
                                modifier = Modifier
                                    .offset(x = spec.offsetX, y = spec.offsetY + bobY)
                                    .size(spec.size)
                                    .scale(entryScale),
                                shape = CircleShape,
                                color = colors.surface.copy(alpha = 0.90f),
                                border = BorderStroke(1.5.dp, colors.amber.copy(alpha = 0.7f)),
                                shadowElevation = 6.dp
                            ) {
                                Image(
                                    painter = painterResource(id = spec.drawableRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(7.dp)
                                )
                            }
                        }
                    }

                    // Main Golden Tiger Hero Medallion
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .scale(heroScale.value * (1f + 0.022f * pulse))
                            .alpha(heroAlpha.value)
                            .clip(CircleShape)
                            .background(colors.ink)
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        colors.winFlashCore,
                                        colors.amber,
                                        colors.amberPressed,
                                        colors.winFlashCore
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_splash_tiger_hero_1798677191585),
                            contentDescription = stringResource(R.string.cd_splash_hero),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title & subtitle with entrance glide
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .alpha(titleAlpha.value)
                        .offset(y = titleOffsetY.value.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = colors.winFlashCore,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.splash_tagline),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.amber,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom animated golden loading bar & skip prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .padding(bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.raised)
                        .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(loadProgress.value.coerceIn(0.04f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        colors.amberPressed,
                                        colors.amber,
                                        colors.winFlashCore
                                    )
                                )
                            )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        if (canSkip) R.string.splash_tap_enter else R.string.splash_loading
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedInk,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
