# 1515client auf Vercel hosten

## Dateien
| Datei | Zweck |
|---|---|
| `api/index.js` | der komplette Server (Website, Login, Download, Admin) als Vercel-Funktion |
| `vercel.json` | leitet jede Adresse auf die Funktion um |
| `package.json` | keine Abhängigkeiten (reines Node) |

Seiten: `server/public/` · Download: `server/download/` · Module: `server/modules.json`

## Weg 1 – ohne Git (schnellster Weg)
1. Auf https://vercel.com anmelden (GitHub / Google / E-Mail)
2. **Add New… → Project → „Deploy without Git“** (bzw. Upload)
3. Ordner **`1515client`** auswählen (der mit `api/`, `server/`, `vercel.json`)
4. Deploy drücken – Framework wird automatisch erkannt

## Weg 2 – mit Git
```bash
cd 1515client
git init && git add . && git commit -m "1515client"
# auf GitHub pushen, in Vercel "Import Git Repository" wählen
```

## Nach dem Deploy
- Adresse: `https://<projekt>.vercel.app`
- In Vercel unter *Settings → Environment Variables*:
  **`PUBLIC_URL = https://<projekt>.vercel.app`** (damit der Client die richtige Adresse bekommt)
- Admin-Panel: `/admin` mit `novaFynn1515` / `testnova1`

## Grenzen auf Vercel (wichtig!)
1. **Daten sind nicht dauerhaft.** Vercel-Funktionen sind zustandslos; die `db.json` liegt in `/tmp`
   und kann jederzeit verschwinden. Für echte Nutzer braucht es eine Datenbank
   (Vercel KV / Upstash Redis) – sag Bescheid, dann baue ich das um.
2. **Download:** Dateien bis 4,5 MB gehen (unsere JAR hat 131 KB) – passt.
3. **Hobby-Plan ist kostenlos**, aber laut Vercel-AGB nicht für kommerzielle Nutzung.
4. **Login im Client** funktioniert nur, wenn der Client die Vercel-Adresse kennt:
   in `config/1515client.properties` unter `server=` eintragen.

---

## Admin-Panel auf Vercel

Das Admin-Panel liegt unter `/admin` – Login mit **`novaFynn1515`** / **`testnova1`**.

Es zeigt live:
- wer gerade online ist und **wie lange** (Minuten/Stunden)
- was die Person macht: **Singleplayer** (mit Weltname), **Multiplayer** (mit Server-Adresse), **im Menü**, **im Dashboard (Web)**
- seit wann sie in diesem Zustand ist, Client-Version, letzte Aktivität
- Nutzerverwaltung: anlegen, sperren, löschen, Passwort setzen, Nachricht schicken

### Dauerhafte Daten (wichtig!)
Vercel-Funktionen sind zustandslos. Ohne Datenbank liegen Nutzer und Sitzungen nur in `/tmp`
und sind nach kurzer Zeit weg. **So wird es dauerhaft (kostenlos):**

1. In Vercel: **Storage / Marketplace → Upstash → Redis** → *Create* (Free-Tier reicht)
2. Projekt verbinden → Vercel setzt automatisch `KV_REST_API_URL` und `KV_REST_API_TOKEN`
3. Redeploy (Deployments → … → Redeploy)

Der Server erkennt die Variablen selbst:
- mit Redis → alles bleibt dauerhaft gespeichert
- ohne Redis → läuft trotzdem, aber Daten sind flüchtig

Unterstützt werden `KV_REST_API_*` (Vercel KV) und `UPSTASH_REDIS_REST_*` (Upstash direkt).
