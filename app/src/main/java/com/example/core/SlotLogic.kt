package com.example.core

import kotlin.math.round
import kotlin.random.Random

enum class SymbolType(
    val displayName: String,
    val multiplier: Float,
    val multiplierLabel: String
) {
    Lingote("Lingote", 5f, "5×"),
    Amuleto("Amuleto", 3f, "3×"),
    Moeda("Moeda", 2f, "2×"),
    Fogos("Fogos", 1.5f, "1,5×"),
    Laranja("Laranja", 1f, "1×"),
    Wild("Tigre", 8f, "8×");

    companion object {
        val regularSymbols: List<SymbolType> = listOf(Lingote, Amuleto, Moeda, Fogos, Laranja)
    }
}

enum class JackpotTier {
    None,
    Mini,
    Grand
}

data class PaylineResult(
    val lineIndex: Int,
    val symbol: SymbolType,
    val credits: Int
)

data class SpinResult(
    val grid: List<SymbolType>,
    val paylineResults: List<PaylineResult>,
    val baseCredits: Int,
    val multiLineBonusPercent: Int,
    val multiLineCredits: Int,
    val comboStep: Int,
    val comboMultiplier: Float,
    val fullGridTriggered: Boolean,
    val jackpotTier: JackpotTier,
    val jackpotCredits: Int,
    val totalCredits: Int,
    val bonusTriggered: Boolean,
    val tripleTigerTriggered: Boolean,
    val bonusMultiplier: Int,
    val bonusSpinsAwarded: Int,
    val winningCellMask: Int
)

