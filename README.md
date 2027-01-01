# PES 2021 PORT — PanPlay 1.2.7 integration branch

This working source tree adapts the user-supplied PanPlay 1.2.7 source into the PES 2021 PORT Android app.

## Integration layout

- Android application ID: `com.pes2021.port`
- PES entry screen: `com.pes2021.port.MainActivity`
- Imported PanPlay engine package: `dev.zenithblue.panvklauncher`
- PanPlay's internal manager is opened from the PES screen to install/manage Wine/Proton, imagefs, FEX, DXVK/VKD3D, audio, controllers and graphics driver.
- PanPlay's in-process Winlator X server and native socket/shared-memory components are part of the same APK source tree.
- The existing PES native Vulkan diagnostics are retained alongside PanPlay's native libraries.

## Android requirements

- `minSdk 28`, `targetSdk 28` (the upstream PanPlay 1.2.7 executable-runtime requirement; do not casually raise targetSdk because the Wine runtime executes binaries from app-private storage).
- Android Gradle Plugin 9.3.2, Gradle wrapper 9.5.0, JDK 21, Android SDK 36, NDK 29.0.14206865, CMake 3.22.1.
- ARM64 only. The Mali Vulkan driver is pinned in `app/src/main/assets/bundled-driver.json` and downloaded/verified during the build.

## Build with complete runtime archives

The app source ZIP does not include the large Wine/rootfs/FEX/DXVK/VKD3D/audio archives. On a Linux build runner with network access, run:

```sh
export NDK="$ANDROID_HOME/ndk/29.0.14206865"
./scripts/fetch-launcher-components.sh
./scripts/build-fex-windows.sh
./scripts/build-dxvk.sh
./scripts/build-box64-wow64.sh
./scripts/build-audio.sh
./gradlew testDebugUnitTest
./gradlew assembleDebug -PbundleComponents=true -PcomponentsDir=/var/tmp/panvk/components
```

The `build-apk.yml` workflow performs these steps and uploads the resulting APK artifact.

## Important limitations

- This is source integration, not a verified working APK. No build or Android device test has been completed in the current environment.
- The PanPlay 1.2.7 source ZIP pins PanVK Kbase RC3 / Mesa 26.3.0-devel; it is not the later 1.4.1 / Mesa 27.0.0 runtime.
- The PES-specific end-to-end game-folder import and direct launch path still need to be connected. The imported PanPlay manager is currently used for runtime setup and diagnostics.
- A successful build will not prove that PES 2021 starts. Wine initialization, PanVK Vulkan, DXVK, framebuffer presentation, sound, touch/controller input and the actual PES executable must be tested on the target Android device.

See `PANPLAY_1.2.7_INTEGRATION_STATUS.md` and the imported license/notice files for provenance and compliance notes.


---

# PES 2021 PORT (Android)

Projeto para adaptar o **PanPlay 1.2.7** como motor de execução de aplicativos/jogos Windows no Android, mantendo o aplicativo e a interface próprios do PES 2021 PORT.

## Objetivo técnico

- Android ARM64.
- PanPlay 1.2.7 como base do launcher e do gerenciamento de ambientes.
- Wine + camada de tradução x86_64 (Box64/FEX, conforme compatibilidade da base).
- Servidor gráfico X11/Winlator integrado.
- PanVK/Mesa para GPU Mali compatível; DXVK para Direct3D 9/10/11 e VKD3D para Direct3D 12, conforme suporte real.
- Importação da pasta do jogo pelo seletor de documentos Android (SAF).
- Inicialização do executável do PES 2021, apresentação de imagem, áudio e controles.

## Estado inicial deste repositório

Este repositório foi criado vazio. Este primeiro commit registra o escopo e a arquitetura; **ainda não contém o código-fonte integrado nem um APK**.

O pacote de trabalho PanPlay 1.2.7 adaptado está disponível separadamente no histórico de arquivos da conversa. A próxima etapa é importar essa árvore de fontes para cá, preservar os avisos MIT/LGPL e executar a compilação contínua.

## Critério para declarar uma versão funcional

Não considerar o projeto funcional apenas porque compila ou abre o launcher. A validação deve avançar por etapas:

1. Compilar o APK ARM64.
2. Instalar e abrir no Android 14.
3. Instalar/validar o runtime Wine e o tradutor x86_64.
4. Iniciar o X11 e exibir uma aplicação Windows de teste.
5. Confirmar Vulkan/PanVK e renderização Direct3D.
6. Validar áudio e entrada por toque/controle.
7. Testar o executável do PES 2021 e registrar logs e limitações.

**Nenhuma dessas etapas deve ser marcada como concluída sem evidência de execução.**

## Dispositivo-alvo de teste

Realme Narzo 50 5G, Android 14, ARM64, GPU Mali-G57. O suporte Vulkan/PanVK precisa ser validado no aparelho; drivers Adreno/Turnip não são substitutos para Mali.

## Licenças e atribuição

A integração deve manter os avisos e licenças de PanPlay (MIT) e dos componentes derivados de Winlator (LGPL-2.1), além das licenças de cada dependência incluída.
