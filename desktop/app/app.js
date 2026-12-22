// ---------- Speicher (alles bleibt auf diesem Computer) ----------
const speicher = {
  lies(name, sonst) { try { return JSON.parse(localStorage.getItem(name)) ?? sonst; } catch { return sonst; } },
  schreib(name, wert) { localStorage.setItem(name, JSON.stringify(wert)); },
};
let gewaehlt = new Set(speicher.lies('themen', []));
let eigene = speicher.lies('eigene', []);
let stadt = speicher.lies('stadt', 'Graz');
let notizen = speicher.lies('notizen', []);
let gewicht = speicher.lies('gewicht', {});
let items = speicher.lies('feed', []);
let seite = 'feed', filter = null, offen = null, notizOffen = -1, geaendert = false, meldung = '', ladeNr = 0;

const SCHRIFTEN = { serif: 'Serif', schreibmaschine: 'Schreibmaschine', schmal: 'Schmal', klar: 'Klar', handschrift: 'Handschrift' };

// Wappen und Grundbild je Thema, gleiche Zuordnung wie in der Android-App
const BILDER = {
  oesterreich: ['Nachrichten Österreich'], deutschland: ['Nachrichten Deutschland'],
  geburtstag: ['Geburtstage heute'],
  geschichte: ['Heute vor X Jahren', 'Geschichte & Archäologie', 'Antike Kulturen', 'Griechenland'],
  kelten: ['Kelten'],
  china: ['Chinesische Kultur', 'Asiatische Kultur'],
  ki: ['KI & Technik'],
  medizin: ['Medizin & Gesundheit'],
  tcm: ['TCM'],
  physik: ['Physik'],
  mathe: ['Mathe', 'Mathe-Facts', 'Mathe-Mysterien', 'Wissenschaft'],
  musik: ['Musik', 'Rap-News', 'Rock', 'Metal'],
  spiele: ['Videospiele', 'GTA 6', 'Pokémon', 'Magic: The Gathering', 'Zelda', 'Minecraft', 'Nintendo', 'PlayStation & Xbox', 'Brettspiele'],
  videos: ['YouTube-Vorschläge'],
  mysterien: ['Verschwörungen & Aliens', 'Entdecken'],
  psychologie: ['Psychologie', 'C. G. Jung'],
  spiritualitaet: ['Spiritualität'],
  islam: ['Islam'], christentum: ['Christentum'],
  religionen: ['Religionen weltweit', 'Buddhismus', 'Judentum', 'Hinduismus', 'Taoismus', 'Naturreligionen'],
  stadt: ['Meine Stadt: aktuell', 'Fakten über meine Umgebung'],
  feiertage: ['Feiertage weltweit'], japan: ['Japan'], mittelalter: ['Mittelalter'], mythen: ['Mythen & Sagen'],
};
const istGraz = () => stadt.toLowerCase() === 'graz';
function bildName(thema) {
  const name = Object.keys(BILDER).find((k) => BILDER[k].includes(thema));
  // Der Uhrturm passt nur zu Graz
  if (name === 'stadt' && !istGraz()) return thema === 'Meine Stadt: aktuell' ? 'nachrichten' : 'geschichte';
  return name;
}

// ---------- Hilfen ----------
const $ = (id) => document.getElementById(id);

function el(tag, klasse, inhalt, klick) {
  const e = document.createElement(tag);
  if (klasse) e.className = klasse;
  if (inhalt != null) e.append(...(Array.isArray(inhalt) ? inhalt : [inhalt]));
  if (klick) { if (tag === 'button') e.type = 'button'; e.addEventListener('click', klick); }
  return e;
}
const pille = (text, an, klick) => {
  const b = el('button', 'pille' + (an ? ' an' : ''), text, klick);
  return b;
};
const gruppeVon = (thema) => { const i = GRUPPEN.findIndex((g) => g.themen.includes(thema)); return i < 0 ? GRUPPEN.length - 1 : i; };
const farbe = (e, thema) => { e.style.setProperty('--farbe', GRUPPEN[gruppeVon(thema)].farbe); return e; };

