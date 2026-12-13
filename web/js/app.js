// Bash-bord op de laptop: opstarten, inloggen, menu en de schermen.
import { Supabase, Fout } from './supabase.js';
import { Opslag } from './opslag.js';
import { zinOk } from './versleutel.js';
import { icoon, KLEI } from './iconen.js';
import { e, melding, lees, minutenGeleden } from './ui.js';
import { lokaal, ALTIJD } from './lokaal.js';
import * as thuis from './delen/thuis.js';
import * as onthoud from './delen/onthoud.js';
import * as geld from './delen/geld.js';
import * as wensen from './delen/wensen.js';
import * as leren from './delen/leren.js';
import * as simulator from './delen/simulator.js';
import * as recepten from './delen/recepten.js';
import * as weer from './delen/weer.js';
import * as advies from './delen/advies.js';
import * as instellingen from './delen/instellingen.js';

// Mail-hulp en Mensen zitten er (voor nu) niet in, op Odelia's wens. Werk/uren en Cyclus gaan nooit online.
const SCHERMEN = [thuis, onthoud, geld, wensen, leren, simulator, recepten, weer, advies, instellingen].map((m) => m.scherm);

const app = document.getElementById('app');
document.body.insertAdjacentHTML('afterbegin', KLEI);

const terugAdres = () => location.origin + location.pathname;

async function start() {
  document.documentElement.classList.toggle('groot', lokaal.groot());
  const vast = await (await fetch('inhoud/vast.json')).json();

  if (new URLSearchParams(location.search).has('demo')) {
    const { DemoOpslag } = await import('./demo.js');
    return bord(new DemoOpslag(), vast, null);
  }

  const cfg = window.BASHBORD || {};
  if (!cfg.url || !cfg.sleutel) {
    return los(`<div class="titel">🔧 Nog niet ingesteld</div><p>De website weet nog niet waar je gegevens staan. Claude zet dit klaar.</p>`);
  }
  const sb = new Supabase(cfg.url, cfg.sleutel);

  // Terug van de link uit de mail?
  if (location.hash.includes('refresh_token') || location.hash.includes('error')) {
    const hash = location.hash;
    history.replaceState(null, '', terugAdres());
    try {
      await sb.uitAdres(hash);
    } catch (err) {
      return inloggen(sb, vast, `Die link werkte niet (${uitleg(err)}). Vraag een nieuwe aan.`);
    }
  }
  if (!sb.sessie) return inloggen(sb, vast);

  const opslag = new Opslag(sb);
  if (!(await opslag.laadSleutel())) return geheimeZin(sb, opslag, vast);
  bord(opslag, vast, sb);
}

function uitleg(err) {
  if (err instanceof Fout) {
    if (err.code === 0) return 'geen internet?';
    if (err.code === 429) return 'even te vaak geprobeerd, wacht een minuut';
    if (/expired|invalid/i.test(err.message)) return 'verlopen of al gebruikt';
    return `fout ${err.code}`;
  }
  return err?.message || 'onbekend';
}

function los(html, bouw) {
  app.innerHTML = `<div class="los"><div class="k"><img src="meisje.png" alt="">${html}</div></div>`;
  bouw?.(app.querySelector('.k'));
}

function inloggen(sb, vast, fout = '') {
  los(
    `<div class="titel">💻 Bash-bord op de laptop</div>
     ${fout ? `<div class="sync fout">⚠️ ${e(fout)}</div>` : ''}
     <div class="stap"><b>1</b><div>Typ je e-mailadres. Je krijgt een mail met een link.</div></div>
     <form class="veld" data-mail><span>E-mailadres</span><input type="email" required autocomplete="email" placeholder="naam@gmail.com">
       <button class="knop vol">📧 Stuur de link</button></form>
     <button class="knop licht klein" data-plak>🔗 Ik heb al een link uit de mail</button>`,
    (k) => {
      k.querySelector('[data-mail]').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const mail = k.querySelector('input').value.trim();
        try {
          await sb.vraagLink(mail, terugAdres());
          kijkInMail(sb, vast, mail);
        } catch (err) {
          inloggen(sb, vast, `Versturen lukte niet (${uitleg(err)}).`);
        }
      });
      k.querySelector('[data-plak]').addEventListener('click', () => plakLink(sb, vast));
    },
  );
}

