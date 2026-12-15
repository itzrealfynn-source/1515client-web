# 1515 Client – Login, Webseite & Admin-Bereich

Fabric-Mod für **Minecraft 1.21.11** + Login-Server mit Webseite.
Neu gegenüber der alten README: Login-Server, Webseite, Online-Liste, Admin-Bereich.

## Die 3 Dinge, die du brauchst

| Datei / Ordner | Was es ist |
|---|---|
| `fertige-jars/1515client-2.0.0.jar` | die Mod (1515 Client) → kommt in den `mods`-Ordner |
| `server/1515client-Webseite-starten.bat` | startet Login-Server + Webseite (Doppelklick) |
| `server/public/` | Registrierung + Admin-Übersicht (laufen über den Server) |

## 1. Server starten (Webseite)

Doppelklick auf **`1515client\server\1515client-Webseite-starten.bat`**. Node.js liegt schon im Ordner
`server\node` – nichts zu installieren.

- **http://localhost:3000/** → **Anmelden** (Benutzername + Passwort) und **Registrieren** → führt zu Discord (DM an fynn1515)
- **http://localhost:3000/konto** → nach dem Login: Passwort ändern / abmelden
- **http://localhost:3000/admin** → **nur für dich**: wer gerade online ist, Accounts anlegen, sperren, löschen
- **Admin-Login:** `novaFynn1515` / `testnova1` (fest in `server.js`, Zeile 21–22)

Fenster offen lassen, solange du spielst.

## 2. Mod installieren

`1515client-2.0.0.jar` nach `C:\Users\Fynna\AppData\Roaming\.minecraft\mods` kopieren.
Alte Dateien mit dem Namen `novaclient-*.jar` vorher aus dem Ordner nehmen (sonst startet
der alte Client mit). Ist schon erledigt.
Fabric API ist schon drin. Profil `fabric-loader-0.18.4-1.21.11` starten.

`.minecraft\config\1515client.properties` ist schon angelegt mit `server_url=http://localhost:3000`.

## 3. Module in 1515 Client

Rechts-Shift öffnet das Menü. Kategorien als eigene Fenster mit Titelleiste,
Schalter pro Modul, Einstellungen per Rechtsklick.

| Kategorie | Module |
|---|---|
| Combat | KillAura, **CrystalAura**, **Surround**, **AutoTrap**, **AutoTotem** |
| Movement | Sprint, Speed, Flight, BoatFly, NoFall, **Velocity**, **Scaffold** |
| Render | Fullbright, ESP, BlockESP, Storage ESP, Tracer, **NoRender**, **CustomSky** |
| World | X-Ray, Chunk Finder, **Nuker** |
| Player | AutoTool, **AutoEat** |
| Misc | HUD, **Timer**, **Discord** |

Bedienung: **Linksklick** = Modul an/aus · **Rechtsklick** = Einstellungen ausklappen ·
Regler **ziehen** oder scrollen · **Rechts-Shift/Esc** = schließen.

**Oben rechts im Menü:** „Farbe“ öffnet die **Farbwahl** (Farbrad + Helligkeitsleiste +
Hex-Anzeige + Zufall). Gespeichert in `config/1515client-client.properties`.
„Discord“ öffnet den Discord-Link (aktuell Platzhalter `https://discord.gg/1515client`,
änderbar in `DiscordModule.java`).

**CustomSky** = eigener Himmel: Nacht (Krypton), Sternenhimmel, Wolkenmeer,
Sonnenuntergang, Mittag, Dunkelblau – plus Helligkeit (Nacht-Sicht als Verstärker).

## 4. Im Spiel anmelden

1. **Rechte Shift** (oder **Strg+L**) → Login-Fenster.
2. Button **„Registrieren (Webseite / Discord)“** öffnet die Webseite → dort auf „Auf Discord schreiben“.
3. Benutzername + Passwort im Spiel eingeben → **Login**.
4. Danach öffnet Rechte Shift das Nova-Menü mit allen Modulen.

Weitere Buttons: **„Ohne Login spielen“** (Offline-Modus, falls der Server aus ist).
Die Online-Liste sieht **nur du** im Admin-Bereich.

## 4. Admin-Bereich

