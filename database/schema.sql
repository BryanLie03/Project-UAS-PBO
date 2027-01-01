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
