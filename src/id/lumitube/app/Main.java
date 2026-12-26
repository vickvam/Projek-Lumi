package id.lumitube.app;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.webkit.*;
import android.util.Rational;
import android.speech.RecognizerIntent;
import org.json.*;
import java.util.*;
import java.util.regex.*;

public final class Main extends Activity {
    static final String HOME="https://m.youtube.com/";
    static final int BLUE=0xff075de1, INK=0xff12305a, ICE=0xffeff7ff;
    LinearLayout body,header,nav;
    FrameLayout root,stage;
    WebView web;
    View custom,panel;
    WebChromeClient.CustomViewCallback callback;
    ProgressBar bar;
    SharedPreferences prefs;
    String script="", current="", currentTitle="";
    Updates updates=new Updates(this);
    Handler handler=new Handler(Looper.getMainLooper());
    String[] pages={"","shorts/","feed/subscriptions","feed/library"};
    int selected=0;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout line(boolean column){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(column?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    TextView label(String s,int size,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setGravity(Gravity.CENTER);v.setPadding(dp(6),0,dp(6),0);return v;
    }
    TextView button(String s,Runnable action){
        TextView v=label(s,15,INK);v.setMinHeight(dp(48));
        v.setOnClickListener(x->action.run());v.setFocusable(true);
        android.util.TypedValue val=new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground,val,true);v.setBackgroundResource(val.resourceId);
        return v;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void menu(String title,String[] items,java.util.function.IntConsumer click){
        new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,i)->click.accept(i)).show();
    }
    void icon(String title,int resource,Runnable action){
        ImageButton b=new ImageButton(this);b.setImageResource(resource);b.setColorFilter(Color.WHITE);
        b.setContentDescription(title);b.setBackgroundColor(Color.TRANSPARENT);b.setOnClickListener(v->action.run());
        header.addView(b,dp(46),dp(50));
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("lumi",MODE_PRIVATE);
        root=new FrameLayout(this);root.setBackgroundColor(0xff0744cb);
        body=line(true);body.setBackgroundColor(ICE);root.addView(body);
        root.setOnApplyWindowInsetsListener((v,i)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(a.left,a.top,a.right,a.bottom);
            }return i;
        });
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        setContentView(root);
        header=line(false);header.setPadding(dp(8),0,dp(4),0);
        header.setBackground(new GradientDrawable(GradientDrawable.Orientation.BL_TR,new int[]{0xff0927bc,0xff006cef,0xff008cae}));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.logo);header.addView(logo,dp(42),dp(42));
        TextView title=button("LumiTube",()->load(HOME));title.setTypeface(Typeface.DEFAULT_BOLD);title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setTextSize(20);title.setSingleLine(true);
        header.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        icon("Cari video",android.R.drawable.ic_menu_search,this::search);
        icon("Kontrol video",android.R.drawable.ic_media_play,this::controls);
        icon("Pengaturan",android.R.drawable.ic_menu_preferences,this::settings);
        body.addView(header,-1,dp(56));
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff00d6e8));body.addView(bar,-1,dp(3));
        stage=new FrameLayout(this);body.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        web=new WebView(this);stage.addView(web);
        nav=line(false);nav.setBackgroundColor(Color.WHITE);nav.setElevation(dp(6));body.addView(nav,-1,dp(64));
        String[] names={"Beranda","Shorts","Langganan","Anda","Koleksi"};
        int[] icons={android.R.drawable.ic_menu_view,android.R.drawable.ic_media_play,android.R.drawable.ic_menu_agenda,android.R.drawable.ic_menu_myplaces,android.R.drawable.btn_star_big_on};
        for(int i=0;i<names.length;i++){
            final int n=i;
            TextView tab=button(names[i],()->{if(n==4)collection();else load(HOME+pages[n]);});
            tab.setTextSize(11);tab.setPadding(0,dp(5),0,dp(5));tab.setCompoundDrawablePadding(dp(3));
            Drawable glyph=getDrawable(icons[i]).mutate();glyph.setBounds(0,0,dp(23),dp(23));tab.setCompoundDrawables(null,glyph,null,null);
            nav.addView(tab,new LinearLayout.LayoutParams(0,-1,1));
        }
        try(Scanner in=new Scanner(getAssets().open("player.js"),"UTF-8")){script=in.useDelimiter("\\A").next();}
        catch(Exception e){toast("Kontrol gestur gagal dimuat");}
        setupWeb();
        String entry=HOME;
        if(Intent.ACTION_SEND.equals(getIntent().getAction())){
            Matcher match=Pattern.compile("https://[^\\s]+").matcher(String.valueOf(getIntent().getStringExtra(Intent.EXTRA_TEXT)));
            if(match.find() && trusted(Uri.parse(match.group())))entry=match.group();
        }
        if(state==null || web.restoreState(state)==null)load(entry);
        else mark(0);
    }
    void mark(int n){
        selected=n;
        for(int i=0;i<nav.getChildCount();i++){
            TextView tab=(TextView)nav.getChildAt(i);int c=i==n?BLUE:0xff516988;
            tab.setTextColor(c);tab.getCompoundDrawables()[1].setTint(c);tab.setSelected(i==n);
            tab.setBackgroundColor(i==n?0xffe1f5ff:Color.WHITE);
        }
    }
    boolean trusted(Uri u){
        return "https".equals(u.getScheme()) && Arrays.asList("m.youtube.com","www.youtube.com","youtube.com","youtu.be").contains(u.getHost()) && u.getUserInfo()==null && u.getPort()==-1;
    }
    void external(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(Exception e){toast("Tautan tidak bisa dibuka");}
    }
    void clearPanel(){if(panel!=null){stage.removeView(panel);panel=null;}mark(selected);}
    void load(String url){
        if(!trusted(Uri.parse(url)))return;
        clearPanel();web.loadUrl(url);
    }
    void setupWeb(){
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(false);s.setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                if(!req.isForMainFrame())return false;
                Uri u=req.getUrl();if(trusted(u))return false;
                if("https".equals(u.getScheme())) external(u.toString());
                else if(req.hasGesture())toast("Gunakan Buka di luar untuk melanjutkan");
                return true;
            }
            public void onPageFinished(WebView v,String url){inject();track();}
            public void doUpdateVisitedHistory(WebView v,String url,boolean reload){handler.postDelayed(Main.this::track,700);}
            public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())offline(r.getUrl().toString());
            }
            public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame() && e.getStatusCode()>=400)offline(r.getUrl().toString());
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView v,int p){bar.setProgress(p);bar.setVisibility(p==100?View.INVISIBLE:View.VISIBLE);}
            public void onReceivedTitle(WebView v,String title){handler.postDelayed(Main.this::track,250);}
            public void onShowCustomView(View view,CustomViewCallback cb){
                if(custom!=null){cb.onCustomViewHidden();return;}
                custom=view;callback=cb;root.addView(view,new FrameLayout.LayoutParams(-1,-1));
                body.setVisibility(View.GONE);
                getWindow().getDecorView().setSystemUiVisibility(5894);
            }
            public void onHideCustomView(){exitFull();}
        });
    }
    void exitFull(){
        if(custom==null)return;
        root.removeView(custom);custom=null;body.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(0);callback.onCustomViewHidden();
    }
    void inject(){
        if(web.getUrl()!=null && trusted(Uri.parse(web.getUrl())))
            web.evaluateJavascript(script+"\nif(window.lumi)window.lumi.step="+prefs.getInt("step",10),null);
    }
    void run(String op,double value){web.evaluateJavascript("window.lumi && window.lumi.run('"+op+"',"+value+")",null);}
    void track(){
        if(isDestroyed() || web.getUrl()==null)return;
        Uri u=Uri.parse(web.getUrl());if(!trusted(u))return;
        String path=String.valueOf(u.getPath());
        if(panel==null)mark(path.startsWith("/shorts")?1:path.startsWith("/feed/subscriptions")?2:path.startsWith("/feed/library")?3:0);
        String id="/watch".equals(path)?u.getQueryParameter("v"):path.startsWith("/shorts/")?u.getLastPathSegment():null;
        current="";if(id==null || !id.matches("[a-zA-Z0-9_-]{11}"))return;
        current=HOME+(path.startsWith("/shorts")?"shorts/":"watch?v=")+id;
        currentTitle=web.getTitle();if(currentTitle==null || currentTitle.equals("YouTube"))currentTitle=id;
        if(prefs.getBoolean("history",true))store("recent",current,currentTitle,true);
    }
    JSONArray list(String key){
        try{return new JSONArray(prefs.getString(key,"[]"));}catch(Exception e){return new JSONArray();}
    }
    void store(String key,String url,String title,boolean add){
        JSONArray old=list(key),next=new JSONArray();
        if(add)next.put(new JSONArray().put(url).put(title));
        for(int i=0;i<old.length();i++){
            JSONArray row=old.optJSONArray(i);
            if(row!=null && !url.equals(row.optString(0)) && (!key.equals("recent")||next.length()<100))next.put(row);
        }
        prefs.edit().putString(key,next.toString()).apply();
    }
    LinearLayout sheet(String title){
        clearPanel();ScrollView scroll=new ScrollView(this);panel=scroll;scroll.setBackgroundColor(ICE);
        LinearLayout content=line(true);content.setPadding(dp(16),dp(18),dp(16),dp(16));scroll.addView(content);
        TextView h=label(title,24,INK);h.setTypeface(Typeface.DEFAULT_BOLD);h.setGravity(Gravity.START);content.addView(h,-1,dp(52));
        stage.addView(panel);return content;
    }
    void offline(String url){
        LinearLayout content=sheet("Halaman belum bisa dimuat");
        content.addView(label("Periksa jaringan atau coba buka lewat browser.",15,INK));
        content.addView(button("Coba lagi",()->load(url)));
        if(trusted(Uri.parse(url)))content.addView(button("Buka di luar",()->external(url)));
    }
    void collection(){
        run("pause",0);int previous=selected;LinearLayout content=sheet("Koleksi di perangkat");mark(4);selected=previous;
        for(String key:new String[]{"saved","recent"}){
            JSONArray data=list(key);
            TextView h=label((key.equals("saved")?"Tonton nanti":"Baru dibuka")+"  ·  "+data.length(),16,BLUE);
            h.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);content.addView(h,-1,dp(48));
            if(data.length()==0)content.addView(label(key.equals("saved")?"Buka video lalu pilih ▶ dan Simpan.":"Belum ada video.",14,INK));
            for(int i=0;i<data.length();i++){
                JSONArray item=data.optJSONArray(i);if(item==null)continue;
                String url=item.optString(0);LinearLayout row=line(false);row.setBackgroundColor(Color.WHITE);
                TextView link=button(item.optString(1),()->load(url));link.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                row.addView(link,new LinearLayout.LayoutParams(0,-2,1));
                row.addView(button("Hapus",()->{store(key,url,"",false);collection();}));
                content.addView(row);
            }
        }
    }
    void search(){
        EditText input=new EditText(this);input.setHint("Video atau channel");input.setSingleLine(true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Cari di LumiTube").setView(input)
            .setPositiveButton("Cari",(d,i)->query(input.getText().toString()))
            .setNeutralButton("Suara",(d,i)->{
                try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),33);}
                catch(Exception e){toast("Pengenalan suara tidak tersedia");}
            }).setNegativeButton("Batal",null).create();
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        input.setOnEditorActionListener((v,a,e)->{query(v.getText().toString());dialog.dismiss();return true;});
        dialog.show();input.requestFocus();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
    void query(String q){if(!q.trim().isEmpty())load(HOME+"results?search_query="+Uri.encode(q.trim()));}
    protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==33 && result==RESULT_OK && data!=null){
            ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null && !words.isEmpty())query(words.get(0));
        }
    }
    void controls(){
        track();
        int step=prefs.getInt("step",10);
        menu("Pemutar",new String[]{"Simpan ke Tonton nanti","Bagikan video","Mundur "+step+" detik","Maju "+step+" detik","Kecepatan","Ulang aktif / mati","Timer tidur","Ukuran asli","Jendela PiP","Buka di luar"},i->{
            if(i<2 && current.isEmpty()){toast("Buka video terlebih dahulu");return;}
            switch(i){
                case 0:store("saved",current,currentTitle,true);toast("Tersimpan di Koleksi");break;
                case 1:startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,current),"Bagikan"));break;
                case 2:case 3:run("jump",i==2?-step:step);break;
                case 4:menu("Kecepatan",new String[]{"0,5×","0,75×","Normal","1,25×","1,5×","1,75×","2×"},n->run("speed",0.5+n*0.25));break;
                case 5:run("loop",0);break;
                case 6:menu("Timer tidur",new String[]{"Matikan","15 menit","30 menit","45 menit","60 menit"},n->run("timer",n*15));break;
                case 7:run("zoom",0);break;
                case 8:pip();break;
                case 9:external(web.getUrl()==null?HOME:web.getUrl());break;
            }
        });
    }
    void pip(){
        if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)){toast("PiP tidak tersedia");return;}
        web.evaluateJavascript("(()=>{const v=[...document.querySelectorAll('video')].find(a=>!a.paused);if(!v)return false;v.scrollIntoView();return true})()",value->{
            try{
                if(!"true".equals(value) || !enterPictureInPictureMode(new PictureInPictureParams.Builder().setAspectRatio(selected==1?new Rational(9,16):new Rational(16,9)).build()))toast("PiP belum tersedia untuk video ini");
            }catch(Exception e){toast("Periksa izin PiP");}
        });
    }
    public void onPictureInPictureModeChanged(boolean mode,android.content.res.Configuration c){
        super.onPictureInPictureModeChanged(mode,c);header.setVisibility(mode?View.GONE:View.VISIBLE);nav.setVisibility(mode?View.GONE:View.VISIBLE);
    }
    void settings(){
        boolean history=prefs.getBoolean("history",true);
        String version="";
        try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        menu("LumiTube  ·  "+version,new String[]{"Cek update","Pasang unduhan","Ketuk dua kali  ·  "+prefs.getInt("step",10)+" detik","Riwayat lokal  ·  "+(history?"aktif":"mati"),"Hapus riwayat lokal","Kontrol dan gestur","Setelan YouTube","Rilis di GitHub"},i->{
            switch(i){
                case 0:updates.check();break;
                case 1:updates.install();break;
                case 2:menu("Lompat",new String[]{"5 detik","10 detik","15 detik","30 detik"},n->{prefs.edit().putInt("step",new int[]{5,10,15,30}[n]).apply();inject();});break;
                case 3:prefs.edit().putBoolean("history",!history).apply();settings();break;
                case 4:new AlertDialog.Builder(this).setTitle("Hapus riwayat di perangkat?").setPositiveButton("Hapus",(d,n)->{prefs.edit().remove("recent").apply();if(panel!=null)collection();}).setNegativeButton("Batal",null).show();break;
                case 5:new AlertDialog.Builder(this).setTitle("Kontrol dan gestur").setMessage("Ketuk dua kali tepi kiri atau kanan untuk melompat. Tahan untuk 2×, lepas untuk kembali. Cubit untuk zoom. Geser Shorts ke atas untuk lanjut. Ketuk ▶ di atas untuk pilihan pemutar. Dukungan tergantung pemutar web.").setPositiveButton("Tutup",null).show();break;
                case 6:load(HOME+"account");break;
                case 7:external("https://github.com/vickvam/Projek-Lumi/releases");break;
            }
        });
    }
    public void onBackPressed(){
        if(custom!=null)exitFull();else if(panel!=null)clearPanel();else if(web.canGoBack())web.goBack();else super.onBackPressed();
    }
    protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);web.saveState(out);}
    protected void onDestroy(){handler.removeCallbacksAndMessages(null);stage.removeView(web);web.destroy();super.onDestroy();}
}
