package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticFeedbackManager
import com.example.audio.SoundEffectPlayer
import com.example.core.JackpotTier
import com.example.core.PaylineResult
import com.example.core.ReelSpinMotion
import com.example.core.SlotLogic
import com.example.core.SpinResult
import com.example.TigreDaSorteApp
import com.example.core.SymbolType
import com.example.economy.EconomyManager
import com.example.economy.EconomySnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class GameOverlay {
    Paytable,
    Settings,
    CustomBet
}

enum class StatusTone {
    Paper,
    Mint,
    Amber
}

sealed interface StatusMessage {
    data object Ready : StatusMessage
    data object Spinning : StatusMessage
    data object SpinningTurbo : StatusMessage
    data object BonusSpinning : StatusMessage
    data object InsufficientBet : StatusMessage
    data object InsufficientSpin : StatusMessage
    data object NoWin : StatusMessage
    data class Win(val credits: Int) : StatusMessage
    data class BigWin(val credits: Int) : StatusMessage
    data class FullGridWin(val credits: Int) : StatusMessage
    data class MiniJackpotWin(val totalCredits: Int, val jackpotCredits: Int) : StatusMessage
    data class GrandJackpotWin(val totalCredits: Int, val jackpotCredits: Int) : StatusMessage
    data class BonusTriggered(val spinsAwarded: Int) : StatusMessage
    data class TripleTigerBonus(val totalCredits: Int, val jackpotCredits: Int = 0) : StatusMessage
    data class BonusCompleted(val totalBonusCredits: Int) : StatusMessage
    data class BonusSpinWin(val credits: Int, val remainingSpins: Int) : StatusMessage
    data object RefillClaimed : StatusMessage
    data object RefillAlreadyUsed : StatusMessage
    data object ZeroBalanceHint : StatusMessage
    data class ZeroBalanceTigerSpinsClaimed(val spinsAwarded: Int) : StatusMessage
    data class RewardedAdCredits(val credits: Int) : StatusMessage
}

enum class CelebrationKind {
    TripleTigerBonus,
    GrandJackpot,
    MiniJackpot,
    FullGrid,
    BonusUnlocked,
    BonusCompleted,
    BigWin,
    Win
}

data class CelebrationState(
    val id: Long,
    val kind: CelebrationKind,
    val credits: Int,
    val baseCredits: Int = credits,
    val multiplier: Int = 1,
    val comboMultiplier: Float = 1f,
    val multiLineBonusPercent: Int = 0,
    val jackpotCredits: Int = 0,
    val bonusSpinsAwarded: Int,
    val winningLinesCount: Int,
    val isFreeSpin: Boolean
)

data class SpecialMultiplierShowcaseState(
    val id: Long,
    val baseCredits: Int,
    val finalCredits: Int,
    val multiplier: Int,
    val jackpotCredits: Int = 0,
    val bonusSpinsAwarded: Int
)

