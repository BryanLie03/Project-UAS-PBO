package com.mamadanes.model;

public final class Data {
    private Data() {}

    public static String wajib(String s, int batas) {
        if (s == null || s.isBlank() || s.strip().length() > batas || s.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Kolom wajib diisi dan maksimal " + batas + " karakter.");
        return s.strip();
    }
}
