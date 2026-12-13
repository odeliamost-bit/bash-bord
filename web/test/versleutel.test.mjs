// Testjes: versleutelt de website precies zoals de app (logica/Versleutel.kt)?
// Draaien: node --test web/test/
import test from 'node:test';
import assert from 'node:assert/strict';
import { maakSleutel, dicht, open, isDicht, zinOk, VerkeerdeZin } from '../js/versleutel.js';

// Verzonnen zin en verzonnen id (geen echte gegevens).
const ZIN = 'verzonnen-zin-voor-testjes';
const ID = '00000000-1111-2222-3333-444444444444';
const TEKST = '{"versie":1,"onthoud":[{"id":"a","tekst":"Gesprek met mentor 🎓"}]}';

// Gemaakt met dezelfde regels als de app (PBKDF2-SHA256 210.000 rondes, AES-256-GCM, vaste iv 0..11).
// Dezelfde tekst staat in app/src/test/.../VersleutelWebTest.kt: daar opent de app hem ook.
export const VAN_APP =
  'enc1:AAECAwQFBgcICQoLejeBiHjbgzGRgvgFVF0bEgv5x5776GxUWX3FUCvH242k1uLQu2Do1Ed/pbuRns0NqfzRri6X7GSz4Mp/rs5IBhyfVZO1kozkeKNIfT5U9RfDsC3fUA==';

test('opent tekst die de app versleutelde', async () => {
  const sleutel = await maakSleutel(ZIN, ID);
  assert.equal(await open(VAN_APP, sleutel), TEKST);
});

test('spaties om de zin maken niet uit (net als de app)', async () => {
  const sleutel = await maakSleutel(`  ${ZIN} `, ID);
  assert.equal(await open(VAN_APP, sleutel), TEKST);
});

test('heen en terug', async () => {
  const sleutel = await maakSleutel(ZIN, ID);
  const d = await dicht(TEKST, sleutel);
  assert.ok(isDicht(d));
  assert.notEqual(d, await dicht(TEKST, sleutel), 'elke keer een andere iv');
  assert.equal(await open(d, sleutel), TEKST);
});

test('verkeerde zin of ander account = VerkeerdeZin, niks kapot', async () => {
  await assert.rejects(open(VAN_APP, await maakSleutel('een andere zin', ID)), VerkeerdeZin);
  await assert.rejects(open(VAN_APP, await maakSleutel(ZIN, 'ander-id')), VerkeerdeZin);
});

test('oude onversleutelde tekst komt gewoon terug', async () => {
  const sleutel = await maakSleutel(ZIN, ID);
  assert.equal(await open('{"a":1}', sleutel), '{"a":1}');
});

test('zin minstens 8 tekens', () => {
  assert.equal(zinOk('kort'), false);
  assert.equal(zinOk('  1234567  '), false);
  assert.equal(zinOk('12345678'), true);
});
