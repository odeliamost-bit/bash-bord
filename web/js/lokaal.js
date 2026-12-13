// Instellingen die alleen op deze laptop gelden (localStorage). Gaan niet online.
export const lokaal = {
  verborgen: () => {
    try {
      return JSON.parse(localStorage.getItem('bashbord-verborgen') || '[]');
    } catch {
      return [];
    }
  },
  zetVerborgen: (l) => localStorage.setItem('bashbord-verborgen', JSON.stringify(l)),
  groot: () => localStorage.getItem('bashbord-groot') === '1',
  zetGroot: (j) => localStorage.setItem('bashbord-groot', j ? '1' : '0'),
  /** Eigen meisje (plaatje als data-URL), of null: dan het oude meisje. Alleen op deze laptop. */
  meisje: () => {
    const m = localStorage.getItem('bashbord-meisje');
    return m && /^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/.test(m) ? m : null;
  },
  zetMeisje: (url) => (url ? localStorage.setItem('bashbord-meisje', url) : localStorage.removeItem('bashbord-meisje')),
};

/** Het meisje: het eigen plaatje als ze er een koos (class "eigen"), anders het oude. */
export function meisjeImg() {
  const eigen = lokaal.meisje();
  return eigen ? `<img class="eigen" src="${eigen}" alt="">` : '<img src="meisje.png" alt="">';
}

/**
 * Gekozen plaatje kleiner maken (max 700 px hoog) en als PNG-data-URL teruggeven.
 * Via een data-URL, want de website mag geen blob:-plaatjes laden (CSP).
 */
export function maakMeisje(bestand) {
  return new Promise((klaar, mis) => {
    const lezer = new FileReader();
    lezer.onerror = () => mis(new Error('lezen lukte niet'));
    lezer.onload = () => {
      const img = new Image();
      img.onerror = () => mis(new Error('geen plaatje'));
      img.onload = () => {
        const schaal = Math.min(1, 700 / img.naturalHeight);
        const c = document.createElement('canvas');
        c.width = Math.max(1, Math.round(img.naturalWidth * schaal));
        c.height = Math.max(1, Math.round(img.naturalHeight * schaal));
        c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
        klaar(c.toDataURL('image/png'));
      };
      img.src = lezer.result;
    };
    lezer.readAsDataURL(bestand);
  });
}

/** Thuis en Instellingen kun je niet verbergen (net als in de app). */
export const ALTIJD = ['thuis', 'instellingen'];