function bild(thema, klasse) {
  const name = bildName(thema);
  if (!name || name === 'nachrichten') return null; // dafür gibt es nur ein Grundbild, kein Wappen
  const i = el('img', klasse);
  i.src = `bilder/wappen/${name}.webp`;
  i.alt = '';
  return i;
}

const FUELLWOERTER = new Set(['werden', 'wurden', 'worden', 'können', 'sollen', 'müssen', 'sagte', 'gegen', 'zwischen', 'einen', 'einem', 'einer',
  'wieder', 'bereits', 'warum', 'welche', 'dieser', 'diese', 'neuen', 'neues', 'unter', 'schon', 'immer']);
const wichtig = (titel, min) => [...titel.matchAll(new RegExp(`\\p{L}[\\p{L}-]{${min - 1},}`, 'gu'))].map((m) => m[0])
  .filter((w) => !FUELLWOERTER.has(w.toLowerCase())).sort((a, b) => b.length - a.length);

// Zahlen und die zwei längsten Wörter der Überschrift in Gold
function goldTitel(titel) {
  const gold = new Set(wichtig(titel, 6).slice(0, 2));
  return titel.split(/(\p{L}[\p{L}-]+|\d[\d.,]*)/u).map((t) => (gold.has(t) || /^\d/.test(t) ? el('em', '', t) : t));
}

const alsTag = (t) => t.toLowerCase().replaceAll('ä', 'ae').replaceAll('ö', 'oe').replaceAll('ü', 'ue').replaceAll('ß', 'ss').replace(/[^a-z0-9]/g, '') || 'news';
const hashtags = (it) => [...new Set([it.thema, ...wichtig(it.titel, 5)].map(alsTag))].slice(0, 3);
const herkunft = (it) => (it.herkunft ? `${it.quelle} · ${it.herkunft}` : it.quelle);
const lerne = (it, n) => { gewicht[it.schluessel] = (gewicht[it.schluessel] || 0) + n; speicher.schreib('gewicht', gewicht); };

// ---------- Laden ----------
function quellen() {
  const l = [];
  for (const t of THEMEN) if (gewaehlt.has(t.name)) for (const f of t.feeds) if (!f.endsWith('=none')) l.push({ thema: t.name, feed: f });
  for (const o of eigene) l.push({ thema: o, feed: `${o.replaceAll('=', ' ')}=gn:${o.replaceAll('|', ' ')}` });
  return l;
}

async function laden() {
  const nr = ++ladeNr;
  geaendert = false;
  const alle = quellen();
  const themen = new Set(alle.map((q) => q.thema));
  items = items.filter((it) => themen.has(it.thema));
  if (filter && !themen.has(filter)) filter = null;
  if (!alle.length) { meldung = ''; speicher.schreib('feed', items); if (!gewaehlt.size) seite = 'themen'; zeige(); return; }
  meldung = 'Lade deinen Feed …';
  zeige();
  const fehlt = [];
  const neu = [];
  await Promise.all(alle.map(async ({ thema, feed }) => {
    const schluessel = feed.split('=')[0];
    const w = gewicht[schluessel] || 0;
    const gefunden = await ladeQuelle(feed, stadt);
    if (!gefunden.length) fehlt.push(schluessel);
    // Was du oft öffnest, kommt öfter und weiter oben
    gefunden.slice(0, PRO_QUELLE + Math.min(4, Math.floor(w / 2)))
      .forEach((it, i) => neu.push({ ...it, thema, schluessel, rang: (i + 0.5) / (1 + 0.35 * w) }));
  }));
  if (nr !== ladeNr) return;
  if (neu.length) {
    const folge = [...themen];
    neu.sort((a, b) => gruppeVon(a.thema) - gruppeVon(b.thema) || folge.indexOf(a.thema) - folge.indexOf(b.thema) || a.rang - b.rang);
    items = neu;
    speicher.schreib('feed', items);
    meldung = fehlt.length ? `Nicht erreichbar: ${fehlt.join(', ')}` : '';
  } else meldung = items.length ? 'Offline – letzter Stand' : 'Gerade nichts erreichbar. Bist du online?';
  zeigeSeitenleiste();
  if (seite === 'feed') zeigeListe();
}

