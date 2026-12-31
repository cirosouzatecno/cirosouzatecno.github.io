package com.example.ui

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdMobBanner
import com.example.ui.components.CustomBetDialog
import com.example.ui.components.PaytableDialog
import com.example.ui.components.ReelBoard
import com.example.ui.components.ResultsAndExtrasPanel
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SpecialTigerBonusOverlay
import com.example.ui.components.SpinActionDeck
import com.example.ui.components.freeSpinsLabel
import com.example.ui.theme.LocalTigreColors

@Composable
fun TigreDaSorteScreen(
    viewModel: GameViewModel,
    onExitApp: () -> Unit,
    showBannerAd: Boolean = true,
    onAdRequired: () -> Unit = {},
    onWatchRewardedAd: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showAd by viewModel.shouldShowAd.collectAsStateWithLifecycle()
    val colors = LocalTigreColors.current
    val activity = LocalContext.current as? Activity

    LaunchedEffect(state.shouldExitNow) {
        if (state.shouldExitNow) {
            onExitApp()
        }
    }

    // Exibe anúncio quando o sinal for disparado (a cada 5 rodadas no ViewModel).
    LaunchedEffect(showAd) {
        if (showAd) {
            onAdRequired()
        }
    }

    val statusText = resolveStatusText(state.statusMessage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.backdropGlow, colors.ink),
                        center = Offset(size.width * 0.32f, size.height * 0.06f),
                        radius = maxOf(size.width, size.height) * 0.9f
                    )
                )
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.Escape -> {
                        if (state.activeOverlay != null) {
                            viewModel.closeOverlay()
                            true
                        } else {
                            false
                        }
                    }
                    Key.Spacebar -> {
                        if (state.activeOverlay == null) {
                            viewModel.onSpinOrStopClicked()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
            val isWide = maxWidth >= 760.dp
            val dynamicReelHeight = if (isWide) {
                340.dp
            } else {
                // Keep header + HUD + 3x3 reels + balance/bet + Girar/Parar visible together
                (maxHeight * 0.33f).coerceIn(180.dp, 250.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWide) 1180.dp else 560.dp)
                    // Sem barra de rolagem visível: o conteúdo cabe na tela e, em telas muito
                    // pequenas, continua roçável por gesto sem mostrar a barra.
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameHeader(
                    isWide = isWide,
                    exitRequested = state.exitRequested,
                    canClaimTigerSpins = state.canClaimZeroBalanceTigerSpins,
                    onTigerClick = viewModel::onTigerImageClicked,
                    onPaytable = { viewModel.openOverlay(GameOverlay.Paytable) },
                    onSettings = { viewModel.openOverlay(GameOverlay.Settings) },
                    onExit = { viewModel.requestExit() }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.border
                )

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ReelBoard(
                            grid = state.grid,
                            columnSpinning = state.columnSpinning,
                            spinGeneration = state.spinGeneration,
                            spinMotion = state.spinMotion,
                            brakeFlashGeneration = state.brakeFlashGeneration,
                            jackpotPool = state.economy.jackpotPool,
                            winStreak = state.economy.winStreak,
                            turbo = state.turbo,
                            winningCellMask = state.winningCellMask,
                            winningPaylines = state.winningPaylines,
                            winMultiplier = state.winMultiplier,
                            winShowcaseId = state.winShowcaseId,
                            reelHeight = dynamicReelHeight,
                            modifier = Modifier.weight(1.25f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpinActionDeck(
                                state = state,
                                onSpin = viewModel::onSpinOrStopClicked,
                                onBetChange = viewModel::changeBet,
                                onOpenCustomBet = viewModel::openCustomBetDialog,
                                onSetMaxBet = viewModel::setMaxBet,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnimatedVisibility(
                                visible = !state.spinning,
                                enter = fadeIn(animationSpec = tween(200)),
                                exit = fadeOut(animationSpec = tween(150)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ResultsAndExtrasPanel(
                                    state = state,
                                    statusText = statusText,
                                    onToggleTurbo = viewModel::toggleTurbo,
                                    onCycleAuto = viewModel::cycleAutoSpin,
                                    onToggleMute = viewModel::toggleMute,
                                    onRefill = viewModel::onRefillClicked,
                                    onTigerClick = viewModel::onTigerImageClicked,
                                    onWatchRewardedAd = {
                                        activity?.let { viewModel.watchRewardedAdForCredits(it) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    ReelBoard(
                        grid = state.grid,
                        columnSpinning = state.columnSpinning,
                        spinGeneration = state.spinGeneration,
                        spinMotion = state.spinMotion,
                        brakeFlashGeneration = state.brakeFlashGeneration,
                        jackpotPool = state.economy.jackpotPool,
                        winStreak = state.economy.winStreak,
                        turbo = state.turbo,
                        winningCellMask = state.winningCellMask,
                        winningPaylines = state.winningPaylines,
                        winMultiplier = state.winMultiplier,
                        winShowcaseId = state.winShowcaseId,
                        reelHeight = dynamicReelHeight,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SpinActionDeck(
                        state = state,
                        onSpin = viewModel::onSpinOrStopClicked,
                        onBetChange = viewModel::changeBet,
                        onOpenCustomBet = viewModel::openCustomBetDialog,
                        onSetMaxBet = viewModel::setMaxBet,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(
                        visible = !state.spinning,
                        enter = fadeIn(animationSpec = tween(200)),
                        exit = fadeOut(animationSpec = tween(150)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ResultsAndExtrasPanel(
                            state = state,
                            statusText = statusText,
                            onToggleTurbo = viewModel::toggleTurbo,
                            onCycleAuto = viewModel::cycleAutoSpin,
                            onToggleMute = viewModel::toggleMute,
                            onRefill = viewModel::onRefillClicked,
                            onTigerClick = viewModel::onTigerImageClicked,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.footer_recreational),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedInk
                    )
                    if (isWide) {
                        Text(
                            text = stringResource(R.string.footer_shortcut),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedInk
                        )
                    }
                }
            }
            }

            if (showBannerAd) {
                AdMobBanner(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SpecialTigerBonusOverlay(
            showcase = state.specialMultiplierShowcase,
            onMultiplierStrike = viewModel::onSpecialMultiplierStrike,
            onDismiss = viewModel::dismissSpecialMultiplierShowcase,
            modifier = Modifier.fillMaxSize()
        )

        when (state.activeOverlay) {
            GameOverlay.Paytable -> PaytableDialog(onDismiss = viewModel::closeOverlay)
            GameOverlay.Settings -> SettingsDialog(
                muted = state.economy.muted,
                vibrationEnabled = state.economy.vibrationEnabled,
                onToggleMute = viewModel::toggleMute,
                onToggleVibration = viewModel::toggleVibration,
                onDismiss = viewModel::closeOverlay
            )
            GameOverlay.CustomBet -> CustomBetDialog(
                currentBet = state.economy.selectedBet,
                availableBalance = state.economy.balance,
                onConfirmBet = { amount -> viewModel.applyCustomBet(amount) },
                onDismiss = viewModel::closeOverlay
            )
            null -> Unit
        }
    }
}

@Composable
private fun GameHeader(
    isWide: Boolean,
    exitRequested: Boolean,
    canClaimTigerSpins: Boolean,
    onTigerClick: () -> Unit,
    onPaytable: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit
) {
    val colors = LocalTigreColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                modifier = Modifier
                    .then(
                        if (canClaimTigerSpins) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clickable(
                                    onClickLabel = stringResource(R.string.cd_tap_tiger_free_spins),
                                    onClick = onTigerClick
                                )
                                .testTag("header_tiger_button")
                        } else {
                            Modifier.size(40.dp)
                        }
                    ),
                shape = RoundedCornerShape(10.dp),
                color = if (canClaimTigerSpins) colors.amber.copy(alpha = 0.2f) else colors.raised,
                border = BorderStroke(
                    width = if (canClaimTigerSpins) 2.dp else 1.dp,
                    color = if (canClaimTigerSpins) colors.amber else colors.border
                )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_tigre_mark),
                    contentDescription = stringResource(
                        if (canClaimTigerSpins) R.string.cd_tap_tiger_free_spins else R.string.cd_brand_mark
                    ),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = colors.paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.header_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedInk,
                    maxLines = 1
                )
            }
        }

        if (isWide) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderActionButton(
                    text = stringResource(R.string.action_paytable),
                    enabled = true,
                    onClick = onPaytable,
                    modifier = Modifier.testTag("paytable_button")
                )
                HeaderActionButton(
                    text = stringResource(R.string.action_settings),
                    enabled = true,
                    onClick = onSettings,
                    modifier = Modifier.testTag("settings_button")
                )
                HeaderActionButton(
                    text = stringResource(
                        if (exitRequested) R.string.action_exiting else R.string.action_exit
                    ),
                    enabled = !exitRequested,
                    onClick = onExit,
                    modifier = Modifier.testTag("exit_button")
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPaytable,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.raised,
                        contentColor = colors.amber
                    ),
                    modifier = Modifier.testTag("paytable_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.action_paytable),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onSettings,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.raised,
                        contentColor = colors.paper
                    ),
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onExit,
                    enabled = !exitRequested,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.raised,
                        contentColor = colors.mutedInk,
                        disabledContainerColor = colors.disabledSurface,
                        disabledContentColor = colors.mutedInk.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.action_exit),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.raised,
            contentColor = colors.paper,
            disabledContainerColor = colors.disabledSurface,
            disabledContentColor = colors.mutedInk
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun resolveStatusText(message: StatusMessage): String = when (message) {
    StatusMessage.Ready -> stringResource(R.string.status_ready)
    StatusMessage.Spinning -> stringResource(R.string.status_spinning)
    StatusMessage.SpinningTurbo -> stringResource(R.string.status_spinning_turbo)
    StatusMessage.BonusSpinning -> stringResource(R.string.status_bonus_spinning)
    StatusMessage.InsufficientBet -> stringResource(R.string.status_insufficient_bet)
    StatusMessage.InsufficientSpin -> stringResource(R.string.status_insufficient_spin)
    StatusMessage.NoWin -> stringResource(R.string.status_no_win)
    is StatusMessage.Win -> stringResource(R.string.status_win, message.credits)
    is StatusMessage.BigWin -> stringResource(R.string.status_big_win, message.credits)
    is StatusMessage.FullGridWin -> stringResource(R.string.status_full_grid_win, message.credits)
    is StatusMessage.MiniJackpotWin -> stringResource(
        R.string.status_mini_jackpot_win,
        message.jackpotCredits,
        message.totalCredits
    )
    is StatusMessage.GrandJackpotWin -> stringResource(
        R.string.status_grand_jackpot_win,
        message.jackpotCredits,
        message.totalCredits
    )
    is StatusMessage.BonusTriggered -> stringResource(
        R.string.status_bonus_triggered,
        freeSpinsLabel(message.spinsAwarded)
    )
    is StatusMessage.TripleTigerBonus -> if (message.jackpotCredits > 0) {
        stringResource(
            R.string.status_triple_tiger_jackpot_bonus,
            message.jackpotCredits,
            message.totalCredits
        )
    } else {
        stringResource(
            R.string.status_triple_tiger_bonus,
            message.totalCredits
        )
    }
    is StatusMessage.BonusCompleted -> stringResource(
        R.string.status_bonus_completed,
        message.totalBonusCredits
    )
    is StatusMessage.BonusSpinWin -> stringResource(
        R.string.status_bonus_spin_win,
        message.credits,
        freeSpinsLabel(message.remainingSpins)
    )
    StatusMessage.RefillClaimed -> stringResource(R.string.status_refill_claimed)
    StatusMessage.RefillAlreadyUsed -> stringResource(R.string.status_refill_already_used)
    StatusMessage.ZeroBalanceHint -> stringResource(R.string.status_zero_balance_hint)
    is StatusMessage.ZeroBalanceTigerSpinsClaimed -> stringResource(
        R.string.status_zero_balance_tiger_claimed,
        freeSpinsLabel(message.spinsAwarded)
    )
    is StatusMessage.RewardedAdCredits -> stringResource(
        R.string.status_ad_reward_earned, message.credits
    )
}
