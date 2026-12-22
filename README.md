# Velvet

Client Android nativo (Mobile + Android TV) moderno para **Jellyfin** com design **All-Black OLED + Glassmorphism**, multi-temas, micro-animações, shimmer skeletons, downloads offline e integração nativa com o **Jellyseerr**.

## Principais Recursos

- **Identidade Visual Velvet**: Logo vetorial geométrica, Splash Screen animada, fundo `#000000` puro para telas OLED, superfícies em glassmorphism com bordas especulares e micro-animações fluidas.
- **Multi-Temas OLED**: Alterne ao vivo nas configurações entre:
  - *Velvet OLED* (All-Black + Roxo Veludo — padrão)
  - *Crimson Noir* (All-Black + Vinho Cinema)
  - *Obsidian Mono* (All-Black + Prata Minimalista)
  - *Arctic Glass* (Deep OLED + Azul Gelo)
  - *Emerald Velvet* (All-Black + Esmeralda)
- **Compatibilidade Jellyfin (10.9 / 10.10 / 10.11+)**: Client REST tolerante a campos futuros (`ignoreUnknownKeys`), cabeçalho `MediaBrowser` moderno, login com usuário/senha, **Quick Connect** e troca rápida entre múltiplos servidores/contas.
- **Android Mobile + Android TV no mesmo APK**: Barra flutuante de vidro no celular e rail lateral navegável por D-pad na TV (com manifesto Leanback e banner TV dedicado).
- **Player AndroidX Media3 (ExoPlayer)**: Direct Play com fallback automático para transcode HLS, seleção de áudio e legendas, velocidade de reprodução, controles D-pad na TV e sincronização de progresso com o Jellyfin.
- **Downloads Offline**: Gerenciador em segundo plano via WorkManager + Room com qualidade original ou MP4 transcodificado e reprodução direta sem internet.
- **Jellyseerr Integrado**: Conecte usando sua conta Jellyfin, login local ou API Key para descobrir, buscar, pedir filmes/séries (com seleção de temporadas e opção 4K) e acompanhar status dos pedidos sem sair do Velvet.

## CI/CD Automático (GitHub Actions)

Todo `push` na branch `main` (ou tags `v*`) executa automaticamente a esteira [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):

1. Executa os testes unitários (`./gradlew testDebugUnitTest`).
2. Compila os APKs **Debug** e **Release** (`assembleDebug` e `assembleRelease`).
3. Disponibiliza os APKs nos **Artifacts** do workflow e publica automaticamente em **GitHub Releases** (`nightly-latest` em pushes na `main`, ou release versionada em tags `v*`).

### Assinatura de Release (Opcional)
Por padrão, o CI gera um APK instalável imediatamente usando assinatura debug fallback. Para assinar com sua própria keystore de produção, configure os seguintes *Repository Secrets* no GitHub:
- `VELVET_KEYSTORE_BASE64`
- `VELVET_KEYSTORE_PASSWORD`
- `VELVET_KEY_ALIAS`
- `VELVET_KEY_PASSWORD`

## Desenvolvimento Local

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
