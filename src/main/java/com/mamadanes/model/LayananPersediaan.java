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

public class LayananPersediaan {
    private List<Pembelian> daftarPembelian = new ArrayList<>();
    private List<Produk> daftarProduk = new ArrayList<>();

    public LayananPersediaan() { }

    public void catatPembelian(Pembelian pembelian) {
        pastikanLogin(pembelian.getDibuatOleh());
        if (pembelian.isDisimpan() || pembelian.isDibatalkan()
                || daftarPembelian.stream().anyMatch(p -> p.getKode().equalsIgnoreCase(pembelian.getKode()))) {
            throw new IllegalStateException("Pembelian sudah tercatat, dibatalkan, atau kode sudah digunakan");
        }
        List<DetailPembelian> detail = pembelian.getDaftarDetail();
        if (detail.isEmpty()) throw new IllegalArgumentException("Pembelian harus memiliki minimal satu produk");
        for (DetailPembelian d : detail) {
            if (!d.getProduk().isAktif()) throw new IllegalArgumentException("Produk tidak aktif");
        }
        pembelian.hitungTotal();
        terapkanPerubahan(perubahanPembelian(detail, 1));
        for (DetailPembelian d : detail) d.getProduk().tandaiPunyaRiwayat();
        pembelian.tandaiDisimpan();
        daftarPembelian.add(pembelian);
    }

    public void ubahPembelian(Pembelian pembelian, List<DetailPembelian> usulan) {
        pastikanPembelian(pembelian);
        if (usulan == null || usulan.isEmpty()) throw new IllegalArgumentException("Minimal satu produk");
        List<DetailPembelian> lama = pembelian.getDaftarDetail();
        Map<Produk, DetailPembelian> detailLama = new HashMap<>();
        for (DetailPembelian d : lama) detailLama.put(d.getProduk(), d);
        List<DetailPembelian> baru = new ArrayList<>();
        Set<Produk> unik = new HashSet<>();
        for (DetailPembelian d : usulan) {
            if (d == null || d.getPembelian() != pembelian) {
                throw new IllegalArgumentException("Detail usulan milik transaksi lain atau tidak valid");
            }
            Produk produk = d.getProduk();
            pastikanProduk(produk);
            if (!unik.add(produk)) throw new IllegalArgumentException("Produk duplikat dalam usulan");
            DetailPembelian sebelumnya = detailLama.get(produk);
            if (!produk.isAktif() && (sebelumnya == null || d.getJumlah() > sebelumnya.getJumlah())) {
                throw new IllegalArgumentException("Produk nonaktif tidak dapat ditambahkan jumlahnya");
            }
            double harga = sebelumnya == null ? produk.getHargaBeli() : sebelumnya.getHargaSatuan();
            DetailPembelian salinan = new DetailPembelian(pembelian, produk, d.getJumlah(), harga);
            baru.add(salinan);
        }
        Map<Produk, Integer> delta = perubahanPembelian(lama, -1);
        perubahanPembelian(baru, 1).forEach((p, n) -> delta.merge(p, n, Math::addExact));
        terapkanPerubahan(delta);
        pembelian.gantiDetail(baru);
        for (DetailPembelian d : baru) d.getProduk().tandaiPunyaRiwayat();
    }

    public void hapusPembelian(Pembelian pembelian) {
        pastikanPembelian(pembelian);
        terapkanPerubahan(perubahanPembelian(pembelian.getDaftarDetail(), -1));
        pembelian.batalkan();
    }

    public boolean validasiPerubahanStok(Produk produk, int selisih) {
        if (produk == null || produk.isDihapus() || !daftarProduk.contains(produk)) return false;
        long stokBaru = (long) produk.getStok() + selisih;
        return stokBaru >= 0 && stokBaru <= Integer.MAX_VALUE;
    }

    public void tambahStok(Produk produk, int jumlah) {
        pastikanProduk(produk);
        produk.tambahStok(jumlah);
    }

