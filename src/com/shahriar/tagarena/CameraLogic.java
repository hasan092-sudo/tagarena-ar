package com.shahriar.tagarena;

/** v2.4 camera background logic (pure Java, JVM-tested).
 *  Root cause of the flat-green room in v2.3: drawGame() painted two OPAQUE green
 *  rectangles with PorterDuff SCREEN over the whole GameView canvas. SCREEN blending
 *  only mixes inside that canvas — the camera TextureView is a separate view behind
 *  it, so the opaque green simply covered the real room. Night vision must only
 *  TINT the real camera image (RenderEffect colour matrix on the preview + a
 *  translucent overlay whose alpha is capped), never replace it. */
public final class CameraLogic {
  public enum State{STARTING,LIVE,DENIED,UNAVAILABLE,ERROR}
  /** Hard cap: night overlay alpha can never approach opaque. */
  public static final int MAX_NIGHT_OVERLAY_ALPHA=64;
  public static int nightOverlayAlpha(boolean nightEffective){
    return nightEffective?46:0;}
  public static int nightScanlineAlpha(boolean nightEffective){
    return nightEffective?18:0;}
  /** The real camera is the gameplay background whenever frames are flowing. */
  public static boolean showCamera(boolean permissionGranted,boolean framesFlowing){
    return permissionGranted&&framesFlowing;}
  public static boolean showFallback(boolean permissionGranted,boolean framesFlowing){
    return !showCamera(permissionGranted,framesFlowing);}
  public static State state(boolean permissionGranted,boolean framesFlowing,
      boolean hasCamera,String error){
    if(!permissionGranted)return State.DENIED;
    if(!hasCamera)return State.UNAVAILABLE;
    if(framesFlowing)return State.LIVE;
    if(error!=null&&error.length()>0)return State.ERROR;
    return State.STARTING;}
  public static String fallbackReason(State s,String error){
    switch(s){
      case DENIED:return "Camera permission is OFF — tap RETRY CAMERA and allow it for real-room AR.";
      case UNAVAILABLE:return "No camera found on this phone — hologram room shown instead.";
      case ERROR:return "Camera could not start"+(error!=null&&error.length()>0?": "+error:"")
        +" — tap RETRY CAMERA.";
      case STARTING:return "Starting camera...";
      default:return "";}}
  /** Centre-crop scale for a preview buffer into a view (fill, no stretch). */
  public static float[] cropScale(float viewW,float viewH,float bufW,float bufH){
    if(viewW<=0||viewH<=0||bufW<=0||bufH<=0)return new float[]{1f,1f};
    float viewAspect=viewW/viewH,bufAspect=bufW/bufH;
    if(bufAspect>viewAspect)return new float[]{bufAspect/viewAspect,1f};
    return new float[]{1f,viewAspect/bufAspect};}
  /** v2.6: the colour tint may ONLY appear when Night Mode is truly effective.
   *  Day/practice/spectator always show natural colour. */
  public static boolean tintAllowed(boolean nightEffective){return nightEffective;}
  /** Horizontal FOV (degrees) from sensor width + focal length. 0 if unknown. */
  public static float horizontalFovDeg(float sensorWidthMm,float focalMm){
    if(sensorWidthMm<=0||focalMm<=0)return 0f;
    return (float)Math.toDegrees(2*Math.atan(sensorWidthMm/(2.0*focalMm)));}
  /** v2.6 root cause of the zoomed bed filling the screen: the first back
   *  camera on many phones is a telephoto/macro/depth lens. Prefer the widest
   *  sensible back camera (main/ultrawide) so the real room is visible.
   *  Score: FOV in [55,115] rewarded, wider better up to ~100, unknown = low. */
  public static float cameraScore(boolean backFacing,float fovDeg,boolean depthOnly){
    if(!backFacing||depthOnly)return -1000f;
    if(fovDeg<=0)return 10f;              // unknown FOV: usable, not preferred
    if(fovDeg<45f)return fovDeg-60f;      // telephoto/macro: strongly avoided
    if(fovDeg>125f)return 60f-(fovDeg-125f); // extreme fisheye: usable, distorted
    return 50f+Math.min(50f,fovDeg-45f); // main wide / ultrawide preferred
  }
  /** Choose a preview size: aspect closest to the view (landscape), width in a
   *  sane band (prefer >=1280, avoid huge buffers that cost battery/FPS).
   *  sizes are {w,h} pairs as the HAL reports them (usually landscape). */
  public static int[] choosePreviewSize(int[][] sizes,float viewAspect){
    if(sizes==null||sizes.length==0)return new int[]{1280,720};
    float va=viewAspect>0?viewAspect:16f/9f;
    int[] best=null;float bestScore=1e9f;
    for(int[] s:sizes){
      if(s==null||s.length<2||s[0]<=0||s[1]<=0)continue;
      int w=Math.max(s[0],s[1]),h=Math.min(s[0],s[1]); // landscape-normalised
      float aspect=w/(float)h;
      float score=Math.abs(aspect-va)*10f;
      if(w<960)score+=3f;                 // too soft
      if(w>1920)score+=(w-1920)/600f;     // too heavy
      if(w>=1280&&w<=1920)score-=0.5f;    // sweet spot
      if(score<bestScore){bestScore=score;best=new int[]{w,h};}
    }
    return best==null?new int[]{1280,720}:best;}
  /** Effective buffer aspect after sensor rotation is applied by the HAL.
   *  Buffer is requested landscape; if the view is landscape too, no swap. */
  public static float[] effectiveBuffer(int bufW,int bufH,boolean viewLandscape){
    if(bufW<=0||bufH<=0)return new float[]{1280f,720f};
    boolean bufLandscape=bufW>=bufH;
    if(bufLandscape==viewLandscape)return new float[]{bufW,bufH};
    return new float[]{bufH,bufW};}
  /** Feed: one queue, consecutive duplicates never stack. */
  public static boolean feedAccept(String last,String next,long lastAt,long now){
    if(next==null||next.length()==0)return false;
    if(next.equals(last)&&now-lastAt<2500)return false;
    return true;}
}
