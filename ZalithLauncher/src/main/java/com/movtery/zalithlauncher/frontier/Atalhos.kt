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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.layer_controller.ControlEditorLayer
import com.movtery.layer_controller.data.ButtonPosition
import com.movtery.layer_controller.data.ButtonSize
import com.movtery.layer_controller.data.NormalData
import com.movtery.layer_controller.data.VisibilityType
import com.movtery.layer_controller.data.lang.LocalizedString
import com.movtery.layer_controller.data.lang.TranslatableString
import com.movtery.layer_controller.event.ClickEvent
import com.movtery.layer_controller.layout.ControlLayer
import com.movtery.layer_controller.layout.Desenho
import com.movtery.layer_controller.layout.loadLayoutFromFile
import com.movtery.layer_controller.observable.ObservableControlLayer
import com.movtery.layer_controller.observable.ObservableControlLayout
import com.movtery.layer_controller.observable.ObservableJoystickData
import com.movtery.layer_controller.observable.ObservableNormalData
import com.movtery.layer_controller.observable.ObservableTextData
import com.movtery.layer_controller.observable.ObservableWidget
import com.movtery.layer_controller.utils.saveToFile
import com.movtery.layer_controller.utils.snap.SnapMode
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.context.copyAssetFile
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

/** Um atalho pronto: a pessoa escolhe o que quer fazer, sem precisar saber qual é a tecla. */
private class Pronto(val desenho: String?, val pt: String, val en: String, val es: String, val evento: ClickEvent) {
    fun nome(locale: Locale) = when (locale.language) {
        "pt" -> pt
        "es" -> es
        else -> en
    }
}

private fun acao(desenho: String, pt: String, en: String, es: String, acao: String, tecla: String) =
    Pronto(desenho, pt, en, es, ClickEvent(ClickEvent.Type.Key, "cf:$acao|GLFW_KEY_$tecla"))

private fun comando(desenho: String, pt: String, en: String, es: String, texto: String) =
    Pronto(desenho, pt, en, es, ClickEvent(ClickEvent.Type.SendText, texto))

private val POKEMON = listOf(
    acao("pokebola", "Poké", "Poké", "Poké", "key.cobblemon.throwpartypokemon", "R"),
    acao("time", "Time", "Team", "Equipo", "key.cobblemon.summary", "M"),
    acao("cima", "Subir", "Up", "Subir", "key.cobblemon.upshiftparty", "UP"),
    acao("baixo", "Descer", "Down", "Bajar", "key.cobblemon.downshiftparty", "DOWN"),
    acao("olho", "Ver time", "Party", "Ver equipo", "key.cobblemon.hideparty", "O"),
    acao("mira", "Olhar", "Look", "Mirar", "key.cobblemon.ridingfreelook", "LEFT_ALT"),
    acao("sim", "Aceitar", "Accept", "Aceptar", "key.cobblemonraiddens.accept", "Y"),
    acao("fechar", "Recusar", "Decline", "Rechazar", "key.cobblemonraiddens.deny", "N")
)

private val JOGO = listOf(
    acao("celular", "Celular", "Phone", "Celular", "key.cobblefrontier.celular", "P"),
    acao("livro", "Diário", "Quests", "Diario", "key.cobblefrontier.diario", "J"),
    acao("mapa", "Mapa", "Map", "Mapa", "gui.xaero_open_map", "HOME"),
    acao("bandeira", "Marcar", "Mark", "Marcar", "gui.xaero_new_waypoint", "PAGE_UP"),
    acao("mochila", "Mochila", "Pack", "Mochila", "key.travelersbackpack.inventory", "B"),
    acao("bolsa", "Itens", "Items", "Objetos", "key.inventory", "E"),
    acao("microfone", "Microfone", "Mic", "Micrófono", "key.mute_microphone", "END"),
    acao("online", "Voz", "Voice", "Voz", "key.voice_chat", "INSERT"),
    acao("chat", "Chat", "Chat", "Chat", "key.chat", "T"),
    acao("online", "Online", "Players", "Online", "key.playerlist", "TAB"),
    acao("soltar", "Soltar", "Drop", "Soltar", "key.drop", "Q"),
    acao("trocar", "Mão", "Hand", "Mano", "key.swapOffhand", "F"),
    acao("camera", "Câmera", "Camera", "Cámara", "key.togglePerspective", "F5"),
    acao("correr", "Correr", "Run", "Correr", "key.sprint", "LEFT_CONTROL"),
    acao("bolsa", "Acessórios", "Gear", "Accesorios", "accessories.key.open_accessories_screen", "H"),
    Pronto("olho", "Sem painel", "No HUD", "Sin panel", ClickEvent(ClickEvent.Type.Key, "GLFW_KEY_F1")),
    Pronto("teclado", "Teclado", "Keys", "Teclado", ClickEvent(ClickEvent.Type.LauncherEvent, "launcher.event.switch_ime"))
)

