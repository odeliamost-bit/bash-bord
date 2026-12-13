// Versleutelen, precies zoals de app (app/.../logica/Versleutel.kt).
//
// - Sleutel = PBKDF2-SHA256(geheime zin, "bash-bord|" + Supabase-id), 210.000 rondes, 32 bytes.
// - Online tekst = "enc1:" + base64(iv (12 bytes) + versleutelde tekst + controle (16 bytes)), AES-256-GCM.
// - De zin zelf wordt nergens bewaard. De sleutel wordt een CryptoKey die niet uit de browser te halen is.
// Werkt in de browser én in Node (voor de testjes): alleen WebCrypto.

export const VOORVOEGSEL = 'enc1:';
const RONDES = 210_000;
const IV = 12;

const tekstNaarBytes = (t) => new TextEncoder().encode(t);

/** Minstens 8 tekens, net als in de app. */
export const zinOk = (zin) => zin.trim().length >= 8;

/** Zelfde zin + zelfde account = zelfde sleutel als op de telefoon. [bewaarbaar] = false: de sleutel kan de browser niet uit. */
export async function maakSleutel(zin, gebruiker) {
  const basis = await crypto.subtle.importKey('raw', tekstNaarBytes(zin.trim()), 'PBKDF2', false, ['deriveKey']);
  return crypto.subtle.deriveKey(
    { name: 'PBKDF2', hash: 'SHA-256', salt: tekstNaarBytes(`bash-bord|${gebruiker}`), iterations: RONDES },
    basis,
    { name: 'AES-GCM', length: 256 },
    false,
    ['encrypt', 'decrypt'],
  );
}

export const isDicht = (inhoud) => inhoud.startsWith(VOORVOEGSEL);

function naarBase64(bytes) {
  let s = '';
  for (let i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode(...bytes.subarray(i, i + 0x8000));
  return btoa(s);
}

function uitBase64(tekst) {
  const s = atob(tekst);
  const b = new Uint8Array(s.length);
  for (let i = 0; i < s.length; i++) b[i] = s.charCodeAt(i);
  return b;
}

export async function dicht(tekst, sleutel) {
  const iv = crypto.getRandomValues(new Uint8Array(IV));
  const uit = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, sleutel, tekstNaarBytes(tekst)));
  const alles = new Uint8Array(IV + uit.length);
  alles.set(iv);
  alles.set(uit, IV);
  return VOORVOEGSEL + naarBase64(alles);
}

export class VerkeerdeZin extends Error {
  constructor() {
    super('Geheime zin klopt niet');
  }
}

/** Terug naar gewone tekst. Verkeerde zin = VerkeerdeZin. Oude, onversleutelde tekst komt ongewijzigd terug. */
export async function open(inhoud, sleutel) {
  if (!isDicht(inhoud)) return inhoud;
  try {
    const alles = uitBase64(inhoud.slice(VOORVOEGSEL.length));
    const uit = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: alles.subarray(0, IV) }, sleutel, alles.subarray(IV));
    return new TextDecoder('utf-8', { fatal: true }).decode(uit);
  } catch {
    throw new VerkeerdeZin();
  }
}
