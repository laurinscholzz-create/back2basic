// Laden und Aufbereiten der Nachrichten. Fremde Texte werden nur als reiner Text weitergegeben.
const REPO_ROH = 'https://raw.githubusercontent.com/laurinscholzz-create/back2basic/main/';
const PRO_QUELLE = 8;
const MAX_LESEN = 10;

const suche = (q) => `https://news.google.com/rss/search?q=${encodeURIComponent(q)}&hl=de&gl=AT&ceid=AT:de`;

function sauber(html) {
  const doc = new DOMParser().parseFromString(html || '', 'text/html');
  doc.querySelectorAll('script,style').forEach((n) => n.remove());
  return doc.body.textContent.replace(/\s+/g, ' ').trim();
}

function kuerzen(text, max) {
  if (text.length <= max) return text;
  const schnitt = text.lastIndexOf(' ', max - 3);
  return text.slice(0, schnitt > max / 2 ? schnitt : max - 3).trim() + ' …';
}

const webAdresse = (url, basis) => {
  try { const u = new URL(url, basis); return /^https?:$/.test(u.protocol) ? u.href : ''; } catch { return ''; }
};

function leseFeed(xml, quelle) {
  const doc = new DOMParser().parseFromString(xml, 'text/xml');
  const items = [];
  for (const e of doc.querySelectorAll('item, entry')) {
    if (items.length >= MAX_LESEN) break;
    const kind = (...namen) => [...e.children].find((c) => namen.includes(c.nodeName));
    const text = (...namen) => kind(...namen)?.textContent || '';
    const links = [...e.children].filter((c) => c.nodeName === 'link');
    const link = links.find((l) => l.getAttribute('href') && (l.getAttribute('rel') || 'alternate') === 'alternate') || links[0];
    const bild = [...e.getElementsByTagName('*')].find((c) => ['enclosure', 'media:content', 'media:thumbnail'].includes(c.nodeName)
      && c.getAttribute('url') && (c.getAttribute('type') || 'image').startsWith('image'));
    const herkunft = text('source').trim();
    let titel = sauber(text('title'));
    let anriss = sauber(text('description', 'summary'));
    if (herkunft && titel.endsWith(' - ' + herkunft)) titel = titel.slice(0, -herkunft.length - 3);
    if (herkunft && anriss.startsWith(titel)) anriss = '';
    const lang = sauber(text('content:encoded', 'content'));
    const item = {
      quelle, herkunft, titel,
      text: kuerzen(anriss, 320),
      voll: kuerzen(lang.length > anriss.length ? lang : anriss, 1200),
      link: webAdresse(link?.getAttribute('href') || link?.textContent.trim()),
      bild: webAdresse(bild?.getAttribute('url')),
    };
    if (item.titel && item.link) items.push(item);
  }
  return items;
}

async function heuteVor(art) {
  const jetzt = new Date();
  const tag = String(jetzt.getMonth() + 1).padStart(2, '0') + '/' + String(jetzt.getDate()).padStart(2, '0');
  for (const sprache of ['de', 'en']) {
    try {
      const json = JSON.parse(await desktop.laden(`https://api.wikimedia.org/feed/v1/wikipedia/${sprache}/onthisday/${art}/${tag}`));
      // Die Geburtstagsliste ist lang und nach Jahr sortiert: quer durch die Zeit auswählen
      const schritt = art === 'births' ? Math.max(1, Math.floor(json.births.length / PRO_QUELLE)) : 1;
      return json[art].filter((_, i) => i % schritt === 0).slice(0, MAX_LESEN).map((o) => {
        const seite = o.pages?.[0];
        const voll = seite?.extract || '';
        return {
          quelle: `Heute vor ${jetzt.getFullYear() - o.year} Jahren${art === 'births' ? ' geboren' : ''}`, herkunft: String(o.year), titel: o.text,
          text: kuerzen(voll, 320), voll, link: seite?.content_urls?.desktop?.page || `https://${sprache}.wikipedia.org`,
          bild: webAdresse(seite?.thumbnail?.source), wiki: true,
        };
      });
    } catch { /* nächste Sprache versuchen */ }
  }
  return [];
}

// feed = "Name=Adresse|Ersatzadresse"
async function ladeQuelle(feed, stadt) {
  const trenn = feed.indexOf('=');
  const name = feed.slice(0, trenn);
  for (const ziel of feed.slice(trenn + 1).split('|')) {
    try {
      let items;
      if (ziel === 'wiki') items = await heuteVor('selected');
      else if (ziel === 'wikibirths') items = await heuteVor('births');
      else if (ziel === 'discover') {
        const q = ENTDECKEN[Math.floor(Math.random() * ENTDECKEN.length)];
        items = leseFeed(await desktop.laden(suche(q)), 'Entdeckt: ' + q);
      } else if (ziel.startsWith('gn:')) items = leseFeed(await desktop.laden(suche(ziel.slice(3).replaceAll('{CITY}', stadt))), name);
      else items = leseFeed(await desktop.laden(ziel), name);
      if (items.length) return items;
    } catch { /* Ersatzadresse versuchen */ }
  }
  return [];
}

// Mehr Text und ein Bild von der Originalseite (bei Google-News-Weiterleitungen nicht möglich)
async function ladeArtikel(item) {
  if (item.wiki || item.absaetze || new URL(item.link).hostname === 'news.google.com') return;
  const doc = new DOMParser().parseFromString(await desktop.laden(item.link), 'text/html');
  if (!item.bild) item.bild = webAdresse(doc.querySelector('meta[property="og:image"], meta[name="og:image"]')?.content, item.link);
  const absaetze = [];
  let laenge = 0;
  for (const p of doc.querySelectorAll('p')) {
    const t = p.textContent.replace(/\s+/g, ' ').trim();
    if (t.length < 70 || /Cookie|©|Newsletter/.test(t) || absaetze.includes(t)) continue;
    absaetze.push(t);
    laenge += t.length;
    if (laenge > 12000) break;
  }
  if (laenge > item.voll.length + 100) item.absaetze = absaetze;
}

// Wöchentlich neue Themen aus content.json, dieselbe Datei wie bei der Android-App
function neueInhalte(json) {
  try {
    const o = JSON.parse(json);
    for (const t of o.topics || []) {
      if (!t.name || !t.feeds?.length || THEMEN.some((x) => x.name === t.name)) continue;
      THEMEN.push({ name: t.name, hint: t.hint || '', feeds: t.feeds });
      const gruppe = t.group || 'Entdeckt';
      let g = GRUPPEN.find((x) => x.name === gruppe);
      if (!g) { g = { name: gruppe, farbe: '#d8c890', themen: [] }; GRUPPEN.splice(GRUPPEN.length - 1, 0, g); }
      g.themen.push(t.name);
    }
    for (const [name, feeds] of Object.entries(o.extra || {})) {
      const t = THEMEN.find((x) => x.name === name);
      if (t) for (const f of feeds) if (!t.feeds.includes(f)) t.feeds.push(f);
    }
    for (const d of o.discover || []) if (!ENTDECKEN.includes(d)) ENTDECKEN.push(d);
  } catch { /* alte Themen behalten */ }
}
