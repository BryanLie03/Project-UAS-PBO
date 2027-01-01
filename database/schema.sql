SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS mama_danes
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
USE mama_danes;

CREATE TABLE pengguna (
    username VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    PRIMARY KEY (username),
    CONSTRAINT ck_pengguna_username CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CONSTRAINT ck_pengguna_password CHECK (CHAR_LENGTH(TRIM(password_hash)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE produk (
    kode VARCHAR(50) NOT NULL,
    nama VARCHAR(150) NOT NULL,
    satuan VARCHAR(50) NOT NULL,
    harga_beli DECIMAL(18,2) NOT NULL,
    harga_beli_awal DECIMAL(18,2) NOT NULL,
    harga_jual DECIMAL(18,2) NOT NULL,
    isi_paket INT NOT NULL DEFAULT 0,
    harga_paket DECIMAL(18,2) NOT NULL DEFAULT 0,
    stok DECIMAL(18,3) NOT NULL DEFAULT 0,
    batas_bawah_stok DECIMAL(18,3) NOT NULL DEFAULT 0,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    dihapus BOOLEAN NOT NULL DEFAULT FALSE,
    punya_riwayat BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (kode),
    CONSTRAINT ck_produk_kode CHECK (CHAR_LENGTH(TRIM(kode)) > 0),
    CONSTRAINT ck_produk_nama CHECK (CHAR_LENGTH(TRIM(nama)) > 0),
    CONSTRAINT ck_produk_satuan CHECK (CHAR_LENGTH(TRIM(satuan)) > 0),
    CONSTRAINT ck_produk_harga_beli CHECK (harga_beli > 0),
    CONSTRAINT ck_produk_harga_jual CHECK (harga_jual > 0),
    CONSTRAINT ck_produk_harga_awal CHECK (harga_beli_awal > 0),
    CONSTRAINT ck_produk_paket CHECK ((isi_paket = 0 AND harga_paket = 0) OR (isi_paket >= 2 AND harga_paket > 0)),
    CONSTRAINT ck_produk_stok CHECK (stok >= 0),
    CONSTRAINT ck_produk_batas CHECK (batas_bawah_stok >= 0),
    CONSTRAINT ck_produk_flag CHECK (aktif IN (0,1) AND dihapus IN (0,1) AND punya_riwayat IN (0,1)),
    CONSTRAINT ck_produk_hapus CHECK (dihapus = 0 OR (aktif = 0 AND punya_riwayat = 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE penjualan (
    kode VARCHAR(50) NOT NULL,
    tanggal DATE NOT NULL,
    dibuat_oleh VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    disimpan BOOLEAN NOT NULL DEFAULT TRUE,
    dibatalkan BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (kode),
    CONSTRAINT fk_penjualan_dibuat_oleh FOREIGN KEY (dibuat_oleh) REFERENCES pengguna (username) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_penjualan_kode CHECK (CHAR_LENGTH(TRIM(kode)) > 0),
    CONSTRAINT ck_penjualan_simpan CHECK (disimpan = 1),
    CONSTRAINT ck_penjualan_batal CHECK (dibatalkan IN (0,1)),
    INDEX idx_penjualan_tanggal (tanggal),
    INDEX idx_penjualan_pengguna (dibuat_oleh)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE pembelian (
    kode VARCHAR(50) NOT NULL,
    tanggal DATE NOT NULL,
    dibuat_oleh VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    keterangan TEXT NOT NULL,
    urutan_catat BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    UNIQUE KEY uk_pembelian_urutan (urutan_catat),
    disimpan BOOLEAN NOT NULL DEFAULT TRUE,
    dibatalkan BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (kode),
    CONSTRAINT fk_pembelian_dibuat_oleh FOREIGN KEY (dibuat_oleh) REFERENCES pengguna (username) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_pembelian_kode CHECK (CHAR_LENGTH(TRIM(kode)) > 0),
    CONSTRAINT ck_pembelian_simpan CHECK (disimpan = 1),
    CONSTRAINT ck_pembelian_batal CHECK (dibatalkan IN (0,1)),
    INDEX idx_pembelian_tanggal (tanggal),
    INDEX idx_pembelian_pengguna (dibuat_oleh)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE detail_penjualan (
    kode_penjualan VARCHAR(50) NOT NULL,
    kode_produk VARCHAR(50) NOT NULL,
    jumlah DECIMAL(18,3) NOT NULL,
    harga_satuan DECIMAL(18,2) NOT NULL,
    isi_paket INT NOT NULL DEFAULT 1,
    PRIMARY KEY (kode_penjualan, kode_produk, isi_paket),
    INDEX idx_detail_penjualan_nota (kode_penjualan),
    CONSTRAINT fk_detail_penjualan_kode_penjualan FOREIGN KEY (kode_penjualan) REFERENCES penjualan (kode) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_detail_penjualan_kode_produk FOREIGN KEY (kode_produk) REFERENCES produk (kode) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_detail_penjualan_jumlah CHECK (jumlah > 0),
    CONSTRAINT ck_detail_penjualan_harga CHECK (harga_satuan > 0),
    CONSTRAINT ck_detail_penjualan_paket CHECK (isi_paket >= 1 AND (isi_paket = 1 OR jumlah = FLOOR(jumlah))),
    INDEX idx_detail_penjualan_produk (kode_produk)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE detail_pembelian (
    kode_pembelian VARCHAR(50) NOT NULL,
    kode_produk VARCHAR(50) NOT NULL,
    jumlah DECIMAL(18,3) NOT NULL,
    harga_satuan DECIMAL(18,2) NOT NULL,
    total_beli DECIMAL(32,2) NOT NULL,
    PRIMARY KEY (kode_pembelian, kode_produk),
    CONSTRAINT fk_detail_pembelian_kode_pembelian FOREIGN KEY (kode_pembelian) REFERENCES pembelian (kode) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_detail_pembelian_kode_produk FOREIGN KEY (kode_produk) REFERENCES produk (kode) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_detail_pembelian_jumlah CHECK (jumlah > 0),
    CONSTRAINT ck_detail_pembelian_harga CHECK (harga_satuan > 0),
    CONSTRAINT ck_detail_pembelian_total CHECK (total_beli > 0),
    INDEX idx_detail_pembelian_produk (kode_produk)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

-- =========================================================
-- DATA
-- =========================================================

START TRANSACTION;

INSERT INTO pengguna (username, password_hash) VALUES
('mamadanes', 'DWxxnHewCdtCNihcLD3UMw==:Ge7fY4ktr2XA1c07kHl45WcnlXc2r8ErV4mk2gmDoF4=');

INSERT INTO produk (kode, nama, satuan, harga_beli, harga_beli_awal, harga_jual, isi_paket, harga_paket, stok, batas_bawah_stok, aktif, dihapus, punya_riwayat) VALUES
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

COMMIT;
