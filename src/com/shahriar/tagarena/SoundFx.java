package com.shahriar.tagarena;
import android.media.*;import java.util.*;
/** Synthesized sound effects (no audio files needed). */
public final class SoundFx {
  private static final Map<String,AudioTrack> tracks=new HashMap<String,AudioTrack>();
  private static final int SR=22050; private static float volume=0.66f;
  public static void setVolume(float v){volume=Math.max(0,Math.min(1,v));}
  public static void init(){try{
    put("shot",noise(0.12f,0.9f,900));put("boom",noise(0.7f,1f,140));put("launch",sweep(0.45f,220,900,0.5f));
    put("hit",tone(0.07f,1400,0.35f));put("tag",sweep(0.35f,700,1500,0.5f));put("hurt",tone(0.15f,180,0.6f));
    put("empty",tone(0.06f,900,0.25f));put("reload",noise(0.18f,0.35f,2400));put("click",tone(0.05f,1000,0.3f));
    put("pickup",sweep(0.25f,800,1600,0.45f));put("scan",sweep(0.5f,500,1200,0.35f));put("lock",tone(0.18f,1900,0.45f));
    put("laser",sweep(0.12f,1600,700,0.35f));put("freeze",sweep(0.15f,1200,500,0.3f));put("flame",noise(0.15f,0.5f,500));
    put("bow",sweep(0.15f,900,300,0.4f));put("slash",noise(0.12f,0.4f,3200));put("rail",sweep(0.4f,200,2400,0.7f));
    put("win",sweep(0.7f,600,1400,0.5f));put("lose",sweep(0.7f,500,180,0.5f));
    put("shieldblock",tone(0.10f,520,0.5f));put("refill",sweep(0.3f,600,1800,0.45f));
    put("round",sweep(0.4f,440,880,0.5f));put("connect",sweep(0.35f,700,1400,0.45f));
    put("headshot",tone(0.09f,2100,0.5f));
  }catch(Exception e){}}
  private static void put(String name,short[] pcm){
    AudioTrack t=new AudioTrack(AudioManager.STREAM_MUSIC,SR,AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,pcm.length*2,AudioTrack.MODE_STATIC);
    t.write(pcm,0,pcm.length);tracks.put(name,t);}
  public static void play(boolean enabled,String name){if(!enabled)return;
    try{AudioTrack t=tracks.get(name);if(t==null||volume<=0)return;t.stop();t.reloadStaticData();
      t.setVolume(volume);try{t.setPlaybackRate(21000+(int)(Math.random()*3000));}catch(Exception e2){}t.play();}catch(Exception e){}}
  private static short[] tone(float sec,float freq,float vol){int n=(int)(SR*sec);short[] o=new short[n];
    for(int i=0;i<n;i++){double env=1.0-(double)i/n;o[i]=(short)(Math.sin(2*Math.PI*freq*i/SR)*vol*env*32767);}return o;}
  private static short[] sweep(float sec,float f0,float f1,float vol){int n=(int)(SR*sec);short[] o=new short[n];double ph=0;
    for(int i=0;i<n;i++){double f=f0+(f1-f0)*i/n;ph+=2*Math.PI*f/SR;double env=1.0-(double)i/n;
      o[i]=(short)(Math.sin(ph)*vol*env*32767);}return o;}
  private static short[] noise(float sec,float vol,float lowpass){int n=(int)(SR*sec);short[] o=new short[n];
    Random r=new Random(42);double last=0;double alpha=Math.min(1,lowpass/SR*6);
    for(int i=0;i<n;i++){double env=Math.pow(1.0-(double)i/n,1.6);last+=alpha*((r.nextDouble()*2-1)-last);
      o[i]=(short)(last*vol*env*32767);}return o;}
}
