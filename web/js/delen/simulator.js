// Simulator: het schakelbord uit de app (app/src/main/assets/schakelbord.html), nu op het grote scherm.
// Het bestand wordt bij het online zetten gekopieerd naar simulator.html. Het praat niet met internet.
export const scherm = { id: 'simulator', titel: 'Simulator', icoon: 'Simulator', toon };

async function toon(hoofd) {
  hoofd.innerHTML = `
  <div class="kop"><h1>⚡ Simulator</h1><div class="rechts"><a class="knop licht klein" href="simulator.html" target="_blank" rel="noopener">⛶ Hele scherm</a></div></div>
  <iframe class="sim" src="simulator.html" title="Schakelbord-simulator"></iframe>
  <p class="klein">Wat je tekent blijft op deze laptop (niet op je telefoon).</p>`;
}
