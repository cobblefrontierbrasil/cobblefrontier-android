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

import androidx.core.text.HtmlCompat

/** Primeira notícia do novidades.xml (o mesmo arquivo do launcher de PC). */
class Novidade(val titulo: String, val texto: String) {
    companion object {
        private fun limpar(html: String) =
            HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().replace(Regex("\\s+"), " ").trim()

        fun ler(xml: String): Novidade? {
            val item = xml.substringAfter("<item>", "").substringBefore("</item>")
            val titulo = limpar(item.substringAfter("<title>", "").substringBefore("</title>"))
            val corpo = item.substringAfter("<![CDATA[", "").substringBefore("]]>")
            if (titulo.isEmpty()) return null
            return Novidade(titulo, limpar(corpo.substringBefore("</p>")))
        }
    }
}
