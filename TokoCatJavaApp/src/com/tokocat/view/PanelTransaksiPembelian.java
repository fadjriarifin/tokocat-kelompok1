package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Transaksi Pembelian / Restock Cat dari Supplier (Tabel: transaksi_pembelian).
 */
public class PanelTransaksiPembelian extends JPanel {
    private final JComboBox<String> cbSupplier = new JComboBox<>();
    private final JComboBox<String> cbCat = new JComboBox<>();
    private final JTextField tfHargaBeli = UITheme.createField(false);
    private final JTextField tfJumlah = UITheme.createField(true);
    private final JTextField tfTotal = UITheme.createField(false);
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Diterima", "Proses", "Batal"});
    private final DefaultTableModel model;

    private final Map<Integer, Integer> mapSupId = new HashMap<>();
    private final Map<Integer, Integer> mapCatId = new HashMap<>();
    private final Map<Integer, Double> mapCatBeli = new HashMap<>();

    public PanelTransaksiPembelian() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Transaksi Pembelian / Restock Supplier (Tabel: transaksi_pembelian)");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JPanel grid = new JPanel(new GridLayout(2, 3, 10, 8));
        grid.setOpaque(false);
        grid.add(UITheme.labeledField("Supplier (FK id_supplier)", cbSupplier));
        grid.add(UITheme.labeledField("Produk Cat (FK id_cat)", cbCat));
        grid.add(UITheme.labeledField("Harga Beli Satuan (Rp)", tfHargaBeli));
        grid.add(UITheme.labeledField("Jumlah Masuk", tfJumlah));
        grid.add(UITheme.labeledField("Total Harga (Rp)", tfTotal));
        grid.add(UITheme.labeledField("Status Penerimaan", cbStatus));
        formCard.add(grid, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton btnSimpan = UITheme.createButton("+ Simpan Pembelian (Restock)", UITheme.TEAL);
        btns.add(btnSimpan);
        formCard.add(btns, BorderLayout.SOUTH);

        model = new DefaultTableModel(
                new String[]{"ID Beli", "Tanggal", "Supplier", "Produk Cat", "Jumlah Masuk", "Harga Beli", "Total Harga", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(model);
        UITheme.styleTable(tbl, UITheme.TEAL);
        JPanel tblCard = UITheme.createCardPanel();
        tblCard.setLayout(new BorderLayout());
        tblCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(formCard, BorderLayout.NORTH);
        body.add(tblCard, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        cbCat.addActionListener(e -> updateTotal());
        tfJumlah.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) { updateTotal(); }
        });
        btnSimpan.addActionListener(e -> simpanPembelian());

        loadData();
    }

    private void updateTotal() {
        int idx = cbCat.getSelectedIndex();
        if (idx < 0 || !mapCatBeli.containsKey(idx)) return;
        double hb = mapCatBeli.get(idx);
        tfHargaBeli.setText(String.format("%.0f", hb));
        int jml = 0;
        try { jml = Integer.parseInt(tfJumlah.getText().trim()); } catch (NumberFormatException ignored) {}
        tfTotal.setText(String.format("%.0f", hb * jml));
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection(); Statement st = c.createStatement()) {
            cbSupplier.removeAllItems();
            mapSupId.clear();
            ResultSet rs = st.executeQuery("SELECT id_supplier, nama_supplier FROM master_supplier ORDER BY id_supplier");
            int i = 0;
            while (rs.next()) {
                mapSupId.put(i++, rs.getInt("id_supplier"));
                cbSupplier.addItem("#" + rs.getInt("id_supplier") + " - " + rs.getString("nama_supplier"));
            }

            cbCat.removeAllItems();
            mapCatId.clear();
            mapCatBeli.clear();
            ResultSet rc = st.executeQuery("SELECT id_cat, kode_cat, nama_cat, harga_beli FROM master_cat ORDER BY id_cat");
            int j = 0;
            while (rc.next()) {
                mapCatId.put(j, rc.getInt("id_cat"));
                mapCatBeli.put(j, rc.getDouble("harga_beli"));
                j++;
                cbCat.addItem(rc.getString("kode_cat") + " - " + rc.getString("nama_cat"));
            }

            tfJumlah.setText("5");
            updateTotal();

            model.setRowCount(0);
            ResultSet rl = st.executeQuery("SELECT * FROM laporan_pembelian_supplier");
            while (rl.next()) {
                model.addRow(new Object[]{
                    "#" + rl.getInt("id_pembelian"), rl.getString("tanggal_pembelian"),
                    rl.getString("nama_supplier"), rl.getString("nama_cat"),
                    rl.getInt("jumlah_masuk"), UITheme.formatRupiah(rl.getDouble("harga_beli_satuan")),
                    UITheme.formatRupiah(rl.getDouble("total_harga")), rl.getString("status_penerimaan")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error load pembelian: " + ex.getMessage());
        }
    }

    private void simpanPembelian() {
        try {
            int sIdx = cbSupplier.getSelectedIndex();
            int cIdx = cbCat.getSelectedIndex();
            if (sIdx < 0 || cIdx < 0) return;
            int idSup = mapSupId.get(sIdx);
            int idCat = mapCatId.get(cIdx);
            double hb = mapCatBeli.get(cIdx);
            int jml = Integer.parseInt(tfJumlah.getText().trim());
            double total = hb * jml;
            String status = cbStatus.getSelectedItem().toString();

            try (Connection c = KoneksiDB.getConnection()) {
                c.setAutoCommit(false);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO transaksi_pembelian (tanggal_pembelian, id_supplier, id_cat, jumlah_masuk, harga_beli_satuan, total_harga, status_penerimaan) "
                        + "VALUES (NOW(), ?, ?, ?, ?, ?, ?)")) {
                    ps.setInt(1, idSup);
                    ps.setInt(2, idCat);
                    ps.setInt(3, jml);
                    ps.setDouble(4, hb);
                    ps.setDouble(5, total);
                    ps.setString(6, status);
                    ps.executeUpdate();
                    if ("Diterima".equals(status)) {
                        try (PreparedStatement psUp = c.prepareStatement("UPDATE master_cat SET stok = stok + ? WHERE id_cat = ?")) {
                            psUp.setInt(1, jml);
                            psUp.setInt(2, idCat);
                            psUp.executeUpdate();
                        }
                    }
                    c.commit();
                    JOptionPane.showMessageDialog(this, "Transaksi pembelian berhasil disimpan!");
                    loadData();
                } catch (Exception inner) {
                    c.rollback();
                    throw inner;
                } finally {
                    c.setAutoCommit(true);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal simpan pembelian: " + ex.getMessage());
        }
    }
}
