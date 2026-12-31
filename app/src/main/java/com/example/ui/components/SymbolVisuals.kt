package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.core.SymbolType
import com.example.ui.theme.LocalTigreColors

@DrawableRes
fun SymbolType.drawableRes(): Int = when (this) {
    SymbolType.Lingote -> R.drawable.sym_lingote
    SymbolType.Amuleto -> R.drawable.sym_amuleto
    SymbolType.Moeda -> R.drawable.sym_moeda
    SymbolType.Fogos -> R.drawable.sym_fogos
    SymbolType.Laranja -> R.drawable.sym_laranja
    SymbolType.Wild -> R.drawable.sym_tigre
}

@Composable
fun SymbolType.surfaceColor(): Color {
    val colors = LocalTigreColors.current
    return when (this) {
        SymbolType.Lingote -> colors.symbolLingote
        SymbolType.Amuleto -> colors.symbolAmuleto
        SymbolType.Moeda -> colors.symbolMoeda
        SymbolType.Fogos -> colors.symbolFogos
        SymbolType.Laranja -> colors.symbolLaranja
        SymbolType.Wild -> colors.symbolWild
    }
}

fun SymbolType.tileBadgeText(): String =
    if (this == SymbolType.Wild) "WILD" else multiplierLabel
