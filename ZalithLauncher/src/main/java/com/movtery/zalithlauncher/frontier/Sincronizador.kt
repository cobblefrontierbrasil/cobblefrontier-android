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

import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * Deixa a pasta do jogo igual à lista assinada, sem mexer no que é da pessoa:
 * - mod: baixa se faltar ou estiver diferente;
 * - configuração e pacote de textura: baixa só se faltar;
 * - mod que saiu da lista: apaga, mas só se foi este app que o instalou.
 */
class Sincronizador(private val pastaDoJogo: File) {
    private val registro = File(pastaDoJogo, ".cobblefrontier-mods.txt")

    class Plano(val baixar: List<ArquivoPacote>, val apagar: List<File>) {
        val bytes: Long get() = baixar.sumOf { it.tamanho }
        val vazio: Boolean get() = baixar.isEmpty() && apagar.isEmpty()
    }

    /** @param conferido chamado a cada arquivo conferido (quantos, total) */
    fun planejar(pacote: Pacote, conferido: (Int, Int) -> Unit = { _, _ -> }): Plano {
        val baixar = pacote.arquivos.filterIndexed { i, a ->
            conferido(i + 1, pacote.arquivos.size)
            !emDia(a)
        }
        val atuais = pacote.arquivos.mapTo(HashSet()) { it.caminho }
        val apagar = instalados()
            .filter { it !in atuais && it.startsWith("mods/") && Distribuicao.caminhoSeguro(it) }
            .map { File(pastaDoJogo, it) }
            .filter { it.isFile }
        return Plano(baixar, apagar)
    }

    private fun emDia(a: ArquivoPacote): Boolean {
        val arquivo = File(pastaDoJogo, a.caminho)
        if (!arquivo.isFile) return false
        val md5 = a.md5 ?: return true
        return arquivo.length() == a.tamanho && md5(arquivo) == md5
    }

    /** Onde o download é gravado antes de ser conferido. */
    fun temporario(a: ArquivoPacote) = File(pastaDoJogo, a.caminho + ".baixando")

    /** Confere o que foi baixado e só então põe no lugar. */
    fun concluir(a: ArquivoPacote) {
        val temp = temporario(a)
        val certo = temp.length() == a.tamanho && (a.md5 == null || md5(temp) == a.md5)
        if (!certo) {
            temp.delete()
            throw IOException("Arquivo baixado com defeito: ${a.caminho}")
        }
        val destino = File(pastaDoJogo, a.caminho)
        if (destino.exists() && !destino.delete()) throw IOException("Não deu para trocar ${a.caminho}")
        if (!temp.renameTo(destino)) throw IOException("Não deu para gravar ${a.caminho}")
    }

    /**
     * Anota os mods que são nossos antes de baixar. Junta com os anteriores: se o download
     * parar no meio, os mods antigos continuam anotados e saem na próxima vez.
     */
    fun anotarInicio(pacote: Pacote) = gravar(instalados() + mods(pacote))

    /** Apaga os mods que saíram da lista e anota só os atuais. */
    fun terminar(pacote: Pacote, plano: Plano) {
        plano.apagar.forEach { if (!it.delete() && it.exists()) throw IOException("Não deu para apagar ${it.name}") }
        gravar(mods(pacote))
    }

    private fun mods(pacote: Pacote) = pacote.arquivos.filter { it.ehMod }.mapTo(LinkedHashSet()) { it.caminho }

    private fun instalados(): Set<String> =
        if (registro.isFile) registro.readLines().filterTo(LinkedHashSet()) { it.isNotBlank() } else emptySet()

    private fun gravar(caminhos: Set<String>) {
        pastaDoJogo.mkdirs()
        registro.writeText(caminhos.joinToString("\n"))
    }

    companion object {
        fun md5(arquivo: File): String {
            val conta = MessageDigest.getInstance("MD5")
            arquivo.inputStream().use { entrada ->
                val pedaco = ByteArray(1 shl 16)
                while (true) {
                    val lidos = entrada.read(pedaco)
                    if (lidos < 0) break
                    conta.update(pedaco, 0, lidos)
                }
            }
            return conta.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
