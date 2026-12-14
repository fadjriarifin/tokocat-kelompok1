# Panduan Online 24 Jam Gratis — Toko Cat (Java + MySQL)

Panduan ini menyiapkan aplikasi **Toko Cat (Java `TokoCatWebServer` + MySQL `db_toko_cat`)** agar berjalan online **24 jam secara gratis tanpa kartu kredit**, lengkap dengan dukungan custom domain.

---

## Arsitektur Hosting Gratis yang Digunakan
1. **Database MySQL Online (24 Jam):** **Aiven for MySQL (Free Plan)** — 100% MySQL asli (cocok dengan 6 tabel + 4 view di `db_toko_cat.sql`).
2. **Server Web + Backend Java:** **Render (Web Service Gratis via Docker)** — otomatis membaca `Dockerfile` dan menjalankan `TokoCatWebServer.java` + tampilan HTML/CSS/JS sekaligus.
3. **Penjaga Online 24 Jam:** **UptimeRobot (Gratis)** — melakukan *ping* otomatis ke `/api/health` tiap 5–10 menit agar layanan Render gratis tidak *sleep*.
4. **Domain:** Subdomain gratis bawaan `*.onrender.com`, atau sambungkan domain murah **`.my.id`** / domain gratis **GitHub Student (`.me`/`.tech`)**.

---

## Langkah 1 — Buat Database MySQL Gratis di Aiven & Import `db_toko_cat.sql`
1. Buka **https://aiven.io** → daftar akun gratis (tanpa kartu kredit).
2. Klik **Create Service** → pilih **MySQL** → pilih plan **Free** → pilih region terdekat (misal *Singapore / Tokyo*).
3. Setelah status **Running**, catat detail koneksi di tab **Overview**:
   - **Host** (`DB_HOST`)
   - **Port** (`DB_PORT`)
   - **User** (`DB_USER`, biasanya `avnadmin`)
   - **Password** (`DB_PASS`)
4. **Import Database (`db_toko_cat.sql`):**
   - Buka terminal / PowerShell di folder proyek ini, atau gunakan DBeaver / MySQL Workbench / MySQL CLI:
   ```powershell
   & "C:\xampp\mysql\bin\mysql.exe" -h HOST_AIVEN -P PORT_AIVEN -u avnadmin -p --ssl-mode=REQUIRED < db_toko_cat.sql
   ```
   *(Jika Anda membuat database dengan nama `defaultdb` di Aiven, pastikan membuat database `db_toko_cat` sesuai isi `db_toko_cat.sql`, atau ubah nilai `DB_NAME` mengikuti nama database di Aiven.)*

---

## Langkah 2 — Upload Proyek ke GitHub
1. Buat repository baru di **https://github.com** (misalnya `tokocat-kelompok1`).
2. Push seluruh isi folder `Kelompok_1_Toko_Cat_UAS` (termasuk `Dockerfile`, `render.yaml`, `TokoCatJavaApp/`, dan `db_toko_cat.sql`) ke repository tersebut.

---

## Langkah 3 — Deploy Backend Java + Web ke Render (Gratis)
1. Buka **https://render.com** → login dengan GitHub.
2. Klik **New +** → **Web Service** (atau **Blueprint** jika ingin otomatis membaca `render.yaml`).
3. Pilih repository GitHub Anda:
   - **Language / Runtime:** `Docker`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/api/health`
4. Di bagian **Environment Variables**, tambahkan:
   - `DB_HOST` = *(host dari Aiven)*
   - `DB_PORT` = *(port dari Aiven)*
   - `DB_NAME` = `db_toko_cat` *(atau nama database aktif di Aiven)*
   - `DB_USER` = `avnadmin`
   - `DB_PASS` = *(password dari Aiven)*
   - `DB_SSL` = `true`
   - `ADMIN_ID` = `admin`
   - `ADMIN_PW` = `12345` *(boleh diganti agar lebih aman)*
5. Klik **Create Web Service**. Render akan otomatis mem-build `Dockerfile` dan menjalankan web di URL seperti `https://tokocat-kelompok1.onrender.com`.

---

## Langkah 4 — Aktifkan Penjaga Online 24 Jam (UptimeRobot)
Render Free akan tidur otomatis jika tidak ada pengunjung selama 15 menit. Agar selalu aktif 24 jam:
1. Daftar gratis di **https://uptimerobot.com**.
2. Klik **Add New Monitor** → pilih **HTTP(s)**.
3. **URL:** `https://<nama-app-anda>.onrender.com/api/health`
4. **Monitoring Interval:** `5 minutes` → **Create Monitor**.
   Server akan menerima ping tiap 5 menit sehingga website tidak pernah tertidur saat dibuka pengguna/dosen.

---

## Langkah 5 (Opsional) — Pasang Custom Domain Sendiri
Jika ingin memakai domain sendiri (misal `tokocat1.my.id`):
1. Di **Render Dashboard** → buka service Anda → **Settings** → **Custom Domains** → **Add Custom Domain**.
2. Di penyedia domain Anda (DomaiNesia / Cloudflare / Namecheap), tambahkan record DNS sesuai petunjuk Render:
   - Untuk subdomain (`www.tokocat1.my.id`) atau via Cloudflare CNAME flattening: buat **CNAME** mengarah ke `<nama-app-anda>.onrender.com`.
3. Render otomatis menerbitkan sertifikat **SSL HTTPS** gratis dalam beberapa menit.

---

## Catatan Menjalankan di Laptop (XAMPP Lokal)
Perubahan ini tetap kompatibel 100% dengan XAMPP di laptop: tanpa setting environment variable apa pun, aplikasi tetap otomatis terhubung ke `localhost:3306` (`db_toko_cat`, user `root`, tanpa password) pada port `8080`.
