package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PaylineResult
import com.example.core.SlotLogic
import com.example.ui.theme.LocalTigreColors
import kotlin.math.hypot

@Composable
fun paylineDisplayName(lineIndex: Int): String = when (lineIndex) {
    0 -> stringResource(R.string.payline_h_top)
    1 -> stringResource(R.string.payline_h_mid)
    2 -> stringResource(R.string.payline_h_bot)
    3 -> stringResource(R.string.payline_v_left)
    4 -> stringResource(R.string.payline_v_mid)
    5 -> stringResource(R.string.payline_v_right)
    6 -> stringResource(R.string.payline_d_main)
    7 -> stringResource(R.string.payline_d_anti)
    else -> stringResource(R.string.board_paylines_pill)
}

@Composable
fun BoardStatusPill(
    hasWin: Boolean,
    winningPaylines: List<PaylineResult>,
    focusedLine: PaylineResult?,
    winMultiplier: Int,
    flashPhase: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current

    if (!hasWin || winningPaylines.isEmpty()) {
        Surface(
            modifier = modifier.testTag("board_paylines_pill"),
            shape = RoundedCornerShape(8.dp),
            color = colors.raised
        ) {
            Text(
                text = stringResource(R.string.board_paylines_pill),
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        return
    }

    val totalCredits = winningPaylines.sumOf { it.credits * winMultiplier }
    val badgeText = when {
        focusedLine != null -> stringResource(
            R.string.win_badge_single_line,
            paylineDisplayName(focusedLine.lineIndex),
            focusedLine.credits * winMultiplier
        )
        winningPaylines.size == 1 -> stringResource(
            R.string.win_badge_single_line,
            paylineDisplayName(winningPaylines[0].lineIndex),
            winningPaylines[0].credits * winMultiplier
        )
        winningPaylines.size == 2 &&
            winningPaylines.map { it.lineIndex }.toSet() == setOf(6, 7) -> stringResource(
            R.string.win_badge_all_x,
            totalCredits
        )
        else -> stringResource(
            R.string.win_badge_all_plural,
            winningPaylines.size,
            totalCredits
        )
    }

    val borderColor = lerp(colors.amber, colors.winFlashCore, flashPhase)
    val bgColor = lerp(colors.celebrationBg, colors.amberPressed.copy(alpha = 0.34f), flashPhase * 0.65f)

    Surface(
        modifier = modifier.testTag("win_line_badge"),
        shape = RoundedCornerShape(9.dp),
        color = bgColor,
        border = BorderStroke((1.5f + 0.8f * flashPhase).dp, borderColor)
    ) {
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = lerp(colors.amber, colors.winFlashCore, flashPhase * 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaylineBeamsOverlay(
    activePaylines: List<PaylineResult>,
    flashPhase: Float,
    sparkProgress: Float,
    cellSpacing: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    if (activePaylines.isEmpty()) return

    val colors = LocalTigreColors.current
    val glowColor = colors.winFlashGlow
    val amberColor = colors.amber
    val coreColor = colors.winFlashCore

    Canvas(modifier = modifier.testTag("payline_beams_overlay")) {
        val spacingPx = cellSpacing.toPx()
        val cellWidth = (size.width - spacingPx * 2f) / 3f
        val cellHeight = (size.height - spacingPx * 2f) / 3f
        if (cellWidth <= 0f || cellHeight <= 0f) return@Canvas

        fun cellCenter(cellIndex: Int): Offset {
            val row = cellIndex / SlotLogic.GRID_SIZE
            val col = cellIndex % SlotLogic.GRID_SIZE
            val cx = col * (cellWidth + spacingPx) + cellWidth / 2f
            val cy = row * (cellHeight + spacingPx) + cellHeight / 2f
            return Offset(cx, cy)
        }

        val outerWidth = (15f + 7f * flashPhase).dp.toPx()
        val midWidth = (6f + 2.5f * flashPhase).dp.toPx()
        val coreWidth = (2.4f + 1.2f * flashPhase).dp.toPx()
        val nodeHaloRadius = (11f + 4.5f * flashPhase).dp.toPx()
        val nodeCoreRadius = (4.2f + 1.6f * flashPhase).dp.toPx()
        val sparkHaloRadius = 13.dp.toPx()
        val sparkCoreRadius = 5.dp.toPx()
        val endExtend = minOf(cellWidth, cellHeight) * 0.22f

        for (payline in activePaylines) {
            val positions = SlotLogic.PAYLINES.getOrNull(payline.lineIndex) ?: continue
            if (positions.size < 3) continue

            val p0 = cellCenter(positions[0])
            val p1 = cellCenter(positions[1])
            val p2 = cellCenter(positions[2])

            val dx = p2.x - p0.x
            val dy = p2.y - p0.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / len
            val uy = dy / len

            val startExt = Offset(p0.x - ux * endExtend, p0.y - uy * endExtend)
            val endExt = Offset(p2.x + ux * endExtend, p2.y + uy * endExtend)

            // 1. Wide pulsing golden aura
            drawLine(
                color = glowColor.copy(alpha = 0.24f + 0.34f * flashPhase),
                start = startExt,
                end = endExt,
                strokeWidth = outerWidth,
                cap = StrokeCap.Round
            )

            // 2. Vibrant amber beam body
            drawLine(
                color = amberColor.copy(alpha = 0.82f + 0.18f * flashPhase),
                start = startExt,
                end = endExt,
                strokeWidth = midWidth,
                cap = StrokeCap.Round
            )

            // 3. Hot cream-white inner filament
            drawLine(
                color = coreColor.copy(alpha = 0.75f + 0.25f * flashPhase),
                start = startExt,
                end = endExt,
                strokeWidth = coreWidth,
                cap = StrokeCap.Round
            )

            // Glowing anchor nodes on each of the 3 winning symbols
            for (pt in listOf(p0, p1, p2)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.55f + 0.35f * flashPhase),
                            Color.Transparent
                        ),
                        center = pt,
                        radius = nodeHaloRadius
                    ),
                    radius = nodeHaloRadius,
                    center = pt
                )
                drawCircle(
                    color = coreColor.copy(alpha = 0.85f + 0.15f * flashPhase),
                    radius = nodeCoreRadius,
                    center = pt
                )
            }

            // Luminous traveling spark gliding along the winning line
            val sparkPos = Offset(
                x = startExt.x + (endExt.x - startExt.x) * sparkProgress,
                y = startExt.y + (endExt.y - startExt.y) * sparkProgress
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.95f),
                        glowColor.copy(alpha = 0.6f),
                        Color.Transparent
                    ),
                    center = sparkPos,
                    radius = sparkHaloRadius
                ),
                radius = sparkHaloRadius,
                center = sparkPos
            )
            drawCircle(
                color = coreColor,
                radius = sparkCoreRadius,
                center = sparkPos
            )
        }
    }
}
