package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PaylineResult
import com.example.core.ReelSpinMotion
import com.example.core.SlotLogic
import com.example.core.SymbolType
import com.example.ui.StatusTone
import com.example.ui.theme.LocalTigreColors
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private val FallbackStrip: List<SymbolType> = SlotLogic.BALANCED_STRIP_TEMPLATE

@Composable
fun ReelBoard(
    grid: List<SymbolType>,
    columnSpinning: List<Boolean>,
    spinGeneration: Long,
    spinMotion: ReelSpinMotion?,
    brakeFlashGeneration: Long,
    jackpotPool: Int,
    winStreak: Int,
    turbo: Boolean,
    winningCellMask: Int,
    winningPaylines: List<PaylineResult> = emptyList(),
    winMultiplier: Int = 1,
    winShowcaseId: Long = 0L,
    reelHeight: Dp = 276.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val anySpinning = columnSpinning.any { it }
    val hasActiveWin = !anySpinning && (winningPaylines.isNotEmpty() || winningCellMask != 0)

    // Brief visual flash on the drum frame when the player hits instant brake
    val brakeFlash = remember { Animatable(0f) }
    LaunchedEffect(brakeFlashGeneration) {
        if (brakeFlashGeneration > 0L) {
            brakeFlash.snapTo(1f)
            brakeFlash.animateTo(0f, animationSpec = tween(durationMillis = 280))
        }
    }

    // Two-phase win showcase:
    // Phase A (focusedLineIndex == null): burst all winning lines together
    // Phase B (focusedLineIndex in indices): cycle each winning line individually
    var focusedLineIndex by remember(winShowcaseId) { mutableStateOf<Int?>(null) }

    LaunchedEffect(winShowcaseId, winningPaylines, anySpinning, turbo) {
        focusedLineIndex = null
        if (!anySpinning && winningPaylines.size > 1) {
            val allTogetherMs = if (turbo) 950L else 1450L
            val perLineMs = if (turbo) 950L else 1350L
            while (true) {
                focusedLineIndex = null
                delay(allTogetherMs)
                for (index in winningPaylines.indices) {
                    focusedLineIndex = index
                    delay(perLineMs)
                }
            }
        }
    }

    val focusedLine = focusedLineIndex?.let { winningPaylines.getOrNull(it) }
    val activePaylines = when {
        !hasActiveWin -> emptyList()
        focusedLine != null -> listOf(focusedLine)
        else -> winningPaylines
    }
    val activeCellMask = when {
        !hasActiveWin -> 0
        focusedLine != null -> SlotLogic.cellMaskForLine(focusedLine.lineIndex)
        else -> winningCellMask
    }

    val flashPhase: Float
    val sparkProgress: Float
    if (hasActiveWin) {
        val infiniteTransition = rememberInfiniteTransition(label = "win_flash_transition")
        val animatedFlash by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "win_flash_phase"
        )
        val animatedSpark by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "win_spark_progress"
        )
        flashPhase = animatedFlash
        sparkProgress = animatedSpark
    } else {
        flashPhase = 0f
        sparkProgress = 0f
    }

    val outerBorderColor = when {
        brakeFlash.value > 0.05f -> lerp(colors.border, colors.stopBorder, brakeFlash.value)
        hasActiveWin -> lerp(colors.amber, colors.winFlashCore, flashPhase * 0.75f)
        anySpinning -> colors.amber.copy(alpha = 0.55f)
        else -> colors.border
    }
    val drumBorderColor = when {
        brakeFlash.value > 0.05f -> lerp(colors.border, colors.stopBorder, brakeFlash.value)
        hasActiveWin -> lerp(colors.amber.copy(alpha = 0.65f), colors.winFlashGlow, flashPhase)
        else -> colors.border
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(if (hasActiveWin || brakeFlash.value > 0.05f) 2.dp else 1.dp, outerBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.board_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.paper
                )
                Spacer(modifier = Modifier.width(8.dp))
                BoardStatusPill(
                    hasWin = hasActiveWin,
                    winningPaylines = winningPaylines,
                    focusedLine = focusedLine,
                    winMultiplier = winMultiplier,
                    flashPhase = flashPhase
                )
            }

            // Live Rewards HUD: Progressive Jackpot ("Cofre do Tigre") + Win Streak Combo Meter
            RewardsHudStrip(
                jackpotPool = jackpotPool,
                winStreak = winStreak
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.ink,
                border = BorderStroke(
                    if (hasActiveWin || brakeFlash.value > 0.05f) 1.5.dp else 1.dp,
                    drumBorderColor
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(reelHeight)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val colSymbols = listOf(
                                grid.getOrElse(col) { SymbolType.Wild },
                                grid.getOrElse(3 + col) { SymbolType.Wild },
                                grid.getOrElse(6 + col) { SymbolType.Wild }
                            )
                            val colWinFlags = listOf(
                                (activeCellMask and (1 shl col)) != 0,
                                (activeCellMask and (1 shl (3 + col))) != 0,
                                (activeCellMask and (1 shl (6 + col))) != 0
                            )
                            SpinningReelColumn(
                                columnIndex = col,
                                landedSymbols = colSymbols,
                                winningFlags = colWinFlags,
                                hasActiveWin = hasActiveWin,
                                flashPhase = flashPhase,
                                isSpinning = columnSpinning.getOrElse(col) { false },
                                spinGeneration = spinGeneration,
                                spinMotion = spinMotion,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }

                    // Top and bottom subtle cylindrical reel drum shadow vignette
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        colors.ink.copy(alpha = if (anySpinning) 0.72f else 0.26f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        colors.ink.copy(alpha = if (anySpinning) 0.72f else 0.26f)
                                    )
                                )
                            )
                    )

                    // Luminous payline beams connecting the winning symbols
                    if (activePaylines.isNotEmpty()) {
                        PaylineBeamsOverlay(
                            activePaylines = activePaylines,
                            flashPhase = flashPhase,
                            sparkProgress = sparkProgress,
                            cellSpacing = 8.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardsHudStrip(
    jackpotPool: Int,
    winStreak: Int
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    val comboMultiplier = SlotLogic.comboMultiplierForStreak(winStreak)
    val comboActive = winStreak >= 2
    val comboHot = winStreak >= SlotLogic.MAX_COMBO_STEP

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Progressive Jackpot pill ("Cofre do Tigre")
        Surface(
            modifier = Modifier
                .weight(1.25f)
                .testTag("jackpot_hud_pill"),
            shape = RoundedCornerShape(10.dp),
            color = colors.raised,
            border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.hud_jackpot_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = ptBrFormatter.format(jackpotPool),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = colors.amber,
                    maxLines = 1
                )
            }
        }

        // Consecutive Win Streak Combo pill
        val comboAccent = when {
            comboHot -> colors.amber
            comboActive -> colors.mint
            else -> colors.mutedInk
        }
        Surface(
            modifier = Modifier
                .weight(0.95f)
                .testTag("combo_hud_pill"),
            shape = RoundedCornerShape(10.dp),
            color = if (comboHot) colors.amber.copy(alpha = 0.14f) else colors.raised,
            border = BorderStroke(
                width = 1.dp,
                color = if (comboActive) comboAccent.copy(alpha = 0.65f) else colors.border
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = comboAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.hud_combo_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (comboActive) colors.paper else colors.mutedInk,
                        maxLines = 1
                    )
                }
                Text(
                    text = SlotLogic.comboLabelForMultiplier(comboMultiplier),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = comboAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SpinningReelColumn(
    columnIndex: Int,
    landedSymbols: List<SymbolType>,
    winningFlags: List<Boolean>,
    hasActiveWin: Boolean,
    flashPhase: Float,
    isSpinning: Boolean,
    spinGeneration: Long,
    spinMotion: ReelSpinMotion?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val strip = spinMotion?.strips?.getOrNull(columnIndex) ?: FallbackStrip
    val spacing = 8.dp
    val spacingPx = with(density) { spacing.toPx() }

    var scrollPosition by remember(columnIndex) { mutableFloatStateOf((columnIndex * 3).toFloat()) }
    var wasSpinning by remember(columnIndex) { mutableStateOf(false) }
    val settleFraction = remember(columnIndex) { Animatable(0f) }

    LaunchedEffect(isSpinning, spinGeneration, spinMotion?.startTimeNanos) {
        if (isSpinning) {
            wasSpinning = true
            settleFraction.snapTo(0f)
            val activeMotion = spinMotion
            if (activeMotion != null) {
                while (true) {
                    withFrameNanos {
                        scrollPosition = activeMotion.scrollPositionAt(columnIndex, System.nanoTime())
                    }
                }
            }
        } else if (wasSpinning) {
            wasSpinning = false
            // Start settle from the exact fractional tile position where the column stopped/braked
            val initialFraction = spinMotion?.lockedFractions?.getOrNull(columnIndex) ?: 0f
            val startValue = if (abs(initialFraction) < 0.04f) -0.10f else initialFraction
            settleFraction.snapTo(startValue)
            settleFraction.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = 560f
                )
            )
        }
    }

    val shouldClip = isSpinning || abs(settleFraction.value) > 0.005f

    BoxWithConstraints(
        modifier = modifier.then(
            if (shouldClip) {
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clipToBounds()
            } else {
                Modifier
            }
        )
    ) {
        val cellHeight = ((maxHeight - spacing * 2) / 3f).coerceAtLeast(48.dp)
        val cellHeightPx = with(density) { cellHeight.toPx() }
        val stepPx = cellHeightPx + spacingPx

        if (isSpinning) {
            val baseIndex = floor(scrollPosition).toInt()
            val fraction = scrollPosition - baseIndex

            // Draw 4 tiles flowing continuously downward (top-to-bottom wrap)
            for (slot in -1..2) {
                val stripIdx = Math.floorMod(baseIndex - slot, strip.size)
                val symbol = strip[stripIdx]
                val yOffsetPx = ((slot + fraction) * stepPx).roundToInt()

                ReelTile(
                    symbol = symbol,
                    isWinning = false,
                    isDimmed = false,
                    flashPhase = 0f,
                    isMoving = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellHeight)
                        .offset { IntOffset(0, yOffsetPx) }
                )
            }
        } else {
            val settlePx = (settleFraction.value * stepPx).roundToInt()
            for (row in 0 until 3) {
                val yOffsetPx = (row * stepPx).roundToInt() + settlePx
                val cellIndex = row * 3 + columnIndex
                val isTileWinning = winningFlags[row]
                ReelTile(
                    symbol = landedSymbols[row],
                    isWinning = isTileWinning,
                    isDimmed = hasActiveWin && !isTileWinning,
                    flashPhase = if (isTileWinning) flashPhase else 0f,
                    isMoving = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellHeight)
                        .offset { IntOffset(0, yOffsetPx) }
                        .testTag("reel_tile_$cellIndex")
                )
            }
        }
    }
}

