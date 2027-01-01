-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: localhost:3306
-- Generation Time: Jan 01, 2027 at 04:41 PM
-- Server version: 8.4.3
-- PHP Version: 8.3.38

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

CREATE DATABASE IF NOT EXISTS `mama_danes`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
USE `mama_danes`;

--
-- Database: `mama_danes`
--

-- --------------------------------------------------------

--
-- Table structure for table `detail_pembelian`
--

CREATE TABLE `detail_pembelian` (
  `kode_pembelian` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `kode_produk` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `jumlah` decimal(18,3) NOT NULL,
  `harga_satuan` decimal(18,2) NOT NULL,
  `total_beli` decimal(32,2) NOT NULL
) ;

-- --------------------------------------------------------

--
-- Table structure for table `detail_penjualan`
--

CREATE TABLE `detail_penjualan` (
  `kode_penjualan` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `kode_produk` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `jumlah` decimal(18,3) NOT NULL,
  `harga_satuan` decimal(18,2) NOT NULL,
  `isi_paket` int NOT NULL DEFAULT '1'
) ;

-- --------------------------------------------------------

--
-- Table structure for table `pembelian`
--

CREATE TABLE `pembelian` (
  `kode` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `tanggal` date NOT NULL,
  `dibuat_oleh` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `keterangan` text COLLATE utf8mb4_0900_as_ci NOT NULL,
  `urutan_catat` bigint UNSIGNED NOT NULL,
  `disimpan` tinyint(1) NOT NULL DEFAULT '1',
  `dibatalkan` tinyint(1) NOT NULL DEFAULT '0'
) ;

-- --------------------------------------------------------

--
-- Table structure for table `pengguna`
--

CREATE TABLE `pengguna` (
  `username` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_0900_as_ci NOT NULL
) ;

--
-- Dumping data for table `pengguna`
--

INSERT INTO `pengguna` (`username`, `password_hash`) VALUES
('mamadanes', 'DWxxnHewCdtCNihcLD3UMw==:Ge7fY4ktr2XA1c07kHl45WcnlXc2r8ErV4mk2gmDoF4=');

-- --------------------------------------------------------

--
-- Table structure for table `penjualan`
--

CREATE TABLE `penjualan` (
  `kode` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `tanggal` date NOT NULL,
  `dibuat_oleh` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `disimpan` tinyint(1) NOT NULL DEFAULT '1',
  `dibatalkan` tinyint(1) NOT NULL DEFAULT '0'
) ;

-- --------------------------------------------------------

--
-- Table structure for table `produk`
--

CREATE TABLE `produk` (
  `kode` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `nama` varchar(150) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `satuan` varchar(50) COLLATE utf8mb4_0900_as_ci NOT NULL,
  `harga_beli` decimal(18,2) NOT NULL,
  `harga_beli_awal` decimal(18,2) NOT NULL,
  `harga_jual` decimal(18,2) NOT NULL,
  `isi_paket` int NOT NULL DEFAULT '0',
  `harga_paket` decimal(18,2) NOT NULL DEFAULT '0.00',
  `stok` decimal(18,3) NOT NULL DEFAULT '0.000',
  `batas_bawah_stok` decimal(18,3) NOT NULL DEFAULT '0.000',
  `aktif` tinyint(1) NOT NULL DEFAULT '1',
  `dihapus` tinyint(1) NOT NULL DEFAULT '0',
  `punya_riwayat` tinyint(1) NOT NULL DEFAULT '0'
) ;

--
-- Dumping data for table `produk`
--

