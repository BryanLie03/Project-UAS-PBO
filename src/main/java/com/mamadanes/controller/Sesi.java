package com.mamadanes.controller;

import com.mamadanes.model.Data.*;
import com.mamadanes.model.Pengguna;
import com.mamadanes.database.TokoDAO;
import java.util.concurrent.Callable;

public interface Sesi {
    Pengguna akun();
    Isi data();
    TokoDAO db();
    void tampil(Layar l);
    void pesan(String judul,String isi);
    void konfirmasi(String layar,String subjek,String deskripsi,Runnable aksi);
    void simpan(Callable<Void> tugas,Runnable selesai);
    void keluar();
    void muat(Runnable sesudah,boolean tersimpan);
}
