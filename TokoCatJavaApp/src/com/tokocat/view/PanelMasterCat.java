package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel CRUD Master Data Cat (Tabel: master_cat).
 */
public class PanelMasterCat extends JPanel {
    private final JTextField tfId = UITheme.createField(false);
    private final JTextField tfKode = UITheme.createField(true);
    private final JTextField tfNama = UITheme.createField(true);
    private final JTextField tfMerek = UITheme.createField(true);
    private final JComboBox<String> cbJenis = new JComboBox<>(new String[]{
            "Tembok Interior", "Tembok Eksterior", "Kayu & Besi", "Waterproofing", "Primer/Dasar"
    });
    private final JTextField tfWarna = UITheme.createField(true);
    private final JTextField tfUkuran = UITheme.createField(true);
    private final JComboBox<String> cbSatuan = new JComboBox<>(new String[]{"Kaleng", "Galon", "Pail"});
    private final JTextField tfHargaBeli = UITheme.createField(true);
    private final JTextField tfHargaJual = UITheme.createField(true);
    private final JTextField tfStok = UITheme.createField(true);
    private final JTextField tfCari = UITheme.createField(true);
    private final DefaultTableModel model;
    private final JTable table;

    public PanelMasterCat() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Master Data Cat (Tabel: master_cat)");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel formCard = UITheme.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 12));

        JPanel grid = new JPanel(new GridLayout(3, 4, 10, 8));
        grid.setOpaque(false);
        grid.add(UITheme.labeledField("ID Cat (PK - Auto)", tfId));
        grid.add(UITheme.labeledField("Kode Cat (UNIQUE)", tfKode));
        grid.add(UITheme.labeledField("Nama Cat", tfNama));
        grid.add(UITheme.labeledField("Merek", tfMerek));
        grid.add(UITheme.labeledField("Jenis Cat", cbJenis));
        grid.add(UITheme.labeledField("Warna", tfWarna));
        grid.add(UITheme.labeledField("Ukuran Kemasan", tfUkuran));
        grid.add(UITheme.labeledField("Satuan", cbSatuan));
        grid.add(UITheme.labeledField("Harga Beli (Rp)", tfHargaBeli));
        grid.add(UITheme.labeledField("Harga Jual (Rp)", tfHargaJual));
        grid.add(UITheme.labeledField("Stok", tfStok));
        grid.add(new JPanel() {{ setOpaque(false); }});
        formCard.add(grid, BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new BorderLayout());
        btnBar.setOpaque(false);
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBtns.setOpaque(false);
        JButton btnSimpan = UITheme.createButton("+ Simpan", UITheme.PRIMARY);
        JButton btnUbah = UITheme.createButton("Ubah", UITheme.WARNING);
        JButton btnHapus = UITheme.createButton("Hapus", UITheme.DANGER);
        JButton btnReset = UITheme.createButton("Reset", UITheme.SLATE);
        leftBtns.add(btnSimpan);
        leftBtns.add(btnUbah);
        leftBtns.add(btnHapus);
        leftBtns.add(btnReset);

        JPanel rightSearch = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightSearch.setOpaque(false);
        tfCari.setPreferredSize(new Dimension(180, 30));
        JButton btnCari = UITheme.createButton("Cari", UITheme.TEAL);
        rightSearch.add(new JLabel("Cari Cat:"));
        rightSearch.add(tfCari);
        rightSearch.add(btnCari);

        btnBar.add(leftBtns, BorderLayout.WEST);
        btnBar.add(rightSearch, BorderLayout.EAST);
        formCard.add(btnBar, BorderLayout.SOUTH);

        model = new DefaultTableModel(
                new String[]{"ID", "Kode", "Nama Cat", "Merek", "Jenis Cat", "Warna", "Ukuran", "Harga Beli", "Harga Jual", "Stok", "Satuan"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        UITheme.styleTable(table, new Color(30, 41, 59));

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(formCard, BorderLayout.NORTH);
        body.add(tableCard, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        // Events
        btnSimpan.addActionListener(e -> simpanData());
        btnUbah.addActionListener(e -> ubahData());
        btnHapus.addActionListener(e -> hapusData());
        btnReset.addActionListener(e -> resetForm());
        btnCari.addActionListener(e -> loadTable(tfCari.getText().trim()));
        tfCari.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                loadTable(tfCari.getText().trim());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = table.getSelectedRow();
                if (r >= 0) {
                    tfId.setText(model.getValueAt(r, 0).toString());
                    tfKode.setText(model.getValueAt(r, 1).toString());
                    tfNama.setText(model.getValueAt(r, 2).toString());
                    tfMerek.setText(model.getValueAt(r, 3).toString());
                    cbJenis.setSelectedItem(model.getValueAt(r, 4).toString());
                    tfWarna.setText(model.getValueAt(r, 5).toString());
                    tfUkuran.setText(model.getValueAt(r, 6).toString());
                    tfHargaBeli.setText(model.getValueAt(r, 7).toString());
                    tfHargaJual.setText(model.getValueAt(r, 8).toString());
                    tfStok.setText(model.getValueAt(r, 9).toString());
                    cbSatuan.setSelectedItem(model.getValueAt(r, 10).toString());
                }
            }
        });