// ---------- Seitenleiste ----------
function gehe(ziel, thema = null) {
  speichereNotiz();
  const wechsel = seite !== ziel;
  seite = ziel;
  filter = thema;
  if (wechsel) offen = null;
  if (ziel === 'feed' && geaendert) laden(); else zeige();
  $('liste').scrollTop = 0;
}

function zeigeSeitenleiste() {
  $('nav').replaceChildren(...[['feed', 'Feed'], ['themen', 'Themen'], ['notizen', 'Notizen']]
    .map(([s, name]) => pille(name, seite === s, () => gehe(s))));
  const themen = [...new Set(items.map((it) => it.thema))];
  $('themenliste').replaceChildren(...themen.map((t) => {
    const b = farbe(el('button', 'thema' + (filter === t ? ' an' : ''), null, () => gehe('feed', filter === t ? null : t)), t);
    b.append(bild(t, 'mini') || el('span', 'punkt'), el('span', '', t));
    return b;
  }));
}

function zeige() {
  document.body.dataset.seite = seite;
  zeigeSeitenleiste();
  zeigeListe();
  zeigeLeser();
}

function zeigeListe() {
  const l = $('liste');
  if (seite === 'themen') l.replaceChildren(...themenSeite());
  else if (seite === 'notizen') l.replaceChildren(...notizenListe());
  else l.replaceChildren(...feedSeite());
}

// ---------- Feed ----------
function abschnitt(thema) {
  const a = farbe(el('div', 'abschnitt'), thema);
  const b = bild(thema, 'medaillon');
  if (b) a.append(b);
  a.append(el('h2', '', thema), el('i'));
  return a;
}

function karte(it) {
  const k = farbe(el('button', 'karte' + (it === offen ? ' an' : ''), null, () => oeffne(it)), it.thema);
  k.append(el('span', 'quelle', herkunft(it)), el('strong', '', goldTitel(it.titel)));
  if (it.text) k.append(el('span', 'anriss', it.text));
  k.append(el('span', 'tags', hashtags(it).map((t) => '#' + t).join('   ')));
  return k;
}

function feedSeite() {
  const aus = [el('p', 'status', meldung || new Date().toLocaleDateString('de-AT', { weekday: 'long', day: 'numeric', month: 'long' }))];
  for (const t of new Set(items.map((it) => it.thema))) {
    if (filter && t !== filter) continue;
    const seine = items.filter((it) => it.thema === t);
    const sichtbar = filter ? seine : seine.slice(0, 3);
    aus.push(abschnitt(t), ...sichtbar.map(karte));
    if (seine.length > sichtbar.length) aus.push(el('div', 'rechts', pille(`Mehr zu ${t} (${seine.length - sichtbar.length})`, false, () => gehe('feed', t))));
  }
  if (gewaehlt.has('YouTube-Vorschläge') && !filter) {
    aus.push(abschnitt('YouTube-Vorschläge'), el('div', 'reihe', [...new Set(items.map((it) => it.thema))].slice(0, 6)
      .map((t) => farbe(pille('▶ ' + t, false, () => youtube(/^(Nachrichten|Meine Stadt)/.test(t) ? t : t + ' Doku')), t))));
  }
  return aus;
}

const youtube = (q) => desktop.oeffnen('https://www.youtube.com/results?search_query=' + encodeURIComponent(q));

// ---------- Artikel ----------
function oeffne(it) {
  offen = it;
  lerne(it, 1);
  document.querySelectorAll('.karte.an').forEach((k) => k.classList.remove('an'));
  if (seite === 'feed') {
    const oben = $('liste').scrollTop;
    zeigeListe();
    $('liste').scrollTop = oben;
  }
  zeigeLeser();
  $('leser').scrollTop = 0;
  ladeArtikel(it).then(() => { if (offen === it) zeigeLeser(); }).catch(() => {});
}

