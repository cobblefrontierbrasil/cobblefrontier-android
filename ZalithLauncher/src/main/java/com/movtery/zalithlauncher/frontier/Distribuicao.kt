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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** A lista de mods baixada não tem a nossa assinatura: nunca é usada. */
class AssinaturaInvalidaException : SecurityException("A lista do modpack não tem a assinatura do CobbleFrontier.")

/** A lista está assinada, mas tem algo que este app não aceita. */
class ListaInvalidaException(motivo: String) : IllegalStateException(motivo)

/**
 * Um arquivo do modpack: [caminho] é relativo à pasta do jogo, sempre com "/".
 * Sem [md5] é configuração: só baixa se faltar, para não apagar o que a pessoa mudou (igual ao launcher de PC).
 */
data class ArquivoPacote(val caminho: String, val url: String, val tamanho: Long, val md5: String?) {
    val ehMod: Boolean get() = caminho.startsWith("mods/")
}

/** O modpack do CobbleFrontier, do jeito que está na lista assinada. */
data class Pacote(
    val versao: String,
    val minecraft: String,
    val fabric: String,
    val endereco: String,
    val arquivos: List<ArquivoPacote>
) {
    val bytes: Long get() = arquivos.sumOf { it.tamanho }
}

/** Lê a mesma lista assinada (distribution.json) que o launcher de PC usa. */
object Distribuicao {
    const val BASE = "https://loja.redefrontier.com.br/baixar/launcher/"
    const val URL_LISTA = BASE + "distribution.json"
    private const val PREFIXO = "cobblefrontier-distribution\n"

    /** Chave pública Ed25519 (os 32 bytes finais do SPKI de ferramentas/launcher/chave-publica.txt) */
    private val CHAVE = intArrayOf(
        0x00, 0x59, 0xa7, 0xa9, 0x2c, 0x7b, 0x76, 0x89, 0x5a, 0xc1, 0x02, 0xab, 0x29, 0x79, 0xd6, 0x73,
        0x30, 0xf1, 0x3a, 0xe6, 0x28, 0xb3, 0xe1, 0x06, 0xab, 0x62, 0xa8, 0x32, 0xd3, 0x5e, 0xf5, 0x3b
    ).map { it.toByte() }.toByteArray()

    /**
     * Confere a assinatura e só então lê a lista.
     * @param texto o distribution.json exatamente como veio do servidor
     * @param assinatura os 64 bytes da assinatura (o .sig já decodificado)
     */
    fun ler(texto: String, assinatura: ByteArray): Pacote {
        if (!Ed25519.confere(CHAVE, (PREFIXO + texto).toByteArray(Charsets.UTF_8), assinatura)) {
            throw AssinaturaInvalidaException()
        }
        val servidores = Json.parseToJsonElement(texto).jsonObject.getValue("servers").jsonArray.map { it.jsonObject }
        val servidor = servidores.firstOrNull { it["mainServer"]?.jsonPrimitive?.booleanOrNull == true }
            ?: servidores.firstOrNull()
            ?: throw ListaInvalidaException("sem servidor")
        val modulos = servidor.getValue("modules").jsonArray.map { it.jsonObject }
        val fabric = modulos.firstOrNull { it.texto("type") == "Fabric" }
            ?.texto("id")?.substringBefore('@')?.substringAfterLast(':')
            ?: throw ListaInvalidaException("sem Fabric")

        val arquivos = modulos.mapNotNull { m ->
            val artefato = m.getValue("artifact").jsonObject
            val url = artefato.texto("url") ?: throw ListaInvalidaException("arquivo sem endereço")
            val md5 = artefato.texto("MD5")?.lowercase()
            val caminho = when (m.texto("type")) {
                "FabricMod" -> {
                    if (md5 == null) throw ListaInvalidaException("mod sem conferência: $url")
                    "mods/" + decodifica(url.substringAfterLast('/'))
                }
                "File" -> artefato.texto("path") ?: throw ListaInvalidaException("arquivo sem caminho: $url")
                else -> return@mapNotNull null
            }
            if (!caminhoSeguro(caminho)) throw ListaInvalidaException("caminho recusado: $caminho")
            if (!url.startsWith(BASE)) throw ListaInvalidaException("endereço recusado: $url")
            ArquivoPacote(caminho, url, artefato.getValue("size").jsonPrimitive.long, md5)
        }
        if (arquivos.none { it.ehMod }) throw ListaInvalidaException("sem mods")
        if (arquivos.distinctBy { it.caminho.lowercase() }.size != arquivos.size) throw ListaInvalidaException("arquivo repetido")

        fun obrigatorio(campo: String) = servidor.texto(campo) ?: throw ListaInvalidaException("sem $campo")
        return Pacote(obrigatorio("version"), obrigatorio("minecraftVersion"), fabric, obrigatorio("address"), arquivos)
    }

    private fun JsonObject.texto(campo: String): String? = this[campo]?.jsonPrimitive?.content

    /** Só caminhos relativos, sem voltar pastas: nada sai da pasta do jogo. */
    fun caminhoSeguro(caminho: String): Boolean =
        caminho.isNotBlank() && caminho.none { it == '\\' || it == ':' || it.code < 32 } &&
            caminho.split('/').none { it.isBlank() || it == "." || it == ".." }

    /** Desfaz só os %XX. O "+" é parte do nome dos arquivos (URLDecoder o trocaria por espaço). */
    private fun decodifica(s: String): String {
        if ('%' !in s) return s
        val fora = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val hex = if (s[i] == '%' && i + 2 < s.length) s.substring(i + 1, i + 3).toIntOrNull(16) else null
            if (hex != null) {
                fora.write(hex)
                i += 3
            } else {
                fora.write(s[i].toString().toByteArray(Charsets.UTF_8))
                i++
            }
        }
        return fora.toString("UTF-8")
    }
}
