package com.mamadanes.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class LayananPersediaan {
    private List<Produk> daftarProduk = new ArrayList<>();

    public LayananPersediaan() { }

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
}
