package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Panel CRUD Master Pelanggan dan Master Supplier dalam 1 layar bertab.
 */
public class PanelMasterLain extends JPanel {
    // Pelanggan
    private final JTextField pId = UITheme.createField(false);
    private final JTextField pNama = UITheme.createField(true);
    private final JComboBox<String> pJenis = new JComboBox<>(new String[]{"Umum", "Kontraktor", "Toko Bangunan"});
    private final JTextField pTelp = UITheme.createField(true);
    private final JTextField pAlamat = UITheme.createField(true);
    private final DefaultTableModel modelPelanggan;

    // Supplier
    private final JTextField sId = UITheme.createField(false);
    private final JTextField sNama = UITheme.createField(true);
    private final JTextField sKontak = UITheme.createField(true);
    private final JTextField sTelp = UITheme.createField(true);
    private final JTextField sAlamat = UITheme.createField(true);
    private final DefaultTableModel modelSupplier;

    public PanelMasterLain() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("Master Pelanggan & Supplier");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        modelPelanggan = new DefaultTableModel(new String[]{"ID Pelanggan", "Nama Pelanggan", "Jenis", "Telepon", "Alamat"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        modelSupplier = new DefaultTableModel(new String[]{"ID Supplier", "Nama Supplier", "Kontak Person", "Telepon", "Alamat"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_LABEL);
        tabs.addTab("Master Pelanggan (master_pelanggan)", buildPelangganTab());
        tabs.addTab("Master Supplier (master_supplier)", buildSupplierTab());
        add(tabs, BorderLayout.CENTER);

        loadData();
    }

    private JPanel buildPelangganTab() {
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setBackground(UITheme.BG_LIGHT);
        wrap.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new BorderLayout(0, 10));
        JPanel grid = new JPanel(new GridLayout(2, 3, 10, 8));
        grid.setOpaque(false);
        grid.add(UITheme.labeledField("ID Pelanggan (PK)", pId));
        grid.add(UITheme.labeledField("Nama Pelanggan", pNama));
        grid.add(UITheme.labeledField("Jenis Pelanggan", pJenis));
        grid.add(UITheme.labeledField("No. Telepon", pTelp));
        grid.add(UITheme.labeledField("Alamat", pAlamat));
        grid.add(new JPanel() {{ setOpaque(false); }});
        form.add(grid, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton bSave = UITheme.createButton("+ Simpan Pelanggan", UITheme.PRIMARY);
        JButton bReset = UITheme.createButton("Reset", UITheme.SLATE);
        btns.add(bSave);
        btns.add(bReset);
        form.add(btns, BorderLayout.SOUTH);

        JTable tbl = new JTable(modelPelanggan);
        UITheme.styleTable(tbl, new Color(30, 41, 59));
        JPanel tblCard = UITheme.createCardPanel();
        tblCard.setLayout(new BorderLayout());
        tblCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        bSave.addActionListener(e -> {
            try (Connection c = KoneksiDB.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO master_pelanggan (nama_pelanggan, jenis_pelanggan, no_telepon, alamat) VALUES (?,?,?,?)")) {
                ps.setString(1, pNama.getText().trim());
                ps.setString(2, pJenis.getSelectedItem().toString());
                ps.setString(3, pTelp.getText().trim());
                ps.setString(4, pAlamat.getText().trim());
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Pelanggan berhasil ditambahkan!");
                pId.setText(""); pNama.setText(""); pTelp.setText(""); pAlamat.setText("");
                loadData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal simpan pelanggan: " + ex.getMessage());
            }
        });
        bReset.addActionListener(e -> {
            pId.setText(""); pNama.setText(""); pTelp.setText(""); pAlamat.setText("");
        });
        tbl.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int r = tbl.getSelectedRow();
                if (r >= 0) {
                    pId.setText(modelPelanggan.getValueAt(r, 0).toString());
                    pNama.setText(modelPelanggan.getValueAt(r, 1).toString());
                    pJenis.setSelectedItem(modelPelanggan.getValueAt(r, 2).toString());
                    pTelp.setText(modelPelanggan.getValueAt(r, 3).toString());
                    pAlamat.setText(modelPelanggan.getValueAt(r, 4).toString());
                }
            }
        });

