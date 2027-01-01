package com.mamadanes.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Pembelian {
    private String kode;
    private LocalDate tanggal;
    private String keterangan;

    private boolean dibatalkan;
    private boolean disimpan;
    private Pengguna dibuatOleh;
    private List<DetailPembelian> daftarDetail = new ArrayList<>();

    public Pembelian(String kode, LocalDate tanggal, String keterangan, Pengguna dibuatOleh) {
        if (kode == null || kode.isBlank()) throw new IllegalArgumentException("Kode transaksi wajib diisi");
        this.kode = kode.trim();
        this.tanggal = Objects.requireNonNull(tanggal, "Tanggal wajib diisi");
        this.keterangan = keterangan == null ? "" : keterangan.trim();
        this.dibuatOleh = Objects.requireNonNull(dibuatOleh);
    }

    public void tambahDetail(DetailPembelian detail) {
        pastikanDraft();
        Objects.requireNonNull(detail);
        if (detail.getPembelian() != this) throw new IllegalArgumentException("Detail milik transaksi lain");
        if (!detail.getProduk().isAktif()) throw new IllegalArgumentException("Produk tidak aktif");
        for (DetailPembelian d : daftarDetail) {
            if (d.getProduk().getKode().equalsIgnoreCase(detail.getProduk().getKode())) {
                throw new IllegalArgumentException("Produk sudah ada, ubah jumlah pada baris tersebut");
            }
        }
        daftarDetail.add(detail.salin());
    }

    public void hapusDetail(DetailPembelian detail) {
        pastikanDraft();
        daftarDetail.remove(cariDetail(detail));
    }

    public void ubahJumlahDetail(DetailPembelian detail, BigDecimal jumlah) {
        pastikanDraft();
        cariDetail(detail).ubahJumlah(jumlah);
    }

    public BigDecimal totalTepat() {
        return daftarDetail.stream().map(DetailPembelian::subtotalTepat).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public double hitungTotal() { return totalTepat().doubleValue(); }
    void pulihkan(List<DetailPembelian> baris) {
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
    public String getKeterangan() { return keterangan; }
    public Pengguna getDibuatOleh() { return dibuatOleh; }
    public List<DetailPembelian> getDaftarDetail() {
        return daftarDetail.stream().map(DetailPembelian::salin).toList();
    }
    public boolean isDibatalkan() { return dibatalkan; }
    public boolean isDisimpan() { return disimpan; }

    void gantiDetail(List<DetailPembelian> usulan) {
        if (!disimpan || dibatalkan || usulan.isEmpty()) throw new IllegalStateException("Koreksi tidak valid");
        for (DetailPembelian detail : usulan) {
            if (detail == null || detail.getPembelian() != this) {
                throw new IllegalArgumentException("Detail milik transaksi lain atau tidak valid");
            }
        }
        daftarDetail = new ArrayList<>(usulan.stream().map(DetailPembelian::salin).toList());
        hitungTotal();
    }

    private void pastikanDraft() {
        if (disimpan || dibatalkan) throw new IllegalStateException("Gunakan layanan koreksi untuk transaksi tersimpan");
    }

    private DetailPembelian cariDetail(DetailPembelian detail) {
        Objects.requireNonNull(detail);
        if (detail.getPembelian() != this) throw new IllegalArgumentException("Detail milik transaksi lain");
        return daftarDetail.stream().filter(d -> d.getProduk() == detail.getProduk())
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Detail tidak ditemukan"));
    }
}
