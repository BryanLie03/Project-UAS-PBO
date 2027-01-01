package com.mamadanes.controller;

import com.mamadanes.database.TokoDAO.Aksi;
import com.mamadanes.model.Data;
import com.mamadanes.model.Data.*;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;
import javafx.scene.control.CheckBox;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.scene.Node;
import javafx.scene.layout.*;
import static com.mamadanes.controller.Tabel.*;
import static com.mamadanes.util.Format.*;

public final class Halaman {
    static final DateTimeFormatter PANJANG = DateTimeFormatter.ofPattern("d MMMM uuuu", ID);
    final Sesi sesi;
    private final Transaksi penjualan;
    private final Transaksi pembelian;

    public Halaman(Sesi sesi) {
        this.sesi = sesi;
        penjualan = new Transaksi(this, true);
        pembelian = new Transaksi(this, false);
    }

    Layar buka(String nama, String menu, String judul) {
        Layar l = new Layar(nama);
        l.tulis("pengguna", sesi.akun().getUsername());
        l.tulis("hari", Data.hariIni().format(PANJANG));
        l.tulis("jalur", judul);
        l.tombol("menu_" + menu).getStyleClass().add("aktif");
        l.klik("menu_dashboard", () -> sesi.muat(this::dashboard, false));
        l.klik("menu_data_produk", () -> sesi.muat(() -> daftar(false, 0), false));
        l.klik("menu_penjualan", () -> sesi.muat(penjualan::daftar, false));
        l.klik("menu_pembelian", () -> sesi.muat(pembelian::daftar, false));
        l.klik("menu_stok_produk", () -> sesi.muat(() -> daftar(true, 0), false));
        l.klik("tombol_keluar", sesi::keluar);
        return l;
    }

    void coba(Runnable tugas) {
        try {
            tugas.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            sesi.pesan("Periksa isian", e.getMessage());
        } catch (ArithmeticException e) {
            sesi.pesan("Periksa jumlah", "Angka terlalu besar.");
        }
    }

    public void dashboard() {
        Layar l = buka("dashboard", "dashboard", "Dashboard");
        Isi data = sesi.data();
        LocalDate kini = Data.hariIni();
        for (boolean jual : new boolean[]{true, false}) {
            int i = jual ? 1 : 2;
            List<Nota> hariIni = data.periode(jual, kini, kini);
            long jumlah = hariIni.stream().filter(n -> !n.batal()).count();
            l.tulis("angka" + i, rp(Isi.efektif(hariIni)));
            l.tulis("catatan" + i, jumlah + (jual ? " transaksi berhasil" : " transaksi tercatat"));
        }
        var barang = data.barang().values();
        var perhatian = barang.stream().filter(b -> b.aktif() && b.stok().compareTo(b.batas()) <= 0)
                .sorted(Comparator.comparing(Barang::stok)).toList();
        long habis = perhatian.stream().filter(b -> b.stok().signum() == 0).count();
        l.tulis("angka3", barang.stream().filter(Barang::aktif).count());
        l.tulis("catatan3", "Dari " + barang.size() + " produk terdaftar");
        l.tulis("angka4", perhatian.size());
        l.tulis("catatan4", (perhatian.size() - habis) + " hampir habis dan " + habis + " habis");

        VBox akhir = l.panel("terakhir");
        int[] kolom = {28, 34, 38};
        akhir.getChildren().add(baris(kolom, "kepala", teks("Kode"), teks("Tanggal"), angka("Total")));
        var terbaru = data.nota().stream().filter(n -> n.jual() && !n.batal()).limit(2).toList();
        if (terbaru.isEmpty()) akhir.getChildren().add(kosong("Belum ada penjualan berhasil."));
        for (Nota n : terbaru) {
            akhir.getChildren().add(baris(kolom, "baris", teks(n.kode(), "tebal"),
                    teks(n.tanggal().format(Layar.PENDEK)), angka(rp(n.total()))));
        }

        VBox stok = l.panel("restok");
        if (perhatian.isEmpty()) stok.getChildren().add(kosong("Tidak ada produk yang perlu diisi."));
        for (Barang b : perhatian.stream().limit(2).toList()) {
            stok.getChildren().add(baris(new int[]{60, 40}, "baris",
                    identitas(b.nama(), "Stok saat ini  " + jumlah(b.stok()) + " " + b.satuan()), status(b.kondisi())));
        }
        l.klik("tombol_catat_penjualan", () -> penjualan.form(null));
        l.klik("tombol_catat_pembelian", () -> pembelian.form(null));
        l.klik("tombol_tambah_produk", () -> formProduk(null, 0));
        l.klik("tombol_lihat_semua", penjualan::semua);
        l.klik("tombol_lihat_stok_produk", () -> daftar(true, 0));
        sesi.tampil(l);
    }

