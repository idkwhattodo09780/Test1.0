# Antigravity Termux

Aplikasi Android berbasis Termux dengan launcher kedua bernama **Antigravity**. Tampilan Antigravity dibuat sendiri memakai WebView. Mesin kerja menjalankan Google Antigravity CLI (`agy`) di lingkungan Termux pada HP.

> Proyek tidak berafiliasi dengan Google. UI ini bukan aplikasi resmi Google Antigravity. Model AI tetap diakses melalui layanan online Google, sedangkan CLI dan folder kerja berjalan pada perangkat Android.

## Fitur

- Dua ikon launcher: Termux dan Antigravity.
- Antigravity CLI berjalan lokal di lingkungan Termux Android.
- Folder proyek terpisah di `~/proyek/`.
- Riwayat chat dan ID percakapan tersimpan di WebView.
- Streaming jawaban melalui `--output-format stream-json`.
- Melanjutkan percakapan menggunakan `--conversation`.
- Mode izin `Minta tinjau` (default) dan `Izinkan edit proyek`.
- Menu penggunaan penyimpanan dan pembersihan cache/log.
- Installer native sebagai pilihan default. Ubuntu/PRoot hanya opsi cadangan manual.

## Build APK lewat GitHub Actions

1. Unduh dan ekstrak ZIP proyek ini. Pastikan folder tersembunyi `.github/workflows/` ikut terbawa.
2. Buat repository baru di GitHub.
3. Unggah **isi folder** proyek ini ke root repository. Jangan unggah ZIP-nya saja.
4. Buka tab **Actions**. Aktifkan workflow bila GitHub meminta izin.
5. Pilih **Build Antigravity Termux APK**, lalu tekan **Run workflow**. Build juga berjalan otomatis setiap ada push ke branch `main`.
6. Buka hasil run yang berstatus selesai. Di bagian **Artifacts**, unduh `antigravity-termux-apk`.
7. Ekstrak artifact tersebut. APK yang dipakai untuk HP ARM64 adalah `Antigravity-Termux-arm64-v8a.apk`.

Workflow mengambil sumber Termux resmi pada tag `v0.118.3`, memasang overlay aplikasi ini, lalu membangun APK debug ARM64. APK debug cocok untuk pengujian. APK ini belum ditandatangani sebagai rilis produksi.

## Instalasi di HP

APK ini menggunakan package ID `com.termux`. Jika kamu sudah memasang Termux dari sumber lain, tanda tangan APK mungkin berbeda. Android dapat meminta kamu menghapus Termux lama lebih dulu. Menghapus aplikasi akan menghapus data internalnya, jadi buat cadangan dahulu.

### Cadangkan folder HOME Termux lama

Di Termux lama, jalankan:

```bash
termux-setup-storage
tar -czf /sdcard/Download/termux-home-backup.tar.gz -C "$HOME" .
```

Arsip tersebut berisi folder HOME, termasuk konfigurasi CLI dan file login yang tersimpan di HOME. Simpan arsip di tempat aman. Jangan unggah arsip itu ke GitHub karena bisa berisi token atau data pribadi.

### Pasang APK

1. Pasang APK hasil build.
2. Buka ikon **Termux** satu kali dan tunggu inisialisasi selesai.
3. Bila punya cadangan, pulihkan dari Terminal:

```bash
tar -xzf /sdcard/Download/termux-home-backup.tar.gz -C "$HOME"
```

4. Buka ikon **Antigravity**. Tekan **Salin perintah dan buka Terminal**.
5. Tempel perintah `bash ~/pasang-antigravity.sh`, lalu tekan Enter.
6. Setelah pemasangan selesai, jalankan `agy` di Terminal untuk login.
7. Kembali ke ikon Antigravity. Aplikasi akan memeriksa status CLI.

Jika native tidak berjalan di perangkatmu, jalankan `bash ~/pasang-antigravity.sh ubuntu`. Mode ini memakai Ubuntu/PRoot dan membutuhkan ruang penyimpanan lebih besar.

## Mode izin agen

- **Minta tinjau** adalah pilihan default. Mode headless tidak bisa menampilkan dialog izin interaktif. Aksi yang memerlukan persetujuan dapat ditolak oleh CLI.
- **Izinkan edit proyek** menjalankan CLI dengan `--mode accept-edits`. Aplikasi meminta konfirmasi dua kali sebelum mengirim tugas. Mode ini mengizinkan agen menulis file proyek di folder kerja yang sedang dipilih.
- Jangan menganggap folder proyek sebagai cadangan. Simpan salinan kode penting di tempat lain.

Aplikasi tidak memakai `--dangerously-skip-permissions` dan tidak mengaktifkan persetujuan otomatis untuk semua tool.

## Struktur repository

```text
.
├── .github/workflows/apk.yml
├── app/
│   ├── AgyActivity.java
│   ├── agy.html
│   ├── pasang-antigravity.sh
│   └── res/drawable/ic_antigravity.xml
├── docs/PROJECT_NOTES_ORIGINAL.md
├── patch.py
└── README.md
```

## Komponen dan lisensi

- Basis aplikasi: [termux/termux-app](https://github.com/termux/termux-app), tag `v0.118.3`, lisensi GPL-3.0.
- Antigravity CLI: CLI dari Google. Lihat [referensi CLI resmi](https://antigravity.google/docs/cli/reference/) dan [panduan headless](https://antigravity.google/docs/cli/headless/).
- Instalasi native Termux menggunakan installer komunitas eMdaHed yang dipatok ke commit tertentu. Installer tersebut meneruskan pemasangan CLI resmi dari Google. Periksa sumber skrip sebelum menjalankannya: [install.sh](https://raw.githubusercontent.com/eMdaHed/antigravity-cli-termux/681900fe15a93616a443c99bc88a1f978db577f2/install.sh).

## Status

- Source overlay dan workflow: disiapkan.
- Build GitHub Actions: belum dijalankan dari repository pengguna.
- Pengujian APK di perangkat fisik: belum dilakukan.
- Dukungan native CLI di setiap kombinasi HP/Android: belum dijamin. Jika pemasang native gagal, gunakan Terminal untuk membaca pesan error sebelum mencoba opsi PRoot.
