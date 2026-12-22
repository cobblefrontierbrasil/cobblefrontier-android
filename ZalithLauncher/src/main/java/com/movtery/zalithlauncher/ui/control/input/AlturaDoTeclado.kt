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

package com.movtery.zalithlauncher.ui.control.input

import android.graphics.Rect
import android.os.Build
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView

/**
 * CobbleFrontier: altura do teclado do Android, em pixels (0 = fechado).
 * Até o Android 10 o sistema não informa isso a um app em tela cheia, então medimos quanto da tela ficou visível.
 */
@Composable
fun alturaDoTeclado(): Int {
    val informada = WindowInsets.ime.getBottom(LocalDensity.current)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return informada

    val raiz = LocalView.current.rootView
    var medida by remember(raiz) { mutableIntStateOf(0) }
    DisposableEffect(raiz) {
        val area = Rect()
        val ouvinte = ViewTreeObserver.OnGlobalLayoutListener {
            raiz.getWindowVisibleDisplayFrame(area)
            val coberta = raiz.height - area.bottom
            //menos de 1/5 da tela é a barra de navegação, não o teclado
            medida = if (area.bottom > 0 && coberta > raiz.height / 5) coberta else 0
        }
        raiz.viewTreeObserver.addOnGlobalLayoutListener(ouvinte)
        onDispose { raiz.viewTreeObserver.removeOnGlobalLayoutListener(ouvinte) }
    }
    return maxOf(informada, medida)
}
