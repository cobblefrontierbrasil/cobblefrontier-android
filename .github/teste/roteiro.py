# Abre o app no emulador, escreve um nick, toca em Jogar e acompanha a instalação e a abertura do jogo.
import re, subprocess, time, os, sys, xml.etree.ElementTree as ET
OUT = "resultado"; os.makedirs(OUT, exist_ok=True)
PKG = "br.com.redefrontier.launcher.debug"
NICK = os.environ.get("NICK", "cf_teste_app")
QUEDA = os.environ.get("QUEDA") == "1"
INICIO = time.time()
diario = open(f"{OUT}/roteiro.txt", "w")

def log(t):
    linha = f"[{int(time.time()-INICIO):4d}s] {t}"
    print(linha, flush=True); diario.write(linha + "\n"); diario.flush()

def adb(*a, tempo=60):
    try:
        return subprocess.run(["adb", *a], capture_output=True, timeout=tempo).stdout.decode("utf8", "replace")
    except subprocess.TimeoutExpired:
        return ""

n = 0
def foto(nome):
    global n
    n += 1
    try:
        b = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=40).stdout
        open(f"{OUT}/{n:02d}-{nome}.png", "wb").write(b)
    except subprocess.TimeoutExpired:
        log("foto falhou")

def tela():
    adb("shell", "rm -f /sdcard/t.xml; uiautomator dump /sdcard/t.xml", tempo=40)
    x = adb("shell", "cat /sdcard/t.xml")
    try:
        return list(ET.fromstring(x[x.index("<?xml"):]).iter("node"))
    except Exception:
        return []

def meio(no):
    a = list(map(int, re.findall(r"\d+", no.get("bounds"))))
    return (a[0] + a[2]) // 2, (a[1] + a[3]) // 2

def toca(no):
    x, y = meio(no); adb("shell", "input", "tap", str(x), str(y))

def ponto(px, py):
    """Toca no botão de 5,6% x 4,8% da largura que está na posição (px, py) do default_layout.json."""
    m = re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1]
    w, h = max(map(int, m)), min(map(int, m)); bw, bh = .056 * w, .048 * w
    adb("shell", "input", "tap", str(int(px / 1e4 * (w - bw) + bw / 2)), str(int(py / 1e4 * (h - bh) + bh / 2)))

def textos(t):
    return [x.get("text") for x in t if x.get("text")]

def acha(t, *op):
    for no in t:
        if (no.get("text") or "").lower() in [o.lower() for o in op]: return no

def vivo():
    return adb("shell", "pidof", PKG).strip()

def falhou(motivo):
    log("FALHOU: " + motivo); foto("falha"); fim(1)

def fim(cod):
    diario.close(); sys.exit(cod)

