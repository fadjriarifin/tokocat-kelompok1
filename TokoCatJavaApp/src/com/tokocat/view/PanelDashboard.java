package com.tokocat.view;

import com.tokocat.config.KoneksiDB;
import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;

/**
 * Panel Dashboard Utama: KPI real-time dan tabel peringatan stok menipis.
 */
public class PanelDashboard extends JPanel {
    private final JLabel lblProduk = new JLabel("0");
    private final JLabel lblMenipis = new JLabel("0");
    private final JLabel lblOmzet = new JLabel("Rp 0");
    private final JLabel lblLaba = new JLabel("Rp 0");
    private final DefaultTableModel modelStok;

    public PanelDashboard() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel("Dashboard Sistem Informasi Penjualan Toko Cat");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        JLabel sub = new JLabel("Ringkasan operasional real-time terhubung ke database MySQL (db_toko_cat)");
        sub.setFont(UITheme.FONT_SUB);
        sub.setForeground(UITheme.TEXT_MUTED);
        titles.add(title);
        titles.add(sub);
        JButton btnRefresh = UITheme.createButton("Refresh Data", UITheme.PRIMARY);
        btnRefresh.addActionListener(e -> loadData());
        header.add(titles, BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // KPI + Table wrapper
        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(makeKpiCard("Jenis Produk Cat", lblProduk, UITheme.PRIMARY));
        kpiGrid.add(makeKpiCard("Perlu Restock (<= 5)", lblMenipis, UITheme.WARNING));
        kpiGrid.add(makeKpiCard("Total Omzet Penjualan", lblOmzet, UITheme.SUCCESS));
        kpiGrid.add(makeKpiCard("Total Keuntungan Bersih", lblLaba, UITheme.PURPLE));
        center.add(kpiGrid, BorderLayout.NORTH);

        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        JLabel tblTitle = new JLabel("Peringatan Stok Cat (Sumber: VIEW laporan_stok_cat)");
        tblTitle.setFont(UITheme.FONT_SECTION);
        tblTitle.setForeground(UITheme.TEXT_DARK);
        tableCard.add(tblTitle, BorderLayout.NORTH);

        modelStok = new DefaultTableModel(
                new String[]{"Kode Cat", "Nama Cat", "Merek", "Warna", "Stok", "Status Stok"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable tbl = new JTable(modelStok);
        UITheme.styleTable(tbl, new Color(30, 41, 59));
        tableCard.add(new JScrollPane(tbl), BorderLayout.CENTER);
        center.add(tableCard, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);
        loadData();
    }

    private JPanel makeKpiCard(String title, JLabel valLabel, Color accent) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new MatteBorder(0, 5, 0, 0, accent),
                new CompoundBorder(
                        new LineBorder(new Color(203, 213, 225), 1),
                        new EmptyBorder(12, 14, 12, 14)
                )
        ));
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(UITheme.TEXT_MUTED);
        valLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        valLabel.setForeground(UITheme.TEXT_DARK);
        card.add(lbl);
        card.add(valLabel);
        return card;
    }

    public final void loadData() {
        try (Connection c = KoneksiDB.getConnection()) {
            try (Statement st = c.createStatement()) {
                ResultSet rs1 = st.executeQuery("SELECT COUNT(*) AS jml, SUM(CASE WHEN stok <= 5 THEN 1 ELSE 0 END) AS tipis FROM master_cat");
                if (rs1.next()) {
                    lblProduk.setText(rs1.getInt("jml") + " Produk");
                    lblMenipis.setText(rs1.getInt("tipis") + " Produk");
                }
                ResultSet rs2 = st.executeQuery("SELECT COALESCE(SUM(total_pendapatan),0) AS omzet, COALESCE(SUM(keuntungan_bersih),0) AS laba FROM laporan_keuntungan");
                if (rs2.next()) {
                    lblOmzet.setText(UITheme.formatRupiah(rs2.getDouble("omzet")));
                    lblLaba.setText(UITheme.formatRupiah(rs2.getDouble("laba")));
                }
                modelStok.setRowCount(0);
                ResultSet rs3 = st.executeQuery("SELECT kode_cat, nama_cat, merek, warna, stok, satuan, status_stok FROM laporan_stok_cat");
                while (rs3.next()) {
                    modelStok.addRow(new Object[]{
                        rs3.getString("kode_cat"),
                        rs3.getString("nama_cat"),
                        rs3.getString("merek"),
                        rs3.getString("warna"),
                        rs3.getInt("stok") + " " + rs3.getString("satuan"),
                        rs3.getString("status_stok")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat dashboard: " + ex.getMessage(),
                    "Koneksi Database", JOptionPane.WARNING_MESSAGE);
        }
    }
}
