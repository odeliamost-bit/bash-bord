// Instellingen van de laptop. Blijven op deze laptop (gaan niet online en veranderen niks op je telefoon).
import { e, melding, zeker } from '../ui.js';
import { lokaal, ALTIJD, maakMeisje } from '../lokaal.js';

export const scherm = { id: 'instellingen', titel: 'Instellingen', icoon: 'Instellingen', toon };

async function toon(hoofd, ctx) {
  const weg = lokaal.verborgen();
  const schakel = (aan, data, label, sub = '') =>
    `<label class="regel" style="cursor:pointer"><div class="wat">${label}${sub ? `<small>${sub}</small>` : ''}</div>
      <input type="checkbox" ${aan ? 'checked' : ''} ${data} style="width:28px;height:28px;accent-color:#4E9A68"></label>`;

  hoofd.innerHTML = `
  <div class="kop"><h1>⚙️ Instellingen</h1></div>
  <div class="raster">
    <div class="k"><div class="titel">🎨 Uiterlijk</div>
      ${schakel(lokaal.groot(), 'data-groot', '🔠 Grote tekst', 'Alles een stukje groter')}
    </div>
    <div class="k"><div class="titel">👧 Meisje op Thuis</div>
      <span class="klein">Kies je uitgeknipte meisje (.png zonder achtergrond). Ze blijft op deze laptop.</span>
      <img src="${lokaal.meisje() || 'meisje.png'}" alt="" style="height:120px;align-self:center;object-fit:contain">
      <label class="knop" style="cursor:pointer">🖼️ ${lokaal.meisje() ? 'Ander meisje kiezen' : 'Meisje kiezen'}<input type="file" accept="image/png,image/webp,image/jpeg" data-meisje hidden></label>
      ${lokaal.meisje() ? '<button class="knop licht" data-meisje-weg>↩️ Terug naar het oude meisje</button>' : ''}
    </div>
    <div class="k"><div class="titel">🧭 Menu</div><span class="klein">Wat zie je links in het menu? Thuis en Instellingen blijven altijd.</span>
      ${ctx.schermen.filter((s) => !ALTIJD.includes(s.id)).map((s) => schakel(!weg.includes(s.id), `data-menu="${s.id}"`, e(s.titel))).join('')}
    </div>
    <div class="k"><div class="titel">🔒 Privacy</div>
      <div class="regel"><span>☁️</span><div class="wat">Op de laptop<small>Onthoud, Geld, Wensen, Leren, Recepten, Zeilweer, Advies. Versleuteld met je geheime zin.</small></div></div>
      <div class="regel"><span>📱</span><div class="wat">Alleen op je telefoon<small>Werk en uren, Cyclus, Beleggen, ING-meldingen. Die gaan nooit online.</small></div></div>
      <div class="regel"><span>💻</span><div class="wat">Op deze laptop bewaard<small>Alleen je inlog, de sleutel (niet uit te lezen) en je meisje-plaatje. Je gegevens zelf niet.</small></div></div>
    </div>
    <div class="k"><div class="titel">👤 Account</div>
      ${ctx.sb?.sessie ? `<p>Ingelogd als <b>${e(ctx.sb.sessie.email)}</b></p>` : '<p class="klein">Voorbeeld-stand (niet ingelogd).</p>'}
      <button class="knop licht" data-uit>👋 Uitloggen op deze laptop</button>
      <span class="klein">Daarna moet je opnieuw inloggen en je geheime zin typen. Op je telefoon verandert niks.</span>
    </div>
    <div class="k"><div class="titel">💻 Als app op je laptop</div>
      <p>In Chrome: klik rechtsboven op <b>⋮</b> → <b>Opslaan en delen</b> → <b>Installeren</b> (of het icoontje 🖥️ in de adresbalk). Dan staat Bash-bord als icoontje op je laptop.</p>
    </div>
  </div>`;

  hoofd.querySelector('[data-groot]').addEventListener('change', (ev) => {
    lokaal.zetGroot(ev.target.checked);
    document.documentElement.classList.toggle('groot', ev.target.checked);
  });
  hoofd.querySelectorAll('[data-menu]').forEach((b) =>
    b.addEventListener('change', () => {
      const l = lokaal.verborgen().filter((x) => x !== b.dataset.menu);
      if (!b.checked) l.push(b.dataset.menu);
      lokaal.zetVerborgen(l);
      ctx.opnieuw();
      melding(b.checked ? '👀 Staat weer in het menu' : '🙈 Uit het menu');
    }),
  );
  hoofd.querySelector('[data-meisje]').addEventListener('change', async (ev) => {
    const bestand = ev.target.files?.[0];
    if (!bestand) return;
    try {
      lokaal.zetMeisje(await maakMeisje(bestand));
      melding('👧 Meisje staat op Thuis');
    } catch {
      melding('⚠️ Dit plaatje lukte niet. Probeer een .png');
    }
    toon(hoofd, ctx);
  });
  hoofd.querySelector('[data-meisje-weg]')?.addEventListener('click', () => {
    lokaal.zetMeisje(null);
    melding('↩️ Het oude meisje staat er weer');
    toon(hoofd, ctx);
  });
  hoofd.querySelector('[data-uit]').addEventListener('click', () => zeker('Uitloggen op deze laptop?', () => ctx.uitloggen(), 'Ja, uitloggen'));
}
