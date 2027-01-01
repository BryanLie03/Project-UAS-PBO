package com.mamadanes.controller;

import java.util.List;
import java.util.function.Function;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class Tabel {
    public static final int BATAS = 10;
    private final VBox wadah;
    private final HBox navigasi;
    private final int[] lebar;
    private final String[] judul;
    private int halaman;

    public Tabel(Layar layar, int lebarMinimum, int[] persen, String... judul) {
        this(layar,"tabel","pager",lebarMinimum,persen,judul);
    }

    public Tabel(Layar layar, String idTabel, String idPager, int lebarMinimum, int[] persen, String... judul) {
        this.wadah = layar.panel(idTabel);
        this.navigasi = layar.komponen(idPager, HBox.class);
        this.lebar = persen;
        this.judul = judul;
        wadah.setMinWidth(lebarMinimum);
    }

    public int halaman() { return halaman; }

    public static int halamanUntuk(int indeks) {
        return Math.max(indeks, 0) / BATAS;
    }

    public <T> void isi(List<T> data, int tujuan, Function<T, Node[]> buatSel) {
        int jumlah = data.size();
        int terakhir = halamanUntuk(jumlah - 1);
        halaman = Math.max(0, Math.min(tujuan, terakhir));
        int awal = halaman * BATAS;
        int akhir = Math.min(awal + BATAS, jumlah);

        wadah.getChildren().clear();
        Node[] kepala = new Node[judul.length];
        for (int i = 0; i < judul.length; i++) {
            boolean kanan = judul[i].startsWith(">");
            kepala[i] = kanan ? angka(judul[i].substring(1)) : teks(judul[i]);
        }
        wadah.getChildren().add(baris(lebar, "kepala", kepala));
        if (jumlah == 0) wadah.getChildren().add(kosong("Belum ada data untuk ditampilkan."));
        for (T item : data.subList(awal, akhir)) {
            wadah.getChildren().add(baris(lebar, "baris", buatSel.apply(item)));
        }

        navigasi(data,buatSel,awal,akhir,terakhir,false);
    }

    public <T> void isiKartu(List<T> data,int tujuan,Function<T,Node[]> buatSel) {
        int jumlah=data.size();
        int terakhir=halamanUntuk(jumlah-1);
        halaman=Math.max(0,Math.min(tujuan,terakhir));
        int awal=halaman*BATAS,akhir=Math.min(awal+BATAS,jumlah);
        wadah.getChildren().clear();
        if(jumlah==0)wadah.getChildren().add(kosong("Belum ada produk. Tambahkan dari daftar produk."));
        for(T item:data.subList(awal,akhir))wadah.getChildren().addAll(buatSel.apply(item));
        navigasi(data,buatSel,awal,akhir,terakhir,true);
    }

    private <T> void navigasi(List<T> data,Function<T,Node[]> buatSel,int awal,int akhir,int terakhir,boolean kartu) {
        int jumlah=data.size();
        navigasi.getChildren().clear();
        navigasi.setVisible(jumlah > BATAS);
        navigasi.setManaged(jumlah > BATAS);
        if (jumlah <= BATAS) return;

        Label info = teks((awal + 1) + "–" + akhir + " dari " + jumlah + " data");
        HBox.setHgrow(info, Priority.ALWAYS);
        Button mundur = aksi("‹", () -> {if(kartu)isiKartu(data,halaman-1,buatSel);else isi(data,halaman-1,buatSel);});
        mundur.setAccessibleText("Halaman sebelumnya");
        Button maju = aksi("›", () -> {if(kartu)isiKartu(data,halaman+1,buatSel);else isi(data,halaman+1,buatSel);});
        maju.setAccessibleText("Halaman berikutnya");
        mundur.setDisable(halaman == 0);
        maju.setDisable(halaman == terakhir);
        Label nomor = new Label((halaman + 1) + " / " + (terakhir + 1));
        nomor.getStyleClass().add("tebal");
        navigasi.getChildren().addAll(info, mundur, nomor, maju);
    }

    public static GridPane baris(int[] persen, String gaya, Node... sel) {
        GridPane baris = new GridPane();
        baris.getStyleClass().add(gaya);
        baris.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < persen.length; i++) {
            ColumnConstraints kolom = new ColumnConstraints();
            kolom.setPercentWidth(persen[i]);
            baris.getColumnConstraints().add(kolom);
            baris.add(sel[i], i, 0);
        }
        return baris;
    }

    public static Label teks(String tulisan, String... gaya) {
        Label t = new Label(tulisan);
        t.setMinWidth(0);
        t.setMaxWidth(Double.MAX_VALUE);
        t.setTooltip(new Tooltip(tulisan));
        t.getStyleClass().addAll(gaya);
        return t;
    }

    public static Label angka(String s) {
        Label t = teks(s);
        t.setAlignment(Pos.CENTER_RIGHT);
        return t;
    }

    public static VBox identitas(String nama, String kode) {
        VBox kotak = new VBox(3, teks(nama, "tebal"), teks(kode, "kecil"));
        kotak.setMinWidth(0);
        return kotak;
    }

    public static Label kosong(String pesan) {
        Label teks = teks(pesan, "sekunder");
        teks.setAlignment(Pos.CENTER);
        teks.setMinHeight(90);
        teks.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(teks, Priority.ALWAYS);
        return teks;
    }

    public static Label status(String isi) {
        String gaya = switch (isi) {
            case "Habis" -> "habis";
            case "Hampir habis" -> "kurang";
            case "Dibatalkan", "Nonaktif", "Tidak dipantau" -> "netral";
            default -> "aman";
        };
        Label hasil = teks(isi, "badge", gaya);
        hasil.setMaxWidth(Region.USE_PREF_SIZE);
        return hasil;
    }

    public static HBox tindakan(Node... tombol) {
        HBox kotak = new HBox(6, tombol);
        kotak.setAlignment(Pos.CENTER_LEFT);
        return kotak;
    }

    public static Button aksi(String judul, Runnable tugas) {
        Button b = new Button(judul);
        b.getStyleClass().add("aksi");
        if (judul.equals("Hapus") || judul.equals("Batalkan")) b.getStyleClass().add("bahaya");
        b.setOnAction(e -> tugas.run());
        return b;
    }
}
