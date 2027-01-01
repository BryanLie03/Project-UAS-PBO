package com.mamadanes.model;

import java.math.BigDecimal;
import java.util.Objects;

public class DetailPenjualan {
    private BigDecimal jumlah;
    private double hargaSatuan;
    private final int isiPaket;
    private Produk produk;
    private final Penjualan penjualan;

    public DetailPenjualan(Penjualan penjualan, Produk produk, BigDecimal jumlah) {
        this(penjualan, Objects.requireNonNull(produk), jumlah, produk.getHargaJual(), 1);
    }

    public DetailPenjualan(Penjualan penjualan, Produk produk, BigDecimal jumlah, int isiPaket) {
        this(penjualan, produk, jumlah, produk.hargaJualUntuk(isiPaket), isiPaket);
    }

    DetailPenjualan(Penjualan penjualan, Produk produk, BigDecimal jumlah, double hargaSatuan, int isiPaket) {
        this.penjualan = Objects.requireNonNull(penjualan,"Transaksi induk wajib diisi");
        this.produk = Objects.requireNonNull(produk);
        if (!Produk.hargaValid(hargaSatuan) || isiPaket < 1) throw new IllegalArgumentException("Harga atau paket tidak valid");
        this.hargaSatuan = hargaSatuan;
        this.isiPaket = isiPaket;
        ubahJumlah(jumlah);
    }

    public double hitungSubtotal() { return subtotalTepat().doubleValue(); }
    public BigDecimal getJumlah() { return jumlah; }
    public int getIsiPaket() { return isiPaket; }
    public BigDecimal getJumlahSatuan() { return Data.kuantitas(jumlah.multiply(BigDecimal.valueOf(isiPaket)),false); }
    public void ubahJumlah(BigDecimal jumlah) {
        jumlah = Data.kuantitas(jumlah,isiPaket>1?"paket":produk.getSatuan(),false);
        Data.kuantitas(jumlah.multiply(BigDecimal.valueOf(isiPaket)),produk.getSatuan(),false);
        if(Data.subtotal(hargaSatuan,jumlah).signum()<=0)throw new IllegalArgumentException("Subtotal penjualan harus minimal Rp0,01.");
        this.jumlah = jumlah;
    }
    public Produk getProduk() { return produk; }
    public double getHargaSatuan() { return hargaSatuan; }
    public BigDecimal subtotalTepat() { return Data.subtotal(hargaSatuan,jumlah); }
    public Penjualan getPenjualan() { return penjualan; }
    DetailPenjualan salin() { return new DetailPenjualan(penjualan,produk,jumlah,hargaSatuan,isiPaket); }
}
