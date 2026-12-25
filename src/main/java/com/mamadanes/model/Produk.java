package com.mamadanes.model;

import java.math.BigDecimal;

public class Produk {
    private String kode;
    private String nama;
    private String satuan;
    private double hargaBeli;
    private double hargaJual;
    private int stok;
    private int batasBawahStok;
    private boolean aktif;
    private boolean dihapus;
    private boolean punyaRiwayat;

    public Produk(String kode, String nama, String satuan, double hargaBeli,
                  double hargaJual, int stok, int batasBawahStok) {
        if (kode == null || kode.isBlank() || stok < 0) {
            throw new IllegalArgumentException("Kode atau stok awal tidak valid");
        }
        this.kode = kode.trim();
        this.stok = stok;
        this.aktif = true;
        ubahData(nama, satuan);
        ubahHarga(hargaBeli, hargaJual);
        ubahBatasBawahStok(batasBawahStok);
    }

    public void simpan() {
        pastikanTidakDihapus();
        if (kode.isBlank() || nama.isBlank() || satuan.isBlank() || stok < 0
                || batasBawahStok < 0 || !hargaValid(hargaBeli) || !hargaValid(hargaJual)) {
            throw new IllegalStateException("Data produk tidak valid");
        }
    }

    public void ubahData(String nama, String satuan) {
        pastikanTidakDihapus();
        if (nama == null || nama.isBlank() || satuan == null || satuan.isBlank()) {
            throw new IllegalArgumentException("Nama dan satuan wajib diisi");
        }
        this.nama = nama.trim();
        this.satuan = satuan.trim();
    }

    public void ubahHarga(double beli, double jual) {
        pastikanTidakDihapus();
        if (!hargaValid(beli) || !hargaValid(jual)) {
            throw new IllegalArgumentException("Harga harus lebih dari 0 dan valid");
        }
        hargaBeli = beli;
        hargaJual = jual;
    }

    public void ubahBatasBawahStok(int batas) {
        pastikanTidakDihapus();
        if (batas < 0) throw new IllegalArgumentException("Batas stok tidak boleh negatif");
        batasBawahStok = batas;
    }

    public void nonaktifkan() { pastikanTidakDihapus(); aktif = false; }

    public void hapus() {
        pastikanTidakDihapus();
        if (punyaRiwayat) throw new IllegalStateException("Produk memiliki riwayat; gunakan nonaktifkan");
        dihapus = true;
        aktif = false;
    }

    public boolean isStokCukup(int jumlah) { return !dihapus && jumlah > 0 && stok >= jumlah; }

    public void tambahStok(int jumlah) {
        pastikanTidakDihapus();
        if (jumlah <= 0) throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        stok = Math.addExact(stok, jumlah);
    }

    public void kurangiStok(int jumlah) {
        pastikanTidakDihapus();
        if (!isStokCukup(jumlah)) throw new IllegalArgumentException("Jumlah tidak valid atau stok tidak cukup: " + nama);
        stok -= jumlah;
    }

    public boolean isHampirHabis() { return stok > 0 && stok <= batasBawahStok; }
    public boolean isStokHabis() { return stok == 0; }
    public void tandaiPunyaRiwayat() { pastikanTidakDihapus(); punyaRiwayat = true; }
    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public String getSatuan() { return satuan; }
    public double getHargaBeli() { return hargaBeli; }
    public double getHargaJual() { return hargaJual; }
    public int getStok() { return stok; }
    public int getBatasBawahStok() { return batasBawahStok; }
    public boolean isAktif() { return aktif && !dihapus; }
    public boolean isDihapus() { return dihapus; }
    public boolean isPunyaRiwayat() { return punyaRiwayat; }

    private void pastikanTidakDihapus() {
        if (dihapus) throw new IllegalStateException("Produk sudah dihapus");
    }

    static boolean hargaValid(double harga) {
        return Double.isFinite(harga) && harga > 0 && harga < 1e16
                && BigDecimal.valueOf(harga).stripTrailingZeros().scale() <= 2;
    }
}
