package com.mamadanes.database;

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
}
