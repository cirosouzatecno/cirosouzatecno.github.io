package com.example.core

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Shared deterministic kinematics for a single 3-column spin session.
 * Both [com.example.ui.GameViewModel] and [com.example.ui.components.ReelBoard] read from
 * the exact same strip order, starting phase, speeds, and monotonic start timestamp so that
 * automatic stops and instant manual braking always lock the exact symbols visible on screen.
 */
data class ReelSpinMotion(
    val generation: Long,
    val strips: List<List<SymbolType>>,
    val startOffsets: List<Float>,
    val speeds: List<Float>,
    val startTimeNanos: Long,
    val turbo: Boolean,
    val scheduledStopDelaysMs: List<Long>,
    val lockedFractions: List<Float> = listOf(0f, 0f, 0f)
) {
    fun scrollPositionAt(columnIndex: Int, nowNanos: Long): Float {
        val elapsedSec = ((nowNanos - startTimeNanos).coerceAtLeast(0L)) / 1_000_000_000.0
        val offset = startOffsets[columnIndex]
        val speed = speeds[columnIndex]
        return (offset + speed * elapsedSec).toFloat()
    }

    fun snappedIndexAt(columnIndex: Int, nowNanos: Long): Int =
        scrollPositionAt(columnIndex, nowNanos).roundToInt()

    fun snapFractionAt(columnIndex: Int, nowNanos: Long): Float {
        val pos = scrollPositionAt(columnIndex, nowNanos)
        val snapped = pos.roundToInt()
        return (pos - snapped).coerceIn(-0.5f, 0.5f)
    }

    fun visibleColumnSymbols(columnIndex: Int, snappedIndex: Int): List<SymbolType> {
        val strip = strips[columnIndex]
        val size = strip.size
        return List(SlotLogic.GRID_SIZE) { row ->
            val idx = Math.floorMod(snappedIndex - row, size)
            strip[idx]
        }
    }

    companion object {
        const val NORMAL_AVG_TOTAL_MS = 6000L
        const val NORMAL_COL0_BASE_MS = 2400L
        const val NORMAL_COL1_BASE_MS = 4200L
        const val NORMAL_COL2_BASE_MS = 6000L
        const val NORMAL_JITTER_MS = 200L

        const val TURBO_TOTAL_MS = 4000L

        private val NORMAL_SPEEDS = listOf(11.4f, 12.6f, 13.8f)
        private val TURBO_SPEEDS = listOf(19.5f, 21.0f, 22.5f)

        fun create(
            generation: Long,
            slotLogic: SlotLogic,
            turbo: Boolean,
            startTimeNanos: Long,
            random: Random = Random.Default
        ): ReelSpinMotion {
            val strips = List(SlotLogic.GRID_SIZE) { slotLogic.generateBalancedStrip() }
            val startOffsets = strips.map { strip ->
                random.nextFloat() * strip.size
            }
            val speeds = if (turbo) TURBO_SPEEDS else NORMAL_SPEEDS
            val scheduledStops = if (turbo) {
                listOf(TURBO_TOTAL_MS, TURBO_TOTAL_MS, TURBO_TOTAL_MS)
            } else {
                val jitter = random.nextLong(-NORMAL_JITTER_MS, NORMAL_JITTER_MS + 1L)
                listOf(
                    (NORMAL_COL0_BASE_MS + jitter / 2L).coerceAtLeast(1800L),
                    (NORMAL_COL1_BASE_MS + jitter / 2L).coerceAtLeast(3400L),
                    (NORMAL_COL2_BASE_MS + jitter).coerceAtLeast(5200L)
                )
            }

            return ReelSpinMotion(
                generation = generation,
                strips = strips,
                startOffsets = startOffsets,
                speeds = speeds,
                startTimeNanos = startTimeNanos,
                turbo = turbo,
                scheduledStopDelaysMs = scheduledStops
            )
        }
    }
}