private val COMANDOS = listOf(
    comando("comando", "Cidade", "City", "Ciudad", "/spawn"),
    comando("comando", "Casa", "Home", "Casa", "/home"),
    comando("comando", "GTS", "GTS", "GTS", "/gts"),
    comando("comando", "Lobby", "Lobby", "Lobby", "/lobby")
)

private val TECLAS: List<Pair<String, String>> =
    ('A'..'Z').map { "$it" to "GLFW_KEY_$it" } + ('0'..'9').map { "$it" to "GLFW_KEY_$it" } +
            (1..12).map { "F$it" to "GLFW_KEY_F$it" } +
            listOf("Shift" to "GLFW_KEY_LEFT_SHIFT", "Ctrl" to "GLFW_KEY_LEFT_CONTROL", "Alt" to "GLFW_KEY_LEFT_ALT", "Tab" to "GLFW_KEY_TAB", "Enter" to "GLFW_KEY_ENTER")

private const val CAMADA = "cf00000000a1"
private const val ESTILO = "cf0000000001"

/**
 * Tela simples para arrumar os botões do jogo: escolher um atalho pronto, arrastar para o lugar e pronto.
 * O editor completo do Zalith continua em "Mais opções".
 */
@Composable
fun Atalhos(arquivo: File, onFechar: () -> Unit, onMaisOpcoes: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    var editor by remember { mutableStateOf<Editor?>(null) }
    var movendo by remember { mutableStateOf(false) }
    var marcado by remember { mutableStateOf<Marcado?>(null) }
    var salvando by remember { mutableStateOf(false) }

    suspend fun carregar() {
        editor = withContext(Dispatchers.IO) {
            runCatching { Editor(ObservableControlLayout(loadLayoutFromFile(arquivo))) }
                .onFailure { Logger.warning("Atalhos", "Não deu para abrir os botões", it) }.getOrNull()
        }
        if (editor == null) onFechar()
    }

    LaunchedEffect(arquivo) { carregar() }
    val atual = editor ?: return

    fun salvarE(depois: () -> Unit) {
        if (salvando) return
        salvando = true
        escopo.launch {
            runCatching { atual.salvar(arquivo) }.onFailure { Logger.warning("Atalhos", "Não deu para gravar os botões", it) }
            depois()
        }
    }

    fun criar(desenho: String?, nome: TranslatableString, evento: ClickEvent) {
        marcado = atual.adicionar(desenho, nome, evento)
        movendo = true
    }

    if (movendo) {
        Box(Modifier.fillMaxSize()) {
            ControlEditorLayer(
                observedLayout = atual.layout,
                selectedWidget = marcado?.botao,
                onButtonTap = { botao, camada -> marcado = Marcado(botao, camada) },
                onBackgroundClick = { marcado = null },
                floatingButtons = {},
                enableSnap = true,
                snapInAllLayers = true,
                snapMode = SnapMode.Local,
                isDark = true
            )
            //a barra fica no meio, longe dos botões que estão nas bordas
            Column(
                modifier = Modifier.align(Alignment.Center).padding(bottom = 60.dp).clip(RoundedCornerShape(18.dp))
                    .background(Color(0xE60B1122)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(if (marcado == null) R.string.cf_atalhos_arraste else R.string.cf_atalhos_marcado),
                    color = Color.White, fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    marcado?.let { m ->
                        OutlinedButton(onClick = { m.botao.mudarTamanho(1 / 1.12f) }) { Text("−", fontSize = 18.sp) }
                        OutlinedButton(onClick = { m.botao.mudarTamanho(1.12f) }) { Text("+", fontSize = 18.sp) }
                        //o direcional não sai: sem ele não dá para andar
                        if (m.botao !is ObservableJoystickData) OutlinedButton(onClick = {
                            atual.tirar(m)
                            marcado = null
                        }) { Text(stringResource(R.string.cf_atalhos_tirar)) }
                    }
                    OutlinedButton(onClick = { marcado = null; movendo = false }) { Text(stringResource(R.string.cf_atalhos_mais)) }
                    Button(enabled = !salvando, onClick = { salvarE(onFechar) }) { Text(stringResource(R.string.cf_atalhos_pronto)) }
                }
            }
        }
        return
    }

    Lista(
        editor = atual,
        onCriar = ::criar,
        onMover = { movendo = true },
        onPronto = { salvarE(onFechar) },
        onMaisOpcoes = { salvarE(onMaisOpcoes) },
        onPadrao = {
            escopo.launch {
                restaurar(context, arquivo)
                carregar()
            }
        }
    )
}

