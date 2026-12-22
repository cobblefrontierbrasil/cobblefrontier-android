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

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TaskFlowExecutor
import com.movtery.zalithlauncher.coroutine.TitledTask
import com.movtery.zalithlauncher.coroutine.addTask
import com.movtery.zalithlauncher.coroutine.buildPhase
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountType
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.isMicrosoftAccount
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersion
import com.movtery.zalithlauncher.game.download.engine.DownloadEngine
import com.movtery.zalithlauncher.game.download.engine.DownloadRequest
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.path.getGameHome
import com.movtery.zalithlauncher.game.path.getVersionsHome
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionConfig
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.version.multiplayer.pingServer
import com.movtery.zalithlauncher.game.version.multiplayer.resolve
import com.movtery.zalithlauncher.keepalive.TaskKeepAlive
import com.movtery.zalithlauncher.ui.AndroidStringText
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.network.ServerAddress
import com.movtery.zalithlauncher.utils.network.fetchStringFromUrl
import com.movtery.zalithlauncher.utils.network.isUsingMobileData
import com.movtery.zalithlauncher.utils.network.withSpeedReport
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import com.movtery.zalithlauncher.utils.string.getMessageOrToString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "FrontierViewModel"

/** Leva a pessoa do nick até dentro do servidor: confere a lista assinada, instala, atualiza e abre o jogo. */
class FrontierViewModel(private val app: Application) : AndroidViewModel(app) {
    sealed interface Estado {
        data object Parado : Estado
        data object Conferindo : Estado
        data class Instalando(val tarefas: StateFlow<List<TitledTask>>) : Estado
        /** O nick é de uma conta original: a 1ª conexão falha, então avisamos antes. */
        data class AvisoNick(val nick: String) : Estado
        /** Vai baixar bastante coisa pelos dados móveis. */
        data class AvisoDados(val nick: String, val bytes: Long) : Estado
        /** Celular com pouca memória: o jogo pode fechar sozinho. */
        data class AvisoMemoria(val nick: String, val bytes: Long) : Estado
        /** O jogo aberto por último fechou antes da hora. */
        data object AvisoQueda : Estado
        data class Erro(val texto: AndroidStringText) : Estado
    }

    class Entrada(val versao: Version, val endereco: String)

    private val _estado = MutableStateFlow<Estado>(Estado.Parado)
    val estado = _estado.asStateFlow()

    private val _online = MutableStateFlow<Int?>(null)
    /** Jogadores online; nulo enquanto o servidor não responde. */
    val online = _online.asStateFlow()

    private val _novidade = MutableStateFlow<Novidade?>(null)
    /** A novidade mais recente, a mesma do launcher de PC; nula se não deu para buscar. */
    val novidade = _novidade.asStateFlow()

    fun buscarNovidade() {
        if (_novidade.value != null) return
        viewModelScope.launch {
            _novidade.value = runCatching { Novidade.ler(fetchStringFromUrl(NOVIDADES)) }
                .getOrElse { if (it is CancellationException) throw it else null }
        }
    }

    private val _entrar = Channel<Entrada>(Channel.CONFLATED)
    val entrar = _entrar.receiveAsFlow()

    private val prefs = app.getSharedPreferences("cobblefrontier", Context.MODE_PRIVATE)
    private var trabalho: Job? = null

    fun fecharAviso() {
        _estado.value = Estado.Parado
    }

    fun cancelar() {
        trabalho?.cancel()
        trabalho = null
        _estado.value = Estado.Parado
    }

    fun conferirQueda() {
        if (_estado.value == Estado.Parado && Aparelho.caiu(app)) _estado.value = Estado.AvisoQueda
    }

    fun trocarModoGrafico() {
        Aparelho.trocarModoGrafico()
        _estado.value = Estado.Parado
    }

    fun aceitarMemoria(nick: String) {
        prefs.edit().putBoolean(MEMORIA_AVISADA, true).apply()
        jogar(nick)
    }

    fun atualizarOnline() {
        viewModelScope.launch {
            _online.value = runCatching {
                pingServer(ServerAddress.parse(ENDERECO).resolve(), timeoutMillis = 6000).status.players.online
            }.getOrElse { if (it is CancellationException) throw it else null }
        }
    }

    fun jogar(nick: String, nickAceito: Boolean = false, dadosAceitos: Boolean = false) {
        if (trabalho?.isActive == true || !NICK.matches(nick)) return
        _estado.value = Estado.Conferindo
        trabalho = viewModelScope.launch(Dispatchers.IO) {
            TaskKeepAlive.acquire()
            try {
                preparar(nick, nickAceito, dadosAceitos)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                mostrarErro(e)
            } finally {
                TaskKeepAlive.release()
            }
        }
    }

