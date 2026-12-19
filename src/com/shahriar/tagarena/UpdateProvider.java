package com.shahriar.tagarena;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;
import java.io.*;
/** Serves the downloaded update APK (and shared profile card) from app cache to the
    Android installer / share sheet via content:// URIs with temporary grants. */
public class UpdateProvider extends ContentProvider{
  public boolean onCreate(){return true;}
  File fileFor(Uri uri){
    String name=uri.getLastPathSegment();
    if(name==null||name.contains("/")||name.contains(".."))return null;
    return new File(getContext().getCacheDir(),name);}
  public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
    File f=fileFor(uri);if(f==null||!f.exists())throw new FileNotFoundException("not found");
    return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);}
  public String getType(Uri uri){String n=uri.getLastPathSegment();
    if(n!=null&&n.endsWith(".apk"))return "application/vnd.android.package-archive";
    if(n!=null&&n.endsWith(".png"))return "image/png";
    return "application/octet-stream";}
  public Cursor query(Uri u,String[] p,String s,String[] a,String o){
    MatrixCursor c=new MatrixCursor(new String[]{"_display_name","_size"});
    File f=fileFor(u);if(f!=null&&f.exists())c.addRow(new Object[]{f.getName(),f.length()});return c;}
  public Uri insert(Uri u,ContentValues v){return null;}
  public int delete(Uri u,String s,String[] a){return 0;}
  public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
