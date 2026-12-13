// Rekenregels van de website, zonder scherm (zodat ze te testen zijn).
// Zelfde regels als de app: logica/Geld.kt, Leren.kt, Wensen, Onthoud.
import { vandaag, plusDagen, dagenTussen, uuid } from './ui.js';

// ---------- Onthoud ----------

/** Alles wat niet weggegooid is. */
export const onthoudLijst = (d) => (d?.onthoud ?? []).filter((o) => !o.verwijderd);

export const titel = (o) => o.tekst?.trim() || [o.wat, o.wie].filter(Boolean).join(' ');

/** Indeling zoals op de telefoon: te laat, vandaag, deze week, later, zonder datum, klaar. */
export function indeling(lijst, dag = vandaag()) {
  const groepen = { telaat: [], vandaag: [], week: [], later: [], zonder: [], klaar: [] };
  for (const o of lijst) {
    if (o.klaar) groepen.klaar.push(o);
    else if (!o.wanneer) groepen.zonder.push(o);
    else {
      const n = dagenTussen(dag, o.wanneer);
      if (n < 0) groepen.telaat.push(o);
      else if (n === 0) groepen.vandaag.push(o);
      else if (n <= 7) groepen.week.push(o);
      else groepen.later.push(o);
    }
  }
  const opDatum = (a, b) => (a.wanneer < b.wanneer ? -1 : a.wanneer > b.wanneer ? 1 : 0);
  groepen.telaat.sort(opDatum);
  groepen.week.sort(opDatum);
  groepen.later.sort(opDatum);
  groepen.zonder.sort((a, b) => b.gemaakt - a.gemaakt);
  groepen.klaar.sort((a, b) => b.updatedAt - a.updatedAt);
  return groepen;
}

/** Zoeken in tekst, wie, wat, waar en groep. Alle woorden moeten erin staan. */
export function zoekOnthoud(lijst, zoek) {
  const woorden = zoek.toLowerCase().split(/\s+/).filter(Boolean);
  if (!woorden.length) return lijst;
  return lijst.filter((o) => {
    const alles = [o.tekst, o.wie, o.wat, o.waar, o.groep].filter(Boolean).join(' ').toLowerCase();
    return woorden.every((w) => alles.includes(w));
  });
}

export const groepen = (lijst) => [...new Set(['Werk', 'School', 'Thuis', ...lijst.map((o) => o.groep).filter(Boolean)])];

/** Nieuw iets om te onthouden, in de vorm van de app (data/OnthoudJson.kt). */
export function nieuwOnthoud({ tekst, wanneer = null, groep = null, wie = null, waar = null }, nu = Date.now()) {
  return { id: uuid(), tekst: tekst.trim(), wie, wat: null, waar, wanneer, groep, seintje: true, klaar: false, gemaakt: nu, updatedAt: nu, verwijderd: false };
}

export function pasOnthoud(d, id, wat, nu = Date.now()) {
  const x = d ?? { versie: 1, onthoud: [] };
  x.onthoud = (x.onthoud ?? []).map((o) => (o.id === id ? { ...wat(o), updatedAt: nu } : o));
  return x;
}

export function voegOnthoudToe(d, o) {
  const x = d ?? { versie: 1, onthoud: [] };
  x.onthoud = [...(x.onthoud ?? []), o];
  return x;
}

// ---------- Geld ----------

export function saldo(p, boekingen) {
  let s = p.start ?? 0;
  for (const b of boekingen) {
    if (b.soort === 'In' && b.potje === p.id) s += b.cent;
    else if (b.soort === 'Uit' && b.potje === p.id) s -= b.cent;
    else if (b.soort === 'Over' && b.potje === p.id && b.naar !== p.id) s -= b.cent;
    else if (b.soort === 'Over' && b.naar === p.id && b.potje !== p.id) s += b.cent;
  }
  return s;
}

export const totaal = (d) => (d?.potjes ?? []).reduce((som, p) => som + saldo(p, d.boekingen ?? []), 0);

export function maandBereik(dag) {
  const [j, m] = dag.split('-').map(Number);
  const laatste = new Date(j, m, 0).getDate();
  const mm = String(m).padStart(2, '0');
  return [`${j}-${mm}-01`, `${j}-${mm}-${String(laatste).padStart(2, '0')}`];
}

