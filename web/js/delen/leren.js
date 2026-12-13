// Leren: kaarten oefenen (5 bakjes, zoals de app), quiz, toetsen. Dezelfde inhoud als de app (inhoud/vast.json).
import { e, vandaag, venster, melding, voorlees, uuid, wanneerTekst, dagenTussen } from '../ui.js';
import { isKlaar, geoefend, quizKlaar, klopt, leesGetal, schud } from '../logica.js';

export const scherm = { id: 'leren', titel: 'Leren', icoon: 'Leren', toon };

const TABS = [['kaarten', '🃏', 'Kaarten'], ['quiz', '❓', 'Quiz'], ['toetsen', '📅', 'Toetsen']];
let vak = null;
let onderwerp = null;
let rondje = null; // { rij: [kaart-ids], omgedraaid, goed, totaal }
let quiz = null; // { vragen, nr, goed, gekozen }

async function toon(hoofd, ctx, [tab = 'kaarten']) {
  const d = await ctx.opslag.haal('leren');
  const { vast } = ctx;
  vak ??= d?.vak && vast.vakken.some((v) => v.id === d.vak) ? d.vak : vast.vakken[0].id;
  const onderwerpen = vast.onderwerpen.filter((o) => o.vak === vak);
  if (!onderwerpen.some((o) => o.id === onderwerp)) onderwerp = onderwerpen[0]?.id ?? null;

  const kop = `
  <div class="kop"><h1>📚 Leren</h1><div class="rechts"><a class="knop licht" href="#simulator">⚡ Simulator</a></div></div>
  <div class="rij"><div class="wissel">${TABS.map(([id, em, t]) => `<button class="${tab === id ? 'aan' : ''}" data-tab="${id}">${em} ${t}</button>`).join('')}</div></div>`;

  if (tab === 'toetsen') return toetsen(hoofd, ctx, d, kop);

  const keuze = `
  <div class="chips">${vast.vakken.map((v) => `<button class="chip${v.id === vak ? ' aan' : ''}" data-vak="${v.id}">${v.emoji} ${e(v.naam)}</button>`).join('')}</div>
  <div class="chips">${onderwerpen.map((o) => `<button class="chip${o.id === onderwerp ? ' aan' : ''}" data-ow="${o.id}">${e(o.naam)}</button>`).join('')}</div>`;

  if (tab === 'quiz') hoofd.innerHTML = kop + keuze + quizHtml(ctx, d);
  else hoofd.innerHTML = kop + keuze + kaartenHtml(ctx, d);

  hoofd.querySelectorAll('[data-tab]').forEach((b) => b.addEventListener('click', () => ((rondje = quiz = null), ctx.ga(`leren/${b.dataset.tab}`))));
  hoofd.querySelectorAll('[data-vak]').forEach((b) => b.addEventListener('click', () => ((vak = b.dataset.vak), (rondje = quiz = null), toon(hoofd, ctx, [tab]))));
  hoofd.querySelectorAll('[data-ow]').forEach((b) => b.addEventListener('click', () => ((onderwerp = b.dataset.ow), (rondje = quiz = null), toon(hoofd, ctx, [tab]))));
  const opnieuw = () => toon(hoofd, ctx, [tab]);
  if (tab === 'quiz') bindQuiz(hoofd, ctx, opnieuw);
  else bindKaarten(hoofd, ctx, d, opnieuw);
}

// ---------- Kaarten ----------

const alleKaarten = (ctx, d) => [...ctx.vast.kaarten, ...(d?.eigen ?? []).map((k) => ({ ...k, eigen: true }))].filter((k) => k.onderwerp === onderwerp);

