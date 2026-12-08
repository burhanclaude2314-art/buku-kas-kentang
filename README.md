# Buku Kas - Kentang

Aplikasi HP pencatatan kas, nota, dan stok kentang (satu file `index.html`).

- Buka: https://burhanclaude2314-art.github.io/buku-kas-kentang/
- **APK Android**: https://github.com/burhanclaude2314-art/buku-kas-kentang/releases/download/apk/BukuKasKentang.apk
  (unduh di HP → buka file → izinkan "Instal aplikasi tidak dikenal" bila diminta)
- Tanpa APK: buka link di Chrome → menu ⋮ → **Tambahkan ke layar utama**. Aplikasi terbuka layar penuh.
- Data tersimpan di HP (localStorage). Gunakan **Pengaturan → Backup** untuk menyimpan salinan.
- Kunci API stok diisi sekali di **Pengaturan → Kunci API stok** (tidak disimpan di repo ini).

## Rilis update
1. Ubah `index.html`, naikkan `VERSI` (misal `1.0.1`).
2. Samakan `versi` di `version.json`, isi `catatan` singkat.
3. Commit dan push ke `main`. Di HP: **Pengaturan → Cek update → Update sekarang**.

## APK
Dibangun otomatis oleh `.github/workflows/apk.yml` setiap ada perubahan di `android/`.
APK hanya pembungkus: isi aplikasi tetap dimuat dari GitHub Pages, jadi update web langsung sampai ke APK.
Butuh secret `KS_BASE64` (kunci .p12 dalam base64) dan `KS_PASS`.
