# Kunci penandatanganan

Berkas di folder ini adalah kunci tes resmi AOSP (`testkey`), diambil dari
`android.googlesource.com/platform/build/+/refs/heads/main/target/product/security/`.

- `testkey.pk8`: kunci privat (PKCS#8, DER)
- `testkey.x509.pem`: sertifikat

Kunci ini **publik** dan dipakai bersama di seluruh dunia. Aman dikomit di sini, tapi jangan dipakai untuk Google Play.

Penandatanganan dilakukan `apksigner` di workflow `.github/workflows/build.yml`.