@Composable
private fun ReelTile(
    symbol: SymbolType,
    isWinning: Boolean,
    isDimmed: Boolean,
    flashPhase: Float,
    isMoving: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val isWild = symbol == SymbolType.Wild

    val baseFrameColor by animateColorAsState(
        targetValue = when {
            isWinning -> colors.amber
            isMoving -> colors.amber.copy(alpha = 0.35f)
            isDimmed -> colors.border.copy(alpha = 0.45f)
            else -> colors.border
        },
        animationSpec = tween(durationMillis = 160),
        label = "reel_frame_color"
    )
    val frameColor = if (isWinning) {
        lerp(colors.amber, colors.winFlashCore, flashPhase)
    } else {
        baseFrameColor
    }

    val winEntryScale by animateFloatAsState(
        targetValue = if (isWinning) 1.02f else if (isDimmed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reel_win_scale"
    )
    val tileScale = if (isWinning) {
        winEntryScale + 0.05f * flashPhase
    } else {
        winEntryScale
    }

    val tileAlpha by animateFloatAsState(
        targetValue = when {
            isMoving -> 0.92f
            isDimmed -> 0.36f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 180),
        label = "reel_dim_alpha"
    )

    val tileShape = RoundedCornerShape(11.dp)
    val glowColor = colors.winFlashGlow
    val coreColor = colors.winFlashCore

    Box(
        modifier = modifier
            .scale(tileScale)
            .graphicsLayer {
                scaleY = if (isMoving) 1.06f else 1f
            }
            .drawBehind {
                if (isWinning) {
                    val cornerPx = 13.dp.toPx()
                    val spreadPx = (3f + 4.5f * flashPhase).dp.toPx()
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.28f + 0.44f * flashPhase),
                        topLeft = Offset(-spreadPx, -spreadPx),
                        size = Size(size.width + spreadPx * 2f, size.height + spreadPx * 2f),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = (4f + 3f * flashPhase).dp.toPx())
                    )
                }
            }
            .alpha(tileAlpha)
            .clip(tileShape)
            .background(symbol.surfaceColor())
            .then(
                if (isWinning) {
                    Modifier.drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    coreColor.copy(alpha = 0.22f + 0.42f * flashPhase),
                                    glowColor.copy(alpha = 0.14f + 0.30f * flashPhase),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = maxOf(size.width, size.height) * (0.72f + 0.18f * flashPhase)
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .border(
                width = if (isWinning) (2.5f + 1.5f * flashPhase).dp else 1.dp,
                color = frameColor,
                shape = tileShape
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Text(
                text = symbol.tileBadgeText(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = when {
                    isWinning -> lerp(colors.amber, colors.winFlashCore, flashPhase)
                    isWild -> colors.amber
                    else -> colors.paper.copy(alpha = 0.9f)
                },
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = symbol.drawableRes()),
                    contentDescription = stringResource(R.string.cd_symbol_format, symbol.displayName),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 1.dp)
                )
                Text(
                    text = symbol.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = when {
                        isWinning -> lerp(colors.paper, colors.winFlashCore, flashPhase)
                        isWild -> colors.amber
                        else -> colors.paper
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isWinning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.winFlashCore.copy(alpha = 0.05f + 0.28f * flashPhase),
                                colors.winFlashGlow.copy(alpha = 0.04f + 0.16f * flashPhase),
                                colors.winFlashCore.copy(alpha = 0.08f + 0.30f * flashPhase)
                            )
                        )
                    )
            )
        } else if (isDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.winDimScrim)
            )
        }
    }
}

@Composable
fun StatusStrip(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val textColor = when (tone) {
        StatusTone.Paper -> colors.paper
        StatusTone.Mint -> colors.mint
        StatusTone.Amber -> colors.amber
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_strip"),
        shape = RoundedCornerShape(12.dp),
        color = colors.raised,
        border = BorderStroke(
            width = 1.dp,
            color = when (tone) {
                StatusTone.Amber -> colors.amber.copy(alpha = 0.5f)
                StatusTone.Mint -> colors.mint.copy(alpha = 0.4f)
                StatusTone.Paper -> colors.border
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when (tone) {
                            StatusTone.Mint -> colors.mint
                            else -> colors.amber
                        }
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
