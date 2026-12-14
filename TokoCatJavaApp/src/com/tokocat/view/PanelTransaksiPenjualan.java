package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Modul Kasir Penjualan Cat (Tabel: transaksi_penjualan).
 */
public class PanelTransaksiPenjualan extends JPanel {
    private final JComboBox<String> cbPelanggan = new JComboBox<>();
    private final JComboBox<String> cbCat = new JComboBox<>();
    private final JTextField tfHarga = UITheme.createField(false);
    private final JTextField tfJumlah = UITheme.createField(true);
    private final JComboBox<String> cbMetode = new JComboBox<>(new String[]{"Tunai", "Transfer Bank", "QRIS", "Kredit"});
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Lunas", "Belum Lunas"});
    private final JTextField tfKet = UITheme.createField(true);
    private final JLabel lblTotalBayar = new JLabel("Rp 0");
    private final DefaultTableModel model;

    private final Map<Integer, Integer> mapPelangganId = new HashMap<>();
    private final Map<Integer, Integer> mapCatId = new HashMap<>();
    private final Map<Integer, Double> mapCatHarga = new HashMap<>();

    public PanelTransaksiPenjualan() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Transaksi Penjualan Cat (Tabel: transaksi_penjualan)");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel split = new JPanel(new BorderLayout(16, 0));
        split.setOpaque(false);

        // Left Form Panel
        JPanel formCard = UITheme.createCardPanel();
        formCard.setPreferredSize(new Dimension(370, 0));
        formCard.setLayout(new BorderLayout(0, 10));

