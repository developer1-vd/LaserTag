#!/bin/sh
# Builds the Flatpak into a GPG-signed repository and lays it out for a static web server
# (the GitHub Pages site), with .flatpakref/.flatpakrepo files people install from.
#
# Usage: packaging/flatpak/publish-repo.sh SITE_DIR BASE_URL GPG_KEY_ID [GPG_HOMEDIR]
#   SITE_DIR     folder that is published, e.g. web/target/site (files go in SITE_DIR/flatpak)
#   BASE_URL     where SITE_DIR is served, e.g. https://developer1-vd.github.io/LaserTag/
#   GPG_KEY_ID   key that signs the repository
#   GPG_HOMEDIR  GnuPG folder holding that key (default ~/.gnupg)
set -eu

SITE=$1
BASE=${2%/}/
KEY=$3
GNUPG=${4:-$HOME/.gnupg}
APP=io.github.developer1_vd.LaserTag
OUT=$SITE/flatpak

mkdir -p "$OUT"
flatpak-builder --user --install-deps-from=flathub --disable-rofiles-fuse --force-clean \
  --default-branch=stable --gpg-sign="$KEY" --gpg-homedir="$GNUPG" \
  --repo="$OUT/repo" build-flatpak "packaging/flatpak/$APP.yml"
flatpak build-update-repo --generate-static-deltas --prune --title="Laser Tag" --default-branch=stable \
  --gpg-sign="$KEY" --gpg-homedir="$GNUPG" "$OUT/repo"

KEYDATA=$(gpg --homedir "$GNUPG" --export "$KEY" | base64 | tr -d '\n')

# Adds the repository (flatpak remote-add --user lasertag URL).
cat > "$OUT/lasertag.flatpakrepo" <<REPO
[Flatpak Repo]
Title=Laser Tag
Url=${BASE}flatpak/repo/
Homepage=https://github.com/developer1-vd/LaserTag
Comment=Laser Tag, a retro arcade laser tag game
Icon=${BASE}icon.png
DefaultBranch=stable
GPGKey=$KEYDATA
REPO

# Installs the game and adds the repository in one step (flatpak install --user URL).
cat > "$OUT/$APP.flatpakref" <<REF
[Flatpak Ref]
Name=$APP
Branch=stable
Title=Laser Tag
Url=${BASE}flatpak/repo/
SuggestRemoteName=lasertag
RuntimeRepo=https://dl.flathub.org/repo/flathub.flatpakrepo
IsRuntime=false
Homepage=https://github.com/developer1-vd/LaserTag
Icon=${BASE}icon.png
GPGKey=$KEYDATA
REF

# A page that explains how to install, at BASE_URL/flatpak/.
cat > "$OUT/index.html" <<HTML
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Laser Tag for Linux (Flatpak)</title>
<link rel="icon" type="image/png" href="../icon.png">
<style>
  body { background: #000; color: #c2c3c7; font: 16px/1.6 ui-monospace, monospace; margin: 0; padding: 24px 16px; }
  main { max-width: 720px; margin: 0 auto; }
  h1 { color: #ffec27; font-size: 28px; margin: 0 0 4px; }
  h2 { color: #29adff; font-size: 18px; margin: 28px 0 8px; }
  a { color: #00e436; }
  pre { background: #1d2b53; color: #fff; padding: 12px; overflow-x: auto; white-space: pre-wrap; word-break: break-all; }
  .button { display: inline-block; background: #ff004d; color: #fff; padding: 10px 16px; text-decoration: none; margin: 8px 0; }
</style>
</head>
<body>
<main>
<h1>LASER TAG for Linux</h1>
<p>Install the game as a Flatpak from this site. You get updates automatically with the rest of your apps.</p>
<a class="button" href="$APP.flatpakref">Install Laser Tag</a>
<p>Clicking the button opens your software centre (GNOME Software, KDE Discover and others). Or use a terminal:</p>
<pre>flatpak install --user ${BASE}flatpak/$APP.flatpakref</pre>
<h2>Play</h2>
<p>Find Laser Tag in your app menu, or run:</p>
<pre>flatpak run $APP</pre>
<h2>Updates</h2>
<p>New versions arrive through your software centre's updates, or:</p>
<pre>flatpak update</pre>
<h2>Need Flatpak first?</h2>
<p>Most Linux systems have it. If yours doesn't, follow <a href="https://flatpak.org/setup/">flatpak.org/setup</a>. The game's runtime comes from Flathub, which the install adds for you if needed.</p>
<p><a href="../">Play in your browser instead</a> &middot; <a href="https://github.com/developer1-vd/LaserTag">Source code</a></p>
</main>
</body>
</html>
HTML

echo "Flatpak repository written to $OUT (served at ${BASE}flatpak/)"
