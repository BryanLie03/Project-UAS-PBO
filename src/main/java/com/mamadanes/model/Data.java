package com.mamadanes.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Data {
    private Data() {}

    public static String wajib(String s, int batas) {
        if (s == null || s.isBlank() || s.strip().length() > batas || s.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Kolom wajib diisi dan maksimal " + batas + " karakter.");
        return s.strip();
    }

    private static double dariDesimal(BigDecimal harga) {
        if (harga == null) throw new IllegalArgumentException("Harga wajib diisi.");
        double nilai = harga.doubleValue();
        if (!Double.isFinite(nilai) || BigDecimal.valueOf(nilai).compareTo(harga) != 0)
            throw new IllegalArgumentException("Harga terlalu besar untuk disimpan tanpa perubahan nilai.");
        return nilai;
    }

    public record Barang(String kode, String nama, String satuan, double beli, double jual,
                         int stok, int batas, boolean aktif, boolean riwayat) {
        public Barang(String kode, String nama, String satuan, BigDecimal beli, BigDecimal jual,
                      int stok, int batas, boolean aktif, boolean riwayat) {
            this(kode, nama, satuan, dariDesimal(beli), dariDesimal(jual), stok, batas, aktif, riwayat);
        }
        public Barang {
            kode = wajib(kode, 50);
            nama = wajib(nama, 150);
            satuan = wajib(satuan, 50);
            if (!Produk.hargaValid(beli) || !Produk.hargaValid(jual))
                throw new IllegalArgumentException("Harga harus positif, maksimal 16 digit dan 2 desimal.");
            if (stok < 0 || batas < 0) throw new IllegalArgumentException("Stok atau batas negatif.");
        }
        public double harga(boolean penjualan) { return penjualan ? jual : beli; }
        public String kondisi() {
            if (!aktif) return "Tidak dipantau";
            return stok == 0 ? "Habis" : stok <= batas ? "Hampir habis" : "Aman";
        }
        public Produk produk() {
            Produk p = new Produk(kode, nama, satuan, beli, jual, stok, batas);
            if (!aktif) p.nonaktifkan();
            if (riwayat) p.tandaiPunyaRiwayat();
            return p;
        }
        @Override public String toString() { return nama + " (" + kode + ")"; }
    }

    public record Baris(String kode, int jumlah, double harga) {
        public Baris(String kode, int jumlah, BigDecimal harga) {
            this(kode, jumlah, dariDesimal(harga));
        }
        public Baris {
            kode = wajib(kode, 50);
            if (jumlah < 1 || !Produk.hargaValid(harga))
                throw new IllegalArgumentException("Periksa jumlah dan harga produk.");
        }
        public BigDecimal subtotal() {
            return BigDecimal.valueOf(harga).setScale(2).multiply(BigDecimal.valueOf(jumlah));
        }
    }

    public record Nota(boolean jual, String kode, LocalDate tanggal, String pemilik, String info,
                       boolean batal, List<Baris> rincian) {
        public Nota {
            kode = wajib(kode, 50);
            pemilik = wajib(pemilik, 100);
            if (tanggal == null || tanggal.getYear()<1000 || tanggal.getYear()>9999)
                throw new IllegalArgumentException("Periksa tanggal transaksi.");
            if (info == null || info.length()>16000 || (jual && !info.isEmpty()))
                throw new IllegalArgumentException("Periksa keterangan transaksi.");
            if (rincian.isEmpty()) throw new IllegalArgumentException("Tambahkan minimal satu produk.");
            Set<String> unik = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (Baris b : rincian) if (!unik.add(b.kode()))
                throw new IllegalArgumentException("Produk ganda. Ubah jumlah di baris yang ada.");
            rincian = rincian.stream().sorted(Comparator.comparing(Baris::kode)).toList();
        }
        public BigDecimal total() { return jumlahkan(rincian); }
        public String status() { return batal ? "Dibatalkan" : jual ? "Berhasil" : "Tercatat"; }
        public Baris cari(String k) { return rincian.stream().filter(b -> b.kode.equals(k)).findFirst().orElse(null); }
        public Nota batalkan() { return new Nota(jual, kode, tanggal, pemilik, info, true, rincian); }
    }

    public static BigDecimal jumlahkan(Collection<Baris> baris) {
        return baris.stream().map(Baris::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record Isi(Map<String, Barang> barang, List<Nota> nota) {
        public Isi {
            barang = Collections.unmodifiableMap(new LinkedHashMap<>(barang));
            nota = List.copyOf(nota);
        }
        public List<Nota> periode(boolean jual, LocalDate dari, LocalDate sampai) {
            LayananPersediaan.validasiPeriode(dari, sampai);
            return nota.stream().filter(n -> n.jual == jual && !n.tanggal.isBefore(dari)
                && !n.tanggal.isAfter(sampai)).toList();
        }
        public static BigDecimal efektif(List<Nota> daftar) {
            return daftar.stream().filter(n -> !n.batal).map(Nota::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    public static Map<String, Produk> hitung(Pengguna akun, Map<String, Barang> terkunci, Nota lama, Nota n) {
        LayananPersediaan.pastikanLogin(akun);
        if (!akun.getUsername().equals(n.pemilik))
            throw new IllegalStateException("Transaksi ini milik akun lain.");
        if (lama == null && n.batal || lama != null && (lama.batal || lama.jual != n.jual
                || !lama.kode.equals(n.kode) || !lama.pemilik.equals(n.pemilik)
                || !lama.tanggal.equals(n.tanggal) || !lama.info.equals(n.info)
                || n.batal && !n.rincian.equals(lama.rincian)))
            throw new IllegalArgumentException("Perubahan identitas atau status tidak sah.");
        LayananPersediaan stok = new LayananPersediaan();
        Map<String, Produk> p = new TreeMap<>();
        for (Barang b : terkunci.values()) {
            Produk objek = b.produk();
            stok.tambahProduk(objek);
            p.put(b.kode, objek);
        }
        Map<String, Baris> riwayat = lama == null ? Map.of() : lama.rincian.stream()
                .collect(Collectors.toMap(Baris::kode, Function.identity()));
        for (Baris b : n.rincian) {
            Barang asli = terkunci.get(b.kode);
            if (asli == null) throw new IllegalStateException("Produk tidak ditemukan.");
            Baris dulu = riwayat.get(b.kode);
            double berlaku = dulu == null ? asli.harga(n.jual) : dulu.harga;
            if (Double.compare(b.harga, berlaku) != 0)
                throw new IllegalStateException("Harga produk berubah. Buka ulang formulir.");
        }
        if (n.jual) {
            LayananPenjualan kasir = new LayananPenjualan(stok);
            Penjualan jual = new Penjualan(n.kode, n.tanggal, akun);
            if (lama == null) {
                for (Baris b : n.rincian) jual.tambahDetail(new DetailPenjualan(jual, p.get(b.kode), b.jumlah));
                kasir.simpanPenjualan(jual);
            } else {
                jual.pulihkan(lama.rincian.stream().map(b -> new DetailPenjualan(jual, p.get(b.kode), b.jumlah, b.harga)).toList());
                kasir.muat(jual);
                if (n.batal) kasir.batalkanPenjualan(jual);
                else kasir.koreksiPenjualan(jual, n.rincian.stream()
                    .map(b -> new DetailPenjualan(jual, p.get(b.kode), b.jumlah, b.harga)).toList());
            }
        } else {
            Pembelian beli = new Pembelian(n.kode, n.tanggal, n.info, akun);
            if (lama == null) {
                for (Baris b : n.rincian) beli.tambahDetail(new DetailPembelian(beli, p.get(b.kode), b.jumlah));
                stok.catatPembelian(beli);
            } else {
                beli.pulihkan(lama.rincian.stream().map(b -> new DetailPembelian(beli, p.get(b.kode), b.jumlah, b.harga)).toList());
                stok.muat(beli);
                if (n.batal) stok.hapusPembelian(beli);
                else stok.ubahPembelian(beli, n.rincian.stream()
                    .map(b -> new DetailPembelian(beli, p.get(b.kode), b.jumlah, b.harga)).toList());
            }
        }
        return p;
    }
}
