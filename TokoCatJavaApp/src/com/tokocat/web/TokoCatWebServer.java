package com.tokocat.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tokocat.config.KoneksiDB;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Web Server HTTP (Java) untuk melayani Portal User & Portal Admin berbasis JS
 * serta REST API yang terhubung langsung ke MySQL db_toko_cat.
 */
public class TokoCatWebServer {

    private static final int PORT = resolvePort();
    private static final Path WEB_ROOT = resolveWebRoot();
    private static final Path UPLOAD_DIR = WEB_ROOT.resolve("assets").resolve("uploads");
    private static final String ADMIN_ID = envOr("ADMIN_ID", "admin");
    private static final String ADMIN_PW = envOr("ADMIN_PW", "12345");
    private static final Set<String> ADMIN_TOKENS = ConcurrentHashMap.newKeySet();

    private static int resolvePort() {
        String p = System.getenv("PORT");
        if (p != null && !p.isBlank()) {
            try {
                return Integer.parseInt(p.trim());
            } catch (NumberFormatException ignored) {}
        }
        return 8080;
    }

    private static String envOr(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static Path resolveWebRoot() {
        Path direct = Paths.get("web").toAbsolutePath().normalize();
        if (Files.exists(direct) && Files.isDirectory(direct)) {
            return direct;
        }
        Path nested = Paths.get("TokoCatJavaApp", "web").toAbsolutePath().normalize();
        if (Files.exists(nested) && Files.isDirectory(nested)) {
            return nested;
        }
        return direct;
    }

    public static void main(String[] args) throws IOException {
        ensureSetup();
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", PORT), 0);
        server.createContext("/api/", TokoCatWebServer::handleApi);
        server.createContext("/", TokoCatWebServer::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("TokoCat Web Server berjalan di http://localhost:" + PORT);
        System.out.println("Portal Pelanggan : http://localhost:" + PORT + "/");
        System.out.println("Portal Admin     : http://localhost:" + PORT + "/admin");
    }

    private static void ensureSetup() {
        try {
            Files.createDirectories(UPLOAD_DIR);
        } catch (IOException e) {
            System.err.println("Gagal menyiapkan folder upload: " + e.getMessage());
        }

        try (Connection conn = KoneksiDB.openConnection()) {
            ensureColumn(conn, "master_cat", "foto_url", "VARCHAR(255) NULL");
            ensureColumn(conn, "master_cat", "bg_color", "VARCHAR(20) NULL");
            ensureColumn(conn, "transaksi_retur", "total_harga", "DECIMAL(14,2) NOT NULL DEFAULT 0.00 AFTER jumlah_retur");
            dropColumnIfExists(conn, "master_pelanggan", "kode_pelanggan");
            dropColumnIfExists(conn, "master_supplier", "kode_supplier");
            dropColumnIfExists(conn, "transaksi_penjualan", "no_faktur");
            dropColumnIfExists(conn, "transaksi_pembelian", "no_po");
            dropColumnIfExists(conn, "transaksi_retur", "no_retur");
            ensureViews(conn);
        } catch (SQLException e) {
            System.err.println("Peringatan setup skema database: " + e.getMessage());
        }
    }

    private static void dropColumnIfExists(Connection conn, String table, String col) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        boolean hasCol = false;
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, table);
            ps.setString(2, col);
            try (ResultSet rs = ps.executeQuery()) {
                hasCol = rs.next() && rs.getInt(1) > 0;
            }
        }
        if (hasCol) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("ALTER TABLE " + table + " DROP COLUMN " + col);
                System.out.println("Kolom " + col + " dihapus dari tabel " + table + ".");
            }
        }
    }

    private static void ensureViews(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("""
                CREATE OR REPLACE VIEW laporan_penjualan_harian AS
                SELECT tp.id_penjualan, tp.tanggal_penjualan, mp.nama_pelanggan, mp.jenis_pelanggan,
                       mc.kode_cat, mc.nama_cat, mc.merek, mc.warna, mc.ukuran_kemasan,
                       tp.jumlah, mc.harga_beli, tp.harga_satuan AS harga_jual, tp.total_bayar,
                       ((tp.harga_satuan - mc.harga_beli) * tp.jumlah) AS keuntungan,
                       tp.metode_pembayaran, tp.status_pembayaran
                FROM transaksi_penjualan tp
                JOIN master_pelanggan mp ON tp.id_pelanggan = mp.id_pelanggan
                JOIN master_cat mc ON tp.id_cat = mc.id_cat
                ORDER BY tp.tanggal_penjualan DESC, tp.id_penjualan DESC
                """);
            st.executeUpdate("""
                CREATE OR REPLACE VIEW laporan_pembelian_supplier AS
                SELECT tb.id_pembelian, tb.tanggal_pembelian, ms.nama_supplier, ms.kontak_person,
                       mc.kode_cat, mc.nama_cat, mc.merek,
                       tb.jumlah_masuk, tb.harga_beli_satuan, tb.total_harga, tb.status_penerimaan
                FROM transaksi_pembelian tb
                JOIN master_supplier ms ON tb.id_supplier = ms.id_supplier
                JOIN master_cat mc ON tb.id_cat = mc.id_cat
                ORDER BY tb.tanggal_pembelian DESC, tb.id_pembelian DESC
                """);
            st.executeUpdate("""
                CREATE OR REPLACE VIEW laporan_keuntungan AS
                SELECT tp.id_penjualan, tp.tanggal_penjualan, mc.kode_cat, mc.nama_cat, mc.merek,
                       tp.jumlah, mc.harga_beli, tp.harga_satuan AS harga_jual,
                       (mc.harga_beli * tp.jumlah) AS total_modal,
                       tp.total_bayar AS total_pendapatan,
                       (tp.total_bayar - (mc.harga_beli * tp.jumlah)) AS keuntungan_bersih,
                       tp.status_pembayaran
                FROM transaksi_penjualan tp
                JOIN master_cat mc ON tp.id_cat = mc.id_cat
                ORDER BY tp.tanggal_penjualan DESC, tp.id_penjualan DESC
                """);
        }
    }

    private static void ensureColumn(Connection conn, String table, String col, String def) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        boolean hasCol = false;
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, table);
            ps.setString(2, col);
            try (ResultSet rs = ps.executeQuery()) {
                hasCol = rs.next() && rs.getInt(1) > 0;
            }
        }
        if (!hasCol) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + col + " " + def);
                System.out.println("Kolom " + col + " ditambahkan ke tabel " + table + ".");
            }
        }
    }

    private static void handleStatic(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if (reqPath.equals("/") || reqPath.isEmpty()) {
            reqPath = "/index.html";
        } else if (reqPath.equals("/admin") || reqPath.equals("/admin/")) {
            reqPath = "/admin.html";
        }

        Path target = WEB_ROOT.resolve(reqPath.substring(1)).normalize();
        if (!target.startsWith(WEB_ROOT) || !Files.exists(target) || Files.isDirectory(target)) {
            byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(notFound);
            }
            return;
        }

        String contentType = getMimeType(target.getFileName().toString());
        byte[] bytes = Files.readAllBytes(target);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String getMimeType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".webp")) return "image/webp";
        return "application/octet-stream";
    }

    private static void handleApi(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, X-Admin-Token");

        String method = ex.getRequestMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            ex.sendResponseHeaders(204, -1);
            return;
        }

        String path = ex.getRequestURI().getPath();
        String query = ex.getRequestURI().getQuery();

        try {
            if (path.equals("/api/health") && "GET".equals(method)) {
                sendJson(ex, 200, Map.of("ok", true, "status", "UP"));
            } else if (path.startsWith("/api/admin/")) {
                routeAdminAuth(ex, method, path);
            } else if (path.equals("/api/upload")) {
                if (!requireAdmin(ex)) return;
                routeUpload(ex, method);
            } else if (path.equals("/api/cat") || path.startsWith("/api/cat/")) {
                if (!"GET".equals(method) && !requireAdmin(ex)) return;
                routeCat(ex, method, path, query);
            } else if (path.equals("/api/pelanggan") || path.startsWith("/api/pelanggan/")) {
                if (("PUT".equals(method) || "DELETE".equals(method)) && !requireAdmin(ex)) return;
                routePelanggan(ex, method, path, query);
            } else if (path.equals("/api/supplier") || path.startsWith("/api/supplier/")) {
                if (!requireAdmin(ex)) return;
                routeSupplier(ex, method, path, query);
            } else if (path.equals("/api/penjualan") || path.startsWith("/api/penjualan/")) {
                String idPlg = getQueryParam(query, "id_pelanggan");
                String nama = getQueryParam(query, "nama");
                boolean hasCustomerFilter = (idPlg != null && !idPlg.isBlank()) || (nama != null && !nama.isBlank());
                if ((("GET".equals(method) && !hasCustomerFilter) || "PUT".equals(method) || "DELETE".equals(method)) && !requireAdmin(ex)) return;
                routePenjualan(ex, method, path, query);
            } else if (path.equals("/api/pembelian") || path.startsWith("/api/pembelian/")) {
                if (!requireAdmin(ex)) return;
                routePembelian(ex, method, path);
            } else if (path.equals("/api/retur") || path.startsWith("/api/retur/")) {
                String idPlg = getQueryParam(query, "id_pelanggan");
                String nama = getQueryParam(query, "nama");
                boolean hasCustomerFilter = (idPlg != null && !idPlg.isBlank()) || (nama != null && !nama.isBlank());
                if ((("GET".equals(method) && !hasCustomerFilter) || "PUT".equals(method)) && !requireAdmin(ex)) return;
                routeRetur(ex, method, path, query);
            } else if (path.startsWith("/api/laporan/")) {
                if (!requireAdmin(ex)) return;
                routeLaporan(ex, method, path, query);
            } else {
                sendError(ex, 404, "Endpoint tidak ditemukan");
            }
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Format angka atau ID tidak valid");
        } catch (SQLIntegrityConstraintViolationException e) {
            sendError(ex, 400, "Data bentrok atau duplikat dengan catatan yang sudah ada");
        } catch (SQLException e) {
            e.printStackTrace();
            sendError(ex, 400, "Database error: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(ex, 500, "Server error: " + e.getMessage());
        }
    }

    // =========================================================================
    // ADMIN AUTHENTICATION
    // =========================================================================
    private static void routeAdminAuth(HttpExchange ex, String method, String path) throws IOException {
        if ("POST".equals(method) && "/api/admin/login".equals(path)) {
            Map<String, String> body = readJsonBody(ex);
            String id = body.getOrDefault("id", "").trim();
            String pw = body.getOrDefault("password", "");
            if (ADMIN_ID.equals(id) && ADMIN_PW.equals(pw)) {
                String token = UUID.randomUUID().toString();
                ADMIN_TOKENS.add(token);
                sendJson(ex, 200, Map.of("ok", true, "token", token, "admin", ADMIN_ID));
            } else {
                sendError(ex, 401, "ID Admin atau Password salah!");
            }
        } else if ("GET".equals(method) && "/api/admin/session".equals(path)) {
            String token = ex.getRequestHeaders().getFirst("X-Admin-Token");
            boolean valid = token != null && ADMIN_TOKENS.contains(token);
            if (valid) {
                sendJson(ex, 200, Map.of("ok", true, "admin", ADMIN_ID));
            } else {
                sendError(ex, 401, "Sesi admin tidak valid atau sudah berakhir");
            }
        } else if ("POST".equals(method) && "/api/admin/logout".equals(path)) {
            String token = ex.getRequestHeaders().getFirst("X-Admin-Token");
            if (token != null) ADMIN_TOKENS.remove(token);
            sendJson(ex, 200, Map.of("ok", true));
        } else {
            sendError(ex, 404, "Endpoint auth tidak ditemukan");
        }
    }

    private static boolean requireAdmin(HttpExchange ex) throws IOException {
        String token = ex.getRequestHeaders().getFirst("X-Admin-Token");
        if (token != null && ADMIN_TOKENS.contains(token)) {
            return true;
        }
        sendError(ex, 401, "Silakan login sebagai admin terlebih dahulu");
        return false;
    }

    // =========================================================================
    // UPLOAD FOTO PRODUK CAT
    // =========================================================================
    private static void routeUpload(HttpExchange ex, String method) throws IOException {
        if (!"POST".equals(method)) {
            sendError(ex, 405, "Method tidak didukung");
            return;
        }
        Map<String, String> body = readJsonBody(ex);
        String dataUrl = body.get("dataUrl");
        if (dataUrl == null || !dataUrl.contains(",")) {
            sendError(ex, 400, "Data gambar tidak valid");
            return;
        }
        String[] parts = dataUrl.split(",", 2);
        String header = parts[0].toLowerCase();
        String ext = ".jpg";
        if (header.contains("png")) ext = ".png";
        else if (header.contains("webp")) ext = ".webp";
        else if (header.contains("gif")) ext = ".gif";

        byte[] imgBytes = Base64.getDecoder().decode(parts[1]);
        if (imgBytes.length > 8 * 1024 * 1024) {
            sendError(ex, 400, "Ukuran foto maksimal 8 MB");
            return;
        }
        Files.createDirectories(UPLOAD_DIR);
        String outName = "img-" + UUID.randomUUID().toString().substring(0, 12) + ext;
        Files.write(UPLOAD_DIR.resolve(outName), imgBytes);
        sendJson(ex, 201, Map.of("ok", true, "url", "/assets/uploads/" + outName));
    }

    // =========================================================================
    // MASTER CAT
    // =========================================================================
    private static void routeCat(HttpExchange ex, String method, String path, String query) throws Exception {
        Integer id = extractId(path, "/api/cat/");
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                String sql = "SELECT * FROM master_cat ORDER BY id_cat ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                    sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                String namaCat = (body.getOrDefault("nama_cat", "")).trim();
                if (namaCat.isEmpty()) {
                    sendError(ex, 400, "Nama produk cat wajib diisi");
                    return;
                }
                BigDecimal hargaBeli = new BigDecimal(body.getOrDefault("harga_beli", "0"));
                BigDecimal hargaJual = new BigDecimal(body.getOrDefault("harga_jual", "0"));
                int stokAwal = Integer.parseInt(body.getOrDefault("stok", "0"));
                if (hargaBeli.compareTo(BigDecimal.ZERO) < 0 || hargaJual.compareTo(BigDecimal.ZERO) < 0 || stokAwal < 0) {
                    sendError(ex, 400, "Harga beli, harga jual, dan stok tidak boleh negatif");
                    return;
                }
                String kode = body.get("kode_cat");
                conn.setAutoCommit(false);
                try {
                    if (kode == null || kode.isBlank()) {
                        kode = nextCode(conn, "master_cat", "kode_cat", "CAT-");
                    }
                    int newId = nextAvailableId(conn, "master_cat", "id_cat");
                    String sql = "INSERT INTO master_cat (id_cat, kode_cat, nama_cat, merek, jenis_cat, warna, ukuran_kemasan, harga_beli, harga_jual, stok, satuan, foto_url, bg_color) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, newId);
                        ps.setString(2, kode);
                        ps.setString(3, namaCat);
                        ps.setString(4, body.get("merek"));
                        ps.setString(5, body.get("jenis_cat"));
                        ps.setString(6, body.get("warna"));
                        ps.setString(7, body.get("ukuran_kemasan"));
                        ps.setBigDecimal(8, hargaBeli);
                        ps.setBigDecimal(9, hargaJual);
                        ps.setInt(10, stokAwal);
                        ps.setString(11, body.getOrDefault("satuan", "Kaleng"));
                        String fotoUrl = body.get("foto_url");
                        ps.setString(12, (fotoUrl != null && !fotoUrl.isBlank()) ? fotoUrl : null);
                        String bgColor = body.get("bg_color");
                        ps.setString(13, (bgColor != null && !bgColor.isBlank()) ? bgColor : null);
                        ps.executeUpdate();
                    }
                    conn.commit();
                    sendJson(ex, 201, Map.of("ok", true, "id_cat", newId, "kode_cat", kode));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && id != null) {
                Map<String, String> body = readJsonBody(ex);
                String namaCat = (body.getOrDefault("nama_cat", "")).trim();
                if (namaCat.isEmpty()) {
                    sendError(ex, 400, "Nama produk cat wajib diisi");
                    return;
                }
                BigDecimal hargaBeli = new BigDecimal(body.get("harga_beli"));
                BigDecimal hargaJual = new BigDecimal(body.get("harga_jual"));
                int stokBaru = Integer.parseInt(body.get("stok"));
                if (hargaBeli.compareTo(BigDecimal.ZERO) < 0 || hargaJual.compareTo(BigDecimal.ZERO) < 0 || stokBaru < 0) {
                    sendError(ex, 400, "Harga beli, harga jual, dan stok tidak boleh negatif");
                    return;
                }
                String sql = "UPDATE master_cat SET kode_cat=?, nama_cat=?, merek=?, jenis_cat=?, warna=?, ukuran_kemasan=?, harga_beli=?, harga_jual=?, stok=?, satuan=?, foto_url=?, bg_color=? WHERE id_cat=?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, body.get("kode_cat"));
                    ps.setString(2, namaCat);
                    ps.setString(3, body.get("merek"));
                    ps.setString(4, body.get("jenis_cat"));
                    ps.setString(5, body.get("warna"));
                    ps.setString(6, body.get("ukuran_kemasan"));
                    ps.setBigDecimal(7, hargaBeli);
                    ps.setBigDecimal(8, hargaJual);
                    ps.setInt(9, stokBaru);
                    ps.setString(10, body.get("satuan"));
                    String fotoUrl = body.get("foto_url");
                    ps.setString(11, (fotoUrl != null && !fotoUrl.isBlank()) ? fotoUrl : null);
                    String bgColor = body.get("bg_color");
                    ps.setString(12, (bgColor != null && !bgColor.isBlank()) ? bgColor : null);
                    ps.setInt(13, id);
                    ps.executeUpdate();
                    sendJson(ex, 200, Map.of("ok", true));
                }
            } else if ("DELETE".equals(method) && id != null) {
                boolean force = "true".equalsIgnoreCase(getQueryParam(query, "force"));
                int cntJual = countRefs(conn, "SELECT COUNT(*) FROM transaksi_penjualan WHERE id_cat=?", id);
                int cntBeli = countRefs(conn, "SELECT COUNT(*) FROM transaksi_pembelian WHERE id_cat=?", id);
                int cntRetur = countRefs(conn, "SELECT COUNT(*) FROM transaksi_retur WHERE id_cat=?", id);
                if (!force && (cntJual > 0 || cntBeli > 0 || cntRetur > 0)) {
                    sendJson(ex, 409, Map.of(
                        "ok", false,
                        "requiresForce", true,
                        "error", String.format("Produk cat ini terhubung ke %d penjualan, %d pembelian, dan %d retur. Hapus beserta riwayat transaksinya?", cntJual, cntBeli, cntRetur)
                    ));
                    return;
                }
                deleteInTransaction(conn, id,
                    "DELETE FROM transaksi_retur WHERE id_cat=? OR id_penjualan IN (SELECT id_penjualan FROM transaksi_penjualan WHERE id_cat=?)",
                    "DELETE FROM transaksi_penjualan WHERE id_cat=?",
                    "DELETE FROM transaksi_pembelian WHERE id_cat=?",
                    "DELETE FROM master_cat WHERE id_cat=?"
                );
                syncAutoIncrement(conn, "transaksi_retur");
                syncAutoIncrement(conn, "transaksi_penjualan");
                syncAutoIncrement(conn, "transaksi_pembelian");
                syncAutoIncrement(conn, "master_cat");
                sendJson(ex, 200, Map.of("ok", true));
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // MASTER PELANGGAN
    // =========================================================================
    private static void routePelanggan(HttpExchange ex, String method, String path, String query) throws Exception {
        Integer id = extractId(path, "/api/pelanggan/");
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM master_pelanggan ORDER BY id_pelanggan ASC");
                     ResultSet rs = ps.executeQuery()) {
                    sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                conn.setAutoCommit(false);
                try {
                    int newId = nextAvailableId(conn, "master_pelanggan", "id_pelanggan");
                    String sql = "INSERT INTO master_pelanggan (id_pelanggan, nama_pelanggan, jenis_pelanggan, no_telepon, alamat) VALUES (?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, newId);
                        ps.setString(2, body.get("nama_pelanggan"));
                        ps.setString(3, body.getOrDefault("jenis_pelanggan", "Umum"));
                        ps.setString(4, body.get("no_telepon"));
                        ps.setString(5, body.get("alamat"));
                        ps.executeUpdate();
                    }
                    conn.commit();
                    sendJson(ex, 201, Map.of("ok", true, "id_pelanggan", newId));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && id != null) {
                Map<String, String> body = readJsonBody(ex);
                String sql = "UPDATE master_pelanggan SET nama_pelanggan=?, jenis_pelanggan=?, no_telepon=?, alamat=? WHERE id_pelanggan=?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, body.get("nama_pelanggan"));
                    ps.setString(2, body.get("jenis_pelanggan"));
                    ps.setString(3, body.get("no_telepon"));
                    ps.setString(4, body.get("alamat"));
                    ps.setInt(5, id);
                    ps.executeUpdate();
                    sendJson(ex, 200, Map.of("ok", true));
                }
            } else if ("DELETE".equals(method) && id != null) {
                boolean force = "true".equalsIgnoreCase(getQueryParam(query, "force"));
                int cntJual = countRefs(conn, "SELECT COUNT(*) FROM transaksi_penjualan WHERE id_pelanggan=?", id);
                int cntRetur = countRefs(conn, "SELECT COUNT(*) FROM transaksi_retur WHERE id_pelanggan=?", id);
                if (!force && (cntJual > 0 || cntRetur > 0)) {
                    sendJson(ex, 409, Map.of(
                        "ok", false,
                        "requiresForce", true,
                        "error", String.format("Pelanggan ini memiliki %d penjualan dan %d retur. Hapus beserta riwayat transaksinya?", cntJual, cntRetur)
                    ));
                    return;
                }
                deleteInTransaction(conn, id,
                    "DELETE FROM transaksi_retur WHERE id_pelanggan=? OR id_penjualan IN (SELECT id_penjualan FROM transaksi_penjualan WHERE id_pelanggan=?)",
                    "DELETE FROM transaksi_penjualan WHERE id_pelanggan=?",
                    "DELETE FROM master_pelanggan WHERE id_pelanggan=?"
                );
                syncAutoIncrement(conn, "transaksi_retur");
                syncAutoIncrement(conn, "transaksi_penjualan");
                syncAutoIncrement(conn, "master_pelanggan");
                sendJson(ex, 200, Map.of("ok", true));
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // MASTER SUPPLIER
    // =========================================================================
    private static void routeSupplier(HttpExchange ex, String method, String path, String query) throws Exception {
        Integer id = extractId(path, "/api/supplier/");
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM master_supplier ORDER BY id_supplier ASC");
                     ResultSet rs = ps.executeQuery()) {
                    sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                conn.setAutoCommit(false);
                try {
                    int newId = nextAvailableId(conn, "master_supplier", "id_supplier");
                    String sql = "INSERT INTO master_supplier (id_supplier, nama_supplier, kontak_person, no_telepon, alamat) VALUES (?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, newId);
                        ps.setString(2, body.get("nama_supplier"));
                        ps.setString(3, body.get("kontak_person"));
                        ps.setString(4, body.get("no_telepon"));
                        ps.setString(5, body.get("alamat"));
                        ps.executeUpdate();
                    }
                    conn.commit();
                    sendJson(ex, 201, Map.of("ok", true, "id_supplier", newId));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && id != null) {
                Map<String, String> body = readJsonBody(ex);
                String sql = "UPDATE master_supplier SET nama_supplier=?, kontak_person=?, no_telepon=?, alamat=? WHERE id_supplier=?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, body.get("nama_supplier"));
                    ps.setString(2, body.get("kontak_person"));
                    ps.setString(3, body.get("no_telepon"));
                    ps.setString(4, body.get("alamat"));
                    ps.setInt(5, id);
                    ps.executeUpdate();
                    sendJson(ex, 200, Map.of("ok", true));
                }
            } else if ("DELETE".equals(method) && id != null) {
                boolean force = "true".equalsIgnoreCase(getQueryParam(query, "force"));
                int cntBeli = countRefs(conn, "SELECT COUNT(*) FROM transaksi_pembelian WHERE id_supplier=?", id);
                if (!force && cntBeli > 0) {
                    sendJson(ex, 409, Map.of(
                        "ok", false,
                        "requiresForce", true,
                        "error", String.format("Supplier ini terhubung ke %d transaksi pembelian. Hapus beserta riwayat pembeliannya?", cntBeli)
                    ));
                    return;
                }
                deleteInTransaction(conn, id,
                    "DELETE FROM transaksi_pembelian WHERE id_supplier=?",
                    "DELETE FROM master_supplier WHERE id_supplier=?"
                );
                syncAutoIncrement(conn, "transaksi_pembelian");
                syncAutoIncrement(conn, "master_supplier");
                sendJson(ex, 200, Map.of("ok", true));
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // TRANSAKSI PENJUALAN
    // =========================================================================
    private static void routePenjualan(HttpExchange ex, String method, String path, String query) throws Exception {
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                String idPelangganParam = getQueryParam(query, "id_pelanggan");
                String namaParam = getQueryParam(query, "nama");
                String jenisParam = getQueryParam(query, "jenis");
                StringBuilder whereClause = new StringBuilder("WHERE 1=1 ");
                List<Object> params = new ArrayList<>();
                if (idPelangganParam != null && !idPelangganParam.isBlank()) {
                    whereClause.append("AND tp.id_pelanggan = ? ");
                    params.add(Integer.parseInt(idPelangganParam));
                }
                if (namaParam != null && !namaParam.isBlank()) {
                    whereClause.append("AND LOWER(mp.nama_pelanggan) LIKE LOWER(?) ");
                    params.add("%" + namaParam.trim() + "%");
                }
                if (jenisParam != null && !jenisParam.isBlank()) {
                    whereClause.append("AND mp.jenis_pelanggan = ? ");
                    params.add(jenisParam.trim());
                }
                String sql = """
                    SELECT tp.*, mp.nama_pelanggan, mp.jenis_pelanggan,
                           mc.kode_cat, mc.nama_cat, mc.merek, mc.warna, mc.ukuran_kemasan, mc.satuan
                    FROM transaksi_penjualan tp
                    JOIN master_pelanggan mp ON tp.id_pelanggan = mp.id_pelanggan
                    JOIN master_cat mc ON tp.id_cat = mc.id_cat
                    """ + whereClause + """
                    ORDER BY tp.tanggal_penjualan DESC, tp.id_penjualan DESC
                    """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (int i = 0; i < params.size(); i++) {
                        ps.setObject(i + 1, params.get(i));
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                    }
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                String rawIdPlg = body.get("id_pelanggan");
                List<Map<String, String>> rawItems = JsonUtil.parseObjectArray(body.get("items"));
                if (rawItems.isEmpty() && body.get("id_cat") != null) {
                    Map<String, String> single = new LinkedHashMap<>();
                    single.put("id_cat", body.get("id_cat"));
                    single.put("jumlah", body.getOrDefault("jumlah", "1"));
                    if (body.get("warna") != null) single.put("warna", body.get("warna"));
                    rawItems.add(single);
                }
                if (rawItems.isEmpty()) {
                    sendError(ex, 400, "Pilih minimal 1 produk cat untuk transaksi");
                    return;
                }

                String metode = body.getOrDefault("metode_pembayaran", "Tunai");
                String status = body.getOrDefault("status_pembayaran", "Kredit".equals(metode) ? "Belum Lunas" : "Lunas");
                String keteranganInput = body.getOrDefault("keterangan", "").trim();
                String orderTag = body.getOrDefault("order_ref", "").trim();
                if (orderTag.isEmpty() && rawItems.size() > 1) {
                    orderTag = "ORD-" + (System.currentTimeMillis() % 1000000);
                }

                conn.setAutoCommit(false);
                try {
                    int idPelanggan;
                    if (rawIdPlg != null && !rawIdPlg.isBlank()) {
                        idPelanggan = Integer.parseInt(rawIdPlg);
                    } else {
                        String namaPlg = body.get("nama_pelanggan");
                        if (namaPlg == null || namaPlg.isBlank()) {
                            conn.rollback();
                            sendError(ex, 400, "Pilih pelanggan atau isi nama pelanggan baru");
                            return;
                        }
                        idPelanggan = nextAvailableId(conn, "master_pelanggan", "id_pelanggan");
                        String insPlg = "INSERT INTO master_pelanggan (id_pelanggan, nama_pelanggan, jenis_pelanggan, no_telepon, alamat) VALUES (?, ?, ?, ?, ?)";
                        try (PreparedStatement psPlg = conn.prepareStatement(insPlg)) {
                            psPlg.setInt(1, idPelanggan);
                            psPlg.setString(2, namaPlg);
                            psPlg.setString(3, body.getOrDefault("jenis_pelanggan", "Umum"));
                            psPlg.setString(4, body.getOrDefault("no_telepon", "-"));
                            psPlg.setString(5, body.getOrDefault("alamat", "-"));
                            psPlg.executeUpdate();
                        }
                    }

                    Map<Integer, Integer> qtyPerCat = new LinkedHashMap<>();
                    List<int[]> parsedLines = new ArrayList<>();
                    List<String> parsedColors = new ArrayList<>();
                    for (Map<String, String> item : rawItems) {
                        int idCatItem = Integer.parseInt(item.get("id_cat"));
                        int jmlItem = Integer.parseInt(item.getOrDefault("jumlah", "0"));
                        if (jmlItem <= 0) {
                            conn.rollback();
                            sendError(ex, 400, "Jumlah pembelian setiap item harus lebih dari 0");
                            return;
                        }
                        qtyPerCat.merge(idCatItem, jmlItem, Integer::sum);
                        parsedLines.add(new int[]{idCatItem, jmlItem});
                        parsedColors.add(item.getOrDefault("warna", ""));
                    }

                    Map<Integer, String> catDefaultColors = new LinkedHashMap<>();
                    Map<Integer, BigDecimal> catHargaJual = new LinkedHashMap<>();
                    for (Map.Entry<Integer, Integer> entry : qtyPerCat.entrySet()) {
                        int idCatKey = entry.getKey();
                        int reqTotalQty = entry.getValue();
                        try (PreparedStatement psCheck = conn.prepareStatement("SELECT nama_cat, warna, harga_jual, stok FROM master_cat WHERE id_cat=? FOR UPDATE")) {
                            psCheck.setInt(1, idCatKey);
                            try (ResultSet rs = psCheck.executeQuery()) {
                                if (!rs.next()) {
                                    conn.rollback();
                                    sendError(ex, 404, "Produk cat (ID " + idCatKey + ") tidak ditemukan");
                                    return;
                                }
                                int stokTersedia = rs.getInt("stok");
                                String namaCat = rs.getString("nama_cat");
                                if (stokTersedia < reqTotalQty) {
                                    conn.rollback();
                                    sendError(ex, 400, "Stok " + namaCat + " tidak mencukupi (tersedia: " + stokTersedia + ", diminta: " + reqTotalQty + ")");
                                    return;
                                }
                                catDefaultColors.put(idCatKey, rs.getString("warna"));
                                catHargaJual.put(idCatKey, rs.getBigDecimal("harga_jual"));
                            }
                        }
                    }

                    List<Integer> insertedIds = new ArrayList<>();
                    int grandQty = 0;
                    BigDecimal grandTotal = BigDecimal.ZERO;
                    String insertSql = "INSERT INTO transaksi_penjualan (id_penjualan, tanggal_penjualan, id_pelanggan, id_cat, jumlah, harga_satuan, total_bayar, metode_pembayaran, status_pembayaran, keterangan) VALUES (?, NOW(), ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                        for (int idx = 0; idx < parsedLines.size(); idx++) {
                            int nextPjId = nextAvailableId(conn, "transaksi_penjualan", "id_penjualan");
                            int idCatItem = parsedLines.get(idx)[0];
                            int jmlItem = parsedLines.get(idx)[1];
                            String color = parsedColors.get(idx);
                            if (color == null || color.isBlank()) color = catDefaultColors.get(idCatItem);
                            BigDecimal hj = catHargaJual.get(idCatItem);
                            BigDecimal sub = hj.multiply(BigDecimal.valueOf(jmlItem));
                            grandQty += jmlItem;
                            grandTotal = grandTotal.add(sub);

                            String lineKet = "Warna: " + color;
                            if (!keteranganInput.isEmpty()) lineKet = keteranganInput + " · " + lineKet;
                            if (!orderTag.isEmpty() && !lineKet.contains("[" + orderTag + "]")) lineKet = lineKet + " [" + orderTag + "]";
                            if (lineKet.length() > 250) lineKet = lineKet.substring(0, 247) + "...";

                            psIns.setInt(1, nextPjId);
                            psIns.setInt(2, idPelanggan);
                            psIns.setInt(3, idCatItem);
                            psIns.setInt(4, jmlItem);
                            psIns.setBigDecimal(5, hj);
                            psIns.setBigDecimal(6, sub);
                            psIns.setString(7, metode);
                            psIns.setString(8, status);
                            psIns.setString(9, lineKet);
                            psIns.executeUpdate();
                            insertedIds.add(nextPjId);
                        }
                    }

                    try (PreparedStatement psUpd = conn.prepareStatement("UPDATE master_cat SET stok = stok - ? WHERE id_cat = ?")) {
                        for (Map.Entry<Integer, Integer> entry : qtyPerCat.entrySet()) {
                            psUpd.setInt(1, entry.getValue());
                            psUpd.setInt(2, entry.getKey());
                            psUpd.addBatch();
                        }
                        psUpd.executeBatch();
                    }

                    conn.commit();
                    int firstId = insertedIds.isEmpty() ? 0 : insertedIds.get(0);
                    sendJson(ex, 201, Map.of(
                        "ok", true,
                        "id_penjualan", firstId,
                        "ids", insertedIds,
                        "id_pelanggan", idPelanggan,
                        "total_bayar", grandTotal,
                        "jumlah", grandQty
                    ));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && path.endsWith("/status")) {
                String clean = path.substring("/api/penjualan/".length(), path.length() - "/status".length());
                List<Integer> targetIds = parseTargetIds(clean, getQueryParam(query, "ids"));
                Map<String, String> body = readJsonBody(ex);
                String newStatus = body.get("status_pembayaran");
                for (int tid : targetIds) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE transaksi_penjualan SET status_pembayaran=? WHERE id_penjualan=?")) {
                        ps.setString(1, newStatus);
                        ps.setInt(2, tid);
                        ps.executeUpdate();
                    }
                }
                sendJson(ex, 200, Map.of("ok", true));
            } else if ("DELETE".equals(method)) {
                String clean = path.startsWith("/api/penjualan/") ? path.substring("/api/penjualan/".length()) : "";
                List<Integer> targetIds;
                try {
                    targetIds = parseTargetIds(clean, getQueryParam(query, "ids"));
                } catch (NumberFormatException nfe) {
                    targetIds = java.util.Collections.emptyList();
                }
                if (targetIds.isEmpty()) {
                    sendError(ex, 400, "ID penjualan tidak valid");
                    return;
                }
                boolean force = "true".equalsIgnoreCase(getQueryParam(query, "force"));
                String placeholders = String.join(",", java.util.Collections.nCopies(targetIds.size(), "?"));
                int cntRetur = 0;
                try (PreparedStatement psCnt = conn.prepareStatement("SELECT COUNT(*) FROM transaksi_retur WHERE id_penjualan IN (" + placeholders + ")")) {
                    for (int i = 0; i < targetIds.size(); i++) psCnt.setInt(i + 1, targetIds.get(i));
                    try (ResultSet rs = psCnt.executeQuery()) {
                        if (rs.next()) cntRetur = rs.getInt(1);
                    }
                }
                if (!force && cntRetur > 0) {
                    sendJson(ex, 409, Map.of(
                        "ok", false,
                        "requiresForce", true,
                        "error", String.format("Penjualan ini terhubung ke %d pengajuan retur. Hapus penjualan beserta data returnya?", cntRetur)
                    ));
                    return;
                }

                conn.setAutoCommit(false);
                try {
                    try (PreparedStatement psSel = conn.prepareStatement("SELECT id_cat, jumlah FROM transaksi_penjualan WHERE id_penjualan IN (" + placeholders + ") FOR UPDATE")) {
                        for (int i = 0; i < targetIds.size(); i++) psSel.setInt(i + 1, targetIds.get(i));
                        try (ResultSet rs = psSel.executeQuery();
                             PreparedStatement psRestore = conn.prepareStatement("UPDATE master_cat SET stok = stok + ? WHERE id_cat = ?")) {
                            while (rs.next()) {
                                psRestore.setInt(1, rs.getInt("jumlah"));
                                psRestore.setInt(2, rs.getInt("id_cat"));
                                psRestore.addBatch();
                            }
                            psRestore.executeBatch();
                        }
                    }
                    try (PreparedStatement psDelRet = conn.prepareStatement("DELETE FROM transaksi_retur WHERE id_penjualan IN (" + placeholders + ")")) {
                        for (int i = 0; i < targetIds.size(); i++) psDelRet.setInt(i + 1, targetIds.get(i));
                        psDelRet.executeUpdate();
                    }
                    try (PreparedStatement psDelPj = conn.prepareStatement("DELETE FROM transaksi_penjualan WHERE id_penjualan IN (" + placeholders + ")")) {
                        for (int i = 0; i < targetIds.size(); i++) psDelPj.setInt(i + 1, targetIds.get(i));
                        psDelPj.executeUpdate();
                    }
                    conn.commit();
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
                syncAutoIncrement(conn, "transaksi_retur");
                syncAutoIncrement(conn, "transaksi_penjualan");
                sendJson(ex, 200, Map.of("ok", true));
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // TRANSAKSI PEMBELIAN (RESTOCK)
    // =========================================================================
    private static void routePembelian(HttpExchange ex, String method, String path) throws Exception {
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                String sql = """
                    SELECT tb.*, ms.nama_supplier, ms.kontak_person,
                           mc.kode_cat, mc.nama_cat, mc.merek, mc.satuan
                    FROM transaksi_pembelian tb
                    JOIN master_supplier ms ON tb.id_supplier = ms.id_supplier
                    JOIN master_cat mc ON tb.id_cat = mc.id_cat
                    ORDER BY tb.tanggal_pembelian DESC, tb.id_pembelian DESC
                    """;
                try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                    sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                int idSupplier = Integer.parseInt(body.get("id_supplier"));
                int idCat = Integer.parseInt(body.get("id_cat"));
                int jumlahMasuk = Integer.parseInt(body.get("jumlah_masuk"));
                BigDecimal hargaBeli = new BigDecimal(body.get("harga_beli_satuan"));
                if (jumlahMasuk <= 0) {
                    sendError(ex, 400, "Jumlah masuk harus lebih dari 0");
                    return;
                }
                if (hargaBeli.compareTo(BigDecimal.ZERO) < 0) {
                    sendError(ex, 400, "Harga beli tidak boleh negatif");
                    return;
                }
                BigDecimal totalHarga = hargaBeli.multiply(BigDecimal.valueOf(jumlahMasuk));
                String status = body.getOrDefault("status_penerimaan", "Diterima");

                conn.setAutoCommit(false);
                try {
                    int newId = nextAvailableId(conn, "transaksi_pembelian", "id_pembelian");
                    String sql = "INSERT INTO transaksi_pembelian (id_pembelian, tanggal_pembelian, id_supplier, id_cat, jumlah_masuk, harga_beli_satuan, total_harga, status_penerimaan) VALUES (?, NOW(), ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, newId);
                        ps.setInt(2, idSupplier);
                        ps.setInt(3, idCat);
                        ps.setInt(4, jumlahMasuk);
                        ps.setBigDecimal(5, hargaBeli);
                        ps.setBigDecimal(6, totalHarga);
                        ps.setString(7, status);
                        ps.executeUpdate();
                    }

                    if ("Diterima".equals(status)) {
                        try (PreparedStatement psUpd = conn.prepareStatement("UPDATE master_cat SET stok = stok + ?, harga_beli = ? WHERE id_cat = ?")) {
                            psUpd.setInt(1, jumlahMasuk);
                            psUpd.setBigDecimal(2, hargaBeli);
                            psUpd.setInt(3, idCat);
                            psUpd.executeUpdate();
                        }
                    }

                    conn.commit();
                    sendJson(ex, 201, Map.of("ok", true, "id_pembelian", newId, "total_harga", totalHarga));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && path.endsWith("/status")) {
                String clean = path.substring("/api/pembelian/".length(), path.length() - "/status".length());
                int id = Integer.parseInt(clean);
                Map<String, String> body = readJsonBody(ex);
                String newStatus = body.get("status_penerimaan");

                conn.setAutoCommit(false);
                try {
                    String oldStatus;
                    int idCat;
                    int jumlahMasuk;
                    BigDecimal hargaBeliSatuan;
                    try (PreparedStatement ps = conn.prepareStatement("SELECT status_penerimaan, id_cat, jumlah_masuk, harga_beli_satuan FROM transaksi_pembelian WHERE id_pembelian=? FOR UPDATE")) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                conn.rollback();
                                sendError(ex, 404, "Transaksi pembelian tidak ditemukan");
                                return;
                            }
                            oldStatus = rs.getString("status_penerimaan");
                            idCat = rs.getInt("id_cat");
                            jumlahMasuk = rs.getInt("jumlah_masuk");
                            hargaBeliSatuan = rs.getBigDecimal("harga_beli_satuan");
                        }
                    }

                    try (PreparedStatement psUpd = conn.prepareStatement("UPDATE transaksi_pembelian SET status_penerimaan=? WHERE id_pembelian=?")) {
                        psUpd.setString(1, newStatus);
                        psUpd.setInt(2, id);
                        psUpd.executeUpdate();
                    }

                    if (!"Diterima".equals(oldStatus) && "Diterima".equals(newStatus)) {
                        try (PreparedStatement psStok = conn.prepareStatement("UPDATE master_cat SET stok = stok + ?, harga_beli = ? WHERE id_cat = ?")) {
                            psStok.setInt(1, jumlahMasuk);
                            psStok.setBigDecimal(2, hargaBeliSatuan);
                            psStok.setInt(3, idCat);
                            psStok.executeUpdate();
                        }
                    } else if ("Diterima".equals(oldStatus) && !"Diterima".equals(newStatus)) {
                        int curStok = 0;
                        try (PreparedStatement psChk = conn.prepareStatement("SELECT stok FROM master_cat WHERE id_cat=? FOR UPDATE")) {
                            psChk.setInt(1, idCat);
                            try (ResultSet rsChk = psChk.executeQuery()) {
                                if (rsChk.next()) curStok = rsChk.getInt("stok");
                            }
                        }
                        if (curStok < jumlahMasuk) {
                            conn.rollback();
                            sendError(ex, 400, "Stok saat ini (" + curStok + ") lebih kecil dari jumlah pembelian (" + jumlahMasuk + "), status tidak dapat dibatalkan");
                            return;
                        }
                        try (PreparedStatement psDeduct = conn.prepareStatement("UPDATE master_cat SET stok = stok - ? WHERE id_cat = ?")) {
                            psDeduct.setInt(1, jumlahMasuk);
                            psDeduct.setInt(2, idCat);
                            psDeduct.executeUpdate();
                        }
                    }

                    conn.commit();
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
                syncAutoIncrement(conn, "transaksi_retur");
                syncAutoIncrement(conn, "transaksi_penjualan");
                sendJson(ex, 200, Map.of("ok", true));
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // TRANSAKSI RETUR
    // =========================================================================
    private static void routeRetur(HttpExchange ex, String method, String path, String query) throws Exception {
        try (Connection conn = KoneksiDB.openConnection()) {
            if ("GET".equals(method)) {
                String idPelangganParam = getQueryParam(query, "id_pelanggan");
                String namaParam = getQueryParam(query, "nama");
                String jenisParam = getQueryParam(query, "jenis");
                StringBuilder whereClause = new StringBuilder("WHERE 1=1 ");
                List<Object> params = new ArrayList<>();
                if (idPelangganParam != null && !idPelangganParam.isBlank()) {
                    whereClause.append("AND tr.id_pelanggan = ? ");
                    params.add(Integer.parseInt(idPelangganParam));
                }
                if (namaParam != null && !namaParam.isBlank()) {
                    whereClause.append("AND LOWER(mp.nama_pelanggan) LIKE LOWER(?) ");
                    params.add("%" + namaParam.trim() + "%");
                }
                if (jenisParam != null && !jenisParam.isBlank()) {
                    whereClause.append("AND mp.jenis_pelanggan = ? ");
                    params.add(jenisParam.trim());
                }
                String sql = """
                    SELECT tr.*, tp.harga_satuan, mp.nama_pelanggan, mp.jenis_pelanggan,
                           mc.kode_cat, mc.nama_cat, mc.merek, mc.warna, mc.satuan
                    FROM transaksi_retur tr
                    JOIN transaksi_penjualan tp ON tr.id_penjualan = tp.id_penjualan
                    JOIN master_pelanggan mp ON tr.id_pelanggan = mp.id_pelanggan
                    JOIN master_cat mc ON tr.id_cat = mc.id_cat
                    """ + whereClause + """
                    ORDER BY tr.tanggal_retur DESC, tr.id_retur DESC
                    """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (int i = 0; i < params.size(); i++) {
                        ps.setObject(i + 1, params.get(i));
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        sendJson(ex, 200, JsonUtil.resultSetToList(rs));
                    }
                }
            } else if ("POST".equals(method)) {
                Map<String, String> body = readJsonBody(ex);
                int idPenjualan = Integer.parseInt(body.get("id_penjualan"));
                int jumlahRetur = Integer.parseInt(body.get("jumlah_retur"));
                String alasan = body.getOrDefault("alasan_retur", "Lainnya");
                String status = body.getOrDefault("status_retur", "Diproses");

                int idPelanggan;
                int idCat;
                int jumlahBeli;
                BigDecimal hargaSatuan;
                try (PreparedStatement ps = conn.prepareStatement("SELECT id_pelanggan, id_cat, jumlah, harga_satuan FROM transaksi_penjualan WHERE id_penjualan=?")) {
                    ps.setInt(1, idPenjualan);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            sendError(ex, 404, "Transaksi penjualan tidak ditemukan");
                            return;
                        }
                        idPelanggan = rs.getInt("id_pelanggan");
                        idCat = rs.getInt("id_cat");
                        jumlahBeli = rs.getInt("jumlah");
                        hargaSatuan = rs.getBigDecimal("harga_satuan");
                    }
                }

                int alreadyReturned = 0;
                try (PreparedStatement psSum = conn.prepareStatement("SELECT COALESCE(SUM(jumlah_retur), 0) FROM transaksi_retur WHERE id_penjualan=? AND status_retur <> 'Ditolak'")) {
                    psSum.setInt(1, idPenjualan);
                    try (ResultSet rsSum = psSum.executeQuery()) {
                        if (rsSum.next()) alreadyReturned = rsSum.getInt(1);
                    }
                }
                int remaining = jumlahBeli - alreadyReturned;
                if (remaining <= 0) {
                    sendError(ex, 400, "Semua item pada transaksi ini sudah diajukan retur");
                    return;
                }
                if (jumlahRetur <= 0 || jumlahRetur > remaining) {
                    sendError(ex, 400, "Jumlah retur harus antara 1 dan " + remaining + " (sisa yang bisa diretur)");
                    return;
                }

                BigDecimal totalHarga = hargaSatuan.multiply(BigDecimal.valueOf(jumlahRetur));
                conn.setAutoCommit(false);
                try {
                    int newId = nextAvailableId(conn, "transaksi_retur", "id_retur");
                    String sql = "INSERT INTO transaksi_retur (id_retur, tanggal_retur, id_penjualan, id_pelanggan, id_cat, jumlah_retur, total_harga, alasan_retur, status_retur) VALUES (?, NOW(), ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, newId);
                        ps.setInt(2, idPenjualan);
                        ps.setInt(3, idPelanggan);
                        ps.setInt(4, idCat);
                        ps.setInt(5, jumlahRetur);
                        ps.setBigDecimal(6, totalHarga);
                        ps.setString(7, alasan);
                        ps.setString(8, status);
                        ps.executeUpdate();
                    }
                    conn.commit();
                    sendJson(ex, 201, Map.of("ok", true, "id_retur", newId, "total_harga", totalHarga));
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            } else if ("PUT".equals(method) && path.endsWith("/status")) {
                String clean = path.substring("/api/retur/".length(), path.length() - "/status".length());
                int id = Integer.parseInt(clean);
                Map<String, String> body = readJsonBody(ex);
                try (PreparedStatement ps = conn.prepareStatement("UPDATE transaksi_retur SET status_retur=? WHERE id_retur=?")) {
                    ps.setString(1, body.get("status_retur"));
                    ps.setInt(2, id);
                    ps.executeUpdate();
                    sendJson(ex, 200, Map.of("ok", true));
                }
            } else {
                sendError(ex, 405, "Method tidak didukung");
            }
        }
    }

    // =========================================================================
    // LAPORAN (SQL VIEWS) & DASHBOARD
    // =========================================================================
    private static void routeLaporan(HttpExchange ex, String method, String path, String query) throws Exception {
        if (!"GET".equals(method)) {
            sendError(ex, 405, "Method tidak didukung");
            return;
        }
        try (Connection conn = KoneksiDB.openConnection()) {
            switch (path) {
                case "/api/laporan/dashboard" -> {
                    Map<String, Object> summary = new LinkedHashMap<>();
                    try (Statement st = conn.createStatement()) {
                        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS total_produk, COALESCE(SUM(stok), 0) AS total_stok, SUM(CASE WHEN stok <= 5 THEN 1 ELSE 0 END) AS stok_menipis FROM master_cat")) {
                            if (rs.next()) {
                                summary.put("total_produk", rs.getInt("total_produk"));
                                summary.put("total_stok", rs.getInt("total_stok"));
                                summary.put("stok_menipis", rs.getInt("stok_menipis"));
                            }
                        }
                        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS total_transaksi, COALESCE(SUM(total_pendapatan), 0) AS total_pendapatan, COALESCE(SUM(keuntungan_bersih), 0) AS total_keuntungan FROM laporan_keuntungan")) {
                            if (rs.next()) {
                                summary.put("total_transaksi", rs.getInt("total_transaksi"));
                                summary.put("total_pendapatan", rs.getBigDecimal("total_pendapatan"));
                                summary.put("total_keuntungan", rs.getBigDecimal("total_keuntungan"));
                            }
                        }
                        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS total_pelanggan FROM master_pelanggan")) {
                            if (rs.next()) summary.put("total_pelanggan", rs.getInt("total_pelanggan"));
                        }
                        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS retur_aktif FROM transaksi_retur WHERE status_retur = 'Diproses'")) {
                            if (rs.next()) summary.put("retur_aktif", rs.getInt("retur_aktif"));
                        }
                        try (ResultSet rs = st.executeQuery("SELECT * FROM laporan_stok_cat WHERE stok <= 5")) {
                            summary.put("daftar_stok_menipis", JsonUtil.resultSetToList(rs));
                        }
                        try (ResultSet rs = st.executeQuery("SELECT * FROM laporan_penjualan_harian LIMIT 5")) {
                            summary.put("penjualan_terbaru", JsonUtil.resultSetToList(rs));
                        }
                    }
                    sendJson(ex, 200, summary);
                }
                case "/api/laporan/tahun" -> {
                    String sql = """
                        SELECT DISTINCT thn FROM (
                          SELECT YEAR(tanggal_penjualan) AS thn FROM transaksi_penjualan
                          UNION
                          SELECT YEAR(tanggal_pembelian) AS thn FROM transaksi_pembelian
                        ) y WHERE thn IS NOT NULL ORDER BY thn DESC
                        """;
                    queryView(ex, conn, sql);
                }
                case "/api/laporan/penjualan" -> queryFilteredDateView(ex, conn, "laporan_penjualan_harian", "tanggal_penjualan", query);
                case "/api/laporan/stok" -> queryView(ex, conn, "SELECT * FROM laporan_stok_cat");
                case "/api/laporan/pembelian" -> queryFilteredDateView(ex, conn, "laporan_pembelian_supplier", "tanggal_pembelian", query);
                case "/api/laporan/keuntungan" -> queryFilteredDateView(ex, conn, "laporan_keuntungan", "tanggal_penjualan", query);
                default -> sendError(ex, 404, "Laporan tidak ditemukan");
            }
        }
    }

    private static void queryFilteredDateView(HttpExchange ex, Connection conn, String viewName, String dateCol, String query) throws Exception {
        String tahunStr = getQueryParam(query, "tahun");
        String bulanStr = getQueryParam(query, "bulan");
        String tanggalStr = getQueryParam(query, "tanggal");

        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(viewName).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (tanggalStr != null && tanggalStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
            sql.append(" AND DATE(").append(dateCol).append(") = ?");
            params.add(tanggalStr);
        } else {
            if (tahunStr != null && tahunStr.matches("\\d{4}")) {
                sql.append(" AND YEAR(").append(dateCol).append(") = ?");
                params.add(Integer.parseInt(tahunStr));
            }
            if (bulanStr != null && bulanStr.matches("\\d{1,2}")) {
                int m = Integer.parseInt(bulanStr);
                if (m >= 1 && m <= 12) {
                    sql.append(" AND MONTH(").append(dateCol).append(") = ?");
                    params.add(m);
                }
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                sendJson(ex, 200, JsonUtil.resultSetToList(rs));
            }
        }
    }

    private static void queryView(HttpExchange ex, Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            sendJson(ex, 200, JsonUtil.resultSetToList(rs));
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================
    private static int countRefs(Connection conn, String sql, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static void deleteInTransaction(Connection conn, int id, String... sqls) throws SQLException {
        conn.setAutoCommit(false);
        try {
            for (String sql : sqls) {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    int paramCount = ps.getParameterMetaData().getParameterCount();
                    for (int i = 1; i <= paramCount; i++) {
                        ps.setInt(i, id);
                    }
                    ps.executeUpdate();
                }
            }
            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static List<Integer> parseTargetIds(String singleId, String csvIds) {
        List<Integer> ids = new ArrayList<>();
        if (csvIds != null && !csvIds.isBlank()) {
            for (String part : csvIds.split(",")) {
                String t = part.trim();
                if (!t.isEmpty()) ids.add(Integer.parseInt(t));
            }
        }
        if (ids.isEmpty() && singleId != null && !singleId.isBlank() && !singleId.equals("batch")) {
            ids.add(Integer.parseInt(singleId.trim()));
        }
        return ids;
    }

    private static Integer extractId(String path, String prefix) {
        if (!path.startsWith(prefix)) return null;
        String rest = path.substring(prefix.length());
        if (rest.isEmpty() || rest.contains("/")) return null;
        return Integer.parseInt(rest);
    }

    private static String getQueryParam(String query, String key) {
        if (query == null || query.isEmpty()) return null;
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0 && pair.substring(0, idx).equals(key)) {
                return URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static int nextAvailableId(Connection conn, String table, String idCol) throws SQLException {
        String sql = "SELECT " + idCol + " FROM " + table + " ORDER BY " + idCol + " ASC FOR UPDATE";
        int expected = 1;
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int cur = rs.getInt(1);
                if (cur == expected) {
                    expected++;
                } else if (cur > expected) {
                    break;
                }
            }
        }
        return expected;
    }

    private static void syncAutoIncrement(Connection conn, String table) {
        try {
            if (!conn.getAutoCommit()) return;
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE " + table + " AUTO_INCREMENT = 1");
            }
        } catch (SQLException ignored) {}
    }

    private static String nextCode(Connection conn, String table, String col, String prefix) throws SQLException {
        String sql = "SELECT CAST(SUBSTRING_INDEX(" + col + ", '-', -1) AS UNSIGNED) AS num FROM " + table + " WHERE " + col + " LIKE ? ORDER BY num ASC";
        int expected = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int cur = rs.getInt("num");
                    if (cur <= 0) continue;
                    if (cur == expected) {
                        expected++;
                    } else if (cur > expected) {
                        break;
                    }
                }
            }
        }
        return String.format("%s%03d", prefix, expected);
    }

    private static Map<String, String> readJsonBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(raw);
        }
    }

    private static void sendJson(HttpExchange ex, int status, Object data) throws IOException {
        byte[] bytes = JsonUtil.toJson(data).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange ex, int status, String message) throws IOException {
        sendJson(ex, status, Map.of("ok", false, "error", message));
    }
}
