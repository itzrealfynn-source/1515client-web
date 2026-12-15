// Baut eine einzige HTML-Datei mit allen Seiten (index, modules, zugang, discord, dashboard, konto, admin)
const fs = require('fs');
const path = require('path');
const dir = path.join(__dirname, 'public');
const pages = [
  ['index', 'Start'], ['modules', 'Module'], ['zugang', 'Zugang'],
  ['discord', 'Discord'], ['dashboard', 'Dashboard'], ['konto', 'Konto'], ['admin', 'Admin']
];

// Seitenrumpf + Styles je Seite einsammeln
const parts = [];
let sharedHead = '';
for (const [name, title] of pages) {
  const raw = fs.readFileSync(path.join(dir, name + '.html'), 'utf8');
  const head = (raw.match(/<head[^>]*>([\s\S]*?)<\/head>/i) || [, ''])[1];
  const style = (head.match(/<style[^>]*>([\s\S]*?)<\/style>/i) || [, ''])[1];
  const metas = [...head.matchAll(/<meta[^>]*(?:name|property)="(description|og:[a-z]+|twitter:card)"[^>]*content="([^"]*)"[^>]*>/gi)]
    .map(m => '<meta ' + (m[1].startsWith('og:') ? 'property' : 'name') + '="' + m[1] + '" content="' + m[2] + '">').join('\n');
  const canonical = (head.match(/<link rel="canonical"[^>]*>/i) || [''])[0];
  const body = (raw.match(/<body[^>]*>([\s\S]*?)<\/body>/i) || [, ''])[1];
  const scripts = [...body.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/gi)].map(m => m[1]).join('\n');
  const html = body.replace(/<script[^>]*>[\s\S]*?<\/script>/gi, '');
  parts.push({ name, title, style, html, scripts, metas, canonical });
  if (!sharedHead) sharedHead = head;
}

const nav = pages.map(([n, t]) => `<a href="#${n}" data-page="${n}">${t}</a>`).join('');

const out = `<!DOCTYPE html>
<html lang="de">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>1515client – Website</title>
<meta name="description" content="1515client – Fabric-Client für Minecraft 1.21.11. 27 Module, Crystal-PvP, CustomSky, Slots, HUD.">
<meta property="og:title" content="1515client">
<meta property="og:description" content="Der stärkste Client für Minecraft 1.21.11 – 27 Module, Crystal-PvP, CustomSky.">
<meta property="og:type" content="website">
<style>
/* ---------- Umschalter / Navigation ---------- */
#pagenav{position:fixed;top:0;left:0;right:0;z-index:9999;display:flex;gap:4px;flex-wrap:wrap;
  padding:6px 10px;background:rgba(8,11,16,.92);backdrop-filter:blur(12px);
  border-bottom:1px solid rgba(255,255,255,.08);font:12.5px "Segoe UI",system-ui,sans-serif}
#pagenav a{color:#8B98A8;text-decoration:none;padding:5px 10px;border-radius:7px}
#pagenav a:hover{background:rgba(255,255,255,.06);color:#E8EEF7}
#pagenav a.on{background:rgba(77,208,225,.14);color:#4DD0E1}
.page{display:none;padding-top:34px}
.page.on{display:block}
${parts.map(p => '/* ===== ' + p.name + ' ===== */\n' + p.style).join('\n')}
</style>
</head>
<body>
<nav id="pagenav">${nav}</nav>
${parts.map(p => `<!-- ==== Seite ${p.name} ==== -->
${p.metas}
${p.canonical}
<div class="page" id="page-${p.name}">
${p.html}
</div>`).join('\n')}
<script>
(function(){
  var pages = ${JSON.stringify(parts.map(p => p.name))};
  function show(n){
    if (pages.indexOf(n) < 0) n = 'index';
    pages.forEach(function(p){
      document.getElementById('page-' + p).classList.toggle('on', p === n);
      document.querySelector('#pagenav a[data-page="' + p + '"]').classList.toggle('on', p === n);
    });
    window.scrollTo(0,0);
  }
  document.querySelectorAll('#pagenav a').forEach(function(a){
    a.addEventListener('click', function(e){ e.preventDefault(); location.hash = a.dataset.page; });
  });
  window.addEventListener('hashchange', function(){ show(location.hash.replace('#','')); });
  show(location.hash.replace('#','') || 'index');
})();
</script>
${parts.map(p => p.scripts ? `<script>\n/* ${p.name} */\n${p.scripts}\n</script>` : '').join('\n')}
</body>
</html>`;
fs.writeFileSync(path.join(__dirname, '..', '1515client-website.html'), out, 'utf8');
console.log('geschrieben:', (out.length / 1024).toFixed(0) + ' KB');
