/*
 * CobbleFrontier para Android - versão modificada NÃO OFICIAL do Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Modificações: Copyright (C) 2026 CobbleFrontier
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.layer_controller.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight

/** CobbleFrontier: desenhos dos botões de toque, feitos só com linhas num quadro de 24 x 24. */
private val DESENHOS = mapOf(
    "menu" to "M4 6H20M4 12H20M4 18H20",
    "chat" to "M4 5H20V16H11L7 20V16H4Z",
    "teclado" to "M2.5 6H21.5V18H2.5ZM6.5 10H6.6M10 10H10.1M13.9 10H14M17.4 10H17.5M8 14H16",
    "online" to "M5.8 8a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M3 19C3 15.5 5.5 14 9 14S15 15.5 15 19M16 5.2A3 3 0 0 1 16 10.8M18 14.4C20 15.1 21 16.6 21 19",
    "camera" to "M3 8H7.5L9.5 5H14.5L16.5 8H21V19H3ZM8.7 13a3.3 3.3 0 1 0 6.6 0a3.3 3.3 0 1 0 -6.6 0",
    "olho" to "M2 12C5.5 6 18.5 6 22 12C18.5 18 5.5 18 2 12ZM9.4 12a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0",
    "celular" to "M7 2.5H17V21.5H7ZM11 18.5H13",
    "pokebola" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M3 12H9M15 12H21M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    "time" to "M4 4H10V10H4ZM14 4H20V10H14ZM4 14H10V20H4ZM14 14H20V20H14Z",
    "cima" to "M5 15L12 8L19 15",
    "baixo" to "M5 9L12 16L19 9",
    "espada" to "M20 4L9.5 14.5M20 4H15.5L7.5 12M20 4V8.5L12 16.5M6 11.5L12.5 18M8.5 15.5L4 20",
    "usar" to "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    "pular" to "M6 12L12 6L18 12M6 18L12 12L18 18",
    "agachar" to "M6 5L12 11L18 5M5 18H19M8.5 14.5H15.5",
    "correr" to "M5 6L11 12L5 18M12 6L18 12L12 18",
    "bolsa" to "M5 9H19V20H5ZM8.5 9V7A3.5 3.5 0 0 1 15.5 7V9M5 13.5H19M12 12.5V15",
    "mais" to "M4 5H10V11H4ZM14 5H20V11H14ZM4 15H10V21H4ZM17 14.5V21.5M13.5 18H20.5",
    "mapa" to "M3 6L9 3.5L15 6L21 3.5V18L15 20.5L9 18L3 20.5ZM9 3.5V18M15 6V20.5",
    "mochila" to "M5 21V11A7 7 0 0 1 19 11V21ZM9 4V3H15V4M8 21V15H16V21M9.5 10H14.5",
    "livro" to "M12 6C10 4.5 6.5 4 3 4.5V19C6.5 18.5 10 19 12 20.5C14 19 17.5 18.5 21 19V4.5C17.5 4 14 4.5 12 6ZM12 6V20.5",
    "microfone" to "M9 6A3 3 0 0 1 15 6V11A3 3 0 0 1 9 11ZM5.5 11A6.5 6.5 0 0 0 18.5 11M12 17.5V21M8.5 21H15.5",
    "soltar" to "M12 3V14M7 9.5L12 14.5L17 9.5M4 15V20H20V15",
    "trocar" to "M4 8H19M15 4L19 8L15 12M20 16H5M9 12L5 16L9 20",
    "ajustes" to "M4 7H13M19 7H20M13 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M4 17H5M11 17H20M5 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    "fechar" to "M6 6L18 18M18 6L6 18",
    "rapido" to "M12 3L4 12H8.5V17H15.5V12H20ZM8.5 21H15.5",
    "bandeira" to "M6 21V4H18L15 8.5L18 13H6",
    "comando" to "M5 6L11 12L5 18M13 18H20",
    "sim" to "M4 12.5L9.5 18L20 6.5",
    "tecla" to "M4 4H20V20H4ZM8 16H16",
    "mira" to "M12 3V8M12 16V21M3 12H8M16 12H21"
)

private val prontos = HashMap<String, Path>()

internal fun iconeDe(nome: String): Path? = prontos[nome] ?: DESENHOS[nome]?.let { linha ->
    PathParser().parsePathString(linha).toPath().also { prontos[nome] = it }
}

/** O mesmo desenho dos botões, para usar em outras telas do aplicativo. */
@Composable
fun Desenho(nome: String, cor: Color, modifier: Modifier = Modifier) {
    val desenho = iconeDe(nome) ?: return
    Canvas(modifier) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(desenho, cor, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Tudo é medido pela altura do botão, então fica legível tanto em celular quanto em tablet. */
@Composable
internal fun IconeComTexto(desenho: Path, texto: String, cor: Color) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val lado = minOf(maxHeight, maxWidth)
        val letra = with(LocalDensity.current) { (lado * 0.23f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(lado * if (texto.isEmpty()) 0.55f else 0.42f)) {
                scale(size.minDimension / 24f, pivot = Offset.Zero) {
                    drawPath(desenho, cor, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            if (texto.isNotEmpty()) Text(
                text = texto,
                color = cor,
                fontSize = letra,
                lineHeight = letra * 1.15f,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
