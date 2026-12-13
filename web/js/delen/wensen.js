// Wensen: tegels met hartjes, tik = details (beschrijving, links), nieuwe wens toevoegen.
import { e, venster, zeker, melding, euro, leesBedrag, uuid } from '../ui.js';
import { volgendHartje, winkel, linksUit } from '../logica.js';

export const scherm = { id: 'wensen', titel: 'Wensen', icoon: 'Wensen', toon };

let soortFilter = null;
let gekochtZien = false;

const hartjes = (n) => '❤️'.repeat(n) + '🤍'.repeat(3 - n);

async function toon(hoofd, ctx) {
  const d = await ctx.opslag.haal('wensen');
  const soorten = ctx.vast.wensSoorten;
  const alles = d?.wensen ?? [];
  const lijst = alles.filter((w) => (!soortFilter || w.soort === soortFilter) && (gekochtZien || !w.gekocht));
  const kleur = ['#FDE2E4', '#FDF1D2', '#DCEFF0', '#E4ECF9', '#EDE6F6', '#E6F2E8'];

  hoofd.innerHTML = `
  <div class="kop"><h1>💖 Wensen</h1><div class="rechts"><button class="knop" data-nieuw>＋ Nieuwe wens</button></div></div>
  <div class="chips">
    <button class="chip${!soortFilter ? ' aan' : ''}" data-s="">Alles</button>
    ${soorten.map((s) => `<button class="chip${soortFilter === s.id ? ' aan' : ''}" data-s="${s.id}">${s.emoji} ${e(s.label)}</button>`).join('')}
    <button class="chip${gekochtZien ? ' aan' : ''}" data-gekocht>🛍️ Ook gekocht</button>
  </div>
  <div class="tegels" style="grid-template-columns:repeat(auto-fill,minmax(200px,1fr))">
    ${lijst.map((w, i) => `<button class="tg${w.gekocht ? ' gekocht' : ''}" data-w="${e(w.id)}" style="background:${kleur[i % kleur.length]}">
      <span class="e">${e(w.emoji || '✨')}</span>${e(w.naam)}
      <small>${[w.winkel, w.prijs != null ? euro(w.prijs) : null, w.gekocht ? 'gekocht ✓' : null].filter(Boolean).map(e).join(' · ')}</small>
      <span class="hartjes">${hartjes(w.hartjes ?? 0)}</span></button>`).join('') || '<p class="leeg">Geen wensen hier.</p>'}
  </div>`;

  hoofd.querySelectorAll('[data-s]').forEach((b) => b.addEventListener('click', () => ((soortFilter = b.dataset.s || null), toon(hoofd, ctx))));
  hoofd.querySelector('[data-gekocht]').addEventListener('click', () => ((gekochtZien = !gekochtZien), toon(hoofd, ctx)));
  hoofd.querySelector('[data-nieuw]').addEventListener('click', () => bewerk(ctx, d, null, () => toon(hoofd, ctx)));
  hoofd.querySelectorAll('[data-w]').forEach((b) => b.addEventListener('click', () => details(ctx, d, alles.find((w) => w.id === b.dataset.w), () => toon(hoofd, ctx))));
}

async function pas(ctx, id, wat) {
  await ctx.opslag.wijzig('wensen', (x) => {
    const y = x ?? { versie: 1, wensen: [] };
    y.wensen = (y.wensen ?? []).map((w) => (w.id === id ? { ...wat(w), updatedAt: Date.now() } : w));
    return y;
  });
}

function details(ctx, d, w, klaar) {
  const geld = ctx.opslag.cache?.get?.('geld')?.data;
  const potje = geld?.potjes?.find((p) => p.id === w.potje);
  venster(
    `<div class="titel">${e(w.emoji || '✨')} ${e(w.naam)}</div>
     ${w.beschrijving ? `<p style="white-space:pre-line">${e(w.beschrijving)}</p>` : ''}
     <button class="chip" data-hart style="align-self:flex-start">${hartjes(w.hartjes ?? 0)} <span class="klein">tik = meer of minder</span></button>
     ${w.prijs != null ? `<p>💶 ${euro(w.prijs)}${potje ? ` · sparen in ${e(potje.emoji)} ${e(potje.naam)}` : ''}</p>` : ''}
     ${(w.links ?? []).length ? `<div class="veld"><span>Links</span>${w.links.map((l) => `<a href="${e(l)}" target="_blank" rel="noopener noreferrer">🔗 ${e(winkel(l) ?? l)}</a>`).join('')}</div>` : ''}
     <div class="rij eind">
       <button class="knop licht klein" data-weg>🗑️ Weg</button>
       <button class="knop licht klein" data-pas>✏️ Aanpassen</button>
       <button class="knop klein ${w.gekocht ? 'licht' : 'groen'}" data-koop>${w.gekocht ? '↩️ Toch niet gekocht' : '🛍️ Gekocht!'}</button>
     </div>`,
    (k, sluit) => {
      const klik = (sel, f) => k.querySelector(sel).addEventListener('click', f);
      klik('[data-hart]', async () => {
        try {
          await pas(ctx, w.id, (x) => ({ ...x, hartjes: volgendHartje(x.hartjes) }));
          w.hartjes = volgendHartje(w.hartjes);
          k.querySelector('[data-hart]').firstChild.textContent = hartjes(w.hartjes) + ' ';
          klaar();
        } catch (err) {
          ctx.fout(err);
        }
      });
      klik('[data-koop]', async () => {
        try {
          await pas(ctx, w.id, (x) => ({ ...x, gekocht: !x.gekocht }));
          sluit();
          melding(w.gekocht ? '↩️ Weer op je lijstje' : '🎉 Gekocht!');
          klaar();
        } catch (err) {
          ctx.fout(err);
        }
      });
      klik('[data-pas]', () => {
        sluit();
        bewerk(ctx, d, w, klaar);
      });
      klik('[data-weg]', () => {
        sluit();
        zeker(`"${w.naam}" weggooien?`, async () => {
          try {
            await ctx.opslag.wijzig('wensen', (x) => ({ ...x, wensen: (x?.wensen ?? []).filter((y) => y.id !== w.id) }));
            klaar();
          } catch (err) {
            ctx.fout(err);
          }
        });
      });
    },
  );
}