function kaartenHtml(ctx, d) {
  const dag = vandaag();
  const ks = alleKaarten(ctx, d);
  const bakje = (id) => d?.standen?.[id]?.bakje ?? 1;
  const klaar = ks.filter((k) => isKlaar(d, k.id, dag));
  if (!rondje) {
    return `<div class="k">
      <div class="titel">🃏 ${ks.length} kaarten <span class="pil">${klaar.length} klaar om te oefenen</span></div>
      <div class="rij">${[1, 2, 3, 4, 5].map((b) => `<span class="chip">G${b}: ${ks.filter((k) => bakje(k.id) === b).length}</span>`).join('')}</div>
      <div class="rij"><button class="knop" data-start ${klaar.length ? '' : 'disabled'}>▶ Oefenen (${Math.min(klaar.length, 12)})</button>
        <button class="knop licht" data-alles>🔁 Alles oefenen</button><button class="knop licht" data-eigen>＋ Eigen kaart</button></div>
      ${klaar.length ? '' : '<p class="leeg">Alles geoefend voor vandaag 🌟</p>'}
    </div>`;
  }
  const k = ks.find((x) => x.id === rondje.rij[0]);
  if (!k) {
    return `<div class="k" style="align-items:center;text-align:center"><div class="titel">🎉 Klaar!</div><p>${rondje.goed} van ${rondje.totaal} wist je.</p><button class="knop" data-stop>👍 Fijn</button></div>`;
  }
  return `<div class="klein">Kaart ${rondje.totaal - rondje.rij.length + 1} van ${rondje.totaal} · groep G${bakje(k.id)}</div>
    <div class="flitskaart" data-draai>${e(k.vraag)}${rondje.omgedraaid ? `<div class="antw">${e(k.antwoord)}</div>` : '<span class="klein">klik om om te draaien</span>'}</div>
    <div class="rij" style="justify-content:center">${voorlees(rondje.omgedraaid ? `${k.vraag}. ${k.antwoord}` : k.vraag)}
      ${rondje.omgedraaid ? '<button class="knop licht" data-wist="0">🔁 Nog oefenen</button><button class="knop groen" data-wist="1">✅ Wist ik</button>' : '<button class="knop" data-draai>👀 Laat antwoord zien</button>'}
      <button class="knop licht klein" data-stop>Stoppen</button></div>`;
}

function bindKaarten(hoofd, ctx, d, opnieuw) {
  const dag = vandaag();
  const ks = alleKaarten(ctx, d);
  const begin = (alles) => {
    const bakje = (id) => d?.standen?.[id]?.bakje ?? 1;
    const rij = schud(ks.filter((k) => alles || isKlaar(d, k.id, dag))).sort((a, b) => bakje(a.id) - bakje(b.id)).slice(0, 12).map((k) => k.id);
    rondje = { rij, omgedraaid: false, goed: 0, totaal: rij.length };
    opnieuw();
  };
  hoofd.querySelector('[data-start]')?.addEventListener('click', () => begin(false));
  hoofd.querySelector('[data-alles]')?.addEventListener('click', () => begin(true));
  hoofd.querySelector('[data-eigen]')?.addEventListener('click', () => eigenKaart(ctx, opnieuw));
  hoofd.querySelector('[data-stop]')?.addEventListener('click', () => ((rondje = null), opnieuw()));
  hoofd.querySelectorAll('[data-draai]').forEach((b) => b.addEventListener('click', () => ((rondje.omgedraaid = !rondje.omgedraaid), opnieuw())));
  hoofd.querySelectorAll('[data-wist]').forEach((b) =>
    b.addEventListener('click', async () => {
      const id = rondje.rij[0];
      const wist = b.dataset.wist === '1';
      try {
        await ctx.opslag.wijzig('leren', (x) => geoefend(x, id, wist, vandaag(), ctx.vast.wachtdagen));
      } catch (err) {
        return ctx.fout(err);
      }
      rondje.rij.shift();
      if (wist) rondje.goed++;
      rondje.omgedraaid = false;
      opnieuw();
    }),
  );
}

function eigenKaart(ctx, klaar) {
  venster(
    `<div class="titel">＋ Eigen kaart</div>
     <label class="veld"><span>Vraag</span><textarea data-v></textarea></label>
     <label class="veld"><span>Antwoord</span><textarea data-a></textarea></label>
     <div class="rij eind"><button class="knop licht klein" data-sluit>Annuleren</button><button class="knop" data-bewaar>💾 Bewaren</button></div>`,
    (k, sluit) =>
      k.querySelector('[data-bewaar]').addEventListener('click', async () => {
        const vraag = k.querySelector('[data-v]').value.trim();
        const antwoord = k.querySelector('[data-a]').value.trim();
        if (!vraag || !antwoord) return melding('Vul vraag én antwoord in');
        try {
          await ctx.opslag.wijzig('leren', (x) => {
            const y = x ?? { versie: 1 };
            y.eigen = [...(y.eigen ?? []), { id: uuid(), onderwerp, vraag, antwoord, updatedAt: Date.now() }];
            return y;
          });
          sluit();
          melding('✅ Kaart gemaakt');
          klaar();
        } catch (err) {
          ctx.fout(err);
        }
      }),
  );
}

