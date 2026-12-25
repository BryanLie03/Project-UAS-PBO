package com.mamadanes.controller;

import com.mamadanes.App;
import java.io.IOException;
import java.util.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class Layar {
    public final Pane root;
    private final Map<String, Object> komponen = new HashMap<>();

    public Layar(String nama) {
        root = bacaFXML(nama);
        root.widthProperty().addListener((p, lama, baru) ->
                tampilkan("panelToko", baru.doubleValue() >= 900));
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
}
