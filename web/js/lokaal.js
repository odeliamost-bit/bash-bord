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
};

/** Thuis en Instellingen kun je niet verbergen (net als in de app). */
export const ALTIJD = ['thuis', 'instellingen'];
