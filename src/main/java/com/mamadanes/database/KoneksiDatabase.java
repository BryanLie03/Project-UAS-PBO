package com.mamadanes.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class KoneksiDatabase {
    private KoneksiDatabase() {
    }

    private static volatile String lokal;
    private static volatile String rahasia;
    private static volatile String nomor;

    public static void atur(String nama, String sandi, String port) {
        if (nama == null || nama.isBlank()) throw new IllegalArgumentException("Masukkan nama pengguna MySQL.");
        if (!port.matches("[0-9]{1,5}") || Integer.parseInt(port)<1 || Integer.parseInt(port)>65535)
            throw new IllegalArgumentException("Port harus 1 hingga 65535.");
        nomor = port;
        rahasia = sandi;
        lokal = nama.strip();
    }

    public static Connection buka() throws SQLException {
        String pengguna = lokal != null ? lokal : System.getenv("MAMA_DB_USER");
        if (pengguna == null || pengguna.isBlank()) {
            throw new IllegalStateException(
                "Isi MAMA_DB_USER di terminal yang digunakan untuk menjalankan Maven."
            );
        }

        String port = nomor != null ? nomor : System.getenv("MAMA_DB_PORT");
        if (port == null || port.isBlank()) {
            port = "3306";
        }
        if (!port.matches("[0-9]{1,5}") || Integer.parseInt(port) < 1
                || Integer.parseInt(port) > 65535) {
            throw new IllegalStateException("MAMA_DB_PORT harus berupa angka 1 sampai 65535.");
        }

        String url = "jdbc:mysql://localhost:" + port + "/mama_danes";
        String sandi = lokal != null ? rahasia : System.getenv("MAMA_DB_PASSWORD");
        Properties opsi = new Properties();
        opsi.setProperty("user", pengguna.trim());
        opsi.setProperty("password", sandi == null ? "" : sandi);
        opsi.setProperty("connectTimeout", "5000");
        opsi.setProperty("socketTimeout", "15000");
        opsi.setProperty("allowLoadLocalInfile", "false");
        opsi.setProperty("allowMultiQueries", "false");
        opsi.setProperty("allowUrlInLocalInfile", "false");
        opsi.setProperty("useServerPrepStmts", "true");
        return DriverManager.getConnection(url, opsi);
    }
}