// Eigenes Bild des Artikels, sonst das Grundbild zum Thema
function titelbildFuer(it) {
  const name = bildName(it.thema);
  if (!it.bild && !name) return null;
  const i = el('img', 'titelbild');
  i.alt = '';
  const grund = () => { i.classList.add('grund'); i.src = `bilder/grund/${name}.webp`; };
  if (it.bild) {
    i.addEventListener('error', () => (name ? grund() : i.remove()), { once: true });
    i.src = it.bild;
  } else grund();
  return i;
}

function zeigeLeser(alles = false) {
  const l = $('leser');
  if (seite === 'themen') { l.replaceChildren(); return; }
  if (seite === 'notizen') { l.replaceChildren(notizOffen >= 0 ? notizFeld() : leer('Wähl eine Notiz oder schreib eine neue.')); return; }
  if (!offen) { l.replaceChildren(leer('Wähl links einen Artikel.')); return; }
  const it = offen;
  const a = farbe(el('article'), it.thema);
  const titelbild = titelbildFuer(it);
  if (titelbild) a.append(titelbild);
  a.append(el('span', 'quelle', herkunft(it)), el('h2', '', goldTitel(it.titel)), el('p', 'tags', hashtags(it).map((t) => '#' + t).join('   ')));
  const absaetze = it.absaetze || [it.voll || it.text || 'Für diesen Artikel gibt es nur den Titel. Klick auf „Original“.'];
  const text = el('div', 'text', (alles ? absaetze : absaetze.slice(0, 6)).map((p) => el('p', '', p)));
  a.append(text);
  if (!alles && absaetze.length > 6) a.append(pille('Weiterlesen', true, () => zeigeLeser(true)));
  a.append(el('div', 'reihe', [
    pille('Original', true, () => { lerne(it, 2); desktop.oeffnen(it.link); }),
    pille('Notiz', false, (e) => { neueNotiz(`${it.titel}\n${it.text}\n${it.link}`); e.target.textContent = 'Gemerkt ✓'; e.target.disabled = true; }),
    pille('▶ Videos dazu', false, () => youtube(hashtags(it).join(' '))),
  ]));
  const tags = hashtags(it).slice(1);
  const aehnlich = items.filter((o) => o !== it && (o.thema === it.thema || hashtags(o).some((t) => tags.includes(t)))).slice(0, 4);
  l.replaceChildren(a);
  if (aehnlich.length) l.append(el('h3', 'aehnlich', 'Ähnliche Artikel'), el('div', 'raster', aehnlich.map((o) => {
    const k = farbe(el('button', 'karte klein', null, () => oeffne(o)), o.thema);
    k.append(el('span', 'quelle', o.quelle), el('strong', '', o.titel));
    return k;
  })));
}

function leer(hinweis) {
  const uhr = el('div', 'uhr gross');
  const d = el('div', 'leer', [uhr, el('p', 'spruch', 'Gib der Zeit die Würde zurück.'), el('p', '', hinweis)]);
  maleUhr(uhr);
  return d;
}

// ---------- Themen ----------
function merkeThemen() {
  speicher.schreib('themen', [...gewaehlt]);
  speicher.schreib('eigene', eigene);
  geaendert = true;
}

