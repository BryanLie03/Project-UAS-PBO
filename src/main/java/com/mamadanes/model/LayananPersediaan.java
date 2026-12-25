package com.mamadanes.model;

import java.time.LocalDate;

public class LayananPersediaan {
    static void validasiPeriode(LocalDate awal, LocalDate akhir) {
        if (awal == null || akhir == null || awal.isAfter(akhir)) {
            throw new IllegalArgumentException("Periode tidak valid");
        }
    }

    static void pastikanLogin(Pengguna pengguna) {
        if (pengguna == null || !pengguna.isLoginAktif()) throw new IllegalStateException("Silakan login terlebih dahulu");
    }
}
