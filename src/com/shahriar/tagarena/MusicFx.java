package com.shahriar.tagarena;
import android.media.*;
/** Synthesized background music loop (no audio files). Volume 0=off,1=low,2=med,3=high. */
public final class MusicFx {
  private static Thread thread; private static volatile boolean running=false; private static volatile float vol=0.15f;
  public static synchronized void pause(){running=false;}
  public static synchronized void update(int volIdx){
    vol=volIdx==0?0:volIdx==1?0.10f:volIdx==2?0.22f:0.4f;
    if(vol<=0){running=false;return;}
    if(running)return; running=true;
    thread=new Thread(new Runnable(){public void run(){
      int sr=22050; AudioTrack t=null;
      try{t=new AudioTrack(AudioManager.STREAM_MUSIC,sr,AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,sr,AudioTrack.MODE_STREAM);t.play();
        double[] notes={220,261.63,329.63,392,329.63,261.63,196,246.94,293.66,392,293.66,246.94};
        int step=0; short[] buf=new short[sr/2];
        while(running){double f=notes[step%notes.length];step++;
          for(int i=0;i<buf.length;i++){double env=Math.sin(Math.PI*i/buf.length);
            buf[i]=(short)((Math.sin(2*Math.PI*f*i/sr)*0.6+Math.sin(2*Math.PI*f*2*i/sr)*0.25)*env*vol*32767);}
          t.write(buf,0,buf.length);}
      }catch(Exception e){}finally{try{if(t!=null){t.stop();t.release();}}catch(Exception e){}}
    }});thread.setDaemon(true);thread.start();}
}