    private void daftar(boolean stok, int halaman) {
        Layar l = stok ? buka("stok", "stok_produk", "Stok Produk")
                       : buka("produk", "data_produk", "Data Produk");
        List<Barang> data = List.copyOf(sesi.data().barang().values());
        int jumlah = data.size();
        long aktif = data.stream().filter(Barang::aktif).count();
        l.tulis("cakupan", jumlah + " produk");
        if (stok) {
            l.tulis("angka1", aktif);
            String[] kondisi = {"Aman", "Hampir habis", "Habis"};
            for (int i = 0; i < kondisi.length; i++) {
                String nama = kondisi[i];
                l.tulis("angka" + (i + 2), data.stream().filter(b -> b.kondisi().equals(nama)).count());
            }
            l.klik("aksi_atas", () -> pembelian.form(null));
            Tabel tabel = new Tabel(l, 860, new int[]{25, 11, 15, 15, 16, 18},
                    "Produk / kode", "Satuan", ">Stok saat ini", ">Batas bawah", "Status produk", "Kondisi stok");
            tabel.isi(data, halaman, b -> new Node[]{identitas(b.nama(), b.kode()), teks(b.satuan()),
                    angka(jumlah(b.stok())), angka(jumlah(b.batas())),
                    status(b.aktif() ? "Aktif" : "Nonaktif"), status(b.kondisi())});
        } else {
            l.tulis("angka1", jumlah);
            l.tulis("angka2", aktif);
            l.tulis("angka3", jumlah - aktif);
            Tabel tabel = new Tabel(l, 970, new int[]{18, 8, 13, 13, 7, 12, 29},
                    "Produk / kode", "Satuan", ">Harga beli", ">Harga jual", ">Stok", "Status", "Tindakan");
            l.klik("aksi_atas", () -> formProduk(null, tabel.halaman()));
            tabel.isi(data, halaman, b -> {
                HBox opsi = tindakan(aksi("Edit", () -> formProduk(b, tabel.halaman())));
                if (b.aktif()) opsi.getChildren().add(aksi("Nonaktifkan", () -> ubahStatus(tabel, b, false)));
                if (!b.riwayat()) opsi.getChildren().add(aksi("Hapus", () -> ubahStatus(tabel, b, true)));
                return new Node[]{identitas(b.nama(), b.kode()), teks(b.satuan()),
                        angka(rp(b.beli())), hargaJual(b), angka(jumlah(b.stok())),
                        status(b.aktif() ? "Aktif" : "Nonaktif"), opsi};
            });
        }
        sesi.tampil(l);
    }

    private Node hargaJual(Barang b) {
        if(!b.adaPaket())return angka(rp(b.jual()));
        return identitas(rp(b.jual()),b.isiPaket()+" / "+rp(b.hargaPaket()));
    }