    private suspend fun preparar(nick: String, nickAceito: Boolean, dadosAceitos: Boolean) {
        if (Aparelho.memoriaCurta(Aparelho.memoriaMb(app)) && !prefs.getBoolean(MEMORIA_AVISADA, false)) {
            _estado.value = Estado.AvisoMemoria(nick, getTotalMemory(app))
            return
        }
        //já entrou com a Microsoft: a conta em uso continua, sem aviso de nick
        val original = AccountsManager.currentAccountFlow.value?.let { it.isMicrosoftAccount() && it.username == nick } == true
        if (original) Unit
        else if (nickAceito) lembrarNick(nick)
        else if (!nickLembrado(nick) && contaOriginal(nick)) {
            _estado.value = Estado.AvisoNick(nick)
            return
        }

        val pacote = baixarLista()
        val pasta = File(getVersionsHome(getGameHome()), VERSAO)
        val base = "${pacote.minecraft} ${pacote.fabric}"
        val jogoInstalado = VersionsManager.isVersionExists(VERSAO, checkJson = true)
        val baseEmDia = jogoInstalado && marcaBase(pasta).let { it.isFile && it.readText() == base }

        val sincronizador = Sincronizador(pasta)
        val plano = sincronizador.planejar(pacote)
        val baixar = plano.bytes + if (jogoInstalado) 0L else TAMANHO_DO_JOGO

        val livre = File(getGameHome()).apply { mkdirs() }.usableSpace
        if (livre < baixar + FOLGA) {
            _estado.value = Estado.Erro(androidText(R.string.cf_erro_espaco, formatFileSize(baixar + FOLGA), formatFileSize(livre)))
            return
        }
        if (!dadosAceitos && baixar > LIMITE_DADOS && isUsingMobileData(app)) {
            _estado.value = Estado.AvisoDados(nick, baixar)
            return
        }

        if (!baseEmDia || !plano.vazio) {
            val executor = TaskFlowExecutor(viewModelScope)
            if (!baseEmDia) executor.addPhases(fasesDoJogo(pacote, jogoInstalado))
            executor.addPhase(buildPhase {
                addTask(
                    title = androidText(R.string.cf_tarefa_modpack, pacote.versao),
                    icon = R.drawable.ic_download_2_filled,
                    dispatcher = Dispatchers.IO
                ) { tarefa ->
                    //o jogo já está instalado aqui: se os mods falharem, não baixa o jogo de novo
                    marcaBase(pasta).writeText(base)
                    baixarPacote(tarefa, sincronizador, pacote)
                }
            })
            _estado.value = Estado.Instalando(executor.tasksFlow)

            var erro: Throwable? = null
            var cancelado = false
            executor.executePhases(onError = { erro = it }, onCancel = { cancelado = true })
            erro?.let { throw it }
            if (cancelado) {
                _estado.value = Estado.Parado
                return
            }
        }

        if (!original) escolherConta(nick)
        val versao = VersionsManager.loadVersion(getGameHome(), VERSAO)?.takeIf { it.isValid() }
            ?: throw ListaInvalidaException("instalação incompleta")
        VersionsManager.refresh(TAG, VERSAO)
        PerfilCelular.aplicar(app, pasta)
        _estado.value = Estado.Parado
        Aparelho.abriu(app)
        _entrar.send(Entrada(versao, pacote.endereco))
    }

    private suspend fun baixarLista(): Pacote {
        val texto = fetchStringFromUrl(Distribuicao.URL_LISTA)
        val assinatura = try {
            Base64.getDecoder().decode(fetchStringFromUrl(Distribuicao.URL_LISTA + ".sig").trim())
        } catch (_: IllegalArgumentException) {
            throw AssinaturaInvalidaException()
        }
        return Distribuicao.ler(texto, assinatura)
    }

    /** Minecraft + Fabric. Se já houver um instalado com outra versão, troca sem mexer nos mods e configurações. */
    private suspend fun fasesDoJogo(pacote: Pacote, jaInstalado: Boolean): List<TaskFlowExecutor.TaskPhase> {
        val instalador = GameInstaller(
            context = app,
            info = GameDownloadInfo(
                gameVersion = pacote.minecraft,
                customVersionName = VERSAO,
                fabric = FabricVersion(inherit = pacote.minecraft, version = pacote.fabric, stable = true)
            ),
            scope = viewModelScope
        )
        if (jaInstalado) return instalador.getModifyTaskPhase()
        return instalador.getTaskPhase(createIsolation = false) { pasta ->
            VersionConfig.createIsolation(pasta).apply { versionSummary = "CobbleFrontier" }.save()
        }
    }

