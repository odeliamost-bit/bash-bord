#!/usr/bin/env bash
# Zet de laptop-website klaar in een map (standaard _site/). Gebruikt door .github/workflows/website.yml.
# Haalt een paar bestanden uit de app, zodat ze maar op één plek bestaan:
#   meisje.png, de Simulator (schakelbord.html) en het lettertype Nunito.
set -euo pipefail
cd "$(dirname "$0")/.."
uit="${1:-_site}"
rm -rf "$uit"
mkdir -p "$uit/fonts"
cp -r web/index.html web/stijl.css web/manifest.webmanifest web/sw.js web/config.js web/icoon-*.png web/js web/inhoud "$uit/"
cp app/src/main/res/drawable-nodpi/meisje.png "$uit/meisje.png"
cp app/src/main/assets/schakelbord.html "$uit/simulator.html"
cp app/src/main/res/font/nunito_bold.ttf app/src/main/res/font/nunito_extrabold.ttf app/src/main/res/font/nunito_black.ttf "$uit/fonts/"
cp licenties/Nunito-OFL.txt "$uit/fonts/"

# Adres van de eigen Supabase (uit GitHub-geheimen). Leeg = de website zegt "nog niet ingesteld".
if [ -n "${SUPABASE_URL:-}" ] && [ -n "${SUPABASE_ANON_KEY:-}" ]; then
  url="${SUPABASE_URL%/}"
  case "$url" in https://*) ;; *) echo "SUPABASE_URL moet met https:// beginnen" >&2; exit 1 ;; esac
  host="${url#https://}"; host="${host%%/*}"
  printf 'window.BASHBORD = { url: %s, sleutel: %s };\n' "$(printf '%s' "$url" | python3 -c 'import json,sys;print(json.dumps(sys.stdin.read()))')" \
    "$(printf '%s' "$SUPABASE_ANON_KEY" | python3 -c 'import json,sys;print(json.dumps(sys.stdin.read()))')" > "$uit/config.js"
  sed -i "s|__SUPABASE_HOST__|$host|" "$uit/index.html"
else
  sed -i "s| https://__SUPABASE_HOST__||" "$uit/index.html"
fi
echo "Website klaar in $uit/"
