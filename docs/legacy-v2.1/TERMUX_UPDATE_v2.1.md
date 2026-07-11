# Update Sinergi HRD Enterprise v2.1 melalui Termux

Repository tujuan:

```text
https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git
```

## A. Siapkan file dan aplikasi Termux

Unduh `Sinergi-HRD-Native-Android-v2.1.zip` ke folder **Download** HP, lalu jalankan:

```bash
cd ~
pkg update -y
pkg install git unzip -y
termux-setup-storage
mkdir -p ~/projects
```

Cari file apabila nama unduhan berubah:

```bash
find /storage/emulated/0 -type f -iname "*Sinergi*HRD*v2.1*.zip" 2>/dev/null
```

## B. Ekstrak source v2.1

```bash
rm -rf ~/projects/Sinergi-HRD-Native-Android-v2.1
unzip -o ~/storage/downloads/Sinergi-HRD-Native-Android-v2.1.zip -d ~/projects
cd ~/projects/Sinergi-HRD-Native-Android-v2.1
chmod +x gradlew
ls -la
ls -la .github/workflows
```

Root project harus langsung menampilkan `.github`, `app`, `gradle`, `gradlew`, `build.gradle.kts`, dan `settings.gradle.kts`.

## C. Konfigurasi identitas Git

```bash
git config --global user.name "djawadwipa"
git config --global user.email "fanyagung@gmail.com"
```

## D. Update repository tanpa menghapus histori

Kembali ke folder project, lalu clone repository lama:

```bash
cd ~/projects
rm -rf Sinergi-HRD-Repo
git clone https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git Sinergi-HRD-Repo
```

Masukkan username `djawadwipa` dan **Personal Access Token** saat GitHub meminta autentikasi.

Hapus isi source lama tetapi pertahankan folder `.git`:

```bash
cd ~/projects/Sinergi-HRD-Repo
find . -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
```

Salin seluruh source v2.1:

```bash
cp -a ~/projects/Sinergi-HRD-Native-Android-v2.1/. ~/projects/Sinergi-HRD-Repo/
cd ~/projects/Sinergi-HRD-Repo
chmod +x gradlew
git status --short
```

Commit dan push:

```bash
git add .
git commit -m "Release Sinergi HRD Enterprise v2.1"
git branch -M main
git push -u origin main
```

Saat diminta:

```text
Username: djawadwipa
Password: gunakan GitHub Personal Access Token, bukan password akun
```

Cara ini mempertahankan histori repository dan tidak membutuhkan `--force`.

## E. Build APK di GitHub Actions

1. Buka repository GitHub.
2. Masuk ke tab **Actions**.
3. Pilih **Sinergi HRD Debug APK**.
4. Buka run terbaru atau tekan **Run workflow**.
5. Setelah seluruh langkah hijau, unduh artifact:

```text
Sinergi-HRD-Enterprise-v2.1-Debug-APK
```

6. Ekstrak artifact dan instal `app-debug.apk`.

## F. Update aplikasi tanpa kehilangan data

- Jangan uninstall versi lama terlebih dahulu.
- Instal APK v2.1 di atas aplikasi lama.
- `applicationId` tetap `id.djawa.hrdtools` dan database tetap `hrd_tools.db`.
- Update hanya berhasil apabila APK lama dan baru ditandatangani dengan signing key yang sama.
- Debug APK dari runner GitHub yang berbeda dapat memakai debug signing key berbeda. Bila Android menolak update karena signature berbeda, lakukan backup data dari aplikasi lama, uninstall, instal v2.1, kemudian restore backup.

## Troubleshooting

### ZIP tidak ditemukan

```bash
find /storage/emulated/0 -type f -iname "*.zip" 2>/dev/null | tail -30
```

### Repository clone dianggap kosong

Tetap lanjutkan langkah penyalinan, lalu commit dan push seperti biasa.

### Push ditolak karena remote berubah

```bash
git pull --rebase origin main
git push -u origin main
```

Jika konflik muncul, jangan menggunakan `--force` sebelum memeriksa perubahan remote.
