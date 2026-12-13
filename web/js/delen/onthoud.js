// Onthoud: alles terugvinden, iets nieuws vastleggen, afvinken.
// Mensen zit er (voor nu) niet in, op Odelia's wens. "wie" staat wel klein onder een regel.
import { e, vandaag, plusDagen, wanneerTekst, venster, zeker, melding, voorlees, kanInspreken, spreek } from '../ui.js';
import { onthoudLijst, indeling, zoekOnthoud, groepen, titel, nieuwOnthoud, pasOnthoud, voegOnthoudToe } from '../logica.js';

export const scherm = { id: 'onthoud', titel: 'Onthoud', icoon: 'Onthoud', toon };

let zoek = '';
let filter = null;
let klaarOpen = false;

async function toon(hoofd, ctx, [stap]) {
  const d = await ctx.opslag.haal('onthoud');
  const alles = onthoudLijst(d);
  const dag = vandaag();
  let lijst = zoekOnthoud(alles, zoek);
  if (filter) lijst = lijst.filter((o) => o.groep === filter);
  const g = indeling(lijst, dag);

  const blok = (kop, l, open = true) =>
    l.length ? `<div class="groepkop">${kop} <span class="klein">(${l.length})</span></div>${open ? l.map((o) => regel(o, dag)).join('') : ''}` : '';

  hoofd.innerHTML = `
  <div class="kop"><h1>📌 Onthoud</h1>
    <div class="rechts"><button class="knop" data-nieuw>＋ Iets onthouden</button></div></div>
  <form class="zoekbalk" data-zoek><input type="search" placeholder="Zoek: naam, school, PVB…" value="${e(zoek)}" aria-label="Zoeken"></form>
  <div class="chips">${[null, ...groepen(alles)].map((x) => `<button class="chip${x === filter ? ' aan' : ''}" data-filter="${e(x ?? '')}">${e(x ?? 'Alles')}</button>`).join('')}</div>
  <div class="k">
    ${blok('⏰ Te laat', g.telaat)}${blok('☀️ Vandaag', g.vandaag)}${blok('📅 Deze week', g.week)}${blok('🗓️ Later', g.later)}${blok('📝 Zonder datum', g.zonder)}
    ${g.klaar.length ? `<button class="groepkop" data-klaar style="text-align:left">${klaarOpen ? '▾' : '▸'} ✅ Klaar <span class="klein">(${g.klaar.length})</span></button>${klaarOpen ? g.klaar.slice(0, 50).map((o) => regel(o, dag)).join('') : ''}` : ''}
    ${lijst.length ? '' : `<p class="leeg">${alles.length ? 'Niks gevonden.' : 'Nog niks om te onthouden.'}</p>`}
  </div>
  <p class="klein">Wat je hier verandert, komt ook op je telefoon (die krijgt een seintje de dag ervoor).</p>`;

  const veld = hoofd.querySelector('[data-zoek] input');
  veld.addEventListener('input', () => {
    zoek = veld.value;
    toon(hoofd, ctx, []).then(() => {
      const v = hoofd.querySelector('[data-zoek] input');
      v.focus();
      v.setSelectionRange(v.value.length, v.value.length);
    });
  });
  hoofd.querySelector('[data-zoek]').addEventListener('submit', (ev) => ev.preventDefault());
  hoofd.querySelectorAll('[data-filter]').forEach((b) =>
    b.addEventListener('click', () => {
      filter = b.dataset.filter || null;
      toon(hoofd, ctx, []);
    }),
  );
  hoofd.querySelector('[data-klaar]')?.addEventListener('click', () => {
    klaarOpen = !klaarOpen;
    toon(hoofd, ctx, []);
  });
  hoofd.querySelector('[data-nieuw]').addEventListener('click', () => nieuw(ctx, alles));
  hoofd.querySelectorAll('[data-vink]').forEach((b) =>
    b.addEventListener('click', async () => {
      try {
        await ctx.opslag.wijzig('onthoud', (x) => pasOnthoud(x, b.dataset.vink, (o) => ({ ...o, klaar: !o.klaar })));
        toon(hoofd, ctx, []);
      } catch (err) {
        ctx.fout(err);
      }
    }),
  );
  hoofd.querySelectorAll('[data-weg]').forEach((b) =>
    b.addEventListener('click', () =>
      zeker('Weggooien?', async () => {
        try {
          await ctx.opslag.wijzig('onthoud', (x) => pasOnthoud(x, b.dataset.weg, (o) => ({ ...o, verwijderd: true })));
          melding('🗑️ Weggegooid');
          toon(hoofd, ctx, []);
        } catch (err) {
          ctx.fout(err);
        }
      }),
    ),
  );
  hoofd.querySelectorAll('[data-pas]').forEach((b) => b.addEventListener('click', () => nieuw(ctx, alles, alles.find((o) => o.id === b.dataset.pas))));

  if (stap === 'nieuw') {
    history.replaceState(null, '', '#onthoud');
    nieuw(ctx, alles);
  }
}

