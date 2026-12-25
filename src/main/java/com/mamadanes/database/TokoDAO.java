package com.mamadanes.database;

import com.mamadanes.model.*;
import com.mamadanes.model.Data.*;
import java.sql.*;
import java.util.*;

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

    private static void sesi(Connection c, Pengguna akun, boolean kunci) throws SQLException {
        if (akun == null || !akun.isLoginAktif()) throw new IllegalStateException("Silakan masuk kembali.");
        try (PreparedStatement s = c.prepareStatement("SELECT password_hash,username FROM pengguna WHERE username=?"
                + (kunci ? " FOR UPDATE" : ""))) {
            s.setString(1, akun.getUsername());
            try (ResultSet r = s.executeQuery()) {
                if (!r.next() || !akun.hashTersimpan().equals(r.getString(1))) {
                    akun.logout();
                    throw new IllegalStateException("Akun berubah. Silakan masuk kembali.");
                }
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

    private static final String PRODUK = """
        SELECT kode,nama,satuan,harga_beli,harga_jual,stok,batas_bawah_stok,aktif,punya_riwayat
        FROM produk WHERE dihapus=0
        """;
    private static Barang barang(ResultSet r) throws SQLException {
        return new Barang(r.getString(1), r.getString(2), r.getString(3), r.getBigDecimal(4),
                r.getBigDecimal(5), r.getInt(6), r.getInt(7), r.getBoolean(8), r.getBoolean(9));
    }

    public Isi muat(Pengguna akun) throws SQLException {
        return transaksi(c -> {
            sesi(c, akun, false);
            Map<String, Barang> semua = new LinkedHashMap<>();
            try (PreparedStatement s = c.prepareStatement(PRODUK + " ORDER BY kode"); ResultSet r = s.executeQuery()) {
                while (r.next()) { Barang b = barang(r); semua.put(b.kode(), b); }
            }
            List<Nota> nota = baca(c, true, null);
            nota.addAll(baca(c, false, null));
            for (Nota n : nota) for (Baris b : n.rincian()) if (!semua.containsKey(b.kode()))
                throw new IllegalStateException("Ada rincian tanpa produk. Periksa integritas database.");
            return new Isi(semua, nota);
        });
    }

    private static List<Nota> baca(Connection c, boolean jual, String kode) throws SQLException {
        String t = jual ? "penjualan" : "pembelian";
        String sql = "SELECT n.kode,n.tanggal,n.dibuat_oleh,n.dibatalkan,"+(jual ? "''" : "n.keterangan")+
                ",d.kode_produk,d.jumlah,d.harga_satuan FROM "+t + " n LEFT JOIN detail_"+t+
                " d ON d.kode_"+t + "=n.kode WHERE n.disimpan=1"+(kode == null ? "" : " AND n.kode=?")+
                " ORDER BY n.tanggal DESC,n.kode DESC,d.kode_produk"+(kode == null ? "" : " FOR UPDATE");
        List<Nota> hasil = new ArrayList<>();
        try (PreparedStatement s = c.prepareStatement(sql)) {
            if (kode != null) s.setString(1, kode);
            try (ResultSet r = s.executeQuery()) {
                boolean ada = r.next();
                while (ada) {
                    String k = r.getString(1);
                    var tanggal = r.getDate(2).toLocalDate();
                    String pemilik = r.getString(3), info = r.getString(5);
                    boolean batal = r.getBoolean(4);
                    List<Baris> detail = new ArrayList<>();
                    do {
                        if (r.getString(6) == null) throw new IllegalStateException("Transaksi tanpa rincian. Periksa database.");
                        detail.add(new Baris(r.getString(6), r.getInt(7), r.getBigDecimal(8)));
                        ada = r.next();
                    } while (ada && k.equals(r.getString(1)));
                    hasil.add(new Nota(jual, k, tanggal, pemilik, info, batal, detail));
                }
            }
        }
        return hasil;
    }
}
