package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.SymbolType
import com.example.economy.EconomySnapshot
import com.example.ui.theme.LocalTigreColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CustomBetDialog(
    currentBet: Int,
    availableBalance: Int,
    onConfirmBet: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTigreColors.current
    val ptBrFormatter = remember { NumberFormat.getIntegerInstance(Locale("pt", "BR")) }
    val maxBet = availableBalance.coerceAtLeast(EconomySnapshot.MIN_BET)

    var inputText by remember(currentBet) { mutableStateOf(currentBet.toString()) }
    val parsedAmount = inputText.toIntOrNull()
    val validationError = when {
        inputText.isBlank() -> stringResource(R.string.custom_bet_error_empty)
        parsedAmount == null || parsedAmount < EconomySnapshot.MIN_BET ->
            stringResource(R.string.custom_bet_error_min)
        parsedAmount > availableBalance ->
            stringResource(R.string.custom_bet_error_exceeds, ptBrFormatter.format(availableBalance))
        else -> null
    }
    val canConfirm = validationError == null && parsedAmount != null && availableBalance >= EconomySnapshot.MIN_BET

    fun setDraft(value: Int) {
        inputText = value.coerceIn(EconomySnapshot.MIN_BET, maxBet).toString()
    }

    fun addDraft(delta: Int) {
        val base = parsedAmount ?: 0
        inputText = (base + delta).coerceIn(EconomySnapshot.MIN_BET, maxBet).toString()
    }

    OverlayDialogShell(
        title = stringResource(R.string.custom_bet_title),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.raised,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.custom_bet_available_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedInk
                    )
                    Text(
                        text = ptBrFormatter.format(availableBalance),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.amber
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(9)
                    inputText = filtered
                },
                label = { Text(stringResource(R.string.custom_bet_field_label)) },
                singleLine = true,
                isError = validationError != null,
                supportingText = {
                    Text(
                        text = validationError ?: stringResource(
                            R.string.custom_bet_helper_range,
                            ptBrFormatter.format(availableBalance)
                        ),
                        color = if (validationError != null) colors.stopBorder else colors.mutedInk
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canConfirm && parsedAmount != null) {
                            onConfirmBet(parsedAmount)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.amber,
                    unfocusedBorderColor = colors.border,
                    errorBorderColor = colors.stopBorder,
                    focusedTextColor = colors.paper,
                    unfocusedTextColor = colors.paper,
                    focusedLabelColor = colors.amber,
                    unfocusedLabelColor = colors.mutedInk,
                    cursorColor = colors.amber,
                    focusedContainerColor = colors.ink,
                    unfocusedContainerColor = colors.ink
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_bet_input")
            )

            // Quick fraction shortcuts: Min, 25%, 50%, Max
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickBetShortcutButton(
                    label = stringResource(R.string.custom_bet_min),
                    onClick = { setDraft(EconomySnapshot.MIN_BET) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_bet_min_btn")
                )
                QuickBetShortcutButton(
                    label = "25%",
                    onClick = { setDraft((availableBalance / 4).coerceAtLeast(1)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_bet_25_btn")
                )
                QuickBetShortcutButton(
                    label = "50%",
                    onClick = { setDraft((availableBalance / 2).coerceAtLeast(1)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_bet_50_btn")
                )
                QuickBetShortcutButton(
                    label = stringResource(R.string.btn_bet_max),
                    accent = true,
                    onClick = { setDraft(availableBalance) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_bet_max_btn")
                )
            }

            // Quick additive chips: +5, +10, +50
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickBetShortcutButton(
                    label = "+5",
                    onClick = { addDraft(5) },
                    modifier = Modifier.weight(1f)
                )
                QuickBetShortcutButton(
                    label = "+10",
                    onClick = { addDraft(10) },
                    modifier = Modifier.weight(1f)
                )
                QuickBetShortcutButton(
                    label = "+50",
                    onClick = { addDraft(50) },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    if (canConfirm && parsedAmount != null) {
                        onConfirmBet(parsedAmount)
                    }
                },
                enabled = canConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.amber,
                    contentColor = colors.amberInk,
                    disabledContainerColor = colors.disabledSurface,
                    disabledContentColor = colors.mutedInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("confirm_custom_bet_button")
            ) {
                Text(
                    text = stringResource(R.string.custom_bet_confirm),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun QuickBetShortcutButton(
    label: String,
    onClick: () -> Unit,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.raised,
            contentColor = if (accent) colors.amber else colors.paper
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) colors.amber.copy(alpha = 0.65f) else colors.border
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PaytableDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalTigreColors.current
    val symbols = SymbolType.entries

    OverlayDialogShell(
        title = stringResource(R.string.paytable_title),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until 2) {
                        val symbol = symbols[row * 2 + col]
                        PaytableSymbolRow(
                            symbol = symbol,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            PaylinePatternsGuide()

            // 4-Layer Balanced Payout Plan card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.raised,
                border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.paytable_plan_heading),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.amber
                    )
                    Text(
                        text = stringResource(R.string.paytable_plan_combo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.paper
                    )
                    Text(
                        text = stringResource(R.string.paytable_plan_multiline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.paper
                    )
                    Text(
                        text = stringResource(R.string.paytable_plan_jackpot),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.paper
                    )
                }
            }

            Text(
                text = stringResource(R.string.paytable_body_primary),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.paper
            )
            Text(
                text = stringResource(R.string.paytable_body_secondary),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedInk
            )
        }
    }
}

private enum class PaylineGuidePattern {
    Horizontal,
    Vertical,
    DiagonalX
}

@Composable
private fun PaylinePatternsGuide() {
    val colors = LocalTigreColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paytable_lines_guide"),
        shape = RoundedCornerShape(12.dp),
        color = colors.raised,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.paytable_lines_heading),
                style = MaterialTheme.typography.titleSmall,
                color = colors.amber
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaylinePatternMiniCard(
                    label = stringResource(R.string.paytable_lines_horizontal),
                    pattern = PaylineGuidePattern.Horizontal,
                    modifier = Modifier.weight(1f)
                )
                PaylinePatternMiniCard(
                    label = stringResource(R.string.paytable_lines_vertical),
                    pattern = PaylineGuidePattern.Vertical,
                    modifier = Modifier.weight(1f)
                )
                PaylinePatternMiniCard(
                    label = stringResource(R.string.paytable_lines_diagonal),
                    pattern = PaylineGuidePattern.DiagonalX,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PaylinePatternMiniCard(
    label: String,
    pattern: PaylineGuidePattern,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.ink,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(46.dp)) {
                val pad = 7.dp.toPx()
                val step = (size.width - pad * 2f) / 2f
                fun node(row: Int, col: Int) = Offset(pad + col * step, pad + row * step)

                val lineStroke = 2.6.dp.toPx()
                val glowStroke = 6.dp.toPx()

                fun drawGuideLine(start: Offset, end: Offset) {
                    drawLine(
                        color = colors.winFlashGlow.copy(alpha = 0.35f),
                        start = start,
                        end = end,
                        strokeWidth = glowStroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.amber,
                        start = start,
                        end = end,
                        strokeWidth = lineStroke,
                        cap = StrokeCap.Round
                    )
                }

                when (pattern) {
                    PaylineGuidePattern.Horizontal -> {
                        for (row in 0..2) {
                            drawGuideLine(node(row, 0), node(row, 2))
                        }
                    }
                    PaylineGuidePattern.Vertical -> {
                        for (col in 0..2) {
                            drawGuideLine(node(0, col), node(2, col))
                        }
                    }
                    PaylineGuidePattern.DiagonalX -> {
                        drawGuideLine(node(0, 0), node(2, 2))
                        drawGuideLine(node(0, 2), node(2, 0))
                    }
                }

                for (row in 0..2) {
                    for (col in 0..2) {
                        val isHighlighted = when (pattern) {
                            PaylineGuidePattern.Horizontal, PaylineGuidePattern.Vertical -> true
                            PaylineGuidePattern.DiagonalX -> row == col || row + col == 2
                        }
                        drawCircle(
                            color = if (isHighlighted) colors.winFlashCore else colors.border,
                            radius = (if (isHighlighted) 3.dp else 2.2.dp).toPx(),
                            center = node(row, col)
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.paper,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PaytableSymbolRow(
    symbol: SymbolType,
    modifier: Modifier = Modifier
) {
    val colors = LocalTigreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = symbol.surfaceColor()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = symbol.drawableRes()),
                contentDescription = stringResource(R.string.cd_symbol_format, symbol.displayName),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = symbol.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = colors.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = symbol.multiplierLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.amber,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SettingsDialog(
    muted: Boolean,
    vibrationEnabled: Boolean,
    onToggleMute: () -> Unit,
    onToggleVibration: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTigreColors.current

    OverlayDialogShell(
        title = stringResource(R.string.settings_title),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.raised
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (muted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = if (muted) colors.mutedInk else colors.amber
                        )
                        Text(
                            text = stringResource(
                                if (muted) R.string.btn_sound_off else R.string.btn_sound_on
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.paper
                        )
                    }
                    Switch(
                        checked = !muted,
                        onCheckedChange = { onToggleMute() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.amberInk,
                            checkedTrackColor = colors.amber,
                            uncheckedThumbColor = colors.mutedInk,
                            uncheckedTrackColor = colors.ink
                        ),
                        modifier = Modifier.testTag("settings_sound_switch")
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.raised
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Vibration,
                            contentDescription = null,
                            tint = if (vibrationEnabled) colors.amber else colors.mutedInk
                        )
                        Text(
                            text = stringResource(
                                if (vibrationEnabled) {
                                    R.string.settings_vibration_on
                                } else {
                                    R.string.settings_vibration_off
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.paper
                        )
                    }
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.amberInk,
                            checkedTrackColor = colors.amber,
                            uncheckedThumbColor = colors.mutedInk,
                            uncheckedTrackColor = colors.ink
                        ),
                        modifier = Modifier.testTag("settings_vibration_switch")
                    )
                }
            }

            DeveloperInfoCard()

            Text(
                text = stringResource(R.string.settings_shortcuts),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.paper
            )
            Text(
                text = stringResource(R.string.settings_sound_note),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedInk
            )
        }
    }
}

@Composable
private fun DeveloperInfoCard() {
    val colors = LocalTigreColors.current
    val context = LocalContext.current
    val email = stringResource(R.string.developer_email)
    val whatsappDisplay = stringResource(R.string.developer_whatsapp_display)
    val whatsappNumberDigits = stringResource(R.string.developer_whatsapp_digits)
    val whatsappPrefill = stringResource(R.string.developer_whatsapp_message)
    val emailSubject = stringResource(R.string.developer_email_subject)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("developer_info_card"),
        shape = RoundedCornerShape(12.dp),
        color = colors.raised,
        border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = colors.amber,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.developer_section_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedInk
                    )
                    Text(
                        text = stringResource(R.string.developer_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.paper
                    )
                }
            }

            HorizontalDivider(
                color = colors.border.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            // Clickable Email link -> opens email client
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.cd_open_developer_email),
                        onClick = {
                            val mailUri = Uri.parse(
                                "mailto:$email?subject=${Uri.encode(emailSubject)}"
                            )
                            val sendToIntent = Intent(Intent.ACTION_SENDTO, mailUri)
                            runCatching {
                                context.startActivity(sendToIntent)
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, mailUri))
                                }
                            }
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("developer_email_link"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = colors.amber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.cd_open_developer_email),
                    tint = colors.mutedInk,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Clickable WhatsApp link -> opens WhatsApp conversation with prefilled message
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.cd_open_developer_whatsapp),
                        onClick = {
                            val waUri = Uri.parse(
                                "https://wa.me/$whatsappNumberDigits?text=${Uri.encode(whatsappPrefill)}"
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                            }
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("developer_whatsapp_link"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = null,
                        tint = colors.mint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.developer_whatsapp_label, whatsappDisplay),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = colors.mint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.cd_open_developer_whatsapp),
                    tint = colors.mutedInk,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun OverlayDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalTigreColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.paper,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.raised,
                            contentColor = colors.paper
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("close_overlay_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                content()
            }
        }
    }
}
