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

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.isMicrosoftAccount
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.SimpleAlertDialog
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.elements.TitleTaskFlowDialog
import com.movtery.zalithlauncher.ui.toAndroidString
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlinx.coroutines.delay

const val URL_DISCORD = "https://discord.gg/HhrEdtKNZd"
const val URL_SITE = "https://loja.redefrontier.com.br"

private val Vermelho = Color(0xFFFF3150)
private val Verde = Color(0xFF2EE6A0)
private val Suave = Color(0xFFB9C5E2)
private val Cartao = Brush.linearGradient(listOf(Color(0xE6182648), Color(0xE60B1122)))
private val Borda = Brush.linearGradient(listOf(Color(0xFF4FA8E8), Color(0x66FFFFFF), Color(0xFFFF5A74)))

/** Tela inicial, com a mesma cara do launcher de PC: fundo do servidor, conta, novidades e o botão Jogar. */
@Composable
fun FrontierHome(
    backStackViewModel: ScreenBackStackViewModel,
    onEntrar: (Version, String) -> Unit,
    onOpenLink: (String) -> Unit,
    onAjustes: () -> Unit,
    onMicrosoft: () -> Unit,
    modelo: FrontierViewModel = viewModel()
) {
    val estado by modelo.estado.collectAsStateWithLifecycle()
    val online by modelo.online.collectAsStateWithLifecycle()
    val novidade by modelo.novidade.collectAsStateWithLifecycle()
    val conta by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    var entrando by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        modelo.atualizarOnline()
        modelo.buscarNovidade()
    }
    LifecycleResumeEffect(Unit) {
        modelo.conferirQueda()
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) {
        modelo.entrar.collect {
            entrando = false
            onEntrar(it.versao, it.endereco)
        }
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        Box(Modifier.fillMaxSize().background(Color(0xFF070B16))) {
            Fundo()
            //sem conta ainda, a pergunta já aparece; depois, só ao tocar na conta
            val perguntar = entrando || conta == null
            if (!perguntar) Box(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
                Marca(Modifier.align(Alignment.TopStart))
                Column(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        conta?.let { Conta(it) { entrando = true } }
                        BotaoRedondo(R.drawable.ic_settings_filled, stringResource(R.string.generic_setting), onAjustes)
                    }
                    BotaoRedondo(R.drawable.ic_chat_info, stringResource(R.string.cf_ajuda)) { onOpenLink(URL_DISCORD) }
                    BotaoRedondo(R.drawable.ic_public, stringResource(R.string.cf_site)) { onOpenLink(URL_SITE) }
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).widthIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    novidade?.let { Novidades(it) }
                    Licenca()
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Online(online)
                    BotaoJogar(
                        conferindo = estado is FrontierViewModel.Estado.Conferindo,
                        ativo = estado is FrontierViewModel.Estado.Parado
                    ) { conta?.let { modelo.jogar(it.username) } }
                }
            }
            AnimatedVisibility(visible = perguntar, enter = fadeIn() + scaleIn(initialScale = 0.96f), exit = fadeOut()) {
                Entrada(
                    conta = conta,
                    ocupado = estado !is FrontierViewModel.Estado.Parado,
                    onJogar = { nick -> modelo.jogar(nick) },
                    onMicrosoft = onMicrosoft,
                    onFechar = if (conta != null) ({ entrando = false }) else null
                )
            }
        }
    }
    //escolheu o nick e o jogo está sendo preparado: a tela inicial volta por trás dos avisos
    LaunchedEffect(estado) {
        if (estado is FrontierViewModel.Estado.Instalando) entrando = false
    }

    Avisos(estado, modelo)
}

@Composable
private fun Fundo() {
    val fotos = remember {
        listOf(R.drawable.cf_fundo_1, R.drawable.cf_fundo_2, R.drawable.cf_fundo_3, R.drawable.cf_fundo_4)
    }
    var atual by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(12_000)
            atual = (atual + 1) % fotos.size
        }
    }
    val zoom by rememberInfiniteTransition(label = "fundo").animateFloat(
        initialValue = 1.02f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom"
    )
    Crossfade(targetState = atual, animationSpec = tween(1600), label = "foto") { n ->
        Image(
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom },
            painter = painterResource(fotos[n]),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
    }
    //escurece onde fica o texto, para ler bem em qualquer foto
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x40070B16))
            .background(Brush.verticalGradient(0f to Color(0xB3070B16), 0.4f to Color.Transparent, 1f to Color(0xE6070B16)))
    )
}

@Composable
private fun Marca(modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(
            modifier = Modifier.height(62.dp),
            painter = painterResource(R.drawable.cf_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit
        )
        val estilo = TextStyle(
            fontSize = 27.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.6).sp,
            shadow = Shadow(Color(0xCC000000), blurRadius = 14f)
        )
        Column {
            Text("Cobble", color = Color.White, style = estilo)
            Text("Frontier", color = Color(0xFFFF4A66), style = estilo)
        }
    }
}

/** Exigido pela licença do Zalith Launcher 2 (GPL-3.0, seção 7): não remover. */
@Composable
private fun Licenca() {
    Text(
        text = stringResource(R.string.cf_nao_oficial) + " · " + BuildConfig.VERSION_NAME + "\n" + stringResource(R.string.cf_sem_vinculo),
        color = Suave,
        fontSize = 10.sp,
        lineHeight = 13.sp
    )
}

