package com.shahriar.tagarena;
import java.util.*;

/** v2.4 SURROUND view (pure Java, JVM-tested).
 *  Friend props his phone still; back camera(s) see his front/sides, front
 *  camera sees behind him. Viewer turns his own phone (gyro) or drags to look
 *  around the combined view. Front+back are opposite directions — side gaps
 *  remain (ultrawide shrinks them); gaps are shown honestly, pixels are never
 *  invented. Seamless 360 needs a 360 camera. */
public final class SurroundLogic {
  public enum Sector{BACK,FRONT,GAP_LEFT,GAP_RIGHT}
  public static final float BACK_FOV=78f;    // typical main camera horizontal FOV
  public static final float WIDE_FOV=112f;   // typical ultrawide horizontal FOV
  public static final float FRONT_FOV=72f;   // typical front camera horizontal FOV
  /** Wrap yaw to -180..180 (0 = looking at friend's back-camera direction). */
  public static float wrapYaw(float yaw){
    float y=yaw%360f;
    if(y>180f)y-=360f;if(y<-180f)y+=360f;return y;}
  public static float addYaw(float yaw,float deltaDeg){return wrapYaw(yaw+deltaDeg);}
  public static float dragYaw(float yaw,float dxFrac){return addYaw(yaw,dxFrac*220f);}
  public static float gyroYaw(float yaw,float yawRateRad,float dt){
    return addYaw(yaw,(float)Math.toDegrees(yawRateRad)*dt);}
  /** Which camera (or honest gap) the viewer is looking at. */
  public static Sector sector(float yaw,boolean wide,boolean frontAvailable){
    float y=wrapYaw(yaw),backHalf=(wide?WIDE_FOV:BACK_FOV)/2f;
    if(Math.abs(y)<=backHalf)return Sector.BACK;
    if(frontAvailable&&Math.abs(Math.abs(y)-180f)<=FRONT_FOV/2f)return Sector.FRONT;
    return y>0?Sector.GAP_RIGHT:Sector.GAP_LEFT;}
  /** Fraction of the full circle actually covered by real cameras. */
  public static float coverage(boolean wide,boolean frontAvailable){
    float c=wide?WIDE_FOV:BACK_FOV;
    if(frontAvailable)c+=FRONT_FOV;
    return Math.min(1f,c/360f);}
  public static float gapDegrees(boolean wide,boolean frontAvailable){
    return 360f*(1f-coverage(wide,frontAvailable));}
  public static String headingLabel(float yaw,boolean wide,boolean frontAvailable){
    switch(sector(yaw,wide,frontAvailable)){
      case BACK:return "Looking: his front"+(wide?" (ultrawide)":"");
      case FRONT:return "Looking: behind him (front camera)";
      case GAP_LEFT:return "GAP — no camera on this side";
      default:return "GAP — no camera on this side";}}
  /** Lens choice: widest back lens (smallest focal length) for surround +
   *  front lens, only if a concurrent set allows both. Returns {backId,frontId}
   *  with frontId null when dual is not possible. */
  public static String[] chooseLenses(List<String[]> cams,
      Set<Set<String>> concurrentSets){
    // cams entries: {id, facing("back"/"front"), focalMm}
    String widestBack=null,mainBack=null,front=null;
    float widestFocal=Float.MAX_VALUE,mainFocal=0;
    for(String[] c:cams){
      float f;try{f=Float.parseFloat(c[2]);}catch(Exception e){f=4f;}
      if(c[1].equals("back")){
        if(f<widestFocal){widestFocal=f;widestBack=c[0];}
        if(f>mainFocal){mainFocal=f;mainBack=c[0];}
      }else if(c[1].equals("front")&&front==null)front=c[0];}
    String back=widestBack!=null?widestBack:mainBack;
    if(back!=null&&front!=null
        &&BatteryLogic.concurrentSupported(concurrentSets,back,front))
      return new String[]{back,front};
    if(mainBack!=null&&front!=null
        &&BatteryLogic.concurrentSupported(concurrentSets,mainBack,front))
      return new String[]{mainBack,front};
    return new String[]{mainBack!=null?mainBack:back,null};}
  public static boolean isWide(float focalMm){return focalMm>0&&focalMm<2.6f;}
}
