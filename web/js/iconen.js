// Menu-icoontjes in 3D-klei (zelfde als de ontwerp-plaatjes in de projectmap). Eigen tekeningen, geen logo's.
export const ICONEN = {
 "Thuis": {
  "kleur": "#9C82DA",
  "vul": [
   "M12 2.8 2.5 11h2.8v9.5h5.2v-6h3v6h5.2V11h2.8z"
  ],
  "wit": []
 },
 "Onthoud": {
  "kleur": "#E0778C",
  "vul": [
   "M5.5 2.5h13v19L12 17l-6.5 4.5z"
  ],
  "wit": []
 },
 "Geld": {
  "kleur": "#6FAE62",
  "vul": [
   "M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19z"
  ],
  "wit": [
   "M15.2 8.6A4.3 4.3 0 1 0 15.2 15.4",
   "M7.4 11h5.6",
   "M7.4 13.2h5"
  ]
 },
 "Wensen": {
  "kleur": "#E8766A",
  "vul": [
   "M20.8 5.4a5.6 5.6 0 0 0-8 0L12 6.3l-.8-.9a5.6 5.6 0 0 0-8 8L12 22l8.8-8.6a5.6 5.6 0 0 0 0-8z"
  ],
  "wit": []
 },
 "Leren": {
  "kleur": "#DDA93E",
  "vul": [
   "M5 4.6A2 2 0 0 1 7 2.6h12.5v15H7a2 2 0 0 0-2 2z",
   "M5 19.6a2 2 0 0 1 2-2h12.5v3.8H7a2 2 0 0 1-2-1.8z"
  ],
  "wit": [
   "M7.5 19.4h11"
  ]
 },
 "Simulator": {
  "kleur": "#4FA3A8",
  "vul": [
   "M13.5 1.5 4.5 13.5h6.5L9.8 22.5l9.2-12.2h-6.6z"
  ],
  "wit": []
 },
 "Recepten": {
  "kleur": "#E58A5C",
  "vul": [
   "M5 2.5h1.6v6h1.2v-6h1.6v6h1.2v-6h1.6V9a3.4 3.4 0 0 1-2.6 3.3v9.2H7.6v-9.2A3.4 3.4 0 0 1 5 9z",
   "M17.5 2.5c-2.4 0-3.6 3-3.6 7 0 2.4.8 3.8 2.2 4.2v7.8h2.8v-19z"
  ],
  "wit": []
 },
 "Zeilweer": {
  "kleur": "#4F86D0",
  "vul": [
   "M12.6 2.5l7 12.3h-7z",
   "M11 5l-6.5 9.8H11z",
   "M2.5 16.6h19l-2.8 4.4H5.3z"
  ],
  "wit": []
 },
 "Advies": {
  "kleur": "#E58A5C",
  "vul": [
   "M15 3.2a5 5 0 0 0-4.4 6.9L3.5 17.2a2.3 2.3 0 0 0 3.3 3.3l7.1-7.1A5 5 0 0 0 20.8 9l-3.2 3.1-3-.7-.7-3 3.1-3.2A5 5 0 0 0 15 3.2z"
  ],
  "wit": []
 },
 "Instellingen": {
  "kleur": "#7D8FA3",
  "vul": [
   "M10.3 2.5h3.4l.5 2.6 1.8.8 2.2-1.5 2.4 2.4-1.5 2.2.8 1.8 2.6.5v3.4l-2.6.5-.8 1.8 1.5 2.2-2.4 2.4-2.2-1.5-1.8.8-.5 2.6h-3.4l-.5-2.6-1.8-.8-2.2 1.5-2.4-2.4 1.5-2.2-.8-1.8-2.6-.5v-3.4l2.6-.5.8-1.8-1.5-2.2 2.4-2.4 2.2 1.5 1.8-.8z"
  ],
  "wit": [
   "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"
  ]
 }
};

export const KLEI = `<svg width="0" height="0" style="position:absolute"><defs><filter id="klei" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur in="SourceAlpha" stdDeviation="1.1" result="b"/><feSpecularLighting in="b" surfaceScale="2.6" specularConstant=".75" specularExponent="16" lighting-color="#fff" result="s"><fePointLight x="-30" y="-50" z="70"/></feSpecularLighting><feComposite in="s" in2="SourceAlpha" operator="in" result="s2"/><feOffset in="SourceAlpha" dx="0" dy="-1.4" result="o"/><feComposite in="SourceAlpha" in2="o" operator="out" result="rand"/><feFlood flood-color="#000" flood-opacity=".18"/><feComposite in2="rand" operator="in" result="donker"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="donker"/></feMerge><feComposite in2="s2" operator="arithmetic" k1="0" k2="1" k3=".85" k4="0"/></filter></defs></svg>`;

export function icoon(naam, maat = 30) {
  const i = ICONEN[naam];
  if (!i) return '';
  const k = i.kleur;
  const vul = i.vul.map((d) => `<path d="${d}" fill="${k}" stroke="${k}" stroke-width="1.2" stroke-linejoin="round"/>`).join('');
  const wit = i.wit.map((d) => `<path d="${d}" fill="${naam === 'Instellingen' ? '#fff' : 'none'}" stroke="#fff" stroke-opacity=".92" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`).join('');
  return `<svg class="ic" viewBox="0 0 24 24" width="${maat}" height="${maat}" aria-hidden="true" style="overflow:visible;filter:drop-shadow(0 3px 2px ${k}66)"><g filter="url(#klei)">${vul}</g>${wit}</svg>`;
}
