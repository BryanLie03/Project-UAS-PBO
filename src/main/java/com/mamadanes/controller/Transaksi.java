package com.mamadanes.controller;

import com.mamadanes.App;
import com.mamadanes.model.Data;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicReference;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.layout.*;
import javafx.stage.Window;
import com.mamadanes.model.Data.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.control.*;
import static com.mamadanes.controller.Layar.PENDEK;
import static com.mamadanes.controller.Tabel.*;
import static com.mamadanes.util.Format.*;

final class Transaksi {
    private final Halaman menu;
    private final Sesi sesi;
    private final boolean jual;
    private final String nama;
    private final String judul;
    private LocalDate awal = Data.hariIni().withDayOfMonth(1);
    private LocalDate akhir = awal.plusMonths(1).minusDays(1);
    private int halaman;

    Transaksi(Halaman menu, boolean jual) {
        this.menu = menu;
        this.sesi = menu.sesi;
        this.jual = jual;
        nama = jual ? "penjualan" : "pembelian";
        judul = jual ? "Penjualan" : "Pembelian";
    }

    void semua() {
        List<Nota> data = sesi.data().nota().stream().filter(n -> n.jual() == jual).toList();
        if (!data.isEmpty()) {
            awal = data.getLast().tanggal();
            akhir = data.getFirst().tanggal();
        }
        halaman = 0;
        daftar();
    }

    void daftar() {
        Layar l = menu.buka("daftar-transaksi", nama, judul);
        String ringkasan = jual ? "pendapatan penjualan" : "pengeluaran pembelian";
        l.tulis("judul", "Kelola " + judul);
        l.tulis("deskripsi", "Lihat transaksi dan total " + ringkasan + " pada periode yang dipilih.");
        l.tulis("daftar", "Daftar " + nama);
        l.tulis("catat", "Catat " + judul);

        DatePicker dari = l.tanggal("tanggal_awal", awal);
        DatePicker sampai = l.tanggal("tanggal_akhir", akhir);
        l.klik("terapkan", () -> {
            if (dari.getValue() == null || sampai.getValue() == null || dari.getValue().isAfter(sampai.getValue())) {
                sesi.pesan("Periksa periode", "Tanggal awal harus sama dengan atau sebelum tanggal akhir.");
                return;
            }
            awal = dari.getValue();
            akhir = sampai.getValue();
            halaman = 0;
            sesi.muat(this::daftar, false);
        });

        List<Nota> data = sesi.data().periode(jual, awal, akhir);
        long batal = data.stream().filter(Nota::batal).count();
        l.tulis("cakupan", awal.format(PENDEK) + " – " + akhir.format(PENDEK));
        l.tulis("rekap", "Total " + ringkasan);
        l.tulis("sebelumnya", (data.size() - batal) + " transaksi " +
                (jual ? "berhasil" : "tercatat") + " · " + batal + " dibatalkan");
        l.tulis("nominal", rp(Isi.efektif(data)));

        Tabel tabel = new Tabel(l, 920, new int[]{13, 15, 15, 16, 14, 27},
                "Kode", "Tanggal", jual ? "Jenis produk" : "Keterangan", ">Total", "Status", "Tindakan");
        l.klik("catat", () -> { halaman = tabel.halaman(); form(null); });
        tabel.isi(data, halaman, n -> {
            String info = jual ? n.rincian().stream().map(Baris::kode).distinct().count() + " jenis" : n.info().isBlank() ? "—" : n.info();
            HBox opsi = tindakan(aksi("Detail", () -> { halaman = tabel.halaman(); detail(n); }));
            if (!n.batal()) {
                opsi.getChildren().addAll(
                        aksi("Edit", () -> { halaman = tabel.halaman(); form(n); }),
                        aksi("Batalkan", () -> { halaman = tabel.halaman(); batalkan(n); }));
            }
            return new Node[]{teks(n.kode(), "tebal"), teks(n.tanggal().format(PENDEK)),
                    teks(info), angka(rp(n.total())), status(n.status()), opsi};
        });
        sesi.tampil(l);
    }