INSERT INTO `produk` (`kode`, `nama`, `satuan`, `harga_beli`, `harga_beli_awal`, `harga_jual`, `isi_paket`, `harga_paket`, `stok`, `batas_bawah_stok`, `aktif`, `dihapus`, `punya_riwayat`) VALUES
('PRD-0001', 'Indomie Soto', 'Bungkus', 2500.00, 2500.00, 3500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0002', 'Mie Sedaap Goreng', 'Bungkus', 3000.00, 3000.00, 3500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0003', 'Pop Mie Rasa Ayam', 'Cup', 5000.00, 5000.00, 7000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0004', 'Mie Goreng Cup', 'Cup', 5500.00, 5500.00, 7000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0005', 'Sarimie Gelas', 'Bungkus', 1000.00, 1000.00, 2000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0006', 'Mie Kremezz Shorr', 'Bungkus', 1500.00, 1500.00, 2500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0007', 'Sarden Palasari 155 g', 'Kaleng', 15000.00, 15000.00, 20000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0008', 'Superstar 16 g', 'Bungkus', 1000.00, 1000.00, 2000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0009', 'Better 27 g', 'Bungkus', 1500.00, 1500.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0010', 'Nabati Siip', 'Bungkus', 1000.00, 1000.00, 2000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0011', 'Choco Crisp', 'Pcs', 500.00, 500.00, 1000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0012', 'Biskuit', 'Pcs', 1000.00, 1000.00, 2000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0013', 'Permen', 'Pcs', 200.00, 200.00, 500.00, 0, 0.00, 20.000, 5.000, 1, 0, 0),
('PRD-0014', 'Sprite Kaleng', 'Kaleng', 3500.00, 3500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0015', 'Teh Botol Sosro Kotak 200 ml', 'Kotak', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0016', 'Floridina 350 ml', 'Botol', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0017', 'Teh Javana 350 ml', 'Botol', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0018', 'Fresh Tea 450 ml', 'Botol', 3500.00, 3500.00, 6000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0019', 'Air Mineral Prima 600 ml', 'Botol', 2500.00, 2500.00, 4000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0020', 'SariWangi isi 25', 'Kotak', 6000.00, 6000.00, 12000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0021', 'Prendjak isi 25', 'Kotak', 6500.00, 6500.00, 13000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0022', 'Teh Poci Isi 25', 'Kotak', 6000.00, 6000.00, 12000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0023', 'Teh Celup Sosro isi 30', 'Kotak', 8000.00, 8000.00, 16000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0024', 'Kopi 1 ons', 'Bungkus', 3000.00, 3000.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0025', 'Top White Coffee Sachet', 'Sachet', 1800.00, 1800.00, 2500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0026', 'Top Kopi Gula Aren Sachet', 'Sachet', 2000.00, 2000.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0027', 'Saus Sambal Indofood 135 ml', 'Botol', 4500.00, 4500.00, 6000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0028', 'Sambal ABC Sachet', 'Sachet', 800.00, 800.00, 1000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0029', 'Santan Sun Kara 65 ml', 'Bungkus', 2500.00, 2500.00, 3500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0031', 'Ajinomoto Sachet', 'Sachet', 800.00, 800.00, 1500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0032', 'Ketumbar Desaku Sachet', 'Sachet', 1000.00, 1000.00, 1500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0033', 'Kunyit Desaku Sachet', 'Sachet', 800.00, 800.00, 1500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0034', 'Cuka Makan 600 ml', 'Botol', 6500.00, 6500.00, 8500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0035', 'Pewarna Makanan 30 ml', 'Botol', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0036', 'Gula Pasir 500 g', 'Bungkus', 8000.00, 8000.00, 15000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0037', 'Garam 250 g', 'Bungkus', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0038', 'Telur', 'Butir', 2200.00, 2200.00, 2700.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0039', 'Sampo Sachet', 'Sachet', 500.00, 500.00, 1000.00, 3, 2000.00, 10.000, 5.000, 1, 0, 0),
('PRD-0040', 'Rexona Sachet', 'Sachet', 1200.00, 1200.00, 1500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0041', 'So Klin Sachet', 'Sachet', 1500.00, 1500.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0042', 'Rapika Sachet', 'Sachet', 500.00, 500.00, 1000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0043', 'Sunlight Sachet', 'Sachet', 1500.00, 1500.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0044', 'Super Pell Sachet', 'Sachet', 1500.00, 1500.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0045', 'Super Pell 750 ml', 'Pouch', 16000.00, 16000.00, 20000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0046', 'Wipol 750 ml', 'Pouch', 16000.00, 16000.00, 20000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0047', 'Ekonomi Sabun Colek 40 g', 'Bungkus', 1000.00, 1000.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0048', 'Sabun Batang Giv', 'Batang', 3500.00, 3500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0049', 'Sabun Batang K', 'Batang', 2500.00, 2500.00, 5000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0050', 'Sikat Gigi Formula Extreme Clean Single', 'Pcs', 13000.00, 13000.00, 15000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0052', 'Pembalut Isi 8', 'Bungkus', 6500.00, 6500.00, 8500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0053', 'Lem Hyperbond 3 g', 'Tube', 1500.00, 1500.00, 3000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0054', 'Spons', 'Pcs', 1000.00, 1000.00, 2000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0055', 'Paseo Tisu Wajah isi 720', 'Bungkus', 13000.00, 13000.00, 16000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0056', 'Korek Gas', 'Pcs', 5000.00, 5000.00, 7000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0057', 'Gayung', 'Pcs', 6000.00, 6000.00, 8000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0058', 'Baterai ABC isi 2', 'Pack', 10000.00, 10000.00, 12500.00, 0, 0.00, 10.000, 5.000, 1, 0, 0),
('PRD-0059', 'Masako Sachet', 'Sachet', 500.00, 500.00, 1000.00, 0, 0.00, 10.000, 5.000, 1, 0, 0);

--
-- Indexes for dumped tables
--

--
-- Indexes for table `detail_pembelian`
--
ALTER TABLE `detail_pembelian`
  ADD PRIMARY KEY (`kode_pembelian`,`kode_produk`),
  ADD KEY `idx_detail_pembelian_produk` (`kode_produk`);

--
-- Indexes for table `detail_penjualan`
--
ALTER TABLE `detail_penjualan`
  ADD PRIMARY KEY (`kode_penjualan`,`kode_produk`,`isi_paket`),
  ADD KEY `idx_detail_penjualan_nota` (`kode_penjualan`),
  ADD KEY `idx_detail_penjualan_produk` (`kode_produk`);

--
-- Indexes for table `pembelian`
--
ALTER TABLE `pembelian`
  ADD PRIMARY KEY (`kode`),
  ADD UNIQUE KEY `uk_pembelian_urutan` (`urutan_catat`),
  ADD KEY `idx_pembelian_tanggal` (`tanggal`),
  ADD KEY `idx_pembelian_pengguna` (`dibuat_oleh`);

--
-- Indexes for table `pengguna`
--
ALTER TABLE `pengguna`
  ADD PRIMARY KEY (`username`);

--
-- Indexes for table `penjualan`
--
ALTER TABLE `penjualan`
  ADD PRIMARY KEY (`kode`),
  ADD KEY `idx_penjualan_tanggal` (`tanggal`),
  ADD KEY `idx_penjualan_pengguna` (`dibuat_oleh`);

--
-- Indexes for table `produk`
--
ALTER TABLE `produk`
  ADD PRIMARY KEY (`kode`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `pembelian`
--
ALTER TABLE `pembelian`
  MODIFY `urutan_catat` bigint UNSIGNED NOT NULL AUTO_INCREMENT;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `detail_pembelian`
--
ALTER TABLE `detail_pembelian`
  ADD CONSTRAINT `fk_detail_pembelian_kode_pembelian` FOREIGN KEY (`kode_pembelian`) REFERENCES `pembelian` (`kode`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  ADD CONSTRAINT `fk_detail_pembelian_kode_produk` FOREIGN KEY (`kode_produk`) REFERENCES `produk` (`kode`) ON DELETE RESTRICT ON UPDATE RESTRICT;

--
-- Constraints for table `detail_penjualan`
--
ALTER TABLE `detail_penjualan`
  ADD CONSTRAINT `fk_detail_penjualan_kode_penjualan` FOREIGN KEY (`kode_penjualan`) REFERENCES `penjualan` (`kode`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  ADD CONSTRAINT `fk_detail_penjualan_kode_produk` FOREIGN KEY (`kode_produk`) REFERENCES `produk` (`kode`) ON DELETE RESTRICT ON UPDATE RESTRICT;

--
-- Constraints for table `pembelian`
--
ALTER TABLE `pembelian`
  ADD CONSTRAINT `fk_pembelian_dibuat_oleh` FOREIGN KEY (`dibuat_oleh`) REFERENCES `pengguna` (`username`) ON DELETE RESTRICT ON UPDATE RESTRICT;

--
-- Constraints for table `penjualan`
--
ALTER TABLE `penjualan`
  ADD CONSTRAINT `fk_penjualan_dibuat_oleh` FOREIGN KEY (`dibuat_oleh`) REFERENCES `pengguna` (`username`) ON DELETE RESTRICT ON UPDATE RESTRICT;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
