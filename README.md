# Control Center — iOS 27 (Liquid Glass)

Protótipo interativo do **Control Center** inspirado no estilo **iOS 27 (Liquid Glass)**, empacotado como um **aplicativo Android (APK)** 100% offline com ponte nativa para funções reais do aparelho.

## Download do APK

Baixe a versão compilada mais recente na aba **[Releases](../../releases)** (`ControlCenter-iOS27-LiquidGlass.apk`).

- **Pacote:** `com.liquidglass.controlcenter`
- **Compatibilidade:** Android 7.0+ (`minSdk 24` / `targetSdk 35`)
- **Assinatura:** chave local de desenvolvimento para testes / *sideload*

> Para publicar na Google Play Store, re-assine o APK com sua própria keystore de produção.

## Recursos

### Interface Liquid Glass (100% offline)
- **Tokens dinâmicos ao vivo:** ajuste desfoque (`--lg-blur`), saturação (`--lg-sat`), opacidade (`--lg-bg-alpha`), brilho do vidro (`--lg-bright`), reflexo specular (`--lg-sheen-opacity`) e *rim light* superior (`--lg-rim-top`) pelo **Laboratório Liquid Glass** (bottom sheet dentro do app).
- **4 papéis de parede animados:** `Aurora`, `Sunset`, `Obsidian` e `Ocean`.
- **Acessibilidade e tema:** modos **Vidro Escuro** e **Reduzir Transparência** com persistência automática em `localStorage`.
- **Reflexo specular dinâmico:** iluminação radial acompanha o toque/ponteiro sobre cada superfície `.liquid-glass`.
- **3 páginas:** **Favoritos**, **Mídia** (player interativo e seleção de saída de áudio) e **Casa** (cenas e acessórios).
- **Conectividade expansível:** cluster 2×2 com folha expandida (Avião, Celular, Wi-Fi, Bluetooth, AirDrop e Acesso Pessoal).
- **Dynamic Island reativa:** feedback visual de estado, equalizador animado e contador de timer.
- **Modo Edição:** efeito *jiggle* para remover e restaurar controles rápidos.

### Ponte nativa Android (`AndroidBridge`)
Implementada em [`MainActivity.java`](src/com/liquidglass/controlcenter/MainActivity.java):
- **Brilho:** controla o brilho real da janela do aplicativo (`screenBrightness`).
- **Volume:** lê e ajusta o volume real de mídia (`AudioManager.STREAM_MUSIC`).
- **Lanterna:** aciona o flash LED traseiro (`CameraManager.setTorchMode`) com fallback visual.
- **Feedback tátil:** vibração/haptics nativos ao interagir com os botões e sliders.
- **Botão Voltar:** fecha overlays, bottom sheet, modo edição e páginas antes de sair do app.

> Controles restritos pelo Android para apps de terceiros (Modo Avião, Celular, Wi-Fi, Bluetooth, AirDrop, Acesso Pessoal, Foco, Gravação de Tela e Casa) funcionam como simulação interativa.

## Estrutura do projeto

```text
.
├── AndroidManifest.xml
├── build.sh                                   # Build offline via Android SDK (sem Gradle)
├── assets/
│   └── index.html                             # UI completa 100% offline (CSS/JS embutidos)
├── src/com/liquidglass/controlcenter/
│   └── MainActivity.java                      # WebView edge-to-edge + AndroidBridge
├── res/
│   ├── values/ & values-v28/                  # Tema escuro transparente e cutout shortEdges
│   └── mipmap-*/                              # Ícones launcher (mdpi a xxxhdpi)
└── .github/workflows/build-apk.yml            # Build automático do APK via GitHub Actions
```

## Como compilar localmente

Requer **JDK 21** (ou 17+), **Android SDK** com `platforms;android-35` e `build-tools;35.0.0`, e `zip`.

```bash
export ANDROID_HOME=/caminho/para/android-sdk
./build.sh
```

O APK assinado será gerado em `ControlCenter-iOS27-LiquidGlass.apk`.
