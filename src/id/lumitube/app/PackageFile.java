package id.lumitube.app;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class PackageFile extends ContentProvider {
    static final Uri URI = Uri.parse("content://id.lumitube.app.update/LumiTube.apk");
    static final String MIME = "application/vnd.android.package-archive";
    static File apk(Context c) { return new File(c.getFilesDir(),"LumiTube.apk"); }
    public boolean onCreate(){ return true; }
    public String getType(Uri uri){ return URI.equals(uri) ? MIME : null; }
    public ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException {
        if (!URI.equals(uri) || !"r".equals(mode)) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri uri,String[] projection,String sel,String[] args,String sort){
        if (!URI.equals(uri)) return null;
        String name=OpenableColumns.DISPLAY_NAME, size=OpenableColumns.SIZE;
        MatrixCursor c=new MatrixCursor(projection==null?new String[]{name,size}:projection);
        MatrixCursor.RowBuilder row=c.newRow();
        for(String k:c.getColumnNames()) row.add(name.equals(k)?"LumiTube.apk":size.equals(k)?apk(getContext()).length():null);
        return c;
    }
    public Uri insert(Uri u,ContentValues v){ throw new UnsupportedOperationException(); }
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