function kijkInMail(sb, vast, mail) {
  los(
    `<div class="titel">📬 Kijk in je mail</div>
     <div class="stap"><b>2</b><div>Open de mail van Bash-bord (aan <b>${e(mail)}</b>) <u>op deze laptop</u> en klik op de link.</div></div>
     <p class="klein">Geen mail? Kijk ook bij Spam. Hij komt binnen een paar minuten.</p>
     <button class="knop licht klein" data-plak>🔗 De link opent niet goed? Plak hem hier</button>
     <button class="knop licht klein" data-terug>↩️ Ander adres / nieuwe mail</button>`,
    (k) => {
      k.querySelector('[data-plak]').addEventListener('click', () => plakLink(sb, vast));
      k.querySelector('[data-terug]').addEventListener('click', () => inloggen(sb, vast));
    },
  );
}

function plakLink(sb, vast) {
  los(
    `<div class="titel">🔗 Link plakken</div>
     <div class="stap"><b>1</b><div>In de mail: <b>rechtsklik</b> op de link → <b>Link kopiëren</b>.</div></div>
     <div class="stap"><b>2</b><div>Plak hem hieronder (Ctrl + V).</div></div>
     <form class="veld"><input type="text" placeholder="https://…supabase.co/auth/v1/verify?…" required>
       <button class="knop vol">Inloggen</button></form>
     <button class="knop licht klein" data-terug>↩️ Terug</button>`,
    (k) => {
      k.querySelector('form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        try {
          await sb.metGeplakteLink(k.querySelector('input').value);
          start();
        } catch (err) {
          inloggen(sb, vast, `Inloggen met die link lukte niet (${uitleg(err)}).`);
        }
      });
      k.querySelector('[data-terug]').addEventListener('click', () => inloggen(sb, vast));
    },
  );
}

function geheimeZin(sb, opslag, vast, fout = '') {
  los(
    `<div class="titel">🔐 Je geheime zin</div>
     <p>Typ dezelfde geheime zin als op je telefoon. Dat hoeft maar één keer op deze laptop.</p>
     ${fout ? `<div class="sync fout">⚠️ ${e(fout)}</div>` : ''}
     <form class="veld"><input type="password" autocomplete="off" required minlength="8" placeholder="geheime zin">
       <label class="rij klein"><input type="checkbox" data-zien> Laat zien wat ik typ</label>
       <button class="knop vol">🔓 Openen</button></form>
     <p class="klein">De zin wordt nergens bewaard. Ingelogd als ${e(sb.sessie.email)}.</p>
     <button class="knop licht klein" data-uit>👋 Uitloggen</button>`,
    (k) => {
      const veld = k.querySelector('input[type=password]');
      k.querySelector('[data-zien]').addEventListener('change', (ev) => (veld.type = ev.target.checked ? 'text' : 'password'));
      k.querySelector('form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        if (!zinOk(veld.value)) return geheimeZin(sb, opslag, vast, 'Minstens 8 tekens.');
        k.querySelector('button.knop').textContent = '⏳ Even rekenen…';
        try {
          if (await opslag.zetZin(veld.value)) bord(opslag, vast, sb);
          else geheimeZin(sb, opslag, vast, 'Die zin past niet bij je telefoon. Kijk of je hem precies zo typt.');
        } catch (err) {
          geheimeZin(sb, opslag, vast, `Lukte niet (${uitleg(err)}).`);
        }
      });
      k.querySelector('[data-uit]').addEventListener('click', async () => {
        await opslag.vergeet();
        await sb.logUit();
        start();
      });
    },
  );
}

// ---------- Het bord: menu + scherm ----------

