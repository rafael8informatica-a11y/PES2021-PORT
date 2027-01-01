#!/bin/sh
# Offline structural validation for PES 2021 PORT + PanPlay 1.2.7.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$ROOT"
python3 - <<'PY'
import json, pathlib, xml.etree.ElementTree as ET
root=pathlib.Path('.')
for p in [root/'app/bundled-components.json', root/'app/src/main/assets/bundled-driver.json']:
    json.loads(p.read_text())
    print('JSON OK:', p)
ET.parse(root/'app/src/main/AndroidManifest.xml')
print('XML OK: app/src/main/AndroidManifest.xml')
cm=(root/'app/src/main/cpp/CMakeLists.txt').read_text()
for rel in ['native-lib.cpp','probe.c','winlator/drawable.c','winlator/sysvshared_memory.c','winlator/xconnector_epoll.c','fbread_layer.c','padshim.c']:
    if not (root/'app/src/main/cpp'/rel).is_file():
        raise SystemExit('Missing native source: '+rel)
print('Native source references OK')
for p in sorted((root/'scripts').glob('*.sh')):
    print('Shell script:', p)
PY
for f in scripts/*.sh gradlew; do sh -n "$f"; done
printf '%s\n' 'Shell syntax OK'
python3 - <<'PY'
import json, pathlib
items=json.loads(pathlib.Path('app/bundled-components.json').read_text())['components']
missing=[]
for item in items:
    p=pathlib.Path('app/src/main/assets/components')/item['file']
    if not p.is_file(): missing.append(item['file'])
print('Runtime archives present:', len(items)-len(missing), '/', len(items))
if missing:
    print('Runtime archives missing:')
    for name in missing: print(' -', name)
PY
