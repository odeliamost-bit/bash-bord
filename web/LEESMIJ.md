# Bash-bord op de laptop 💻

Een website met dezelfde gegevens als de app, maar alleen de onderdelen die al ☁️ synchroniseren.
Gebouwd in bouwnacht 3 (13 dec 2026), naar het goedgekeurde plaatje `laptop/voorstel-laptop.png` in de projectbestanden.

## Wat zit erin

| Op de laptop | Kan daar |
|---|---|
| Thuis | groet, zoeken in alles, Onthoud/Geld/Leren-kaarten |
| Onthoud | zien, zoeken, toevoegen (ook 🎤 in Chrome), aanpassen, afvinken, weggooien |
| Geld | totaal, potjes, ring per maand, iets gekocht / erbij, boeking weggooien |
| Wensen | tegels, hartjes, gekocht, nieuwe wens, aanpassen |
| Leren | kaarten (5 groepen), quiz, toetsen, eigen kaart |
| Simulator | het schakelbord uit de app (`app/src/main/assets/schakelbord.html`), groot |
| Recepten | zoeken en lezen (toevoegen nog op de telefoon) |
| Zeilweer | plek van de telefoon, weer na "ja" (Open-Meteo) |
| Advies | uitleg + ⭐ favorieten |
| Instellingen | grote tekst, menu-knoppen aan/uit (alleen op deze laptop), uitloggen |

**Nooit:** Werk/uren, Cyclus (gaan nooit online). **Eruit (op Odelia's wens):** Mail-hulp, Mensen.

## Hoe het werkt

- Gewone HTML/CSS/JavaScript, geen bouwstap. `maak-site.sh` zet alles in één map en haalt meisje, Simulator en lettertype uit de app. Een eigen meisje kiest Odelia bij Instellingen → 👧 Meisje op Thuis; dat staat alleen in localStorage van die laptop (`lokaal.js`), niet in de code.
- Inloggen met de link uit de mail (Supabase). Reserve: de link plakken.
- Geheime zin één keer per laptop. Sleutel = precies als de app (`js/versleutel.js` = `logica/Versleutel.kt`). De sleutel staat in IndexedDB als CryptoKey die niet uit te lezen is; de zin zelf nergens.
- Aanpassen: eerst het nieuwste ophalen, dan aanpassen, dan versleuteld terug (`js/opslag.js`). Velden die de website niet kent blijven staan.
- Nieuw van de telefoon: bij terugkomen in het venster, elke 2 minuten, en met 🔄. (Geen realtime-verbinding.)
- **Let op:** niet tegelijk op telefoon en laptop hetzelfde onderdeel aanpassen. Dan wint de laatste.
- Vaste kaarten, quizvragen, Advies-uitleg en categorieën: kopie in `inhoud/vast.json`. Het Kotlin-testje `WebInhoudTest` faalt als die kopie oud is; bijwerken met `MAAK_WEB=1` (zie het testje).

## Testen

```sh
node --test web/test/*.test.mjs        # versleutelen (ook met tekst van de app), rekenen, opslaan
web/maak-site.sh /tmp/site && cd /tmp/site && python3 -m http.server 8790
# open http://localhost:8790/?demo  (verzonnen gegevens, niks online)
```

`VersleutelWebTest.kt` (app-testjes) controleert dat de app tekst van de website opent.

## Online

GitHub Pages via `.github/workflows/website.yml`. Eenmalig nodig:
1. GitHub → Settings → Pages → Source: **GitHub Actions**.
2. Supabase → Authentication → URL Configuration → Redirect URLs: het adres van de website erbij.
