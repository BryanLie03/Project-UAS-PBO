package com.mamadanes;

import com.mamadanes.controller.*;
import com.mamadanes.database.TokoDAO;
import com.mamadanes.database.KoneksiDatabase;
import com.mamadanes.model.Data.Isi;
import com.mamadanes.model.Pengguna;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.*;
import javafx.geometry.Rectangle2D;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.*;

public final class App extends Application implements Sesi {
    private final TokoDAO db = new TokoDAO();
    private final ExecutorService pekerja = Executors.newSingleThreadExecutor();
    private final StackPane kanvas = new StackPane();
    private final StackPane layar = new StackPane();
    private final StackPane tunggu = new StackPane(new ProgressIndicator());
    private Stage stage;
    private Layar aktif, dialog;
    private boolean sibuk, selesai;
    private Pengguna akun;
    private Isi data;
    private int gagal;
    private long bukaLagi;

    public static void main(String[] args) { launch(args); }
    @Override
    public void start(Stage primary) throws Exception {
        stage = primary;
        for (String nama : new String[]{"Regular", "Bold"}) {
            try (InputStream in = getClass().getResourceAsStream("fonts/Inter-"+nama + ".ttf")) {
                if (in != null) Font.loadFont(in, 18);
            }
        }
        layar.setStyle("-fx-background-color: #f5f7f4;");
        tunggu.setStyle("-fx-background-color: rgba(246,249,247,0.78);");
        tunggu.setVisible(false);
        layar.getChildren().addAll(kanvas, tunggu);

        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(layar, Math.min(1350, area.getWidth() * 0.92),
                Math.min(880, area.getHeight() * 0.90));
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE && dialog != null && !sibuk) {
                tutupDialog();
            }
        });
        stage.setTitle("Mama Danes • Toko sembako");
        stage.setScene(scene);
        stage.setMinWidth(Math.min(760, area.getWidth() * 0.95));
        stage.setMinHeight(Math.min(560, area.getHeight() * 0.89));
        stage.setMaximized(true);
        stage.setFullScreenExitHint("Tekan Esc atau F11 untuk kembali ke jendela biasa.");
        stage.setOnCloseRequest(e -> {
            if (sibuk) { e.consume(); return; }
            if (akun != null) {
                e.consume();
                if (dialog == null) keluar();
            }
        });
        stage.show();
        if (System.getenv("MAMA_DB_USER") == null || System.getenv("MAMA_DB_USER").isBlank()) {
            Platform.runLater(this::konfigurasi);
        } else {
            login();
        }
    }

    private void konfigurasi() {
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(stage); d.setTitle("Mama Danes • Koneksi lokal");
        d.setHeaderText("Hubungkan MySQL Laragon ke mama_danes");
        ButtonType lanjut = new ButtonType("Hubungkan", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(lanjut, ButtonType.CANCEL);
        TextField pengguna = new TextField("mama_app");
        PasswordField kunci = new PasswordField();
        TextField port = new TextField(System.getenv().getOrDefault("MAMA_DB_PORT", "3306"));
        VBox v = new VBox(9, new Label("Pengguna MySQL lokal"), pengguna, new Label("Kata sandi MySQL"),
                kunci, new Label("Port di localhost"), port, new Label("Informasi ini hanya dipakai selama aplikasi terbuka."));
        v.setStyle("-fx-padding:14; -fx-font-size:16px; -fx-font-family:Inter;");
        d.getDialogPane().setContent(v);
        while (true) {
            if (d.showAndWait().orElse(ButtonType.CANCEL) != lanjut) { stage.close(); Platform.exit(); return; }
            try { KoneksiDatabase.atur(pengguna.getText(), kunci.getText(), port.getText().strip()); break; }
            catch (IllegalArgumentException e) { pesan("Periksa isian", e.getMessage()); }
        }
        kunci.clear();
        login();
    }

    @Override
    public void stop() {
        selesai = true;
        if (akun != null) akun.logout();
        pekerja.shutdown();
    }

    public Pengguna akun() { return akun; }
    public Isi data() { return data; }
    public TokoDAO db() { return db; }
    public void tampil(Layar l) {
        aktif = l;
        dialog = null;
        kanvas.getChildren().setAll(l.root);
        layar.requestFocus();
    }

    public void pesan(String judul, String isi) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.initOwner(stage); a.setTitle("Mama Danes");
        a.setHeaderText(judul);
        Label teks = new Label(isi);
        teks.setWrapText(true); teks.setMaxWidth(460);
        teks.setStyle("-fx-font-family:Inter; -fx-font-size:16px;");
        a.getDialogPane().setContent(teks);
        a.showAndWait();
    }

    private void tutupDialog() {
        if (dialog != null) kanvas.getChildren().remove(dialog.root);
        dialog = null;
        aktif.root.setDisable(false);
        layar.requestFocus();
    }

    public void konfirmasi(String nama, String subjek, String deskripsi, Runnable aksi) {
        if (sibuk || dialog != null) return;
        Layar d = new Layar("konfirmasi");
        String judul, tombol, catatan;
        switch (nama) {
            case "hapus-produk" -> {
                judul = "Hapus produk ini?";
                tombol = "Hapus Produk";
                catatan = "Produk akan disembunyikan dari daftar. Kodenya tidak dapat digunakan ulang.";
            }
            case "nonaktif-produk" -> {
                judul = "Nonaktifkan produk ini?";
                tombol = "Nonaktifkan";
                catatan = "Produk tidak dapat dipilih pada transaksi baru. Data dan riwayat tetap tersimpan.";
            }
            case "batal-pembelian" -> {
                judul = "Batalkan pembelian ini?";
                tombol = "Batalkan Pembelian";
                catatan = "Riwayat tetap ada dan nominal dikeluarkan dari total pengeluaran. " +
                          "Pembatalan ditolak jika stok menjadi negatif.";
            }
            case "batal-penjualan" -> {
                judul = "Batalkan penjualan ini?";
                tombol = "Batalkan Penjualan";
                catatan = "Riwayat tetap ada dan nominal dikeluarkan dari total pendapatan. " +
                          "Penjualan hanya dapat dibatalkan satu kali.";
            }
            case "keluar" -> {
                judul = "Keluar dari akun?";
                tombol = "Keluar";
                catatan = "Draf yang belum disimpan akan hilang. Anda perlu masuk kembali untuk mengakses aplikasi.";
            }
            default -> throw new IllegalArgumentException("Pilihan konfirmasi tidak dikenal.");
        }
        d.tulis("judul", judul);
        d.tulis("subjek", subjek);
        d.tulis("rincian", deskripsi);
        d.tulis("pesan", catatan);
        d.tulis("setuju", tombol);
        d.klik("tombol_kembali", this::tutupDialog);
        d.klik("setuju", () -> { tutupDialog(); aksi.run(); });
        dialog = d;
        aktif.root.setDisable(true);
        kanvas.getChildren().add(d.root);
        d.tombol("tombol_kembali").requestFocus();
    }

    public void keluar() {
        konfirmasi("keluar", "Akun pemilik usaha", "Nama pengguna: "+akun.getUsername(), this::login);
    }

    private void kesalahan(Throwable e) {
        String isi = "Operasi tidak dapat diselesaikan. Periksa kembali data dan koneksi.";
        if (e instanceof SQLException q) {
            isi = switch (q.getErrorCode()) {
                case 1045, 1044, 1142 -> "Periksa nama, sandi, dan izin akun MySQL di Laragon.";
                case 1049, 1146, 1054 -> "Periksa struktur database mama_danes. Database lama memerlukan migrasi_v2.sql.";
                case 1062 -> "Kode atau akun telah digunakan. Gunakan nilai yang berbeda.";
                case 1205, 1213 -> "Data sedang digunakan. Muat ulang daftar sebelum mengulang.";
                default -> "Periksa MySQL Laragon, port, dan koneksi. Periksa riwayat sebelum mengulang. Kode MySQL "+q.getErrorCode() + ".";
            };
        } else if (e instanceof ArithmeticException) isi = "Jumlah melebihi batas penyimpanan stok.";
        else if (e instanceof IllegalArgumentException || e instanceof IllegalStateException) isi = e.getMessage();
        if (akun != null && !akun.isLoginAktif()) login();
        pesan("Periksa kembali", isi);
        if (akun == null && e instanceof SQLException) {
            Platform.runLater(this::konfigurasi);
        }
    }
    private <T> void proses(Callable<T> tugas, Consumer<T> lanjut) {
        if (sibuk) return;
        sibuk = true;
        tunggu.setVisible(true);
        kanvas.setDisable(true);
        pekerja.submit(() -> {
            try {
                T hasil = tugas.call();
                Platform.runLater(() -> {
                    if (selesai) return;
                    siap();
                    try { lanjut.accept(hasil); }
                    catch (RuntimeException ex) { kesalahan(ex); }
                });
            } catch (Exception ex) { Platform.runLater(() -> {
                if (!selesai) { siap(); kesalahan(ex); }
            }); }
        });
    }

    private void siap() {
        sibuk = false;
        tunggu.setVisible(false);
        kanvas.setDisable(false);
    }

    public void simpan(Callable<Void> tugas, Runnable sesudah) {
        proses(tugas, hasil -> muat(sesudah, true));
    }

    public void muat(Runnable sesudah, boolean tersimpan) {
        proses(() -> {
            try { return db.muat(akun); }
            catch (Exception e) {
                if (tersimpan) {
                    akun.logout();
                    throw new IllegalStateException("Perubahan sudah tersimpan. Masuk lagi untuk membaca data terbaru.");
                }
                throw e;
            }
        }, baru -> {data = baru;sesudah.run();});
    }
    private void login() {
        if (akun != null) akun.logout();
        akun = null;
        data = null;
        Layar l = new Layar("login");
        tampil(l);
        TextField user = l.isian("namaPengguna");
        TextField sandi = l.isian("kataSandi");
        ToggleButton mata = l.komponen("lihatSandi", ToggleButton.class);
        TextField jelas = l.isian("terlihat");
        mata.selectedProperty().addListener((obs, a, b) -> {
            TextField asal = b ? sandi : jelas, tujuan = b ? jelas : sandi;
            tujuan.setText(asal.getText()); asal.clear(); asal.setVisible(false);
            tujuan.setVisible(true); tujuan.requestFocus(); tujuan.end();
            mata.setAccessibleText(b ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
        });
        l.klik("tombolMasuk", () -> {
            if (sibuk) return;
            String nama = user.getText().strip(), kata = (mata.isSelected() ? jelas : sandi).getText();
            if (nama.isBlank() || kata.isBlank()) { l.tulis("catatan", "Lengkapi nama pengguna dan kata sandi."); return; }
            long sisa = bukaLagi-System.nanoTime();
            if (bukaLagi != 0 && sisa>0) { l.tulis("catatan", "Tunggu "+(sisa/1_000_000_000L + 1) + " detik untuk mencoba lagi.");return; }
            sandi.clear(); jelas.clear(); mata.setSelected(false);
            proses(() -> {
                Pengguna p = db.masuk(nama, kata);
                if (p == null) return null;
                return new Hasil(p, db.muat(p));
            }, hasil -> {
                if (hasil == null) {
                    gagal++;
                    if (gagal >= 5) bukaLagi = System.nanoTime() + 30_000_000_000L;
                    l.tulis("catatan", gagal >= 5 ? "Terlalu banyak percobaan. Tunggu 30 detik." : "Nama pengguna atau kata sandi salah.");
                    sandi.requestFocus(); return;
                }
                gagal = 0; bukaLagi = 0;
                akun = hasil.akun(); data = hasil.data();
                new Halaman(this).dashboard();
            });
        });
        user.setOnAction(e -> (mata.isSelected() ? jelas : sandi).requestFocus());
        proses(db::belumAdaPemilik, kosong -> {
            if (kosong) akunAwal(l); else user.requestFocus();
        });
    }

    private record Hasil(Pengguna akun, Isi data) {}
    private void akunAwal(Layar l) {
        l.tulis("catatan", "Belum ada akun. Tekan Masuk untuk membuat akun pemilik.");
        l.klik("tombolMasuk", () -> proses(db::belumAdaPemilik, belum -> {
            if (belum) akunAwal(l); else login();
        }));
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(stage); d.setTitle("Mama Danes • Penggunaan pertama");
        d.setHeaderText("Buat akun pemilik toko di database yang masih kosong");
        ButtonType buat = new ButtonType("Buat akun", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(buat, ButtonType.CANCEL);
        TextField nama = new TextField();
        PasswordField kata = new PasswordField(), ulang = new PasswordField();
        VBox isi = new VBox(9, new Label("Nama pengguna"), nama, new Label("Kata sandi pemilik (8–256 karakter, huruf dan angka)"),
            kata, new Label("Ulangi kata sandi"), ulang, new Label("Gunakan sandi tersendiri untuk aplikasi ini."));
        isi.setStyle("-fx-font-family:Inter; -fx-font-size:16px; -fx-padding:12;");
        d.getDialogPane().setContent(isi);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != buat) return;
        String u = nama.getText().strip(), p = kata.getText();
        boolean cocok = p.equals(ulang.getText());
        kata.clear();ulang.clear();
        if (!cocok) {pesan("Kata sandi tidak sama", "Tekan Masuk untuk mencoba lagi.");return;}
        proses(() -> {db.buatPemilik(u, p);return u;}, namaBaru -> {
            login();
            aktif.tulis("namaPengguna", namaBaru);
            aktif.tulis("catatan", "Akun sudah dibuat. Masukkan kata sandi pemilik.");
        });
    }
}