function themenSeite() {
  const aus = [el('h2', 'gross', 'Was interessiert dich?'), el('p', 'status', 'Klick zum An- und Ausschalten.')];
  for (const g of GRUPPEN.slice(0, -1)) {
    const reihe = el('div', 'reihe', g.themen.map((name) => {
      const t = THEMEN.find((x) => x.name === name);
      const b = farbe(pille('', gewaehlt.has(name), () => {
        if (!gewaehlt.delete(name)) gewaehlt.add(name);
        b.classList.toggle('an', gewaehlt.has(name));
        b.setAttribute('aria-pressed', gewaehlt.has(name));
        merkeThemen();
      }), name);
      b.classList.add('wahl');
      b.setAttribute('aria-pressed', gewaehlt.has(name));
      if (t?.hint) b.title = t.hint;
      b.append(...[bild(name, 'mini'), name].filter(Boolean));
      return b;
    }));
    const h = el('h3', 'gruppe', g.name);
    h.style.setProperty('--farbe', g.farbe);
    aus.push(h, reihe);
  }

  const reihe = el('div', 'reihe');
  const fuelle = () => reihe.replaceChildren(...eigene.map((o) => pille(o + '  ×', true, () => { eigene = eigene.filter((x) => x !== o); merkeThemen(); fuelle(); })));
  const dazu = (text) => {
    for (const w of text.split(',').map((x) => x.trim())) if (w.length > 1 && !eigene.includes(w)) eigene.push(w);
    merkeThemen();
    fuelle();
  };
  fuelle();
  const feld = eingabe('z. B. Stoizismus, Mondfahrt', '');
  const form = el('form', 'zeile', [feld, el('button', 'pille an', '+')]);
  form.addEventListener('submit', (e) => { e.preventDefault(); dazu(feld.value); feld.value = ''; });
  const vorschlaege = [...ENTDECKEN].filter((q) => !eigene.includes(q)).sort(() => Math.random() - 0.5).slice(0, 6);
  const ort = eingabe('Stadt', stadt);
  ort.addEventListener('input', () => { stadt = ort.value.trim() || 'Graz'; speicher.schreib('stadt', stadt); geaendert = true; });
  aus.push(el('h3', 'gruppe', 'Eigene Begriffe'), reihe, form,
    el('p', 'status', 'Vorschläge'), el('div', 'reihe', vorschlaege.map((q) => pille('+ ' + q, false, (e) => { dazu(q); e.target.remove(); }))),
    el('h3', 'gruppe', 'Deine Stadt'), el('div', 'zeile', ort),
    el('div', 'fertig', pille('Feed laden', true, () => { geaendert = true; gehe('feed'); })));
  return aus;
}

function eingabe(hinweis, wert) {
  const i = el('input', 'feld');
  i.placeholder = hinweis;
  i.setAttribute('aria-label', hinweis);
  i.value = wert;
  return i;
}

// ---------- Notizen ----------
const sichereNotizen = () => speicher.schreib('notizen', notizen);
function neueNotiz(text) { notizen.unshift({ text, datum: Date.now() }); sichereNotizen(); }

function speichereNotiz() {
  // Leere Notizen verschwinden beim Verlassen
  notizen = notizen.filter((n) => n.text.trim());
  notizOffen = -1;
  sichereNotizen();
}

function waehleNotiz(n) {
  speichereNotiz();
  notizOffen = notizen.indexOf(n);
  zeigeListe();
  zeigeLeser();
  document.querySelector('textarea')?.focus();
}

function notizenListe() {
  const kopf = el('div', 'kopf', [el('h2', 'gross', 'Notizen'), pille('+ Neu', true, () => {
    speichereNotiz();
    neueNotiz('');
    notizOffen = 0;
    zeigeListe();
    zeigeLeser();
    document.querySelector('textarea').focus();
  })]);
  if (!notizen.length) return [kopf, el('p', 'status', 'Noch leer. Klick auf „+ Neu“ oder bei einem Artikel auf „Notiz“.')];
  return [kopf, ...notizen.map((n, i) => {
    const [titel, ...rest] = n.text.split('\n');
    const k = el('button', 'karte' + (i === notizOffen ? ' an' : ''), null, () => waehleNotiz(n));
    k.append(el('span', 'quelle', new Date(n.datum).toLocaleDateString('de-AT', { dateStyle: 'medium' })), el('strong', '', titel || 'Ohne Titel'));
    if (rest.join('').trim()) k.append(el('span', 'anriss', rest.join(' ').trim()));
    return k;
  })];
}

