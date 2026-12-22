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

package com.movtery.zalithlauncher.frontier

import android.app.ActivityManager
import android.content.Context
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import java.io.File

/** Adapta o jogo ao celular e percebe quando ele fecha antes da hora. */
object Aparelho {
    /** Um celular vendido com 6 GB informa uns 5500 MB aqui: as faixas abaixo já contam com isso. */
    fun memoriaMb(context: Context): Int = (getTotalMemory(context) / (1024 * 1024)).toInt()

    /** O modpack pede de 3 a 4 GB, mas o Android precisa de folga ou fecha o jogo. */
    fun memoriaDoJogo(memoriaMb: Int): Int = when {
        memoriaMb < 2500 -> 936
        memoriaMb < 3400 -> 1280
        memoriaMb < 4700 -> 1792
        memoriaMb < 6600 -> 2560
        memoriaMb < 9500 -> 3072
        else -> 4096
    }

    /** Abaixo disto (celular de 4 GB ou menos) o jogo provavelmente fecha sozinho. */
    fun memoriaCurta(memoriaMb: Int) = memoriaMb < 4700

    /** Tela muito nítida pesa na placa de vídeo: desenha em 720p (ou 1080p nos melhores) e o Android amplia. */
    fun resolucao(memoriaMb: Int, menorLado: Int): Int {
        val alvo = if (memoriaMb < 9500) 720 else 1080
        return if (menorLado <= 0) 100 else (alvo * 100 / menorLado).coerceIn(40, 100)
    }

    //o jogo roda em outro processo: um arquivo diz se ele terminou direito

    private fun marca(context: Context) = File(context.filesDir, "cf_jogando.txt")

    fun abriu(context: Context) {
        runCatching { marca(context).writeText("1") }
    }

    fun fechouDireito(context: Context) {
        marca(context).delete()
    }

    /** Verdadeiro uma vez só, se o jogo aberto por último não terminou direito e não está mais rodando. */
    fun caiu(context: Context): Boolean {
        val arquivo = marca(context)
        if (!arquivo.isFile || System.currentTimeMillis() - arquivo.lastModified() < 20_000) return false
        val processos = (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).runningAppProcesses
        if (processos.orEmpty().any { it.processName.endsWith(":game") }) return false
        arquivo.delete()
        return true
    }

    /** Alterna entre os dois modos gráficos que servem para o 1.21.1. */
    fun trocarModoGrafico() {
        val outro = if (RendererSettings.renderer.getValue() == MobileGluesRenderer.getUniqueIdentifier()) NGGL4ESRenderer
        else MobileGluesRenderer
        RendererSettings.renderer.save(outro.getUniqueIdentifier())
    }
}
