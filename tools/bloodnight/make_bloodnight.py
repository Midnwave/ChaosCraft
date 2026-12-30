"""Packs what is drawn for Blood Night.

    python tools/bloodnight/make_bloodnight.py

Writes src/main/resources/bloodnight/pack.zip. The plugin adds the sounds to it on the server.
"""
import json
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PACK_FORMAT = 84


def write_pack():
    files = {'pack.mcmeta': {'pack': {'description': 'ChaosCraft Blood Night', 'min_format': PACK_FORMAT, 'max_format': 999}}}
    target = ROOT / 'src' / 'main' / 'resources' / 'bloodnight' / 'pack.zip'
    target.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as pack:
        for path in sorted(files):
            content = files[path]
            if not isinstance(content, bytes):
                content = json.dumps(content, separators=(',', ':')).encode()
            # The same drawing always gives the same file, so players only download real changes
            entry = zipfile.ZipInfo(path, (2026, 1, 1, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            pack.writestr(entry, content)
    print(f'{len(files)} files, {target.stat().st_size} bytes')


write_pack()
