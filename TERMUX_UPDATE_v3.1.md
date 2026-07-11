# Update Sinergi HRD v3.1 RBAC melalui Termux

Misalkan ZIP berada di folder Download Android.

```bash
pkg update -y
pkg install git unzip -y
termux-setup-storage
cd ~/storage/downloads
unzip -o Sinergi-HRD-Custom-Assessment-Android-v3.1-RBAC.zip -d ~/Sinergi-HRD-v3.1
cd ~/Sinergi-HRD-v3.1/Sinergi-HRD-Custom-Assessment-Android-v3.1-RBAC
chmod +x gradlew
```

Untuk repository baru:

```bash
git init
git branch -M main
git add .
git commit -m "Sinergi HRD v3.1 RBAC pilot"
git remote add origin https://github.com/USERNAME/NAMA-REPOSITORY.git
git push -u origin main
```

Untuk mengganti isi repository yang sudah ada, pastikan remote benar terlebih dahulu:

```bash
git remote -v
git add .
git commit -m "Update v3.1 RBAC: candidate HRD admin roles"
git push origin main
```

Setelah push:

```text
GitHub → repository → Actions → Sinergi HRD v3.1 RBAC Debug APK
```

Jika build hijau, unduh artifact:

```text
Sinergi-HRD-v3.1-RBAC-Debug-APK
```