        JLabel fTitle = new JLabel("Input Penjualan Baru");
        fTitle.setFont(UITheme.FONT_SECTION);
        formCard.add(fTitle, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(UITheme.labeledField("Pelanggan (FK id_pelanggan)", cbPelanggan));
        fields.add(UITheme.labeledField("Produk Cat (FK id_cat)", cbCat));

        JPanel rowHJ = new JPanel(new GridLayout(1, 2, 8, 0));
        rowHJ.setOpaque(false);
        rowHJ.add(UITheme.labeledField("Harga Satuan (Rp)", tfHarga));
        rowHJ.add(UITheme.labeledField("Jumlah Beli", tfJumlah));
        fields.add(rowHJ);

        JPanel rowMS = new JPanel(new GridLayout(1, 2, 8, 0));
        rowMS.setOpaque(false);
        rowMS.add(UITheme.labeledField("Metode Bayar", cbMetode));
        rowMS.add(UITheme.labeledField("Status Bayar", cbStatus));
        fields.add(rowMS);

        fields.add(UITheme.labeledField("Keterangan", tfKet));
        formCard.add(fields, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        JPanel totalBox = new JPanel(new GridLayout(2, 1));
        totalBox.setBackground(UITheme.SIDEBAR_DARK);
        totalBox.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel tCap = new JLabel("Total Bayar (Kalkulasi Otomatis)");
        tCap.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        tCap.setForeground(new Color(148, 163, 184));
        tCap.setHorizontalAlignment(SwingConstants.RIGHT);
        lblTotalBayar.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblTotalBayar.setForeground(new Color(56, 189, 248));
        lblTotalBayar.setHorizontalAlignment(SwingConstants.RIGHT);
        totalBox.add(tCap);
        totalBox.add(lblTotalBayar);

        JButton btnSimpan = UITheme.createButton("Proses & Simpan Penjualan", UITheme.SUCCESS);
        bottom.add(totalBox, BorderLayout.NORTH);
        bottom.add(btnSimpan, BorderLayout.SOUTH);
        formCard.add(bottom, BorderLayout.SOUTH);

        // Right Table Panel
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        JLabel tTitle = new JLabel("Riwayat Transaksi Penjualan");
        tTitle.setFont(UITheme.FONT_SECTION);
        tableCard.add(tTitle, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{"ID Jual", "Tanggal", "Pelanggan", "Produk Cat", "Jml", "Total Bayar", "Metode", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(model);
        UITheme.styleTable(tbl, UITheme.TEAL);
        tableCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        split.add(formCard, BorderLayout.WEST);
        split.add(tableCard, BorderLayout.CENTER);
        add(split, BorderLayout.CENTER);

        cbCat.addActionListener(e -> updateHargaDanTotal());
        tfJumlah.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { updateHargaDanTotal(); }
        });
        btnSimpan.addActionListener(e -> simpanPenjualan());

        loadData();
    }

    private void updateHargaDanTotal() {
        int idx = cbCat.getSelectedIndex();
        if (idx < 0 || !mapCatHarga.containsKey(idx)) return;
        double harga = mapCatHarga.get(idx);
        tfHarga.setText(String.format("%.0f", harga));
        int jml = 0;
        try {
            jml = Integer.parseInt(tfJumlah.getText().trim());
        } catch (NumberFormatException ignored) {}
        lblTotalBayar.setText(UITheme.formatRupiah(harga * jml));
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection(); Statement st = c.createStatement()) {
            cbPelanggan.removeAllItems();
            mapPelangganId.clear();
            ResultSet rp = st.executeQuery("SELECT id_pelanggan, nama_pelanggan FROM master_pelanggan ORDER BY id_pelanggan");
            int i = 0;
            while (rp.next()) {
                mapPelangganId.put(i++, rp.getInt("id_pelanggan"));
                cbPelanggan.addItem("#" + rp.getInt("id_pelanggan") + " - " + rp.getString("nama_pelanggan"));
            }

            cbCat.removeAllItems();
            mapCatId.clear();
            mapCatHarga.clear();
            ResultSet rc = st.executeQuery("SELECT id_cat, kode_cat, nama_cat, warna, harga_jual, stok FROM master_cat ORDER BY id_cat");
            int j = 0;
            while (rc.next()) {
                mapCatId.put(j, rc.getInt("id_cat"));
                mapCatHarga.put(j, rc.getDouble("harga_jual"));
                j++;
                cbCat.addItem(rc.getString("kode_cat") + " - " + rc.getString("nama_cat") + " (" + rc.getString("warna") + ") [Stok:" + rc.getInt("stok") + "]");
            }

            tfJumlah.setText("1");
            updateHargaDanTotal();

            model.setRowCount(0);
            ResultSet rt = st.executeQuery(
                    "SELECT tp.id_penjualan, tp.tanggal_penjualan, mp.nama_pelanggan, mc.nama_cat, tp.jumlah, tp.total_bayar, tp.metode_pembayaran, tp.status_pembayaran "
                    + "FROM transaksi_penjualan tp "
                    + "JOIN master_pelanggan mp ON tp.id_pelanggan = mp.id_pelanggan "
                    + "JOIN master_cat mc ON tp.id_cat = mc.id_cat "
                    + "ORDER BY tp.tanggal_penjualan DESC, tp.id_penjualan DESC");
            while (rt.next()) {
                model.addRow(new Object[]{
                    "#" + rt.getInt("id_penjualan"), rt.getString("tanggal_penjualan"),
                    rt.getString("nama_pelanggan"), rt.getString("nama_cat"),
                    rt.getInt("jumlah"), UITheme.formatRupiah(rt.getDouble("total_bayar")),
                    rt.getString("metode_pembayaran"), rt.getString("status_pembayaran")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat penjualan: " + ex.getMessage());
        }
    }

    private void simpanPenjualan() {
        try {
            int pIdx = cbPelanggan.getSelectedIndex();
            int cIdx = cbCat.getSelectedIndex();
            if (pIdx < 0 || cIdx < 0) return;
            int idPel = mapPelangganId.get(pIdx);
            int idCat = mapCatId.get(cIdx);
            double harga = mapCatHarga.get(cIdx);
            int jml = Integer.parseInt(tfJumlah.getText().trim());
            if (jml <= 0) throw new IllegalArgumentException("Jumlah harus > 0");
            double total = harga * jml;

            try (Connection c = KoneksiDB.getConnection()) {
                c.setAutoCommit(false);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO transaksi_penjualan (tanggal_penjualan, id_pelanggan, id_cat, jumlah, harga_satuan, total_bayar, metode_pembayaran, status_pembayaran, keterangan) "
                        + "VALUES (NOW(), ?, ?, ?, ?, ?, ?, ?, ?)");
                     PreparedStatement psStok = c.prepareStatement(
                        "UPDATE master_cat SET stok = stok - ? WHERE id_cat = ? AND stok >= ?")) {
                    psStok.setInt(1, jml);
                    psStok.setInt(2, idCat);
                    psStok.setInt(3, jml);
                    if (psStok.executeUpdate() == 0) {
                        c.rollback();
                        JOptionPane.showMessageDialog(this, "Stok cat tidak mencukupi!");
                        return;
                    }
                    ps.setInt(1, idPel);
                    ps.setInt(2, idCat);
                    ps.setInt(3, jml);
                    ps.setDouble(4, harga);
                    ps.setDouble(5, total);
                    ps.setString(6, cbMetode.getSelectedItem().toString());
                    ps.setString(7, cbStatus.getSelectedItem().toString());
                    ps.setString(8, tfKet.getText().trim());
                    ps.executeUpdate();
                    c.commit();
                    JOptionPane.showMessageDialog(this, "Transaksi penjualan berhasil disimpan & stok diperbarui!");
                    tfKet.setText("");
                    loadData();
                } catch (Exception inner) {
                    c.rollback();
                    throw inner;
                } finally {
                    c.setAutoCommit(true);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal simpan penjualan: " + ex.getMessage());
        }
    }
}
