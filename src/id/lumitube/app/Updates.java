package id.lumitube.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

final class Updates {
    private static final AtomicBoolean busy=new AtomicBoolean();
    private static final String REPO="vickvam/Projek-Lumi";
    private final Main app;
    Updates(Main app){this.app=app;}
    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setRequestProperty("User-Agent","LumiTube-Android");
        c.setConnectTimeout(12000); c.setReadTimeout(30000);
        if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
        return c;
    }
    private void status(String message){
        app.runOnUiThread(()->{if(!app.isDestroyed()) Toast.makeText(app,message,Toast.LENGTH_LONG).show();});
    }
    private boolean valid(File file) throws Exception {
        PackageManager pm=app.getPackageManager();
        PackageInfo local=pm.getPackageInfo(app.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
        PackageInfo update=pm.getPackageArchiveInfo(file.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
        return update!=null && local.packageName.equals(update.packageName)
            && update.getLongVersionCode()>local.getLongVersionCode()
            && update.signingInfo!=null && Arrays.equals(local.signingInfo.getApkContentsSigners(),update.signingInfo.getApkContentsSigners());
    }
    void check(){
        if(!busy.compareAndSet(false,true)){status("Pemeriksaan sedang berjalan");return;}
        status("Memeriksa GitHub Releases…");
        new Thread(()->{
            File tmp=new File(app.getFilesDir(),"incoming.apk");
            try {
                HttpURLConnection c=open("https://api.github.com/repos/"+REPO+"/releases/latest");
                StringBuilder data=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String line;while((line=r.readLine())!=null)data.append(line);
                } finally { c.disconnect(); }
                JSONObject release=new JSONObject(data.toString());
                String tag=release.getString("tag_name");
                long code=Version.code(tag);
                if(code<=app.getPackageManager().getPackageInfo(app.getPackageName(),0).getLongVersionCode()){
                    status("LumiTube sudah versi terbaru");return;
                }
                JSONArray assets=release.getJSONArray("assets");
                String url="https://github.com/"+REPO+"/releases/download/"+tag+"/LumiTube.apk";
                long size=0;
                for(int i=0;i<assets.length();i++){
                    JSONObject asset=assets.getJSONObject(i);
                    if(url.equals(asset.optString("browser_download_url")))size=asset.getLong("size");
                }
                if(size<1 || size>200000000)throw new IOException();
                status("Mengunduh LumiTube "+tag);
                HttpURLConnection download=open(url);
                try(InputStream in=download.getInputStream();OutputStream out=new FileOutputStream(tmp)){
                    byte[] buf=new byte[32768];int n;long count=0;
                    while((n=in.read(buf))!=-1){
                        if((count+=n)>size)throw new IOException();
                        out.write(buf,0,n);
                    }
                    if(count!=size)throw new IOException();
                } finally { download.disconnect(); }
                if(!valid(tmp)){status("Paket ditolak. Periksa versi atau tanda tangan.");return;}
                if(!tmp.renameTo(PackageFile.apk(app)))throw new IOException();
                app.runOnUiThread(()->{
                    if(!app.isDestroyed() && !app.isFinishing())
                        new AlertDialog.Builder(app).setTitle("LumiTube "+tag+" siap")
                        .setMessage("Unduhan selesai dan tanda tangan cocok. Pasang sekarang?")
                        .setPositiveButton("Pasang",(d,w)->install()).setNegativeButton("Nanti",null).show();
                });
            }catch(Exception e){status("Gagal memeriksa atau mengunduh. Periksa koneksi dan rilis GitHub.");}
            finally {tmp.delete();busy.set(false);}
        }).start();
    }
    void install(){
        try{
            if(!valid(PackageFile.apk(app))){status("Tidak ada pembaruan yang valid");return;}
            if(!app.getPackageManager().canRequestPackageInstalls()){
                status("Izinkan pemasangan, lalu pilih Pasang unduhan lagi");
                app.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+app.getPackageName())));
                return;
            }
            app.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(PackageFile.URI,PackageFile.MIME)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        }catch(Exception e){status("Pemasang Android tidak tersedia");}
    }
}