        loadTable("");
    }

    public final void loadTable(String keyword) {
        model.setRowCount(0);
        String sql = "SELECT * FROM master_cat WHERE nama_cat LIKE ? OR kode_cat LIKE ? OR merek LIKE ? ORDER BY id_cat ASC";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = "%" + keyword + "%";
            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id_cat"), rs.getString("kode_cat"), rs.getString("nama_cat"),
                    rs.getString("merek"), rs.getString("jenis_cat"), rs.getString("warna"),
                    rs.getString("ukuran_kemasan"), rs.getBigDecimal("harga_beli"),
                    rs.getBigDecimal("harga_jual"), rs.getInt("stok"), rs.getString("satuan")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error load master_cat: " + ex.getMessage());
        }
    }

    private void simpanData() {
        String sql = "INSERT INTO master_cat (kode_cat, nama_cat, merek, jenis_cat, warna, ukuran_kemasan, harga_beli, harga_jual, stok, satuan) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tfKode.getText().trim());
            ps.setString(2, tfNama.getText().trim());
            ps.setString(3, tfMerek.getText().trim());
            ps.setString(4, cbJenis.getSelectedItem().toString());
            ps.setString(5, tfWarna.getText().trim());
            ps.setString(6, tfUkuran.getText().trim());
            ps.setDouble(7, Double.parseDouble(tfHargaBeli.getText().trim()));
            ps.setDouble(8, Double.parseDouble(tfHargaJual.getText().trim()));
            ps.setInt(9, Integer.parseInt(tfStok.getText().trim()));
            ps.setString(10, cbSatuan.getSelectedItem().toString());
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Data cat berhasil disimpan!");
            resetForm();
            loadTable("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal simpan: " + ex.getMessage());
        }
    }

    private void ubahData() {
        if (tfId.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih baris cat di tabel terlebih dahulu.");
            return;
        }
        String sql = "UPDATE master_cat SET kode_cat=?, nama_cat=?, merek=?, jenis_cat=?, warna=?, ukuran_kemasan=?, harga_beli=?, harga_jual=?, stok=?, satuan=? WHERE id_cat=?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tfKode.getText().trim());
            ps.setString(2, tfNama.getText().trim());
            ps.setString(3, tfMerek.getText().trim());
            ps.setString(4, cbJenis.getSelectedItem().toString());
            ps.setString(5, tfWarna.getText().trim());
            ps.setString(6, tfUkuran.getText().trim());
            ps.setDouble(7, Double.parseDouble(tfHargaBeli.getText().trim()));
            ps.setDouble(8, Double.parseDouble(tfHargaJual.getText().trim()));
            ps.setInt(9, Integer.parseInt(tfStok.getText().trim()));
            ps.setString(10, cbSatuan.getSelectedItem().toString());
            ps.setInt(11, Integer.parseInt(tfId.getText().trim()));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Data cat berhasil diperbarui!");
            resetForm();
            loadTable("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal ubah: " + ex.getMessage());
        }
    }

    private void hapusData() {
        if (tfId.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih baris cat di tabel terlebih dahulu.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Hapus cat ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM master_cat WHERE id_cat=?")) {
            ps.setInt(1, Integer.parseInt(tfId.getText().trim()));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Data cat dihapus.");
            resetForm();
            loadTable("");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal hapus (mungkin sudah dipakai di transaksi): " + ex.getMessage());
        }
    }

    private void resetForm() {
        tfId.setText("");
        tfKode.setText("");
        tfNama.setText("");
        tfMerek.setText("");
        tfWarna.setText("");
        tfUkuran.setText("");
        tfHargaBeli.setText("");
        tfHargaJual.setText("");
        tfStok.setText("");
        table.clearSelection();
    }
}
