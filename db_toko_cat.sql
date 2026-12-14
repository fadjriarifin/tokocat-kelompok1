-- MariaDB dump 10.19  Distrib 10.4.32-MariaDB, for Win64 (AMD64)
--
-- Host: localhost    Database: db_toko_cat
-- ------------------------------------------------------
-- Server version	10.4.32-MariaDB

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `db_toko_cat`
--

CREATE DATABASE IF NOT EXISTS `db_toko_cat` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */;

USE `db_toko_cat`;

--
-- Temporary table structure for view `laporan_keuntungan`
--

DROP TABLE IF EXISTS `laporan_keuntungan`;
/*!50001 DROP VIEW IF EXISTS `laporan_keuntungan`*/;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8;
/*!50001 CREATE VIEW `laporan_keuntungan` AS SELECT
 1 AS `id_penjualan`,
  1 AS `tanggal_penjualan`,
  1 AS `kode_cat`,
  1 AS `nama_cat`,
  1 AS `merek`,
  1 AS `jumlah`,
  1 AS `harga_beli`,
  1 AS `harga_jual`,
  1 AS `total_modal`,
  1 AS `total_pendapatan`,
  1 AS `keuntungan_bersih`,
  1 AS `status_pembayaran` */;
SET character_set_client = @saved_cs_client;

--
-- Temporary table structure for view `laporan_pembelian_supplier`
--

DROP TABLE IF EXISTS `laporan_pembelian_supplier`;
/*!50001 DROP VIEW IF EXISTS `laporan_pembelian_supplier`*/;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8;
/*!50001 CREATE VIEW `laporan_pembelian_supplier` AS SELECT
 1 AS `id_pembelian`,
  1 AS `tanggal_pembelian`,
  1 AS `nama_supplier`,
  1 AS `kontak_person`,
  1 AS `kode_cat`,
  1 AS `nama_cat`,
  1 AS `merek`,
  1 AS `jumlah_masuk`,
  1 AS `harga_beli_satuan`,
  1 AS `total_harga`,
  1 AS `status_penerimaan` */;
SET character_set_client = @saved_cs_client;

--
-- Temporary table structure for view `laporan_penjualan_harian`
--

DROP TABLE IF EXISTS `laporan_penjualan_harian`;
/*!50001 DROP VIEW IF EXISTS `laporan_penjualan_harian`*/;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8;
/*!50001 CREATE VIEW `laporan_penjualan_harian` AS SELECT
 1 AS `id_penjualan`,
  1 AS `tanggal_penjualan`,
  1 AS `nama_pelanggan`,
  1 AS `jenis_pelanggan`,
  1 AS `kode_cat`,
  1 AS `nama_cat`,
  1 AS `merek`,
  1 AS `warna`,
  1 AS `ukuran_kemasan`,
  1 AS `jumlah`,
  1 AS `harga_beli`,
  1 AS `harga_jual`,
  1 AS `total_bayar`,
  1 AS `keuntungan`,
  1 AS `metode_pembayaran`,
  1 AS `status_pembayaran` */;
SET character_set_client = @saved_cs_client;

--
-- Temporary table structure for view `laporan_stok_cat`
--

DROP TABLE IF EXISTS `laporan_stok_cat`;
/*!50001 DROP VIEW IF EXISTS `laporan_stok_cat`*/;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8;
/*!50001 CREATE VIEW `laporan_stok_cat` AS SELECT
 1 AS `kode_cat`,
  1 AS `nama_cat`,
  1 AS `merek`,
  1 AS `jenis_cat`,
  1 AS `warna`,
  1 AS `ukuran_kemasan`,
  1 AS `stok`,
  1 AS `satuan`,
  1 AS `harga_beli`,
  1 AS `harga_jual`,
  1 AS `nilai_aset_stok`,
  1 AS `status_stok` */;
SET character_set_client = @saved_cs_client;

--
-- Table structure for table `master_cat`
--