    private Barang produk(Baris b) { return sesi.data().barang().get(b.kode()); }

    private void detail(Nota n) {
        Layar l = menu.buka("detail-transaksi", nama, judul + "   ›   Detail " + judul);
        l.tulis("judul", "Detail " + judul);
        l.tulis("kode", n.kode());
        l.tulis("tanggal", n.tanggal().format(Halaman.PANJANG));
        l.tulis("oleh", n.pemilik());
        l.tampilkan("grup_info", !jual);
        if (!jual) l.tulis("info", n.info().isBlank() ? "—" : n.info());
        l.tulis("total_teks", "Total " + nama);
        l.tulis("nominal", rp(n.total()));
        l.komponen("status", HBox.class).getChildren().add(status(n.status()));
        Tabel tabel = new Tabel(l, 710, new int[]{30, 20, 13, 13, 24},
                "Produk / kode", jual ? ">Harga pilihan" : ">Harga satuan", ">Jumlah", "Satuan", ">Subtotal");
        tabel.isi(n.rincian(), 0, b -> {
            Barang produk = produk(b);
            String unit=b.isiPaket()>1?"Paket isi "+b.isiPaket()+" ("+jumlah(b.jumlahSatuan())+" "+produk.satuan()+")":produk.satuan();
            String harga=(!jual&&Data.subtotal(b.harga(),b.jumlah()).compareTo(b.subtotal())!=0?"≈ ":"")+rp(b.harga());
            return new Node[]{identitas(produk.nama(), produk.kode()), angka(harga),
                    angka(jumlah(b.jumlah())), teks(unit), angka(rp(b.subtotal()))};
        });
        l.klik("tombol_kembali", this::daftar);
        l.klik("tombol_kembali_2", this::daftar);
        l.tampilkan("edit", !n.batal());
        l.tampilkan("batalkan", !n.batal());
        if (!n.batal()) {
            l.tulis("batalkan", "Batalkan " + judul);
            l.klik("edit", () -> form(n));
            l.klik("batalkan", () -> batalkan(n));
        }
        sesi.tampil(l);
    }

    private void batalkan(Nota n) {
        String barang = n.rincian().stream()
                .map(b -> jumlah(b.jumlahSatuan()) + " " + produk(b).satuan() + " " + produk(b).nama())
                .collect(Collectors.joining(", "));
        AtomicReference<HasilSimpan> hasilBatal=new AtomicReference<>();
        sesi.konfirmasi("batal-" + nama, judul + " " + n.kode() + " · " + rp(n.total()),
                (jual ? "Stok kembali: " : "Stok berkurang: ") + barang, () -> sesi.simpan(() -> {
                    hasilBatal.set(sesi.db().simpan(sesi.akun(), n, n.batalkan()));
                    return null;
                }, ()->{daftar();tinjauHarga(hasilBatal.get(),this::daftar);}));
    }

    void form(Nota lama) { new Form(lama).buka(); }

    private record ModeHarga(int isi,double harga,String satuan) {
        @Override public String toString(){return (isi==1?"Satuan":"Paket isi "+isi+" "+satuan)+" — "+rp(harga);}
    }

    private static final class Draf {
        final Barang barang;
        int isi;
        double harga;
        String qty;
        String total;
        Draf(Barang barang,int isi,double harga,String qty,String total){
            this.barang=barang;this.isi=isi;this.harga=harga;this.qty=qty;this.total=total;
        }
    }

    private final class Form {
        private final Nota lama;
        private final boolean edit;
        private final LocalDate hari;
        private final Layar l;
        private final Tabel katalog;
        private final Tabel keranjang;
        private final List<Draf> isi=new ArrayList<>();
        private final Map<String,Barang> drafBaru=new LinkedHashMap<>();
        private final Map<Draf,Label> subtotal=new IdentityHashMap<>();
        private final Map<Draf,Label> stok=new IdentityHashMap<>();
        private final Map<Draf,Label> hargaBeli=new IdentityHashMap<>();

