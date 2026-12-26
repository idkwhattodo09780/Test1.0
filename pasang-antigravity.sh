#!/data/data/com.termux/files/usr/bin/bash
# AGY_TERMUX_INSTALLER_VERSION=2
# Pemasang CLI Antigravity untuk Termux. Menggunakan installer komunitas
# yang dipatok ke satu commit dan meneruskan unduhan CLI resmi Google.
set -Eeuo pipefail

TERMUX_PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
INSTALLER_URL="https://raw.githubusercontent.com/eMdaHed/antigravity-cli-termux/681900fe15a93616a443c99bc88a1f978db577f2/install.sh"

if [[ ! -d /data/data/com.termux || ! -x "$TERMUX_PREFIX/bin/bash" ]]; then
  echo "Jalankan skrip ini dari dalam aplikasi Termux."
  exit 1
fi

case "$(uname -m)" in
  aarch64|x86_64) ;;
  *) echo "Arsitektur tidak didukung. Dibutuhkan Android 64-bit."; exit 1 ;;
esac

MODE="native"
if [[ "${1:-}" == "ubuntu" ]]; then
  MODE="proot"
fi

if ! command -v curl >/dev/null 2>&1; then
  pkg update -y
  pkg install -y curl ca-certificates
fi

TEMP_INSTALLER="$(mktemp "${TMPDIR:-$TERMUX_PREFIX/tmp}/agy-install.XXXXXX")"
trap 'rm -f "$TEMP_INSTALLER"' EXIT
curl --fail --location --retry 3 --retry-delay 2 "$INSTALLER_URL" -o "$TEMP_INSTALLER"

if [[ "$MODE" == "proot" ]]; then
  echo "Mode Ubuntu/PRoot dipilih. Mode ini memerlukan ruang penyimpanan lebih besar."
  bash "$TEMP_INSTALLER" --mode proot --distro ubuntu --minimal --yes --wake-lock
else
  echo "Mode native Android dipilih untuk menghemat penyimpanan."
  bash "$TEMP_INSTALLER" --mode native --minimal --yes --wake-lock
fi

mkdir -p "$HOME/proyek"
pkg clean || true
echo
echo "Pemasangan selesai. Jalankan: agy"
echo "Login dilakukan melalui CLI Antigravity di perangkat ini."
