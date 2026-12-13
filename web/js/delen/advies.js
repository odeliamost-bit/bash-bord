// Advies: stap-voor-stap uitleg (vaste inhoud uit de app) met ⭐-favorieten (die gaan mee in de sync).
import { e, voorlees } from '../ui.js';

export const scherm = { id: 'advies', titel: 'Advies', icoon: 'Advies', toon };

let soort = null;

async function toon(hoofd, ctx) {
  const d = await ctx.opslag.haal('advies');
  const fav = d?.favorieten ?? [];
  const { adviesSoorten, advies } = ctx.vast;
  const lijst = advies.filter((u) => !soort || (soort === 'fav' ? fav.includes(u.id) : u.soort === soort));
  hoofd.innerHTML = `
  <div class="kop"><h1>🔧 Advies</h1></div>
  <div class="chips"><button class="chip${!soort ? ' aan' : ''}" data-s="">Alles</button><button class="chip${soort === 'fav' ? ' aan' : ''}" data-s="fav">⭐ Mijn favorieten</button>
    ${adviesSoorten.map((s) => `<button class="chip${soort === s.id ? ' aan' : ''}" data-s="${s.id}">${s.emoji} ${e(s.label)}</button>`).join('')}</div>
  <div class="raster">
    ${lijst.map((u) => {
      const lees = `${u.vraag}. Dit heb je nodig: ${u.nodig.map((n) => n.label).join(', ')}. ${u.stappen.map((s, i) => `Stap ${i + 1}. ${s.tekst}`).join(' ')}`;
      return `<div class="k"><div class="titel" style="font-size:1.15em">${e(u.vraag)}<button class="rond" style="margin-left:auto" data-fav="${e(u.id)}" aria-label="Favoriet">${fav.includes(u.id) ? '⭐' : '☆'}</button>${voorlees(lees)}</div>
        <p>${e(u.intro)}</p>
        <div class="chips">${u.nodig.map((n) => `<span class="chip">${e(n.emoji)} ${e(n.label)}</span>`).join('')}</div>
        ${u.stappen.map((s, i) => `<div class="regel"><span style="font-size:1.4em">${e(s.emoji)}</span><div class="wat"><small>Stap ${i + 1}</small>${e(s.tekst)}</div></div>`).join('')}
      </div>`;
    }).join('') || '<p class="leeg">Nog geen favorieten. Tik op ☆ bij een uitleg.</p>'}
  </div>`;
  hoofd.querySelectorAll('[data-s]').forEach((b) => b.addEventListener('click', () => ((soort = b.dataset.s || null), toon(hoofd, ctx))));
  hoofd.querySelectorAll('[data-fav]').forEach((b) =>
    b.addEventListener('click', async () => {
      const id = b.dataset.fav;
      try {
        await ctx.opslag.wijzig('advies', (x) => {
          const l = x?.favorieten ?? [];
          return { ...(x ?? { versie: 1 }), favorieten: l.includes(id) ? l.filter((y) => y !== id) : [...l, id] };
        });
        toon(hoofd, ctx);
      } catch (err) {
        ctx.fout(err);
      }
    }),
  );
}
