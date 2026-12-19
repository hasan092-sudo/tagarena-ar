package com.shahriar.tagarena;

/** v2.4 dual-camera + battery engineering (pure Java, JVM-tested).
 *  Back camera = room/opponent view + stream. Front camera = player view
 *  (PiP + stream so opponent sees him). Both only during a match, with
 *  consent/indicators/off switch. Adaptive quality keeps drain low:
 *  start LOW, step up only on good battery/thermal/network, step down
 *  automatically on low battery or heat, with a notice. */
public final class BatteryLogic {
  public enum Quality{LOW,MED,HIGH}
  public enum Picker{AUTO,SAVER,BALANCED,MAX}
  public static int width(Quality q){return q==Quality.HIGH?1280:q==Quality.MED?960:640;}
  public static int height(Quality q){return q==Quality.HIGH?720:q==Quality.MED?540:360;}
  public static int fps(Quality q){return q==Quality.HIGH?30:q==Quality.MED?24:15;}
  public static int maxBitrateKbps(Quality q){return q==Quality.HIGH?1800:q==Quality.MED?900:400;}
  public static String label(Quality q){
    return q.name()+" "+width(q)+"x"+height(q)+"@"+fps(q);}
  /** Target quality from picker + battery% + thermal(0 none..6 shutdown) + charging. */
  public static Quality target(Picker picker,int batteryPct,int thermal,boolean charging){
    if(picker==Picker.SAVER)return Quality.LOW;
    Quality cap=picker==Picker.MAX?Quality.HIGH:picker==Picker.BALANCED?Quality.MED:Quality.HIGH;
    if(thermal>=3)return Quality.LOW;                 // moderate heat or worse
    if(!charging&&batteryPct<=15)return Quality.LOW;  // critical battery
    if(!charging&&batteryPct<=30)return cap==Quality.HIGH?Quality.MED:cap;
    if(thermal==2)return cap==Quality.HIGH?Quality.MED:cap; // light heat
    if(picker==Picker.AUTO&&!charging&&batteryPct<=55)return Quality.MED;
    return cap;}
  /** Step toward target one level at a time (no flapping). */
  public static Quality step(Quality cur,Quality target){
    if(cur==target)return cur;
    if(target.ordinal()>cur.ordinal())return Quality.values()[cur.ordinal()+1];
    return Quality.values()[cur.ordinal()-1];}
  public static boolean steppedDown(Quality before,Quality after){
    return after.ordinal()<before.ordinal();}
  public static String stepDownNotice(Quality q,int batteryPct,int thermal){
    return "Quality lowered to "+label(q)+" to save battery"
      +(thermal>=2?" (phone warm)":" (battery "+batteryPct+"%)")+".";}
  /** Concurrent front+back supported only if a reported set contains both ids. */
  public static boolean concurrentSupported(java.util.Set<java.util.Set<String>> sets,
      String backId,String frontId){
    if(sets==null||backId==null||frontId==null||backId.equals(frontId))return false;
    for(java.util.Set<String> s:sets)
      if(s!=null&&s.contains(backId)&&s.contains(frontId))return true;
    return false;}
  public static final String BATTERY_NOTE=
    "Battery: streams run only in-match, hardware-encoded, adaptive quality. "
    +"Dual camera + video still use more battery than hologram mode — "
    +"CAMERA OFF / SAVER quality drains least.";
}