private suspend fun restaurar(context: Context, arquivo: File) = withContext(Dispatchers.IO) {
    runCatching { context.copyAssetFile(fileName = "default_layout.json", output = arquivo, overwrite = true) }
        .onFailure { Logger.warning("Atalhos", "Não deu para restaurar os botões", it) }
}

private class Marcado(val botao: ObservableWidget, val camada: ObservableControlLayer)

private class Editor(val layout: ObservableControlLayout) {
    //a gaveta "Mais" e os botões de menu não aparecem enquanto se arruma a tela, mas são gravados como estavam
    private val escondidas = layout.layers.value.associate { it.uuid to it.hide }

    init {
        layout.layers.value.forEach { if (it.visibilityType == VisibilityType.IN_MENU) it.editorHide = true }
    }

    private fun camada(): ObservableControlLayer = layout.layers.value.firstOrNull { it.uuid == CAMADA }
        ?: layout.addLayer(ControlLayer(name = "Atalhos", uuid = CAMADA, hide = false, visibilityType = VisibilityType.IN_GAME))

    fun adicionar(desenho: String?, nome: TranslatableString, evento: ClickEvent): Marcado {
        val camada = camada()
        val quantos = camada.normalButtons.value.size
        val botao = ObservableNormalData(
            NormalData(
                text = nome,
                uuid = UUID.randomUUID().toString().replace("-", "").take(18),
                //numa fileira livre, entre os botões de cima e a barra de itens
                position = ButtonPosition((3600 + quantos % 5 * 700), (1700 + quantos / 5 % 3 * 1200)),
                buttonSize = ButtonSize(
                    ButtonSize.Type.Percentage, 50f, 50f, 560, 480,
                    ButtonSize.Reference.ScreenWidth, ButtonSize.Reference.ScreenWidth
                ),
                buttonStyle = ESTILO.takeIf { id -> layout.styles.value.any { it.uuid == id } },
                visibilityType = VisibilityType.ALWAYS,
                _clickEvents = listOf(evento),
                isSwipple = false,
                isPenetrable = false,
                isToggleable = false,
                icon = desenho
            )
        )
        camada.addNormalButton(botao)
        return Marcado(botao, camada)
    }

    fun tirar(m: Marcado) {
        when (val b = m.botao) {
            is ObservableNormalData -> m.camada.removeNormalButton(b.uuid)
            is ObservableTextData -> m.camada.removeTextBox(b.uuid)
        }
    }

    suspend fun salvar(arquivo: File) {
        val pronto = layout.pack()
        pronto.copy(layers = pronto.layers.map { it.copy(hide = escondidas[it.uuid] ?: false) }).saveToFile(arquivo)
    }
}

