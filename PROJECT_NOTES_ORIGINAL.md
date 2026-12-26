# Point diskusi: Antigravity di Android
Diperbarui: 26 Desember 2026

## Permintaan
1. Antigravity benar-benar jalan di HP (bukan remote).
2. Aplikasi mirip Termux, dengan UI khusus mode Antigravity seperti UI aslinya, desain anti slop.

## Keputusan teknis
- Basis: termux-app resmi v0.118.3 (GPLv3), ditambah AgyActivity (WebView) dan ikon kedua "Antigravity".
- UI memanggil `agy -p --output-format json`; ini tiruan tata letak, bukan UI asli Google.
- APK dibuat lewat GitHub Actions (.github/workflows/apk.yml).

## Status
BELUM di-build dan BELUM diuji di HP.

## Langkah
1. Unggah isi zip ke repo GitHub (termasuk folder .github).
2. Tab Actions > APK > unduh artifact termux-antigravity.
3. Cadangkan data Termux lama, hapus Termux, pasang APK.
4. Buka Termux, jalankan `bash ~/pasang-antigravity.sh` (buka ikon Antigravity sekali dulu), lalu `agy` untuk login.

## Risiko
- Mode -p bisa membuat agen mengubah file tanpa minta izin.
- Ada laporan bug keluaran kosong pada `agy -p` tanpa TTY (issue #76).

## Lanjutan
- Hasil build/uji, streaming jawaban, pilih model, tampilan diff.

## Versi hemat penyimpanan (26 Des 2026)
Permintaan: lebih kecil, simple, UI mudah dimengerti.
- Pemasang: tanpa Ubuntu PRoot secara default, tanpa git/ripgrep, cache paket dibersihkan.
- UI: tombol Riwayat, panduan 2 langkah, menu Penyimpanan (lihat ukuran, bersihkan cache/log).
- Ukuran akhir belum diukur. Jika native gagal: `bash ~/pasang-antigravity.sh ubuntu` (lebih boros).
