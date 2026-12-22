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

import android.content.Context
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import org.json.JSONObject
import java.io.File

/**
 * Deixa o jogo leve e confortável no toque. Vale uma vez por versão do perfil:
 * depois disso, o que a pessoa mudar nas opções do Minecraft é dela.
 */
object PerfilCelular {
    private const val VERSAO = 1

    fun aplicar(context: Context, pasta: File) {
        val prefs = context.getSharedPreferences("cobblefrontier", Context.MODE_PRIVATE)
        if (prefs.getInt("perfil", 0) >= VERSAO && File(pasta, "options.txt").isFile) return
        runCatching {
            val memoria = Aparelho.memoriaMb(context)
            opcoes(File(pasta, "options.txt"), memoria)
            sodium(File(pasta, "config/sodium-options.json"))
            minimapa(File(pasta, "config/xaero/minimap/profiles/default.cfg"))

            val tela = context.resources.displayMetrics
            RendererSettings.resolutionRatio.save(Aparelho.resolucao(memoria, minOf(tela.widthPixels, tela.heightPixels)))
            //os ajustes ficam em Mais > Botões e o FPS no painel do jogo
            GameUiSettings.showMenuBall.save(false)
            GameUiSettings.showFPS.save(false)
            //segurar o dedo num item jogava ele no chão, e dois toques trocavam de mão, sem querer
            GameUiSettings.hotbarLongClick.save(false)
            GameUiSettings.hotbarDoubleClick.save(false)
            prefs.edit().putInt("perfil", VERSAO).apply()
        }.onFailure { Logger.warning("PerfilCelular", "Não deu para aplicar o perfil de celular", it) }
    }

    private fun opcoes(arquivo: File, memoria: Int) {
        val mapa = LinkedHashMap<String, String>()
        if (arquivo.isFile) arquivo.readLines().forEach { linha ->
            val i = linha.indexOf(':')
            if (i > 0) mapa[linha.substring(0, i)] = linha.substring(i + 1)
        }
        //sem a versão, o Minecraft trata o arquivo como de 2013 e estraga as teclas (3955 = 1.21.1)
        mapa.putIfAbsent("version", "3955")
        mapa.putAll(
            mapOf(
                "renderDistance" to if (memoria < 9500) "4" else "5",
                "simulationDistance" to "5",
                "graphicsMode" to "0",
                "ao" to "true",
                "biomeBlendRadius" to "0",
                "entityShadows" to "false",
                "entityDistanceScaling" to if (memoria < 6600) "0.5" else "0.75",
                "particles" to "1",
                "renderClouds" to "\"false\"",
                "mipmapLevels" to "2",
                "maxFps" to "60",
                "enableVsync" to "false",
                "guiScale" to "0",
                "autoJump" to "true",
                "chatScale" to "0.85",
                "chatWidth" to "0.6",
                "chatHeightUnfocused" to "0.2",
                "tutorialStep" to "none",
                "onboardAccessibility" to "false",
                "skipMultiplayerWarning" to "true"
            )
        )
        //cada ação com a sua tecla: no PC, "M" abre a equipe, o mapa e ainda desliga o microfone
        TECLAS.forEach { (acao, tecla) -> mapa["key_$acao"] = "key.keyboard.$tecla" }
        arquivo.parentFile?.mkdirs()
        arquivo.writeText(mapa.entries.joinToString("\n") { "${it.key}:${it.value}" })
    }

    private val TECLAS = mapOf(
        "key.cobblemon.summary" to "m",
        "gui.xaero_open_map" to "home",
        "key.mute_microphone" to "end",
        "key.voice_chat" to "insert",
        "gui.xaero_new_waypoint" to "page.up",
        "gui.xaero_pac_key_open_party_screen" to "page.down",
        "key.voice_chat_group" to "unknown",
        "key.disable_voice_chat" to "unknown",
        "key.hide_icons" to "unknown",
        "gui.xaero_minimap_settings" to "unknown",
        "gui.xaero_enlarge_map" to "unknown",
        "gui.xaero_instant_waypoint" to "unknown",
        "key.socialInteractions" to "unknown"
    )

    private fun sodium(arquivo: File) {
        if (!arquivo.isFile) return
        val json = JSONObject(arquivo.readText())
        json.optJSONObject("quality")?.apply {
            put("weather_quality", "FAST")
            put("leaves_quality", "FAST")
            put("enable_vignette", false)
        }
        arquivo.writeText(json.toString(2))
    }

    /** O minimapa continua igual por fora, mas para de recalcular sombra e relevo o tempo todo. */
    private fun minimapa(arquivo: File) {
        if (!arquivo.isFile) return
        val novo = mapOf(
            "minimap_lighting" to "false", "minimap_terrain_slopes" to "0",
            "minimap_biome_blending" to "false", "minimap_anti_aliasing" to "false"
        )
        arquivo.writeText(arquivo.readLines().joinToString("\n") { linha ->
            novo[linha.substringBefore(" =")]?.let { "${linha.substringBefore(" =")} = $it" } ?: linha
        })
    }
}