        wrap.add(form, BorderLayout.NORTH);
        wrap.add(tblCard, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel buildSupplierTab() {
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setBackground(UITheme.BG_LIGHT);
        wrap.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel form = UITheme.createCardPanel();
        form.setLayout(new BorderLayout(0, 10));
        JPanel grid = new JPanel(new GridLayout(2, 3, 10, 8));
        grid.setOpaque(false);
        grid.add(UITheme.labeledField("ID Supplier (PK)", sId));
        grid.add(UITheme.labeledField("Nama Supplier", sNama));
        grid.add(UITheme.labeledField("Kontak Person", sKontak));
        grid.add(UITheme.labeledField("No. Telepon", sTelp));
        grid.add(UITheme.labeledField("Alamat", sAlamat));
        grid.add(new JPanel() {{ setOpaque(false); }});
        form.add(grid, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        JButton bSave = UITheme.createButton("+ Simpan Supplier", UITheme.PRIMARY);
        JButton bReset = UITheme.createButton("Reset", UITheme.SLATE);
        btns.add(bSave);
        btns.add(bReset);
        form.add(btns, BorderLayout.SOUTH);

        JTable tbl = new JTable(modelSupplier);
        UITheme.styleTable(tbl, new Color(30, 41, 59));
        JPanel tblCard = UITheme.createCardPanel();
        tblCard.setLayout(new BorderLayout());
        tblCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        bSave.addActionListener(e -> {
            try (Connection c = KoneksiDB.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO master_supplier (nama_supplier, kontak_person, no_telepon, alamat) VALUES (?,?,?,?)")) {
                ps.setString(1, sNama.getText().trim());
                ps.setString(2, sKontak.getText().trim());
                ps.setString(3, sTelp.getText().trim());
                ps.setString(4, sAlamat.getText().trim());
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Supplier berhasil ditambahkan!");
                sId.setText(""); sNama.setText(""); sKontak.setText(""); sTelp.setText(""); sAlamat.setText("");
                loadData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal simpan supplier: " + ex.getMessage());
            }
        });
        bReset.addActionListener(e -> {
            sId.setText(""); sNama.setText(""); sKontak.setText(""); sTelp.setText(""); sAlamat.setText("");
        });
        tbl.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int r = tbl.getSelectedRow();
                if (r >= 0) {
                    sId.setText(modelSupplier.getValueAt(r, 0).toString());
                    sNama.setText(modelSupplier.getValueAt(r, 1).toString());
                    sKontak.setText(modelSupplier.getValueAt(r, 2).toString());
                    sTelp.setText(modelSupplier.getValueAt(r, 3).toString());
                    sAlamat.setText(modelSupplier.getValueAt(r, 4).toString());
                }
            }
        });

        wrap.add(form, BorderLayout.NORTH);
        wrap.add(tblCard, BorderLayout.CENTER);
        return wrap;
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection(); Statement st = c.createStatement()) {
            modelPelanggan.setRowCount(0);
            ResultSet rp = st.executeQuery("SELECT * FROM master_pelanggan ORDER BY id_pelanggan ASC");
            while (rp.next()) {
                modelPelanggan.addRow(new Object[]{
                    rp.getInt("id_pelanggan"), rp.getString("nama_pelanggan"),
                    rp.getString("jenis_pelanggan"), rp.getString("no_telepon"), rp.getString("alamat")
                });
            }
            modelSupplier.setRowCount(0);
            ResultSet rs = st.executeQuery("SELECT * FROM master_supplier ORDER BY id_supplier ASC");
            while (rs.next()) {
                modelSupplier.addRow(new Object[]{
                    rs.getInt("id_supplier"), rs.getString("nama_supplier"),
                    rs.getString("kontak_person"), rs.getString("no_telepon"), rs.getString("alamat")
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error load master lain: " + ex.getMessage());
        }
    }
}
