// Zeilweer: de zeilplek komt van je telefoon (sync). Het weer haalt de website pas op na "ja", alleen bij Open-Meteo.
// Zelfde regels als de app (logica/Zeilweer.kt): middag 12–16 uur, 5 weermodellen samen.
import { e, DAGEN, MAANDEN, vandaag, plusDagen, leesDag } from '../ui.js';

export const scherm = { id: 'weer', titel: 'Zeilweer', icoon: 'Zeilweer', toon };

const MODELLEN = ['knmi_harmonie_arome_netherlands', 'icon_d2', 'ecmwf_ifs025', 'gfs_seamless', 'meteofrance_arome_france_hd'];
const VELDEN = 'wind_speed_10m,wind_gusts_10m,wind_direction_10m,precipitation,temperature_2m';
const UREN = [12, 13, 14, 15, 16];
const TE_VEEL_STOOT = 44;
const WEINIG_WIND = 9;
const VEEL_REGEN = 2;
const MAX = 2_000_000;

let bericht = null; // { plek, uren: [{tijd, wind, stoot, richting, regen, temp}] }

async function toon(hoofd, ctx) {
  const d = await ctx.opslag.haal('weer');
  const plek = d?.plek;
  if (!plek) {
    hoofd.innerHTML = `<div class="kop"><h1>⛵ Zeilweer</h1></div><div class="k"><p class="leeg">Nog geen zeilplek. Kies er een in Zeilweer op je telefoon.</p></div>`;
    return;
  }
  if (bericht && (bericht.plek.lat !== plek.lat || bericht.plek.lon !== plek.lon)) bericht = null;
  const links = `<a class="knop licht klein" href="https://www.windy.com/?${plek.lat},${plek.lon},11" target="_blank" rel="noopener noreferrer">🌬️ Windy</a>
    <a class="knop licht klein" href="https://www.windfinder.com/#11/${plek.lat}/${plek.lon}" target="_blank" rel="noopener noreferrer">🪁 Windfinder</a>`;

  hoofd.innerHTML = `
  <div class="kop"><h1>⛵ Zeilweer</h1><div class="rechts">${links}</div></div>
  <div class="k"><div class="titel">📍 ${e(plek.naam)}</div><span class="klein">${e(plek.uitleg || '')}</span>
    ${bericht ? '' : `<p>Zal ik het weer ophalen? Dan gaat de website even naar <b>Open-Meteo</b> (alleen de plek, geen naam).</p>
      <button class="knop" data-haal style="align-self:flex-start">✅ Ja, haal het weer op</button>`}
  </div>
  ${bericht ? `<div class="raster">${[0, 1, 2].map((n) => dagKaart(plusDagen(vandaag(), n))).join('')}</div>
    <p class="klein">Middag 12–16 uur, 5 weermodellen samen. Wind in knopen (kn).</p>` : ''}`;

  hoofd.querySelector('[data-haal]')?.addEventListener('click', async (ev) => {
    ev.target.textContent = '⏳ Ophalen…';
    try {
      bericht = { plek, uren: await haal(plek) };
      toon(hoofd, ctx);
    } catch {
      ev.target.textContent = '⚠️ Ophalen lukte niet. Nog een keer?';
    }
  });
}

async function haal(plek) {
  const url = `https://api.open-meteo.com/v1/forecast?latitude=${Number(plek.lat)}&longitude=${Number(plek.lon)}&hourly=${VELDEN}&models=${MODELLEN.join(',')}&wind_speed_unit=kmh&timezone=Europe%2FAmsterdam&forecast_days=3`;
  const a = await fetch(url, { redirect: 'error', credentials: 'omit', referrerPolicy: 'no-referrer' });
  const tekst = await a.text();
  if (!a.ok || tekst.length > MAX) throw new Error('weer');
  const u = JSON.parse(tekst).hourly;
  return u.time.map((tijd, i) => {
    const reeks = (veld) => MODELLEN.map((m) => u[`${veld}_${m}`]?.[i]).filter((x) => typeof x === 'number');
    const gem = (l) => (l.length ? l.reduce((s, x) => s + x, 0) / l.length : null);
    const r = reeks('wind_direction_10m');
    const richting = r.length ? (Math.atan2(gem(r.map((x) => Math.sin((x * Math.PI) / 180))), gem(r.map((x) => Math.cos((x * Math.PI) / 180)))) * 180) / Math.PI : null;
    return { tijd, wind: gem(reeks('wind_speed_10m')), stoot: Math.max(...reeks('wind_gusts_10m'), -1), richting: richting === null ? null : (richting + 360) % 360, regen: gem(reeks('precipitation')), temp: gem(reeks('temperature_2m')) };
  });
}

const kn = (kmh) => Math.round(kmh / 1.852);
const pijl = (r) => (r === null ? '' : `<span style="display:inline-block;transform:rotate(${Math.round(r + 180)}deg)">⬆</span>`);

function oordeel(uren) {
  const w = uren.map((u) => u.wind).filter((x) => x !== null);
  if (!w.length) return ['❔', 'Geen weer gevonden'];
  const wind = w.reduce((a, b) => a + b, 0) / w.length;
  const stoot = Math.max(...uren.map((u) => u.stoot));
  const regen = uren.reduce((s, u) => s + (u.regen ?? 0), 0);
  if (stoot > TE_VEEL_STOOT) return ['⚠️', 'Te veel wind'];
  if (wind < WEINIG_WIND) return ['😴', 'Weinig wind'];
  if (regen > VEEL_REGEN) return ['🌧️', 'Veel regen'];
  return ['👍', 'Goed zeilweer!'];
}

function dagKaart(dag) {
  const uren = bericht.uren.filter((u) => u.tijd.startsWith(dag) && UREN.includes(Number(u.tijd.slice(11, 13))));
  const [em, tekst] = oordeel(uren);
  const d = leesDag(dag);
  return `<div class="k"><div class="titel">${DAGEN[d.getDay()]} ${d.getDate()} ${MAANDEN[d.getMonth()].slice(0, 3)}</div>
    <div class="rij"><span style="font-size:2.2em">${em}</span><b style="font-size:1.2em">${tekst}</b></div>
    ${uren.map((u) => `<div class="regel"><b>${u.tijd.slice(11, 16)}</b><div class="wat">${u.wind === null ? '–' : `${kn(u.wind)} kn`} ${pijl(u.richting)} <small>stoten ${u.stoot < 0 ? '–' : `${kn(u.stoot)} kn`}</small></div>
      <span class="klein">${u.temp === null ? '' : `${Math.round(u.temp)}°`} ${u.regen ? `💧${u.regen.toFixed(1)}` : ''}</span></div>`).join('')}</div>`;
}