function notizFeld() {
  const n = notizen[notizOffen];
  const feld = el('textarea');
  feld.value = n.text;
  feld.placeholder = 'Titel\nDeine Gedanken …';
  feld.setAttribute('aria-label', 'Notiz');
  feld.addEventListener('input', () => { n.text = feld.value; sichereNotizen(); zeigeListe(); });
  let sicher = false;
  const weg = pille('Löschen', false, () => {
    if (!sicher) { sicher = true; weg.textContent = 'Wirklich löschen?'; return; }
    notizen = notizen.filter((x) => x !== n);
    speichereNotiz();
    zeigeListe();
    zeigeLeser();
  });
  return el('div', 'notiz', [feld, el('div', 'reihe', [weg])]);
}

// ---------- Modus (Dark oder Gold) und Schrift ----------
function setzeModus() {
  const modus = speicher.lies('modus', 'dark');
  document.body.dataset.modus = modus;
  document.body.dataset.titel = speicher.lies('schrift-titel', 'serif');
  document.body.dataset.text = speicher.lies('schrift-text', 'serif');
  $('modus').textContent = modus === 'dark' ? '☀ Gold' : '☾ Dark';
  $('modus').title = modus === 'dark' ? 'Zum Gold Mode wechseln' : 'Zum Dark Mode wechseln';
  maleHintergrund();
}

function wechsleModus() {
  speicher.schreib('modus', speicher.lies('modus', 'dark') === 'dark' ? 'gold' : 'dark');
  setzeModus();
}

function zeigeSchrift() {
  const wahl = (titel, name) => [el('h3', 'gruppe', titel), el('div', 'reihe', Object.entries(SCHRIFTEN)
    .map(([k, text]) => pille(text, speicher.lies(name, 'serif') === k, () => { speicher.schreib(name, k); setzeModus(); zeigeSchrift(); })))];
  const d = $('schrift-dialog');
  d.replaceChildren(...wahl('Schrift Überschriften', 'schrift-titel'), ...wahl('Schrift Text', 'schrift-text'),
    el('div', 'fertig', pille('Fertig', true, () => d.close())));
  if (!d.open) d.showModal();
}

// ---------- Uhr und Zahnräder ----------
function zahnrad(cx, cy, r, zaehne) {
  let d = '';
  for (let i = 0; i < zaehne * 4; i++) {
    const w = (Math.PI * 2 * i) / (zaehne * 4), rr = i % 4 < 2 ? r : r * 0.86;
    d += `${i ? 'L' : 'M'}${(cx + Math.cos(w) * rr).toFixed(2)} ${(cy + Math.sin(w) * rr).toFixed(2)}`;
  }
  return d + 'Z';
}

function maleUhr(ziel) {
  const ns = 'http://www.w3.org/2000/svg';
  const teil = (tag, attr) => { const e = document.createElementNS(ns, tag); for (const k in attr) e.setAttribute(k, attr[k]); return e; };
  const svg = teil('svg', { viewBox: '0 0 100 100', 'aria-hidden': 'true' });
  svg.append(teil('path', { d: zahnrad(50, 50, 48, 20), class: 'rad' }), teil('circle', { cx: 50, cy: 50, r: 36, class: 'blatt' }));
  for (let i = 0; i < 12; i++) svg.append(teil('line', { x1: 50, y1: 17, x2: 50, y2: i % 3 ? 20 : 23, class: 'strich', transform: `rotate(${i * 30} 50 50)` }));
  svg.append(teil('line', { x1: 50, y1: 54, x2: 50, y2: 32, class: 'zeiger stunde' }), teil('line', { x1: 50, y1: 56, x2: 50, y2: 23, class: 'zeiger minute' }),
    teil('circle', { cx: 50, cy: 50, r: 2.6, class: 'rad' }));
  ziel.replaceChildren(svg);
  stelleUhren(ziel);
}

