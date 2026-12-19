package com.shahriar.tagarena;
import android.content.Context;import android.media.*;
/** Bundled original music loops (res/raw/music_*.ogg): menu / battle / night.
    Volume 0=off,1=low,2=med,3=high. Track switches with game state. */
public final class MusicFx {
  private static Context ctx; private static MediaPlayer player;
  private static String current=""; private static int volIdx=1; private static boolean paused=false;
  public static void init(Context c){ctx=c.getApplicationContext();}
  public static synchronized void pause(){paused=true;
    try{if(player!=null&&player.isPlaying())player.pause();}catch(Exception e){}}
  public static synchronized void track(String name){
    if(name.equals(current)&&player!=null){applyVolume();return;}
    current=name;start();}
  public static synchronized void update(int v){volIdx=v;paused=false;
    if(volIdx<=0){try{if(player!=null&&player.isPlaying())player.pause();}catch(Exception e){}return;}
    if(player==null)start();
    else{applyVolume();try{if(!player.isPlaying())player.start();}catch(Exception e){start();}}}
  private static void applyVolume(){
    float v=volIdx==0?0:volIdx==1?0.16f:volIdx==2?0.34f:0.6f;
    try{if(player!=null)player.setVolume(v,v);}catch(Exception e){}}
  private static void start(){
    if(ctx==null||volIdx<=0||paused&&player!=null)return;
    try{
      int id=ctx.getResources().getIdentifier("music_"+(current.length()>0?current:"menu"),
        "raw",ctx.getPackageName());
      if(id==0)return;
      if(player!=null){try{player.stop();}catch(Exception e){}player.release();player=null;}
      player=MediaPlayer.create(ctx,id);
      if(player==null)return;
      player.setLooping(true);applyVolume();player.start();
    }catch(Exception e){player=null;}}
}
