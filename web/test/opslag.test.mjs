// Testjes: aanpassen haalt eerst het nieuwste op, versleutelt, en overschrijft nooit met een verkeerde zin.
import test from 'node:test';
import assert from 'node:assert/strict';
import { Opslag } from '../js/opslag.js';
import { maakSleutel, dicht, open } from '../js/versleutel.js';

const ID = '00000000-1111-2222-3333-444444444444';

class NepSupabase {
  constructor() {
    this.rijen = new Map();
    this.sessie = { id: ID };
    this.teller = 0;
  }
  async haal(naam) {
    return this.rijen.get(naam) ?? null;
  }
  async zet(naam, inhoud) {
    const r = { inhoud, versie: `v${++this.teller}` };
    this.rijen.set(naam, r);
    return r;
  }
}

test('wijzig: wijziging van de telefoon blijft staan, alles gaat versleuteld terug', async () => {
  const sb = new NepSupabase();
  const sleutel = await maakSleutel('verzonnen-zin-voor-testjes', ID);
  await sb.zet('onthoud', await dicht(JSON.stringify({ versie: 1, onthoud: [{ id: 'a' }] }), sleutel));
  const o = new Opslag(sb);
  o.sleutel = sleutel;
  assert.equal((await o.haal('onthoud')).onthoud.length, 1);
  // Intussen zet de telefoon er iets bij.
  await sb.zet('onthoud', await dicht(JSON.stringify({ versie: 1, onthoud: [{ id: 'a' }, { id: 'telefoon' }] }), sleutel));
  await o.wijzig('onthoud', (d) => ({ ...d, onthoud: [...d.onthoud, { id: 'laptop' }] }));
  const online = sb.rijen.get('onthoud').inhoud;
  assert.ok(online.startsWith('enc1:'));
  assert.deepEqual(JSON.parse(await open(online, sleutel)).onthoud.map((x) => x.id), ['a', 'telefoon', 'laptop']);
});

test('ververs: ziet dat er iets nieuws is', async () => {
  const sb = new NepSupabase();
  const sleutel = await maakSleutel('verzonnen-zin-voor-testjes', ID);
  await sb.zet('geld', await dicht('{"potjes":[]}', sleutel));
  const o = new Opslag(sb);
  o.sleutel = sleutel;
  await o.haal('geld');
  assert.deepEqual(await o.ververs(), []);
  await sb.zet('geld', await dicht('{"potjes":[{"id":"x"}]}', sleutel));
  assert.deepEqual(await o.ververs(), ['geld']);
});

test('verkeerde zin: niks overschreven', async () => {
  const sb = new NepSupabase();
  const goed = await maakSleutel('verzonnen-zin-voor-testjes', ID);
  await sb.zet('wensen', await dicht('{"wensen":[]}', goed));
  const voor = sb.rijen.get('wensen').inhoud;
  const o = new Opslag(sb);
  o.sleutel = await maakSleutel('een andere zin', ID);
  await assert.rejects(o.wijzig('wensen', (d) => d));
  assert.equal(sb.rijen.get('wensen').inhoud, voor);
  // zetZin met een verkeerde zin geeft false (en bewaart niks).
  assert.equal(await o.zetZin('nog een andere zin'), false);
});