        Form(Nota lama){
            this.lama=lama;
            edit=lama!=null;
            hari=edit?lama.tanggal():Data.hariIni();
            String aksi=(edit?"Edit ":"Catat ")+judul;
            l=menu.buka("form-transaksi",nama,judul+"   ›   "+aksi);
            l.tulis("judul",aksi);
            katalog=new Tabel(l,"tabel_produk","pager_produk",400,new int[]{37,20,29,14},
                    "Produk","Stok",jual?">Harga jual":">Harga beli","");
            keranjang=new Tabel(l,"tabel","pager",0,new int[0]);
            if(edit)for(Baris b:lama.rincian()){
                isi.add(new Draf(produk(b),b.isiPaket(),b.harga(),jumlah(b.jumlah()),jual?"":angka(b.totalBeli())));
            }
        }

        void buka(){
            l.tulis("kode_transaksi",edit?lama.kode():"Otomatis saat disimpan");
            l.tulis("tanggal_transaksi",hari.format(Halaman.PANJANG));
            l.tulis("dicatat_oleh",edit?lama.pemilik():sesi.akun().getUsername());
            l.tulis("rincian","Daftar "+judul);
            l.tulis("simpan",edit?"Simpan Perubahan":"Simpan "+judul);
            l.tulis("total_teks",edit?"Total baru":"Total "+nama);
            l.tampilkan("grup_info",!jual);
            l.tampilkan("produk_baru",!jual&&!edit);
            if(edit){
                l.tulis("deskripsi","Koreksi rincian transaksi tanpa mengubah kode dan tanggal asli.");
                l.tulis("info",lama.info());
                l.isian("info").setEditable(false);
            }else if(!jual){
                l.tulis("deskripsi","Pilih produk, masukkan jumlah dan total harga beli setiap produk.");
            }
            l.isian("cari_produk").textProperty().addListener((o,a,b)->daftarProduk(0));
            if(!jual&&!edit) l.klik("produk_baru",()->menu.coba(this::produkBaru));
            l.klik("tombol_kembali",Transaksi.this::daftar);
            l.klik("tombol_batal",Transaksi.this::daftar);
            l.klik("simpan",()->menu.coba(this::simpan));
            daftarProduk(0);
            rincian(0);
            sesi.tampil(l);
        }

        void daftarProduk(int halaman){
            String cari=l.baca("cari_produk").toLowerCase(Locale.ROOT);
            List<Barang> hasil=sesi.data().barang().values().stream().filter(Barang::aktif)
                    .filter(b->(b.nama()+" "+b.kode()).toLowerCase(Locale.ROOT).contains(cari))
                    .sorted(Comparator.comparing(Barang::nama,String.CASE_INSENSITIVE_ORDER).thenComparing(Barang::kode)).toList();
            l.tulis("cakupan_produk",hasil.size()+" produk ditemukan");
            katalog.isi(hasil,halaman,b->{
                Node harga=jual&&b.adaPaket()?identitas(rp(b.jual()),b.isiPaket()+" / "+rp(b.hargaPaket())):angka(rp(b.harga(jual)));
                Button tambah=aksi("+",()->menu.coba(()->tambahProduk(b)));
                tambah.setAccessibleText("Tambahkan "+b.nama());
                tambah.setTooltip(new Tooltip("Tambahkan "+b.nama()));
                tambah.setDisable(jual&&b.stok().signum()==0&&(lama==null||lama.jumlahProduk(b.kode()).signum()==0));
                return new Node[]{identitas(b.nama(),b.kode()),teks(jumlah(b.stok())+" "+b.satuan()),harga,tambah};
            });
        }