    private suspend fun baixarPacote(
        tarefa: com.movtery.zalithlauncher.coroutine.Task,
        sincronizador: Sincronizador,
        pacote: Pacote
    ) {
        //confere de novo: o jogo acabou de ser instalado nesta pasta
        val plano = sincronizador.planejar(pacote)
        sincronizador.anotarInicio(pacote)
        val total = plano.bytes.coerceAtLeast(1L)
        val feito = AtomicLong(0L)
        val vagas = Semaphore(DOWNLOADS_JUNTOS)
        withSpeedReport(
            onSpeedReport = { tarefa.updateSpeed(it) },
            onClear = { tarefa.clearSpeed() }
        ) { contar ->
            coroutineScope {
                plano.baixar.forEach { arquivo ->
                    launch {
                        vagas.withPermit {
                            baixar(sincronizador, arquivo) { bytes ->
                                contar(bytes)
                                val agora = feito.addAndGet(bytes)
                                tarefa.updateProgress(agora.toFloat() / total)
                                tarefa.updateMessage(
                                    androidText(R.string.cf_tarefa_progresso, formatFileSize(agora), formatFileSize(total))
                                )
                            }
                        }
                    }
                }
            }
        }
        sincronizador.terminar(pacote, plano)
    }

    private suspend fun baixar(sincronizador: Sincronizador, arquivo: ArquivoPacote, contar: (Long) -> Unit) {
        val temp = sincronizador.temporario(arquivo)
        temp.parentFile?.mkdirs()
        if (arquivo.tamanho == 0L) {
            temp.writeBytes(ByteArray(0))
        } else {
            temp.delete()
            //sem o limite de 5 minutos por arquivo do app original: o Cobblemon tem 140 MB e a internet pode ser lenta
            DownloadEngine.download(
                DownloadRequest(listOf(arquivo.url), temp, expectedSize = arquivo.tamanho),
                sizeCallback = contar
            )
        }
        sincronizador.concluir(arquivo)
    }

    private suspend fun escolherConta(nick: String) {
        val conta = AccountsManager.accountsFlow.value.firstOrNull {
            it.accountType == AccountType.LOCAL.tag && it.username == nick
        } ?: Account(username = nick, accountType = AccountType.LOCAL.tag)
        //grava e já deixa como a conta em uso
        AccountsManager.suspendSaveAccount(conta)
    }

    private fun mostrarErro(e: Throwable) {
        Logger.warning(TAG, "Não deu para preparar o jogo", e)
        _estado.value = Estado.Erro(
            when (e) {
                is AssinaturaInvalidaException -> androidText(R.string.cf_erro_assinatura)
                is java.io.IOException, is java.util.concurrent.TimeoutException ->
                    androidText(R.string.cf_erro_rede, e.getMessageOrToString())
                else -> androidText(R.string.cf_erro_outro, e.getMessageOrToString())
            }
        )
    }

    //nick de conta original

    private fun nickLembrado(nick: String) =
        prefs.getStringSet(NICKS_AVISADOS, null)?.contains(nick.lowercase()) == true

    private fun lembrarNick(nick: String) {
        val antes = prefs.getStringSet(NICKS_AVISADOS, null).orEmpty()
        prefs.edit().putStringSet(NICKS_AVISADOS, antes + nick.lowercase()).apply()
    }

    /** Sem resposta da Mojang não há aviso: a consulta nunca impede ninguém de jogar. */
    private suspend fun contaOriginal(nick: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conexao = URL("https://api.mojang.com/users/profiles/minecraft/$nick").openConnection() as HttpURLConnection
            try {
                conexao.connectTimeout = 3000
                conexao.readTimeout = 3000
                conexao.responseCode == HttpURLConnection.HTTP_OK
            } finally {
                conexao.disconnect()
            }
        }.getOrDefault(false)
    }

    private fun marcaBase(pasta: File) = File(pasta, ".cobblefrontier-base.txt")

    companion object {
        val NICK = Regex("[A-Za-z0-9_]{3,16}")
        const val VERSAO = "CobbleFrontier"
        private const val ENDERECO = "jogar.redefrontier.com.br:25565"
        private const val NOVIDADES = "https://loja.redefrontier.com.br/baixar/launcher/novidades.xml"
        private const val NICKS_AVISADOS = "nicks_avisados"
        private const val MEMORIA_AVISADA = "memoria_avisada"
        private const val DOWNLOADS_JUNTOS = 4
        /** Minecraft 1.21.1 com sons, texturas e Fabric (estimativa, só para avisar antes) */
        private const val TAMANHO_DO_JOGO = 900L * 1024 * 1024
        private const val FOLGA = 300L * 1024 * 1024
        private const val LIMITE_DADOS = 20L * 1024 * 1024
    }
}