// ---------- Quiz ----------

function quizHtml(ctx, d) {
  const vragen = ctx.vast.vragen.filter((v) => v.onderwerp === onderwerp);
  if (!quiz) {
    const s = d?.quiz?.[onderwerp];
    return `<div class="k"><div class="titel">❓ Quiz <span class="pil">${vragen.length} vragen</span></div>
      ${s ? `<p>Vorige keer: ${s.laatst} van ${s.van} goed · beste: ${s.beste}</p>` : ''}
      ${vragen.length ? '<button class="knop" data-quiz>▶ Start de quiz</button>' : '<p class="leeg">Nog geen quizvragen bij dit onderwerp.</p>'}</div>`;
  }
  const v = quiz.vragen[quiz.nr];
  if (!v) {
    return `<div class="k" style="align-items:center;text-align:center"><div class="titel">🎉 Klaar!</div><p>${quiz.goed} van ${quiz.vragen.length} goed.</p><button class="knop" data-stopquiz>👍 Fijn</button></div>`;
  }
  const beantwoord = quiz.gekozen !== null;
  let antwoorden;
  if (v.opties) {
    antwoorden = quiz.volgorde[quiz.nr]
      .map((i) => {
        const cls = beantwoord ? (i === v.goed ? ' goed' : i === quiz.gekozen ? ' fout' : '') : '';
        return `<button class="optie${cls}" data-optie="${i}" ${beantwoord ? 'disabled' : ''}>${e(v.opties[i])}</button>`;
      })
      .join('');
  } else {
    antwoorden = `<form class="rij" data-reken><input type="text" inputmode="decimal" placeholder="antwoord" style="max-width:220px" ${beantwoord ? 'disabled' : ''}><b>${e(v.eenheid)}</b>${beantwoord ? '' : '<button class="knop klein">Kijk na</button>'}</form>`;
  }
  return `<div class="klein">Vraag ${quiz.nr + 1} van ${quiz.vragen.length}</div>
    <div class="k"><div class="titel" style="font-size:1.2em">${e(v.vraag)}</div>${antwoorden}
    ${beantwoord ? `<div class="sync${quiz.goedNu ? '' : ' fout'}">${quiz.goedNu ? '✅ Goed!' : '❌ Niet goed.'} ${e(v.uitleg)}</div><button class="knop" data-volgende>Volgende ▶</button>` : ''}
    <div class="rij">${voorlees(v.vraag + (v.opties ? '. ' + v.opties.join('. ') : ''))}<button class="knop licht klein" data-stopquiz>Stoppen</button></div></div>`;
}

function bindQuiz(hoofd, ctx, opnieuw) {
  hoofd.querySelector('[data-quiz]')?.addEventListener('click', () => {
    const vragen = schud(ctx.vast.vragen.filter((v) => v.onderwerp === onderwerp)).slice(0, 8);
    quiz = { vragen, nr: 0, goed: 0, gekozen: null, volgorde: vragen.map((v) => (v.opties ? schud(v.opties.map((_, i) => i)) : [])) };
    opnieuw();
  });
  hoofd.querySelector('[data-stopquiz]')?.addEventListener('click', () => {
    quiz = null;
    opnieuw();
  });
  const antwoord = async (goedNu, gekozen) => {
    quiz.gekozen = gekozen;
    quiz.goedNu = goedNu;
    if (goedNu) quiz.goed++;
    opnieuw();
  };
  hoofd.querySelectorAll('[data-optie]').forEach((b) => b.addEventListener('click', () => {
    const v = quiz.vragen[quiz.nr];
    const i = Number(b.dataset.optie);
    antwoord(i === v.goed, i);
  }));
  hoofd.querySelector('[data-reken]')?.addEventListener('submit', (ev) => {
    ev.preventDefault();
    const n = leesGetal(ev.target.querySelector('input').value);
    if (n === null) return melding('Typ een getal, bijv. 0,5');
    antwoord(klopt(quiz.vragen[quiz.nr].antwoord, n), n);
  });
  hoofd.querySelector('[data-volgende]')?.addEventListener('click', async () => {
    quiz.nr++;
    quiz.gekozen = null;
    if (!quiz.vragen[quiz.nr]) {
      try {
        await ctx.opslag.wijzig('leren', (x) => quizKlaar(x, onderwerp, quiz.goed, quiz.vragen.length, vandaag()));
      } catch (err) {
        ctx.fout(err);
      }
    }
    opnieuw();
  });
}

