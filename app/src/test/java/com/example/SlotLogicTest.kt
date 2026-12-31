package com.example

import com.example.core.JackpotTier
import com.example.core.ReelSpinMotion
import com.example.core.SlotLogic
import com.example.core.SymbolType
import com.example.economy.EconomyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SlotLogicTest {

    @Test
    fun telaCheiaLingoteAplicaMultiLinhaCincoVezesEGrandeJackpot() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val grid = fullGrid(SymbolType.Lingote)

        val result = logic.evaluate(grid, bet = 2, jackpotPool = 300)

        assertTrue(result.bonusTriggered)
        assertTrue(result.fullGridTriggered)
        assertEquals(8, result.paylineResults.size)
        assertEquals(80, result.baseCredits)
        assertEquals(50, result.multiLineBonusPercent)
        assertEquals(120, result.multiLineCredits)
        assertEquals(5, result.bonusMultiplier)
        assertEquals(JackpotTier.Grand, result.jackpotTier)
        assertEquals(300, result.jackpotCredits)
        // 120 * 5 + 300 = 900
        assertEquals(900, result.totalCredits)
    }

    @Test
    fun wildCompletaLinhaDeMoedas() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val grid = emptyGrid().toMutableList()
        grid[0] = SymbolType.Moeda
        grid[1] = SymbolType.Wild
        grid[2] = SymbolType.Moeda

        val result = logic.evaluate(grid, bet = 1)

        assertEquals(1, result.paylineResults.size)
        assertEquals(SymbolType.Moeda, result.paylineResults[0].symbol)
        assertEquals(2, result.paylineResults[0].credits)
        assertEquals(2, result.totalCredits)
    }

    @Test
    fun duasLinhasEmXAplicamBonusDeVinteECincoPorCento() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val grid = listOf(
            SymbolType.Lingote, SymbolType.Amuleto, SymbolType.Lingote,
            SymbolType.Fogos, SymbolType.Lingote, SymbolType.Laranja,
            SymbolType.Lingote, SymbolType.Moeda, SymbolType.Lingote
        )

        val result = logic.evaluate(grid, bet = 2, jackpotPool = 200)

        assertEquals(2, result.paylineResults.size)
        assertEquals(setOf(6, 7), result.paylineResults.map { it.lineIndex }.toSet())
        assertEquals(20, result.baseCredits)
        assertEquals(25, result.multiLineBonusPercent)
        assertEquals(25, result.multiLineCredits)
        // 2 premium Lingote lines qualify for Mini Jackpot (25% of 200 = 50)
        assertEquals(JackpotTier.Mini, result.jackpotTier)
        assertEquals(50, result.jackpotCredits)
        assertEquals(75, result.totalCredits)
    }

    @Test
    fun comboDeVitoriasConsecutivasEscalaAteDuasVezes() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val grid = listOf(
            SymbolType.Moeda, SymbolType.Moeda, SymbolType.Moeda,
            SymbolType.Fogos, SymbolType.Laranja, SymbolType.Lingote,
            SymbolType.Amuleto, SymbolType.Fogos, SymbolType.Laranja
        )

        val firstWin = logic.evaluate(grid, bet = 4, currentWinStreak = 0)
        val secondWin = logic.evaluate(grid, bet = 4, currentWinStreak = 1)
        val thirdWin = logic.evaluate(grid, bet = 4, currentWinStreak = 2)
        val fourthWin = logic.evaluate(grid, bet = 4, currentWinStreak = 3)

        assertEquals(1.0f, firstWin.comboMultiplier, 0.001f)
        assertEquals(8, firstWin.totalCredits)

        assertEquals(1.25f, secondWin.comboMultiplier, 0.001f)
        assertEquals(10, secondWin.totalCredits)

        assertEquals(1.5f, thirdWin.comboMultiplier, 0.001f)
        assertEquals(12, thirdWin.totalCredits)

        assertEquals(2.0f, fourthWin.comboMultiplier, 0.001f)
        assertEquals(16, fourthWin.totalCredits)
    }

    @Test
    fun giroGratisPreservaComboSemQuebrarQuandoNaoPremia() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val losingGrid = listOf(
            SymbolType.Lingote, SymbolType.Amuleto, SymbolType.Moeda,
            SymbolType.Fogos, SymbolType.Laranja, SymbolType.Lingote,
            SymbolType.Amuleto, SymbolType.Moeda, SymbolType.Fogos
        )

        val paidLoss = logic.evaluate(losingGrid, bet = 5, freeSpin = false, currentWinStreak = 3)
        val freeSpinLoss = logic.evaluate(losingGrid, bet = 5, freeSpin = true, currentWinStreak = 3)

        assertEquals(0, paidLoss.comboStep)
        assertEquals(3, freeSpinLoss.comboStep)
    }

    @Test
    fun tresTigresEmLinhaAtivamDezVezesGrandeJackpotETresGirosGratis() {
        val logic = SlotLogic(seed = 1, bonusChance = 0f)
        val grid = listOf(
            SymbolType.Wild, SymbolType.Amuleto, SymbolType.Moeda,
            SymbolType.Fogos, SymbolType.Wild, SymbolType.Laranja,
            SymbolType.Laranja, SymbolType.Moeda, SymbolType.Wild
        )

        val result = logic.evaluate(grid, bet = 2, jackpotPool = 250)

        assertTrue(result.tripleTigerTriggered)
        assertTrue(result.bonusTriggered)
        assertEquals(10, result.bonusMultiplier)
        assertEquals(3, result.bonusSpinsAwarded)
        assertEquals(16, result.baseCredits)
        assertEquals(JackpotTier.Grand, result.jackpotTier)
        assertEquals(250, result.jackpotCredits)
        // 16 * 10 + 250 = 410
        assertEquals(410, result.totalCredits)
    }

    @Test
    fun fitaBalanceadaTemVinteEDuasPosicoesComDistribuicaoEsperada() {
        val logic = SlotLogic(seed = 42)
        val strip = logic.generateBalancedStrip()

        assertEquals(22, strip.size)
        assertEquals(6, strip.count { it == SymbolType.Laranja })
        assertEquals(5, strip.count { it == SymbolType.Fogos })
        assertEquals(4, strip.count { it == SymbolType.Moeda })
        assertEquals(3, strip.count { it == SymbolType.Amuleto })
        assertEquals(2, strip.count { it == SymbolType.Lingote })
        assertEquals(2, strip.count { it == SymbolType.Wild })
    }

    @Test
    fun cinematicaNormalDuraEmMediaSeisSegundosEParadaEmCascata() {
        val logic = SlotLogic(seed = 99)
        val random = Random(99)
        var totalLastStop = 0L
        val samples = 200
        repeat(samples) {
            val motion = ReelSpinMotion.create(
                generation = it.toLong(),
                slotLogic = logic,
                turbo = false,
                startTimeNanos = 1_000_000_000L,
                random = random
            )
            assertTrue(motion.scheduledStopDelaysMs[0] < motion.scheduledStopDelaysMs[1])
            assertTrue(motion.scheduledStopDelaysMs[1] < motion.scheduledStopDelaysMs[2])
            assertTrue(motion.scheduledStopDelaysMs[2] in 5800L..6200L)
            totalLastStop += motion.scheduledStopDelaysMs[2]
        }
        val avgMs = totalLastStop / samples
        assertTrue("Expected average near 6000ms, got $avgMs", avgMs in 5900L..6100L)
    }

    @Test
    fun cinematicaTurboDuraQuatroSegundosEParadaSimultanea() {
        val logic = SlotLogic(seed = 7)
        val motion = ReelSpinMotion.create(
            generation = 1L,
            slotLogic = logic,
            turbo = true,
            startTimeNanos = 0L,
            random = Random(7)
        )

        assertEquals(listOf(4000L, 4000L, 4000L), motion.scheduledStopDelaysMs)
    }

    @Test
    fun freioImediatoCapturaExatamenteOsSimbolosVisiveisNaFita() {
        val strip = listOf(
            SymbolType.Laranja, SymbolType.Fogos, SymbolType.Moeda,
            SymbolType.Amuleto, SymbolType.Lingote, SymbolType.Wild
        )
        val motion = ReelSpinMotion(
            generation = 1L,
            strips = listOf(strip, strip, strip),
            startOffsets = listOf(2.0f, 3.0f, 4.0f),
            speeds = listOf(2.0f, 2.0f, 2.0f),
            startTimeNanos = 0L,
            turbo = false,
            scheduledStopDelaysMs = listOf(2400L, 4200L, 6000L)
        )

        // At t = 0.6s, col 0 scrollPosition = 2.0 + 1.2 = 3.2 -> snappedIndex = 3
        val tNanos = 600_000_000L
        val snapped = motion.snappedIndexAt(0, tNanos)
        assertEquals(3, snapped)
        val visible = motion.visibleColumnSymbols(0, snapped)
        // rows 0, 1, 2 correspond to strip[3], strip[2], strip[1]
        assertEquals(listOf(SymbolType.Amuleto, SymbolType.Moeda, SymbolType.Fogos), visible)
    }

    @Test
    fun apostaLivreEDegrausAdaptativosRespeitamSaldoDisponivel() {
        assertEquals(11, EconomyManager.computeSteppedBet(current = 10, direction = 1, maxBalance = 11))
        assertEquals(15, EconomyManager.computeSteppedBet(current = 10, direction = 1, maxBalance = 500))
        assertEquals(60, EconomyManager.computeSteppedBet(current = 50, direction = 1, maxBalance = 500))
        assertEquals(250, EconomyManager.computeSteppedBet(current = 200, direction = 1, maxBalance = 500))
        assertEquals(50, EconomyManager.computeSteppedBet(current = 53, direction = -1, maxBalance = 500))
        assertEquals(1, EconomyManager.computeSteppedBet(current = 1, direction = -1, maxBalance = 500))

        assertEquals(1, EconomyManager.jackpotContributionForBet(1))
        assertEquals(5, EconomyManager.jackpotContributionForBet(100))
    }

    private fun emptyGrid(): List<SymbolType> = listOf(
        SymbolType.Laranja, SymbolType.Fogos, SymbolType.Laranja,
        SymbolType.Amuleto, SymbolType.Fogos, SymbolType.Moeda,
        SymbolType.Moeda, SymbolType.Amuleto, SymbolType.Fogos
    )

    private fun fullGrid(symbol: SymbolType): List<SymbolType> =
        List(SlotLogic.CELL_COUNT) { symbol }
}
