// Geld: totaal, potjes, ring per maand, en iets gekocht / erbij intikken.
// Groter werk (verdelen, vaste betalingen, totaal aanpassen) blijft op de telefoon.
import { e, vandaag, euro, leesBedrag, ring, venster, zeker, melding, MAANDEN, leesDag, wanneerTekst } from '../ui.js';
import { saldo, totaal, perCategorie, schuifMaand, laatstePotje, nieuweBoeking } from '../logica.js';

export const scherm = { id: 'geld', titel: 'Geld', icoon: 'Geld', toon };

let maand = vandaag();
let soort = 'Uit';

async function toon(hoofd, ctx, [stap]) {
  const d = await ctx.opslag.haal('geld');
  if (!d) {
    hoofd.innerHTML = `<div class="kop"><h1>💶 Geld</h1></div><div class="k"><p class="leeg">Er staat nog geen Geld online. Open Geld op je telefoon (met sync aan), dan komt het hier.</p></div>`;
    return;
  }
  const cats = categorieen(ctx.vast);
  const boekingen = d.boekingen ?? [];
  const pc = perCategorie(boekingen, maand, soort);
  const m = leesDag(maand);
  const recent = [...boekingen].sort((a, b) => (a.datum < b.datum ? 1 : a.datum > b.datum ? -1 : 0)).slice(0, 12);
  const potje = Object.fromEntries((d.potjes ?? []).map((p) => [p.id, p]));
  const t = totaal(d);

  hoofd.innerHTML = `
  <div class="kop"><h1>💶 Geld</h1>
    <div class="rechts"><button class="knop licht" data-erbij>＋ Erbij</button><button class="knop" data-gekocht>＋ Iets gekocht</button></div></div>
  <div class="raster" style="grid-template-columns:minmax(320px,1fr) minmax(320px,1fr)">
    <div style="display:flex;flex-direction:column;gap:20px">
      <div class="k totaal"><div class="rij"><span class="titel" style="margin:0">💚 Totaal</span><span class="bedrag${t < 0 ? ' min' : ''}" style="margin-left:auto">${euro(t)}</span></div></div>
      <div class="k">
        <div class="rij"><div class="wissel"><button class="${soort === 'Uit' ? 'aan' : ''}" data-soort="Uit">💸 Uitgaven</button><button class="${soort === 'In' ? 'aan' : ''}" data-soort="In">💰 Inkomsten</button></div>
          <div class="rij" style="margin-left:auto"><button class="rond" data-maand="-1" aria-label="Vorige maand">◀</button><b>${MAANDEN[m.getMonth()]} ${m.getFullYear()}</b><button class="rond" data-maand="1" aria-label="Volgende maand">▶</button></div></div>
        <div class="ringvak" style="justify-content:center;padding:8px 0">${ring(pc.rijen.map((r) => ({ deel: r.cent / (pc.totaal || 1), kleur: cats[r.categorie]?.kleur ?? '#D9CFC6' })), 170, 12)}
          <div><span class="klein">${soort === 'Uit' ? 'Uitgegeven' : 'Erbij'}</span><div class="bedrag">${euro(pc.totaal)}</div></div></div>
        ${pc.rijen.map((r) => `<div class="cat"><span>${cats[r.categorie]?.emoji ?? '•'}</span><span>${e(cats[r.categorie]?.label ?? r.categorie)} <span class="klein">${euro(r.cent)}</span></span><span>${r.procent}%</span>
          <span class="balkje"><i style="width:${r.procent}%;background:${cats[r.categorie]?.kleur ?? '#D9CFC6'}"></i></span></div>`).join('') || '<p class="leeg">Niks deze maand.</p>'}
      </div>
    </div>
    <div style="display:flex;flex-direction:column;gap:20px">
      <div class="k"><div class="titel">🫙 Potjes</div>
        ${(d.potjes ?? []).map((p) => {
          const s = saldo(p, boekingen);
          return `<div class="potje"><span class="e">${e(p.emoji)}</span><span class="n">${e(p.naam)}${p.rekening ? `<br><span class="klein">${e(p.rekening)}</span>` : ''}</span><span class="b${s < 0 ? ' min' : ''}" style="${s < 0 ? 'color:#A8402C' : ''}">${euro(s)}</span></div>`;
        }).join('')}
      </div>
      <div class="k"><div class="titel">📜 Laatst</div>
        ${recent.map((b) => {
          const c = cats[b.categorie];
          const teken = b.soort === 'In' ? '+' : b.soort === 'Uit' ? '−' : '↔';
          const sub = [wanneerTekst(b.datum), potje[b.potje]?.naam, b.soort === 'Over' ? `→ ${potje[b.naar]?.naam ?? ''}` : '', b.notitie].filter(Boolean).join(' · ');
          return `<div class="regel"><span>${c?.emoji ?? '•'}</span><div class="wat">${e(c?.label ?? b.categorie)}<small>${e(sub)}</small></div>
            <b style="white-space:nowrap;color:${b.soort === 'In' ? 'var(--groen)' : 'inherit'}">${teken} ${euro(b.cent)}</b>
            <button class="rond" data-weg="${e(b.id)}" aria-label="Weggooien" title="Weggooien">🗑️</button></div>`;
        }).join('') || '<p class="leeg">Nog niks geboekt.</p>'}
      </div>
    </div>
  </div>
  <p class="klein">Verdelen, overboeken, vaste betalingen en het totaal aanpassen doe je op je telefoon.</p>`;

  hoofd.querySelectorAll('[data-soort]').forEach((b) => b.addEventListener('click', () => ((soort = b.dataset.soort), toon(hoofd, ctx, []))));
  hoofd.querySelectorAll('[data-maand]').forEach((b) => b.addEventListener('click', () => ((maand = schuifMaand(maand, Number(b.dataset.maand))), toon(hoofd, ctx, []))));
  hoofd.querySelector('[data-gekocht]').addEventListener('click', () => boek(ctx, d, 'Uit'));
  hoofd.querySelector('[data-erbij]').addEventListener('click', () => boek(ctx, d, 'In'));
  hoofd.querySelectorAll('[data-weg]').forEach((b) =>
    b.addEventListener('click', () =>
      zeker('Deze boeking weggooien?', async () => {
        try {
          await ctx.opslag.wijzig('geld', (x) => ({ ...x, boekingen: (x.boekingen ?? []).filter((y) => y.id !== b.dataset.weg) }));
          melding('🗑️ Weggegooid');
          toon(hoofd, ctx, []);
        } catch (err) {
          ctx.fout(err);
        }
      }),
    ),
  );
  if (stap === 'gekocht') {
    history.replaceState(null, '', '#geld');
    boek(ctx, d, 'Uit');
  }
}

