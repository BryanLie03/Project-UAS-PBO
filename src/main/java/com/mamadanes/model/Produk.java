package com.mamadanes.model;

import java.math.BigDecimal;

public class Produk {
    private String kode;
    private String nama;
    private String satuan;
    private double hargaBeli;
    private double hargaJual;
    private BigDecimal stok;
    private BigDecimal batasBawahStok;
    private int isiPaket;
    private double hargaPaket;
    private boolean aktif;
    private boolean dihapus;
    private boolean punyaRiwayat;

    public Produk(String kode, String nama, String satuan, double hargaBeli,
                  double hargaJual, BigDecimal stok, BigDecimal batasBawahStok) {
        this.kode = Data.wajib(kode,50);
        this.aktif = true;
        ubahData(nama,satuan);
        this.stok = Data.kuantitas(stok,satuan,true);
        ubahHarga(hargaBeli,hargaJual);
        ubahBatasBawahStok(batasBawahStok);
    }

    public void simpan() {
        pastikanTidakDihapus();
        Data.kuantitas(stok,satuan,true);
        Data.kuantitas(batasBawahStok,satuan,true);
        if (!hargaValid(hargaBeli) || !hargaValid(hargaJual)) throw new IllegalStateException("Data produk tidak valid");
        validasiPaket(isiPaket,hargaPaket);
    }

    public void ubahData(String nama, String satuan) {
        pastikanTidakDihapus();
        nama = Data.wajib(nama,150);
        satuan = Data.wajib(satuan,50);
        if (punyaRiwayat && !satuan.equals(this.satuan)) throw new IllegalArgumentException("Satuan tidak dapat diubah setelah ada riwayat.");
        if (stok != null) Data.kuantitas(stok,satuan,true);
        if (batasBawahStok != null) Data.kuantitas(batasBawahStok,satuan,true);
        this.nama = nama;
        this.satuan = satuan;
    }

    public void ubahHarga(double beli, double jual) {
        pastikanTidakDihapus();
        if (!hargaValid(beli) || !hargaValid(jual)) throw new IllegalArgumentException("Harga harus lebih dari 0 dan valid");
        hargaBeli = beli;
        hargaJual = jual;
    }

    public void aturPaket(int isi, double harga) {
        pastikanTidakDihapus();
        validasiPaket(isi,harga);
        isiPaket = isi;
        hargaPaket = harga;
    }

    static void validasiPaket(int isi, double harga) {
        if (isi == 0 && harga == 0) return;
        if (isi < 2 || !hargaValid(harga))
            throw new IllegalArgumentException("Isi paket harus minimal 2 dan harga paket harus positif.");
    }

    public double hargaJualUntuk(int isi) {
        if (isi == 1) return hargaJual;
        if (isi > 1 && isi == isiPaket) return hargaPaket;
        throw new IllegalArgumentException("Pilihan paket tidak tersedia.");
    }

    public void ubahBatasBawahStok(BigDecimal batas) {
        pastikanTidakDihapus();
        batasBawahStok = Data.kuantitas(batas,satuan,true);
    }

    public void nonaktifkan() { pastikanTidakDihapus(); aktif = false; }

    public void hapus() {
        pastikanTidakDihapus();
        if (punyaRiwayat) throw new IllegalStateException("Produk memiliki riwayat; gunakan nonaktifkan");
        dihapus = true;
        aktif = false;
    }

    public boolean isStokCukup(BigDecimal jumlah) {
        return !dihapus && jumlah.signum() > 0 && stok.compareTo(jumlah) >= 0;
    }

    public void tambahStok(BigDecimal jumlah) {
        pastikanTidakDihapus();
        stok = Data.kuantitas(stok.add(Data.kuantitas(jumlah,satuan,false)),satuan,true);
    }

    public void kurangiStok(BigDecimal jumlah) {
        pastikanTidakDihapus();
        Data.kuantitas(jumlah,satuan,false);
        if (!isStokCukup(jumlah)) throw new IllegalArgumentException("Stok tidak cukup: " + nama);
        stok = Data.kuantitas(stok.subtract(jumlah),satuan,true);
    }

    public boolean isHampirHabis() { return stok.signum() > 0 && stok.compareTo(batasBawahStok) <= 0; }
    public boolean isStokHabis() { return stok.signum() == 0; }
    public void tandaiPunyaRiwayat() { pastikanTidakDihapus(); punyaRiwayat = true; }
    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public String getSatuan() { return satuan; }
    public double getHargaBeli() { return hargaBeli; }
    public double getHargaJual() { return hargaJual; }
    public BigDecimal getStok() { return stok; }
    public BigDecimal getBatasBawahStok() { return batasBawahStok; }
    public int getIsiPaket() { return isiPaket; }
    public double getHargaPaket() { return hargaPaket; }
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
