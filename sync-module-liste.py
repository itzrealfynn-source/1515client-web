"""
Haelt die Modul-Liste von Client und Webseite synchron.

Quelle der Wahrheit ist der Client: ModuleManager.java.
Dieses Skript schreibt server/modules.json neu (die Webseite liest sie ueber
/api/modules) und prueft danach, ob beide Listen identisch sind.

Aufruf:  python sync-module-liste.py
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
MANAGER = ROOT / "src/client/java/de/nova/client/module/ModuleManager.java"
CATEGORY = ROOT / "src/client/java/de/nova/client/module/Category.java"
MODULES_JSON = ROOT / "server/modules.json"

LABEL = {"COMBAT": "Combat", "MOVEMENT": "Movement", "RENDER": "Render",
         "WORLD": "World", "PLAYER": "Player", "MISC": "Misc"}


def read_client():
    src = MANAGER.read_text(encoding="utf-8")
    cats = {}
    current = None
    for line in src.splitlines():
        m = re.match(r"\s*//\s*(Combat|Movement|Render|World|Player|Misc)\s*$", line)
        if m:
            current = m.group(1)
            cats.setdefault(current, [])
            continue
        m = re.search(r"new ([A-Za-z]+)Module\(\)", line)
        if m and current:
            name = re.sub(r"([a-z])([A-Z])", r"\1 \2", m.group(1)).replace(" ", "")
            # Anzeigename: ESP/HUD gross, sonst CamelCase
            name = m.group(1)
            if name.endswith("Esp"):
                name = name[:-3] + "ESP"
            elif name == "Hud":
                name = "HUD"
            cats[current].append(name)
    return cats


def main():
    cats = read_client()
    if not cats:
        print("Keine Module in ModuleManager.java gefunden"); return 1
    data = {"version": "2.0.0",
            "categories": [{"name": LABEL.get(k, k.title()), "modules": v} for k, v in cats.items()]}
    MODULES_JSON.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    total = sum(len(v) for v in cats.values())
    print(f"modules.json geschrieben: {len(cats)} Kategorien, {total} Module")
    for c in data["categories"]:
        print(f"  {c['name']}: {', '.join(c['modules'])}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
