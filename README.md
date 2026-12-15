# 1515 Client 2.0 – Fabric 1.21.11 (fertig gebaut)

Diese Version ist auf **Minecraft 1.21.11 / Fabric** angepasst und baut ohne Fehler durch.
Die fertige Mod-Datei liegt in `fertige-jars/`:

- `1515client-2.0.0.jar` – **das ist die Datei für deinen `mods`-Ordner**
- `autosprint-1.0.0.jar` – kleiner Zusatz (AutoSprint, Taste G), optional

## Installation

1. Mod-Datei nach `%appdata%\.minecraft\mods` kopieren (bei dir vorhanden:
   `C:\Users\Fynna\AppData\Roaming\.minecraft\mods`).
2. Fabric Loader 1.21.11 + **Fabric API** müssen drin sein – bei dir ist
   `fabric-api-0.141.2+1.21.11.jar` schon im mods-Ordner, das passt.
3. Profil `fabric-loader-0.18.4-1.21.11` starten.

Ohne eigenen Login-Server läuft der Client im **Offline-Modus**: oben links steht
„Offline – kein Login-Server“, und **alle Module sind frei nutzbar**. Ein Login ist nur
nötig, wenn du den mitgelieferten `server/`-Ordner benutzt (Anleitung unten).

## Bedienung

- **Rechte Shift-Taste** öffnet das Nova-Menü (Tabs oben, `+`/`-` für Einstellungen).
- Oben links siehst du, welche Module aktiv sind.
- Module: KillAura · Sprint · Speed · Flight · Fullbright · ESP · Storage ESP · Tracer ·
  X-Ray · Chunk Finder

## Was ich geändert habe (und warum)

| Problem | Lösung |
|---|---|
| `gradle.properties`: Loom `1.14-SNAPSHOT`, Loader `0.18.4`, Fabric API `0.139.5` – veraltet | Loom `1.19.7`, Loader `0.20.1`, Fabric API `0.141.7+1.21.11` |
| Kein Gradle-Wrapper im ZIP → `gradlew` fehlte | Wrapper (Gradle 9.8.2) ergänzt |
| `processResources` kaputt (`inputs.properties` gibt es nicht mehr) | korrigiert, Version wird wieder eingesetzt |
| `EditBox#setFormatter` existiert nicht mehr | Passwort-Formatierung entfernt (Passwort ist sichtbar) |
| `ChunkAccess#getBlockEntities` gibt es nicht mehr | `LevelChunk#getBlockEntities` über `getChunkSource().getChunk(...)` |
| `Renderer3D` benutzte eine eigene GPU-Pipeline – extrem update-anfällig | neu geschrieben mit Vanillas Linien-Renderer: Gitter-Boxen, durch Wände sichtbar, verträgt sich mit Sodium/Iris |
| `X-Ray` zeigte nur Boxen um Erze (kaum sichtbar) | **echter X-Ray**: alles außer Erzen wird lokal zu Luft, beim Ausschalten wird alles zurückgesetzt |
| `ChunkScanModule`: beim Weltwechsel wurden Änderungen nicht zurückgesetzt | `onDeactivate()`-Hook, X-Ray stellt Blöcke korrekt wieder her |
| Login-Server nicht erreichbar → Client unbrauchbar | Offline-Modus (alle Module frei), Button „Ohne Login weiterspielen“ |
| ESP zog FPS (alle Entities in Reichweite) | nur noch Entities im Sichtfeld (Spieler immer) |
| Kleinigkeiten: Null-Checks, Hunger-Check beim Sprint, Fullbright-Flackern | behoben |

## Selbst bauen

```sh
cd 1515 Client
sh ./gradlew build        # oder: gradlew.bat build
# Ergebnis: build/libs/1515client-2.0.0.jar
```

JDK 21+ nötig (getestet mit JDK 25). Der erste Build lädt Minecraft und Fabric API
(ca. 2 Minuten, danach ~10 Sekunden).

## Login-Server (optional)

Nur nötig, wenn der Client wirklich nur nach Login funktionieren soll:

```sh
cd server
ADMIN_USER=admin ADMIN_PASS=meinPasswort node server.js
```

- Registrieren/Anmelden: http://localhost:3000/
- Admin: http://localhost:3000/admin
- Server-Adresse im Client: `.minecraft/config/1515client.properties` → `server_url=`

## Wichtig zu wissen

- **X-Ray, ESP, KillAura, Flight** sind auf fast allen öffentlichen Servern verboten und
  können zu Bans führen. Diese Mod arbeitet rein clientseitig, der Server kann sie technisch
  nicht direkt erkennen – Regeln des Servers gelten trotzdem.
- Der Login ist kein Kopierschutz (JAR lässt sich dekompilieren).
