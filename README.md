# OPTIMIZER PRO FF

Aplicativo Android (Kotlin) que faz uma otimização **segura e sem root** do aparelho e abre o **Free Fire** (`com.dts.freefireth`) direto pelo app.

- Android 7.0+ (minSdk 24), compileSdk/targetSdk 34
- Kotlin 1.9, Android Gradle Plugin 8.5.2, Gradle 8.9 (wrapper incluído), JDK 17
- Interface com Material Components, tema preto e vermelho, menu inferior (Início, Otimização, Configurações)

## O que o app faz de verdade

| Função | Como funciona | O que é informado ao usuário |
|---|---|---|
| **OTIMIZAR** | `ActivityManager.killBackgroundProcesses()` nos apps de terceiros com ícone na tela inicial. Poupa apps do sistema, launcher, teclado padrão, o próprio app e o Free Fire. | Quantos apps receberam o pedido e a RAM livre **medida antes e depois**. Se o ganho for zero, o app diz isso. |
| Limpeza de cache | Apaga somente `cacheDir` e `externalCacheDir` do próprio app. | Quantos bytes foram removidos. Nada de outros apps é tocado. |
| Diagnóstico | Lê economia de bateria, estado térmico (Android 10+), temperatura da bateria, armazenamento livre e presença do Free Fire. | Alertas reais quando há algo que atrapalha o desempenho. |
| **JOGAR FREE FIRE** | `getLaunchIntentForPackage("com.dts.freefireth")`. Nunca abre páginas da web. | Se o jogo não estiver instalado, mostra uma mensagem informativa. |
| Monitoramento | `ActivityManager.MemoryInfo`, `StatFs`, `BatteryManager`, `Build`. Atualiza a cada 2 s. | RAM, armazenamento, bateria, temperatura, modelo, Android, núcleos de CPU, ABI. |
| Modo Gamer | Atalhos oficiais para Não perturbar, Economia de bateria e Tela, mais as opções de otimização. | Informa que nada exige root. |

O app **não** promete nem altera FPS, ping ou gráficos do jogo, não usa root, não desativa serviços do Android e não apaga dados de outros apps.

Limite do Android: a partir do Android 5.1 um app comum não enxerga processos de outros apps. Por isso o resultado de "quantos processos foram encerrados" não é conhecido com exatidão; o app informa o pedido feito e o que mediu na RAM.

## Como gerar o APK

### Opção A: Android Studio (mais simples)
1. Instale o [Android Studio](https://developer.android.com/studio).
2. `File › Open` e escolha a pasta `OptimizerProFF`. Aguarde o Gradle sincronizar (precisa de internet na primeira vez).
3. `Build › Build Bundle(s) / APK(s) › Build APK(s)`.
4. O arquivo fica em `app/build/outputs/apk/debug/app-debug.apk`.

### Opção B: linha de comando
Requer JDK 17 e o Android SDK (variável `ANDROID_HOME` apontando para ele, com a plataforma `android-34` e `build-tools` instalados).

```bash
cd OptimizerProFF
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```
APK em `app/build/outputs/apk/debug/app-debug.apk`.
Para a versão release: `./gradlew assembleRelease` (saída em `app/build/outputs/apk/release/`). Ela é assinada com a chave de debug, adequada para uso pessoal. Para publicar na Play Store, configure sua própria keystore em `app/build.gradle.kts`.

### Opção C: sem instalar nada (GitHub Actions)
1. Crie um repositório no GitHub e envie esta pasta (branch `main`).
2. Abra a aba **Actions › Build APK** (roda sozinho a cada push, ou clique em *Run workflow*).
3. Ao terminar, baixe o artefato **OptimizerProFF-APK** com o `app-debug.apk`.

## Como instalar no celular
1. Copie o `.apk` para o aparelho.
2. Abra o arquivo e, se pedido, permita "Instalar apps desconhecidos" para o app usado para abrir (Arquivos, Chrome etc.).
3. Instale e abra o **OPTIMIZER PRO FF**.

Pelo computador, com depuração USB ativa: `adb install -r app-debug.apk`.

## Estrutura

```
OptimizerProFF/
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── gradlew, gradlew.bat, gradle/wrapper/
├── .github/workflows/build.yml          # build do APK na nuvem
└── app/src/main/
    ├── AndroidManifest.xml              # permissão KILL_BACKGROUND_PROCESSES + <queries>
    ├── java/com/optimizerpro/ff/
    │   ├── MainActivity.kt              # navegação inferior e abertura automática do jogo
    │   ├── Optimizer.kt                 # as otimizações reais e o relatório
    │   ├── OptimizerViewModel.kt        # estado: Idle / Running / Done
    │   ├── DeviceMonitor.kt             # leitura de RAM, disco, bateria, sistema
    │   ├── GameLauncher.kt              # detecta e abre com.dts.freefireth
    │   ├── Prefs.kt                     # preferências do usuário
    │   ├── UiExt.kt                     # animações e atalhos de configurações
    │   └── HomeFragment / OptimizeFragment / GameModeFragment / SettingsFragment
    └── res/                             # layouts, drawables, cores, temas, strings
```

## Observações
- Se você usa o **Free Fire MAX**, o pacote é outro (`com.dts.freefiremax`). Para suportá-lo, troque `PACKAGE` em `GameLauncher.kt` e o `<package>` em `<queries>` no manifesto.
- Os ícones e textos estão em português. Os textos do relatório ficam em `Optimizer.kt`; os demais em `res/values/strings.xml`.