- **gerade online** (grün, mit Minecraft-Name und „online seit“) + Anzahl Accounts
- alle Benutzer mit Minecraft-Name, Registrierung, zuletzt aktiv, Logins, Status
- **Zugang anlegen** (Name + Passwort) – das ist der **einzige** Weg, einen Account zu bekommen
- **Sperren / Entsperren**, **Löschen**
- **Nachricht** an einen Nutzer (erscheint im Spiel-Chat nach dem Login)
- letzte Logins

Selbstregistrierung gibt es nicht: Wer einen Account will, schreibt dir auf Discord.

## 5. Andere Spieler von außen?

`localhost` gilt nur auf deinem PC. Für Freunde: VPS oder Tunnel (z. B. playit.gg), dann
`server_url` in `1515client.properties` anpassen und beim Serverstart `PUBLIC_URL=https://deine-adresse` setzen.
`http://<server>/client.properties` liefert die richtige `server_url`.

## Selbst bauen

```sh
cd 1515 Client
sh ./gradlew build      # oder gradlew.bat build
```
JDK 21+ nötig. Ergebnis: `build/libs/1515client-2.0.0.jar`.

## Wichtig

X-Ray, ESP, KillAura und Flight sind auf den meisten öffentlichen Servern verboten – Ban-Gefahr.
Der Login ist Zugangsschutz, kein Kopierschutz.

## 5. Webseite & Zugänge

Die Webseite (`1515client-Webseite-starten.bat`) hat jetzt:

| Seite | Inhalt |
|---|---|
| `/` | Startseite wie bei großen Clients: großer Titel, Buttons „Jetzt holen“, „Anmelden“, „Discord“ |
| `/zugang` | „Jetzt holen“ führt hierher: Anleitung, dass man **fynn1515** auf Discord eine DM schicken muss (Name zum Kopieren + DM-Link). Kein freier Download. |
| `/modules` | alle 28 Module, nach Kategorie filterbar, Klick hebt ein Modul hervor |
| `/zugang` | enthält auch das **Anmeldeformular** (Benutzername + Passwort) |
| `/dashboard` | **nur nach Login erreichbar** – ohne Anmeldung leitet der Server direkt auf `/zugang?login=1` um. Im Dashboard oben rechts und in der Seitenleiste gibt es **„Abmelden“** (führt zurück zu `/zugang`). Enthält Download, Quick Start, Launcher, Systemanforderungen |
| `/konto` | Passwort ändern |
| `/admin` | Admin-Bereich (nur novaFynn1515) |

**Ein Zugang = eine Sitzung.** Solange der Zugang läuft (Spiel offen oder Dashboard
im Browser), bekommt jeder andere die Meldung „Dieser Zugang ist gerade aktiv“.
Wird es frei, kann man sich sofort neu anmelden:

| Ereignis | Wann ist der Zugang wieder frei? |
|---|---|
| Spiel geschlossen / beendet | sofort (Client meldet sich beim Schließen ab) |
| im Spiel auf „Abmelden“ (Menü oben rechts) oder Taste **Ende** | sofort |
| Dashboard-Tab geschlossen | sofort (Browser meldet sich beim Schließen ab) |
| Absturz / Internet weg | nach ca. 20 s (Spiel) bzw. 45 s (Browser), ohne Ping |

Damit das im Spiel funktioniert, schickt der Client alle **10 s** ein Lebenszeichen
(`/api/ping`).

**Neue Version veröffentlichen:** neue `.jar` nach `server/download/` legen und in
`server/server.js` die Zeile `const CLIENT_VERSION = '1.0.0';` anpassen – Dashboard
und Download-Button zeigen sie dann automatisch an.

**Neues Modul: Obsec** (Player) – Namen/Partikel/Bewegung clientseitig verschleiern.

## 6. Module: Client und Webseite immer gleich

Die Liste auf der Webseite (`/modules`) kommt live vom Server: `server/modules.json`,
abrufbar über `/api/modules`. Damit beide Seiten nie auseinanderlaufen:

**Nach jedem neuen Modul im Client einmal ausführen:**

```
cd 1515 Client
python sync-module-liste.py
```

Das Skript liest `ModuleManager.java`, schreibt `server/modules.json` neu und zeigt
die Liste an. Danach die Webseite neu laden (F5) – das neue Modul steht dort sofort.

Aktuell: **28 Module in 6 Kategorien**, identisch in Spiel und Webseite.