@Composable
private fun Conta(conta: Account, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Cartao)
            .border(1.5.dp, Borda, CircleShape)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PlayerFace(modifier = Modifier.clip(RoundedCornerShape(10.dp)), account = conta, avatarSize = 34.dp)
        Column {
            Text(conta.username, color = Color.White, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = stringResource(if (conta.isMicrosoftAccount()) R.string.cf_conta_original else R.string.cf_conta_nick),
                color = Suave,
                fontSize = 11.sp,
                lineHeight = 13.sp
            )
        }
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(R.drawable.ic_keyboard_arrow_down),
            contentDescription = stringResource(R.string.cf_trocar_conta),
            tint = Suave
        )
    }
}

@Composable
private fun BotaoRedondo(@DrawableRes icone: Int, descricao: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Cartao)
            .border(1.5.dp, Borda, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icone), descricao, Modifier.size(22.dp), tint = Color.White)
    }
}

@Composable
private fun Novidades(novidade: Novidade) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Cartao)
            .border(1.5.dp, Borda, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(stringResource(R.string.cf_novidades), color = Suave, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(
            novidade.titulo, color = Color(0xFFFFD35C), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(novidade.texto, color = Color(0xFFDCE4F8), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Online(online: Int?) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Cartao)
            .border(1.5.dp, Borda, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(9.dp).background(if (online != null) Verde else Color(0xFF66769E), CircleShape))
        Text(
            text = if (online != null) stringResource(R.string.cf_online, online) else stringResource(R.string.cf_sem_resposta),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BotaoJogar(conferindo: Boolean, ativo: Boolean, onClick: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    val forma = RoundedCornerShape(20.dp)
    //a base escura faz o relevo; ao apertar, o botão desce até ela
    Box(Modifier.width(230.dp).height(72.dp)) {
        Box(Modifier.fillMaxWidth().height(66.dp).offset(y = 6.dp).shadow(14.dp, forma, ambientColor = Vermelho, spotColor = Vermelho).background(Color(0xFF8E1029), forma))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .offset(y = if (apertado) 5.dp else 0.dp)
                .clip(forma)
                .background(Brush.verticalGradient(listOf(Color(0xFFFF6E84), Vermelho, Color(0xFFE01F40))))
                .border(1.5.dp, Color(0x66FFFFFF), forma)
                .clickable(interactionSource = toque, indication = null, enabled = ativo, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (conferindo) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 3.dp)
                Text(stringResource(R.string.cf_conferindo), Modifier.padding(start = 12.dp), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(painterResource(R.drawable.ic_play_arrow_filled), null, Modifier.size(34.dp), tint = Color.White)
                Text(
                    text = stringResource(R.string.cf_jogar),
                    modifier = Modifier.padding(start = 6.dp),
                    color = Color.White,
                    style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Black, shadow = Shadow(Color(0x66000000), blurRadius = 8f))
                )
            }
        }
    }
}

/** Escolha da conta: nick e senha do servidor, ou conta original. */
@Composable
private fun Entrada(
    conta: Account?,
    ocupado: Boolean,
    onJogar: (String) -> Unit,
    onMicrosoft: () -> Unit,
    onFechar: (() -> Unit)?
) {
    var digitado by rememberSaveable { mutableStateOf<String?>(null) }
    var original by rememberSaveable { mutableStateOf(false) }
    val nick = digitado ?: conta?.takeUnless { it.isMicrosoftAccount() }?.username.orEmpty()
    val nickCerto = FrontierViewModel.NICK.matches(nick)
    val foco = LocalFocusManager.current
    val jogar = {
        foco.clearFocus()
        onJogar(nick)
    }

    Box(Modifier.fillMaxSize().background(Color(0x99070B16)).imePadding().padding(horizontal = 22.dp, vertical = 10.dp)) {
        Marca(Modifier.align(Alignment.TopStart))
        Box(Modifier.align(Alignment.BottomStart).widthIn(max = 260.dp)) { Licenca() }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .widthIn(max = 430.dp)
                .fillMaxWidth(0.56f)
                .clip(RoundedCornerShape(22.dp))
                .background(Cartao)
                .border(1.5.dp, Borda, RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.cf_entrar_titulo), Modifier.weight(1f),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black
                )
                if (onFechar != null) TextButton(onClick = onFechar) { Text(stringResource(R.string.generic_cancel)) }
            }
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
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(onGo = { if (nickCerto && !ocupado) jogar() })
            )
            Button(
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                enabled = nickCerto && !ocupado,
                onClick = jogar
            ) { Text(stringResource(if (ocupado) R.string.cf_conferindo else R.string.cf_jogar), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            HorizontalDivider(color = Color(0x33FFFFFF))
            if (temMicrosoft) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !ocupado,
                    onClick = onMicrosoft
                ) {
                    Icon(painterResource(R.drawable.ic_login), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cf_microsoft))
                }
            } else {
                TextButton(onClick = { original = !original }) { Text(stringResource(R.string.cf_original_pergunta)) }
                if (original) Text(stringResource(R.string.cf_original_como), color = Color(0xFFDCE4F8), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** O botão só existe quando o aplicativo está registrado na Microsoft (variável OAUTH_CLIENT_ID ao montar). */
private val temMicrosoft = com.movtery.zalithlauncher.BuildKeys.OAUTH_CLIENT_ID.isNotBlank()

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