function bewerk(ctx, d, oud, klaar) {
  const soorten = ctx.vast.wensSoorten;
  let soort = oud?.soort ?? 'Overig';
  let hart = oud?.hartjes ?? 0;
  venster(
    `<div class="titel">${oud ? '✏️ Wens aanpassen' : '💖 Nieuwe wens'}</div>
     <label class="veld"><span>Wat wil je?</span><input type="text" data-naam value="${e(oud?.naam ?? '')}" placeholder="Bijv. groene wol"></label>
     <div class="veld"><span>Soort</span><div class="chips">${soorten.map((s) => `<button type="button" class="chip" data-s="${s.id}">${s.emoji} ${e(s.label)}</button>`).join('')}</div></div>
     <div class="veld"><span>Hoe graag?</span><div class="chips">${[0, 1, 2, 3].map((n) => `<button type="button" class="chip" data-h="${n}">${n ? '❤️'.repeat(n) : '🤍'}</button>`).join('')}</div></div>
     <label class="veld"><span>Link(s) (mag leeg)</span><textarea data-links placeholder="https://…" style="min-height:60px">${e((oud?.links ?? []).join('\n'))}</textarea></label>
     <label class="veld"><span>Uitleg (mag leeg)</span><textarea data-uitleg>${e(oud?.beschrijving ?? '')}</textarea></label>
     <label class="veld"><span>Prijs (mag leeg)</span><input type="text" inputmode="decimal" data-prijs value="${oud?.prijs != null ? euro(oud.prijs, false) : ''}" placeholder="€ 0,00"></label>
     <div class="rij eind"><button class="knop licht klein" data-sluit>Annuleren</button><button class="knop" data-bewaar>💾 Bewaren</button></div>`,
    (k, sluit) => {
      const kleur = () => {
        k.querySelectorAll('[data-s]').forEach((b) => b.classList.toggle('aan', b.dataset.s === soort));
        k.querySelectorAll('[data-h]').forEach((b) => b.classList.toggle('aan', Number(b.dataset.h) === hart));
      };
      kleur();
      k.querySelectorAll('[data-s]').forEach((b) => b.addEventListener('click', () => ((soort = b.dataset.s), kleur())));
      k.querySelectorAll('[data-h]').forEach((b) => b.addEventListener('click', () => ((hart = Number(b.dataset.h)), kleur())));
      k.querySelector('[data-bewaar]').addEventListener('click', async () => {
        const naam = k.querySelector('[data-naam]').value.trim();
        if (!naam) return melding('Typ eerst wat je wilt');
        const links = linksUit(k.querySelector('[data-links]').value);
        const prijsTekst = k.querySelector('[data-prijs]').value.trim();
        const prijs = prijsTekst ? leesBedrag(prijsTekst) : null;
        if (prijsTekst && prijs == null) return melding('Die prijs snap ik niet. Typ bijv. 12,50');
        const emoji = oud && oud.soort === soort ? oud.emoji : soorten.find((s) => s.id === soort)?.emoji ?? '✨';
        const wens = {
          ...(oud ?? {}),
          id: oud?.id ?? uuid(),
          naam,
          emoji,
          soort,
          winkel: links.map(winkel).find(Boolean) ?? null,
          links,
          hartjes: hart,
          gekocht: oud?.gekocht ?? false,
          beschrijving: k.querySelector('[data-uitleg]').value.trim(),
          prijs,
          potje: oud?.potje ?? null,
          updatedAt: Date.now(),
        };
        try {
          await ctx.opslag.wijzig('wensen', (x) => {
            const y = x ?? { versie: 1, wensen: [] };
            const l = y.wensen ?? [];
            y.wensen = l.some((w) => w.id === wens.id) ? l.map((w) => (w.id === wens.id ? wens : w)) : [wens, ...l];
            return y;
          });
          sluit();
          melding('✅ Bewaard');
          klaar();
        } catch (err) {
          ctx.fout(err);
        }
      });
    },
  );
}
