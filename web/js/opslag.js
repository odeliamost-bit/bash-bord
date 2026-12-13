// De gegevens van de website: alles komt versleuteld uit Supabase en gaat versleuteld terug.
// Op de laptop wordt niks bewaard behalve de inlog (localStorage) en de sleutel (IndexedDB, niet uit te lezen).
//
// Aanpassen gaat altijd zo: eerst het nieuwste ophalen, dan de wijziging doen, dan terugzetten.
// Zo raakt een wijziging van de telefoon niet kwijt. Velden die de website niet kent blijven gewoon staan.

import { maakSleutel, open, dicht, isDicht, VerkeerdeZin } from './versleutel.js';

const DB = 'bashbord';
const WINKEL = 'sleutel';

function db() {
  return new Promise((ok, fout) => {
    const r = indexedDB.open(DB, 1);
    r.onupgradeneeded = () => r.result.createObjectStore(WINKEL);
    r.onsuccess = () => ok(r.result);
    r.onerror = () => fout(r.error);
  });
}

async function kluis(wat, ...args) {
  const d = await db();
  return new Promise((ok, fout) => {
    const t = d.transaction(WINKEL, wat === 'get' ? 'readonly' : 'readwrite');
    const r = t.objectStore(WINKEL)[wat](...args);
    r.onsuccess = () => ok(r.result);
    r.onerror = () => fout(r.error);
  });
}

export class Opslag {
  constructor(supabase) {
    this.sb = supabase;
    this.sleutel = null;
    this.cache = new Map(); // naam → { data, versie }
    this.luisteraars = new Set();
    this.laatste = null;
  }

  /** Sleutel van een eerder bezoek (alleen als hij bij dit account hoort). */
  async laadSleutel() {
    try {
      const k = await kluis('get', 'k');
      if (k && k.id === this.sb.sessie?.id) this.sleutel = k.sleutel;
    } catch {
      this.sleutel = null;
    }
    return !!this.sleutel;
  }

  /**
   * Geheime zin intypen. Eerst kijken of hij past bij wat online staat; zo niet, dan niks bewaren.
   * Geeft false als de zin niet klopt.
   */
  async zetZin(zin) {
    const id = this.sb.sessie.id;
    const sleutel = await maakSleutel(zin, id);
    for (const naam of ['geld', 'onthoud', 'wensen', 'leren', 'recepten', 'advies', 'weer']) {
      const rij = await this.sb.haal(naam);
      if (rij && isDicht(rij.inhoud)) {
        try {
          await open(rij.inhoud, sleutel);
          break;
        } catch (e) {
          if (e instanceof VerkeerdeZin) return false;
          throw e;
        }
      }
    }
    this.sleutel = sleutel;
    await kluis('put', { id, sleutel }, 'k');
    return true;
  }

  async vergeet() {
    this.sleutel = null;
    this.cache.clear();
    try {
      await kluis('delete', 'k');
    } catch {
      // niks
    }
  }

  bijWijziging(f) {
    this.luisteraars.add(f);
    return () => this.luisteraars.delete(f);
  }

  #gemeld(naam) {
    this.laatste = new Date();
    for (const f of this.luisteraars) f(naam);
  }

  /** De gegevens van één onderdeel (uit het geheugen, of opnieuw ophalen met [vers]). null = nog niks online. */
  async haal(naam, vers = false) {
    if (!vers && this.cache.has(naam)) return this.cache.get(naam).data;
    const rij = await this.sb.haal(naam);
    const data = rij ? JSON.parse(await open(rij.inhoud, this.sleutel)) : null;
    const oud = this.cache.get(naam);
    this.cache.set(naam, { data, versie: rij?.versie ?? null });
    if (oud && oud.versie !== (rij?.versie ?? null)) this.#gemeld(naam);
    this.laatste = new Date();
    return data;
  }

  /** Kijkt of er iets nieuws is (bijv. van de telefoon). Geeft de namen terug die veranderd zijn. */
  async ververs() {
    const anders = [];
    for (const naam of [...this.cache.keys()]) {
      const voor = this.cache.get(naam).versie;
      await this.haal(naam, true);
      if (this.cache.get(naam).versie !== voor) anders.push(naam);
    }
    this.laatste = new Date();
    return anders;
  }

  /**
   * Iets aanpassen. [wat] krijgt de nieuwste gegevens (of null) en geeft de nieuwe terug.
   * Kan de tekst online niet geopend worden, dan wordt er niks overschreven.
   */
  async wijzig(naam, wat) {
    const rij = await this.sb.haal(naam);
    const oud = rij ? JSON.parse(await open(rij.inhoud, this.sleutel)) : null;
    const nieuw = wat(structuredClone(oud));
    if (!nieuw || typeof nieuw !== 'object') throw new Error('Niks te bewaren');
    const terug = await this.sb.zet(naam, await dicht(JSON.stringify(nieuw), this.sleutel));
    this.cache.set(naam, { data: nieuw, versie: terug.versie });
    this.#gemeld(naam);
    return nieuw;
  }
}
