#!/usr/bin/env bash
# Menerbitkan PY-OBD ke GitHub (periyad1/PY-OBD) dan memicu rilis APK.
# Jalankan sekali dari folder ini di Mac:  ./terbitkan.sh
# Rilis berikutnya:                         ./terbitkan.sh 0.2.8 "catatan rilis"
set -euo pipefail
cd "$(dirname "$0")"

REPO="periyad1/PY-OBD"
VERSION="${1:-$(tr -d ' \n' < VERSION)}"
NOTES="${2:-Rilis publik pertama PY-OBD: dasbor mobil, arti kode kerusakan dalam bahasa Indonesia, konsumsi BBM bensin dan solar, trip, dan rekaman data lewat adaptor ELM327.}"

command -v gh >/dev/null || { echo "Butuh GitHub CLI: brew install gh"; exit 1; }
gh auth status >/dev/null 2>&1 || { echo "Masuk dulu: gh auth login"; exit 1; }

# 1. Kunci rilis (sekali saja). Disimpan di kunci/ yang tidak ikut ke GitHub.
mkdir -p kunci
if [ ! -f kunci/rilis.p12 ]; then
  echo "Membuat kunci rilis PY-OBD…"
  PASS="$(openssl rand -base64 33 | tr -d '/+=\n' | cut -c1-32)"
  openssl req -x509 -newkey rsa:3072 -nodes -keyout kunci/.key.pem -out kunci/.cert.pem \
    -days 10950 -subj "/CN=PY-OBD/O=Periyadi/C=ID" 2>/dev/null
  openssl pkcs12 -export -name pyobd -inkey kunci/.key.pem -in kunci/.cert.pem -out kunci/rilis.p12 \
    -passout "pass:$PASS" -keypbe PBE-SHA1-3DES -certpbe PBE-SHA1-3DES -macalg sha1
  rm -f kunci/.key.pem kunci/.cert.pem
  printf '%s' "$PASS" > kunci/kata-sandi.txt
  chmod 600 kunci/rilis.p12 kunci/kata-sandi.txt
  echo "Kunci dibuat: kunci/rilis.p12 + kunci/kata-sandi.txt"
  echo ">>> SIMPAN CADANGAN folder kunci/ (mis. di password manager). Tanpa kunci ini, update PY-OBD tidak bisa dipasang di atas versi lama."
fi

# 2. Repo Git lokal
echo "$VERSION" > VERSION
if [ ! -d .git ]; then
  git init -q -b main
fi
git add -A
git commit -q -m "PY-OBD $VERSION" || true

# 3. Repo GitHub (dibuat publik bila belum ada)
if ! gh repo view "$REPO" >/dev/null 2>&1; then
  gh repo create "$REPO" --public \
    --description "Pemindai OBD-II untuk Android: dasbor, kode kerusakan, konsumsi BBM. Dibuat oleh Periyadi." \
    --source . --remote origin --push
else
  git remote get-url origin >/dev/null 2>&1 || git remote add origin "https://github.com/$REPO.git"
  git push -u origin main
fi

# 4. Secret penandatangan (hanya terbaca oleh GitHub Actions)
base64 < kunci/rilis.p12 | tr -d '\n' | gh secret set PY_KEYSTORE_B64 -R "$REPO"
gh secret set PY_SIGN_PASS -R "$REPO" < kunci/kata-sandi.txt

# 5. Rilis: Actions merakit APK dan memasangnya di Releases
# (Tag vX.Y.Z dibuat oleh Actions saat rilis.)
if gh release view "v$VERSION" -R "$REPO" >/dev/null 2>&1; then
  echo "Rilis v$VERSION sudah ada. Naikkan versi: ./terbitkan.sh 0.2.8 \"catatan\""; exit 1
fi
gh workflow run build.yml -R "$REPO" --ref main -f version="$VERSION" -f notes="$NOTES"
sleep 10
RUN=$(gh run list -R "$REPO" --workflow build.yml --event workflow_dispatch --limit 1 --json databaseId -q '.[0].databaseId')
echo "Menunggu GitHub Actions merakit APK…"
gh run watch "$RUN" -R "$REPO" --exit-status
echo
echo "Selesai: https://github.com/$REPO/releases/tag/v$VERSION"