    private void ubahStatus(Tabel tabel, Barang b, boolean hapus) {
        sesi.konfirmasi(hapus ? "hapus-produk" : "nonaktif-produk", b.nama() + " · " + b.kode(),
                hapus ? "Belum memiliki riwayat transaksi." : "Stok saat ini " + jumlah(b.stok()) + " " + b.satuan(),
                () -> sesi.simpan(() -> {
                    sesi.db().produk(sesi.akun(), hapus ? Aksi.HAPUS : Aksi.NONAKTIF, b, null);
                    return null;
                }, () -> daftar(false, tabel.halaman())));
    }

    private void formProduk(Barang b, int halaman) {
        boolean baru = b == null;
        String judul = baru ? "Tambah Produk" : "Edit Produk";
        Layar l = buka("form-produk", "data_produk", "Data Produk   ›   " + judul);
        l.tulis("stok_awal", baru ? "0" : jumlah(b.stok()));
        l.tulis("batas_bawah_stok", baru ? "0" : jumlah(b.batas()));
        l.tulis("status_produk", baru ? "Aktif secara otomatis" : b.aktif() ? "Aktif" : "Nonaktif");
        l.tulis("kode_produk", baru ? "Otomatis saat disimpan" : b.kode());
        CheckBox paket = l.komponen("aktif_paket",CheckBox.class);
        paket.setSelected(!baru && b.adaPaket());
        l.tampilkan("grup_paket",paket.isSelected());
        paket.selectedProperty().addListener((o,a,n)->l.tampilkan("grup_paket",n));
        if (!baru) {
            l.tulis("judul", judul);
            l.tulis("deskripsi", "Perbarui informasi produk yang terdaftar.");
            l.tulis("nama_produk", b.nama());
            l.tulis("satuan", b.satuan());
            l.tulis("harga_beli_rp", angka(b.beli()));
            l.tulis("harga_jual_rp", angka(b.jual()));
            if(b.adaPaket()){
                l.tulis("isi_paket",b.isiPaket());
                l.tulis("harga_paket",angka(b.hargaPaket()));
            }
            l.tulis("label_stok", "Stok saat ini");
            l.tulis("petunjuk", b.riwayat()
                    ? "Stok, satuan dan harga beli mengikuti riwayat transaksi. Harga jual dan paket dapat disesuaikan."
                    : "Stok produk yang sudah terdaftar berubah melalui transaksi.");
            l.tulis("simpan", "Simpan Perubahan");
            l.isian("stok_awal").setEditable(false);
            if(b.riwayat()){
                l.isian("harga_beli_rp").setEditable(false);
                l.isian("satuan").setEditable(false);
            }
        }
        for(String id:List.of("harga_beli_rp","harga_jual_rp","harga_paket")) Isian.rupiah(l.isian(id));
        for(String id:List.of("stok_awal","batas_bawah_stok")) Isian.jumlah(l.isian(id));
        Runnable kembali=()->daftar(false,halaman);
        l.klik("tombol_kembali",kembali);
        l.klik("tombol_batal",kembali);
        l.klik("simpan",()->coba(()->{
            String satuan=l.baca("satuan");
            Barang p=new Barang(baru?Data.OTOMATIS:b.kode(),l.baca("nama_produk"),satuan,
                    harga(l.baca("harga_beli_rp")),harga(l.baca("harga_jual_rp")),
                    kuantitas(l.baca("stok_awal"),satuan,true),kuantitas(l.baca("batas_bawah_stok"),satuan,true),
                    baru||b.aktif(),!baru&&b.riwayat(),paket.isSelected()?bulat(l.baca("isi_paket")):0,
                    paket.isSelected()?harga(l.baca("harga_paket")):BigDecimal.ZERO);
            AtomicReference<Barang> hasil=new AtomicReference<>();
            sesi.simpan(()->{
                hasil.set(sesi.db().produk(sesi.akun(),baru?Aksi.TAMBAH:Aksi.EDIT,b,p));
                return null;
            },()->{
                var kode=new ArrayList<>(sesi.data().barang().keySet());
                daftar(false,halamanUntuk(kode.indexOf(hasil.get().kode())));
            });
        }));
        sesi.tampil(l);
    }
}