function stelleUhren(wo = document) {
  const jetzt = new Date(), min = jetzt.getMinutes();
  wo.querySelectorAll('.stunde').forEach((z) => z.setAttribute('transform', `rotate(${(jetzt.getHours() % 12) * 30 + min / 2} 50 50)`));
  wo.querySelectorAll('.minute').forEach((z) => z.setAttribute('transform', `rotate(${min * 6} 50 50)`));
}

function maleHintergrund() {
  const c = $('hintergrund'), b = innerWidth, h = innerHeight, dpr = devicePixelRatio;
  c.width = b * dpr;
  c.height = h * dpr;
  const g = c.getContext('2d');
  g.scale(dpr, dpr);
  g.strokeStyle = getComputedStyle(document.body).getPropertyValue('--zahnrad');
  g.globalAlpha = 0.11;
  g.lineWidth = 1.2;
  const m = Math.min(b, h);
  for (const [x, y, r, z] of [[0.97, 0.1, 0.3, 14], [0.78, 0.24, 0.13, 9], [0.02, 0.8, 0.3, 16], [0.44, 0.9, 0.15, 10], [0.92, 0.95, 0.22, 12]]) {
    const cx = b * x, cy = h * y, rr = m * r;
    g.stroke(new Path2D(zahnrad(cx, cy, rr, z)));
    for (const k of [0.55, 0.15]) { g.beginPath(); g.arc(cx, cy, rr * k, 0, 7); g.stroke(); }
    g.beginPath();
    for (let i = 0; i < 6; i++) {
      const w = (Math.PI / 3) * i;
      g.moveTo(cx + Math.cos(w) * rr * 0.15, cy + Math.sin(w) * rr * 0.15);
      g.lineTo(cx + Math.cos(w) * rr * 0.55, cy + Math.sin(w) * rr * 0.55);
    }
    g.stroke();
  }
}

// ---------- Begrüßung: Schloss dreht sich, Truhe geht auf ----------
function oeffneTruhe() {
  const g = $('gruss');
  if (g.classList.contains('auf')) { g.hidden = true; return; } // zweiter Klick überspringt
  g.classList.add('auf');
  setTimeout(() => { g.hidden = true; }, matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : 2000);
}

// ---------- Start ----------
$('gruss').addEventListener('click', oeffneTruhe);
neueInhalte(speicher.lies('inhalte', '{}'));
desktop.laden(REPO_ROH + 'content.json').then((js) => {
  JSON.parse(js);
  speicher.schreib('inhalte', js);
  neueInhalte(js);
  if (seite === 'themen') zeigeListe();
}).catch(() => {});

desktop.beiBefehl((b) => (b === 'laden' ? laden() : gehe(b)));
$('neu-laden').addEventListener('click', laden);
$('modus').addEventListener('click', wechsleModus);
$('schrift').addEventListener('click', zeigeSchrift);
$('schrift-dialog').addEventListener('click', (e) => { if (e.target === $('schrift-dialog')) e.target.close(); });
addEventListener('resize', maleHintergrund);
addEventListener('keydown', (e) => {
  if (!$('gruss').hidden) { if (['Enter', ' ', 'Escape'].includes(e.key)) { e.preventDefault(); oeffneTruhe(); } return; }
  // Pfeiltasten blättern durch die sichtbaren Artikel
  if (seite !== 'feed' || !['ArrowDown', 'ArrowUp'].includes(e.key) || $('schrift-dialog').open) return;
  const karten = [...$('liste').querySelectorAll('.karte')];
  if (!karten.length) return;
  e.preventDefault();
  const i = karten.findIndex((k) => k.classList.contains('an'));
  const n = Math.max(0, Math.min(karten.length - 1, i + (e.key === 'ArrowDown' ? 1 : -1)));
  if (n === i) return;
  karten[n].click();
  $('liste').querySelector('.karte.an')?.scrollIntoView({ block: 'nearest' });
});
setInterval(() => stelleUhren(), 10000);
maleUhr($('uhr-klein'));
setzeModus();
laden();
