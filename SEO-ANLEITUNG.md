# 1515client – Veröffentlichen & bei Google eintragen

## 1. Domain (einmalig)
`1515client.de` bei einem Registrar kaufen (z. B. IONOS, Namecheap, Cloudflare).
Danach im ganzen Projekt die Adresse ersetzen:

- `server/public/robots.txt` → Zeile `Sitemap:`
- `server/public/sitemap.xml` → alle `<loc>`
- in jeder Seite das `<link rel="canonical">` und `og:url`

Suchen & ersetzen: `https://1515client.de` → deine echte Adresse.

## 2. Dateien, die hochgeladen werden
Aus `server/public/`:

| Datei | Zweck |
|---|---|
| `index.html`, `modules.html`, `zugang.html`, `discord.html` | die öffentlichen Seiten |
| `dashboard.html`, `konto.html` | nur nach Login erreichbar |
| `admin.html` | nur Admin, `noindex` gesetzt |
| `robots.txt` | erlaubt Google die öffentlichen Seiten, sperrt /admin, /dashboard, /konto, /api |
| `sitemap.xml` | Liste der 4 öffentlichen Seiten |

Nur statisches Hosting? Dann funktionieren Login, Download und Admin **nicht** (die brauchen `server.js`).
Für die volle Seite: Node.js-Hosting, Start mit `node start.js`, Port 3000.

## 3. Bei Google eintragen (Search Console)
1. https://search.google.com/search-console → „Property hinzufügen“ → **Domain** `1515client.de`
2. Bestätigung: **DNS-TXT-Eintrag** beim Registrar anlegen (oder HTML-Datei ins Web-Root legen –
   der Server liefert `google….html` aus `public/` automatisch aus)
3. Nach Bestätigung: **Sitemaps** → `https://1515client.de/sitemap.xml` eintragen
4. **URL-Prüfung** für die Startseite → „Indexierung beantragen“

Indexierung dauert meist einige Tage bis Wochen.

## 4. Was Google sieht
- `robots.txt`: `/`, `/modules`, `/zugang`, `/discord` frei – `/admin`, `/dashboard`, `/konto`, `/api/` gesperrt
- Alle Seiten haben `title`, `description`, `canonical` und Open-Graph-Tags
- Admin/Dashboard/Konto zusätzlich `noindex`

## 5. Nicht vergessen
Die Seite ist ein Cheat-Client. Werbung über Google Ads ist damit nicht möglich (Verstoß gegen die
Richtlinien), und die organische Indexierung kann eingeschränkt sein. Discord + Dashboard bleiben der
sichere Hauptweg für Zugänge.