function regel(o, dag) {
  const sub = [o.groep, o.wie, o.waar].filter(Boolean).join(' · ');
  const kleur = o.klaar ? 'groen' : o.wanneer && o.wanneer <= dag ? 'rood' : '';
  return `<div class="regel${o.klaar ? ' klaar' : ''}">
    <button class="vink${o.klaar ? ' aan' : ''}" data-vink="${e(o.id)}" aria-label="${o.klaar ? 'Toch niet klaar' : 'Klaar'}">${o.klaar ? '✓' : ''}</button>
    <div class="wat">${e(titel(o))}${sub ? `<small>${e(sub)}</small>` : ''}</div>
    ${o.wanneer ? `<span class="datum ${kleur}">${e(wanneerTekst(o.wanneer))}</span>` : ''}
    ${voorlees([titel(o), o.wanneer ? wanneerTekst(o.wanneer) : ''].join('. '))}
    <button class="rond" data-pas="${e(o.id)}" title="Aanpassen" aria-label="Aanpassen">✏️</button>
    <button class="rond" data-weg="${e(o.id)}" title="Weggooien" aria-label="Weggooien">🗑️</button>
  </div>`;
}

/** Venster om iets nieuws vast te leggen (of [oud] aan te passen). */
function nieuw(ctx, alles, oud = null) {
  const dag = vandaag();
  let wanneer = oud?.wanneer ?? null;
  let groep = oud?.groep ?? null;
  const snel = [['Vandaag', dag], ['Morgen', plusDagen(dag, 1)], ['Over een week', plusDagen(dag, 7)], ['Geen datum', null]];
  venster(
    `<div class="titel">${oud ? '✏️ Aanpassen' : '📌 Iets onthouden'}</div>
     <label class="veld"><span>Wat moet je onthouden?</span>
       <div class="rij" style="flex-wrap:nowrap"><textarea data-tekst placeholder="Bijv. verslag inleveren bij meneer Jansen" style="min-height:80px">${e(oud?.tekst ?? '')}</textarea>
       ${kanInspreken() ? '<button type="button" class="rond" data-mic title="Inspreken" aria-label="Inspreken">🎤</button>' : ''}</div></label>
     <div class="veld"><span>Wanneer?</span><div class="chips" data-snel>${snel.map(([t, w]) => `<button type="button" class="chip" data-w="${w ?? ''}">${t}</button>`).join('')}</div>
       <input type="date" data-datum value="${wanneer ?? ''}"></div>
     <div class="veld"><span>Bij wat hoort het?</span><div class="chips" data-groepen>${groepen(alles).map((x) => `<button type="button" class="chip" data-g="${e(x)}">${e(x)}</button>`).join('')}</div>
       <input type="text" data-groep placeholder="Of typ zelf: PVB, keuzedeel…" value="${e(groep ?? '')}"></div>
     <div class="rij"><label class="veld" style="flex:1"><span>Wie? (mag leeg)</span><input type="text" data-wie value="${e(oud?.wie ?? '')}"></label>
       <label class="veld" style="flex:1"><span>Waar? (mag leeg)</span><input type="text" data-waar value="${e(oud?.waar ?? '')}"></label></div>
     <div class="rij eind"><button class="knop licht klein" data-sluit>Annuleren</button><button class="knop" data-bewaar>💾 Bewaren</button></div>`,
    (k, sluit) => {
      const datum = k.querySelector('[data-datum]');
      const groepVeld = k.querySelector('[data-groep]');
      const kleur = () => {
        k.querySelectorAll('[data-w]').forEach((b) => b.classList.toggle('aan', (b.dataset.w || null) === wanneer));
        k.querySelectorAll('[data-g]').forEach((b) => b.classList.toggle('aan', b.dataset.g === groep));
      };
      kleur();
      k.querySelectorAll('[data-w]').forEach((b) =>
        b.addEventListener('click', () => {
          wanneer = b.dataset.w || null;
          datum.value = wanneer ?? '';
          kleur();
        }),
      );
      datum.addEventListener('change', () => {
        wanneer = datum.value || null;
        kleur();
      });
      k.querySelectorAll('[data-g]').forEach((b) =>
        b.addEventListener('click', () => {
          groep = groep === b.dataset.g ? null : b.dataset.g;
          groepVeld.value = groep ?? '';
          kleur();
        }),
      );
      groepVeld.addEventListener('input', () => {
        groep = groepVeld.value.trim() || null;
        kleur();
      });
      k.querySelector('[data-mic]')?.addEventListener('click', () =>
        spreek((t) => {
          const v = k.querySelector('[data-tekst]');
          v.value = (v.value ? v.value + ' ' : '') + t;
        }),
      );
      k.querySelector('[data-bewaar]').addEventListener('click', async () => {
        const tekst = k.querySelector('[data-tekst]').value.trim();
        if (!tekst) return melding('Typ eerst wat je wilt onthouden');
        const wie = k.querySelector('[data-wie]').value.trim() || null;
        const waar = k.querySelector('[data-waar]').value.trim() || null;
        try {
          if (oud) await ctx.opslag.wijzig('onthoud', (x) => pasOnthoud(x, oud.id, (o) => ({ ...o, tekst, wanneer, groep, wie, waar })));
          else await ctx.opslag.wijzig('onthoud', (x) => voegOnthoudToe(x, nieuwOnthoud({ tekst, wanneer, groep, wie, waar })));
          sluit();
          melding(oud ? '✅ Aangepast' : '✅ Onthouden! Staat ook op je telefoon.');
          ctx.opnieuw();
        } catch (err) {
          ctx.fout(err);
        }
      });
    },
  );
}
