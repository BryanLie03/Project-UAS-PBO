package com.mamadanes.controller;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class Tabel {
    private Tabel() {}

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
}
