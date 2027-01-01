#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

REPO="https://github.com/rafael8informatica-a11y/PES2021-PORT.git"
ZIP="${1:-$HOME/storage/downloads/PES2021_PORT_PanPlay_1.2.7_SOURCE_GITHUB.zip}"
WORK="$HOME/PES2021-PORT-import"
SRC="$WORK/extracted/PES2021_PORT_1.2.7_ADAPTED"

echo "== PES 2021 PORT | Importador PanPlay 1.2.7 =="
if ! command -v git >/dev/null 2>&1 || ! command -v gh >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
  echo "Instalando ferramentas necessárias..."
  pkg update -y
  pkg install -y git gh unzip
fi

if [ ! -f "$ZIP" ]; then
  echo "Arquivo ZIP não encontrado: $ZIP"
  echo "Coloque o ZIP na pasta Downloads ou informe o caminho como argumento."
  exit 2
fi

if ! gh auth status >/dev/null 2>&1; then
  echo "Faça login no GitHub (selecione HTTPS e autenticação pelo navegador):"
  gh auth login
fi

rm -rf "$WORK"
mkdir -p "$WORK/extracted"
unzip -q "$ZIP" -d "$WORK/extracted"

if [ ! -d "$SRC" ]; then
  echo "Estrutura esperada não encontrada dentro do ZIP."
  find "$WORK/extracted" -maxdepth 2 -type d
  exit 3
fi

git clone "$REPO" "$WORK/repo"
cd "$WORK/repo"

# Preserve o README de arquitetura que já está no repositório.
if [ -f README.md ]; then
  cp README.md PROJECT_OVERVIEW.md
fi

# Copia a árvore completa do PanPlay adaptado para a raiz do repositório.
cp -a "$SRC"/. .

# Mantém o README de visão geral em arquivo separado e usa o README da base.
if [ -f PROJECT_OVERVIEW.md ]; then
  printf '\n\n---\n\n' >> README.md
  cat PROJECT_OVERVIEW.md >> README.md
fi

git add -A
if git diff --cached --quiet; then
  echo "Nenhuma alteração para enviar."
  exit 0
fi

git -c user.name="PES2021 PORT Import" -c user.email="import-bot@users.noreply.github.com" commit -m "feat: import PanPlay 1.2.7 adapted source tree"
git push origin HEAD:main

echo
echo "Importação enviada. Confira:"
echo "https://github.com/rafael8informatica-a11y/PES2021-PORT"
