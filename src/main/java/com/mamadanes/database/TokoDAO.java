package com.mamadanes.database;

import com.mamadanes.model.*;
import com.mamadanes.model.Data.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.*;
import java.time.format.DateTimeFormatter;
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

    private static BigDecimal hargaSQL(double harga) { return BigDecimal.valueOf(harga).setScale(2); }

    private static void tulis(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0;i<args.length;i++) s.setObject(i+1,args[i]);
            s.executeUpdate();
        }
    }

    private static void sesi(Connection c, Pengguna akun, boolean kunci) throws SQLException {
        if (akun == null || !akun.isLoginAktif()) throw new IllegalStateException("Silakan masuk kembali.");
        try (PreparedStatement s = c.prepareStatement("SELECT password_hash FROM pengguna WHERE username=?"
                + (kunci ? " FOR UPDATE" : ""))) {
            s.setString(1,akun.getUsername());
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
                    throw new IllegalStateException("Periksa enam tabel InnoDB di mama_danes. Gunakan schema.sql hanya untuk database baru.");
            }
            try (PreparedStatement s = c.prepareStatement("""
                SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND
                ((table_name='produk' AND column_name IN ('harga_beli_awal','isi_paket','harga_paket'))
                OR (table_name='pembelian' AND column_name='urutan_catat')
                OR (table_name='detail_penjualan' AND column_name='isi_paket')
                OR (table_name='detail_pembelian' AND column_name='total_beli')
                OR (data_type='decimal' AND numeric_scale=3 AND
                    ((table_name='produk' AND column_name IN ('stok','batas_bawah_stok'))
                    OR (table_name IN ('detail_penjualan','detail_pembelian') AND column_name='jumlah'))))
                """); ResultSet r = s.executeQuery()) {
                if (!r.next() || r.getInt(1) != 10)
                    throw new IllegalStateException("Database menggunakan struktur lama. Backup data lalu jalankan database/migrasi_v2.sql satu kali.");
            }
            return kosong(c,false);
        });
    }

    public void buatPemilik(String nama, String sandi) throws SQLException {
        String user = Data.wajib(nama,100);
        Pengguna.validasiSandiBaru(sandi);
        Pengguna pertama = new Pengguna(user,sandi);
        transaksi(c -> {
            if (!kosong(c,true)) throw new IllegalStateException("Akun pemilik sudah ada.");
            tulis(c,"INSERT INTO pengguna(username,password_hash) VALUES(?,?)",user,pertama.hashTersimpan());
            return null;
        });
    }

    public Pengguna masuk(String nama, String sandi) throws SQLException {
        String user = Data.wajib(nama,100);
        if (sandi == null || sandi.length()>256 || sandi.isBlank()) return null;
        String hash = transaksi(c -> {
            try (PreparedStatement s = c.prepareStatement("SELECT password_hash FROM pengguna WHERE username=?")) {
                s.setString(1,user);
                try (ResultSet r=s.executeQuery()) { return r.next()?r.getString(1):null; }
            }
        });
        if (hash == null) { new Pengguna(user,sandi); return null; }
        Pengguna akun = Pengguna.dariBasisData(user,hash);
        return akun.login(user,sandi)?akun:null;
    }

    private static final String PRODUK = """
        SELECT kode,nama,satuan,harga_beli,harga_jual,stok,batas_bawah_stok,aktif,punya_riwayat,isi_paket,harga_paket
        FROM produk WHERE dihapus=0
        """;

    private static Barang barang(ResultSet r) throws SQLException {
        return new Barang(r.getString(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getBigDecimal(5),
                r.getBigDecimal(6),r.getBigDecimal(7),r.getBoolean(8),r.getBoolean(9),r.getInt(10),r.getBigDecimal(11));
    }

    private static Barang kunci(Connection c, String kode) throws SQLException {
        try (PreparedStatement s=c.prepareStatement(PRODUK+" AND kode=? FOR UPDATE")) {
            s.setString(1,kode);
            try (ResultSet r=s.executeQuery()) {
                if (!r.next()) throw new IllegalStateException("Produk tidak tersedia. Buka ulang daftar produk.");
                Barang b=barang(r);
                if (!b.kode().equals(kode)) throw new IllegalStateException("Kode produk tidak cocok.");
                return b;
            }
        }
    }

    private static String kodeOtomatis(Connection c, String tabel, String awalan, int digit) throws SQLException {
        if (!Set.of("produk","penjualan","pembelian").contains(tabel)) throw new IllegalArgumentException("Jenis kode tidak dikenal.");
        BigInteger maks=BigInteger.ZERO;
        try (PreparedStatement s=c.prepareStatement("SELECT kode FROM "+tabel+" WHERE kode LIKE ? FOR UPDATE")) {
            s.setString(1,awalan+"%");
            try (ResultSet r=s.executeQuery()) {
                while(r.next()) {
                    String kode=r.getString(1);
                    if (!kode.regionMatches(true,0,awalan,0,awalan.length())) continue;
                    String angka=kode.substring(awalan.length());
                    if (angka.matches("[0-9]+")) maks=maks.max(new BigInteger(angka));
                }
            }
        }
        String nomor=maks.add(BigInteger.ONE).toString();
        return Data.wajib(awalan+"0".repeat(Math.max(0,digit-nomor.length()))+nomor,50);
    }

    private static Barang tambahProduk(Connection c, Barang nilai) throws SQLException {
        if (!nilai.aktif() || nilai.riwayat()) throw new IllegalArgumentException("Status produk baru tidak sah.");
        Barang b=nilai.denganKodeDanBeli(kodeOtomatis(c,"produk","PRD-",4),nilai.beli());
        new LayananPersediaan().tambahProduk(b.produk());
        tulis(c,"""
            INSERT INTO produk(kode,nama,satuan,harga_beli,harga_beli_awal,harga_jual,stok,batas_bawah_stok,isi_paket,harga_paket)
            VALUES(?,?,?,?,?,?,?,?,?,?)
            """,b.kode(),b.nama(),b.satuan(),hargaSQL(b.beli()),hargaSQL(b.beli()),hargaSQL(b.jual()),
                b.stok(),b.batas(),b.isiPaket(),hargaSQL(b.hargaPaket()));
        return b;
    }

    public enum Aksi { TAMBAH, EDIT, NONAKTIF, HAPUS }

    public Barang produk(Pengguna akun, Aksi aksi, Barang lama, Barang nilai) throws SQLException {
        return transaksi(c -> {
            sesi(c,akun,true);
            if (aksi==Aksi.TAMBAH) return tambahProduk(c,nilai);
            if (!kunci(c,lama.kode()).equals(lama)) throw berubah();
            Produk p=lama.produk();
            switch(aksi) {
                case EDIT -> {
                    if (!nilai.kode().equals(lama.kode()) || !lama.stok().equals(nilai.stok()) || nilai.aktif()!=lama.aktif())
                        throw new IllegalStateException("Kode, status dan stok tidak dapat diubah di sini.");
                    if (lama.riwayat() && Double.compare(lama.beli(),nilai.beli())!=0)
                        throw new IllegalArgumentException("Harga beli terbaru mengikuti transaksi pembelian.");
                    p.ubahData(nilai.nama(),nilai.satuan());
                    p.ubahHarga(nilai.beli(),nilai.jual());
                    p.aturPaket(nilai.isiPaket(),nilai.hargaPaket());
                    p.ubahBatasBawahStok(nilai.batas());
                    tulis(c,"UPDATE produk SET nama=?,satuan=?,harga_jual=?,batas_bawah_stok=?,isi_paket=?,harga_paket=? WHERE kode=?",
                            nilai.nama(),nilai.satuan(),hargaSQL(nilai.jual()),nilai.batas(),nilai.isiPaket(),hargaSQL(nilai.hargaPaket()),lama.kode());
                    if (!lama.riwayat()) tulis(c,"UPDATE produk SET harga_beli=?,harga_beli_awal=? WHERE kode=?",
                            hargaSQL(nilai.beli()),hargaSQL(nilai.beli()),lama.kode());
                    return nilai;
                }
                case NONAKTIF -> {
                    if (!lama.aktif()) throw berubah();
                    p.nonaktifkan();
                    tulis(c,"UPDATE produk SET aktif=0 WHERE kode=?",lama.kode());
                }
                case HAPUS -> {
                    p.hapus();
                    try (PreparedStatement s=c.prepareStatement("""
                        SELECT kode_produk FROM detail_penjualan WHERE kode_produk=?
                        UNION ALL SELECT kode_produk FROM detail_pembelian WHERE kode_produk=? LIMIT 1
                        """)) {
                        s.setString(1,lama.kode());s.setString(2,lama.kode());
                        try (ResultSet r=s.executeQuery()) {
                            if (r.next()) throw new IllegalStateException("Produk ini sudah memiliki riwayat.");
                        }
                    }
                    tulis(c,"UPDATE produk SET aktif=0,dihapus=1 WHERE kode=?",lama.kode());
                }
                default -> throw new IllegalArgumentException("Perintah tidak tersedia.");
            }
            return lama;
        });
    }

    public void sesuaikanHarga(Pengguna akun,List<PerubahanHarga> perubahan) throws SQLException {
        transaksi(c -> {
            sesi(c,akun,true);
            Set<String> unik=new HashSet<>();
            for (PerubahanHarga h:perubahan.stream().sorted(Comparator.comparing(x->x.lama().kode())).toList()) {
                Barang lama=h.lama();
                if (!unik.add(lama.kode()) || !kunci(c,lama.kode()).equals(lama)) throw berubah();
                Barang baru=lama.denganHargaJual(h.jual(),h.paket());
                tulis(c,"UPDATE produk SET harga_jual=?,harga_paket=? WHERE kode=?",
                        hargaSQL(baru.jual()),hargaSQL(baru.hargaPaket()),baru.kode());
            }
            return null;
        });
    }

    private static IllegalStateException berubah() {
        return new IllegalStateException("Data berubah. Kembali ke daftar lalu buka ulang sebelum menyimpan.");
    }

    public Isi muat(Pengguna akun) throws SQLException {
        return transaksi(c -> {
            sesi(c,akun,false);
            Map<String,Barang> semua=new LinkedHashMap<>();
            try (PreparedStatement s=c.prepareStatement(PRODUK+" ORDER BY kode");ResultSet r=s.executeQuery()) {
                while(r.next()){Barang b=barang(r);semua.put(b.kode(),b);}
            }
            List<Nota> nota=baca(c,true,null);
            nota.addAll(baca(c,false,null));
            for (Nota n:nota) for(Baris b:n.rincian()) if(!semua.containsKey(b.kode()))
                throw new IllegalStateException("Ada rincian tanpa produk. Periksa integritas database.");
            return new Isi(semua,nota);
        });
    }

    private static List<Nota> baca(Connection c,boolean jual,String kode) throws SQLException {
        String t=jual?"penjualan":"pembelian";
        String sql="SELECT n.kode,n.tanggal,n.dibuat_oleh,n.dibatalkan,"+(jual?"''":"n.keterangan")
                +",d.kode_produk,d.jumlah,d.harga_satuan,"+(jual?"d.isi_paket,NULL":"1,d.total_beli")
                +" FROM "+t+" n LEFT JOIN detail_"+t+" d ON d.kode_"+t+"=n.kode WHERE n.disimpan=1"
                +(kode==null?"":" AND n.kode=?")+" ORDER BY n.tanggal DESC,"
                +(jual?"n.kode DESC":"n.urutan_catat DESC")+",d.kode_produk"+(jual?",d.isi_paket":"")
                +(kode==null?"":" FOR UPDATE");
        List<Nota> hasil=new ArrayList<>();
        try (PreparedStatement s=c.prepareStatement(sql)) {
            if(kode!=null)s.setString(1,kode);
            try(ResultSet r=s.executeQuery()){
                boolean ada=r.next();
                while(ada){
                    String k=r.getString(1);
                    var tanggal=r.getDate(2).toLocalDate();
                    String pemilik=r.getString(3),info=r.getString(5);
                    boolean batal=r.getBoolean(4);
                    List<Baris> detail=new ArrayList<>();
                    do{
                        if(r.getString(6)==null)throw new IllegalStateException("Transaksi tanpa rincian. Periksa database.");
                        detail.add(new Baris(r.getString(6),r.getBigDecimal(7),Data.dariDesimal(r.getBigDecimal(8)),r.getInt(9),r.getBigDecimal(10)));
                        ada=r.next();
                    }while(ada&&k.equals(r.getString(1)));
                    hasil.add(new Nota(jual,k,tanggal,pemilik,info,batal,detail));
                }
            }
        }
        return hasil;
    }

    private static double hargaTerbaru(Connection c,String kode) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("""
            SELECT d.harga_satuan FROM detail_pembelian d JOIN pembelian n ON d.kode_pembelian=n.kode
            WHERE d.kode_produk=? AND n.disimpan=1 AND n.dibatalkan=0
            ORDER BY n.tanggal DESC,n.urutan_catat DESC LIMIT 1 FOR UPDATE
            """)){
            s.setString(1,kode);
            try(ResultSet r=s.executeQuery()){if(r.next())return Data.dariDesimal(r.getBigDecimal(1));}
        }
        try(PreparedStatement s=c.prepareStatement("SELECT harga_beli_awal FROM produk WHERE kode=? FOR UPDATE")){
            s.setString(1,kode);
            try(ResultSet r=s.executeQuery()){
                if(!r.next())throw berubah();
                return Data.dariDesimal(r.getBigDecimal(1));
            }
        }
    }

    public HasilSimpan simpan(Pengguna akun,Nota lama,Nota baru) throws SQLException {
        return simpan(akun,lama,baru,Map.of());
    }

    public HasilSimpan simpan(Pengguna akun,Nota lama,Nota usulan,Map<String,Barang> draf) throws SQLException {
        return transaksi(c -> {
            sesi(c,akun,true);
            if (lama!=null && !draf.isEmpty() || usulan.jual() && !draf.isEmpty())
                throw new IllegalArgumentException("Produk baru hanya dapat dibuat pada pembelian baru.");
            if (lama==null && (!usulan.tanggal().equals(Data.hariIni()) || usulan.batal()))
                throw new IllegalArgumentException("Tanggal transaksi baru harus hari ini. Buka ulang formulir.");
            String t=usulan.jual()?"penjualan":"pembelian";
            String kode=lama==null?kodeOtomatis(c,t,(usulan.jual()?"PJ-":"PB-")
                    +usulan.tanggal().format(DateTimeFormatter.BASIC_ISO_DATE)+"-",3):usulan.kode();
            if(lama!=null){
                List<Nota> kini=baca(c,usulan.jual(),kode);
                if(kini.size()!=1 || !lama.equals(kini.getFirst()))throw berubah();
            }
            Set<String> kodeBaru=new HashSet<>();
            List<Baris> rincian=new ArrayList<>();
            for(Baris b:usulan.rincian()){
                Barang calon=draf.get(b.kode());
                if(calon!=null){
                    if(!calon.kode().equals(b.kode()) || calon.stok().signum()!=0 || b.totalBeli()==null)
                        throw new IllegalArgumentException("Draf produk tidak sah.");
                    Barang p=tambahProduk(c,calon.denganKodeDanBeli(calon.kode(),b.harga()));
                    kodeBaru.add(p.kode());
                    rincian.add(b.denganKode(p.kode()));
                }else rincian.add(b);
            }
            Nota baru=new Nota(usulan.jual(),kode,usulan.tanggal(),usulan.pemilik(),usulan.info(),usulan.batal(),rincian);
            Set<String> daftar=new TreeSet<>();
            if(lama!=null)lama.rincian().forEach(b->daftar.add(b.kode()));
            baru.rincian().forEach(b->daftar.add(b.kode()));
            Map<String,Barang> terkunci=new TreeMap<>();
            for(String k:daftar)terkunci.put(k,kunci(c,k));
            Map<String,Produk> hasil=Data.hitung(akun,terkunci,lama,baru);
            if(lama==null){
                if(baru.jual())tulis(c,"INSERT INTO penjualan(kode,tanggal,dibuat_oleh) VALUES(?,?,?)",
                        baru.kode(),java.sql.Date.valueOf(baru.tanggal()),baru.pemilik());
                else tulis(c,"INSERT INTO pembelian(kode,tanggal,dibuat_oleh,keterangan) VALUES(?,?,?,?)",
                        baru.kode(),java.sql.Date.valueOf(baru.tanggal()),baru.pemilik(),baru.info());
            }else if(baru.batal())tulis(c,"UPDATE "+t+" SET dibatalkan=1 WHERE kode=?",baru.kode());
            else tulis(c,"DELETE FROM detail_"+t+" WHERE kode_"+t+"=?",baru.kode());
            if(!baru.batal()){
                try(PreparedStatement s=c.prepareStatement("INSERT INTO detail_"+t+
                        "(kode_"+t+",kode_produk,jumlah,harga_satuan,"+(baru.jual()?"isi_paket":"total_beli")+") VALUES(?,?,?,?,?)")){
                    for(Baris b:baru.rincian()){
                        s.setString(1,baru.kode());s.setString(2,b.kode());s.setBigDecimal(3,b.jumlah());
                        s.setBigDecimal(4,hargaSQL(b.harga()));
                        if(baru.jual())s.setInt(5,b.isiPaket());else s.setBigDecimal(5,b.totalBeli());
                        s.addBatch();
                    }
                    s.executeBatch();
                }
            }
            List<Kenaikan> kenaikan=new ArrayList<>();
            for(Produk p:hasil.values()){
                tulis(c,"UPDATE produk SET stok=?,punya_riwayat=1 WHERE kode=?",p.getStok(),p.getKode());
                if(!baru.jual()){
                    double terbaru=hargaTerbaru(c,p.getKode());
                    double sebelum=terkunci.get(p.getKode()).beli();
                    tulis(c,"UPDATE produk SET harga_beli=? WHERE kode=?",hargaSQL(terbaru),p.getKode());
                    if(!kodeBaru.contains(p.getKode())&&Double.compare(terbaru,sebelum)>0)
                        kenaikan.add(new Kenaikan(p.getKode(),sebelum,terbaru));
                }
            }
            return new HasilSimpan(baru,kenaikan);
        });
    }
}
