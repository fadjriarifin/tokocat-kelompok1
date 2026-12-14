package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Pusat Laporan: menampilkan 4 SQL View dari db_toko_cat.
 */
public class PanelLaporan extends JPanel {
    private final JLabel lblModal = new JLabel("Rp 0");
    private final JLabel lblPendapatan = new JLabel("Rp 0");
    private final JLabel lblKeuntungan = new JLabel("Rp 0");
    private final JComboBox<String> cbBulan = new JComboBox<>(new String[]{
            "Semua Bulan", "01 - Januari", "02 - Februari", "03 - Maret", "04 - April",
            "05 - Mei", "06 - Juni", "07 - Juli", "08 - Agustus", "09 - September",
            "10 - Oktober", "11 - November", "12 - Desember"
    });
    private final JComboBox<String> cbTahun = new JComboBox<>(new String[]{"Semua Tahun", "2027", "2026", "2025", "2024"});

    private final DefaultTableModel modelKeuntungan;
    private final DefaultTableModel modelPenjualan;
    private final DefaultTableModel modelStok;
    private final DefaultTableModel modelPembelian;

    public PanelLaporan() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setOpaque(false);
        JLabel title = new JLabel("Pusat Laporan & Analisis Keuntungan (4 SQL Views)");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBar.setOpaque(false);
        JButton btnFilter = UITheme.createButton("Terapkan Filter", UITheme.PRIMARY);
        JButton btnRefresh = UITheme.createButton("Refresh", UITheme.PURPLE);
        btnFilter.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> loadData());
        filterBar.add(new JLabel("Bulan:"));
        filterBar.add(cbBulan);
        filterBar.add(new JLabel("Tahun:"));
        filterBar.add(cbTahun);
        filterBar.add(btnFilter);
        filterBar.add(btnRefresh);
        hdr.add(title, BorderLayout.WEST);
        hdr.add(filterBar, BorderLayout.EAST);
        add(hdr, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        JPanel sumGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        sumGrid.setOpaque(false);
        sumGrid.add(makeSumCard("Total Modal (Harga Beli x Jumlah)", lblModal, UITheme.TEXT_DARK));
        sumGrid.add(makeSumCard("Total Pendapatan Penjualan", lblPendapatan, UITheme.PRIMARY));
        sumGrid.add(makeSumCard("Total Keuntungan Bersih", lblKeuntungan, UITheme.SUCCESS));
        center.add(sumGrid, BorderLayout.NORTH);

        modelKeuntungan = readOnlyModel(new String[]{"ID Jual", "Tanggal", "Kode", "Nama Cat", "Jml", "Total Modal", "Pendapatan", "Keuntungan Bersih", "Status"});
        modelPenjualan = readOnlyModel(new String[]{"ID Jual", "Tanggal", "Pelanggan", "Nama Cat", "Jml", "Harga Beli", "Harga Jual", "Total Bayar", "Keuntungan", "Metode"});
        modelStok = readOnlyModel(new String[]{"Kode", "Nama Cat", "Merek", "Warna", "Stok", "Harga Beli", "Harga Jual", "Nilai Aset Stok", "Status Stok"});
        modelPembelian = readOnlyModel(new String[]{"ID Beli", "Tanggal", "Supplier", "Nama Cat", "Jml Masuk", "Harga Beli", "Total Harga", "Status"});

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_LABEL);
        tabs.addTab("Laporan Keuntungan (laporan_keuntungan)", wrapTable(modelKeuntungan));
        tabs.addTab("Penjualan Harian (laporan_penjualan_harian)", wrapTable(modelPenjualan));
        tabs.addTab("Stok Cat (laporan_stok_cat)", wrapTable(modelStok));
        tabs.addTab("Pembelian Supplier (laporan_pembelian_supplier)", wrapTable(modelPembelian));
        center.add(tabs, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
        loadData();
    }

    private DefaultTableModel readOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JPanel wrapTable(DefaultTableModel m) {
        JTable tbl = new JTable(m);
        UITheme.styleTable(tbl, new Color(76, 29, 149));
        JPanel p = UITheme.createCardPanel();
        p.setLayout(new BorderLayout());
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return p;
    }

    private JPanel makeSumCard(String cap, JLabel val, Color valColor) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 4));
        p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(
                new LineBorder(new Color(203, 213, 225), 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        JLabel c = new JLabel(cap);
        c.setFont(new Font("Segoe UI", Font.BOLD, 11));
        c.setForeground(UITheme.TEXT_MUTED);
        val.setFont(new Font("Segoe UI", Font.BOLD, 20));
        val.setForeground(valColor);
        p.add(c);
        p.add(val);
        return p;
    }

    private String buildDateWhere(String dateCol) {
        StringBuilder sb = new StringBuilder(" WHERE 1=1");
        int bIdx = cbBulan.getSelectedIndex();
        if (bIdx > 0) sb.append(" AND MONTH(").append(dateCol).append(") = ").append(bIdx);
        String tVal = cbTahun.getSelectedItem() != null ? cbTahun.getSelectedItem().toString() : "";
        if (tVal.matches("\\d{4}")) sb.append(" AND YEAR(").append(dateCol).append(") = ").append(tVal);
        return sb.toString();
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection(); Statement st = c.createStatement()) {
            double totModal = 0, totPend = 0, totLaba = 0;

            modelKeuntungan.setRowCount(0);
            ResultSet r1 = st.executeQuery("SELECT * FROM laporan_keuntungan" + buildDateWhere("tanggal_penjualan"));
            while (r1.next()) {
                double m = r1.getDouble("total_modal");
                double p = r1.getDouble("total_pendapatan");
                double k = r1.getDouble("keuntungan_bersih");
                totModal += m; totPend += p; totLaba += k;
                modelKeuntungan.addRow(new Object[]{
                    "#" + r1.getInt("id_penjualan"), r1.getString("tanggal_penjualan"),
                    r1.getString("kode_cat"), r1.getString("nama_cat"), r1.getInt("jumlah"),
                    UITheme.formatRupiah(m), UITheme.formatRupiah(p), UITheme.formatRupiah(k),
                    r1.getString("status_pembayaran")
                });
            }
            lblModal.setText(UITheme.formatRupiah(totModal));
            lblPendapatan.setText(UITheme.formatRupiah(totPend));
            lblKeuntungan.setText(UITheme.formatRupiah(totLaba));

            modelPenjualan.setRowCount(0);
            ResultSet r2 = st.executeQuery("SELECT * FROM laporan_penjualan_harian" + buildDateWhere("tanggal_penjualan"));
            while (r2.next()) {
                modelPenjualan.addRow(new Object[]{
                    "#" + r2.getInt("id_penjualan"), r2.getString("tanggal_penjualan"),
                    r2.getString("nama_pelanggan"), r2.getString("nama_cat"), r2.getInt("jumlah"),
                    UITheme.formatRupiah(r2.getDouble("harga_beli")),
                    UITheme.formatRupiah(r2.getDouble("harga_jual")),
                    UITheme.formatRupiah(r2.getDouble("total_bayar")),
                    UITheme.formatRupiah(r2.getDouble("keuntungan")),
                    r2.getString("metode_pembayaran")
                });
            }

            modelStok.setRowCount(0);
            ResultSet r3 = st.executeQuery("SELECT * FROM laporan_stok_cat");
            while (r3.next()) {
                modelStok.addRow(new Object[]{
                    r3.getString("kode_cat"), r3.getString("nama_cat"), r3.getString("merek"),
                    r3.getString("warna"), r3.getInt("stok") + " " + r3.getString("satuan"),
                    UITheme.formatRupiah(r3.getDouble("harga_beli")),
                    UITheme.formatRupiah(r3.getDouble("harga_jual")),
                    UITheme.formatRupiah(r3.getDouble("nilai_aset_stok")),
                    r3.getString("status_stok")
                });
            }

            modelPembelian.setRowCount(0);
            ResultSet r4 = st.executeQuery("SELECT * FROM laporan_pembelian_supplier" + buildDateWhere("tanggal_pembelian"));
            while (r4.next()) {
                modelPembelian.addRow(new Object[]{
                    "#" + r4.getInt("id_pembelian"), r4.getString("tanggal_pembelian"),
                    r4.getString("nama_supplier"), r4.getString("nama_cat"),
                    r4.getInt("jumlah_masuk"),
                    UITheme.formatRupiah(r4.getDouble("harga_beli_satuan")),
                    UITheme.formatRupiah(r4.getDouble("total_harga")),
                    r4.getString("status_penerimaan")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat laporan: " + ex.getMessage());
        }
    }
}