class SlotLogic(
    seed: Int? = null,
    var bonusChance: Float = DEFAULT_BONUS_CHANCE
) {
    private val random: Random = if (seed != null) Random(seed) else Random.Default

    /**
     * Generates a freshly shuffled 22-position balanced reel strip for one column.
     * Weights: Laranja(6), Fogos(5), Moeda(4), Amuleto(3), Lingote(2), Tigre Wild(2).
     */
    fun generateBalancedStrip(): List<SymbolType> {
        val strip = BALANCED_STRIP_TEMPLATE.toMutableList()
        for (i in strip.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = strip[i]
            strip[i] = strip[j]
            strip[j] = tmp
        }
        return strip
    }

    fun spinGrid(): List<SymbolType> {
        val strip = BALANCED_STRIP_TEMPLATE
        return List(CELL_COUNT) {
            strip[random.nextInt(strip.size)]
        }
    }

    fun randomPreviewGrid(): List<SymbolType> = spinGrid()

    fun evaluate(
        grid: List<SymbolType>,
        bet: Int,
        freeSpin: Boolean = false,
        currentWinStreak: Int = 0,
        currentDryStreak: Int = 0,
        jackpotPool: Int = 0
    ): SpinResult {
        require(grid.size == CELL_COUNT) { "A grade deve ser 3x3." }
        require(bet > 0) { "A aposta deve ser maior que zero." }

        val lineResults = mutableListOf<PaylineResult>()
        var baseTotal = 0
        var winningCellMask = 0

        for (lineIndex in PAYLINES.indices) {
            val positions = PAYLINES[lineIndex]
            val lineSymbols = positions.map { pos -> grid[pos] }
            val resolved = resolveLine(lineSymbols)
            if (resolved != null) {
                val credits = round(bet * resolved.multiplier.toDouble()).toInt()
                if (credits > 0) {
                    lineResults += PaylineResult(
                        lineIndex = lineIndex,
                        symbol = resolved,
                        credits = credits
                    )
                    baseTotal += credits
                    for (position in positions) {
                        winningCellMask = winningCellMask or (1 shl position)
                    }
                }
            }
        }

        val hasLineWin = lineResults.isNotEmpty()
        val tripleTigerTriggered = lineResults.any { it.symbol == SymbolType.Wild }
        val fullGridTriggered = isEveryPositionCompatible(grid)

        // Layer 2: Multi-line bonus (+25% for 2 lines, +50% for 3+ lines)
        val multiLineBonusPercent = when {
            lineResults.size >= 3 -> MULTI_LINE_3_PLUS_BONUS_PERCENT
            lineResults.size == 2 -> MULTI_LINE_2_BONUS_PERCENT
            else -> 0
        }
        val multiLineCredits = if (baseTotal > 0) {
            round(baseTotal * (1.0 + multiLineBonusPercent / 100.0)).toInt()
        } else {
            0
        }

        // Layer 3: Consecutive win streak combo multiplier (1x -> 1.25x -> 1.5x -> 2x)
        val nextComboStep = when {
            hasLineWin -> (currentWinStreak + 1).coerceAtLeast(1)
            freeSpin -> currentWinStreak.coerceAtLeast(0)
            else -> 0
        }
        val comboMultiplier = if (hasLineWin) comboMultiplierForStreak(nextComboStep) else 1f

        // Anti-dry-streak pity boost for Lucky Round (only when base bonusChance > 0)
        val baseChance = bonusChance.coerceIn(0f, 1f).toDouble()
        val pityBoost = if (baseChance > 0.0 && !hasLineWin && currentDryStreak >= DRY_STREAK_PITY_START) {
            ((currentDryStreak - DRY_STREAK_PITY_START + 1) * DRY_STREAK_PITY_STEP).coerceAtMost(0.65)
        } else {
            0.0
        }
        val effectiveBonusChance = (baseChance + pityBoost).coerceIn(0.0, 1.0)
        val randomBonusRoll = effectiveBonusChance > 0.0 && random.nextDouble() < effectiveBonusChance

        val bonusTriggered = !freeSpin && (tripleTigerTriggered || fullGridTriggered || randomBonusRoll)

        val specialMultiplier = when {
            tripleTigerTriggered -> TRIGGER_MULTIPLIER
            fullGridTriggered && !freeSpin -> FULL_GRID_MULTIPLIER
            freeSpin -> FREE_SPIN_MULTIPLIER
            else -> 1
        }

        val linePayoutCredits = round(
            multiLineCredits * comboMultiplier.toDouble() * specialMultiplier.toDouble()
        ).toInt()

        // Layer 4: Progressive Jackpot ("Cofre do Tigre")
        val premiumLineCount = lineResults.count {
            it.symbol == SymbolType.Lingote || it.symbol == SymbolType.Wild
        }
        val jackpotTier = when {
            jackpotPool <= 0 -> JackpotTier.None
            tripleTigerTriggered || fullGridTriggered -> JackpotTier.Grand
            !freeSpin && (lineResults.size >= 3 || premiumLineCount >= 2) -> JackpotTier.Mini
            else -> JackpotTier.None
        }
        val jackpotCredits = when (jackpotTier) {
            JackpotTier.Grand -> jackpotPool
            JackpotTier.Mini -> round(jackpotPool * MINI_JACKPOT_SHARE).toInt().coerceAtLeast(1)
            JackpotTier.None -> 0
        }

        return SpinResult(
            grid = grid,
            paylineResults = lineResults,
            baseCredits = baseTotal,
            multiLineBonusPercent = multiLineBonusPercent,
            multiLineCredits = multiLineCredits,
            comboStep = nextComboStep,
            comboMultiplier = comboMultiplier,
            fullGridTriggered = fullGridTriggered,
            jackpotTier = jackpotTier,
            jackpotCredits = jackpotCredits,
            totalCredits = linePayoutCredits + jackpotCredits,
            bonusTriggered = bonusTriggered,
            tripleTigerTriggered = tripleTigerTriggered,
            bonusMultiplier = specialMultiplier,
            bonusSpinsAwarded = if (bonusTriggered) FREE_SPIN_COUNT else 0,
            winningCellMask = winningCellMask
        )
    }

    companion object {
        const val GRID_SIZE = 3
        const val CELL_COUNT = GRID_SIZE * GRID_SIZE
        const val DEFAULT_BONUS_CHANCE = 0.08f
        const val FREE_SPIN_COUNT = 3
        const val TRIGGER_MULTIPLIER = 10
        const val FULL_GRID_MULTIPLIER = 5
        const val FREE_SPIN_MULTIPLIER = 2

        const val MULTI_LINE_2_BONUS_PERCENT = 25
        const val MULTI_LINE_3_PLUS_BONUS_PERCENT = 50
        const val MINI_JACKPOT_SHARE = 0.25
        const val DRY_STREAK_PITY_START = 6
        const val DRY_STREAK_PITY_STEP = 0.06
        const val MAX_COMBO_STEP = 4

        val BALANCED_STRIP_TEMPLATE: List<SymbolType> = buildList {
            repeat(6) { add(SymbolType.Laranja) }
            repeat(5) { add(SymbolType.Fogos) }
            repeat(4) { add(SymbolType.Moeda) }
            repeat(3) { add(SymbolType.Amuleto) }
            repeat(2) { add(SymbolType.Lingote) }
            repeat(2) { add(SymbolType.Wild) }
        }

        val PAYLINES: List<IntArray> = listOf(
            // Horizontais
            intArrayOf(0, 1, 2),
            intArrayOf(3, 4, 5),
            intArrayOf(6, 7, 8),
            // Verticais
            intArrayOf(0, 3, 6),
            intArrayOf(1, 4, 7),
            intArrayOf(2, 5, 8),
            // Diagonais (em X)
            intArrayOf(0, 4, 8),
            intArrayOf(2, 4, 6)
        )

        fun comboMultiplierForStreak(winStreak: Int): Float = when {
            winStreak >= 4 -> 2.0f
            winStreak == 3 -> 1.5f
            winStreak == 2 -> 1.25f
            else -> 1.0f
        }

        fun comboLabelForMultiplier(multiplier: Float): String = when {
            multiplier >= 1.99f -> "×2"
            multiplier >= 1.49f -> "×1,5"
            multiplier >= 1.24f -> "×1,25"
            else -> "×1"
        }

        fun cellMaskForLine(lineIndex: Int): Int {
            val positions = PAYLINES.getOrNull(lineIndex) ?: return 0
            var mask = 0
            for (pos in positions) {
                mask = mask or (1 shl pos)
            }
            return mask
        }

        fun resolveLine(values: List<SymbolType>): SymbolType? {
            if (values.size != GRID_SIZE) return null

            var fixedSymbol: SymbolType? = null
            for (value in values) {
                if (value == SymbolType.Wild) continue
                if (fixedSymbol == null) {
                    fixedSymbol = value
                } else if (fixedSymbol != value) {
                    return null
                }
            }
            return fixedSymbol ?: SymbolType.Wild
        }

        fun isEveryPositionCompatible(grid: List<SymbolType>): Boolean {
            if (grid.size != CELL_COUNT) return false
            var target: SymbolType? = null
            for (symbol in grid) {
                if (symbol == SymbolType.Wild) continue
                if (target == null) {
                    target = symbol
                } else if (target != symbol) {
                    return false
                }
            }
            return true
        }
    }
}
