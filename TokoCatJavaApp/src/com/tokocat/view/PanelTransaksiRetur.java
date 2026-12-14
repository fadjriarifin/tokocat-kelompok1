package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.sql.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Transaksi Retur Barang dari Pelanggan (Tabel: transaksi_retur).
 */
public class PanelTransaksiRetur extends JPanel {
    private final JComboBox<String> cbFaktur = new JComboBox<>();
    private final JTextField tfPelanggan = UITheme.createField(false);
    private final JTextField tfCat = UITheme.createField(false);
    private final JTextField tfJumlah = UITheme.createField(true);
    private final JTextField tfTotalHarga = UITheme.createField(false);
    private final JComboBox<String> cbAlasan = new JComboBox<>(new String[]{"Salah Warna", "Kemasan Rusak", "Salah Ukuran", "Lainnya"});
    private final JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Tukar Barang", "Refund Dana", "Diproses"});
    private final DefaultTableModel model;

    private final Map<Integer, int[]> mapFakturIds = new HashMap<>(); // [id_penjualan, id_pelanggan, id_cat]
    private final Map<Integer, Double> mapFakturHarga = new HashMap<>();
    private final Map<Integer, String[]> mapFakturLabels = new HashMap<>(); // [nama_pelanggan, nama_cat]

    public PanelTransaksiRetur() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Transaksi Retur Barang Pelanggan (Tabel: transaksi_retur)");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JPanel grid = new JPanel(new GridLayout(2, 4, 10, 8));
        grid.setOpaque(false);
        grid.add(UITheme.labeledField("ID Penjualan (FK id_penjualan)", cbFaktur));
        grid.add(UITheme.labeledField("Pelanggan (Otomatis)", tfPelanggan));
        grid.add(UITheme.labeledField("Produk Cat (Otomatis)", tfCat));
        grid.add(UITheme.labeledField("Jumlah Retur", tfJumlah));
        grid.add(UITheme.labeledField("Total Harga Retur (Rp)", tfTotalHarga));
        grid.add(UITheme.labeledField("Alasan Retur", cbAlasan));
        grid.add(UITheme.labeledField("Status Retur", cbStatus));
        grid.add(new JPanel() {{ setOpaque(false); }});
        formCard.add(grid, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton btnSimpan = UITheme.createButton("+ Simpan Retur Barang", UITheme.WARNING);
        btns.add(btnSimpan);
        formCard.add(btns, BorderLayout.SOUTH);

        model = new DefaultTableModel(
                new String[]{"ID Retur", "Tanggal Retur", "ID Jual", "Pelanggan", "Produk Cat", "Jml", "Total Harga", "Alasan Retur", "Status Retur"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(model);
        UITheme.styleTable(tbl, new Color(146, 64, 14));
        JPanel tblCard = UITheme.createCardPanel();
        tblCard.setLayout(new BorderLayout());
        tblCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(formCard, BorderLayout.NORTH);
        body.add(tblCard, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        cbFaktur.addActionListener(e -> {
            int idx = cbFaktur.getSelectedIndex();
            if (idx >= 0 && mapFakturLabels.containsKey(idx)) {
                String[] lbl = mapFakturLabels.get(idx);
                tfPelanggan.setText(lbl[0]);
                tfCat.setText(lbl[1]);
                updateTotalHarga();
            }
        });
        tfJumlah.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyReleased(java.awt.event.KeyEvent e) { updateTotalHarga(); }
        });
        btnSimpan.addActionListener(e -> simpanRetur());

        loadData();
    }

    private void updateTotalHarga() {
        int idx = cbFaktur.getSelectedIndex();
        if (idx < 0 || !mapFakturHarga.containsKey(idx)) return;
        int jml = 0;
        try { jml = Integer.parseInt(tfJumlah.getText().trim()); } catch (NumberFormatException ignored) {}
        tfTotalHarga.setText(String.format("%.0f", mapFakturHarga.get(idx) * Math.max(0, jml)));
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection(); Statement st = c.createStatement()) {
            cbFaktur.removeAllItems();
            mapFakturIds.clear();
            mapFakturHarga.clear();
            mapFakturLabels.clear();
            ResultSet rf = st.executeQuery(
                    "SELECT tp.id_penjualan, tp.id_pelanggan, mp.nama_pelanggan, tp.id_cat, mc.nama_cat, tp.harga_satuan "
                    + "FROM transaksi_penjualan tp "
                    + "JOIN master_pelanggan mp ON tp.id_pelanggan = mp.id_pelanggan "
                    + "JOIN master_cat mc ON tp.id_cat = mc.id_cat ORDER BY tp.id_penjualan DESC");
            int i = 0;
            while (rf.next()) {
                int idJual = rf.getInt("id_penjualan");
                mapFakturIds.put(i, new int[]{idJual, rf.getInt("id_pelanggan"), rf.getInt("id_cat")});
                mapFakturHarga.put(i, rf.getDouble("harga_satuan"));
                mapFakturLabels.put(i, new String[]{rf.getString("nama_pelanggan"), rf.getString("nama_cat")});
                i++;
                cbFaktur.addItem("#" + idJual + " - " + rf.getString("nama_pelanggan") + " (" + rf.getString("nama_cat") + ")");
            }

            tfJumlah.setText("1");
            updateTotalHarga();

            model.setRowCount(0);
            ResultSet rt = st.executeQuery(
                    "SELECT tr.id_retur, tr.tanggal_retur, tr.id_penjualan, mp.nama_pelanggan, mc.nama_cat, tr.jumlah_retur, tr.total_harga, tr.alasan_retur, tr.status_retur "
                    + "FROM transaksi_retur tr "
                    + "JOIN master_pelanggan mp ON tr.id_pelanggan = mp.id_pelanggan "
                    + "JOIN master_cat mc ON tr.id_cat = mc.id_cat ORDER BY tr.tanggal_retur DESC, tr.id_retur DESC");
            while (rt.next()) {
                model.addRow(new Object[]{
                    "#" + rt.getInt("id_retur"), rt.getString("tanggal_retur"),
                    "#" + rt.getInt("id_penjualan"), rt.getString("nama_pelanggan"),
                    rt.getString("nama_cat"), rt.getInt("jumlah_retur"),
                    UITheme.formatRupiah(rt.getDouble("total_harga")),
                    rt.getString("alasan_retur"), rt.getString("status_retur")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error load retur: " + ex.getMessage());
        }
    }

    private void simpanRetur() {
        int idx = cbFaktur.getSelectedIndex();
        if (idx < 0) return;
        int[] ids = mapFakturIds.get(idx);
        int jml = Integer.parseInt(tfJumlah.getText().trim());
        double totalHarga = mapFakturHarga.getOrDefault(idx, 0.0) * jml;
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO transaksi_retur (tanggal_retur, id_penjualan, id_pelanggan, id_cat, jumlah_retur, total_harga, alasan_retur, status_retur) "
                     + "VALUES (NOW(), ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, ids[0]);
            ps.setInt(2, ids[1]);
            ps.setInt(3, ids[2]);
            ps.setInt(4, jml);
            ps.setDouble(5, totalHarga);
            ps.setString(6, cbAlasan.getSelectedItem().toString());
            ps.setString(7, cbStatus.getSelectedItem().toString());
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Data retur berhasil disimpan!");
            loadData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal simpan retur: " + ex.getMessage());
        }
    }
}
