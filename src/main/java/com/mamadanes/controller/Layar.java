package com.mamadanes.controller;

import com.mamadanes.App;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.converter.LocalDateStringConverter;

public final class Layar {
    public static final DateTimeFormatter PENDEK = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    public final Pane root;
    private final Map<String, Object> komponen = new HashMap<>();

    public Layar(String nama) {
        if (nama.equals("login") || nama.equals("konfirmasi")) {
            root = bacaFXML(nama);
            if (nama.equals("login")) {
                root.widthProperty().addListener((p, lama, baru) ->
                        tampilkan("panelToko", baru.doubleValue() >= 900));
            }
        } else {
            root = bacaFXML("utama");
            Pane isi = bacaFXML(nama);
            komponen("isi", ScrollPane.class).setContent(isi);
            root.widthProperty().addListener((p, lama, baru) -> aturMenu(baru.doubleValue()));
            root.heightProperty().addListener((p, lama, baru) ->
                    panel("sidebar").setSpacing(baru.doubleValue() < 640 ? 3 : 10));
            aturMenu(1366);
            for (String id : List.of("statistik", "ringkasan", "cepat", "periode", "pilihan", "bidang", "panel_transaksi")) {
                if (komponen.containsKey(id)) aturKisi(id);
            }
        }
    }

    private Pane bacaFXML(String nama) {
        var berkas = App.class.getResource("view/" + nama + ".fxml");
        if (berkas == null) throw new IllegalStateException("Berkas FXML tidak ditemukan: " + nama);
        try {
            FXMLLoader loader = new FXMLLoader(berkas);
            Pane hasil = loader.load();
            komponen.putAll(loader.getNamespace());
            return hasil;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membuka tampilan " + nama, e);
        }
    }

    private void aturMenu(double lebar) {
        boolean kecil = lebar < 1220;
        VBox menu = komponen("sidebar", VBox.class);
        menu.setPrefWidth(kecil ? 80 : 238);
        for (String id : List.of("nama_toko", "pemilik", "label_menu")) tampilkan(id, !kecil);
        for (Node n : menu.getChildren()) {
            if (n instanceof Button b) {
                b.setContentDisplay(kecil ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
                if (b.getTooltip() == null) b.setTooltip(new Tooltip(b.getText()));
            }
        }
    }

    private void aturKisi(String id) {
        GridPane grid = komponen(id, GridPane.class);
        int normal = grid.getColumnConstraints().size();
        grid.widthProperty().addListener((p, lama, baru) -> {
            double lebar = baru.doubleValue();
            int kolom = normal;
            if (id.equals("panel_transaksi")) kolom = lebar < 1040 ? 1 : 2;
            else if (id.equals("ringkasan")) kolom = lebar < 830 ? 1 : 2;
            else if (normal == 4 && lebar < 880) kolom = 2;
            else if (normal == 3 && lebar < 685) kolom = 1;
            if (lebar < 540) kolom = 1;

            if (kolom == grid.getColumnConstraints().size()) return;
            grid.getColumnConstraints().clear();
            for (int i = 0; i < kolom; i++) {
                ColumnConstraints c = new ColumnConstraints();
                double persen = id.equals("ringkasan") && kolom == 2
                        ? (i == 0 ? 58 : 42) : 100.0 / kolom;
                c.setPercentWidth(persen);
                grid.getColumnConstraints().add(c);
            }
            for (int i = 0; i < grid.getChildren().size(); i++) {
                Node anak = grid.getChildren().get(i);
                GridPane.setColumnIndex(anak, i % kolom);
                GridPane.setRowIndex(anak, i / kolom);
            }
        });
    }

    public <T> T komponen(String id, Class<T> tipe) {
        return tipe.cast(Objects.requireNonNull(komponen.get(id), "Periksa fx:id " + id));
    }

    public void tampilkan(String id, boolean tampil) {
        Node n = komponen(id, Node.class);
        n.setManaged(tampil);
        n.setVisible(tampil);
    }

    public VBox panel(String id) { return komponen(id, VBox.class); }
    public TextField isian(String id) { return komponen(id, TextField.class); }
    public Button tombol(String id) { return komponen(id, Button.class); }
    public void klik(String id, Runnable aksi) { tombol(id).setOnAction(e -> aksi.run()); }
    public String baca(String id) { return isian(id).getText().strip(); }

    public void tulis(String id, Object nilai) {
        String teks = String.valueOf(nilai);
        Object node = komponen.get(id);
        if (node instanceof TextField t) t.setText(teks);
        else {
            Labeled label = komponen(id, Labeled.class);
            label.setText(teks);
            if (label instanceof Label) label.setTooltip(new Tooltip(teks));
        }
    }

    public DatePicker tanggal(String id, LocalDate nilai) {
        DatePicker tanggal = komponen(id, DatePicker.class);
        tanggal.setConverter(new LocalDateStringConverter(PENDEK, PENDEK));
        tanggal.setValue(nilai);
        return tanggal;
    }
}
