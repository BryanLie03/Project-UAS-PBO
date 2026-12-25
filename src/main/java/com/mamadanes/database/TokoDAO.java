package com.mamadanes.database;

import com.mamadanes.model.*;
import java.sql.*;

public final class TokoDAO {
    @FunctionalInterface interface Sumber { Connection buka() throws SQLException; }
    @FunctionalInterface private interface Kerja<T> { T jalankan(Connection c) throws SQLException; }
    private final Sumber sumber;
    public TokoDAO() { this(KoneksiDatabase::buka); }
    TokoDAO(Sumber sumber) { this.sumber = sumber; }

    private <T> T transaksi(Kerja<T> aksi) throws SQLException {
        try (Connection c = sumber.buka()) {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            try {
                T nilai = aksi.jalankan(c);
                c.commit();
                return nilai;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException gagal) { e.addSuppressed(gagal); }
                throw e;
            }
        }
    }

    private static void tulis(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0;i<args.length;i++) s.setObject(i + 1, args[i]);
            s.executeUpdate();
        }
    }

    private static boolean kosong(Connection c, boolean kunci) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT username FROM pengguna LIMIT 1"+(kunci ? " FOR UPDATE" : ""));
             ResultSet r = s.executeQuery()) { return !r.next(); }
    }

    public boolean belumAdaPemilik() throws SQLException {
        return transaksi(c -> {
            try (PreparedStatement s = c.prepareStatement("""
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema=DATABASE() AND engine='InnoDB'
                AND table_name IN ('pengguna','produk','penjualan','pembelian','detail_penjualan','detail_pembelian')
                """); ResultSet r = s.executeQuery()) {
                if (!r.next() || r.getInt(1) != 6)
                    throw new IllegalStateException("Periksa enam tabel InnoDB di mama_danes dan hak akses akun MySQL.");
            }
            return kosong(c, false);
        });
    }

    public void buatPemilik(String nama, String sandi) throws SQLException {
        String user = Data.wajib(nama, 100);
        if (sandi == null || sandi.length()<15 || sandi.length()>256 || sandi.isBlank())
            throw new IllegalArgumentException("Gunakan kata sandi pemilik sepanjang 15 hingga 256 karakter.");
        Pengguna pertama = new Pengguna(user, sandi);
        transaksi(c -> {
            if (!kosong(c, true)) throw new IllegalStateException("Akun pemilik sudah ada.");
            tulis(c, "INSERT INTO pengguna(username,password_hash) VALUES(?,?)", user, pertama.hashTersimpan());
            return null;
        });
    }

    public Pengguna masuk(String nama, String sandi) throws SQLException {
        String user = Data.wajib(nama, 100);
        if (sandi == null || sandi.length()>256 || sandi.isBlank()) return null;
        String hash = transaksi(c -> {
            try (PreparedStatement s = c.prepareStatement("SELECT password_hash FROM pengguna WHERE username=?")) {
                s.setString(1, user);
                try (ResultSet r = s.executeQuery()) { return r.next() ? r.getString(1) : null; }
            }
        });
        if (hash == null) {
            new Pengguna(user, sandi);
            return null;
        }
        Pengguna akun = Pengguna.dariBasisData(user, hash);
        return akun.login(user, sandi) ? akun : null;
    }
}