DROP TABLE IF EXISTS `master_cat`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `master_cat` (
  `id_cat` int(11) NOT NULL AUTO_INCREMENT,
  `kode_cat` varchar(15) NOT NULL,
  `nama_cat` varchar(100) NOT NULL,
  `merek` varchar(50) NOT NULL,
  `jenis_cat` enum('Tembok Interior','Tembok Eksterior','Kayu & Besi','Waterproofing','Primer/Dasar') NOT NULL,
  `warna` varchar(40) NOT NULL,
  `ukuran_kemasan` varchar(20) NOT NULL,
  `harga_beli` decimal(12,2) NOT NULL,
  `harga_jual` decimal(12,2) NOT NULL,
  `stok` int(11) NOT NULL DEFAULT 0,
  `satuan` varchar(20) NOT NULL DEFAULT 'Kaleng',
  `foto_url` varchar(255) DEFAULT NULL,
  `bg_color` varchar(20) DEFAULT NULL,
  PRIMARY KEY (`id_cat`),
  UNIQUE KEY `kode_cat` (`kode_cat`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `master_cat`
--

LOCK TABLES `master_cat` WRITE;
/*!40000 ALTER TABLE `master_cat` DISABLE KEYS */;
INSERT INTO `master_cat` VALUES (1,'CAT-001','Dulux Catylac Interior','Dulux','Tembok Interior','Putih Salju','5 Kg',100000.00,120000.00,27,'Galon',NULL,NULL),(2,'CAT-002','Nippon Weatherbond','Nippon Paint','Tembok Eksterior','Hijau Daun','2.5 Liter',185000.00,225000.00,9,'Kaleng',NULL,'#4da852'),(3,'CAT-003','Avian Cat Kayu & Besi','Avian','Kayu & Besi','Hitam Mengkilap','1 Kg',100000.00,120000.00,8,'Kaleng',NULL,NULL),(4,'CAT-004','No Drop Pelapis Anti Bocor','Avian','Waterproofing','Biru Langit','4 Kg',160000.00,198000.00,13,'Galon',NULL,NULL),(5,'CAT-005','Jotun Majestic True Beauty','Jotun','Tembok Interior','Krem Hangat','2.5 Liter',100000.00,120000.00,8,'Kaleng',NULL,NULL),(6,'CAT-06','Ungu Janda ','mantap','Tembok Interior','Ungu','3',90000.00,100000.00,6,'Kaleng','/assets/images/cat-ungu.jpg','#7c4dff'),(7,'CAT-007','pink mantap','sjdjasnd','Primer/Dasar','Pink','5',200000.00,250000.00,14,'Kaleng','/assets/images/cat-pink.jpg','#f07c8e');
/*!40000 ALTER TABLE `master_cat` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `master_pelanggan`
--

DROP TABLE IF EXISTS `master_pelanggan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `master_pelanggan` (
  `id_pelanggan` int(11) NOT NULL AUTO_INCREMENT,
  `nama_pelanggan` varchar(100) NOT NULL,
  `jenis_pelanggan` enum('Umum','Kontraktor','Toko Bangunan') NOT NULL DEFAULT 'Umum',
  `no_telepon` varchar(20) NOT NULL,
  `alamat` text NOT NULL,
  PRIMARY KEY (`id_pelanggan`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `master_pelanggan`
--

LOCK TABLES `master_pelanggan` WRITE;
/*!40000 ALTER TABLE `master_pelanggan` DISABLE KEYS */;
INSERT INTO `master_pelanggan` VALUES (1,'Budi Santoso','Umum','081234567890','Jl. Merdeka No. 12, Jakarta Selatan'),(2,'CV Karya Mandiri','Kontraktor','081398765432','Jl. Raya Bogor KM 24, Jakarta Timur'),(3,'TB Sinar Harapan','Toko Bangunan','082111223344','Jl. Sudirman No. 88, Bekasi'),(4,'Siti Aminah','Umum','085677889900','Komplek Griya Indah Blok C4, Depok'),(5,'PT Bangun Nusantara','Kontraktor','081122334455','Jl. Gatot Subroto Kav. 15, Jakarta Pusat'),(6,'fadjri','Umum','085179892680','Jl. Kunciran Mas V, RT.06/RW.07, Kunciran Indah, Kec. Pinang'),(7,'fadjri','Umum','085179892680','Jl. Kunciran Mas V, RT.06/RW.07, Kunciran Indah, Kec. Pinang');
/*!40000 ALTER TABLE `master_pelanggan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `master_supplier`
--

DROP TABLE IF EXISTS `master_supplier`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `master_supplier` (
  `id_supplier` int(11) NOT NULL AUTO_INCREMENT,
  `nama_supplier` varchar(100) NOT NULL,
  `kontak_person` varchar(100) NOT NULL,
  `no_telepon` varchar(20) NOT NULL,
  `alamat` text NOT NULL,
  PRIMARY KEY (`id_supplier`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `master_supplier`
--

LOCK TABLES `master_supplier` WRITE;
/*!40000 ALTER TABLE `master_supplier` DISABLE KEYS */;
INSERT INTO `master_supplier` VALUES (1,'PT AkzoNobel Decorative Paints','Hendra Wijaya','021-5551001','Kawasan Industri Cikarang Blok A2'),(2,'PT Nipsea Paint and Chemicals','Rina Kusuma','021-5552002','Jl. Ancol Barat I No. 20, Jakarta Utara'),(3,'PT Avia Avian Tbk','Dedi Kurniawan','021-5553003','Jl. Raya Serpong KM 8, Tangerang'),(4,'PT Jotun Indonesia','Maya Putri','021-5554004','Kawasan Industri MM2100, Bekasi');
/*!40000 ALTER TABLE `master_supplier` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transaksi_pembelian`
--

DROP TABLE IF EXISTS `transaksi_pembelian`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `transaksi_pembelian` (
  `id_pembelian` int(11) NOT NULL AUTO_INCREMENT,
  `tanggal_pembelian` datetime NOT NULL,
  `id_supplier` int(11) NOT NULL,
  `id_cat` int(11) NOT NULL,
  `jumlah_masuk` int(11) NOT NULL,
  `harga_beli_satuan` decimal(12,2) NOT NULL,
  `total_harga` decimal(14,2) NOT NULL,
  `status_penerimaan` enum('Diterima','Proses','Batal') NOT NULL DEFAULT 'Diterima',
  PRIMARY KEY (`id_pembelian`),
  KEY `fk_pembelian_supplier` (`id_supplier`),
  KEY `fk_pembelian_cat` (`id_cat`),
  CONSTRAINT `fk_pembelian_cat` FOREIGN KEY (`id_cat`) REFERENCES `master_cat` (`id_cat`) ON UPDATE CASCADE,
  CONSTRAINT `fk_pembelian_supplier` FOREIGN KEY (`id_supplier`) REFERENCES `master_supplier` (`id_supplier`) ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transaksi_pembelian`
--

LOCK TABLES `transaksi_pembelian` WRITE;
/*!40000 ALTER TABLE `transaksi_pembelian` DISABLE KEYS */;
INSERT INTO `transaksi_pembelian` VALUES (1,'2026-11-15 08:30:00',1,1,20,115000.00,2300000.00,'Diterima'),(2,'2026-11-16 09:45:00',2,2,10,185000.00,1850000.00,'Diterima'),(3,'2026-11-17 14:10:00',3,4,15,160000.00,2400000.00,'Diterima'),(4,'2026-11-18 10:00:00',4,5,10,210000.00,2100000.00,'Proses');
/*!40000 ALTER TABLE `transaksi_pembelian` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transaksi_penjualan`
--

DROP TABLE IF EXISTS `transaksi_penjualan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `transaksi_penjualan` (
  `id_penjualan` int(11) NOT NULL AUTO_INCREMENT,
  `tanggal_penjualan` datetime NOT NULL,
  `id_pelanggan` int(11) NOT NULL,
  `id_cat` int(11) NOT NULL,
  `jumlah` int(11) NOT NULL,
  `harga_satuan` decimal(12,2) NOT NULL,
  `total_bayar` decimal(14,2) NOT NULL,
  `metode_pembayaran` enum('Tunai','Transfer Bank','QRIS','Kredit') NOT NULL DEFAULT 'Tunai',
  `status_pembayaran` enum('Lunas','Belum Lunas') NOT NULL DEFAULT 'Lunas',
  `keterangan` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_penjualan`),
  KEY `fk_penjualan_pelanggan` (`id_pelanggan`),
  KEY `fk_penjualan_cat` (`id_cat`),
  CONSTRAINT `fk_penjualan_cat` FOREIGN KEY (`id_cat`) REFERENCES `master_cat` (`id_cat`) ON UPDATE CASCADE,
  CONSTRAINT `fk_penjualan_pelanggan` FOREIGN KEY (`id_pelanggan`) REFERENCES `master_pelanggan` (`id_pelanggan`) ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transaksi_penjualan`
--

LOCK TABLES `transaksi_penjualan` WRITE;
/*!40000 ALTER TABLE `transaksi_penjualan` DISABLE KEYS */;
INSERT INTO `transaksi_penjualan` VALUES (1,'2026-11-20 09:15:00',1,1,2,145000.00,290000.00,'Tunai','Lunas','Pembelian cat kamar'),(2,'2026-11-21 13:40:00',2,2,4,225000.00,900000.00,'Transfer Bank','Lunas','Proyek renovasi ruko'),(3,'2026-11-22 10:20:00',4,4,2,198000.00,396000.00,'QRIS','Lunas','Cat anti bocor atap'),(4,'2026-11-23 15:05:00',3,5,3,260000.00,780000.00,'Kredit','Lunas','Tempo 14 hari'),(5,'2026-12-10 15:24:53',6,1,1,120000.00,120000.00,'QRIS','Lunas','[QRIS TRX-261210-6513] · Warna: Putih Salju [TRX-261210-6513]'),(6,'2026-12-10 15:24:53',6,2,1,225000.00,225000.00,'QRIS','Lunas','[QRIS TRX-261210-6513] · Warna: Hijau Daun [TRX-261210-6513]'),(7,'2026-12-10 16:39:28',7,1,1,120000.00,120000.00,'QRIS','Lunas','[QRIS TRX-261210-1649] · Warna: Putih Salju [TRX-261210-1649]'),(8,'2026-12-10 16:39:28',7,2,1,225000.00,225000.00,'QRIS','Lunas','[QRIS TRX-261210-1649] · Warna: Hijau Daun [TRX-261210-1649]'),(9,'2026-12-10 16:39:28',7,3,1,120000.00,120000.00,'QRIS','Lunas','[QRIS TRX-261210-1649] · Warna: Hitam Mengkilap [TRX-261210-1649]');
/*!40000 ALTER TABLE `transaksi_penjualan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transaksi_retur`
--

DROP TABLE IF EXISTS `transaksi_retur`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `transaksi_retur` (
  `id_retur` int(11) NOT NULL AUTO_INCREMENT,
  `tanggal_retur` datetime NOT NULL,
  `id_penjualan` int(11) NOT NULL,
  `id_pelanggan` int(11) NOT NULL,
  `id_cat` int(11) NOT NULL,
  `jumlah_retur` int(11) NOT NULL,
  `total_harga` decimal(14,2) NOT NULL DEFAULT 0.00,
  `alasan_retur` enum('Salah Warna','Kemasan Rusak','Salah Ukuran','Lainnya') NOT NULL,
  `status_retur` enum('Diproses','Tukar Barang','Refund Dana') NOT NULL DEFAULT 'Tukar Barang',
  PRIMARY KEY (`id_retur`),
  KEY `fk_retur_penjualan` (`id_penjualan`),
  KEY `fk_retur_pelanggan` (`id_pelanggan`),
  KEY `fk_retur_cat` (`id_cat`),
  CONSTRAINT `fk_retur_cat` FOREIGN KEY (`id_cat`) REFERENCES `master_cat` (`id_cat`) ON UPDATE CASCADE,
  CONSTRAINT `fk_retur_pelanggan` FOREIGN KEY (`id_pelanggan`) REFERENCES `master_pelanggan` (`id_pelanggan`) ON UPDATE CASCADE,
  CONSTRAINT `fk_retur_penjualan` FOREIGN KEY (`id_penjualan`) REFERENCES `transaksi_penjualan` (`id_penjualan`) ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transaksi_retur`
--

LOCK TABLES `transaksi_retur` WRITE;
/*!40000 ALTER TABLE `transaksi_retur` DISABLE KEYS */;
INSERT INTO `transaksi_retur` VALUES (1,'2026-11-21 10:00:00',1,1,1,1,145000.00,'Salah Warna','Tukar Barang'),(2,'2026-11-22 14:30:00',2,2,2,1,225000.00,'Kemasan Rusak','Tukar Barang'),(3,'2026-11-23 16:15:00',3,4,4,1,198000.00,'Salah Ukuran','Refund Dana'),(4,'2026-11-24 09:45:00',4,3,5,1,260000.00,'Kemasan Rusak','Tukar Barang');
/*!40000 ALTER TABLE `transaksi_retur` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'db_toko_cat'
--

--
-- Current Database: `db_toko_cat`
--

USE `db_toko_cat`;

--
-- Final view structure for view `laporan_keuntungan`
--

/*!50001 DROP VIEW IF EXISTS `laporan_keuntungan`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_general_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50001 VIEW `laporan_keuntungan` AS select `tp`.`id_penjualan` AS `id_penjualan`,`tp`.`tanggal_penjualan` AS `tanggal_penjualan`,`mc`.`kode_cat` AS `kode_cat`,`mc`.`nama_cat` AS `nama_cat`,`mc`.`merek` AS `merek`,`tp`.`jumlah` AS `jumlah`,`mc`.`harga_beli` AS `harga_beli`,`tp`.`harga_satuan` AS `harga_jual`,`mc`.`harga_beli` * `tp`.`jumlah` AS `total_modal`,`tp`.`total_bayar` AS `total_pendapatan`,`tp`.`total_bayar` - `mc`.`harga_beli` * `tp`.`jumlah` AS `keuntungan_bersih`,`tp`.`status_pembayaran` AS `status_pembayaran` from (`transaksi_penjualan` `tp` join `master_cat` `mc` on(`tp`.`id_cat` = `mc`.`id_cat`)) order by `tp`.`tanggal_penjualan` desc,`tp`.`id_penjualan` desc */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `laporan_pembelian_supplier`
--

/*!50001 DROP VIEW IF EXISTS `laporan_pembelian_supplier`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_general_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50001 VIEW `laporan_pembelian_supplier` AS select `tb`.`id_pembelian` AS `id_pembelian`,`tb`.`tanggal_pembelian` AS `tanggal_pembelian`,`ms`.`nama_supplier` AS `nama_supplier`,`ms`.`kontak_person` AS `kontak_person`,`mc`.`kode_cat` AS `kode_cat`,`mc`.`nama_cat` AS `nama_cat`,`mc`.`merek` AS `merek`,`tb`.`jumlah_masuk` AS `jumlah_masuk`,`tb`.`harga_beli_satuan` AS `harga_beli_satuan`,`tb`.`total_harga` AS `total_harga`,`tb`.`status_penerimaan` AS `status_penerimaan` from ((`transaksi_pembelian` `tb` join `master_supplier` `ms` on(`tb`.`id_supplier` = `ms`.`id_supplier`)) join `master_cat` `mc` on(`tb`.`id_cat` = `mc`.`id_cat`)) order by `tb`.`tanggal_pembelian` desc,`tb`.`id_pembelian` desc */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `laporan_penjualan_harian`
--

/*!50001 DROP VIEW IF EXISTS `laporan_penjualan_harian`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_general_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50001 VIEW `laporan_penjualan_harian` AS select `tp`.`id_penjualan` AS `id_penjualan`,`tp`.`tanggal_penjualan` AS `tanggal_penjualan`,`mp`.`nama_pelanggan` AS `nama_pelanggan`,`mp`.`jenis_pelanggan` AS `jenis_pelanggan`,`mc`.`kode_cat` AS `kode_cat`,`mc`.`nama_cat` AS `nama_cat`,`mc`.`merek` AS `merek`,`mc`.`warna` AS `warna`,`mc`.`ukuran_kemasan` AS `ukuran_kemasan`,`tp`.`jumlah` AS `jumlah`,`mc`.`harga_beli` AS `harga_beli`,`tp`.`harga_satuan` AS `harga_jual`,`tp`.`total_bayar` AS `total_bayar`,(`tp`.`harga_satuan` - `mc`.`harga_beli`) * `tp`.`jumlah` AS `keuntungan`,`tp`.`metode_pembayaran` AS `metode_pembayaran`,`tp`.`status_pembayaran` AS `status_pembayaran` from ((`transaksi_penjualan` `tp` join `master_pelanggan` `mp` on(`tp`.`id_pelanggan` = `mp`.`id_pelanggan`)) join `master_cat` `mc` on(`tp`.`id_cat` = `mc`.`id_cat`)) order by `tp`.`tanggal_penjualan` desc,`tp`.`id_penjualan` desc */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `laporan_stok_cat`
--

/*!50001 DROP VIEW IF EXISTS `laporan_stok_cat`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_unicode_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50001 VIEW `laporan_stok_cat` AS select `master_cat`.`kode_cat` AS `kode_cat`,`master_cat`.`nama_cat` AS `nama_cat`,`master_cat`.`merek` AS `merek`,`master_cat`.`jenis_cat` AS `jenis_cat`,`master_cat`.`warna` AS `warna`,`master_cat`.`ukuran_kemasan` AS `ukuran_kemasan`,`master_cat`.`stok` AS `stok`,`master_cat`.`satuan` AS `satuan`,`master_cat`.`harga_beli` AS `harga_beli`,`master_cat`.`harga_jual` AS `harga_jual`,`master_cat`.`stok` * `master_cat`.`harga_beli` AS `nilai_aset_stok`,case when `master_cat`.`stok` <= 5 then 'Stok Menipis (Perlu Restock)' else 'Stok Aman' end AS `status_stok` from `master_cat` order by `master_cat`.`stok`,`master_cat`.`nama_cat` */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-14 19:45:53