        List<ModeHarga> mode(Barang b){
            Map<Integer,Double> opsi=new TreeMap<>();
            opsi.put(1,b.jual());
            if(b.adaPaket())opsi.put(b.isiPaket(),b.hargaPaket());
            if(edit)for(Baris d:lama.rincian())if(d.kode().equals(b.kode()))opsi.put(d.isiPaket(),d.harga());
            return opsi.entrySet().stream().map(e->new ModeHarga(e.getKey(),e.getValue(),b.satuan())).toList();
        }

        Optional<Draf> cariDraf(Barang b,int paket){
            return isi.stream().filter(d->d.barang.kode().equals(b.kode())&&d.isi==paket).findFirst();
        }

        BigDecimal qty(Draf d){
            return kuantitas(d.qty,d.isi>1?"paket":d.barang.satuan(),false);
        }

        BigDecimal jumlahFisik(Draf d){return Data.kuantitas(qty(d).multiply(BigDecimal.valueOf(d.isi)),d.barang.satuan(),false);}

        BigDecimal stokAkhir(Barang b){
            BigDecimal lamaQty=edit?lama.jumlahProduk(b.kode()):Data.NOL;
            BigDecimal baruQty=isi.stream().filter(d->d.barang.kode().equals(b.kode())).map(this::jumlahFisik)
                    .reduce(Data.NOL,BigDecimal::add);
            return jual?b.stok().add(lamaQty).subtract(baruQty):b.stok().subtract(lamaQty).add(baruQty);
        }

        void tambahProduk(Barang b){
            if(!jual){
                Optional<Draf> ada=cariDraf(b,1);
                if(ada.isPresent()){
                    rincian(halamanUntuk(isi.indexOf(ada.get())));
                    return;
                }
                isi.add(new Draf(b,1,b.beli(),"1",""));
                rincian(halamanUntuk(isi.size()-1));
                return;
            }
            List<ModeHarga> opsi=mode(b);
            ModeHarga m=opsi.getFirst();
            if(opsi.size()>1){
                ChoiceDialog<ModeHarga> dialog=new ChoiceDialog<>(m,opsi);
                dialog.initOwner(l.root.getScene().getWindow());
                dialog.setTitle("Pilihan penjualan");
                dialog.setHeaderText(b.nama()+" — stok "+jumlah(b.stok())+" "+b.satuan());
                dialog.setContentText("Pilih satuan atau paket:");
                Optional<ModeHarga> pilihan=dialog.showAndWait();
                if(pilihan.isEmpty())return;
                m=pilihan.get();
            }
            BigDecimal sisa=stokAkhir(b);
            BigDecimal tambahan=BigDecimal.ONE;
            if(m.isi()==1&&Data.pecahan(b.satuan())&&sisa.compareTo(BigDecimal.ONE)<0)tambahan=sisa;
            if(tambahan.signum()<=0||sisa.compareTo(tambahan.multiply(BigDecimal.valueOf(m.isi())))<0)
                throw new IllegalArgumentException("Stok tidak mencukupi untuk pilihan "+b.nama()+".");
            Optional<Draf> ada=cariDraf(b,m.isi());
            if(ada.isPresent()){
                Draf d=ada.get();
                d.qty=jumlah(qty(d).add(tambahan));
                rincian(halamanUntuk(isi.indexOf(d)));
            }else{
                isi.add(new Draf(b,m.isi(),m.harga(),jumlah(tambahan),""));
                rincian(halamanUntuk(isi.size()-1));
            }
        }