data class GameUiState(
    val economy: EconomySnapshot = EconomySnapshot(),
    val grid: List<SymbolType> = List(SlotLogic.CELL_COUNT) { SymbolType.Wild },
    val columnSpinning: List<Boolean> = listOf(false, false, false),
    val spinGeneration: Long = 0L,
    val spinMotion: ReelSpinMotion? = null,
    val brakeFlashGeneration: Long = 0L,
    val winningCellMask: Int = 0,
    val winningPaylines: List<PaylineResult> = emptyList(),
    val winMultiplier: Int = 1,
    val winShowcaseId: Long = 0L,
    val lastWin: Int = 0,
    val spinning: Boolean = false,
    val turbo: Boolean = false,
    val autoRemaining: Int = 0,
    val statusMessage: StatusMessage = StatusMessage.Ready,
    val statusTone: StatusTone = StatusTone.Paper,
    val celebration: CelebrationState? = null,
    val specialMultiplierShowcase: SpecialMultiplierShowcaseState? = null,
    val activeOverlay: GameOverlay? = null,
    val exitRequested: Boolean = false,
    val shouldExitNow: Boolean = false
) {
    val isBonusActive: Boolean
        get() = economy.bonusSpinsRemaining > 0

    val activeRoundBet: Int
        get() = if (isBonusActive) economy.bonusBet else economy.selectedBet

    val canSpin: Boolean
        get() = !spinning && !exitRequested && (isBonusActive || economy.balance >= economy.selectedBet)

    val canStopReel: Boolean
        get() = spinning && !exitRequested && activeOverlay == null && columnSpinning.any { it }

    val canClaimZeroBalanceTigerSpins: Boolean
        get() = !spinning && !exitRequested && !isBonusActive && economy.balance == 0

    val stoppedReelsCount: Int
        get() = columnSpinning.count { !it }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val economy = EconomyManager(application)
    private val slotLogic = SlotLogic()
    private val sound = SoundEffectPlayer(application)
    private val haptics = HapticFeedbackManager(application)

    private val _uiState = MutableStateFlow(
        GameUiState(
            economy = economy.state.value,
            grid = slotLogic.randomPreviewGrid()
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var spinJob: Job? = null
    private var autoJob: Job? = null
    private var celebrationCounter: Long = 0L
    private var activeBrakeChannel: Channel<Unit>? = null
    private var activeShowcaseDismiss: CompletableDeferred<Unit>? = null

    // Contador de rodadas concluídas para exibição de anúncio a cada 5 rodadas.
    private var spinsSinceAd = 0
    private val _shouldShowAd = MutableStateFlow(false)
    val shouldShowAd: StateFlow<Boolean> = _shouldShowAd.asStateFlow()

    /** Chame isso depois de exibir o anúncio para baixar o sinal. */
    fun adShown() {
        _shouldShowAd.value = false
    }

    init {
        sound.muted = economy.state.value.muted
        haptics.enabled = economy.state.value.vibrationEnabled
        viewModelScope.launch {
            economy.state.collect { snapshot ->
                sound.muted = snapshot.muted
                haptics.enabled = snapshot.vibrationEnabled
                _uiState.update { it.copy(economy = snapshot) }
            }
        }
    }

    fun onAppForegrounded() {
        sound.onForegroundChanged(true)
    }

    fun onAppBackgrounded() {
        sound.onForegroundChanged(false)
    }

    fun onSpinOrStopClicked() {
        val current = _uiState.value
        if (current.activeOverlay != null || current.exitRequested) return

        if (current.canStopReel) {
            activeBrakeChannel?.trySend(Unit)
            return
        }

        if (current.spinning) return
        onSpinClicked()
    }

    fun onSpinClicked() {
        val current = _uiState.value
        if (current.spinning || current.exitRequested || current.activeOverlay != null) return

        val freeSpin = current.isBonusActive
        if (!freeSpin) {
            economy.adjustBetToBalance()
            val updated = economy.state.value
            if (updated.balance < updated.selectedBet || updated.balance < EconomySnapshot.MIN_BET) {
                sound.playError()
                haptics.vibrateError()
                stopAutoSpin()
                _uiState.update {
                    it.copy(
                        statusMessage = StatusMessage.InsufficientSpin,
                        statusTone = StatusTone.Paper
                    )
                }
                return
            }
        }

        spinJob = viewModelScope.launch {
            executeSpin(freeSpin)
        }
    }

    fun onSpecialMultiplierStrike() {
        sound.playTripleTigerMultiplier()
        haptics.vibrateTripleTigerMultiplier()
    }

    fun dismissSpecialMultiplierShowcase() {
        activeShowcaseDismiss?.complete(Unit)
    }

    private suspend fun executeSpin(freeSpin: Boolean) {
        val snapshotBefore = economy.state.value
        val roundBet = if (freeSpin) snapshotBefore.bonusBet else snapshotBefore.selectedBet
        val isTurbo = _uiState.value.turbo

        val brakeChannel = Channel<Unit>(capacity = Channel.CONFLATED)
        activeBrakeChannel = brakeChannel

        try {
            if (!freeSpin && !economy.trySpendBet()) {
                _uiState.update {
                    it.copy(
                        spinning = false,
                        columnSpinning = listOf(false, false, false)
                    )
                }
                return
            }

            val nextGeneration = _uiState.value.spinGeneration + 1L
            val startTimeNanos = System.nanoTime()
            var motion = ReelSpinMotion.create(
                generation = nextGeneration,
                slotLogic = slotLogic,
                turbo = isTurbo,
                startTimeNanos = startTimeNanos
            )

            _uiState.update {
                it.copy(
                    spinning = true,
                    columnSpinning = listOf(true, true, true),
                    spinGeneration = nextGeneration,
                    spinMotion = motion,
                    winningCellMask = 0,
                    winningPaylines = emptyList(),
                    winMultiplier = 1,
                    celebration = null,
                    specialMultiplierShowcase = null,
                    statusMessage = when {
                        freeSpin -> StatusMessage.BonusSpinning
                        isTurbo -> StatusMessage.SpinningTurbo
                        else -> StatusMessage.Spinning
                    },
                    statusTone = StatusTone.Paper
                )
            }

            sound.playSpinStart()
            sound.startSpinLoop()
            haptics.vibrateSpinStart()

            val lockedGrid = _uiState.value.grid.toMutableList()
            val lockedColumns = BooleanArray(SlotLogic.GRID_SIZE) { false }
            val lockedFractions = FloatArray(SlotLogic.GRID_SIZE) { 0f }

            fun captureColumn(col: Int, nowNanos: Long) {
                if (lockedColumns[col]) return
                val snappedIndex = motion.snappedIndexAt(col, nowNanos)
                val fraction = motion.snapFractionAt(col, nowNanos)
                val visibleSymbols = motion.visibleColumnSymbols(col, snappedIndex)
                for (row in 0 until SlotLogic.GRID_SIZE) {
                    lockedGrid[row * SlotLogic.GRID_SIZE + col] = visibleSymbols[row]
                }
                lockedColumns[col] = true
                lockedFractions[col] = fraction
            }

            fun commitLockedState(triggerBrakeFlash: Boolean) {
                motion = motion.copy(lockedFractions = lockedFractions.toList())
                val gridSnapshot = lockedGrid.toList()
                val spinningFlags = List(SlotLogic.GRID_SIZE) { col -> !lockedColumns[col] }
                _uiState.update { current ->
                    current.copy(
                        grid = gridSnapshot,
                        columnSpinning = spinningFlags,
                        spinMotion = motion,
                        brakeFlashGeneration = if (triggerBrakeFlash) {
                            current.brakeFlashGeneration + 1L
                        } else {
                            current.brakeFlashGeneration
                        }
                    )
                }
            }

            fun lockSingleColumn(col: Int, nowNanos: Long) {
                captureColumn(col, nowNanos)
                if (lockedColumns.all { it }) {
                    sound.stopSpinLoop()
                }
                commitLockedState(triggerBrakeFlash = false)
                sound.playColumnStop(col)
                haptics.vibrateReelStop(col)
            }

            fun brakeAllRemaining(nowNanos: Long, isManualBrake: Boolean) {
                sound.stopSpinLoop()
                var anyLockedNow = false
                for (col in 0 until SlotLogic.GRID_SIZE) {
                    if (!lockedColumns[col]) {
                        captureColumn(col, nowNanos)
                        anyLockedNow = true
                    }
                }
                if (anyLockedNow) {
                    commitLockedState(triggerBrakeFlash = isManualBrake)
                    sound.playBrakeAll()
                    haptics.vibrateBrakeAll()
                }
            }

            var brakedManually = false
            var tickCount = 0

            if (isTurbo) {
                // Turbo mode: spin 4.0 seconds and stop all 3 columns together (or brake immediately)
                val tickIntervalMs = 85L
                val targetStopMs = motion.scheduledStopDelaysMs.first()
                while (lockedColumns.any { !it }) {
                    if (brakeChannel.tryReceive().isSuccess) {
                        brakedManually = true
                        brakeAllRemaining(System.nanoTime(), isManualBrake = true)
                        break
                    }
                    val nowNanos = System.nanoTime()
                    val elapsedMs = (nowNanos - startTimeNanos) / 1_000_000L
                    if (elapsedMs >= targetStopMs) {
                        brakeAllRemaining(nowNanos, isManualBrake = false)
                        break
                    }

                    sound.playReelTick()
                    if (tickCount % 3 == 0) {
                        haptics.vibrateReelTick()
                    }
                    tickCount++

                    val remainingMs = (targetStopMs - elapsedMs).coerceAtLeast(16L)
                    val waitMs = minOf(tickIntervalMs, remainingMs)
                    val manualSignal = withTimeoutOrNull(waitMs) {
                        brakeChannel.receive()
                    }
                    if (manualSignal != null) {
                        brakedManually = true
                        brakeAllRemaining(System.nanoTime(), isManualBrake = true)
                        break
                    }
                }
            } else {
                // Normal mode: average 6.0 seconds stopping one column at a time (or brake all immediately)
                val tickIntervalMs = 115L
                var nextColToStop = 0
                while (nextColToStop < SlotLogic.GRID_SIZE) {
                    if (brakeChannel.tryReceive().isSuccess) {
                        brakedManually = true
                        brakeAllRemaining(System.nanoTime(), isManualBrake = true)
                        break
                    }

                    val nowNanos = System.nanoTime()
                    val elapsedMs = (nowNanos - startTimeNanos) / 1_000_000L
                    val targetMs = motion.scheduledStopDelaysMs[nextColToStop]

                    if (elapsedMs >= targetMs) {
                        lockSingleColumn(nextColToStop, nowNanos)
                        nextColToStop++
                    } else {
                        sound.playReelTick()
                        if (tickCount % 3 == 0) {
                            haptics.vibrateReelTick()
                        }
                        tickCount++

                        val remainingMs = (targetMs - elapsedMs).coerceAtLeast(16L)
                        val waitMs = minOf(tickIntervalMs, remainingMs)
                        val manualSignal = withTimeoutOrNull(waitMs) {
                            brakeChannel.receive()
                        }
                        if (manualSignal != null) {
                            brakedManually = true
                            brakeAllRemaining(System.nanoTime(), isManualBrake = true)
                            break
                        }
                    }
                }
            }

            activeBrakeChannel = null
            sound.stopSpinLoop()

            // Allow short mechanical settle spring to snap tiles neatly into place
            delay(if (brakedManually || isTurbo) 95L else 155L)

            val finalGrid = lockedGrid.toList()
            val ecoForEval = economy.state.value
            val result = slotLogic.evaluate(
                grid = finalGrid,
                bet = roundBet,
                freeSpin = freeSpin,
                currentWinStreak = ecoForEval.winStreak,
                currentDryStreak = ecoForEval.dryStreak,
                jackpotPool = ecoForEval.jackpotPool
            )

            if (result.bonusTriggered || result.tripleTigerTriggered || result.jackpotTier == JackpotTier.Grand) {
                stopAutoSpin()
            }

            val balanceBeforeCredit = economy.state.value.balance
            economy.recordRoundResult(result, roundBet, freeSpin)
            val afterEconomy = economy.state.value
            if (result.totalCredits > 0 && afterEconomy.balance > balanceBeforeCredit) {
                sound.playBalanceCredited()
            }
            val lastFreeSpin = freeSpin && afterEconomy.bonusSpinsRemaining == 0

            val (message, tone) = resolveOutcomeStatus(result, freeSpin, lastFreeSpin, afterEconomy)
            playOutcomeFeedback(result, lastFreeSpin)

            val celebration = buildCelebration(result, freeSpin, lastFreeSpin, afterEconomy)
            val showcase = if (result.tripleTigerTriggered && result.baseCredits > 0) {
                celebrationCounter++
                SpecialMultiplierShowcaseState(
                    id = celebrationCounter,
                    baseCredits = result.multiLineCredits,
                    finalCredits = result.totalCredits,
                    multiplier = result.bonusMultiplier,
                    jackpotCredits = result.jackpotCredits,
                    bonusSpinsAwarded = result.bonusSpinsAwarded
                )
            } else {
                null
            }

            _uiState.update {
                it.copy(
                    grid = finalGrid,
                    columnSpinning = listOf(false, false, false),
                    lastWin = result.totalCredits,
                    winningCellMask = result.winningCellMask,
                    winningPaylines = result.paylineResults,
                    winMultiplier = result.bonusMultiplier,
                    winShowcaseId = if (result.paylineResults.isNotEmpty()) {
                        it.winShowcaseId + 1L
                    } else {
                        it.winShowcaseId
                    },
                    statusMessage = message,
                    statusTone = tone,
                    celebration = celebration,
                    specialMultiplierShowcase = showcase
                )
            }

            if (showcase != null) {
                val dismissDeferred = CompletableDeferred<Unit>()
                activeShowcaseDismiss = dismissDeferred
                withTimeoutOrNull(3900L) {
                    dismissDeferred.await()
                }
                activeShowcaseDismiss = null
                _uiState.update { it.copy(specialMultiplierShowcase = null) }
            } else if (celebration != null) {
                val holdMs = when {
                    result.jackpotTier != JackpotTier.None || result.bonusTriggered -> 1450L
                    _uiState.value.turbo -> 750L
                    else -> 1150L
                }
                delay(holdMs)
            }

            // Conta a rodada concluída e dispara anúncio a cada 5 rodadas.
            spinsSinceAd++
            if (spinsSinceAd >= 5) {
                spinsSinceAd = 0
                _shouldShowAd.value = true
            }

            val exitNow = _uiState.value.exitRequested
            _uiState.update {
                it.copy(
                    spinning = false,
                    shouldExitNow = exitNow
                )
            }
        } finally {
            sound.stopSpinLoop()
            activeBrakeChannel = null
            activeShowcaseDismiss = null
            brakeChannel.close()
        }
    }

    private fun resolveOutcomeStatus(
        result: SpinResult,
        freeSpin: Boolean,
        lastFreeSpin: Boolean,
        afterEconomy: EconomySnapshot
    ): Pair<StatusMessage, StatusTone> {
        val message = when {
            result.tripleTigerTriggered -> StatusMessage.TripleTigerBonus(
                totalCredits = result.totalCredits,
                jackpotCredits = result.jackpotCredits
            )
            result.jackpotTier == JackpotTier.Grand -> StatusMessage.GrandJackpotWin(
                totalCredits = result.totalCredits,
                jackpotCredits = result.jackpotCredits
            )
            result.jackpotTier == JackpotTier.Mini -> StatusMessage.MiniJackpotWin(
                totalCredits = result.totalCredits,
                jackpotCredits = result.jackpotCredits
            )
            result.fullGridTriggered -> StatusMessage.FullGridWin(result.totalCredits)
            lastFreeSpin -> StatusMessage.BonusCompleted(afterEconomy.bonusCredits)
            freeSpin -> StatusMessage.BonusSpinWin(result.totalCredits, afterEconomy.bonusSpinsRemaining)
            result.bonusTriggered -> StatusMessage.BonusTriggered(result.bonusSpinsAwarded)
            result.totalCredits >= 30 -> StatusMessage.BigWin(result.totalCredits)
            result.totalCredits > 0 -> StatusMessage.Win(result.totalCredits)
            afterEconomy.balance == 0 && afterEconomy.bonusSpinsRemaining == 0 -> StatusMessage.ZeroBalanceHint
            else -> StatusMessage.NoWin
        }
        val tone = when {
            result.tripleTigerTriggered ||
                result.jackpotTier != JackpotTier.None ||
                result.fullGridTriggered ||
                result.bonusTriggered ||
                lastFreeSpin ||
                (result.totalCredits == 0 && afterEconomy.balance == 0 && afterEconomy.bonusSpinsRemaining == 0) -> StatusTone.Amber
            result.totalCredits > 0 -> StatusTone.Mint
            else -> StatusTone.Paper
        }
        return message to tone
    }

    private fun playOutcomeFeedback(result: SpinResult, lastFreeSpin: Boolean) {
        val winningLines = result.paylineResults.size
        when {
            result.tripleTigerTriggered || result.jackpotTier == JackpotTier.Grand -> sound.playBonus()
            result.jackpotTier == JackpotTier.Mini || result.fullGridTriggered -> sound.playMultiLineWin()
            winningLines > 1 -> sound.playMultiLineWin()
            winningLines == 1 -> sound.playSingleLineWin()
            result.bonusTriggered || lastFreeSpin -> sound.playBonus()
        }

        when {
            result.tripleTigerTriggered ||
                result.jackpotTier == JackpotTier.Grand ||
                result.bonusTriggered ||
                lastFreeSpin -> haptics.vibrateBonus()
            result.jackpotTier == JackpotTier.Mini ||
                result.fullGridTriggered ||
                winningLines > 1 ||
                result.totalCredits >= 30 -> haptics.vibrateBigWin()
            winningLines == 1 || result.totalCredits > 0 -> haptics.vibrateSmallWin()
        }
    }

    private fun buildCelebration(
        result: SpinResult,
        freeSpin: Boolean,
        lastFreeSpin: Boolean,
        afterEconomy: EconomySnapshot
    ): CelebrationState? {
        if (result.totalCredits == 0 && !result.bonusTriggered && !lastFreeSpin) {
            return null
        }
        val credits = if (lastFreeSpin && !result.tripleTigerTriggered && result.jackpotTier == JackpotTier.None) {
            afterEconomy.bonusCredits
        } else {
            result.totalCredits
        }
        val kind = when {
            result.tripleTigerTriggered -> CelebrationKind.TripleTigerBonus
            result.jackpotTier == JackpotTier.Grand -> CelebrationKind.GrandJackpot
            result.jackpotTier == JackpotTier.Mini -> CelebrationKind.MiniJackpot
            result.fullGridTriggered -> CelebrationKind.FullGrid
            result.bonusTriggered -> CelebrationKind.BonusUnlocked
            lastFreeSpin -> CelebrationKind.BonusCompleted
            result.totalCredits >= 30 -> CelebrationKind.BigWin
            else -> CelebrationKind.Win
        }
        celebrationCounter++
        return CelebrationState(
            id = celebrationCounter,
            kind = kind,
            credits = credits,
            baseCredits = result.multiLineCredits.coerceAtLeast(result.baseCredits),
            multiplier = result.bonusMultiplier,
            comboMultiplier = result.comboMultiplier,
            multiLineBonusPercent = result.multiLineBonusPercent,
            jackpotCredits = result.jackpotCredits,
            bonusSpinsAwarded = result.bonusSpinsAwarded,
            winningLinesCount = result.paylineResults.size,
            isFreeSpin = freeSpin
        )
    }

    fun changeBet(direction: Int) {
        val current = _uiState.value
        if (current.spinning || current.isBonusActive) return

        if (economy.tryChangeBet(direction)) {
            sound.playClick()
            haptics.vibrateClick()
        } else {
            sound.playError()
            haptics.vibrateError()
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.InsufficientBet,
                    statusTone = StatusTone.Paper
                )
            }
        }
    }

    fun setMaxBet() {
        val current = _uiState.value
        if (current.spinning || current.isBonusActive) return

        if (economy.trySetMaxBet()) {
            sound.playClick()
            haptics.vibrateClick()
        } else {
            sound.playError()
            haptics.vibrateError()
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.InsufficientSpin,
                    statusTone = StatusTone.Paper
                )
            }
        }
    }

    fun openCustomBetDialog() {
        val current = _uiState.value
        if (current.spinning || current.isBonusActive) return
        if (current.economy.balance < EconomySnapshot.MIN_BET) {
            sound.playError()
            haptics.vibrateError()
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.InsufficientSpin,
                    statusTone = StatusTone.Paper
                )
            }
            return
        }
        openOverlay(GameOverlay.CustomBet)
    }

    fun applyCustomBet(amount: Int): Boolean {
        val current = _uiState.value
        if (current.spinning || current.isBonusActive) return false

        return if (economy.trySetCustomBet(amount)) {
            sound.playClick()
            haptics.vibrateClick()
            _uiState.update { it.copy(activeOverlay = null) }
            true
        } else {
            sound.playError()
            haptics.vibrateError()
            false
        }
    }

    fun toggleTurbo() {
        sound.playClick()
        haptics.vibrateClick()
        _uiState.update { it.copy(turbo = !it.turbo) }
    }

    fun cycleAutoSpin() {
        if (_uiState.value.isBonusActive) return

        val nextAuto = when (_uiState.value.autoRemaining) {
            0 -> 10
            10 -> 25
            25 -> 50
            else -> 0
        }
        sound.playClick()
        haptics.vibrateClick()
        _uiState.update { it.copy(autoRemaining = nextAuto) }

        if (nextAuto > 0) {
            ensureAutoSpinLoop()
        } else {
            autoJob?.cancel()
            autoJob = null
        }
    }

    private fun ensureAutoSpinLoop() {
        if (autoJob?.isActive == true) return
        autoJob = viewModelScope.launch {
            while (_uiState.value.autoRemaining > 0 && !_uiState.value.exitRequested) {
                val state = _uiState.value
                if (!state.spinning && state.activeOverlay == null) {
                    if (state.isBonusActive) {
                        stopAutoSpin()
                        break
                    }
                    onSpinClicked()
                    spinJob?.join()
                    _uiState.update {
                        it.copy(autoRemaining = (it.autoRemaining - 1).coerceAtLeast(0))
                    }
                }
                delay(80L)
            }
            autoJob = null
        }
    }

    private fun stopAutoSpin() {
        autoJob?.cancel()
        autoJob = null
        _uiState.update { it.copy(autoRemaining = 0) }
    }

    fun toggleMute() {
        val nextMuted = !economy.state.value.muted
        economy.setMuted(nextMuted)
        sound.muted = nextMuted
        haptics.vibrateClick()
        if (!nextMuted) {
            sound.playClick()
        }
    }

    fun toggleVibration() {
        val nextEnabled = !economy.state.value.vibrationEnabled
        economy.setVibrationEnabled(nextEnabled)
        haptics.enabled = nextEnabled
        sound.playClick()
        if (nextEnabled) {
            haptics.vibrateClick()
        }
    }

    fun onTigerImageClicked() {
        val current = _uiState.value
        if (!current.canClaimZeroBalanceTigerSpins || current.activeOverlay != null) return

        if (economy.tryClaimZeroBalanceFreeSpins()) {
            sound.playBonus()
            haptics.vibrateBonus()
            celebrationCounter++
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.ZeroBalanceTigerSpinsClaimed(SlotLogic.FREE_SPIN_COUNT),
                    statusTone = StatusTone.Amber,
                    celebration = CelebrationState(
                        id = celebrationCounter,
                        kind = CelebrationKind.BonusUnlocked,
                        credits = 0,
                        bonusSpinsAwarded = SlotLogic.FREE_SPIN_COUNT,
                        winningLinesCount = 0,
                        isFreeSpin = false
                    )
                )
            }
        }
    }

    fun onRefillClicked() {
        if (economy.tryClaimFreeCredits()) {
            sound.playBonus()
            haptics.vibrateSmallWin()
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.RefillClaimed,
                    statusTone = StatusTone.Mint
                )
            }
        } else {
            sound.playError()
            haptics.vibrateError()
            _uiState.update {
                it.copy(
                    statusMessage = StatusMessage.RefillAlreadyUsed,
                    statusTone = StatusTone.Paper
                )
            }
        }
    }

    fun watchRewardedAdForCredits(activity: Activity) {
        val current = _uiState.value
        if (current.spinning || current.isBonusActive || current.activeOverlay != null) return

        val app = getApplication() as? TigreDaSorteApp ?: return
        app.showRewardedAd(
            activity = activity,
            onUserEarnedReward = { amount ->
                if (economy.addCredits(amount)) {
                    sound.playBonus()
                    haptics.vibrateBonus()
                    _uiState.update {
                        it.copy(
                            statusMessage = StatusMessage.RewardedAdCredits(amount),
                            statusTone = StatusTone.Mint
                        )
                    }
                }
            },
            onComplete = {}
        )
    }

    fun openOverlay(overlay: GameOverlay) {
        sound.playClick()
        haptics.vibrateClick()
        _uiState.update { it.copy(activeOverlay = overlay) }
    }

    fun closeOverlay() {
        if (_uiState.value.activeOverlay != null) {
            sound.playClick()
            haptics.vibrateClick()
            _uiState.update { it.copy(activeOverlay = null) }
        }
    }

    fun requestExit() {
        stopAutoSpin()
        activeShowcaseDismiss?.complete(Unit)
        haptics.vibrateClick()
        val currentlySpinning = _uiState.value.spinning
        _uiState.update {
            it.copy(
                exitRequested = true,
                shouldExitNow = !currentlySpinning
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeBrakeChannel?.close()
        activeShowcaseDismiss?.complete(Unit)
        sound.release()
    }
}
