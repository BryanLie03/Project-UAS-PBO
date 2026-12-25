package com.mamadanes.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Format {
    private Format() {}
    public static final Locale ID = Locale.forLanguageTag("id-ID");
    public static String angka(double nilai) { return angka(BigDecimal.valueOf(nilai)); }
    public static String rp(double nilai) { return "Rp" + angka(nilai); }
    public static String angka(BigDecimal nilai) {
        return new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(ID)).format(nilai);
    }

    public static String rp(BigDecimal nilai) { return "Rp" + angka(nilai); }
    public static BigDecimal harga(String teks) {
        String s = teks.strip();
        if (s.length()>25 || !s.matches("(?:[0-9]+|[0-9]{1,3}(?:[.][0-9]{3})+)(?:,[0-9]{1,2})?"))
            throw new IllegalArgumentException("Contoh harga yang benar 15000 atau 15.000,50.");
        BigDecimal nominal = new BigDecimal(s.replace(".", "").replace(',', '.')).setScale(2);
        if (nominal.signum() <= 0 || nominal.precision()>18)
            throw new IllegalArgumentException("Harga harus positif, maksimal 16 digit dan 2 desimal.");
        return nominal;
    }

    public static int bulat(String s) {
        if (!s.strip().matches("[0-9]{1,10}"))
            throw new IllegalArgumentException("Isikan bilangan bulat tanpa titik atau koma.");
        try { return Integer.parseInt(s.strip()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Angka terlalu besar."); }
    }
}
