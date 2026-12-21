<div align="center">

# 🎨 Sistem Informasi Penjualan Toko Cat (`tokocat`)

**Portal Pelanggan & Portal Admin Terintegrasi Cloud (Java 21 · REST API · TiDB Cloud MySQL · Railway Docker)**  
*Proyek Akhir UAS Mata Kuliah **Java Enterprise** — Fakultas Teknologi Informasi, Universitas Budi Luhur*

[![Live Portal](https://img.shields.io/badge/Live%20App-Railway%20Cloud-0B0D0E?style=for-the-badge&logo=railway&logoColor=white)](https://tokocat-kelompok1-production.up.railway.app/)
[![Portal Admin](https://img.shields.io/badge/Portal%20Admin-%2Fadmin-1F3A7A?style=for-the-badge&logo=googlechrome&logoColor=white)](https://tokocat-kelompok1-production.up.railway.app/admin)
[![Health Check](https://img.shields.io/badge/API%20Health-200%20UP-1E6B2B?style=for-the-badge&logo=statuspage&logoColor=white)](https://tokocat-kelompok1-production.up.railway.app/api/health)
[![Java 21](https://img.shields.io/badge/Backend-Java%2021%20JDK-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#stack-teknologi)
[![TiDB Cloud](https://img.shields.io/badge/Database-TiDB%20Cloud%20MySQL%208-E30C34?style=for-the-badge&logo=mysql&logoColor=white)](#desain-basis-data-db_toko_cat)

</div>

---

## 📌 Daftar Isi

1. [Identitas Kelompok 1](#-identitas-kelompok-1)
2. [Tautan Akses Live & Infrastruktur Cloud](#-tautan-akses-live--infrastruktur-cloud)
3. [Gambaran Umum & Fitur Unggulan](#-gambaran-umum--fitur-unggulan)
4. [Tangkapan Layar Aplikasi](#-tangkapan-layar-aplikasi)
5. [Arsitektur Sistem & Stack Teknologi](#-arsitektur-sistem--stack-teknologi)
6. [Desain Basis Data (`db_toko_cat`)](#-desain-basis-data-db_toko_cat)
7. [Dokumentasi Endpoint REST API](#-dokumentasi-endpoint-rest-api)
8. [Struktur Direktori Proyek](#-struktur-direktori-proyek)
9. [Panduan Menjalankan Secara Lokal (XAMPP / MySQL)](#-panduan-menjalankan-secara-lokal-xampp--mysql)
10. [Konfigurasi Environment Variables & Deployment Cloud](#-konfigurasi-environment-variables--deployment-cloud)

---

## 👥 Identitas Kelompok 1

- **Mata Kuliah:** Java Enterprise (Kelas AD)
- **Program Studi:** Teknik Informatika
- **Fakultas:** Fakultas Teknologi Informasi — **Universitas Budi Luhur** (2026)

| No | Nama Lengkap | NIM | Peran | Tanggung Jawab Utama |
| :---: | :--- | :---: | :--- | :--- |
| **1** | **Daffa Zainul Abidin** | `2411500115` | Backend & Database Engineer | Perancangan 6 tabel & 4 SQL Views `db_toko_cat`, REST API JDBC (`TokoCatWebServer`, `KoneksiDB`), mekanisme *ID reuse*, dan integrasi TiDB Cloud. |
| **2** | **Raihan Rasya Darmawan** | `2411500313` | Frontend UI/UX Developer | Antarmuka Portal Pelanggan (animasi 5 karakter warna, katalog, keranjang, checkout) dan Portal Admin responsif serta fitur *auto-sync* JavaScript. |
| **3** | **Fadjri Arifin** | `2411500446` | Full-Stack Integrator, Cloud DevOps & QA | Integrasi transaksi multi-item, hapus penjualan (*restore* stok), laporan keuangan, containerisasi Docker & Railway, pengujian Black Box, dan dokumentasi. |

---

## 🌐 Tautan Akses Live & Infrastruktur Cloud

Aplikasi berjalan **24 jam online** di cloud menggunakan **Docker (Eclipse Temurin JRE 21 Alpine)** pada **Railway** dan basis data **TiDB Cloud Starter** (kompatibel MySQL 8 dengan enkripsi TLS):

| Komponen | Alamat URL / Detail Koneksi | Keterangan |
| :--- | :--- | :--- |
| **Portal Pelanggan (Live)** | https://tokocat-kelompok1-production.up.railway.app/ | Katalog publik, keranjang multi-item, pembayaran & pengajuan retur |
| **Portal Admin (Live)** | https://tokocat-kelompok1-production.up.railway.app/admin | Login demo default: ID `admin` · Password `12345` |
| **Health Check API** | https://tokocat-kelompok1-production.up.railway.app/api/health | Respons JSON `{"ok": true, "status": "UP"}` |
| **Git Repository** | https://github.com/fadjriarifin/tokocat-kelompok1 | Kode sumber lengkap Java, Web UI, Dockerfile & Skema SQL |
| **Database Cloud** | **TiDB Cloud Starter** (`AWS Singapore · ap-southeast-1`) | Host: `gateway01.ap-southeast-1.prod.aws.tidbcloud.com` · Port `4000` · DB: `db_toko_cat` · `DB_SSL=true` |

> **Catatan Keamanan:** Kredensial basis data cloud tidak pernah disimpan di dalam kode sumber (`KoneksiDB.java` dan `TokoCatWebServer.java` membaca variabel lingkungan pada saat runtime).

---

## ✨ Gambaran Umum & Fitur Unggulan

**`tokocat`** adalah sistem informasi penjualan toko cat berbasis web yang memisahkan pengalaman **Pelanggan** dan **Admin Toko** secara tegas namun tersinkronisasi secara *real-time* ke satu basis data relasional:

### 🛒 Portal Pelanggan (`/`)
- **Animasi 5 Karakter Warna & Katalog Gudang:** Menyajikan bagian *hero* interaktif, pratinjau 5 karakter warna utama (*Merah, Biru, Kuning, Hijau, Putih*), kartu **Pilihan Warna**, dan **Katalog Lengkap Gudang** dengan filter kategori (*Tembok Interior, Tembok Eksterior, Kayu & Besi, Waterproofing, Primer/Dasar*) serta pencarian instan.
- **Keranjang & Checkout Multi-Item:** Pelanggan dapat memesan beberapa varian warna/produk sekaligus dalam satu nota dengan validasi batas stok lintas item di keranjang.
- **Profil Pembeli Otomatis Tanpa Daftar Akun:** Cukup mengisi Nama Pembeli, Kategori (*Umum / Kontraktor / Toko Bangunan*), No. Telepon, dan Alamat saat checkout—sistem otomatis menautkan atau membuat data pada `master_pelanggan`.
- **Simulasi Pembayaran & Struk Digital:** Mendukung pilihan metode **QRIS** (QR dinamis), **Transfer Bank (VA)**, dan **Tunai** (perhitungan kembalian), kemudian langsung menerbitkan Struk Digital.
- **Privasi Riwayat Pesanan & Retur Kumulatif:** Pesanan yang dibuat pada sesi aktif muncul otomatis pada bagian **Pesanan Saya & Pengajuan Retur**, dan tersembunyi kembali saat pelanggan keluar. Riwayat pesanan hanya dapat dibuka dengan mencari kombinasi **Nama** dan **Kategori**. Pengajuan retur memvalidasi sisa jumlah item yang belum diretur agar tidak melebihi pembelian awal.

### 🛠️ Portal Admin (`/admin`)
- **Autentikasi Terproteksi Token (`X-Admin-Token`):** Akses `/admin` dan seluruh endpoint mutasi data/laporan dilindungi sesi token in-memory (`ConcurrentHashMap`).
- **Ringkasan Toko & Auto-Sync (3–4 detik):** Menampilkan 4 kartu KPI (*Total Pendapatan, Keuntungan Bersih, Produk & Total Stok, Pelanggan Terdaftar*), daftar stok menipis (`<= 5`), dan 5 transaksi terakhir—seluruh data ter-update otomatis tanpa reload halaman.
- **Manajemen Master Data (`Cat`, `Pelanggan`, `Supplier`):** CRUD lengkap; form produk cat dilengkapi **15 preset chip warna**, picker latar kustom bebas (`bg_color`), unggah foto produk (`/api/upload`), dan konfirmasi hapus aman (*cascade* pada data berelasi).
- **Kasir POS Multi-Item & Hapus Penjualan:** Pencatatan transaksi kasir beberapa item cat sekaligus (`[TRX-...]`), pelunasan transaksi kredit, serta fitur **Hapus Penjualan** (satuan maupun per nota grup multi-item) yang otomatis **mengembalikan stok cat** ke `master_cat`.
- **Restock Supplier & Kontrol Stok:** Pemesanan barang ke supplier mengubah stok otomatis ketika status berubah antara `Proses`, `Diterima`, atau `Dibatalkan`.
- **Penggunaan Ulang ID (*ID Reuse*):** Fungsi `nextAvailableId()` di backend mengisi celah nomor ID terkecil yang kosong setelah ada data yang dihapus sehingga nomor urut tetap rapi dan dapat dipakai ulang.
- **Laporan Keuangan 4 Tab & Ekspor CSV:** Mengambil data langsung dari 4 SQL Views (`Keuntungan Bersih`, `Penjualan`, `Stok & Nilai Aset`, `Belanja Supplier`) dengan **Filter Bulan**, **input Tahun manual 4 digit**, **Reset Filter**, cetak laporan, dan **Unduh CSV**.

---

## 📸 Tangkapan Layar Aplikasi

<table>
  <tr>
    <td width="50%" align="center">
      <b>Portal Pelanggan — Pilihan Warna (`/`)</b><br/>
      <img src="docs/screenshots/portal-pelanggan.png" alt="Portal Pelanggan Pilihan Warna"/>
    </td>
    <td width="50%" align="center">
      <b>Katalog Gudang, Keranjang & Pembayaran</b><br/>
      <img src="docs/screenshots/katalog-keranjang.png" alt="Katalog dan Keranjang Belanja"/>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <b>Halaman Login Admin (`/admin`)</b><br/>
      <img src="docs/screenshots/admin-login.png" alt="Login Admin"/>
    </td>
    <td width="50%" align="center">
      <b>Dashboard Ringkasan Toko (Auto-Sync)</b><br/>
      <img src="docs/screenshots/admin-dashboard.png" alt="Dashboard Ringkasan Toko"/>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <b>Manajemen Produk & Stok Cat</b><br/>
      <img src="docs/screenshots/admin-produk.png" alt="Produk dan Stok Cat"/>
    </td>
    <td width="50%" align="center">
      <b>Penjualan (Kasir POS) & Laporan Keuangan</b><br/>
      <img src="docs/screenshots/admin-laporan.png" alt="Laporan Keuangan"/>
    </td>
  </tr>
</table>

---

## 🏗️ Arsitektur Sistem & Stack Teknologi

Sistem menggunakan arsitektur **3-Layer Web REST JSON** dengan Java HTTP Server bawaan JDK 21 tanpa dependensi framework eksternal yang berat:

```text
┌─────────────────────────────┐        HTTP / HTTPS (REST JSON)       ┌──────────────────────────────────────┐
│      Client Browser         │ ◄───────────────────────────────────► │        TokoCatWebServer.java         │
│  • Portal Pelanggan (/)     │    Static HTML/CSS/JS & /api/*        │  • com.sun.net.httpserver.HttpServer │
│  • Portal Admin (/admin)    │    Header auth: X-Admin-Token         │  • JsonUtil.java (JSON Parser)       │
│  • Vanilla JS + Auto-Sync   │                                       │  • Token Session, Upload & ID Reuse  │
└─────────────────────────────┘                                       └──────────────────┬───────────────────┘
                                                                                         │
                                                                                         │ JDBC (KoneksiDB.java)
                                                                                         │ mysql-connector-j-8.0.33.jar
                                                                                         │ ACID Transaction + FOR UPDATE
                                                                                         ▼
                                                                      ┌──────────────────────────────────────┐
                                                                      │   MySQL 8 / TiDB Cloud (TLS SSL)     │
                                                                      │         Database: db_toko_cat        │
                                                                      │  • 6 Tabel Inti (ON UPDATE CASCADE)  │
                                                                      │  • 4 SQL Views Laporan Keuangan      │
                                                                      └──────────────────────────────────────┘
```

| Lapisan | Teknologi / Alat |
| :--- | :--- |
| **Backend** | Java (`OpenJDK 21` / `Eclipse Temurin JRE 21 Alpine`), `com.sun.net.httpserver.HttpServer`, JDBC API, `JsonUtil.java` |
| **Frontend** | HTML5, CSS3 (*Editorial Responsive UI*), Vanilla JavaScript ES6+ (`Fetch API`, *Auto-Sync*, *QRIS SVG Generator*) |
| **Database** | **TiDB Cloud Starter** (MySQL 8 Compatible · AWS Singapore TLS) & **MySQL / MariaDB** lokal (XAMPP) + `mysql-connector-j-8.0.33.jar` |
| **Container & Hosting** | Docker (Multi-Stage Build via `Dockerfile`), **Railway** (Auto-Deploy dari GitHub via HTTPS 24 Jam) |
| **VCS & Tools** | Git & GitHub, Visual Studio Code, Antigravity IDE, XAMPP |

---

## 🗄️ Desain Basis Data (`db_toko_cat`)

Skema [`db_toko_cat.sql`](db_toko_cat.sql) terdiri atas **6 tabel inti relasional** dan **4 SQL Views** dengan seluruh Foreign Key terikat `ON UPDATE CASCADE`:

<div align="center">
  <img src="docs/erd_db_toko_cat.png" alt="ERD Database db_toko_cat" width="95%"/>
</div>

### Daftar Tabel & Views

| Nama Objek | Tipe | Primary Key | Keterangan & Relasi |
| :--- | :---: | :---: | :--- |
| `master_cat` | Tabel | `id_cat` | Katalog produk cat (`kode_cat`, `nama_cat`, `merek`, `jenis_cat`, `warna`, `ukuran_kemasan`, `harga_beli`, `harga_jual`, `stok`, `satuan`, `foto_url`, `bg_color`). |
| `master_pelanggan` | Tabel | `id_pelanggan` | Profil pembeli (`nama_pelanggan`, `jenis_pelanggan`: *Umum / Kontraktor / Toko Bangunan*, `no_telepon`, `alamat`). |
| `master_supplier` | Tabel | `id_supplier` | Data pemasok cat (`nama_supplier`, `kontak_person`, `no_telepon`, `alamat`). |
| `transaksi_penjualan` | Tabel | `id_penjualan` | Nota penjualan (`id_pelanggan` → `master_pelanggan`, `id_cat` → `master_cat`, `jumlah`, `harga_satuan`, `total_bayar`, `metode_pembayaran`, `status_pembayaran`, tag grup `[TRX-...]`). |
| `transaksi_pembelian` | Tabel | `id_pembelian` | Nota restock supplier (`id_supplier` → `master_supplier`, `id_cat` → `master_cat`, `jumlah_masuk`, `harga_beli_satuan`, `total_harga`, `status_penerimaan`). |
| `transaksi_retur` | Tabel | `id_retur` | Pengajuan retur (`id_penjualan`, `id_pelanggan`, `id_cat`, `jumlah_retur`, `total_harga`, `alasan_retur`, `status_retur`). |
| `laporan_keuntungan` | View | — | Menghitung perbandingan modal (`harga_beli * jumlah`), omzet (`total_bayar`), dan `keuntungan_bersih`. |
| `laporan_penjualan_harian` | View | — | Ringkasan detail penjualan lengkap dengan nama pembeli, jenis pelanggan, dan item cat. |
| `laporan_stok_cat` | View | — | Nilai aset stok (`stok * harga_beli`), potensi omzet (`stok * harga_jual`), serta kategori stok (*Kritis/Menipis/Aman*). |
| `laporan_pembelian_supplier` | View | — | Riwayat transaksi restock supplier lengkap dengan nama pemasok, harga beli, dan status penerimaan. |

---

## 🔌 Dokumentasi Endpoint REST API

Seluruh endpoint dilayani oleh `TokoCatWebServer.java` pada prefix `/api/`. Endpoint mutasi admin dan data sensitif mensyaratkan header `X-Admin-Token`:

| Kategori | Method & Endpoint | Akses | Fungsi |
| :--- | :--- | :---: | :--- |
| **Kesehatan Server** | `GET /api/health` | Publik | Mengecek status server (`{"ok": true, "status": "UP"}`). |
| **Autentikasi Admin** | `POST /api/admin/login` | Publik | Memvalidasi `id` & `password` lalu mengembalikan token sesi `X-Admin-Token`. |
| | `GET /api/admin/session` · `POST /api/admin/logout` | Admin | Memeriksa validitas token sesi / menghapus sesi admin. |
| **Master Cat** | `GET /api/cat` | Publik | Mengambil daftar produk cat dari `master_cat`. |
| | `POST /api/cat` · `PUT /api/cat/{id}` · `DELETE /api/cat/{id}` | Admin | Tambah, edit, dan hapus produk cat (mendukung hapus *cascade* & *ID reuse*). |
| **Master Pelanggan** | `POST /api/pelanggan` · `GET /api/pelanggan` (cari) | Publik/Admin | Pendaftaran otomatis pembeli saat checkout / pencarian & daftar pelanggan admin. |
| | `PUT /api/pelanggan/{id}` · `DELETE /api/pelanggan/{id}` | Admin | Memperbarui atau menghapus data pelanggan. |
| **Master Supplier** | `GET/POST /api/supplier` · `PUT/DELETE /api/supplier/{id}` | Admin | Mengelola data pemasok barang toko cat. |
| **Penjualan & POS** | `POST /api/penjualan` · `GET /api/penjualan?nama=...` | Publik/Admin | Checkout pesanan pelanggan (mendukung *batch* multi-item) & pencarian pesanan berbasis privasi (`nama` / `id_pelanggan`). |
| | `PUT /api/penjualan/{id}/status` · `DELETE /api/penjualan/{id}` | Admin | Pelunasan kredit serta hapus nota satuan/grup dengan *restore* stok otomatis. |
| **Restock Supplier** | `GET/POST /api/pembelian` · `PUT /api/pembelian/{id}/status` | Admin | Mencatat pembelian barang masuk dan sinkronisasi perubahan stok. |
| **Pengajuan Retur** | `POST /api/retur` · `GET /api/retur?nama=...` | Publik/Admin | Mengajukan retur per item (validasi sisa maksimal) dan melacak status retur. |
| | `PUT /api/retur/{id}/status` | Admin | Memperbarui status retur (`Diproses`, `Tukar Barang`, `Refund Dana`). |
| **Laporan & Upload** | `GET /api/laporan/{dashboard\|tahun\|keuntungan\|penjualan\|stok\|pembelian}` | Admin | Mengambil KPI ringkasan dan 4 laporan dengan parameter filter `?bulan=...&tahun=...`. |
| | `POST /api/upload` | Admin | Mengunggah foto produk cat (maksimal 8 MB) ke `/assets/uploads/`. |

---

## 📁 Struktur Direktori Proyek

```text
Kelompok_1_Toko_Cat_UAS/
├── Dockerfile                          # Multi-stage build Eclipse Temurin JDK/JRE 21 Alpine (Railway)
├── db_toko_cat.sql                     # Skema database (6 tabel inti, data awal & 4 SQL Views)
├── render.yaml                         # Konfigurasi blueprint container alternatif
├── PANDUAN_DEPLOY_ONLINE.md            # Catatan panduan deployment cloud
├── docs/                               # Aset dokumentasi README (ERD & tangkapan layar)
│   ├── erd_db_toko_cat.png
│   └── screenshots/
└── TokoCatJavaApp/
    ├── run-web.bat                     # Skrip cepat menjalankan server di Windows lokal
    ├── lib/
    │   └── mysql-connector-j-8.0.33.jar
    ├── src/com/tokocat/
    │   ├── config/KoneksiDB.java       # Pengelola koneksi JDBC (lokal & Cloud TLS)
    │   ├── web/TokoCatWebServer.java   # HTTP Server, Routing Static & REST API Controller
    │   ├── web/JsonUtil.java           # Utility serialisasi/deserialisasi JSON
    │   └── view/DashboardTokoCat.java  # Antarmuka desktop Swing opsional (legacy)
    └── web/
        ├── index.html                  # Portal Pelanggan
        ├── admin.html                  # Portal Admin (/admin)
        ├── css/style.css               # Stylesheet editorial responsif (Desktop, Tablet & HP)
        ├── js/user-app.js              # Logika Portal Pelanggan, Keranjang, Checkout & Retur
        ├── js/admin-app.js             # Logika Portal Admin, POS, Master Data & Laporan
        └── assets/
            ├── images/                 # 15 aset gambar kaleng cat bawaan
            └── uploads/                # Direktori foto produk yang diunggah admin
```

---

## 💻 Panduan Menjalankan Secara Lokal (XAMPP / MySQL)

1. **Siapkan Prasyarat:**
   - **Java JDK 21** (atau minimal JDK 17+)
   - **XAMPP / MySQL Server** berjalan pada port `3306`

2. **Import Database `db_toko_cat`:**
   - Buka **phpMyAdmin** (`http://localhost/phpmyadmin`) atau MySQL CLI, buat database `db_toko_cat` lalu impor berkas [`db_toko_cat.sql`](db_toko_cat.sql):
   ```powershell
   & "C:\xampp\mysql\bin\mysql.exe" -u root < db_toko_cat.sql
   ```

3. **Jalankan Web Server Java:**
   - Klik dua kali [`TokoCatJavaApp/run-web.bat`](TokoCatJavaApp/run-web.bat), atau jalankan melalui terminal:
   ```powershell
   cd TokoCatJavaApp
   java -cp "lib\*" src\com\tokocat\web\TokoCatWebServer.java
   ```

4. **Akses Aplikasi di Browser:**
   - **Portal Pelanggan:** `http://localhost:8080/`
   - **Portal Admin:** `http://localhost:8080/admin` (ID: `admin` | Password: `12345`)

---

## ☁️ Konfigurasi Environment Variables & Deployment Cloud

Tanpa environment variable apa pun, server otomatis terhubung ke MySQL lokal (`localhost:3306`, database `db_toko_cat`, user `root`). Untuk deployment cloud (**Railway / Docker + TiDB Cloud**), atur variabel berikut pada dashboard hosting:

| Variabel | Contoh Nilai Produksi (Cloud) | Nilai Default Lokal |
| :--- | :--- | :--- |
| `PORT` | `8080` *(otomatis dari Railway)* | `8080` |
| `DB_HOST` | `gateway01.ap-southeast-1.prod.aws.tidbcloud.com` | `localhost` |
| `DB_PORT` | `4000` | `3306` |
| `DB_NAME` | `db_toko_cat` | `db_toko_cat` |
| `DB_USER` | *(Username TiDB Cloud / MySQL)* | `root` |
| `DB_PASS` | *(Password TiDB Cloud / MySQL)* | *(kosong)* |
| `DB_SSL` | `true` *(SSL/TLS wajib untuk TiDB Cloud)* | `false` |
| `ADMIN_ID` | `admin` *(opsional ubah di production)* | `admin` |
| `ADMIN_PW` | *(atur password admin produksi)* | `12345` |

---

<div align="center">
  <sub>Disusun oleh <b>Kelompok 1 · Universitas Budi Luhur (2026)</b> — Proyek UAS Java Enterprise</sub>
</div>
