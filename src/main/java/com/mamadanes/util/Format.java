package com.mamadanes.util;

import com.mamadanes.model.Data;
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
    public static String jumlah(BigDecimal nilai) {
        return new DecimalFormat("#,##0.###",DecimalFormatSymbols.getInstance(ID)).format(nilai);
    }
    public static String rp(BigDecimal nilai) { return "Rp" + angka(nilai); }

    private static BigDecimal desimal(String teks, int pecahan) {
        String s=teks.strip();
        if(s.length()>55 || !s.matches("(?:[0-9]+|[0-9]{1,3}(?:[.][0-9]{3})+)(?:,[0-9]{1,"+pecahan+"})?"))
            throw new IllegalArgumentException("Gunakan angka, titik untuk ribuan dan koma untuk desimal.");
        return new BigDecimal(s.replace(".","").replace(',','.'));
    }
    public static BigDecimal harga(String teks) {
        BigDecimal nominal=desimal(teks,2).setScale(2);
        if(nominal.signum()<=0 || nominal.precision()>18)
            throw new IllegalArgumentException("Harga harus positif, maksimal 16 digit dan 2 desimal.");
        return nominal;
    }
    public static BigDecimal totalBeli(String teks) { return Data.nominal(desimal(teks,2)); }
    public static BigDecimal kuantitas(String teks, String satuan, boolean nolBoleh) {
        return Data.kuantitas(desimal(teks,3),satuan,nolBoleh);
    }
    public static int bulat(String s) {
        if (!s.strip().matches("[0-9]{1,10}")) throw new IllegalArgumentException("Isikan bilangan bulat tanpa titik atau koma.");
        try { return Integer.parseInt(s.strip()); }
        catch(NumberFormatException e){throw new IllegalArgumentException("Angka terlalu besar.");}
    }
}
