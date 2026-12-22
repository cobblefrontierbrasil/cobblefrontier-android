# CobbleFrontier para Android

**Versão modificada não oficial do [Zalith Launcher 2](https://github.com/ZalithLauncher/ZalithLauncher2)** (2.9.3), feita para o servidor CobbleFrontier. Não é feita nem apoiada pelos autores do Zalith Launcher. Não tem vínculo com a Mojang, a Microsoft, a Nintendo ou a The Pokémon Company.

*Unofficial Modified Version of Zalith Launcher 2. Not made or endorsed by its authors, and not affiliated with Mojang or Microsoft.*

## O que mudou

- Tela inicial só com o nick e o botão **Jogar** (`frontier/FrontierHome.kt`).
- Instala o Minecraft, o Fabric e o modpack sozinho e entra no servidor (`frontier/FrontierViewModel.kt`).
- O modpack vem de uma lista assinada com Ed25519. Sem a nossa assinatura, nada é instalado (`frontier/Distribuicao.kt`, `frontier/Ed25519.kt`).
- As configurações de quem joga não são apagadas nas atualizações (`frontier/Sincronizador.kt`).
- Botões de toque para o celular do jogo e para os Pokémon.
- Nome, ícones e cores próprios. Sem festivais e sem avisos de patrocínio na abertura.

## Como montar

O jeito mais simples é pela aba **Actions**, em *Montar o app*. O APK de teste sai pronto para baixar.

No computador é preciso ter JDK 21, Android SDK e NDK, Rust e `cargo-ndk`:

```
./gradlew ZalithLauncher:assembleDebug -Darch=arm64
```

## Licença e créditos

GPL-3.0 com os termos adicionais do projeto original. O texto completo está em [LICENSE](LICENSE).

Zalith Launcher 2: Copyright (C) 2025-2026 MovTery e colaboradores. Modificações: Copyright (C) 2026 CobbleFrontier. Os créditos de PojavLauncher, Fold Craft Launcher e das outras bibliotecas continuam em *Ajustes > Sobre*.