        void produkBaru(){
            Dialog<Barang> dialog=new Dialog<>();
            dialog.initOwner(l.root.getScene().getWindow());
            dialog.setTitle("Tambah Produk Baru");
            dialog.setHeaderText("Daftarkan produk langsung dalam pembelian");
            ButtonType lanjut=new ButtonType("Tambahkan ke Pembelian",ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(lanjut,ButtonType.CANCEL);
            TextField nama=new TextField(),satuan=new TextField(),batas=new TextField("0"),jualField=new TextField();
            satuan.setPromptText("Contoh sachet, pcs, kg");
            jualField.setPromptText("Contoh 1.000");
            TextField isiPaket=new TextField(),hargaPaket=new TextField();
            CheckBox paket=new CheckBox("Aktifkan harga jual paket");
            VBox grup=new VBox(5,new Label("Isi paket"),isiPaket,new Label("Harga jual paket (Rp)"),hargaPaket);
            grup.visibleProperty().bind(paket.selectedProperty());
            grup.managedProperty().bind(paket.selectedProperty());
            Isian.rupiah(jualField);Isian.rupiah(hargaPaket);Isian.jumlah(batas);
            Label pesan=new Label();
            pesan.setWrapText(true);
            pesan.getStyleClass().add("stok-peringatan");
            VBox kotak=new VBox(7,new Label("Nama produk *"),nama,new Label("Satuan stok *"),satuan,
                    new Label("Batas bawah stok *"),batas,new Label("Harga jual satuan (Rp) *"),jualField,paket,grup,
                    new Label("Kode otomatis. Harga beli dan stok berasal dari transaksi."),pesan);
            kotak.setPrefWidth(380);
            kotak.getStyleClass().add("dialog-harga");
            gayaDialog(dialog.getDialogPane());
            dialog.getDialogPane().setContent(kotak);
            AtomicReference<Barang> calon=new AtomicReference<>();
            dialog.getDialogPane().lookupButton(lanjut).addEventFilter(ActionEvent.ACTION,e->{
                try{
                    String u=satuan.getText().strip();
                    calon.set(new Barang("DRAF-"+UUID.randomUUID(),nama.getText(),u,BigDecimal.ONE,harga(jualField.getText()),
                            Data.NOL,kuantitas(batas.getText(),u,true),true,false,paket.isSelected()?bulat(isiPaket.getText()):0,
                            paket.isSelected()?harga(hargaPaket.getText()):BigDecimal.ZERO));
                }catch(IllegalArgumentException|ArithmeticException salah){pesan.setText(salah.getMessage());e.consume();}
            });
            dialog.setResultConverter(t->t==lanjut?calon.get():null);
            dialog.showAndWait().ifPresent(b->{
                drafBaru.put(b.kode(),b);
                isi.add(new Draf(b,1,b.beli(),"1",""));
                rincian(halamanUntuk(isi.size()-1));
            });
        }

        Baris ambil(Draf d){
            return jual?Baris.jual(d.barang.kode(),qty(d),d.harga,d.isi)
                    :Baris.beli(d.barang.kode(),qty(d),totalBeli(d.total));
        }

        void total(){
            l.tulis("rekap",isi.size()+" baris produk · "+isi.stream().map(d->d.barang.kode()).distinct().count()+" jenis");
            boolean valid=!isi.isEmpty();
            String catatan=edit?"Total sebelumnya: "+rp(lama.total()):"Stok diperbarui setelah transaksi disimpan.";
            for(Draf d:isi){
                try{
                    Baris b=ambil(d);
                    if(subtotal.containsKey(d))subtotal.get(d).setText(rp(b.subtotal()));
                    if(hargaBeli.containsKey(d)){
                        boolean bulatTepat=Data.subtotal(b.harga(),b.jumlah()).compareTo(b.subtotal())==0;
                        hargaBeli.get(d).setText("Harga beli / "+d.barang.satuan()+": "+(bulatTepat?"":"≈ ")+rp(b.harga()));
                    }
                }catch(IllegalArgumentException|ArithmeticException e){
                    valid=false;
                    if(subtotal.containsKey(d))subtotal.get(d).setText("Periksa isian");
                    if(hargaBeli.containsKey(d))hargaBeli.get(d).setText("Harga beli satuan dihitung otomatis");
                }
                if(stok.containsKey(d)){
                    Label label=stok.get(d);
                    try{
                        BigDecimal akhir=stokAkhir(d.barang);
                        label.setText("Stok: "+jumlah(d.barang.stok())+" → "+jumlah(akhir)+" "+d.barang.satuan());
                        label.getStyleClass().setAll(akhir.signum()<0?"stok-peringatan":"stok-pratinjau");
                    }catch(IllegalArgumentException|ArithmeticException e){label.setText("Periksa jumlah untuk menghitung stok");label.getStyleClass().setAll("stok-peringatan");}
                }
            }
            try{
                Map<String,Barang> barang=new LinkedHashMap<>();
                if(edit)lama.rincian().forEach(b->barang.put(b.kode(),produk(b)));
                isi.forEach(d->barang.put(d.barang.kode(),d.barang));
                for(Barang b:barang.values()){
                    BigDecimal akhir=stokAkhir(b);
                    if(akhir.signum()<0){
                        valid=false;catatan="Stok "+b.nama()+" tidak mencukupi.";
                        break;
                    }
                    Data.kuantitas(akhir,b.satuan(),true);
                }
            }catch(IllegalArgumentException|ArithmeticException e){valid=false;catatan="Periksa jumlah transaksi.";}
            try{
                l.tulis("nominal",rp(Data.jumlahkan(isi.stream().map(this::ambil).toList())));
            }catch(IllegalArgumentException|ArithmeticException e){l.tulis("nominal","Periksa isian");}
            l.tulis("sebelumnya",catatan);
            l.tombol("simpan").setDisable(!valid);
        }

        void rincian(int tujuan){
            subtotal.clear();stok.clear();hargaBeli.clear();
            keranjang.isiKartu(List.copyOf(isi),tujuan,d->new Node[]{kartu(d)});
            total();
        }

        private VBox bidang(String label,Node isi){
            VBox b=new VBox(4,teks(label,"kecil"),isi);
            b.setMinWidth(0);
            return b;
        }

        Node kartu(Draf d){
            Barang b=d.barang;
            Label nama=teks(b.nama(),"tebal");nama.setWrapText(true);
            VBox identitas=new VBox(2,nama,teks(drafBaru.containsKey(b.kode())?"Produk baru · kode otomatis":b.kode(),"kecil"));
            identitas.setMinWidth(0);
            HBox.setHgrow(identitas,Priority.ALWAYS);
            Button hapus=aksi("Hapus",()->{
                isi.remove(d);subtotal.remove(d);stok.remove(d);hargaBeli.remove(d);
                drafBaru.remove(b.kode());
                rincian(keranjang.halaman());
            });
            HBox kepala=new HBox(8,identitas,hapus);kepala.setAlignment(Pos.CENTER_LEFT);
            TextField q=new TextField(d.qty);q.setMinWidth(0);q.setAccessibleText("Jumlah "+b.nama());
            Isian.jumlah(q);
            q.textProperty().addListener((o,a,n)->{d.qty=n;total();});
            Node kiri;
            if(jual){
                List<ModeHarga> pilihan=mode(b).stream().filter(m->m.isi()==d.isi
                        || b.aktif()&&cariDraf(b,m.isi()).isEmpty()).toList();
                if(pilihan.size()>1){
                    ComboBox<ModeHarga> pilih=new ComboBox<>();
                    pilih.getItems().setAll(pilihan);
                    pilih.setMinWidth(0);pilih.setMaxWidth(Double.MAX_VALUE);
                    pilih.setValue(new ModeHarga(d.isi,d.harga,b.satuan()));
                    pilih.setOnAction(e->{
                        ModeHarga m=pilih.getValue();if(m==null||m.isi()==d.isi)return;
                        d.isi=m.isi();d.harga=m.harga();d.qty="1";rincian(keranjang.halaman());
                    });
                    kiri=bidang("Pilihan penjualan",pilih);
                }else{
                    Label h=teks((d.isi>1?"Paket isi "+d.isi:"Satuan")+" · "+rp(d.harga),"tebal");
                    h.setWrapText(true);
                    kiri=bidang("Harga pilihan",h);
                }
            }else{
                TextField t=new TextField(d.total);t.setPromptText("Contoh 100.000");t.setMinWidth(0);
                t.setAccessibleText("Total harga beli "+b.nama());
                Isian.rupiah(t);
                t.textProperty().addListener((o,a,n)->{d.total=n;total();});
                kiri=bidang("Total harga beli (Rp)",t);
            }
            GridPane input=new GridPane();input.setHgap(8);
            for(double persen:new double[]{60,40}){
                ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(persen);input.getColumnConstraints().add(c);
            }
            input.add(kiri,0,0);
            input.add(bidang("Jumlah ("+(d.isi>1?"paket":b.satuan())+")",q),1,0);
            Label s=teks("","stok-pratinjau");s.setWrapText(true);stok.put(d,s);HBox.setHgrow(s,Priority.ALWAYS);
            Label sub=teks("","tebal");sub.setWrapText(true);subtotal.put(d,sub);
            HBox bawah=new HBox(8,s,sub);bawah.setAlignment(Pos.CENTER_LEFT);
            VBox kartu=new VBox(7,kepala,input);
            if(!jual){Label h=teks("","kecil");h.setWrapText(true);hargaBeli.put(d,h);kartu.getChildren().add(h);}
            kartu.getChildren().add(bawah);
            kartu.getStyleClass().add("item-transaksi");
            total();
            return kartu;
        }

        void simpan(){
            if(!edit&&!hari.equals(Data.hariIni()))throw new IllegalArgumentException("Tanggal sudah berganti. Buka kembali formulir.");
            List<Baris> baris=isi.stream().map(this::ambil).toList();
            Nota n=new Nota(jual,edit?lama.kode():Data.OTOMATIS,hari,edit?lama.pemilik():sesi.akun().getUsername(),
                    jual?"":edit?lama.info():l.baca("info"),false,baris);
            Map<String,Barang> draf=Map.copyOf(drafBaru);
            AtomicReference<HasilSimpan> hasil=new AtomicReference<>();
            sesi.simpan(()->{
                hasil.set(sesi.db().simpan(sesi.akun(),lama,n,draf));
                return null;
            },()->{
                Nota tersimpan=hasil.get().nota();
                if(hari.isBefore(awal)||hari.isAfter(akhir)){awal=hari.withDayOfMonth(1);akhir=awal.plusMonths(1).minusDays(1);}
                halaman=halamanUntuk(sesi.data().periode(jual,awal,akhir).indexOf(tersimpan));
                detail(tersimpan);
                tinjauHarga(hasil.get(),()->detail(tersimpan));
            });
        }
    }

