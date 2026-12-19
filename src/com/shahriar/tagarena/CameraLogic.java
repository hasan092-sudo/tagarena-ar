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
  /** Feed: one queue, consecutive duplicates never stack. */
  public static boolean feedAccept(String last,String next,long lastAt,long now){
    if(next==null||next.length()==0)return false;
    if(next.equals(last)&&now-lastAt<2500)return false;
    return true;}
}
