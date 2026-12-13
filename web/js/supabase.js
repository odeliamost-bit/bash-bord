// Praat met Odelia's eigen Supabase (zelfde als app/.../online/Supabase.kt).
// - Alleen https en alleen naar het eigen project (adres uit config.js, gezet door GitHub bij het online zetten).
// - Inloggen met de link uit de mail. Geen wachtwoorden.
// - Alleen de onderdelen die online mogen (zelfde lijst als SyncRegels.kt). Uren en cyclus komen hier nooit.
// Dit is de enige plek in web/ die met internet praat (naast weer.js voor Open-Meteo, na "ja").

export const ONLINE = ['geld', 'onthoud', 'leren', 'wensen', 'recepten', 'mensen', 'fotos', 'instellingen', 'advies', 'weer'];
const TABEL = 'kompas_data';
const SESSIE = 'bashbord-sessie';
const MAX = 5_000_000;

export class Fout extends Error {
  constructor(code, bericht) {
    super(bericht);
    this.code = code;
  }
}

export class Supabase {
  constructor(basis, sleutel) {
    basis = basis.replace(/\/+$/, '');
    if (!basis.startsWith('https://')) throw new Error('Alleen https');
    this.basis = basis;
    this.host = new URL(basis).host;
    this.sleutel = sleutel;
    this.sessie = this.#leesSessie();
  }

  // ---------- Inloggen ----------

  /** Stuurt een mail met een link. De link komt terug op deze website ([terug]). */
  async vraagLink(email, terug) {
    await this.#vraag(`/auth/v1/otp?redirect_to=${encodeURIComponent(terug)}`, { email, create_user: false });
  }

  /** Na de tik op de link: Supabase zet #access_token=…&refresh_token=… achter het adres. */
  async uitAdres(hash) {
    const p = new URLSearchParams(hash.replace(/^#/, ''));
    if (p.get('error_description')) throw new Fout(400, p.get('error_description'));
    const ververs = p.get('refresh_token');
    if (!ververs) return false;
    await this.#nieuweSessie(await this.#vraag('/auth/v1/token?grant_type=refresh_token', { refresh_token: ververs }));
    return true;
  }

  /**
   * Reserve: de link uit de mail plakken (rechtsklik → Link kopiëren), bijv. als hij naar de telefoon-app wijst.
   * We halen de code uit de link en vragen zelf de sessie op. Zo gaat de link niet naar een andere website.
   */
  async metGeplakteLink(tekst) {
    let url;
    try {
      url = new URL(tekst.trim());
    } catch {
      throw new Fout(400, 'Dat is geen link');
    }
    if (url.host !== this.host) throw new Fout(400, 'Dit is niet de link uit de Bash-bord-mail');
    const code = url.searchParams.get('token');
    const soort = url.searchParams.get('type') || 'magiclink';
    if (!code) throw new Fout(400, 'Er zit geen code in deze link');
    try {
      await this.#nieuweSessie(await this.#vraag('/auth/v1/verify', { type: soort, token_hash: code }));
    } catch (e) {
      // Oudere soort "magiclink" niet geaccepteerd? Dan als "email" (dezelfde code, nog niet gebruikt).
      if (soort === 'email' || !(e.code >= 400 && e.code < 500)) throw e;
      await this.#nieuweSessie(await this.#vraag('/auth/v1/verify', { type: 'email', token_hash: code }));
    }
  }

  async logUit() {
    const s = this.sessie;
    this.sessie = null;
    localStorage.removeItem(SESSIE);
    if (s) {
      try {
        await this.#vraag('/auth/v1/logout', {}, s.toegang);
      } catch {
        // Lukt het niet? Hier is de sessie toch al weg.
      }
    }
  }

  async #nieuweSessie(o) {
    const g = o.user;
    if (!g?.id) throw new Fout(400, 'Geen gebruiker');
    this.sessie = {
      email: g.email || '',
      id: g.id,
      toegang: o.access_token,
      ververs: o.refresh_token,
      verloopt: Date.now() + (o.expires_in || 3600) * 1000,
    };
    localStorage.setItem(SESSIE, JSON.stringify(this.sessie));
  }

  #leesSessie() {
    try {
      const s = JSON.parse(localStorage.getItem(SESSIE));
      return s?.id && s?.ververs ? s : null;
    } catch {
      return null;
    }
  }

  async #geldig() {
    if (!this.sessie) throw new Fout(401, 'Niet ingelogd');
    if (Date.now() < this.sessie.verloopt - 60_000) return this.sessie;
    try {
      await this.#nieuweSessie(await this.#vraag('/auth/v1/token?grant_type=refresh_token', { refresh_token: this.sessie.ververs }));
    } catch (e) {
      if (e.code >= 400 && e.code < 500) {
        this.sessie = null;
        localStorage.removeItem(SESSIE);
      }
      throw e;
    }
    return this.sessie;
  }

  // ---------- Gegevens ----------

  /** Eén onderdeel: { inhoud, versie } of null als er nog niks staat. */
  async haal(naam) {
    mag(naam);
    const s = await this.#geldig();
    const rijen = await this.#vraag(`/rest/v1/${TABEL}?select=onderdeel,inhoud,updated_at&onderdeel=eq.${naam}`, null, s.toegang);
    return rijen.length ? { inhoud: rijen[0].inhoud, versie: rijen[0].updated_at } : null;
  }

  async zet(naam, inhoud) {
    mag(naam);
    const s = await this.#geldig();
    const rijen = await this.#vraag(
      `/rest/v1/${TABEL}?on_conflict=user_id,onderdeel`,
      [{ user_id: s.id, onderdeel: naam, inhoud }],
      s.toegang,
      { Prefer: 'resolution=merge-duplicates,return=representation' },
    );
    return { inhoud: rijen[0].inhoud, versie: rijen[0].updated_at };
  }

  async #vraag(pad, body, token, extra = {}) {
    const url = new URL(this.basis + pad);
    if (url.protocol !== 'https:' || url.host !== this.host) throw new Error(`Niet toegestaan: ${url.host}`);
    const kop = { apikey: this.sleutel, ...extra };
    if (token) kop.Authorization = `Bearer ${token}`;
    if (body !== null) kop['Content-Type'] = 'application/json';
    const antwoord = await fetch(url, {
      method: body === null ? 'GET' : 'POST',
      headers: kop,
      body: body === null ? undefined : JSON.stringify(body),
      redirect: 'error',
      cache: 'no-store',
      credentials: 'omit',
    });
    const tekst = await antwoord.text();
    if (tekst.length > MAX) throw new Fout(0, 'Antwoord te groot');
    if (!antwoord.ok) throw new Fout(antwoord.status, tekst.slice(0, 200));
    return tekst ? JSON.parse(tekst) : null;
  }
}

function mag(naam) {
  if (!ONLINE.includes(naam)) throw new Error(`${naam} mag niet online`);
}
