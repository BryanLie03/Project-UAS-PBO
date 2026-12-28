package com.mamadanes.controller;

import com.mamadanes.model.Data;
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
        l.tampilkan("catat", !jual);
        if (!jual) l.klik("catat", () -> { halaman = tabel.halaman(); form(); });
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

    void form() { new Form().buka(); }

    private final class Form {
        private final Layar l;
        private final Tabel tabel;
        private final Map<String, Baris> isi = new LinkedHashMap<>();
        private final Map<String, String> jumlah = new HashMap<>();
        private DatePicker tanggal;

        Form() {
            String aksi = "Catat " + judul;
            l = menu.buka("form-transaksi", nama, judul + "   ›   " + aksi);
            l.tulis("judul", aksi);
            tabel = new Tabel(l, 720, new int[]{29, 19, 15, 21, 16},
                    "Produk", ">Harga satuan", "Jumlah", ">Subtotal", "Tindakan");
        }

        void tambah(Baris b) {
            isi.put(b.kode(), b);
            jumlah.put(b.kode(), Integer.toString(b.jumlah()));
        }

        double harga(Barang b) { return b.harga(jual); }

        long tersedia(Barang b) { return b.stok(); }

        @SuppressWarnings("unchecked")
        void buka() {
            l.tulis("dicatat_oleh", sesi.akun().getUsername());
            l.tulis("rincian", "Rincian " + nama);
            l.tulis("label_harga", jual ? "Harga jual" : "Harga beli");
            l.tulis("simpan", "Simpan " + judul);
            l.tulis("total_teks", "Total " + nama);
            l.tampilkan("grup_info", !jual);
            tanggal = l.tanggal("tanggal_transaksi", LocalDate.now());
            ComboBox<Barang> pilihan = l.komponen("produk", ComboBox.class);
            pilihan.getItems().addAll(sesi.data().barang().values().stream().filter(Barang::aktif)
                    .sorted(Comparator.comparing(Barang::nama, String.CASE_INSENSITIVE_ORDER)).toList());
            pilihan.setVisibleRowCount(7);
            l.tulis("jumlah", "1");
            if (pilihan.getItems().isEmpty()) l.tulis("petunjuk", "Tambahkan produk aktif melalui Data Produk.");
            pilihan.setOnAction(e -> {
                Barang b = pilihan.getValue();
                if (b == null) return;
                l.tulis("harga", rp(harga(b)));
                String bantuan = jual ? "Maksimal " + tersedia(b) + " " + b.satuan() + " untuk transaksi ini."
                                      : "Masukkan jumlah pembelian minimal 1.";
                if (isi.containsKey(b.kode())) bantuan = "Produk sudah ada. Ubah jumlah pada baris rincian.";
                l.tulis("petunjuk", "Stok tersedia " + b.stok() + " " + b.satuan() + ". " + bantuan);
            });
            l.klik("tombol_tambah_produk", () -> menu.coba(() -> {
                Barang b = pilihan.getValue();
                if (b == null) throw new IllegalArgumentException("Pilih produk terlebih dahulu.");
                if (isi.containsKey(b.kode())) throw new IllegalArgumentException("Ubah jumlah di baris rincian.");
                int qty = bulat(l.baca("jumlah"));
                if (jual && qty > tersedia(b)) throw new IllegalArgumentException("Stok tidak mencukupi untuk " + b.nama());
                tambah(new Baris(b.kode(), qty, harga(b)));
                l.tulis("jumlah", "1");
                pilihan.getSelectionModel().clearSelection();
                l.tulis("harga", "");
                l.tulis("petunjuk", "Produk ditambahkan. Periksa jumlah di dalam rincian.");
                rincian(halamanUntuk(isi.size() - 1));
            }));
            l.klik("tombol_kembali", Transaksi.this::daftar);
            l.klik("tombol_batal", Transaksi.this::daftar);
            l.klik("simpan", () -> menu.coba(this::simpan));
            rincian(0);
            sesi.tampil(l);
        }

        Baris ambil(Baris b) {
            int qty = bulat(jumlah.get(b.kode()));
            if (qty == 0) throw new IllegalArgumentException("Jumlah harus di atas nol untuk " + produk(b).nama());
            return new Baris(b.kode(), qty, b.harga());
        }

        void total() {
            l.tulis("rekap", "Jumlah jenis produk: " + isi.size());
            try {
                l.tulis("nominal", rp(Data.jumlahkan(isi.values().stream().map(this::ambil).toList())));
            } catch (IllegalArgumentException e) {
                l.tulis("nominal", "Periksa jumlah");
            }
        }

        void rincian(int tujuan) {
            tabel.isi(List.copyOf(isi.values()), tujuan, b -> {
                Barang item = produk(b);
                TextField qty = new TextField(jumlah.get(b.kode()));
                qty.setAccessibleText("Jumlah " + item.nama());
                qty.setMinWidth(0);
                Label sub = angka("");
                Runnable hitung = () -> {
                    try {
                        String nilai = rp(ambil(b).subtotal());
                        sub.setText(nilai);
                        sub.setTooltip(new Tooltip(nilai));
                    } catch (IllegalArgumentException e) {
                        sub.setText("Periksa jumlah");
                        sub.setTooltip(null);
                    }
                };
                qty.textProperty().addListener((obs, dulu, baru) -> {
                    jumlah.put(b.kode(), baru);
                    hitung.run();
                    total();
                });
                hitung.run();
                Button hapus = aksi("Hapus", () -> {
                    isi.remove(b.kode());
                    jumlah.remove(b.kode());
                    rincian(tabel.halaman());
                });
                return new Node[]{identitas(item.nama(), item.kode() + " · " + item.satuan()),
                        angka(rp(b.harga())), qty, sub, hapus};
            });
            total();
        }

        void simpan() {
            List<Baris> baris = isi.values().stream().map(this::ambil).toList();
            LocalDate hari = tanggal.getValue();
            Nota n = new Nota(jual, l.baca("kode_transaksi"), hari, sesi.akun().getUsername(),
                    jual ? "" : l.baca("info"), false, baris);
            sesi.simpan(() -> {
                sesi.db().simpan(sesi.akun(), null, n);
                return null;
            }, () -> {
                if (hari.isBefore(awal) || hari.isAfter(akhir)) {
                    awal = hari.withDayOfMonth(1);
                    akhir = awal.plusMonths(1).minusDays(1);
                }
                halaman = halamanUntuk(sesi.data().periode(jual, awal, akhir).indexOf(n));
                detail(n);
            });
        }
    }
}