    public void kurangiStok(Produk produk, int jumlah) {
        pastikanProduk(produk);
        produk.kurangiStok(jumlah);
    }

    public void tambahProduk(Produk produk) {
        Objects.requireNonNull(produk);
        produk.simpan();
        if (daftarProduk.stream().anyMatch(p -> p.getKode().equalsIgnoreCase(produk.getKode()))) {
            throw new IllegalArgumentException("Kode produk sudah digunakan");
        }
        daftarProduk.add(produk);
    }

    public List<Produk> getDaftarProduk() {
        return daftarProduk.stream().filter(p -> !p.isDihapus()).toList();
    }

    public List<Produk> getDaftarStokHampirHabis() {
        return getDaftarProduk().stream().filter(p -> p.isAktif() && p.isHampirHabis()).toList();
    }

    public List<Produk> getDaftarStokHabis() {
        return getDaftarProduk().stream().filter(p -> p.isAktif() && p.isStokHabis()).toList();
    }

    public List<Pembelian> getDaftarPembelian() { return List.copyOf(daftarPembelian); }

    public List<Pembelian> filterPembelian(LocalDate awal, LocalDate akhir) {
        validasiPeriode(awal, akhir);
        return daftarPembelian.stream()
                .filter(p -> !p.getTanggal().isBefore(awal) && !p.getTanggal().isAfter(akhir))
                .sorted(Comparator.comparing(Pembelian::getTanggal).reversed())
                .toList();
    }

    public double hitungTotalPembelian(LocalDate awal, LocalDate akhir) {
        return filterPembelian(awal, akhir).stream()
                .filter(n -> n.isDisimpan() && !n.isDibatalkan())
                .map(Pembelian::totalTepat)
                .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
    }

    void pastikanProduk(Produk produk) {
        if (produk == null || produk.isDihapus() || !daftarProduk.contains(produk)) {
            throw new IllegalArgumentException("Produk belum terdaftar atau sudah dihapus");
        }
    }

    void validasiPerubahan(Map<Produk, Integer> delta) {
        for (Map.Entry<Produk, Integer> e : delta.entrySet()) {
            if (!validasiPerubahanStok(e.getKey(), e.getValue())) {
                throw new IllegalArgumentException("Perubahan stok tidak valid: " + e.getKey().getNama());
            }
        }
    }

    void terapkanPerubahan(Map<Produk, Integer> delta) {
        validasiPerubahan(delta);
        for (Map.Entry<Produk, Integer> e : delta.entrySet()) {
            int selisih = e.getValue();
            if (selisih > 0) tambahStok(e.getKey(), selisih);
            else if (selisih < 0) kurangiStok(e.getKey(), -selisih);
        }
    }

    static void validasiPeriode(LocalDate awal, LocalDate akhir) {
        if (awal == null || akhir == null || awal.isAfter(akhir)) {
            throw new IllegalArgumentException("Periode tidak valid");
        }
    }

    static void pastikanLogin(Pengguna pengguna) {
        if (pengguna == null || !pengguna.isLoginAktif()) throw new IllegalStateException("Silakan login terlebih dahulu");
    }

    private void pastikanPembelian(Pembelian pembelian) {
        pastikanLogin(pembelian.getDibuatOleh());
        if (!daftarPembelian.contains(pembelian) || !pembelian.isDisimpan() || pembelian.isDibatalkan()) {
            throw new IllegalStateException("Pembelian tidak dapat dikoreksi atau dibatalkan");
        }
    }

    private Map<Produk, Integer> perubahanPembelian(List<DetailPembelian> detail, int arah) {
        Map<Produk, Integer> delta = new LinkedHashMap<>();
        for (DetailPembelian d : detail) {
            pastikanProduk(d.getProduk());
            delta.merge(d.getProduk(), Math.multiplyExact(arah, d.getJumlah()), Math::addExact);
        }
        return delta;
    }
    void muat(Pembelian nota) { daftarPembelian.add(nota); }
}
