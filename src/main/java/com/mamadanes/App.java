package com.mamadanes;

import com.mamadanes.database.KoneksiDatabase;
import com.mamadanes.database.TokoDAO;
import java.sql.SQLException;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public final class App extends Application {
    private Stage stage;
    private final Button hubungkan = new Button("Hubungkan ke MySQL");
    private final Label status = new Label("Mama Danes");

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage primary) {
        stage = primary;
        VBox isi = new VBox(20, status, hubungkan);
        isi.setAlignment(javafx.geometry.Pos.CENTER);
        isi.setStyle("-fx-font-size: 18px; -fx-background-color: #f5f7f4;");
        stage.setTitle("Mama Danes • Koneksi lokal");
        stage.setScene(new Scene(isi, 960, 640));
        hubungkan.setOnAction(e -> konfigurasi());
        stage.show();
        if (System.getenv("MAMA_DB_USER") == null || System.getenv("MAMA_DB_USER").isBlank())
            Platform.runLater(this::konfigurasi);
        else periksa();
    }

    private void periksa() {
        hubungkan.setDisable(true);
        status.setText("Memeriksa database…");
        Thread pekerja = new Thread(() -> {
            try {
                boolean kosong = new TokoDAO().belumAdaPemilik();
                Platform.runLater(() -> status.setText("MySQL terhubung • 6 tabel tersedia • " +
                        (kosong ? "Belum ada akun" : "Akun tersedia")));
            } catch (SQLException | IllegalStateException e) {
                Platform.runLater(() -> status.setText("Periksa akun MySQL, port dan enam tabel mama_danes."));
            } finally {
                Platform.runLater(() -> hubungkan.setDisable(false));
            }
        });
        pekerja.setDaemon(true);
        pekerja.start();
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
        v.setStyle("-fx-padding:14; -fx-font-size:16px; ");
        d.getDialogPane().setContent(v);
        while (true) {
            if (d.showAndWait().orElse(ButtonType.CANCEL) != lanjut) { stage.close(); Platform.exit(); return; }
            try { KoneksiDatabase.atur(pengguna.getText(), kunci.getText(), port.getText().strip()); break; }
            catch (IllegalArgumentException e) { pesan("Periksa isian", e.getMessage()); }
        }
        kunci.clear();
        periksa();
    }

    public void pesan(String judul, String isi) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.initOwner(stage); a.setTitle("Mama Danes");
        a.setHeaderText(judul);
        Label teks = new Label(isi);
        teks.setWrapText(true); teks.setMaxWidth(460);
        teks.setStyle(" -fx-font-size:16px;");
        a.getDialogPane().setContent(teks);
        a.showAndWait();
    }
}
