package com.mamadanes.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Penjualan {
    private String kode;
    private LocalDate tanggal;


    private boolean dibatalkan;
    private boolean disimpan;
    private Pengguna dibuatOleh;
    private List<DetailPenjualan> daftarDetail = new ArrayList<>();

    public Penjualan(String kode, LocalDate tanggal, Pengguna dibuatOleh) {
        if (kode == null || kode.isBlank()) throw new IllegalArgumentException("Kode transaksi wajib diisi");
        this.kode = kode.trim();
        this.tanggal = Objects.requireNonNull(tanggal, "Tanggal wajib diisi");

        this.dibuatOleh = Objects.requireNonNull(dibuatOleh);
    }

    public void tambahDetail(DetailPenjualan detail) {
        pastikanDraft();
        Objects.requireNonNull(detail);
        if (detail.getPenjualan() != this) throw new IllegalArgumentException("Detail milik transaksi lain");
        if (!detail.getProduk().isAktif()) throw new IllegalArgumentException("Produk tidak aktif");
        for (DetailPenjualan d : daftarDetail) {
            if (d.getProduk().getKode().equalsIgnoreCase(detail.getProduk().getKode()) && d.getIsiPaket()==detail.getIsiPaket()) {
                throw new IllegalArgumentException("Produk sudah ada, ubah jumlah pada baris tersebut");
            }
        }
        daftarDetail.add(detail.salin());
    }

    public void hapusDetail(DetailPenjualan detail) {
        pastikanDraft();
        daftarDetail.remove(cariDetail(detail));
    }

    public void ubahJumlahDetail(DetailPenjualan detail, BigDecimal jumlah) {
        pastikanDraft();
        cariDetail(detail).ubahJumlah(jumlah);
    }

    public BigDecimal totalTepat() {
        return daftarDetail.stream().map(DetailPenjualan::subtotalTepat).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public double hitungTotal() { return totalTepat().doubleValue(); }
    void pulihkan(List<DetailPenjualan> baris) {
        pastikanDraft();
        if (baris.isEmpty()) throw new IllegalStateException("Rincian transaksi tidak ditemukan.");
        daftarDetail.addAll(baris);
        tandaiDisimpan();
    }

    public double hitungTotalEfektif() { return disimpan && !dibatalkan ? hitungTotal() : 0; }

    public void batalkan() {
        if (!disimpan || dibatalkan) throw new IllegalStateException("Transaksi tidak dapat dibatalkan");
        dibatalkan = true;
    }

    public void tandaiDisimpan() {
        pastikanDraft();
        if (daftarDetail.isEmpty()) throw new IllegalStateException("Transaksi harus memiliki detail");
        disimpan = true;
    }

    public String getKode() { return kode; }
    public LocalDate getTanggal() { return tanggal; }

    public Pengguna getDibuatOleh() { return dibuatOleh; }
    public List<DetailPenjualan> getDaftarDetail() {
        return daftarDetail.stream().map(DetailPenjualan::salin).toList();
    }
    public boolean isDibatalkan() { return dibatalkan; }
    public boolean isDisimpan() { return disimpan; }

    void gantiDetail(List<DetailPenjualan> usulan) {
        if (!disimpan || dibatalkan || usulan.isEmpty()) throw new IllegalStateException("Koreksi tidak valid");
        for (DetailPenjualan detail : usulan) {
            if (detail == null || detail.getPenjualan() != this) {
                throw new IllegalArgumentException("Detail milik transaksi lain atau tidak valid");
            }
        }
        daftarDetail = new ArrayList<>(usulan.stream().map(DetailPenjualan::salin).toList());
        hitungTotal();
    }

    private void pastikanDraft() {
        if (disimpan || dibatalkan) throw new IllegalStateException("Gunakan layanan koreksi untuk transaksi tersimpan");
    }

    private DetailPenjualan cariDetail(DetailPenjualan detail) {
        Objects.requireNonNull(detail);
        if (detail.getPenjualan() != this) throw new IllegalArgumentException("Detail milik transaksi lain");
        return daftarDetail.stream().filter(d -> d.getProduk() == detail.getProduk() && d.getIsiPaket()==detail.getIsiPaket())
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Detail tidak ditemukan"));
    }
}
