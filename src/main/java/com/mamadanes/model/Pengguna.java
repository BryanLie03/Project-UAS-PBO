package com.mamadanes.model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Pengguna {
    private String username;
    private String password;
    private volatile boolean loginAktif;

    public Pengguna(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank() || password.length()>256) {
            throw new IllegalArgumentException("Username dan kata sandi wajib diisi");
        }
        this.username = username.trim();
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        this.password = Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(hash(password, salt));
    }

    public static void validasiSandiBaru(String sandi) {
        if (sandi == null || sandi.length() < 8 || sandi.length() > 256
                || sandi.codePoints().noneMatch(Character::isLetter)
                || sandi.codePoints().noneMatch(Character::isDigit))
            throw new IllegalArgumentException("Kata sandi minimal 8 karakter, mengandung huruf dan angka, maksimal 256 karakter.");
    }

    private Pengguna() { }

    public static Pengguna dariBasisData(String nama, String tersimpan) {
        Pengguna p = new Pengguna();
        p.username = nama;
        p.password = tersimpan;
        return p;
    }

    public String hashTersimpan() { return password; }

    public boolean login(String username, String sandi) {
        loginAktif = periksaKataSandi(sandi) && this.username.equals(username);
        return loginAktif;
    }

    public void logout() { loginAktif = false; }

    public boolean periksaKataSandi(String sandi) {
        if (sandi == null || sandi.length() > 256 || password == null || !password.matches("[A-Za-z0-9+/]{22}==:[A-Za-z0-9+/]{43}=")) return false;
        String[] bagian = password.split(":", 2);
        byte[] salt = Base64.getDecoder().decode(bagian[0]);
        byte[] hashLama = Base64.getDecoder().decode(bagian[1]);
        return MessageDigest.isEqual(hashLama, hash(sandi, salt));
    }

    public String getUsername() { return username; }
    public boolean isLoginAktif() { return loginAktif; }

    private static byte[] hash(String sandi, byte[] salt) {
        char[] chars = sandi.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, 600000, 256);
        java.util.Arrays.fill(chars, (char) 0);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Gagal memproses kata sandi", e);
        } finally {
            spec.clearPassword();
        }
    }
}
