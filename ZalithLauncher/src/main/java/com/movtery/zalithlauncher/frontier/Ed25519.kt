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

import java.math.BigInteger
import java.security.MessageDigest

/**
 * Conferência de assinatura Ed25519 (RFC 8032) sem depender do sistema:
 * o Android só traz isso pronto a partir da versão 13. Aqui só se confere, nunca se assina,
 * então não há segredo em jogo e o cálculo não precisa ser em tempo constante.
 */
object Ed25519 {
    private val DOIS = BigInteger.valueOf(2)
    private val P = DOIS.pow(255) - BigInteger.valueOf(19)
    private val L = DOIS.pow(252) + BigInteger("27742317777372353535851937790883648493")
    private val D = (BigInteger.valueOf(-121665) * BigInteger.valueOf(121666).modInverse(P)).mod(P)
    private val RAIZ_M1 = DOIS.modPow((P - BigInteger.ONE) / BigInteger.valueOf(4), P)

    /** Ponto em coordenadas estendidas (X:Y:Z:T) */
    private class Ponto(val x: BigInteger, val y: BigInteger, val z: BigInteger, val t: BigInteger)

    private val NEUTRO = Ponto(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)
    private val BASE = run {
        val y = (BigInteger.valueOf(4) * BigInteger.valueOf(5).modInverse(P)).mod(P)
        val x = recuperaX(y, false) ?: error("ponto base")
        Ponto(x, y, BigInteger.ONE, (x * y).mod(P))
    }

    private fun recuperaX(y: BigInteger, impar: Boolean): BigInteger? {
        val y2 = (y * y).mod(P)
        val x2 = ((y2 - BigInteger.ONE) * (D * y2 + BigInteger.ONE).modInverse(P)).mod(P)
        if (x2.signum() == 0) return if (impar) null else BigInteger.ZERO
        var x = x2.modPow((P + BigInteger.valueOf(3)) / BigInteger.valueOf(8), P)
        if ((x * x - x2).mod(P).signum() != 0) x = (x * RAIZ_M1).mod(P)
        if ((x * x - x2).mod(P).signum() != 0) return null
        return if (x.testBit(0) != impar) P - x else x
    }

    private fun soma(a: Ponto, b: Ponto): Ponto {
        val aa = ((a.y - a.x) * (b.y - b.x)).mod(P)
        val bb = ((a.y + a.x) * (b.y + b.x)).mod(P)
        val cc = (DOIS * a.t * b.t * D).mod(P)
        val dd = (DOIS * a.z * b.z).mod(P)
        val e = bb - aa
        val f = dd - cc
        val g = dd + cc
        val h = bb + aa
        return Ponto((e * f).mod(P), (g * h).mod(P), (f * g).mod(P), (e * h).mod(P))
    }

    private fun vezes(n: BigInteger, p: Ponto): Ponto {
        var r = NEUTRO
        for (i in n.bitLength() - 1 downTo 0) {
            r = soma(r, r)
            if (n.testBit(i)) r = soma(r, p)
        }
        return r
    }

    private fun iguais(a: Ponto, b: Ponto) =
        (a.x * b.z - b.x * a.z).mod(P).signum() == 0 && (a.y * b.z - b.y * a.z).mod(P).signum() == 0

    /** Número em little-endian */
    private fun numero(b: ByteArray) = BigInteger(1, b.reversedArray())

    private fun ponto(b: ByteArray): Ponto? {
        val impar = b[31].toInt() and 0x80 != 0
        val c = b.copyOf().also { it[31] = (it[31].toInt() and 0x7F).toByte() }
        val y = numero(c)
        if (y >= P) return null
        val x = recuperaX(y, impar) ?: return null
        return Ponto(x, y, BigInteger.ONE, (x * y).mod(P))
    }

    fun confere(chavePublica: ByteArray, mensagem: ByteArray, assinatura: ByteArray): Boolean {
        if (chavePublica.size != 32 || assinatura.size != 64) return false
        val rBytes = assinatura.copyOfRange(0, 32)
        val a = ponto(chavePublica) ?: return false
        val r = ponto(rBytes) ?: return false
        val s = numero(assinatura.copyOfRange(32, 64))
        if (s >= L) return false
        val k = numero(MessageDigest.getInstance("SHA-512").run {
            update(rBytes)
            update(chavePublica)
            digest(mensagem)
        }).mod(L)
        return iguais(vezes(s, BASE), soma(r, vezes(k, a)))
    }
}
