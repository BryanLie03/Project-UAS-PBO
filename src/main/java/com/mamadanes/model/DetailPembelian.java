package com.mamadanes.model;

import java.math.BigDecimal;
import java.util.Objects;

public class DetailPembelian {
    private BigDecimal jumlah;
    private double hargaSatuan;
    private BigDecimal totalBeli;
    private Produk produk;
    private final Pembelian pembelian;

    public DetailPembelian(Pembelian pembelian, Produk produk, BigDecimal jumlah) {
        this(pembelian, produk, jumlah, Data.subtotal(produk.getHargaBeli(),jumlah));
    }

    public DetailPembelian(Pembelian pembelian, Produk produk, BigDecimal jumlah, BigDecimal totalBeli) {
        this.pembelian = Objects.requireNonNull(pembelian,"Transaksi induk wajib diisi");
        this.produk = Objects.requireNonNull(produk);
        this.jumlah = Data.kuantitas(jumlah,produk.getSatuan(),false);
        ubahTotalBeli(totalBeli);
    }

    public double hitungSubtotal() { return subtotalTepat().doubleValue(); }
    public BigDecimal getJumlah() { return jumlah; }
    public void ubahJumlah(BigDecimal jumlah) {
        jumlah = Data.kuantitas(jumlah,produk.getSatuan(),false);
        double harga = Data.hargaPerSatuan(jumlah,totalBeli);
        this.jumlah = jumlah;
        hargaSatuan = harga;
    }
    public void ubahTotalBeli(BigDecimal total) {
        double harga = Data.hargaPerSatuan(jumlah,total);
        totalBeli = Data.nominal(total);
        hargaSatuan = harga;
    }
    public Produk getProduk() { return produk; }
    public double getHargaSatuan() { return hargaSatuan; }
    public BigDecimal subtotalTepat() { return totalBeli; }
    public Pembelian getPembelian() { return pembelian; }
    DetailPembelian salin() { return new DetailPembelian(pembelian,produk,jumlah,totalBeli); }
}
