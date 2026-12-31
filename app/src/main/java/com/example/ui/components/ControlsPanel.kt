package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.core.SlotLogic
import com.example.core.SymbolType
import com.example.economy.EconomySnapshot
import com.example.ui.CelebrationKind
import com.example.ui.CelebrationState
import com.example.ui.GameUiState
import com.example.ui.theme.LocalTigreColors
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Primary action deck placed directly below the reels so Balance, Free Bet Stepper/Editor,
 * Max shortcut, and the primary Spin / Instant Brake button are always visible on screen.
 */
@Composable
fun SpinActionDeck(
    state: GameUiState,
    onSpin: () -> Unit,
    onBetChange: (Int) -> Unit,
    onOpenCustomBet: () -> Unit,
    onSetMaxBet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val betControlsEnabled = !state.spinning && !state.isBonusActive && state.economy.balance >= EconomySnapshot.MIN_BET
    val canDecreaseBet = betControlsEnabled && state.economy.selectedBet > EconomySnapshot.MIN_BET
    val canIncreaseBet = betControlsEnabled && state.economy.selectedBet < state.economy.balance

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactBalanceTile(
                    balance = state.economy.balance,
                    modifier = Modifier
                        .weight(0.92f)
                        .testTag("stat_balance")
                )

                CompactBetStepper(
                    bet = state.activeRoundBet,
                    isBonus = state.isBonusActive,
                    canEdit = betControlsEnabled,
                    canDecrease = canDecreaseBet,
                    canIncrease = canIncreaseBet,
                    onDecrease = { onBetChange(-1) },
                    onIncrease = { onBetChange(1) },
                    onEditBet = onOpenCustomBet,
                    modifier = Modifier.weight(1.32f)
                )
            }

            val isStopMode = state.canStopReel
            val primaryEnabled = state.canSpin || isStopMode
            val showMaxShortcut = !isStopMode && !state.spinning && !state.isBonusActive
            val maxAlreadySelected = state.economy.selectedBet == state.economy.balance && state.economy.balance > 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSpin,
                    enabled = primaryEnabled,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isStopMode) colors.stopContainer else colors.amber,
                        contentColor = if (isStopMode) colors.stopContent else colors.amberInk,
                        disabledContainerColor = colors.disabledSurface,
                        disabledContentColor = colors.mutedInk
                    ),
                    border = if (isStopMode) {
                        BorderStroke(1.5.dp, colors.stopBorder)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("spin_button")
                ) {
                    Icon(
                        imageVector = if (isStopMode) Icons.Filled.StopCircle else Icons.Filled.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isStopMode -> stringResource(R.string.btn_stop_all)
                            state.spinning -> stringResource(R.string.btn_spinning)
                            state.isBonusActive -> stringResource(R.string.btn_spin_free)
                            else -> stringResource(R.string.btn_spin)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        maxLines = 1
                    )
                }

                if (showMaxShortcut) {
                    Button(
                        onClick = onSetMaxBet,
                        enabled = betControlsEnabled && !maxAlreadySelected,
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.raised,
                            contentColor = colors.amber,
                            disabledContainerColor = colors.disabledSurface,
                            disabledContentColor = colors.mutedInk
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (betControlsEnabled && !maxAlreadySelected) {
                                colors.amber.copy(alpha = 0.65f)
                            } else {
                                colors.border
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("bet_max_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_bet_max),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Results and secondary controls placed AFTER the Spin button:
 * round status result, last win stat, Rodada da Sorte / win celebration banner,
 * Turbo / Auto / Sound toggles, and daily free credits refill.
 */
@Composable
fun ResultsAndExtrasPanel(
    state: GameUiState,
    statusText: String,
    onToggleTurbo: () -> Unit,
    onCycleAuto: () -> Unit,
    onToggleMute: () -> Unit,
    onRefill: () -> Unit,
    onTigerClick: () -> Unit,
    onWatchRewardedAd: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusStrip(
                    text = statusText,
                    tone = state.statusTone,
                    modifier = Modifier.weight(1.45f)
                )

                LastWinBadge(
                    lastWin = state.lastWin,
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("stat_last_win")
                )
            }

            BonusBannerCard(
                bonusSpinsRemaining = state.economy.bonusSpinsRemaining,
                canClaimTigerSpins = state.canClaimZeroBalanceTigerSpins,
                onTigerClick = onTigerClick,
                celebration = state.celebration
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeToggleButton(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(
                        if (state.turbo) R.string.btn_turbo_on else R.string.btn_turbo_off
                    ),
                    accentColor = if (state.turbo) colors.mint else colors.paper,
                    enabled = true,
                    onClick = onToggleTurbo,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("turbo_button")
                )
                ModeToggleButton(
                    icon = Icons.Filled.Autorenew,
                    label = if (state.autoRemaining > 0) {
                        stringResource(R.string.btn_auto_on, state.autoRemaining)
                    } else {
                        stringResource(R.string.btn_auto_off)
                    },
                    accentColor = if (state.autoRemaining > 0) colors.mint else colors.paper,
                    enabled = !state.isBonusActive,
                    onClick = onCycleAuto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auto_button")
                )
                ModeToggleButton(
                    icon = if (state.economy.muted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    label = stringResource(
                        if (state.economy.muted) R.string.btn_sound_off else R.string.btn_sound_on
                    ),
                    accentColor = if (state.economy.muted) colors.mutedInk else colors.paper,
                    enabled = true,
                    onClick = onToggleMute,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mute_button")
                )
            }

            Button(
                onClick = onRefill,
                enabled = state.economy.canClaimFreeCredits,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.raised,
                    contentColor = colors.paper,
                    disabledContainerColor = colors.disabledSurface,
                    disabledContentColor = colors.mutedInk
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.economy.canClaimFreeCredits) colors.border else Color.Transparent
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("refill_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (state.economy.canClaimFreeCredits) {
                            R.string.btn_refill_available
                        } else {
                            R.string.btn_refill_claimed
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

                            onWatchRewardedAd?.let { onWatchRewardedAd ->
                    Button(
                        onClick = onWatchRewardedAd,
                        enabled = !state.spinning && !state.isBonusActive,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.raised,
                            contentColor = colors.paper,
                            disabledContainerColor = colors.disabledSurface,
                            disabledContentColor = colors.mutedInk
                        ),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("watch_ad_credits_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_watch_ad_credits),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
SpinResultCard(
                state = state,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun CompactBalanceTile(
    balance: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.raised
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.stat_balance),
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedInk,
                maxLines = 1
            )
            Text(
                text = ptBrFormatter.format(balance),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                color = colors.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LastWinBadge(
    lastWin: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.raised
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = stringResource(R.string.stat_last_win),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = colors.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (lastWin > 0) "+${ptBrFormatter.format(lastWin)}" else "0",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = colors.mint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactBetStepper(
    bet: Int,
    isBonus: Boolean,
    canEdit: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onEditBet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.ink,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDecrease,
                enabled = canDecrease,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.raised,
                    contentColor = colors.paper,
                    disabledContainerColor = colors.disabledSurface,
                    disabledContentColor = colors.mutedInk
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("bet_minus_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.cd_decrease_bet),
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        enabled = canEdit,
                        onClickLabel = stringResource(R.string.cd_edit_bet),
                        onClick = onEditBet
                    )
                    .padding(horizontal = 4.dp)
                    .testTag("bet_value_text"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isBonus) stringResource(R.string.bet_label_bonus) else stringResource(R.string.bet_label_default),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = if (isBonus) colors.amber else colors.mutedInk,
                        maxLines = 1
                    )
                    if (canEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_bet),
                            tint = colors.amber.copy(alpha = 0.85f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = ptBrFormatter.format(bet),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = colors.paper,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onIncrease,
                enabled = canIncrease,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.raised,
                    contentColor = colors.paper,
                    disabledContainerColor = colors.disabledSurface,
                    disabledContentColor = colors.mutedInk
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("bet_plus_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_increase_bet),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BonusBannerCard(
    bonusSpinsRemaining: Int,
    canClaimTigerSpins: Boolean,
    onTigerClick: () -> Unit,
    celebration: CelebrationState?
) {
    val colors = LocalTigreColors.current
    val bannerShape = RoundedCornerShape(14.dp)

    val pulse = if (canClaimTigerSpins) {
        val transition = rememberInfiniteTransition(label = "tiger_zero_balance_pulse")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tiger_pulse_phase"
        )
        anim
    } else {
        0f
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(bannerShape)
            .then(
                if (canClaimTigerSpins) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.cd_tap_tiger_free_spins),
                        onClick = onTigerClick
                    )
                } else {
                    Modifier
                }
            )
            .testTag("tiger_free_spins_banner"),
        shape = bannerShape,
        color = colors.ink,
        border = if (canClaimTigerSpins) {
            BorderStroke(2.dp, lerp(colors.amber, colors.winFlashCore, pulse))
        } else {
            null
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_tiger_banner),
                contentDescription = stringResource(
                    if (canClaimTigerSpins) R.string.cd_tap_tiger_free_spins else R.string.cd_tiger_banner
                ),
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(if (canClaimTigerSpins) 1f + 0.03f * pulse else 1f)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to colors.ink.copy(alpha = 0.88f),
                            0.56f to colors.ink.copy(alpha = 0.62f),
                            1.0f to Color.Transparent
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.66f)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(
                        when {
                            canClaimTigerSpins -> R.string.banner_title_zero_balance
                            bonusSpinsRemaining > 0 -> R.string.banner_title_active
                            else -> R.string.banner_title_default
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.amber,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (canClaimTigerSpins) {
                        stringResource(R.string.banner_headline_tap_tiger)
                    } else {
                        freeSpinsLabel(
                            if (bonusSpinsRemaining > 0) bonusSpinsRemaining else SlotLogic.FREE_SPIN_COUNT
                        )
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                    color = colors.paper,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        when {
                            canClaimTigerSpins -> R.string.banner_detail_tap_tiger
                            bonusSpinsRemaining > 0 -> R.string.banner_detail_active
                            else -> R.string.banner_detail_default
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.paper.copy(alpha = 0.92f),
                    maxLines = 2
                )
            }

            if (canClaimTigerSpins) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = lerp(colors.amber, colors.winFlashCore, pulse * 0.6f)
                ) {
                    Text(
                        text = stringResource(R.string.badge_tap_tiger),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.amberInk,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = celebration != null,
                enter = fadeIn(animationSpec = tween(140)),
                exit = fadeOut(animationSpec = tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                if (celebration != null) {
                    CelebrationOverlay(celebration = celebration)
                }
            }
        }
    }
}

@Composable
private fun CelebrationOverlay(
    celebration: CelebrationState
) {
    val colors = LocalTigreColors.current
    val progress = remember(celebration.id) { Animatable(0f) }

    LaunchedEffect(celebration.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = LinearEasing)
        )
    }

    val p = progress.value
    val ease = 1f - (1f - p).pow(3)
    val poseScale = 0.90f + 0.10f * ease + 0.05f * sin(p * PI).toFloat()
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    val heading = when (celebration.kind) {
        CelebrationKind.TripleTigerBonus -> stringResource(R.string.celebration_triple_tiger)
        CelebrationKind.GrandJackpot -> stringResource(R.string.celebration_grand_jackpot)
        CelebrationKind.MiniJackpot -> stringResource(R.string.celebration_mini_jackpot)
        CelebrationKind.FullGrid -> stringResource(R.string.celebration_full_grid)
        CelebrationKind.BonusUnlocked -> stringResource(R.string.celebration_bonus_unlocked)
        CelebrationKind.BonusCompleted -> stringResource(R.string.celebration_bonus_completed)
        CelebrationKind.BigWin -> stringResource(R.string.celebration_big_win)
        CelebrationKind.Win -> stringResource(R.string.celebration_win)
    }

    val valueText = if (celebration.kind == CelebrationKind.BonusUnlocked && celebration.credits == 0) {
        freeSpinsLabel(celebration.bonusSpinsAwarded)
    } else if (celebration.kind == CelebrationKind.TripleTigerBonus && celebration.baseCredits > 0) {
        val animatedVal = (celebration.baseCredits +
            (celebration.credits - celebration.baseCredits) * ease).roundToInt()
        "+" + ptBrFormatter.format(animatedVal)
    } else {
        "+" + ptBrFormatter.format((celebration.credits * ease).roundToInt())
    }

    val detailText = when (celebration.kind) {
        CelebrationKind.TripleTigerBonus -> {
            if (celebration.jackpotCredits > 0) {
                stringResource(
                    R.string.celebration_detail_triple_tiger_jackpot,
                    ptBrFormatter.format(celebration.jackpotCredits)
                )
            } else if (celebration.bonusSpinsAwarded > 0) {
                stringResource(
                    R.string.celebration_detail_triple_tiger_with_spins,
                    freeSpinsLabel(celebration.bonusSpinsAwarded)
                )
            } else {
                stringResource(R.string.celebration_detail_triple_tiger_only)
            }
        }
        CelebrationKind.GrandJackpot -> stringResource(
            R.string.celebration_detail_grand_jackpot,
            ptBrFormatter.format(celebration.jackpotCredits)
        )
        CelebrationKind.MiniJackpot -> stringResource(
            R.string.celebration_detail_mini_jackpot,
            ptBrFormatter.format(celebration.jackpotCredits)
        )
        CelebrationKind.FullGrid -> stringResource(R.string.celebration_detail_full_grid)
        CelebrationKind.BonusUnlocked -> {
            if (celebration.credits > 0) {
                stringResource(
                    R.string.celebration_detail_bonus_next,
                    freeSpinsLabel(celebration.bonusSpinsAwarded)
                )
            } else {
                stringResource(R.string.celebration_detail_bonus_double)
            }
        }
        CelebrationKind.BonusCompleted -> stringResource(R.string.celebration_detail_bonus_earned)
        CelebrationKind.BigWin, CelebrationKind.Win -> {
            val parts = mutableListOf<String>()
            val linesText = if (celebration.winningLinesCount == 1) {
                stringResource(R.string.celebration_line_singular)
            } else {
                stringResource(R.string.celebration_line_plural, celebration.winningLinesCount)
            }
            parts += linesText
            if (celebration.multiLineBonusPercent > 0) {
                parts += "+${celebration.multiLineBonusPercent}%"
            }
            if (celebration.comboMultiplier > 1.01f) {
                parts += "Combo ${SlotLogic.comboLabelForMultiplier(celebration.comboMultiplier)}"
            }
            if (celebration.isFreeSpin) {
                parts += "bônus ×2"
            }
            parts.joinToString(" · ")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.celebrationBg)
            .testTag("celebration_banner")
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(5.dp)
                .fillMaxHeight()
                .background(colors.amber)
        )

        Image(
            painter = painterResource(id = R.drawable.img_tiger_victory),
            contentDescription = stringResource(R.string.cd_tiger_victory),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxHeight()
                .padding(end = 6.dp, top = 4.dp)
                .offset(
                    x = (22f * (1f - ease)).dp,
                    y = (10f * (1f - ease)).dp
                )
                .scale(poseScale)
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.62f)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                color = colors.amber,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 31.sp),
                color = colors.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detailText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.paper.copy(alpha = 0.92f),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ModeToggleButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.raised,
            contentColor = accentColor,
            disabledContainerColor = colors.disabledSurface,
            disabledContentColor = colors.mutedInk
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) accentColor else colors.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun freeSpinsLabel(count: Int): String = if (count == 1) {
    stringResource(R.string.free_spin_singular)
} else {
    stringResource(R.string.free_spin_plural, count)
}

/**
 * Resolve o nome amigável de uma linha de premiação a partir do seu índice
 * (0..7, conforme definido em SlotLogic.PAYLINES).
 */
@Composable
private fun lineNameForIndex(lineIndex: Int): String = when (lineIndex) {
    0 -> stringResource(R.string.payline_h_top)
    1 -> stringResource(R.string.payline_h_mid)
    2 -> stringResource(R.string.payline_h_bot)
    3 -> stringResource(R.string.payline_v_left)
    4 -> stringResource(R.string.payline_v_mid)
    5 -> stringResource(R.string.payline_v_right)
    6 -> stringResource(R.string.payline_d_main)
    7 -> stringResource(R.string.payline_d_anti)
    else -> stringResource(R.string.paytable_lines_heading)
}

/**
 * Uma linha de premiação dentro do card de resultado da rodada.
 */
@Composable
private fun SpinResultLine(
    lineName: String,
    symbol: SymbolType,
    credits: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = lineName,
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "· ${symbol.displayName} ${symbol.multiplierLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "+${ptBrFormatter.format(credits)}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.amber,
            maxLines = 1
        )
    }
}

/**
 * Card de resultado da rodada, exibido abaixo do botão Girar somente quando houver vitória.
 * Reúne o crédito ganho, o detalhamento por linha de premiação e o multiplicador/combo.
 */
@Composable
fun SpinResultCard(
    state: GameUiState,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }

    val visible = !state.spinning && state.lastWin > 0 && state.winningPaylines.isNotEmpty()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.cd_symbol_format, stringResource(R.string.status_win)),
                        tint = colors.mint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.results_section_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.paper
                    )
                }

                Text(
                    text = "+${ptBrFormatter.format(state.lastWin)}",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                    color = colors.amber,
                    maxLines = 1
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.winningPaylines.forEach { payline ->
                        SpinResultLine(
                            lineName = lineNameForIndex(payline.lineIndex),
                            symbol = payline.symbol,
                            credits = payline.credits,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (state.winMultiplier > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.hud_combo_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedInk,
                            maxLines = 1
                        )
                        Text(
                            text = SlotLogic.comboLabelForMultiplier(state.winMultiplier.toFloat()),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.amber,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