function categorieen(vast) {
  return Object.fromEntries([...vast.geld.uitgaven, ...vast.geld.inkomen, ...vast.geld.sparen, { id: 'verdeel', label: 'Verdeeld', emoji: '🔀', kleur: '#C7A8E3' }].map((c) => [c.id, c]));
}

/** Venster: iets gekocht (Uit) of geld erbij (In). */
function boek(ctx, d, soortBoeking) {
  const lijst = soortBoeking === 'Uit' ? ctx.vast.geld.uitgaven : ctx.vast.geld.inkomen;
  let categorie = lijst[0].id;
  let potjeId = laatstePotje(d, soortBoeking);
  venster(
    `<div class="titel">${soortBoeking === 'Uit' ? '🛍️ Iets gekocht' : '💰 Geld erbij'}</div>
     <label class="veld"><span>Hoeveel?</span><input type="text" inputmode="decimal" data-bedrag placeholder="€ 0,00" style="font-size:1.6em"></label>
     <div class="veld"><span>Wat was het?</span><div class="chips">${lijst.map((c) => `<button type="button" class="chip" data-c="${c.id}">${c.emoji} ${e(c.label)}</button>`).join('')}</div></div>
     <label class="veld"><span>Uit welk potje?</span><select data-potje>${(d.potjes ?? []).map((p) => `<option value="${e(p.id)}"${p.id === potjeId ? ' selected' : ''}>${e(p.emoji)} ${e(p.naam)}</option>`).join('')}</select></label>
     <div class="rij"><label class="veld" style="flex:1"><span>Wanneer?</span><input type="date" data-datum value="${vandaag()}"></label>
       <label class="veld" style="flex:2"><span>Notitie (mag leeg)</span><input type="text" data-notitie placeholder="Bijv. bij de Albert Heijn"></label></div>
     <div class="rij eind"><button class="knop licht klein" data-sluit>Annuleren</button><button class="knop" data-bewaar>💾 Bewaren</button></div>`,
    (k, sluit) => {
      if (soortBoeking === 'In') k.querySelector('[data-potje]').previousElementSibling.textContent = 'In welk potje?';
      const kleur = () => k.querySelectorAll('[data-c]').forEach((b) => b.classList.toggle('aan', b.dataset.c === categorie));
      kleur();
      k.querySelectorAll('[data-c]').forEach((b) => b.addEventListener('click', () => ((categorie = b.dataset.c), kleur())));
      k.querySelector('[data-bewaar]').addEventListener('click', async () => {
        const cent = leesBedrag(k.querySelector('[data-bedrag]').value);
        if (!cent) return melding('Typ een bedrag, bijv. 4,50');
        potjeId = k.querySelector('[data-potje]').value;
        const b = nieuweBoeking({ soort: soortBoeking, cent, potje: potjeId, categorie, datum: k.querySelector('[data-datum]').value || vandaag(), notitie: k.querySelector('[data-notitie]').value });
        try {
          await ctx.opslag.wijzig('geld', (x) => {
            if (!x) throw new Error('Geld staat nog niet online');
            return { ...x, boekingen: [...(x.boekingen ?? []), b] };
          });
          sluit();
          melding(`✅ ${euro(cent)} bewaard`);
          ctx.opnieuw();
        } catch (err) {
          ctx.fout(err);
        }
      });
    },
  );
}
