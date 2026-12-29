package com.mamadanes.model;

import java.math.BigDecimal;
import java.util.Objects;

public class DetailPenjualan {
    private int jumlah;
    private double hargaSatuan;
    private Produk produk;
    private final Penjualan penjualan;

    public DetailPenjualan(Penjualan penjualan, Produk produk, int jumlah) {
        this(penjualan, Objects.requireNonNull(produk), jumlah, produk.getHargaJual());
    }

    DetailPenjualan(Penjualan penjualan, Produk produk, int jumlah, double hargaSatuan) {
        this.penjualan = Objects.requireNonNull(penjualan, "Transaksi induk wajib diisi");
        this.produk = Objects.requireNonNull(produk);
        if (!Produk.hargaValid(hargaSatuan)) {
            throw new IllegalArgumentException("Harga satuan tidak valid");
        }
        this.hargaSatuan = hargaSatuan;
        ubahJumlah(jumlah);
    }

    public double hitungSubtotal() { return subtotalTepat().doubleValue(); }
    public int getJumlah() { return jumlah; }
    public void ubahJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah atau subtotal tidak valid");
        }
        this.jumlah = jumlah;
    }
    public Produk getProduk() { return produk; }
    public double getHargaSatuan() { return hargaSatuan; }
    public BigDecimal subtotalTepat() {
        return BigDecimal.valueOf(hargaSatuan).setScale(2).multiply(BigDecimal.valueOf(jumlah));
    }

    public Penjualan getPenjualan() { return penjualan; }

    DetailPenjualan salin() { return new DetailPenjualan(penjualan, produk, jumlah, hargaSatuan); }
}
