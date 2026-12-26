#!/usr/bin/env bash
# Copies the browser libraries into src/main/resources/static/vendor so the app
# serves them itself and never loads anything from a CDN.
# Needs npm. Run it again after changing a version below.
set -euo pipefail

HTMX_VERSION=2.0.11
CYTOSCAPE_VERSION=3.35.1
KATEX_VERSION=0.19.2

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/src/main/resources/static/vendor"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

cd "$WORK"
for pkg in "htmx.org@$HTMX_VERSION" "cytoscape@$CYTOSCAPE_VERSION" "katex@$KATEX_VERSION"; do
  name="${pkg%@*}"
  mkdir -p "$name"
  npm pack --silent "$pkg" >/dev/null
  tar -xzf ./*.tgz -C "$name" --strip-components=1
  rm ./*.tgz
done

rm -rf "$DEST/htmx" "$DEST/cytoscape" "$DEST/katex"
mkdir -p "$DEST/htmx" "$DEST/cytoscape" "$DEST/katex"

cp htmx.org/dist/htmx.min.js htmx.org/LICENSE "$DEST/htmx/"
cp cytoscape/dist/cytoscape.min.js "$DEST/cytoscape/"
cp cytoscape/LICENSE "$DEST/cytoscape/LICENSE"
cp katex/dist/katex.min.js katex/dist/katex.min.css katex/LICENSE "$DEST/katex/"
mkdir -p "$DEST/katex/fonts"
cp katex/dist/fonts/*.woff2 "$DEST/katex/fonts/"

cat > "$DEST/VERSIONS.txt" <<VERSIONS
htmx.org  $HTMX_VERSION   (BSD Zero Clause)
cytoscape $CYTOSCAPE_VERSION  (MIT)
katex     $KATEX_VERSION  (MIT)
VERSIONS

echo "Vendored into $DEST"
