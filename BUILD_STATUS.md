# Status build dan batasan

Tanggal penyiapan: 26 Desember 2026.

Status saat source dikemas:

- Patch Python dan workflow GitHub Actions sudah dibuat.
- Source Termux diambil pada tag tetap `v0.118.3` ketika workflow dijalankan.
- Artifact target: APK debug `arm64-v8a`.
- Build GitHub belum dijalankan dari akun/repository pengguna.
- APK belum diuji di perangkat fisik.

Alur Antigravity:

- UI WebView mengirim satu prompt ke executable `agy`.
- Output NDJSON `stream-json` dibaca baris demi baris untuk menampilkan jawaban bertahap.
- `conversation_id` disimpan agar chat yang sama dapat dilanjutkan.
- Mode default tidak melewati izin CLI.
- Mode `accept-edits` hanya dimulai setelah konfirmasi di UI. Tool yang memerlukan izin tambahan tetap dapat ditolak oleh CLI dalam mode headless.
