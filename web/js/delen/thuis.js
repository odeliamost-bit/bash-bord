// Thuis: groet, zoeken in alles, en per onderdeel een kaart (Onthoud, Geld, Leren).
import { icoon } from '../iconen.js';
import { lokaal, meisjeImg } from '../lokaal.js';
import { e, vandaag, groet, DAGEN, MAANDEN, wanneerTekst, euro, ring, dagenTussen } from '../ui.js';
import { onthoudLijst, indeling, titel, totaal, perCategorie, isKlaar, zoekOnthoud } from '../logica.js';

export const scherm = { id: 'thuis', titel: 'Thuis', icoon: 'Thuis', toon };

async function toon(hoofd, ctx) {
  const { opslag, vast } = ctx;
  const [o, g, l] = await Promise.all([opslag.haal('onthoud'), opslag.haal('geld'), opslag.haal('leren')]);
  const nu = new Date();
  const dag = vandaag();

  // Onthoud: wat te laat is, vandaag en deze week. Niks? Dan de nieuwste.
  const delen = indeling(onthoudLijst(o), dag);
  let week = [...delen.telaat, ...delen.vandaag, ...delen.week];
  const pil = week.length ? 'deze week' : 'nieuwste';
  if (!week.length) week = delen.zonder;
  week = week.slice(0, 6);

  // Geld: totaal + ring van deze maand.
  const kleur = Object.fromEntries(vast.geld.uitgaven.map((c) => [c.id, c]));
  const maand = perCategorie(g?.boekingen ?? [], dag, 'Uit');
  const top = maand.rijen.slice(0, 4);

  // Leren: eerstvolgende toets, kaarten die klaarstaan.
  const toets = (l?.toetsen ?? []).filter((t) => t.datum >= dag).sort((a, b) => (a.datum < b.datum ? -1 : 1))[0];
  const eigen = l?.eigen ?? [];
  const klaar = [...vast.kaarten, ...eigen].filter((k) => isKlaar(l, k.id, dag)).length;

  hoofd.innerHTML = `
  <div class="boven">
    <div class="welkom${lokaal.meisje() ? ' eigen' : ''}">${meisjeImg()}<div class="t">${DAGEN[nu.getDay()]} ${nu.getDate()} ${MAANDEN[nu.getMonth()]}<b>${groet(nu)}, Odelia!</b></div></div>
    <div class="zijvak">
      <form class="zoekbalk" data-zoek><input type="search" placeholder="Zoek in alles…" aria-label="Zoek in alles"></form>
      <div class="sync${ctx.syncFout() ? ' fout' : ''}"><span data-synctekst>${e(ctx.syncTekst())}</span><button class="rond" data-ververs title="Nu ophalen" aria-label="Nu ophalen">🔄</button></div>
    </div>
  </div>
  <div data-uitkomst hidden></div>
  <div class="raster drie">
    <div class="k">
      <div class="titel">${icoon('Onthoud', 28)} Onthoud <span class="pil">${pil}</span></div>
      ${week.length ? week.map((x) => `
        <div class="regel"><span>${x.wanneer && x.wanneer < dag ? '⏰' : '📌'}</span>
          <div class="wat">${e(titel(x))}<small>${e([x.groep, x.wie].filter(Boolean).join(' · '))}</small></div>
          ${x.wanneer ? `<span class="datum${x.wanneer <= dag ? ' rood' : ''}">${e(wanneerTekst(x.wanneer))}</span>` : ''}
        </div>`).join('') : '<p class="leeg">Niks voor deze week 🌿</p>'}
      <a class="knop" href="#onthoud/nieuw" style="margin-top:auto">＋ Iets onthouden</a>
    </div>
    <div class="k">
      <div class="titel">${icoon('Geld', 28)} Geld <span class="pil">${MAANDEN[nu.getMonth()]}</span></div>
      ${g ? `
      <div class="ringvak">${ring(top.map((r) => ({ deel: r.cent / (maand.totaal || 1), kleur: kleur[r.categorie]?.kleur ?? '#D9CFC6' })), 110, 9)}
        <div><span class="klein">Totaal</span><div class="bedrag${totaal(g) < 0 ? ' min' : ''}">${euro(totaal(g))}</div><span class="klein">uitgegeven: ${euro(maand.totaal)}</span></div></div>
      ${top.map((r) => `<div class="cat"><span>${kleur[r.categorie]?.emoji ?? '•'}</span><span>${e(kleur[r.categorie]?.label ?? r.categorie)}</span><span class="klein">${r.procent}%</span></div>`).join('')}
      ` : '<p class="leeg">Nog geen geld online. Open Geld op je telefoon.</p>'}
      <a class="knop" href="#geld/gekocht" style="margin-top:auto">＋ Iets gekocht</a>
    </div>
    <div class="k">
      <div class="titel">${icoon('Leren', 28)} Leren</div>
      ${toets ? `<div class="regel"><span>📝</span><div class="wat">${e(toets.naam)}<small>${e(toets.stof || '')}</small></div><span class="datum">${verschil(dag, toets.datum)}</span></div>` : '<p class="leeg">Geen toets gepland.</p>'}
      <div class="tegels" style="grid-template-columns:1fr 1fr">
        <a class="tg" href="#leren/kaarten" style="background:#FDF1D2;text-decoration:none;color:inherit"><span class="e">🃏</span>Kaarten<small>${klaar} te oefenen</small></a>
        <a class="tg" href="#simulator" style="background:#DCEFF0;text-decoration:none;color:inherit">${icoon('Simulator', 34)}Simulator<small>groot scherm!</small></a>
        <a class="tg" href="#leren/quiz" style="background:#F6E0EC;text-decoration:none;color:inherit"><span class="e">❓</span>Quiz</a>
        <a class="tg" href="#leren/toetsen" style="background:#E4ECF9;text-decoration:none;color:inherit"><span class="e">📅</span>Toetsen</a>
      </div>
    </div>
  </div>`;

  hoofd.querySelector('[data-ververs]').addEventListener('click', () => ctx.ververs());
  const uitkomst = hoofd.querySelector('[data-uitkomst]');
  const veld = hoofd.querySelector('[data-zoek] input');
  const zoek = async () => {
    const t = veld.value.trim();
    if (!t) return (uitkomst.hidden = true);
    uitkomst.hidden = false;
    uitkomst.innerHTML = await zoekAlles(ctx, t);
  };
  hoofd.querySelector('[data-zoek]').addEventListener('submit', (ev) => {
    ev.preventDefault();
    zoek();
  });
  veld.addEventListener('input', zoek);
}

