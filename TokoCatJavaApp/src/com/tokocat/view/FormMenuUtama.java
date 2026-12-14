package com.tokocat.view;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.*;

/**
 * JFrame Menu Utama Aplikasi Desktop Toko Cat (Kelompok 1).
 * Jalankan file ini di Visual Studio Code (Run Java).
 */
public class FormMenuUtama extends JFrame {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final PanelDashboard panelDashboard = new PanelDashboard();
    private final PanelMasterCat panelMasterCat = new PanelMasterCat();
    private final PanelMasterLain panelMasterLain = new PanelMasterLain();
    private final PanelTransaksiPenjualan panelPenjualan = new PanelTransaksiPenjualan();
    private final PanelTransaksiPembelian panelPembelian = new PanelTransaksiPembelian();
    private final PanelTransaksiRetur panelRetur = new PanelTransaksiRetur();
    private final PanelLaporan panelLaporan = new PanelLaporan();

    public FormMenuUtama() {
        setTitle("Sistem Informasi Penjualan Toko Cat - Kelompok 1 (Java Swing + MySQL)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(UITheme.SIDEBAR_DARK);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(16, 12, 16, 12));

        JLabel brand = new JLabel("TOKO CAT JAYA");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 17));
        brand.setForeground(new Color(56, 189, 248));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subBrand = new JLabel("Java Desktop + db_toko_cat");
        subBrand.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subBrand.setForeground(new Color(148, 163, 184));
        subBrand.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(brand);
        sidebar.add(subBrand);
        sidebar.add(Box.createVerticalStrut(14));

        addNavButton(sidebar, "DASHBOARD", "Dashboard Utama");
        addGroupLabel(sidebar, "MASTER DATA (3 TABEL)");
        addNavButton(sidebar, "MASTER_CAT", "Master Data Cat");
        addNavButton(sidebar, "MASTER_LAIN", "Pelanggan & Supplier");
        addGroupLabel(sidebar, "TRANSAKSI (3 TABEL)");
        addNavButton(sidebar, "PENJUALAN", "Transaksi Penjualan");
        addNavButton(sidebar, "PEMBELIAN", "Transaksi Pembelian");
        addNavButton(sidebar, "RETUR", "Transaksi Retur");
        addGroupLabel(sidebar, "LAPORAN (4 VIEW)");
        addNavButton(sidebar, "LAPORAN", "Laporan & Keuntungan");

        sidebar.add(Box.createVerticalGlue());

        // Content Cards
        contentPanel.add(panelDashboard, "DASHBOARD");
        contentPanel.add(panelMasterCat, "MASTER_CAT");
        contentPanel.add(panelMasterLain, "MASTER_LAIN");
        contentPanel.add(panelPenjualan, "PENJUALAN");
        contentPanel.add(panelPembelian, "PEMBELIAN");
        contentPanel.add(panelRetur, "RETUR");
        contentPanel.add(panelLaporan, "LAPORAN");

        // Status Bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(226, 232, 240));
        statusBar.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(203, 213, 225)),
                new EmptyBorder(6, 14, 6, 14)
        ));
        JLabel leftStatus = new JLabel("Database: jdbc:mysql://localhost:3306/db_toko_cat");
        leftStatus.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JLabel rightStatus = new JLabel("Kelompok 1 : Toko Cat | Daffa Zainul Abidin - Raihan Rasya Darmawan - Fadjri Arifin");
        rightStatus.setFont(new Font("Segoe UI", Font.BOLD, 11));
        statusBar.add(leftStatus, BorderLayout.WEST);
        statusBar.add(rightStatus, BorderLayout.EAST);

        add(sidebar, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);

        switchPanel("DASHBOARD");
    }

    private void addGroupLabel(JPanel sidebar, String text) {
        sidebar.add(Box.createVerticalStrut(12));
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(new Color(100, 116, 139));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(lbl);
        sidebar.add(Box.createVerticalStrut(4));
    }

    private void addNavButton(JPanel sidebar, String key, String text) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(UITheme.SIDEBAR_BTN);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> switchPanel(key));
        navButtons.put(key, btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private void switchPanel(String key) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setBackground(active ? UITheme.PRIMARY : UITheme.SIDEBAR_BTN);
            entry.getValue().setForeground(active ? Color.WHITE : new Color(226, 232, 240));
        }
        switch (key) {
            case "DASHBOARD" -> panelDashboard.loadData();
            case "MASTER_CAT" -> panelMasterCat.loadTable("");
            case "MASTER_LAIN" -> panelMasterLain.loadData();
            case "PENJUALAN" -> panelPenjualan.loadData();
            case "PEMBELIAN" -> panelPembelian.loadData();
            case "RETUR" -> panelRetur.loadData();
            case "LAPORAN" -> panelLaporan.loadData();
        }
        cardLayout.show(contentPanel, key);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new FormMenuUtama().setVisible(true));
    }
}
