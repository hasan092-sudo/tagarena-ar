package com.shahriar.tagarena;
import android.content.Context;import android.graphics.*;
import java.util.*;
/** Bundled artwork + fonts (v2.3). Bitmaps decode lazily, downsampled to a sane
    max dimension so the richer art never hurts frame rate or memory. Every file
    here is drawn by the game: menu/splash/arena/victory/defeat scenes, enemy
    animation sheet, 111-weapon sprite sheet, pickup icons, hero character. */
public final class Art {
  private static final Map<String,Bitmap> cache=new HashMap<String,Bitmap>();
  private static Typeface display,body,bangla; private static boolean fontsTried=false;
  public static Bitmap bmp(Context c,String name){
    Bitmap b=cache.get(name);if(b!=null)return b;
    try{int id=c.getResources().getIdentifier(name,"drawable",c.getPackageName());
      if(id==0)return null;
      BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
      BitmapFactory.decodeResource(c.getResources(),id,o);
      int maxDim=name.equals("weapons_sheet")?4096:2048;int sample=1;
      while(o.outWidth/sample>maxDim||o.outHeight/sample>maxDim)sample*=2;
      o.inJustDecodeBounds=false;o.inSampleSize=sample;
      b=BitmapFactory.decodeResource(c.getResources(),id,o);
      if(b!=null)cache.put(name,b);
    }catch(Exception e){return null;}
    return b;}
  public static void fonts(Context c){
    if(fontsTried)return;fontsTried=true;
    try{display=Typeface.createFromAsset(c.getAssets(),"fonts/NotoSansDisplay-Bold.ttf");}catch(Exception e){}
    try{body=Typeface.createFromAsset(c.getAssets(),"fonts/NotoSans-Bold.ttf");}catch(Exception e){}
    try{bangla=Typeface.createFromAsset(c.getAssets(),"fonts/NotoSansBengali-Bold.ttf");}catch(Exception e){}}
  public static Typeface display(){return display!=null?display:Typeface.create(Typeface.DEFAULT,Typeface.BOLD);}
  public static Typeface body(boolean bold){
    if(body!=null)return body;
    return bold?Typeface.create(Typeface.DEFAULT,Typeface.BOLD):Typeface.DEFAULT;}
  public static Typeface bangla(){return bangla!=null?bangla:body(true);}
  /** Source rect of weapon idx in weapons_sheet (12 cols, 340x200 cells). */
  public static Rect weaponSrc(int idx,Bitmap sheet){
    int cols=12;float cw=sheet.getWidth()/(float)cols;
    int rows=(int)Math.ceil(Weapons.ALL.size()/(float)cols);
    float ch=sheet.getHeight()/(float)rows;
    int col=idx%cols,row=idx/cols;
    return new Rect((int)(col*cw),(int)(row*ch),(int)((col+1)*cw),(int)((row+1)*ch));}
  /** Source rect of enemy animation frame (8 frames across). */
  public static Rect enemySrc(int frame,Bitmap sheet){
    int n=8;float fw=sheet.getWidth()/(float)n;int f=((frame%n)+n)%n;
    return new Rect((int)(f*fw),0,(int)((f+1)*fw),sheet.getHeight());}
  public static Rect pickupSrc(int idx,Bitmap sheet){
    int n=6;float fw=sheet.getWidth()/(float)n;int f=((idx%n)+n)%n;
    return new Rect((int)(f*fw),0,(int)((f+1)*fw),sheet.getHeight());}
}