function verschil(dag, datum) {
  const n = dagenTussen(dag, datum);
  return n === 0 ? 'vandaag!' : n === 1 ? 'morgen' : `over ${n} dagen`;
}

/** Zoeken in Onthoud, Wensen, Recepten en eigen kaarten. */
async function zoekAlles(ctx, t) {
  const { opslag } = ctx;
  const w = t.toLowerCase().split(/\s+/).filter(Boolean);
  const past = (...velden) => {
    const s = velden.filter(Boolean).join(' ').toLowerCase();
    return w.every((x) => s.includes(x));
  };
  const [o, ws, r, l] = await Promise.all(['onthoud', 'wensen', 'recepten', 'leren'].map((n) => opslag.haal(n).catch(() => null)));
  const uit = [
    ...zoekOnthoud(onthoudLijst(o), t).map((x) => ({ e: x.klaar ? '✅' : '📌', t: titel(x), s: [x.groep, x.wanneer && wanneerTekst(x.wanneer)].filter(Boolean).join(' · '), h: '#onthoud' })),
    ...(ws?.wensen ?? []).filter((x) => past(x.naam, x.beschrijving, x.winkel)).map((x) => ({ e: x.emoji || '✨', t: x.naam, s: 'Wens', h: '#wensen' })),
    ...(r?.recepten ?? []).filter((x) => past(x.naam, ...(x.ingredienten ?? []))).map((x) => ({ e: x.emoji || '🍽️', t: x.naam, s: 'Recept', h: `#recepten/${x.id}` })),
    ...(l?.eigen ?? []).filter((x) => past(x.vraag, x.antwoord)).map((x) => ({ e: '🃏', t: x.vraag, s: 'Eigen kaart', h: '#leren/kaarten' })),
  ].slice(0, 30);
  return `<div class="k"><div class="titel">🔍 Gevonden <span class="pil">${uit.length}</span></div>
    ${uit.length ? uit.map((x) => `<a class="regel" href="${x.h}" style="color:inherit;text-decoration:none"><span>${e(x.e)}</span><div class="wat">${e(x.t)}<small>${e(x.s)}</small></div></a>`).join('') : '<p class="leeg">Niks gevonden.</p>'}</div>`;
}
