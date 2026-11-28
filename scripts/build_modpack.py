#!/usr/bin/env python3
"""
Builds a standard Modrinth Modpack (.mrpack) bundling guzhenren-*.jar
alongside exact SHA1/SHA512 metadata for JEI, Jade, GeckoLib 4, Curios API, Patchouli, and LDLib2 on NeoForge 1.21.1.
"""
import glob
import json
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIBS_DIR = ROOT / "build" / "libs"

COMPANION_VERSION_IDS = [
    "vlNHlgS9",  # JEI 1.21.1 NeoForge
    "eYz2YBGT",  # Jade 1.21.1 NeoForge
    "fTQxFFMT",  # GeckoLib 4 1.21.1 NeoForge
    "8lywiRts",  # Curios API 1.21.1 NeoForge
    "BIogJv2D",  # Patchouli 1.21.1 NeoForge
    "vZJqd9VN",  # LDLib2 1.21.1 NeoForge
]


def main():
    jars = sorted(Path(LIBS_DIR).glob("guzhenren-*.jar"), key=lambda p: p.stat().st_mtime)
    if not jars:
        raise SystemExit("No built guzhenren-*.jar found in build/libs/")
    mod_jar = jars[-1]
    version_str = mod_jar.stem.replace("guzhenren-", "")

    files_manifest = []
    for vid in COMPANION_VERSION_IDS:
        url = f"https://api.modrinth.com/v2/version/{vid}"
        req = urllib.request.Request(url, headers={"User-Agent": "GuZhenRenModpackBuilder/1.0"})
        with urllib.request.urlopen(req, timeout=10) as r:
            vdata = json.loads(r.read().decode("utf-8"))
            f = vdata["files"][0]
            files_manifest.append({
                "path": f"mods/{f['filename']}",
                "hashes": {
                    "sha1": f["hashes"]["sha1"],
                    "sha512": f["hashes"]["sha512"]
                },
                "env": {
                    "client": "required",
                    "server": "optional" if vid == "vlNHlgS9" else "required"
                },
                "downloads": [f["url"]],
                "fileSize": f["size"]
            })

    index_json = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version_str,
        "name": f"Cổ Chân Nhân (Gu Zhen Ren) Full Ecosystem {version_str}",
        "summary": "Trọn bộ Modpack Cổ Chân Nhân (NeoForge 1.21.1) tích hợp sẵn JEI, Jade, Patchouli, GeckoLib 4, Curios API & LDLib2.",
        "files": files_manifest,
        "dependencies": {
            "minecraft": "1.21.1",
            "neoforge": "21.1.268"
        }
    }

    mrpack_path = LIBS_DIR / f"Co-Chan-Nhan-Modpack-{version_str}.mrpack"
    with zipfile.ZipFile(mrpack_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("modrinth.index.json", json.dumps(index_json, ensure_ascii=False, indent=2))
        zf.write(mod_jar, arcname=f"overrides/mods/{mod_jar.name}")

    print(f"Created Modpack: {mrpack_path}")


if __name__ == "__main__":
    main()