@Composable
private fun Lista(
    editor: Editor,
    onCriar: (String?, TranslatableString, ClickEvent) -> Unit,
    onMover: () -> Unit,
    onPronto: () -> Unit,
    onMaisOpcoes: () -> Unit,
    onPadrao: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val camadas by editor.layout.layers.collectAsState()
    val meus = camadas.firstOrNull { it.uuid == CAMADA }
    val botoes = meus?.normalButtons?.collectAsState()?.value.orEmpty()
    var teclas by remember { mutableStateOf(false) }
    var texto by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }

    @Composable
    fun Cartao(p: Pronto) {
        val ja = botoes.firstOrNull { b -> b.clickEvents.any { it == p.evento } }
        val forma = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(46.dp).clip(forma)
                .background(if (ja != null) Color(0xFF5A1426) else Color(0xFF17223D))
                .border(1.dp, if (ja != null) Color(0xFFFF3150) else Color(0x33FFFFFF), forma)
                .clickable {
                    if (ja != null) meus?.removeNormalButton(ja.uuid)
                    else onCriar(p.desenho, TranslatableString(p.en, listOf(LocalizedString("pt", p.pt), LocalizedString("es", p.es))), p.evento)
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            p.desenho?.let { Desenho(it, Color.White, Modifier.size(20.dp)) }
            Text(p.nome(locale), Modifier.weight(1f), color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (ja != null) Desenho("sim", Color(0xFFFFD9DE), Modifier.size(16.dp))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xF2070B16))
            .clickable(enabled = false) {}.imePadding().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.cf_atalhos_titulo), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.cf_atalhos_dica), color = Color(0xFFB9C5E2), fontSize = 12.sp)
            }
            OutlinedButton(onClick = onMover) { Text(stringResource(R.string.cf_atalhos_mover)) }
            Button(onClick = onPronto) { Text(stringResource(R.string.cf_atalhos_pronto)) }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(128.dp),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inteira: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }

            item(span = inteira) { Secao(R.string.cf_atalhos_pokemon) }
            items(POKEMON) { Cartao(it) }
            item(span = inteira) { Secao(R.string.cf_atalhos_jogo) }
            items(JOGO) { Cartao(it) }

            item(span = inteira) { Secao(R.string.cf_atalhos_comandos) }
            items(COMANDOS) { Cartao(it) }
            item(span = inteira) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        modifier = Modifier.weight(1f), value = texto, onValueChange = { texto = it.take(100) },
                        label = { Text(stringResource(R.string.cf_atalhos_comando_proprio)) }, singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(enabled = texto.isNotBlank(), onClick = {
                        val limpo = texto.trim()
                        onCriar("comando", TranslatableString(limpo.removePrefix("/").take(9), emptyList()), ClickEvent(ClickEvent.Type.SendText, limpo))
                        texto = ""
                    }) { Text(stringResource(R.string.cf_atalhos_criar)) }
                }
            }

            item(span = inteira) {
                TextButton(onClick = { teclas = !teclas }) { Text(stringResource(R.string.cf_atalhos_tecla)) }
            }
            if (teclas) items(TECLAS) { (nome, evento) -> Cartao(Pronto(null, nome, nome, nome, ClickEvent(ClickEvent.Type.Key, evento))) }

            item(span = inteira) { Secao(R.string.cf_atalhos_ajustes) }
            item(span = inteira) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Deslizar(R.string.cf_atalhos_sensibilidade, ControlSettings.mouseCaptureSensitivity.state, 25f..300f,
                        { ControlSettings.mouseCaptureSensitivity.updateState(it) }) { ControlSettings.mouseCaptureSensitivity.save() }
                    Deslizar(R.string.cf_atalhos_opacidade, GameUiSettings.controlsOpacity.state, 20f..100f,
                        { GameUiSettings.controlsOpacity.updateState(it) }) { GameUiSettings.controlsOpacity.save() }
                    Ligar(R.string.cf_atalhos_toque, ControlSettings.gestureControl.state) { ControlSettings.gestureControl.save(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { if (confirmar) { confirmar = false; onPadrao() } else confirmar = true }) {
                            Text(stringResource(if (confirmar) R.string.cf_atalhos_confirmar else R.string.cf_atalhos_padrao))
                        }
                        OutlinedButton(onClick = onMaisOpcoes) { Text(stringResource(R.string.cf_atalhos_avancado)) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun Secao(texto: Int) {
    Text(stringResource(texto), Modifier.padding(top = 6.dp), color = Color(0xFFFFD35C), fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Deslizar(nome: Int, valor: Int, faixa: ClosedFloatingPointRange<Float>, onMudar: (Int) -> Unit, onSoltar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(nome), Modifier.width(190.dp), color = Color.White, fontSize = 13.sp)
        Slider(
            modifier = Modifier.weight(1f).widthIn(max = 420.dp), value = valor.toFloat(), valueRange = faixa,
            onValueChange = { onMudar(it.toInt()) }, onValueChangeFinished = onSoltar
        )
        Text("$valor%", Modifier.width(48.dp), color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun Ligar(nome: Int, ligado: Boolean, onMudar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(nome), Modifier.weight(1f), color = Color.White, fontSize = 13.sp)
        Switch(checked = ligado, onCheckedChange = onMudar)
    }
}
