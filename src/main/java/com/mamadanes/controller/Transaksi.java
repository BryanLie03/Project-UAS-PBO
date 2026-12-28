package com.mamadanes.controller;

import com.mamadanes.model.Data.*;
import java.time.LocalDate;
import java.util.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import static com.mamadanes.controller.Layar.PENDEK;
import static com.mamadanes.controller.Tabel.*;
import static com.mamadanes.util.Format.bulat;
import static com.mamadanes.util.Format.rp;

final class Transaksi {
    private final Halaman menu;
    private final Sesi sesi;
    private final boolean jual;
    private final String nama;
    private final String judul;
    private LocalDate awal = LocalDate.now().withDayOfMonth(1);
    private LocalDate akhir = awal.plusMonths(1).minusDays(1);
    private int halaman;

    Transaksi(Halaman menu, boolean jual) {
        this.menu = menu;
        this.sesi = menu.sesi;
        this.jual = jual;
        nama = jual ? "penjualan" : "pembelian";
        judul = jual ? "Penjualan" : "Pembelian";
    }

    void semua() {
        List<Nota> data = sesi.data().nota().stream().filter(n -> n.jual() == jual).toList();
        if (!data.isEmpty()) {
            awal = data.getLast().tanggal();
            akhir = data.getFirst().tanggal();
        }
        halaman = 0;
        daftar();
    }

    void daftar() {
        Layar l = menu.buka("daftar-transaksi", nama, judul);
        String ringkasan = jual ? "pendapatan penjualan" : "pengeluaran pembelian";
        l.tulis("judul", "Kelola " + judul);
        l.tulis("deskripsi", "Lihat transaksi dan total " + ringkasan + " pada periode yang dipilih.");
        l.tulis("daftar", "Daftar " + nama);
        l.tulis("catat", "Catat " + judul);

        DatePicker dari = l.tanggal("tanggal_awal", awal);
        DatePicker sampai = l.tanggal("tanggal_akhir", akhir);
        l.klik("terapkan", () -> {
            if (dari.getValue() == null || sampai.getValue() == null || dari.getValue().isAfter(sampai.getValue())) {
                sesi.pesan("Periksa periode", "Tanggal awal harus sama dengan atau sebelum tanggal akhir.");
                return;
            }
            awal = dari.getValue();
            akhir = sampai.getValue();
            halaman = 0;
            sesi.muat(this::daftar, false);
        });

        List<Nota> data = sesi.data().periode(jual, awal, akhir);
        long batal = data.stream().filter(Nota::batal).count();
        l.tulis("cakupan", awal.format(PENDEK) + " – " + akhir.format(PENDEK));
        l.tulis("rekap", "Total " + ringkasan);
        l.tulis("sebelumnya", (data.size() - batal) + " transaksi " +
                (jual ? "berhasil" : "tercatat") + " · " + batal + " dibatalkan");
        l.tulis("nominal", rp(Isi.efektif(data)));

        Tabel tabel = new Tabel(l, 920, new int[]{13, 15, 15, 16, 14, 27},
                "Kode", "Tanggal", jual ? "Jenis produk" : "Keterangan", ">Total", "Status", "Tindakan");
        l.tampilkan("catat", false);
        tabel.isi(data, halaman, n -> {
            String info = jual ? n.rincian().size() + " jenis" : n.info().isBlank() ? "—" : n.info();
            HBox opsi = tindakan(aksi("Detail", () -> { halaman = tabel.halaman(); detail(n); }));
            return new Node[]{teks(n.kode(), "tebal"), teks(n.tanggal().format(PENDEK)),
                    teks(info), angka(rp(n.total())), status(n.status()), opsi};
        });
        sesi.tampil(l);
    }

    private Barang produk(Baris b) { return sesi.data().barang().get(b.kode()); }

    private void detail(Nota n) {
        Layar l = menu.buka("detail-transaksi", nama, judul + "   ›   Detail " + judul);
        l.tulis("judul", "Detail " + judul);
        l.tulis("kode", n.kode());
        l.tulis("tanggal", n.tanggal().format(Halaman.PANJANG));
        l.tulis("oleh", n.pemilik());
        l.tampilkan("grup_info", !jual);
        if (!jual) l.tulis("info", n.info().isBlank() ? "—" : n.info());
        l.tulis("total_teks", "Total " + nama);
        l.tulis("nominal", rp(n.total()));
        l.komponen("status", HBox.class).getChildren().add(status(n.status()));
        Tabel tabel = new Tabel(l, 710, new int[]{30, 20, 13, 13, 24},
                "Produk / kode", ">Harga satuan", ">Jumlah", "Satuan", ">Subtotal");
        tabel.isi(n.rincian(), 0, b -> {
            Barang produk = produk(b);
            return new Node[]{identitas(produk.nama(), produk.kode()), angka(rp(b.harga())),
                    angka("" + b.jumlah()), teks(produk.satuan()), angka(rp(b.subtotal()))};
        });
        l.klik("tombol_kembali", this::daftar);
        l.klik("tombol_kembali_2", this::daftar);
        l.tampilkan("edit", false);
        l.tampilkan("batalkan", false);
        sesi.tampil(l);
    }
}
