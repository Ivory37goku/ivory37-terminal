set -eu
node_modules/.bin/esbuild editor.mjs --bundle --minify --target=chrome90 --outfile=assets/editor.js
for f in jetbrains-mono fira-code; do
 cp "node_modules/@fontsource/$f/files/$f-latin-400-normal.woff2" "assets/$f.woff2"
done
cat node_modules/@fontsource/*/LICENSE node_modules/@codemirror/*/LICENSE node_modules/{codemirror,crelt,style-mod,w3c-keyname,lezer*}/LICENSE node_modules/@lezer/*/LICENSE >assets/editor-licenses.txt 2>/dev/null || true
