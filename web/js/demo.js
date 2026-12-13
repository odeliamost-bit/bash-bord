// Voorbeeld-stand (adres met ?demo): verzonnen gegevens, niks online. Voor schermfoto's en om te proberen.
// Alle namen, afspraken en bedragen hieronder zijn verzonnen.
import { vandaag, plusDagen } from './ui.js';

const d = vandaag();
const m = d.slice(0, 8);
const nu = Date.now();

const DATA = {
  onthoud: {
    versie: 1,
    onthoud: [
      { id: 'o1', tekst: 'PVB-verslag inleveren', groep: 'School', wanneer: plusDagen(d, 1), wie: null, waar: null, seintje: true, klaar: false, gemaakt: nu - 9e6, updatedAt: nu, verwijderd: false },
      { id: 'o2', tekst: 'Gesprek met mentor', groep: 'School', wanneer: plusDagen(d, 3), wie: 'Mentor', waar: 'Lokaal 2.14', seintje: true, klaar: false, gemaakt: nu - 8e6, updatedAt: nu, verwijderd: false },
      { id: 'o3', tekst: 'Werkschoenen ophalen', groep: 'Werk', wanneer: plusDagen(d, 5), wie: null, waar: null, seintje: true, klaar: false, gemaakt: nu - 7e6, updatedAt: nu, verwijderd: false },
      { id: 'o4', tekst: 'Keuzedeel: bewijsstuk 2', groep: 'Keuzedeel', wanneer: plusDagen(d, 12), wie: null, waar: null, seintje: true, klaar: false, gemaakt: nu - 6e6, updatedAt: nu, verwijderd: false },
      { id: 'o5', tekst: 'Wol terugbrengen', groep: 'Thuis', wanneer: null, wie: null, waar: null, seintje: true, klaar: false, gemaakt: nu - 5e6, updatedAt: nu, verwijderd: false },
      { id: 'o6', tekst: 'Fiets naar de maker', groep: 'Thuis', wanneer: plusDagen(d, -1), wie: null, waar: null, seintje: true, klaar: true, gemaakt: nu - 4e6, updatedAt: nu, verwijderd: false },
    ],
  },
  geld: {
    versie: 1,
    potjes: [
      { id: 'inkomsten', naam: 'Inkomsten', emoji: '💜', start: 12000, echt: false },
      { id: 'vast', naam: 'Vaste lasten', emoji: '📱', start: 2500, vast: 2500, echt: false },
      { id: 'zorg', naam: 'Zorg', emoji: '🩺', start: 10000, vast: 10000, echt: false },
      { id: 'lekkers', naam: 'Snoep/lekkers', emoji: '🍬', start: 3000, vast: 3000, echt: false },
      { id: 'vrij', naam: 'Vrije geld', emoji: '👛', start: 26000, procent: 20, echt: false },
      { id: 'spaar', naam: 'Spaarpot', emoji: '🐷', start: 50000, procent: 20, echt: true, rekening: 'ING-spaarrekening' },
      { id: 'nood', naam: 'Noodpot', emoji: '🛟', start: 30000, procent: 20, echt: false },
    ],
    boekingen: [
      { id: 'b1', soort: 'Uit', cent: 2340, potje: 'vrij', categorie: 'bood', datum: `${m}02`, notitie: 'Boodschappen' },
      { id: 'b2', soort: 'Uit', cent: 1299, potje: 'vast', categorie: 'abo', datum: `${m}03` },
      { id: 'b3', soort: 'Uit', cent: 450, potje: 'lekkers', categorie: 'lekkers', datum: `${m}05` },
      { id: 'b4', soort: 'Uit', cent: 1795, potje: 'vrij', categorie: 'hand', datum: `${m}07`, notitie: 'Wol' },
      { id: 'b5', soort: 'Uit', cent: 860, potje: 'vrij', categorie: 'ov', datum: d },
      { id: 'b6', soort: 'In', cent: 5000, potje: 'inkomsten', categorie: 'oma', datum: `${m}01` },
    ],
    tags: [],
    vasteLasten: [],
    afgesloten: [],
  },
  leren: {
    versie: 1,
    vak: 'elektro',
    standen: { r1: { bakje: 3, terug: plusDagen(d, 2) }, r2: { bakje: 2, terug: d } },
    quiz: { relais: { laatst: 4, van: 5, beste: 5, datum: plusDagen(d, -2) } },
    eigen: [],
    geoefend: {},
    toetsen: [{ id: 't1', vak: 'elektro', naam: 'Toets elektrotechniek', datum: plusDagen(d, 5), stof: 'wet van Ohm' }],
    doelen: {},
  },
  wensen: {
    versie: 1,
    wensen: [
      { id: 'w1', naam: 'Groene wol', emoji: '🧶', soort: 'Haken', winkel: null, links: [], hartjes: 3, gekocht: false, beschrijving: 'Voor de nieuwe sjaal.', prijs: 1295, potje: null, updatedAt: nu },
      { id: 'w2', naam: 'Warme trui', emoji: '👕', soort: 'Kleding', winkel: null, links: [], hartjes: 2, gekocht: false, beschrijving: '', prijs: null, potje: null, updatedAt: nu },
      { id: 'w3', naam: 'Plantenspuit', emoji: '🏠', soort: 'Huis', winkel: null, links: [], hartjes: 1, gekocht: false, beschrijving: '', prijs: 599, potje: null, updatedAt: nu },
      { id: 'w4', naam: 'Handcrème', emoji: '🧴', soort: 'Verzorging', winkel: null, links: [], hartjes: 0, gekocht: true, beschrijving: '', prijs: null, potje: null, updatedAt: nu },
    ],
  },
  recepten: {
    versie: 1,
    recepten: [
      { id: 'r1', soort: 'Avond', emoji: '🍝', naam: 'Pasta pesto', tijd: '15 min', personen: '2', ingredienten: ['pasta', 'pesto', 'tomaatjes'], stappen: [{ emoji: '💧', tekst: 'Kook water.' }, { emoji: '🍝', tekst: 'Kook de pasta 10 minuten.' }, { emoji: '🥫', tekst: 'Roer de pesto erdoor.' }], link: '', updatedAt: nu },
      { id: 'r2', soort: 'Lunch', emoji: '🥪', naam: 'Tosti', tijd: '5 min', personen: '1', ingredienten: ['brood', 'kaas'], stappen: [{ emoji: '🧀', tekst: 'Kaas tussen het brood.' }, { emoji: '🔥', tekst: 'In het tosti-ijzer.' }], link: '', updatedAt: nu },
    ],
  },
  advies: { versie: 1, favorieten: ['fietsband'] },
  weer: { plek: { naam: 'Verzonnen meer', lat: 52.0, lon: 5.0, uitleg: 'voorbeeld' } },
};

export class DemoOpslag {
  constructor() {
    this.cache = new Map(Object.entries(structuredClone(DATA)).map(([k, v]) => [k, { data: v, versie: 'demo' }]));
    this.laatste = new Date();
  }
  async haal(naam) {
    return this.cache.get(naam)?.data ?? null;
  }
  async ververs() {
    this.laatste = new Date();
    return [];
  }
  async wijzig(naam, wat) {
    const nieuw = wat(structuredClone(this.cache.get(naam)?.data ?? null));
    this.cache.set(naam, { data: nieuw, versie: 'demo' });
    return nieuw;
  }
  async vergeet() {}
}