adb("logcat", "-c")
log("abrindo: " + adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1").strip()[-60:])
campo, ultimo = None, None
for i in range(60):
    time.sleep(4)
    t = tela(); tx = textos(t)
    if tx != ultimo:
        log("tela: " + " | ".join(tx)[:600]); ultimo = tx; foto("abertura")
    campo = next((x for x in t if x.get("class") == "android.widget.EditText"), None)
    if campo is not None and acha(t, "Play", "Jogar") is not None: break
    campo = None
    b = acha(t, "Allow", "Permitir", "OK", "Confirm", "Agree", "Accept", "Next", "Install", "Done", "Continue", "Skip", "Got it", "Wait", "Close app", "Instalar", "Confirmar", "Entendi")
    if b is not None: log("toquei em " + b.get("text")); toca(b)
    if not vivo() and i > 3: falhou("o app fechou sozinho")
if campo is None: falhou("a tela inicial não apareceu")

time.sleep(6); foto("inicio"); log("inicio: " + " | ".join(textos(tela())))
toca(campo); time.sleep(2); adb("shell", "input", "text", NICK); time.sleep(2)
foto("nick")
adb("shell", "input", "keyevent", "66"); time.sleep(2)   # "Ir" no teclado = Jogar
t = tela(); b = acha(t, "Play", "Jogar")
if b is not None: log("Enter não abriu; tocando no botão"); toca(b)

limite = time.time() + 25 * 60; ultima_foto = 0; ultimo = None; jogo_desde = None; dentro = passou = False
while time.time() < limite:
    time.sleep(5)
    foco = adb("shell", "dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'").strip()
    if "VMActivity" in foco:
        if jogo_desde is None: jogo_desde = time.time(); log("o jogo abriu (VMActivity)"); foto("jogo")
        if not dentro and adb("shell", f"find /sdcard/Android/data/{PKG}/files -maxdepth 6 -name latest_game.log | xargs grep -a -m1 -E 'Bem-vindo|to in-game'").strip():
            dentro = True; log("entrou no servidor"); time.sleep(6); foto("lobby")
            ponto(2775, 199); time.sleep(3); foto("mais")
            ponto(4066, 2886); time.sleep(5); foto("atalhos"); log("atalhos: " + " | ".join(textos(tela()))[:400])
            b = acha(tela(), "Mochila", "Pack")
            if b is None: falhou("a tela de atalhos não abriu")
            toca(b); time.sleep(3); foto("mover"); b = acha(tela(), "Pronto", "Done")
            if b is None: falhou("não dá para mover os botões")
            toca(b); time.sleep(4); foto("atalho-criado")
            for nome, x, y in [("chat", 1483, 199), ("teclado", 752, 199)]: ponto(x, y); time.sleep(4); foto(nome)
            if os.environ.get("NICK", "").endswith("_26"):  # Android 8 (1280x720): toca nas teclas q, e, t do teclado, como um dedo
                for x in (58, 288, 518): adb("shell", "input", "tap", str(x), "448"); time.sleep(1)
                time.sleep(2); foto("dedo")
            adb("shell", "input", "text", "teste"); time.sleep(3); foto("digitou"); time.sleep(8); foto("digitou-depois")
            adb("shell", "input", "keyevent", "4"); time.sleep(2); foto("voltar")
            ponto(2129, 199); time.sleep(3); foto("time"); adb("shell", "input", "keyevent", "4"); time.sleep(2)
            ponto(2775, 199); time.sleep(2); ponto(1483, 1542); time.sleep(3); foto("menu")
            log("memoria: " + " ".join(adb("shell", f"dumpsys meminfo {PKG}:game | grep -m1 'TOTAL PSS'").split()))
            log("botões testados"); passou = True; break
        if time.time() - ultima_foto > 40: ultima_foto = time.time(); foto("jogo")
        if time.time() - jogo_desde > 7 * 60: falhou("7 min sem entrar no servidor")
        continue
    if "ErrorActivity" in foco: foto("erro"); log("erro: " + " | ".join(textos(tela()))[:2500]); falhou("tela de erro")
    if jogo_desde is not None: foto("saiu"); log("depois do jogo: " + foco + " " + " | ".join(textos(tela()))[:2500]); falhou("o jogo fechou")
    if not vivo(): falhou("o app fechou sozinho")
    t = tela(); tx = textos(t)
    if tx != ultimo and time.time() - ultima_foto > 25:
        log("tela: " + " | ".join(tx)[:500]); ultimo = tx; ultima_foto = time.time(); foto("instalando")
    if acha(t, "Could not open the game", "Não deu para abrir o jogo") is not None: falhou("aviso de erro do app")
    b = acha(t, "Allow", "Permitir", "Download anyway", "Continue anyway", "Continue", "OK", "Confirm", "Got it", "Wait", "Baixar mesmo assim", "Continuar assim mesmo", "Confirmar", "Deixar como está")
    if b is not None: log("toquei em " + b.get("text")); toca(b)
if not passou: falhou("tempo esgotado")
if QUEDA:
    log("derrubando o jogo de propósito"); adb("shell", "am", "force-stop", PKG); time.sleep(25)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    t, b = [], None
    for i in range(20):
        time.sleep(4); t = tela(); b = acha(t, "Trocar modo gráfico")
        if b is not None: break
    foto("queda")
    if b is None: falhou("não perguntou pelo modo gráfico: " + " | ".join(textos(t))[:300])
    toca(b); time.sleep(3); b = acha(tela(), "Jogar")
    if b is None: falhou("sem o botão Jogar")
    toca(b); ini = time.time(); passou = False
    while time.time() - ini < 8 * 60:
        time.sleep(10)
        x = adb("shell", f"find /sdcard/Android/data/{PKG}/files -maxdepth 6 -name latest_game.log | xargs grep -a -E 'Renderer:|to in-game'")
        if "MobileGlues" in x and "to in-game" in x: passou = True; break
        if "ErrorActivity" in adb("shell", "dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'"): break
    time.sleep(5); foto("outro-modo"); log("outro modo gráfico: " + " ".join(x.split())[:300])
    if not passou: falhou("não entrou com o outro modo gráfico")
log("PASSOU"); fim(0)
