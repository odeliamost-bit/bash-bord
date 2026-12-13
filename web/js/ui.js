// Kleine hulpjes voor alle schermen.

/** Tekst veilig in HTML zetten. */
export const e = (t) =>
  String(t ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);

export const uuid = () => crypto.randomUUID();

// ---------- Datums (altijd de tijd van de laptop, net als de app) ----------

const twee = (n) => String(n).padStart(2, '0');
export const dagTekst = (d) => `${d.getFullYear()}-${twee(d.getMonth() + 1)}-${twee(d.getDate())}`;
export const vandaag = () => dagTekst(new Date());
export const leesDag = (s) => {
  const [j, m, d] = s.split('-').map(Number);
  return new Date(j, m - 1, d);
};
export const plusDagen = (s, n) => {
  const d = leesDag(s);
  d.setDate(d.getDate() + n);
  return dagTekst(d);
};
export const dagenTussen = (van, tot) => Math.round((leesDag(tot) - leesDag(van)) / 86_400_000);

export const DAGEN = ['zondag', 'maandag', 'dinsdag', 'woensdag', 'donderdag', 'vrijdag', 'zaterdag'];
export const MAANDEN = ['januari', 'februari', 'maart', 'april', 'mei', 'juni', 'juli', 'augustus', 'september', 'oktober', 'november', 'december'];

/** "vandaag", "morgen", "gisteren", "vr 11 dec". */
export function wanneerTekst(s) {
  const n = dagenTussen(vandaag(), s);
  if (n === 0) return 'vandaag';
  if (n === 1) return 'morgen';
  if (n === -1) return 'gisteren';
  const d = leesDag(s);
  return `${DAGEN[d.getDay()].slice(0, 2)} ${d.getDate()} ${MAANDEN[d.getMonth()].slice(0, 3)}`;
}

export function groet(nu = new Date()) {
  const u = nu.getHours();
  if (u < 6) return 'Goedenacht';
  if (u < 12) return 'Goedemorgen';
  if (u < 18) return 'Goedemiddag';
  return 'Goedenavond';
}

export function minutenGeleden(d) {
  if (!d) return '';
  const m = Math.floor((Date.now() - d) / 60_000);
  if (m < 1) return 'net';
  if (m < 60) return `${m} min geleden`;
  return `${Math.floor(m / 60)} uur geleden`;
}

// ---------- Bedragen (hele centen, net als de app) ----------

export function euro(cent, metTeken = true) {
  const min = cent < 0 ? '−' : '';
  const a = Math.abs(cent);
  const heel = Math.floor(a / 100).toLocaleString('nl-NL');
  return `${min}${metTeken ? '€ ' : ''}${heel},${String(a % 100).padStart(2, '0')}`;
}

/** "12,50" / "12.50" / "€ 12" → 1250 centen. null als het geen bedrag is. */
export function leesBedrag(t) {
  const s = String(t).replace(/[€\s]/g, '').replace(/\.(?=\d{3}(\D|$))/g, '').replace(',', '.');
  if (!/^\d+(\.\d{1,2})?$/.test(s)) return null;
  return Math.round(Number(s) * 100);
}

// ---------- Venster, melding, voorlezen ----------

/** Toont een venster. [bouw] krijgt het venster-element. Geeft een functie om te sluiten. */
export function venster(html, bouw) {
  const v = document.createElement('div');
  v.className = 'venster';
  v.innerHTML = `<div class="k" role="dialog" aria-modal="true">${html}</div>`;
  const sluit = () => {
    v.remove();
    document.removeEventListener('keydown', esc);
  };
  const esc = (ev) => {
    if (ev.key === 'Escape') sluit();
  };
  v.addEventListener('click', (ev) => {
    if (ev.target === v || ev.target.closest('[data-sluit]')) sluit();
  });
  document.addEventListener('keydown', esc);
  document.body.append(v);
  bouw?.(v.firstElementChild, sluit);
  v.querySelector('input, textarea, select, button:not([data-sluit])')?.focus();
  return sluit;
}

/** Vraag "zeker weten?" in de pagina (geen browser-venster). */
export function zeker(vraag, ja, knop = 'Ja, weg ermee') {
  venster(
    `<div class="titel">${e(vraag)}</div><div class="rij eind"><button class="knop licht klein" data-sluit>Nee</button><button class="knop klein" data-ja>${e(knop)}</button></div>`,
    (k, sluit) => k.querySelector('[data-ja]').addEventListener('click', () => {
      sluit();
      ja();
    }),
  );
}

let weg;
export function melding(t) {
  document.querySelector('.melding')?.remove();
  const m = document.createElement('div');
  m.className = 'melding';
  m.setAttribute('role', 'status');
  m.textContent = t;
  document.body.append(m);
  clearTimeout(weg);
  weg = setTimeout(() => m.remove(), 3500);
}

/** Voorlezen met de stem van de laptop (Nederlands). Gaat niet online. */
export function lees(tekst) {
  if (!('speechSynthesis' in window)) return melding('Voorlezen kan niet in deze browser');
  speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(tekst.replace(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu, ''));
  u.lang = 'nl-NL';
  const stem = speechSynthesis.getVoices().find((v) => v.lang?.startsWith('nl'));
  if (stem) u.voice = stem;
  speechSynthesis.speak(u);
}

export const voorlees = (tekst) => `<button class="rond" data-lees="${e(tekst)}" title="Voorlezen" aria-label="Voorlezen">🔊</button>`;

/** Inspreken met de microfoon (Chrome). Let op: Chrome stuurt het geluid naar Google, net als het Google-spraakvenster op de telefoon. */
export function kanInspreken() {
  return 'webkitSpeechRecognition' in window || 'SpeechRecognition' in window;
}

export function spreek(klaar) {
  const R = window.SpeechRecognition || window.webkitSpeechRecognition;
  const r = new R();
  r.lang = 'nl-NL';
  r.interimResults = false;
  r.onresult = (ev) => klaar(ev.results[0][0].transcript);
  r.onerror = () => melding('Inspreken lukte niet');
  r.start();
  melding('🎤 Zeg het maar…');
}

/** Dunne ring met ronde uiteinden (zoals Geld in de app). [stukken] = [{deel (0–1), kleur}]. */
export function ring(stukken, maat = 120, dikte = 10) {
  const r = (maat - dikte) / 2;
  const omtrek = 2 * Math.PI * r;
  const gat = stukken.length > 1 ? Math.min(6, omtrek * 0.02) + dikte : 0;
  let start = 0;
  const bogen = stukken
    .filter((s) => s.deel > 0)
    .map((s) => {
      const lengte = Math.max(s.deel * omtrek - gat, 0.01);
      const b = `<circle cx="${maat / 2}" cy="${maat / 2}" r="${r}" fill="none" stroke="${s.kleur}" stroke-width="${dikte}" stroke-linecap="round" stroke-dasharray="${lengte.toFixed(1)} ${omtrek.toFixed(1)}" stroke-dashoffset="${(-start - gat / 2).toFixed(1)}" transform="rotate(-90 ${maat / 2} ${maat / 2})"/>`;
      start += s.deel * omtrek;
      return b;
    })
    .join('');
  const leeg = bogen ? '' : `<circle cx="${maat / 2}" cy="${maat / 2}" r="${r}" fill="none" stroke="#efe2d4" stroke-width="${dikte}"/>`;
  return `<svg width="${maat}" height="${maat}" aria-hidden="true">${leeg}${bogen}</svg>`;
}
