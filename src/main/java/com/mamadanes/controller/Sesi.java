package com.mamadanes.controller;

import com.mamadanes.model.Data.*;
import com.mamadanes.model.Pengguna;
import com.mamadanes.database.TokoDAO;

public interface Sesi {
    Pengguna akun();
    Isi data();
    TokoDAO db();
    void tampil(Layar l);
    void pesan(String judul,String isi);
    void konfirmasi(String layar,String subjek,String deskripsi,Runnable aksi);
    void keluar();
    void muat(Runnable sesudah,boolean tersimpan);
}
