package com.example.economy

import android.content.Context
import android.content.SharedPreferences
import com.example.core.JackpotTier
import com.example.core.SlotLogic
import com.example.core.SpinResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class EconomySnapshot(
    val balance: Int = INITIAL_BALANCE,
    val selectedBet: Int = MIN_BET,
    val muted: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val bonusSpinsRemaining: Int = 0,
    val bonusBet: Int = MIN_BET,
    val bonusCredits: Int = 0,
    val jackpotPool: Int = INITIAL_JACKPOT_POOL,
    val winStreak: Int = 0,
    val dryStreak: Int = 0,
    val canClaimFreeCredits: Boolean = true
) {
    val activeComboMultiplier: Float
        get() = SlotLogic.comboMultiplierForStreak(winStreak)

    companion object {
        const val INITIAL_BALANCE = 0
        const val MIN_BET = 1
        const val INITIAL_JACKPOT_POOL = 250
    }
}

class EconomyManager(
    context: Context,
    private val dateProvider: () -> String = {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var balance: Int = EconomySnapshot.INITIAL_BALANCE
    private var selectedBet: Int = EconomySnapshot.MIN_BET
    private var muted: Boolean = false
    private var vibrationEnabled: Boolean = true
    private var bonusSpinsRemaining: Int = 0
    private var bonusBet: Int = EconomySnapshot.MIN_BET
    private var bonusCredits: Int = 0
    private var jackpotPool: Int = EconomySnapshot.INITIAL_JACKPOT_POOL
    private var winStreak: Int = 0
    private var dryStreak: Int = 0

    private val _state = MutableStateFlow(EconomySnapshot())
    val state: StateFlow<EconomySnapshot> = _state.asStateFlow()

    init {
        initialize()
    }

    fun initialize() {
        balance = if (!prefs.contains(BALANCE_KEY)) {
            EconomySnapshot.INITIAL_BALANCE
        } else {
            prefs.getInt(BALANCE_KEY, EconomySnapshot.INITIAL_BALANCE).coerceAtLeast(0)
        }

        selectedBet = prefs.getInt(BET_KEY, EconomySnapshot.MIN_BET)
            .coerceAtLeast(EconomySnapshot.MIN_BET)

        muted = prefs.getInt(MUTED_KEY, 0) == 1
        vibrationEnabled = prefs.getInt(VIBRATION_KEY, 1) == 1
        bonusSpinsRemaining = prefs.getInt(BONUS_SPINS_KEY, 0)
            .coerceIn(0, SlotLogic.FREE_SPIN_COUNT)
        bonusBet = prefs.getInt(BONUS_BET_KEY, EconomySnapshot.MIN_BET)
            .coerceAtLeast(EconomySnapshot.MIN_BET)
        bonusCredits = prefs.getInt(BONUS_CREDITS_KEY, 0).coerceAtLeast(0)
        jackpotPool = prefs.getInt(JACKPOT_POOL_KEY, EconomySnapshot.INITIAL_JACKPOT_POOL)
            .coerceAtLeast(EconomySnapshot.INITIAL_JACKPOT_POOL)
        winStreak = prefs.getInt(WIN_STREAK_KEY, 0).coerceAtLeast(0)
        dryStreak = prefs.getInt(DRY_STREAK_KEY, 0).coerceAtLeast(0)

        adjustBetToBalanceInternal()
        persistAll()
        emitState()
    }

    fun trySpendBet(): Boolean {
        adjustBetToBalanceInternal()
        if (selectedBet < EconomySnapshot.MIN_BET || balance < selectedBet) {
            emitState()
            return false
        }

        val spent = selectedBet
        balance -= spent
        jackpotPool += jackpotContributionForBet(spent)
        adjustBetToBalanceInternal()
        prefs.edit()
            .putInt(BALANCE_KEY, balance)
            .putInt(BET_KEY, selectedBet)
            .putInt(JACKPOT_POOL_KEY, jackpotPool)
            .apply()
        emitState()
        return true
    }

    fun recordRoundResult(result: SpinResult, bet: Int, freeSpin: Boolean) {
        if (freeSpin) {
            if (bonusSpinsRemaining == 0) return
            bonusSpinsRemaining--
            bonusCredits += result.totalCredits
        } else if (result.bonusSpinsAwarded > 0) {
            bonusSpinsRemaining = result.bonusSpinsAwarded
            bonusBet = bet.coerceAtLeast(EconomySnapshot.MIN_BET)
            bonusCredits = 0
        }

        when (result.jackpotTier) {
            JackpotTier.Grand -> jackpotPool = EconomySnapshot.INITIAL_JACKPOT_POOL
            JackpotTier.Mini -> {
                jackpotPool = (jackpotPool - result.jackpotCredits)
                    .coerceAtLeast(EconomySnapshot.INITIAL_JACKPOT_POOL)
            }
            JackpotTier.None -> Unit
        }

        winStreak = result.comboStep
        dryStreak = when {
            result.paylineResults.isNotEmpty() || result.bonusTriggered -> 0
            !freeSpin -> dryStreak + 1
            else -> dryStreak
        }

        balance += result.totalCredits
        adjustBetToBalanceInternal()
        persistAll()
        emitState()
    }

    fun tryChangeBet(direction: Int): Boolean {
        if (direction == 0) return true
        adjustBetToBalanceInternal()
        if (balance < EconomySnapshot.MIN_BET) {
            emitState()
            return false
        }

        val candidate = computeSteppedBet(
            current = selectedBet,
            direction = direction,
            maxBalance = balance
        )
        if (candidate == selectedBet) {
            if (direction > 0 && selectedBet >= balance) {
                emitState()
                return false
            }
            return true
        }

        selectedBet = candidate
        prefs.edit().putInt(BET_KEY, selectedBet).apply()
        emitState()
        return true
    }

    fun trySetCustomBet(amount: Int): Boolean {
        if (amount < EconomySnapshot.MIN_BET || amount > balance) {
            emitState()
            return false
        }

        selectedBet = amount
        prefs.edit().putInt(BET_KEY, selectedBet).apply()
        emitState()
        return true
    }

    fun trySetMaxBet(): Boolean {
        if (balance < EconomySnapshot.MIN_BET) {
            emitState()
            return false
        }
        selectedBet = balance
        prefs.edit().putInt(BET_KEY, selectedBet).apply()
        emitState()
        return true
    }

    fun adjustBetToBalance() {
        adjustBetToBalanceInternal()
        prefs.edit().putInt(BET_KEY, selectedBet).apply()
        emitState()
    }

    fun canClaimFreeCredits(): Boolean {
        if (balance == 0) return true
        val today = dateProvider()
        val last = prefs.getString(DAILY_BONUS_KEY, "") ?: ""
        return today != last
    }

    fun tryClaimFreeCredits(): Boolean {
        if (!canClaimFreeCredits()) return false

        balance += REFILL_AMOUNT
        adjustBetToBalanceInternal()
        prefs.edit()
            .putInt(BALANCE_KEY, balance)
            .putInt(BET_KEY, selectedBet)
            .putString(DAILY_BONUS_KEY, dateProvider())
            .apply()
        emitState()
        return true
    }

    /**
     * Adiciona créditos ao saldo (ex: recompensa de anúncio assistido),
     * persiste e notifica a UI. Aceita apenas valores positivos.
     */
    fun addCredits(amount: Int): Boolean {
        if (amount <= 0) {
            emitState()
            return false
        }

        balance += amount
        prefs.edit().putInt(BALANCE_KEY, balance).apply()
        adjustBetToBalanceInternal()
        emitState()
        return true
    }

    fun tryClaimZeroBalanceFreeSpins(): Boolean {
        if (balance > 0 || bonusSpinsRemaining > 0) return false

        bonusSpinsRemaining = SlotLogic.FREE_SPIN_COUNT
        bonusBet = EconomySnapshot.MIN_BET
        bonusCredits = 0
        persistAll()
        emitState()
        return true
    }

    fun setMuted(muted: Boolean) {
        this.muted = muted
        prefs.edit().putInt(MUTED_KEY, if (muted) 1 else 0).apply()
        emitState()
    }

    fun setVibrationEnabled(enabled: Boolean) {
        this.vibrationEnabled = enabled
        prefs.edit().putInt(VIBRATION_KEY, if (enabled) 1 else 0).apply()
        emitState()
    }

    private fun adjustBetToBalanceInternal() {
        if (balance <= 0) {
            selectedBet = EconomySnapshot.MIN_BET
            return
        }
        selectedBet = selectedBet.coerceIn(EconomySnapshot.MIN_BET, balance)
    }

    private fun persistAll() {
        prefs.edit()
            .putInt(BALANCE_KEY, balance)
            .putInt(BET_KEY, selectedBet)
            .putInt(MUTED_KEY, if (muted) 1 else 0)
            .putInt(VIBRATION_KEY, if (vibrationEnabled) 1 else 0)
            .putInt(BONUS_SPINS_KEY, bonusSpinsRemaining)
            .putInt(BONUS_BET_KEY, bonusBet)
            .putInt(BONUS_CREDITS_KEY, bonusCredits)
            .putInt(JACKPOT_POOL_KEY, jackpotPool)
            .putInt(WIN_STREAK_KEY, winStreak)
            .putInt(DRY_STREAK_KEY, dryStreak)
            .apply()
    }

    private fun emitState() {
        _state.value = EconomySnapshot(
            balance = balance,
            selectedBet = selectedBet,
            muted = muted,
            vibrationEnabled = vibrationEnabled,
            bonusSpinsRemaining = bonusSpinsRemaining,
            bonusBet = bonusBet,
            bonusCredits = bonusCredits,
            jackpotPool = jackpotPool,
            winStreak = winStreak,
            dryStreak = dryStreak,
            canClaimFreeCredits = canClaimFreeCredits()
        )
    }

    companion object {
        private const val PREFS_NAME = "TigreDaSortePrefs"
        private const val BALANCE_KEY = "TigreDaSorte.Balance"
        private const val BET_KEY = "TigreDaSorte.Bet"
        private const val MUTED_KEY = "TigreDaSorte.Muted"
        private const val VIBRATION_KEY = "TigreDaSorte.Vibration"
        private const val DAILY_BONUS_KEY = "TigreDaSorte.LastDailyBonus"
        private const val BONUS_SPINS_KEY = "TigreDaSorte.BonusSpins"
        private const val BONUS_BET_KEY = "TigreDaSorte.BonusBet"
        private const val BONUS_CREDITS_KEY = "TigreDaSorte.BonusCredits"
        private const val JACKPOT_POOL_KEY = "TigreDaSorte.JackpotPool"
        private const val WIN_STREAK_KEY = "TigreDaSorte.WinStreak"
        private const val DRY_STREAK_KEY = "TigreDaSorte.DryStreak"
        private const val REFILL_AMOUNT = 50
        private const val JACKPOT_CONTRIBUTION_RATE = 0.05

        fun jackpotContributionForBet(bet: Int): Int {
            if (bet <= 0) return 0
            return (bet * JACKPOT_CONTRIBUTION_RATE).roundToInt().coerceAtLeast(1)
        }

        fun computeSteppedBet(current: Int, direction: Int, maxBalance: Int): Int {
            val safeMax = maxBalance.coerceAtLeast(EconomySnapshot.MIN_BET)
            val safeCurrent = current.coerceIn(EconomySnapshot.MIN_BET, safeMax)
            if (direction > 0) {
                val step = when {
                    safeCurrent < 10 -> 1
                    safeCurrent < 50 -> 5
                    safeCurrent < 200 -> 10
                    safeCurrent < 1000 -> 50
                    else -> 100
                }
                val next = if (step == 1) {
                    safeCurrent + 1
                } else {
                    ((safeCurrent / step) + 1) * step
                }
                return next.coerceAtMost(safeMax)
            } else if (direction < 0) {
                val step = when {
                    safeCurrent <= 10 -> 1
                    safeCurrent <= 50 -> 5
                    safeCurrent <= 200 -> 10
                    safeCurrent <= 1000 -> 50
                    else -> 100
                }
                val next = if (step == 1) {
                    safeCurrent - 1
                } else {
                    val remainder = safeCurrent % step
                    if (remainder == 0) safeCurrent - step else safeCurrent - remainder
                }
                return next.coerceAtLeast(EconomySnapshot.MIN_BET)
            }
            return safeCurrent
        }
    }
}