export function schuifMaand(dag, n) {
  const [j, m] = dag.split('-').map(Number);
  const d = new Date(j, m - 1 + n, 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`;
}

/**
 * Per categorie in de maand van [dag], grootste eerst, procenten samen precies 100 (zoals Geld.perCategorie).
 * [soort] 'Uit' of 'In'.
 */
export function perCategorie(boekingen, dag, soort = 'Uit', potjeId = null) {
  const [van, tot] = maandBereik(dag);
  const som = new Map();
  for (const b of boekingen) {
    if (b.soort !== soort || b.datum < van || b.datum > tot) continue;
    if (potjeId && b.potje !== potjeId) continue;
    som.set(b.categorie, (som.get(b.categorie) ?? 0) + b.cent);
  }
  const alles = [...som.values()].reduce((a, b) => a + b, 0);
  const rijen = [...som.entries()].sort((a, b) => b[1] - a[1]).map(([categorie, cent]) => ({ categorie, cent, rest: alles ? (cent * 100) % alles : 0, procent: alles ? Math.floor((cent * 100) / alles) : 0 }));
  let over = alles ? 100 - rijen.reduce((a, r) => a + r.procent, 0) : 0;
  [...rijen].sort((a, b) => b.rest - a.rest).forEach((r) => {
    if (over > 0) {
      r.procent++;
      over--;
    }
  });
  return { totaal: alles, rijen: rijen.map(({ categorie, cent, procent }) => ({ categorie, cent, procent })) };
}

/** Het potje dat ze voor dit soort boeking het laatst gebruikte (zoals GeldBoek.laatstePotje). */
export function laatstePotje(d, soort) {
  const potjes = d?.potjes ?? [];
  const laatst = [...(d?.boekingen ?? [])].reverse().find((b) => b.soort === soort)?.potje;
  if (laatst && potjes.some((p) => p.id === laatst)) return laatst;
  const los = potjes.find((p) => p.vast == null && !p.procent && !p.echt);
  const vrij = potjes.find((p) => (p.procent ?? 0) > 0 && !p.echt);
  return ((soort === 'In' ? los ?? vrij : vrij ?? los) ?? potjes[0])?.id ?? null;
}

export function nieuweBoeking({ soort, cent, potje, categorie, datum = vandaag(), notitie = '' }) {
  const b = { id: uuid(), soort, cent, potje, categorie, datum };
  if (notitie.trim()) b.notitie = notitie.trim();
  return b;
}

// ---------- Leren ----------

/** Nieuwe stand na "Wist ik" of "Nog oefenen" (zoals Leren.naAntwoord). */
export function naAntwoord(oud, wist, dag, wachtdagen) {
  const bakje = wist ? Math.min(5, (oud?.bakje ?? 1) + 1) : 1;
  return { bakje, terug: plusDagen(dag, wachtdagen[bakje]) };
}

export const isKlaar = (data, id, dag) => {
  const s = data?.standen?.[id];
  return !s || s.terug <= dag;
};

/** Tel [aantal] op bij vandaag; alleen de laatste 2 weken bewaren (zoals Leren.telOp). */
export function telOp(per = {}, dag, aantal = 1) {
  const uit = { ...per, [dag]: (per[dag] ?? 0) + aantal };
  const grens = plusDagen(dag, -13);
  for (const k of Object.keys(uit)) if (k < grens) delete uit[k];
  return uit;
}

export function geoefend(data, id, wist, dag, wachtdagen) {
  const x = data ?? { versie: 1 };
  x.standen = { ...(x.standen ?? {}), [id]: naAntwoord(x.standen?.[id], wist, dag, wachtdagen) };
  x.geoefend = telOp(x.geoefend, dag);
  return x;
}

export function quizKlaar(data, onderwerp, goed, van, dag) {
  const x = data ?? { versie: 1 };
  const oud = x.quiz?.[onderwerp];
  const beste = Math.max(goed, oud && oud.van === van ? oud.beste : 0);
  x.quiz = { ...(x.quiz ?? {}), [onderwerp]: { laatst: goed, van, beste, datum: dag } };
  x.geoefend = telOp(x.geoefend, dag, van);
  return x;
}

/** Goed als het getal binnen 1% zit (zoals Leren.klopt). */
export const klopt = (antwoord, invoer) => Math.abs(invoer - antwoord) <= Math.max(Math.abs(antwoord) * 0.01, 0.01);

export const leesGetal = (t) => {
  const n = Number(String(t).trim().replace(/\s/g, '').replace(',', '.'));
  return String(t).trim() !== '' && Number.isFinite(n) ? n : null;
};

export function schud(l) {
  const a = [...l];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

// ---------- Wensen ----------

export const volgendHartje = (h) => ((Math.min(Math.max(h ?? 0, 0), 3) + 1) % 4);

export function winkel(link) {
  try {
    const host = new URL(link).host.replace(/^www\./, '');
    const naam = host.split('.').slice(-2, -1)[0] ?? host;
    return naam.charAt(0).toUpperCase() + naam.slice(1);
  } catch {
    return null;
  }
}

export const linksUit = (t) => (String(t).match(/https?:\/\/[^\s<>"]+/gi) ?? []);
