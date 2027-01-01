package com.mamadanes.controller;

import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

final class Isian {
    private Isian() {}

    static void rupiah(TextField field) { pasang(field,2,30); }
    static void jumlah(TextField field) { pasang(field,3,15); }

    private static void pasang(TextField field,int desimal,int digit) {
        field.setTextFormatter(new TextFormatter<>(perubahan -> {
            if (!perubahan.isContentChange()) return perubahan;
            String sebelum=perubahan.getControlText();
            String baru=perubahan.getControlNewText();
            int posisi=perubahan.getCaretPosition();
            if(perubahan.getText().isEmpty() && perubahan.getRangeEnd()-perubahan.getRangeStart()==1
                    && sebelum.charAt(perubahan.getRangeStart())=='.'){
                int hapus=perubahan.getControlCaretPosition()>perubahan.getRangeStart()
                        ? perubahan.getRangeStart()-1:perubahan.getRangeEnd();
                if(hapus>=0 && hapus<sebelum.length() && Character.isDigit(sebelum.charAt(hapus))){
                    baru=sebelum.substring(0,hapus)+sebelum.substring(hapus+1);
                    posisi=hapus;
                }
            }
            if(!baru.matches("[0-9.,]*"))return null;
            int bermakna=baru.substring(0,Math.max(0,Math.min(posisi,baru.length()))).replace(".","").length();
            String bersih=baru.replace(".","");
            if(!bersih.matches("[0-9]{0,"+digit+"}(?:,[0-9]{0,"+desimal+"})?"))return null;
            int koma=bersih.indexOf(',');
            String bulat=koma<0?bersih:bersih.substring(0,koma);
            String ekor=koma<0?"":bersih.substring(koma);
            StringBuilder hasil=new StringBuilder();
            for(int i=0;i<bulat.length();i++){
                if(i>0&&(bulat.length()-i)%3==0)hasil.append('.');
                hasil.append(bulat.charAt(i));
            }
            hasil.append(ekor);
            int caret=0,terhitung=0;
            while(caret<hasil.length()&&terhitung<bermakna){
                if(hasil.charAt(caret)!='.')terhitung++;
                caret++;
            }
            perubahan.setRange(0,sebelum.length());
            perubahan.setText(hasil.toString());
            perubahan.selectRange(caret,caret);
            return perubahan;
        }));
    }
}
