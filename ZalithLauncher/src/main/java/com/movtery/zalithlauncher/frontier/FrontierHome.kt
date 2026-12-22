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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.BackgroundCard
import com.movtery.zalithlauncher.ui.components.SimpleAlertDialog
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.TitleTaskFlowDialog
import com.movtery.zalithlauncher.ui.toAndroidString
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

const val URL_DISCORD = "https://discord.gg/HhrEdtKNZd"
const val URL_SITE = "https://loja.redefrontier.com.br"

/** Tela inicial: só o nick e o botão Jogar. As opções avançadas continuam em Ajustes. */
@Composable
fun FrontierHome(
    backStackViewModel: ScreenBackStackViewModel,
    onEntrar: (Version, String) -> Unit,
    onOpenLink: (String) -> Unit,
    modelo: FrontierViewModel = viewModel()
) {
    val estado by modelo.estado.collectAsStateWithLifecycle()
    val online by modelo.online.collectAsStateWithLifecycle()
    val conta by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    var digitado by rememberSaveable { mutableStateOf<String?>(null) }
    val nick = digitado ?: conta?.username.orEmpty()
    val nickCerto = FrontierViewModel.NICK.matches(nick)
    val foco = LocalFocusManager.current

    val jogar = {
        foco.clearFocus()
        modelo.jogar(nick)
    }

    LaunchedEffect(Unit) { modelo.atualizarOnline() }
    LifecycleResumeEffect(Unit) {
        modelo.conferirQueda()
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) {
        modelo.entrar.collect { onEntrar(it.versao, it.endereco) }
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Marca(Modifier.weight(1f).fillMaxHeight())

            BackgroundCard(modifier = Modifier.weight(1f).widthIn(max = 460.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Online(online)
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = nick,
                        onValueChange = { novo ->
                            digitado = novo.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' }.take(16)
                        },
                        label = { Text(stringResource(R.string.cf_nick)) },
                        supportingText = { Text(stringResource(R.string.cf_nick_regra)) },
                        isError = nick.isNotEmpty() && !nickCerto,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { if (nickCerto) jogar() })
                    )
                    Button(
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        enabled = nickCerto && estado is FrontierViewModel.Estado.Parado,
                        onClick = jogar
                    ) {
                        if (estado is FrontierViewModel.Estado.Conferindo) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.cf_conferindo), Modifier.padding(start = 12.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.cf_jogar),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { onOpenLink(URL_DISCORD) }) { Text(stringResource(R.string.cf_ajuda)) }
                        TextButton(onClick = { onOpenLink(URL_SITE) }) { Text(stringResource(R.string.cf_site)) }
                    }
                }
            }
        }
    }

    Avisos(estado, modelo)
}

@Composable
private fun Marca(modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            modifier = Modifier.weight(1f, fill = false).widthIn(max = 260.dp),
            painter = painterResource(R.drawable.cf_mascote),
            contentDescription = null,
            contentScale = ContentScale.Fit
        )
        Text(
            text = "CobbleFrontier",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        //exigido pela licença do Zalith Launcher 2 (GPL-3.0, seção 7): não remover
        Text(
            modifier = Modifier.alpha(0.75f),
            text = stringResource(R.string.cf_nao_oficial) + " · " + BuildConfig.VERSION_NAME,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
        Text(
            modifier = Modifier.alpha(0.75f),
            text = stringResource(R.string.cf_sem_vinculo),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Online(online: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(9.dp)
                .background(if (online != null) Color(0xFF2EE6A0) else MaterialTheme.colorScheme.outline, CircleShape)
        )
        Text(
            text = if (online != null) stringResource(R.string.cf_online, online) else stringResource(R.string.cf_sem_resposta),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun Avisos(estado: FrontierViewModel.Estado, modelo: FrontierViewModel) {
    when (estado) {
        is FrontierViewModel.Estado.Instalando -> {
            val tarefas by estado.tarefas.collectAsStateWithLifecycle()
            if (tarefas.isNotEmpty()) {
                TitleTaskFlowDialog(
                    title = stringResource(R.string.cf_instalando),
                    tasks = tarefas,
                    onCancel = modelo::cancelar
                )
            }
        }

        is FrontierViewModel.Estado.AvisoNick -> SimpleAlertDialog(
            title = stringResource(R.string.cf_nick_original_titulo),
            text = stringResource(R.string.cf_nick_original_texto, estado.nick),
            confirmText = stringResource(R.string.cf_nick_original_continuar),
            dismissText = stringResource(R.string.cf_nick_original_trocar),
            onConfirm = { modelo.jogar(estado.nick, nickAceito = true) },
            onDismiss = modelo::fecharAviso
        )

        is FrontierViewModel.Estado.AvisoDados -> SimpleAlertDialog(
            title = stringResource(R.string.cf_dados_titulo),
            text = stringResource(R.string.cf_dados_texto, formatFileSize(estado.bytes)),
            confirmText = stringResource(R.string.cf_dados_baixar),
            onConfirm = { modelo.jogar(estado.nick, dadosAceitos = true) },
            onDismiss = modelo::fecharAviso
        )

        is FrontierViewModel.Estado.AvisoMemoria -> SimpleAlertDialog(
            title = stringResource(R.string.cf_memoria_titulo),
            text = stringResource(R.string.cf_memoria_texto, formatFileSize(estado.bytes)),
            confirmText = stringResource(R.string.cf_nick_original_continuar),
            onConfirm = { modelo.aceitarMemoria(estado.nick) },
            onDismiss = modelo::fecharAviso
        )

        is FrontierViewModel.Estado.AvisoQueda -> SimpleAlertDialog(
            title = stringResource(R.string.cf_queda_titulo),
            text = stringResource(R.string.cf_queda_texto),
            confirmText = stringResource(R.string.cf_queda_trocar),
            dismissText = stringResource(R.string.cf_queda_manter),
            onConfirm = modelo::trocarModoGrafico,
            onDismiss = modelo::fecharAviso
        )

        is FrontierViewModel.Estado.Erro -> SimpleAlertDialog(
            title = stringResource(R.string.cf_erro_titulo),
            text = estado.texto.toAndroidString(LocalContext.current),
            onDismiss = modelo::fecharAviso
        )

        else -> {}
    }
}