function bord(opslag, vast, sb) {
  app.innerHTML = `<div class="bord"><nav class="balk" aria-label="Menu"></nav><main class="hoofd" id="hoofd"></main></div>`;
  const balk = app.querySelector('.balk');
  const hoofd = app.querySelector('#hoofd');
  let huidig = null;
  let fout = null;

  const ctx = {
    opslag,
    vast,
    sb,
    schermen: SCHERMEN,
    ga: (pad) => (location.hash = pad),
    opnieuw: () => toon(),
    syncTekst: () => (fout ? `⚠️ ${fout}` : `☁️ Zelfde als je telefoon · ${minutenGeleden(opslag.laatste) || 'nog niet opgehaald'}`),
    syncFout: () => !!fout,
    ververs: async () => {
      try {
        const anders = await opslag.ververs();
        fout = null;
        if (anders.length) melding('☁️ Nieuw van je telefoon opgehaald');
      } catch (err) {
        fout = `Ophalen lukte niet (${uitleg(err)})`;
      }
      toon(true);
    },
    fout: (err) => {
      if (err instanceof Fout && err.code === 401) return start();
      melding(`⚠️ Lukte niet (${uitleg(err)})`);
    },
    uitloggen: async () => {
      await opslag.vergeet();
      await sb?.logUit();
      location.hash = '';
      start();
    },
  };

  function menu() {
    const weg = lokaal.verborgen();
    const naam = (location.hash.slice(1).split('/')[0]) || 'thuis';
    balk.innerHTML =
      `<div class="logo">🌸 <span>Bash-bord</span></div>` +
      SCHERMEN.filter((s) => ALTIJD.includes(s.id) || !weg.includes(s.id))
        .map((s) => `<a class="mr${s.id === naam ? ' aan' : ''}${s.id === 'instellingen' ? ' onder' : ''}" href="#${s.id}" ${s.id === naam ? 'aria-current="page"' : ''}>${icoon(s.icoon)}<span class="naam">${e(s.titel)}</span></a>`)
        .join('');
  }

  async function toon(stil = false) {
    const [naam, ...rest] = location.hash.slice(1).split('/');
    const scherm = SCHERMEN.find((s) => s.id === naam) || SCHERMEN[0];
    menu();
    if (stil && document.querySelector('.venster')) return; // niet storen tijdens typen
    if (huidig !== scherm.id) hoofd.scrollTo?.(0, 0);
    huidig = scherm.id;
    document.title = `${scherm.titel} · Bash-bord`;
    try {
      await scherm.toon(hoofd, ctx, rest);
    } catch (err) {
      if (err instanceof Fout && err.code === 401) return start();
      hoofd.innerHTML = `<div class="k"><div class="titel">⚠️ Ophalen lukte niet</div><p>${e(uitleg(err))}</p><a class="knop klein" href="">🔄 Opnieuw</a></div>`;
    }
  }

  addEventListener('hashchange', () => toon());
  // Voorlees-knoppen overal.
  app.addEventListener('click', (ev) => {
    const b = ev.target.closest('[data-lees]');
    if (b) lees(b.dataset.lees);
  });
  // Nieuw van de telefoon? Bij terugkomen in het venster en elke 2 minuten even kijken.
  let bezig = false;
  const kijk = async () => {
    if (bezig || document.hidden || document.activeElement?.matches('input, textarea, select')) return;
    bezig = true;
    try {
      const anders = await opslag.ververs();
      fout = null;
      if (anders.length) {
        melding('☁️ Nieuw van je telefoon opgehaald');
        toon(true);
      } else {
        document.querySelectorAll('[data-synctekst]').forEach((x) => (x.textContent = ctx.syncTekst()));
      }
    } catch (err) {
      if (err instanceof Fout && err.code === 401) return start();
      fout = `Ophalen lukte niet (${uitleg(err)})`;
    } finally {
      bezig = false;
    }
  };
  addEventListener('focus', kijk);
  setInterval(kijk, 120_000);
  toon();
}

start().catch((err) => {
  app.innerHTML = `<div class="los"><div class="k"><div class="titel">⚠️ Starten lukte niet</div><p>${e(err.message)}</p></div></div>`;
});

if ('serviceWorker' in navigator && location.protocol === 'https:') navigator.serviceWorker.register('sw.js').catch(() => {});