// ---------- Toetsen ----------

function toetsen(hoofd, ctx, d, kop) {
  const dag = vandaag();
  const lijst = [...(d?.toetsen ?? [])].sort((a, b) => (a.datum < b.datum ? -1 : 1));
  const komend = lijst.filter((t) => t.datum >= dag);
  const voorbij = lijst.filter((t) => t.datum < dag).reverse().slice(0, 10);
  const vakNaam = (id) => ctx.vast.vakken.find((v) => v.id === id);
  const regel = (t) => {
    const n = dagenTussen(dag, t.datum);
    const v = vakNaam(t.vak);
    return `<div class="regel"><span>${v?.emoji ?? '📝'}</span><div class="wat">${e(t.naam)}<small>${e([v?.naam, t.stof].filter(Boolean).join(' · '))}</small></div>
      <span class="datum${n >= 0 && n <= 3 ? ' rood' : ''}">${n === 0 ? 'vandaag!' : n > 0 ? `over ${n} dagen` : wanneerTekst(t.datum)}</span>
      <button class="rond" data-weg="${e(t.id)}" aria-label="Weggooien">🗑️</button></div>`;
  };
  hoofd.innerHTML = `${kop}
    <div class="k"><div class="titel">📅 Toetsen <span class="pil">${komend.length} gepland</span></div>
      ${komend.map(regel).join('') || '<p class="leeg">Geen toets gepland.</p>'}
      <button class="knop" data-nieuw style="align-self:flex-start">＋ Toets plannen</button></div>
    ${voorbij.length ? `<div class="k"><div class="titel">✔️ Geweest</div>${voorbij.map(regel).join('')}</div>` : ''}`;
  hoofd.querySelectorAll('[data-tab]').forEach((b) => b.addEventListener('click', () => ctx.ga(`leren/${b.dataset.tab}`)));
  const opnieuw = () => toon(hoofd, ctx, ['toetsen']);
  hoofd.querySelectorAll('[data-weg]').forEach((b) =>
    b.addEventListener('click', async () => {
      try {
        await ctx.opslag.wijzig('leren', (x) => ({ ...x, toetsen: (x?.toetsen ?? []).filter((t) => t.id !== b.dataset.weg) }));
        opnieuw();
      } catch (err) {
        ctx.fout(err);
      }
    }),
  );
  hoofd.querySelector('[data-nieuw]').addEventListener('click', () => {
    let gekozen = vak ?? ctx.vast.vakken[0].id;
    venster(
      `<div class="titel">📅 Toets plannen</div>
       <label class="veld"><span>Naam</span><input type="text" data-naam placeholder="Bijv. toets wet van Ohm"></label>
       <div class="veld"><span>Vak</span><div class="chips">${ctx.vast.vakken.map((v) => `<button type="button" class="chip" data-v="${v.id}">${v.emoji} ${e(v.naam)}</button>`).join('')}</div></div>
       <label class="veld"><span>Datum</span><input type="date" data-datum value="${dag}"></label>
       <label class="veld"><span>Stof (mag leeg)</span><input type="text" data-stof placeholder="Bijv. hoofdstuk 3"></label>
       <div class="rij eind"><button class="knop licht klein" data-sluit>Annuleren</button><button class="knop" data-bewaar>💾 Bewaren</button></div>`,
      (k, sluit) => {
        const kleur = () => k.querySelectorAll('[data-v]').forEach((b) => b.classList.toggle('aan', b.dataset.v === gekozen));
        kleur();
        k.querySelectorAll('[data-v]').forEach((b) => b.addEventListener('click', () => ((gekozen = b.dataset.v), kleur())));
        k.querySelector('[data-bewaar]').addEventListener('click', async () => {
          const naam = k.querySelector('[data-naam]').value.trim();
          const datum = k.querySelector('[data-datum]').value;
          if (!naam || !datum) return melding('Vul een naam en datum in');
          const t = { id: uuid(), vak: gekozen, naam, datum, stof: k.querySelector('[data-stof]').value.trim() };
          try {
            await ctx.opslag.wijzig('leren', (x) => ({ ...(x ?? { versie: 1 }), toetsen: [...(x?.toetsen ?? []), t] }));
            sluit();
            melding('✅ Toets gepland');
            opnieuw();
          } catch (err) {
            ctx.fout(err);
          }
        });
      },
    );
  });
}
