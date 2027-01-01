package com.mamadanes.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.function.Function;

public final class Data {
    private Data() {}
    public static final BigDecimal NOL = BigDecimal.ZERO.setScale(3);
    public static final String OTOMATIS = "OTOMATIS";

    public static LocalDate hariIni() { return LocalDate.now(ZoneId.of("Asia/Jakarta")); }

    public static String wajib(String s, int batas) {
        if (s == null || s.isBlank() || s.strip().length() > batas || s.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Kolom wajib diisi dan maksimal " + batas + " karakter.");
        return s.strip();
    }

    public static double dariDesimal(BigDecimal harga) {
        if (harga == null) throw new IllegalArgumentException("Harga wajib diisi.");
        double nilai = harga.doubleValue();
        if (!Double.isFinite(nilai) || BigDecimal.valueOf(nilai).compareTo(harga) != 0)
            throw new IllegalArgumentException("Harga terlalu besar untuk disimpan tanpa perubahan nilai.");
        return nilai;
    }

    public static boolean pecahan(String satuan) {
        return Set.of("kg", "kilogram", "kilo", "g", "gram", "liter", "litre", "l", "lt", "ml", "mililiter")
                .contains(satuan.strip().toLowerCase(Locale.ROOT));
    }

    public static BigDecimal kuantitas(BigDecimal n, boolean nolBoleh) {
        if (n == null || n.signum() < 0 || (!nolBoleh && n.signum() == 0)
                || n.stripTrailingZeros().scale() > 3)
            throw new IllegalArgumentException("Jumlah harus " + (nolBoleh ? "minimal nol" : "positif") + " dan maksimal 3 angka desimal.");
        BigDecimal hasil = n.setScale(3, RoundingMode.UNNECESSARY);
        if (hasil.precision() > 18) throw new IllegalArgumentException("Jumlah atau stok terlalu besar.");
        return hasil;
    }

    public static BigDecimal kuantitas(BigDecimal n, String satuan, boolean nolBoleh) {
        BigDecimal hasil = kuantitas(n, nolBoleh);
        if (!pecahan(satuan) && hasil.stripTrailingZeros().scale() > 0)
            throw new IllegalArgumentException("Satuan " + satuan + " harus berupa bilangan bulat.");
        return hasil;
    }

    public static BigDecimal nominal(BigDecimal total) {
        if (total == null || total.signum() <= 0 || total.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Total harga harus positif dengan maksimal 2 desimal.");
        BigDecimal hasil = total.setScale(2, RoundingMode.UNNECESSARY);
        if (hasil.precision() > 32) throw new IllegalArgumentException("Total harga terlalu besar.");
        return hasil;
    }

    public static double hargaPerSatuan(BigDecimal jumlah, BigDecimal total) {
        BigDecimal harga = nominal(total).divide(kuantitas(jumlah, false), 2, RoundingMode.HALF_UP);
        double hasil = dariDesimal(harga);
        if (!Produk.hargaValid(hasil))
            throw new IllegalArgumentException("Harga per satuan harus minimal Rp0,01 dan sesuai batas penyimpanan.");
        return hasil;
    }

    public static BigDecimal subtotal(double harga, BigDecimal jumlah) {
        return BigDecimal.valueOf(harga).multiply(jumlah).setScale(2, RoundingMode.HALF_UP);
    }

    public record Barang(String kode, String nama, String satuan, double beli, double jual,
                         BigDecimal stok, BigDecimal batas, boolean aktif, boolean riwayat,
                         int isiPaket, double hargaPaket) {
        public Barang(String kode, String nama, String satuan, BigDecimal beli, BigDecimal jual,
                      BigDecimal stok, BigDecimal batas, boolean aktif, boolean riwayat,
                      int isiPaket, BigDecimal hargaPaket) {
            this(kode, nama, satuan, dariDesimal(beli), dariDesimal(jual), stok, batas, aktif, riwayat,
                    isiPaket, hargaPaket == null ? 0 : dariDesimal(hargaPaket));
        }

        public Barang {
            kode = wajib(kode, 50);
            nama = wajib(nama, 150);
            satuan = wajib(satuan, 50);
            if (!Produk.hargaValid(beli) || !Produk.hargaValid(jual))
                throw new IllegalArgumentException("Harga harus positif, maksimal 16 digit dan 2 desimal.");
            stok = kuantitas(stok, satuan, true);
            batas = kuantitas(batas, satuan, true);
            Produk.validasiPaket(isiPaket, hargaPaket);
        }
        public double harga(boolean penjualan) { return penjualan ? jual : beli; }
        public boolean adaPaket() { return isiPaket > 1; }
        public double hargaJual(int isi) {
            if (isi == 1) return jual;
            if (adaPaket() && isi == isiPaket) return hargaPaket;
            throw new IllegalArgumentException("Pilihan paket tidak tersedia: " + nama);
        }
        public String kondisi() {
            if (!aktif) return "Tidak dipantau";
            return stok.signum() == 0 ? "Habis" : stok.compareTo(batas) <= 0 ? "Hampir habis" : "Aman";
        }
        public Barang denganKodeDanBeli(String k, double harga) {
            return new Barang(k,nama,satuan,harga,jual,stok,batas,aktif,riwayat,isiPaket,hargaPaket);
        }
        public Barang denganHargaJual(double satuan, double paket) {
            return new Barang(kode,nama,this.satuan,beli,satuan,stok,batas,aktif,riwayat,isiPaket,paket);
        }
        public Produk produk() {
            Produk p = new Produk(kode, nama, satuan, beli, jual, stok, batas);
            p.aturPaket(isiPaket, hargaPaket);
            if (!aktif) p.nonaktifkan();
            if (riwayat) p.tandaiPunyaRiwayat();
            return p;
        }
        @Override public String toString() { return nama + " (" + kode + ")"; }
    }

    public record KunciBaris(String kode, int isiPaket) {}

    public record Baris(String kode, BigDecimal jumlah, double harga, int isiPaket, BigDecimal totalBeli) {
        public Baris {
            kode = wajib(kode, 50);
            jumlah = kuantitas(jumlah, false);
            if (!Produk.hargaValid(harga) || isiPaket < 1)
                throw new IllegalArgumentException("Periksa jumlah, harga dan pilihan produk.");
            if (isiPaket > 1 && jumlah.stripTrailingZeros().scale() > 0)
                throw new IllegalArgumentException("Jumlah paket harus bilangan bulat.");
            if (totalBeli != null) {
                totalBeli = nominal(totalBeli);
                if (isiPaket != 1 || Double.compare(harga, hargaPerSatuan(jumlah, totalBeli)) != 0)
                    throw new IllegalArgumentException("Harga beli satuan harus dihitung dari total pembelian.");
            }
            if(totalBeli==null && Data.subtotal(harga,jumlah).signum()<=0)
                throw new IllegalArgumentException("Subtotal penjualan harus minimal Rp0,01.");
            kuantitas(jumlah.multiply(BigDecimal.valueOf(isiPaket)), false);
        }
        public static Baris jual(String kode, BigDecimal jumlah, double harga, int isiPaket) {
            return new Baris(kode, jumlah, harga, isiPaket, null);
        }
        public static Baris beli(String kode, BigDecimal jumlah, BigDecimal total) {
            return new Baris(kode, jumlah, hargaPerSatuan(jumlah,total), 1, total);
        }
        public KunciBaris kunci() { return new KunciBaris(kode, isiPaket); }
        public BigDecimal jumlahSatuan() { return kuantitas(jumlah.multiply(BigDecimal.valueOf(isiPaket)), false); }
        public BigDecimal subtotal() { return totalBeli != null ? totalBeli : Data.subtotal(harga, jumlah); }
        public Baris denganKode(String k) { return new Baris(k,jumlah,harga,isiPaket,totalBeli); }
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
            if (rincian == null || rincian.isEmpty()) throw new IllegalArgumentException("Tambahkan minimal satu produk.");
            Set<KunciBaris> unik = new HashSet<>();
            for (Baris b : rincian) {
                if (!unik.add(new KunciBaris(b.kode().toLowerCase(Locale.ROOT),b.isiPaket())))
                    throw new IllegalArgumentException("Pilihan produk ganda. Ubah jumlah di baris yang ada.");
                if (jual == (b.totalBeli() != null)) throw new IllegalArgumentException("Rincian transaksi tidak sesuai.");
            }
            rincian = rincian.stream().sorted(Comparator.comparing(Baris::kode).thenComparingInt(Baris::isiPaket)).toList();
        }
        public BigDecimal total() { return jumlahkan(rincian); }
        public String status() { return batal ? "Dibatalkan" : jual ? "Berhasil" : "Tercatat"; }
        public Baris cari(String k, int isi) {
            return rincian.stream().filter(b -> b.kode().equals(k) && b.isiPaket()==isi).findFirst().orElse(null);
        }
        public BigDecimal jumlahProduk(String k) {
            return rincian.stream().filter(b -> b.kode().equals(k)).map(Baris::jumlahSatuan).reduce(NOL, BigDecimal::add);
        }
        public Nota batalkan() { return new Nota(jual, kode, tanggal, pemilik, info, true, rincian); }
    }

    public record Kenaikan(String kode, double lama, double terbaru) {}
    public record HasilSimpan(Nota nota, List<Kenaikan> kenaikan) {
        public HasilSimpan { kenaikan = List.copyOf(kenaikan); }
    }
    public record PerubahanHarga(Barang lama, double jual, double paket) {
        public PerubahanHarga { lama.denganHargaJual(jual,paket); }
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
        if (lama == null && (n.batal || !n.tanggal.equals(hariIni())))
            throw new IllegalArgumentException("Transaksi baru hanya untuk tanggal hari ini.");
        if (lama != null && (lama.batal || lama.jual != n.jual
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
        for (Baris b : n.rincian) {
            Barang asli = terkunci.get(b.kode);
            if (asli == null) throw new IllegalStateException("Produk tidak ditemukan.");
            kuantitas(b.jumlahSatuan(), asli.satuan(), false);
            Baris dulu = lama == null ? null : lama.cari(b.kode(),b.isiPaket());
            if (n.jual) {
                double berlaku = dulu == null ? asli.hargaJual(b.isiPaket()) : dulu.harga;
                if (Double.compare(b.harga, berlaku) != 0)
                    throw new IllegalStateException("Harga produk berubah. Buka ulang formulir.");
            }
        }
        if (n.jual) {
            LayananPenjualan kasir = new LayananPenjualan(stok);
            Penjualan jual = new Penjualan(n.kode, n.tanggal, akun);
            Function<Baris,DetailPenjualan> detail = b -> new DetailPenjualan(jual,p.get(b.kode),b.jumlah,b.harga,b.isiPaket);
            if (lama == null) {
                n.rincian.stream().map(detail).forEach(jual::tambahDetail);
                kasir.simpanPenjualan(jual);
            } else {
                jual.pulihkan(lama.rincian.stream().map(detail).toList());
                kasir.muat(jual);
                if (n.batal) kasir.batalkanPenjualan(jual);
                else kasir.koreksiPenjualan(jual,n.rincian.stream().map(detail).toList());
            }
        } else {
            Pembelian beli = new Pembelian(n.kode, n.tanggal, n.info, akun);
            Function<Baris,DetailPembelian> detail = b -> new DetailPembelian(beli,p.get(b.kode),b.jumlah,b.totalBeli);
            if (lama == null) {
                n.rincian.stream().map(detail).forEach(beli::tambahDetail);
                stok.catatPembelian(beli);
            } else {
                beli.pulihkan(lama.rincian.stream().map(detail).toList());
                stok.muat(beli);
                if (n.batal) stok.hapusPembelian(beli);
                else stok.ubahPembelian(beli,n.rincian.stream().map(detail).toList());
            }
        }
        return p;
    }
}
