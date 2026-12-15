// 1515 Client - Serverstarter (laeuft ohne Admin-Rechte, prueft sich selbst)
// Aufruf:  node start.js      (die .bat ruft das hier auf)
const { spawn, spawnSync } = require('child_process');
const http = require('http');
const path = require('path');
const fs = require('fs');

const PORT = Number(process.env.PORT || 3000);
const DIR = __dirname;
const NODE = path.join(DIR, 'node', 'node.exe');
const SERVER = path.join(DIR, 'server.js');

const say = (t) => console.log(t);

// 1) Node.js vorhanden?
if (!fs.existsSync(NODE)) {
  say('');
  say('FEHLER: node\\node.exe fehlt.');
  say('Loesung: Node.js von https://nodejs.org/ installieren (LTS, "Add to PATH" ankreuzen)');
  say('oder den Ordner "node" aus einer Sicherung wiederherstellen.');
  process.exit(1);
}

// 2) Laeuft schon etwas auf dem Port?
function probe(cb) {
  const req = http.get({ host: '127.0.0.1', port: PORT, path: '/api/health', timeout: 2500 }, res => {
    let d = ''; res.on('data', c => d += c); res.on('end', () => cb(true, d));
  });
  req.on('error', () => cb(false, null));
  req.on('timeout', () => { req.destroy(); cb(false, null); });
}

function openBrowser(url) {
  try {
    spawn('rundll32', ['url.dll,FileProtocolHandler', url], { detached: true, stdio: 'ignore' }).unref();
  } catch (e) { /* egal */ }
}

function start() {
  say('');
  say('  Nova-Server wird gestartet ...');
  say('');
  const child = spawn(NODE, [SERVER], { cwd: DIR, stdio: 'inherit' });
  let up = false;

  const warten = setInterval(() => {
    probe(ok => {
      if (ok && !up) {
        up = true;
        clearInterval(warten);
        say('');
        say('  ==================================================');
        say(`   Webseite:   http://localhost:${PORT}/`);
        say(`   Admin:      http://localhost:${PORT}/admin   (novaFynn1515)`);
        say('');
        say('   FENSTER OFFEN LASSEN - sonst ist die Seite offline.');
        say('   Beenden: Fenster schliessen oder Strg+C.');
        say('  ==================================================');
        say('');
        openBrowser('http://localhost:' + PORT + '/');
      }
    });
  }, 800);

  child.on('exit', (code) => {
    clearInterval(warten);
    say('');
    say(`  Server beendet (Code ${code}). Webseite ist jetzt offline.`);
    say('  Neu starten: diese Datei nochmal doppelklicken.');
    process.exit(code || 0);
  });

  process.on('SIGINT', () => { child.kill(); process.exit(0); });
}

// 3) Schon am Laufen? Dann nur Browser oeffnen, keinen zweiten Server starten.
probe((ok) => {
  if (ok) {
    say('');
    say('  Der Server laeuft bereits - ich oeffne nur den Browser.');
    say(`   Webseite:   http://localhost:${PORT}/`);
    openBrowser('http://localhost:' + PORT + '/');
    setTimeout(() => process.exit(0), 1500);
  } else {
    start();
  }
});