    private static void gayaDialog(DialogPane pane){
        pane.setStyle("-fx-font-family: Inter; -fx-font-size: 14px;");
        pane.getStylesheets().add(App.class.getResource("css/toko.css").toExternalForm());
    }

    private record IsianHarga(Barang barang,TextField satuan,TextField paket){}

    private void tinjauHarga(HasilSimpan hasil,Runnable sesudah){
        if(hasil.kenaikan().isEmpty())return;
        Dialog<ButtonType> dialog=new Dialog<>();
        Window.getWindows().stream().filter(Window::isShowing).findFirst().ifPresent(dialog::initOwner);
        dialog.setTitle("Perubahan Harga Beli");
        dialog.setHeaderText(hasil.kenaikan().size()+" produk mengalami kenaikan harga beli terbaru");
        ButtonType ubah=new ButtonType("Simpan Penyesuaian Harga",ButtonBar.ButtonData.OK_DONE);
        ButtonType nanti=new ButtonType("Nanti saja",ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(ubah,nanti);
        gayaDialog(dialog.getDialogPane());
        VBox kotak=new VBox(12);
        kotak.setPrefWidth(500);
        Label keterangan=teks("Harga beli telah diperbarui. Harga jual tidak berubah sampai Anda menyimpannya.","sekunder");
        keterangan.setWrapText(true);kotak.getChildren().add(keterangan);
        List<IsianHarga> isian=new ArrayList<>();
        for(Kenaikan k:hasil.kenaikan()){
            Barang b=sesi.data().barang().get(k.kode());
            if(b==null)continue;
            BigDecimal persen=BigDecimal.valueOf(k.terbaru()).subtract(BigDecimal.valueOf(k.lama()))
                    .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(k.lama()),1,RoundingMode.HALF_UP);
            VBox kartu=new VBox(7,teks(b.nama(),"tebal"),teks(rp(k.lama())+" → "+rp(k.terbaru())+"  (+"+angka(persen)+"%)","catatan"));
            TextField hs=new TextField(angka(b.jual()));Isian.rupiah(hs);
            Label peringatan=teks("","stok-peringatan");peringatan.setWrapText(true);
            kartu.getChildren().addAll(new Label("Harga jual satuan (Rp)"),hs);
            TextField hp=new TextField(b.adaPaket()?angka(b.hargaPaket()):"");
            if(b.adaPaket()){
                Isian.rupiah(hp);
                kartu.getChildren().addAll(new Label("Harga jual paket isi "+b.isiPaket()+" (Rp)"),hp);
            }
            Runnable cek=()->{
                try{
                    List<String> pesan=new ArrayList<>();
                    if(harga(hs.getText()).compareTo(BigDecimal.valueOf(b.beli()))<0)
                        pesan.add("Harga jual satuan lebih rendah dari harga beli terbaru.");
                    if(b.adaPaket()){
                        BigDecimal biaya=BigDecimal.valueOf(b.beli()).multiply(BigDecimal.valueOf(b.isiPaket()));
                        if(harga(hp.getText()).compareTo(biaya)<0)pesan.add("Harga paket lebih rendah dari perkiraan harga beli "+rp(biaya)+".");
                    }
                    peringatan.setText(String.join(" ",pesan));
                }catch(IllegalArgumentException e){peringatan.setText("Periksa harga jual.");}
            };
            hs.textProperty().addListener((o,a,n)->cek.run());
            hp.textProperty().addListener((o,a,n)->cek.run());
            cek.run();kartu.getChildren().add(peringatan);
            kartu.getStyleClass().add("item-transaksi");kotak.getChildren().add(kartu);
            isian.add(new IsianHarga(b,hs,hp));
        }
        Label error=teks("","stok-peringatan");error.setWrapText(true);kotak.getChildren().add(error);
        ScrollPane scroll=new ScrollPane(kotak);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(390);scroll.setPrefViewportWidth(520);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scroll);
        AtomicReference<List<PerubahanHarga>> perubahan=new AtomicReference<>(List.of());
        dialog.getDialogPane().lookupButton(ubah).addEventFilter(ActionEvent.ACTION,e->{
            try{
                List<PerubahanHarga> usulan=new ArrayList<>();
                for(IsianHarga i:isian){
                    Barang b=i.barang();double jual=Data.dariDesimal(harga(i.satuan().getText()));
                    double paket=b.adaPaket()?Data.dariDesimal(harga(i.paket().getText())):0;
                    if(Double.compare(jual,b.jual())!=0||Double.compare(paket,b.hargaPaket())!=0)
                        usulan.add(new PerubahanHarga(b,jual,paket));
                }
                perubahan.set(List.copyOf(usulan));
            }catch(IllegalArgumentException|ArithmeticException salah){error.setText(salah.getMessage());e.consume();}
        });
        if(dialog.showAndWait().orElse(nanti)==ubah&&!perubahan.get().isEmpty()){
            sesi.simpan(()->{sesi.db().sesuaikanHarga(sesi.akun(),perubahan.get());return null;},sesudah);
        }
    }
}
