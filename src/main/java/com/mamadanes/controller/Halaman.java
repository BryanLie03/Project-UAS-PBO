package com.mamadanes.controller;

import com.mamadanes.model.Data.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.scene.layout.*;
import static com.mamadanes.controller.Tabel.*;
import static com.mamadanes.util.Format.*;

public final class Halaman {
    static final DateTimeFormatter PANJANG = DateTimeFormatter.ofPattern("d MMMM uuuu", ID);
    final Sesi sesi;

    public Halaman(Sesi sesi) {
        this.sesi = sesi;
    }

    Layar buka(String nama, String menu, String judul) {
        Layar l = new Layar(nama);
        l.tulis("pengguna", sesi.akun().getUsername());
        l.tulis("hari", LocalDate.now().format(PANJANG));
        l.tulis("jalur", judul);
        l.tombol("menu_" + menu).getStyleClass().add("aktif");
        l.klik("menu_dashboard", () -> sesi.muat(this::dashboard, false));
        l.klik("tombol_keluar", sesi::keluar);
        return l;
    }

    public void dashboard() {
        Layar l = buka("dashboard", "dashboard", "Dashboard");
        Isi data = sesi.data();
        LocalDate kini = LocalDate.now();
        for (boolean jual : new boolean[]{true, false}) {
            int i = jual ? 1 : 2;
            List<Nota> hariIni = data.periode(jual, kini, kini);
            long jumlah = hariIni.stream().filter(n -> !n.batal()).count();
            l.tulis("angka" + i, rp(Isi.efektif(hariIni)));
            l.tulis("catatan" + i, jumlah + (jual ? " transaksi berhasil" : " transaksi tercatat"));
        }
        var barang = data.barang().values();
        var perhatian = barang.stream().filter(b -> b.aktif() && b.stok() <= b.batas())
                .sorted(Comparator.comparingInt(Barang::stok)).toList();
        long habis = perhatian.stream().filter(b -> b.stok() == 0).count();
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
                    identitas(b.nama(), "Stok saat ini  " + b.stok() + " " + b.satuan()), status(b.kondisi())));
        }
        sesi.tampil(l);
    }
}
