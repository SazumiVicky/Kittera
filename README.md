# Kittera

Aplikasi Android untuk memasang foto dan video ke status WhatsApp dengan kualitas asli, beserta server bot WhatsApp-nya.

- `android/` berisi aplikasi
- `server/` berisi API dan bot
- `.github/workflows/` berisi build otomatis

Pakai nomor WhatsApp khusus untuk bot, bukan nomor pribadi. Bot memakai koneksi tidak resmi, jadi nomornya bisa diblokir oleh WhatsApp.

## 1. Deploy server ke Northflank

1. Simpan kode ini di repo GitHub, branch `main`. Alamat server bawaan ada di `.github/workflows/build.yml` dan bisa diganti lewat Variable di langkah 4.
2. Di Northflank, buat **Combined service** dari repo tersebut.
3. Pilih build **Dockerfile**, dengan build context `/server` dan lokasi Dockerfile `/server/Dockerfile`.
4. Isi environment:

   ```
   PORT=3000
   SAZUMI_BOT_NUMBER=6281234567890
   SAZUMI_SESSION_DIR=/data/session
   SAZUMI_MAX_MB=64
   ```

   `SAZUMI_BOT_NUMBER` adalah nomor bot dengan kode negara, tanpa tanda `+`.
5. Buka port `3000` dengan protokol HTTP dan aktifkan akses publik.
6. Atur jumlah instance menjadi **1**. Jangan lebih, karena satu sesi WhatsApp hanya boleh dipakai satu proses.
7. Tambahkan health check HTTP ke path `/health` di port `3000`.

Sediakan penyimpanan sementara (ephemeral storage) minimal 1 GB.

## 2. Pasang volume

Buat volume permanen dan pasang di path `/data`, lalu jalankan ulang service. Tanpa volume, QR harus dipindai lagi setiap kali server dimulai ulang.

## 3. Tautkan bot

1. Buka log service di Northflank.
2. Di HP bot, buka WhatsApp, lalu **Perangkat tertaut**, **Tautkan perangkat**, dan **Tautkan dengan nomor telepon saja**.
3. Ketik kode terbaru dari baris `PAIRING CODE` di log. Setelah lima kode tidak dipakai, atau jika kode ditolak, log menampilkan QR. Jalankan ulang service untuk meminta kode baru.
4. Buka `https://ALAMAT-SERVER/health`. Nilai `whatsapp` harus `online`.

## 4. Isi Variable dan Secrets

Di GitHub, buka **Settings > Secrets and variables > Actions**.

Pada tab **Variables**, tambahkan:

| Nama | Isi |
| --- | --- |
| `SAZUMI_API_URL` | Alamat HTTPS server dari Northflank |

Pada tab **Secrets**, tambahkan:

| Nama | Isi |
| --- | --- |
| `SAZUMI_KEYSTORE_PASSWORD` | Password keystore, minimal 6 karakter |
| `SAZUMI_KEY_ALIAS` | Nama key, misalnya `kittera` |
| `SAZUMI_KEY_PASSWORD` | Password key, minimal 6 karakter |

Buat keystore sekali saja. Workflow ini hanya berjalan di repo **privat**. Jika repo publik, ubah dulu menjadi privat, lalu hapus artifact keystore sebelum mengubahnya kembali menjadi publik.

1. Buka **Actions > Create keystore > Run workflow**.
2. Unduh artifact `kittera-keystore`. Artifact ini terhapus otomatis setelah 1 hari.
3. Salin isi `SAZUMI_KEYSTORE_BASE64.txt` ke Secret baru bernama `SAZUMI_KEYSTORE_BASE64`.
4. Simpan `kittera.jks` dan semua password di tempat aman. Jika hilang, aplikasi yang sudah terpasang tidak bisa diperbarui.

Jika Secrets belum lengkap, APK ditandatangani dengan kunci sementara yang berbeda di setiap build, jadi aplikasi lama harus dihapus sebelum memasang yang baru.

## 5. Push

Push ke branch `main`, atau ke branch `app` jika hanya aplikasinya yang berubah supaya server tidak ikut di-deploy ulang. Bisa juga buka **Actions > Build > Run workflow**. Untuk menaikkan versi, ubah `sazumi_version` di `android/gradle.properties`.

## 6. Unduh APK

Buka https://github.com/SazumiVicky/Kittera/releases/latest, unduh file `.apk`, lalu pasang di HP. Selama repo publik, unduhan ini tidak perlu login dan bukan ZIP.
