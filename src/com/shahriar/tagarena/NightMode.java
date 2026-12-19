package com.shahriar.tagarena;

/** Night-vision / darkness logic (pure Java, JVM-tested).
 * Real device work (Camera2 exposure/ISO, torch, preview colour transform) lives in
 * MainActivity; thresholds, hysteresis, mode state and pixel maths live here. */
public final class NightMode {
  public static final int OFF=0,AUTO=1,ON=2;
  public static final float DARK_ENTER_LUMA=38f;   // mean preview luminance 0..255
  public static final float DARK_EXIT_LUMA=64f;    // hysteresis: brighter to leave dark state
  public static final float VERY_DARK_LUMA=18f;
  public static final long DARK_SUSTAIN_MS=1200L;
  public static final long BRIGHT_SUSTAIN_MS=800L;

  public static String modeName(int mode){return mode==ON?"ON":mode==AUTO?"AUTO":"OFF";}
  public static int cycleMode(int mode){return (mode+1)%3;}
  /** HUD tap: OFF/AUTO -> ON, ON -> OFF. */
  public static int hudToggle(int mode){return mode==ON?OFF:ON;}
  public static boolean effective(int mode,boolean detectedDark){
    return mode==ON||(mode==AUTO&&detectedDark);
  }

  /** Sustained-darkness detector with EMA smoothing + hysteresis, so a hand passing
   *  over the lens or a flickering light does not flap night vision on/off. */
  public static final class Detector{
    public float emaLuma=-1f;
    public boolean dark=false;
    private long darkSince=-1L,brightSince=-1L;
    public boolean update(float luma,long now){
      float l=clamp(luma,0f,255f);
      emaLuma=emaLuma<0?l:emaLuma+(l-emaLuma)*0.35f;
      if(!dark){
        if(emaLuma<DARK_ENTER_LUMA){
          if(darkSince<0)darkSince=now;
          if(now-darkSince>=DARK_SUSTAIN_MS){dark=true;brightSince=-1L;}
        }else darkSince=-1L;
      }else{
        if(emaLuma>DARK_EXIT_LUMA){
          if(brightSince<0)brightSince=now;
          if(now-brightSince>=BRIGHT_SUSTAIN_MS){dark=false;darkSince=-1L;}
        }else brightSince=-1L;
      }
      return dark;
    }
    public boolean veryDark(){return emaLuma>=0&&emaLuma<VERY_DARK_LUMA;}
    public void reset(){emaLuma=-1f;dark=false;darkSince=-1L;brightSince=-1L;}
  }

  /** Requested AE compensation in EV for a given darkness (0 when bright). */
  public static float exposureBoostEv(float luma,boolean nightOn){
    if(!nightOn)return 0f;
    if(luma<VERY_DARK_LUMA)return 2.5f;
    if(luma<DARK_ENTER_LUMA)return 2.0f;
    if(luma<DARK_EXIT_LUMA)return 1.2f;
    return 0.6f;
  }
  /** Convert EV to Camera2 compensation steps, clamped to the device range. */
  public static int aeCompensationSteps(float ev,float stepEv,int minSteps,int maxSteps){
    if(stepEv<=0)return 0;
    int steps=Math.round(ev/stepEv);
    return Math.max(minSteps,Math.min(maxSteps,steps));
  }
  /** Manual ISO target for darkness, clamped to the sensor range. */
  public static int isoForDarkness(float luma,int minIso,int maxIso){
    int want=luma<VERY_DARK_LUMA?3200:luma<DARK_ENTER_LUMA?1600:luma<DARK_EXIT_LUMA?800:400;
    return Math.max(minIso,Math.min(maxIso,want));
  }
  /** Manual exposure time (ns): longer in the dark, capped to keep motion usable. */
  public static long exposureTimeNs(float luma,long minNs,long maxNs){
    long want=luma<VERY_DARK_LUMA?50000000L:luma<DARK_ENTER_LUMA?33333333L:20000000L; // 1/20, 1/30, 1/50
    return Math.max(minNs,Math.min(maxNs,want));
  }

  /** Night-vision pixel: gamma lift of luminance into a green-dominant image.
   *  Returns {r,g,b} 0..255. Dark detail is lifted; highlights roll off. */
  public static int[] nightVisionPixel(int r,int g,int b){
    float lum=(0.299f*r+0.587f*g+0.114f*b)/255f;
    float lifted=(float)Math.pow(lum,0.42f);            // strong gamma lift for dark rooms
    float gain=0.25f+1.90f*lifted;
    int nr=clamp255((int)(255f*lifted*0.32f*gain*0.55f));
    int ng=clamp255((int)(255f*lifted*gain*0.85f));
    int nb=clamp255((int)(255f*lifted*0.38f*gain*0.55f));
    return new int[]{nr,ng,nb};
  }
  /** 4x5 colour matrix approximating the same lift for a GPU preview transform
   *  (luminance -> green with gain + black lift offset). */
  public static float[] nightVisionMatrix(){
    return new float[]{
      0.10f,0.19f,0.04f,0f,10f,
      0.42f,0.82f,0.16f,0f,26f,
      0.12f,0.23f,0.05f,0f,12f,
      0f,0f,0f,1f,0f};
  }
  /** Dim-red HUD palette: preserve brightness ordering, kill green/blue glare. */
  public static int redHudColor(int argb){
    int a=(argb>>>24)&0xff,r=(argb>>16)&0xff,g=(argb>>8)&0xff,b=argb&0xff;
    int lum=(int)(0.299f*r+0.587f*g+0.114f*b);
    int nr=clamp255(70+lum*0.75f),ng=clamp255(lum*0.16f),nb=clamp255(lum*0.14f);
    return (a<<24)|(nr<<16)|(ng<<8)|nb;
  }
  private static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
  private static int clamp255(float v){return Math.max(0,Math.min(255,Math.round(v)));}
}
