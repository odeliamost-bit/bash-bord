// Testjes: rekent de website hetzelfde als de app? (zelfde regels als GeldTest, LerenTest enz.)
import test from 'node:test';
import assert from 'node:assert/strict';
import { saldo, totaal, perCategorie, naAntwoord, telOp, quizKlaar, klopt, leesGetal, indeling, laatstePotje, volgendHartje, winkel, pasOnthoud, nieuwOnthoud, voegOnthoudToe } from '../js/logica.js';
import { leesBedrag, euro } from '../js/ui.js';

const WACHT = [0, 0, 1, 3, 7, 14];

test('saldo: erbij, eraf en overboeken', () => {
  const p = { id: 'a', start: 1000 };
  const b = [
    { soort: 'In', cent: 500, potje: 'a' },
    { soort: 'Uit', cent: 200, potje: 'a' },
    { soort: 'Over', cent: 100, potje: 'a', naar: 'b' },
    { soort: 'Over', cent: 50, potje: 'b', naar: 'a' },
  ];
  assert.equal(saldo(p, b), 1250);
  assert.equal(totaal({ potjes: [p, { id: 'b', start: 0 }], boekingen: b }), 1300);
});

test('per categorie: grootste eerst, procenten samen 100', () => {
  const b = [
    { soort: 'Uit', cent: 100, categorie: 'x', datum: '2026-12-01', potje: 'a' },
    { soort: 'Uit', cent: 100, categorie: 'y', datum: '2026-12-02', potje: 'a' },
    { soort: 'Uit', cent: 100, categorie: 'z', datum: '2026-12-31', potje: 'a' },
    { soort: 'Uit', cent: 999, categorie: 'x', datum: '2026-11-30', potje: 'a' },
    { soort: 'In', cent: 999, categorie: 'loon', datum: '2026-12-05', potje: 'a' },
  ];
  const r = perCategorie(b, '2026-12-15');
  assert.equal(r.totaal, 300);
  assert.equal(r.rijen.reduce((s, x) => s + x.procent, 0), 100);
  assert.equal(perCategorie(b, '2026-12-15', 'In').totaal, 999);
});

test('laatste potje: wat ze het laatst gebruikte', () => {
  const d = { potjes: [{ id: 'in' }, { id: 'vrij', procent: 20 }], boekingen: [{ soort: 'Uit', potje: 'in' }] };
  assert.equal(laatstePotje(d, 'Uit'), 'in');
  assert.equal(laatstePotje({ potjes: d.potjes, boekingen: [] }, 'Uit'), 'vrij');
  assert.equal(laatstePotje({ potjes: d.potjes, boekingen: [] }, 'In'), 'in');
});

test('kaarten: wist ik = bakje hoger, nog oefenen = terug naar 1', () => {
  assert.deepEqual(naAntwoord(null, true, '2026-12-13', WACHT), { bakje: 2, terug: '2026-12-14' });
  assert.deepEqual(naAntwoord({ bakje: 3 }, true, '2026-12-13', WACHT), { bakje: 4, terug: '2026-12-20' });
  assert.deepEqual(naAntwoord({ bakje: 5 }, true, '2026-12-13', WACHT), { bakje: 5, terug: '2026-12-27' });
  assert.deepEqual(naAntwoord({ bakje: 4 }, false, '2026-12-13', WACHT), { bakje: 1, terug: '2026-12-13' });
});

test('geoefend: alleen de laatste 2 weken', () => {
  const t = telOp({ '2026-11-01': 5, '2026-12-12': 2 }, '2026-12-13', 3);
  assert.deepEqual(t, { '2026-12-12': 2, '2026-12-13': 3 });
});

test('quiz: beste score blijft', () => {
  let d = quizKlaar(null, 'ohm', 3, 4, '2026-12-13');
  d = quizKlaar(d, 'ohm', 2, 4, '2026-12-13');
  assert.deepEqual(d.quiz.ohm, { laatst: 2, van: 4, beste: 3, datum: '2026-12-13' });
  assert.equal(d.geoefend['2026-12-13'], 8);
});

test('rekenvraag: binnen 1% is goed, komma mag', () => {
  assert.equal(leesGetal('0,5'), 0.5);
  assert.equal(leesGetal('abc'), null);
  assert.ok(klopt(115, 115.5));
  assert.ok(!klopt(115, 117));
});

test('bedragen lezen en tonen', () => {
  assert.equal(leesBedrag('4,50'), 450);
  assert.equal(leesBedrag('€ 1.250,00'), 125000);
  assert.equal(leesBedrag('12'), 1200);
  assert.equal(leesBedrag('vier'), null);
  assert.equal(euro(125099), '€ 1.250,99');
  assert.equal(euro(-5), '−€ 0,05');
});

test('onthoud: indeling, en velden van de app blijven staan', () => {
  const l = [
    { id: 'a', wanneer: '2026-12-10', klaar: false },
    { id: 'b', wanneer: '2026-12-13', klaar: false },
    { id: 'c', wanneer: '2026-12-18', klaar: false },
    { id: 'd', wanneer: '2027-01-30', klaar: false },
    { id: 'e', wanneer: null, klaar: false, gemaakt: 1 },
    { id: 'f', wanneer: '2026-12-13', klaar: true, updatedAt: 1 },
  ];
  const g = indeling(l, '2026-12-13');
  assert.deepEqual(Object.fromEntries(Object.entries(g).map(([k, v]) => [k, v.map((x) => x.id)])), { telaat: ['a'], vandaag: ['b'], week: ['c'], later: ['d'], zonder: ['e'], klaar: ['f'] });
  const d = { versie: 1, onthoud: [{ id: 'x', tekst: 'iets', onbekendVeld: 7 }], ander: true };
  const na = pasOnthoud(d, 'x', (o) => ({ ...o, klaar: true }), 99);
  assert.equal(na.onthoud[0].onbekendVeld, 7);
  assert.equal(na.ander, true);
  assert.equal(na.onthoud[0].updatedAt, 99);
  const n = nieuwOnthoud({ tekst: ' bellen ' }, 5);
  assert.deepEqual(Object.keys(n).sort(), ['gemaakt', 'groep', 'id', 'klaar', 'seintje', 'tekst', 'updatedAt', 'verwijderd', 'waar', 'wanneer', 'wat', 'wie']);
  assert.equal(voegOnthoudToe(null, n).onthoud.length, 1);
});

test('wensen: hartjes rond, winkel uit link', () => {
  assert.equal(volgendHartje(3), 0);
  assert.equal(volgendHartje(1), 2);
  assert.equal(winkel('https://www.etsy.com/listing/1'), 'Etsy');
});
