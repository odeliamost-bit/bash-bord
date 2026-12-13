// Recepten: zoeken, per soort, en een recept groot met ingrediënten en stappen.
import { e, voorlees } from '../ui.js';

export const scherm = { id: 'recepten', titel: 'Recepten', icoon: 'Recepten', toon };

let soort = null;
let zoek = '';

async function toon(hoofd, ctx, [id]) {
  const d = await ctx.opslag.haal('recepten');
  const alles = d?.recepten ?? [];
  const soorten = ctx.vast.receptSoorten;
  const r = id && alles.find((x) => x.id === id);
  if (r) return recept(hoofd, r);

  const w = zoek.toLowerCase().split(/[\s,]+/).filter(Boolean);
  const lijst = alles.filter((x) => (!soort || x.soort === soort) && w.every((z) => [x.naam, x.tijd, ...(x.ingredienten ?? [])].join(' ').toLowerCase().includes(z)));
  hoofd.innerHTML = `
  <div class="kop"><h1>🍽️ Recepten</h1></div>
  <form class="zoekbalk" data-zoek><input type="search" placeholder="Zoek: pasta, ei, snel…" value="${e(zoek)}" aria-label="Zoeken"></form>
  <div class="chips"><button class="chip${!soort ? ' aan' : ''}" data-s="">Alles</button>${soorten.map((s) => `<button class="chip${soort === s.id ? ' aan' : ''}" data-s="${s.id}">${s.emoji} ${e(s.label)}</button>`).join('')}</div>
  <div class="tegels" style="grid-template-columns:repeat(auto-fill,minmax(210px,1fr))">
    ${lijst.map((x) => `<a class="tg" href="#recepten/${e(x.id)}" style="text-decoration:none;color:inherit"><span class="e">${e(x.emoji || '🍽️')}</span>${e(x.naam)}<small>${e([x.tijd, x.personen].filter(Boolean).join(' · '))}</small></a>`).join('') || '<p class="leeg">Geen recepten gevonden.</p>'}
  </div>
  <p class="klein">Nieuwe recepten toevoegen doe je (voor nu) op je telefoon.</p>`;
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
  hoofd.querySelectorAll('[data-s]').forEach((b) => b.addEventListener('click', () => ((soort = b.dataset.s || null), toon(hoofd, ctx, []))));
}

function recept(hoofd, r) {
  const alles = `${r.naam}. Je hebt nodig: ${(r.ingredienten ?? []).join(', ')}. ${(r.stappen ?? []).map((s, i) => `Stap ${i + 1}. ${s.tekst}`).join(' ')}`;
  hoofd.innerHTML = `
  <div class="kop"><a class="rond" href="#recepten" aria-label="Terug">←</a><h1>${e(r.emoji || '🍽️')} ${e(r.naam)}</h1><div class="rechts">${voorlees(alles)}</div></div>
  <div class="raster" style="grid-template-columns:minmax(260px,1fr) minmax(320px,2fr)">
    <div class="k"><div class="titel">🧺 Nodig</div>
      <p class="klein">${e([r.tijd && `⏱️ ${r.tijd}`, r.personen && `👥 ${r.personen}`].filter(Boolean).join(' · '))}</p>
      ${(r.ingredienten ?? []).map((i) => `<div class="regel"><span>•</span><div class="wat">${e(i)}</div></div>`).join('') || '<p class="leeg">Geen lijstje.</p>'}
      ${r.link?.startsWith('https://') ? `<a class="knop licht klein" href="${e(r.link)}" target="_blank" rel="noopener noreferrer">🔗 Recept op internet</a>` : ''}
    </div>
    <div class="k"><div class="titel">👩‍🍳 Stappen</div>
      ${(r.stappen ?? []).map((s, i) => `<div class="regel"><span style="font-size:1.6em">${e(s.emoji || '•')}</span><div class="wat"><small>Stap ${i + 1}</small>${e(s.tekst)}</div>${voorlees(s.tekst)}</div>`).join('') || '<p class="leeg">Geen stappen.</p>'}
    </div>
  </div>`;
}
