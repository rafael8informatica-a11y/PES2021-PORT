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
