package com.mamadanes.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class LayananPenjualan {
    private LayananPersediaan layananPersediaan;
    private List<Penjualan> daftarPenjualan = new ArrayList<>();

    public LayananPenjualan(LayananPersediaan layananPersediaan) {
        this.layananPersediaan = Objects.requireNonNull(layananPersediaan);
    }

    public boolean validasiStok(Penjualan penjualan) {
        if (penjualan == null || penjualan.getDaftarDetail().isEmpty()) return false;
        try {
            List<DetailPenjualan> detail = penjualan.getDaftarDetail();
            for (DetailPenjualan d : detail) if (!d.getProduk().isAktif()) return false;
            layananPersediaan.validasiPerubahan(perubahanPenjualan(detail, -1));
            return true;
        } catch (IllegalArgumentException | ArithmeticException e) {
            return false;
        }
    }

    public double hitungTotal(Penjualan penjualan) { return penjualan.hitungTotal(); }

    public void simpanPenjualan(Penjualan penjualan) {
        LayananPersediaan.pastikanLogin(penjualan.getDibuatOleh());
        if (penjualan.isDibatalkan() || penjualan.isDisimpan()
                || daftarPenjualan.stream().anyMatch(p -> p.getKode().equalsIgnoreCase(penjualan.getKode()))) {
            throw new IllegalStateException("Penjualan sudah disimpan, dibatalkan, atau kode sudah digunakan");
        }
        if (!validasiStok(penjualan)) throw new IllegalArgumentException("Detail tidak valid atau stok tidak mencukupi");
        penjualan.hitungTotal();
        List<DetailPenjualan> detail = penjualan.getDaftarDetail();
        layananPersediaan.terapkanPerubahan(perubahanPenjualan(detail, -1));
        for (DetailPenjualan d : detail) d.getProduk().tandaiPunyaRiwayat();
        penjualan.tandaiDisimpan();
        daftarPenjualan.add(penjualan);
    }

    public void koreksiPenjualan(Penjualan penjualan, List<DetailPenjualan> usulan) {
        pastikanPenjualan(penjualan);
        if (usulan == null || usulan.isEmpty()) throw new IllegalArgumentException("Minimal satu produk");
        List<DetailPenjualan> lama = penjualan.getDaftarDetail();
        Map<Produk, DetailPenjualan> detailLama = new HashMap<>();
        for (DetailPenjualan d : lama) detailLama.put(d.getProduk(), d);
        List<DetailPenjualan> baru = new ArrayList<>();
        Set<Produk> unik = new HashSet<>();
        for (DetailPenjualan d : usulan) {
            if (d == null || d.getPenjualan() != penjualan) {
                throw new IllegalArgumentException("Detail usulan milik transaksi lain atau tidak valid");
            }
            Produk produk = d.getProduk();
            layananPersediaan.pastikanProduk(produk);
            if (!unik.add(produk)) throw new IllegalArgumentException("Produk duplikat dalam usulan");
            DetailPenjualan sebelumnya = detailLama.get(produk);
            if (!produk.isAktif() && (sebelumnya == null || d.getJumlah() > sebelumnya.getJumlah())) {
                throw new IllegalArgumentException("Produk nonaktif tidak dapat ditambahkan jumlahnya");
            }
            double harga = sebelumnya == null ? produk.getHargaJual() : sebelumnya.getHargaSatuan();
            DetailPenjualan salinan = new DetailPenjualan(penjualan, produk, d.getJumlah(), harga);
            baru.add(salinan);
        }
        Map<Produk, Integer> delta = perubahanPenjualan(lama, 1);
        perubahanPenjualan(baru, -1).forEach((p, n) -> delta.merge(p, n, Math::addExact));
        layananPersediaan.terapkanPerubahan(delta);
        penjualan.gantiDetail(baru);
        for (DetailPenjualan d : baru) d.getProduk().tandaiPunyaRiwayat();
    }

    public void batalkanPenjualan(Penjualan penjualan) {
        pastikanPenjualan(penjualan);
        layananPersediaan.terapkanPerubahan(perubahanPenjualan(penjualan.getDaftarDetail(), 1));
        penjualan.batalkan();
    }

    public List<Penjualan> getDaftarPenjualan() { return List.copyOf(daftarPenjualan); }

    public List<Penjualan> filterPenjualan(LocalDate awal, LocalDate akhir) {
        LayananPersediaan.validasiPeriode(awal, akhir);
        return daftarPenjualan.stream()
                .filter(p -> !p.getTanggal().isBefore(awal) && !p.getTanggal().isAfter(akhir))
                .sorted(Comparator.comparing(Penjualan::getTanggal).reversed())
                .toList();
    }

    public double hitungTotalPenjualan(LocalDate awal, LocalDate akhir) {
        return filterPenjualan(awal, akhir).stream()
                .filter(n -> n.isDisimpan() && !n.isDibatalkan())
                .map(Penjualan::totalTepat)
                .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
    }

    private void pastikanPenjualan(Penjualan penjualan) {
        LayananPersediaan.pastikanLogin(penjualan.getDibuatOleh());
        if (!daftarPenjualan.contains(penjualan) || !penjualan.isDisimpan() || penjualan.isDibatalkan()) {
            throw new IllegalStateException("Penjualan tidak dapat dikoreksi atau dibatalkan");
        }
    }

    private Map<Produk, Integer> perubahanPenjualan(List<DetailPenjualan> detail, int arah) {
        Map<Produk, Integer> delta = new LinkedHashMap<>();
        for (DetailPenjualan d : detail) {
            layananPersediaan.pastikanProduk(d.getProduk());
            delta.merge(d.getProduk(), Math.multiplyExact(arah, d.getJumlah()), Math::addExact);
        }
        return delta;
    }
    void muat(Penjualan nota) { daftarPenjualan.add(nota); }
}
