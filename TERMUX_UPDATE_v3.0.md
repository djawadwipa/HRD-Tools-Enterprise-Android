# Update Sinergi HRD v2.1 → v3.0 melalui Termux

File ZIP:

```text
Sinergi-HRD-Custom-Assessment-Android-v3.0.zip
```

Repository:

```text
https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git
```

## 1. Siapkan file

Unduh ZIP v3.0 ke folder Download, kemudian:

```bash
cd ~
pkg update -y
pkg install git unzip rsync -y
termux-setup-storage
mkdir -p ~/projects
```

## 2. Ekstrak v3.0

```bash
ZIPFILE="$(find ~/storage/downloads -maxdepth 1 -type f -iname 'Sinergi-HRD-Custom-Assessment-Android-v3.0*.zip' | head -n 1)"
echo "$ZIPFILE"
rm -rf ~/projects/Sinergi-HRD-Custom-Assessment-Android-v3.0
unzip -o "$ZIPFILE" -d ~/projects
cd ~/projects/Sinergi-HRD-Custom-Assessment-Android-v3.0
chmod +x gradlew
```

## 3A. Untuk mengganti isi repository yang sudah ada sambil mempertahankan histori

```bash
cd ~/projects
git clone https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git repo-sinergi
rsync -av --delete   --exclude='.git/'   ~/projects/Sinergi-HRD-Custom-Assessment-Android-v3.0/   ~/projects/repo-sinergi/
cd ~/projects/repo-sinergi
chmod +x gradlew
git status
git add .
git commit -m "Upgrade Sinergi HRD to Custom Assessment Engine v3.0"
git push origin main
```

Saat Git meminta password HTTPS, masukkan Personal Access Token, bukan password akun.

## 3B. Untuk repository kosong

```bash
cd ~/projects/Sinergi-HRD-Custom-Assessment-Android-v3.0
git init
git config user.name "djawadwipa"
git config user.email "fanyagung@gmail.com"
git add .
git commit -m "Install Sinergi HRD Custom Assessment v3.0"
git branch -M main
git remote add origin https://github.com/djawadwipa/HRD-Tools-Enterprise-Android.git
git push -u origin main
```

## 4. Build APK

Buka GitHub → repository → Actions → **Sinergi HRD v3.0 Debug APK**. Setelah hijau, unduh artifact:

```text
Sinergi-HRD-Custom-v3.0-Debug-APK
```

Ekstrak artifact dan instal `app-debug.apk`.

## Catatan migrasi

Jangan uninstall v2.1 sebelum mencoba APK v3.0 apabila Anda ingin menguji migrasi data. Application ID dan nama database dipertahankan agar instalasi baru melakukan update dan `MIGRATION_3_4` berjalan.
