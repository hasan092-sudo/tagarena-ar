package com.shahriar.tagarena;

/** v2.5 REALISTIC ANIMATION state machines (pure Java, JVM-tested).
 *  Reload/switch/throw/shield/hit/death/victory animations per weapon family,
 *  timed to the REAL reload duration (animation progress = reload progress;
 *  switching weapon cancels reload — clear interrupt rule, ammo unchanged).
 *  Smooth easing everywhere; sound stages fire at stage boundaries. */
public final class AnimLogic {
  public enum Family{MAGAZINE,BOLT,LEVER,PUMP,CYLINDER,BOW,LAUNCHER,MELEE,BELT,ENERGY}
  /** Reload family for a weapon id/category/kind. */
  public static Family family(String id,String category,String kind){
    String s=id==null?"":id;
    if(kind!=null&&kind.equals("MELEE"))return Family.MELEE;
    if(s.contains("revolver")||s.contains("pepperbox"))return Family.CYLINDER;
    if(s.contains("bolt")||s.contains("musket")||s.contains("flintlock")
        ||s.contains("blunderbuss")||s.contains("hand_cannon")
        ||s.contains("anti_materiel"))return Family.BOLT;
    if(s.contains("lever"))return Family.LEVER;
    if(s.contains("pump")||s.contains("sawed_off")||s.contains("double_barrel"))
      return Family.PUMP;
    if(s.contains("bow")||s.contains("crossbow")||s.contains("slingshot")
        ||s.contains("blowgun")||s.contains("atlatl"))return Family.BOW;
    if(category!=null&&category.equals("LAUNCHERS"))return Family.LAUNCHER;
    if(category!=null&&(category.equals("HEAVY")||s.contains("minigun")
        ||s.contains("gatling")))return Family.BELT;
    if(category!=null&&category.equals("FUTURE"))return Family.ENERGY;
    if(category!=null&&category.equals("THROWABLES"))return Family.MAGAZINE;
    return Family.MAGAZINE;}
  public static float easeInOut(float t){t=clamp(t,0,1);
    return t<0.5f?2*t*t:1-(float)Math.pow(-2*t+2,2)/2;}
  public static float easeOut(float t){t=clamp(t,0,1);return 1-(1-t)*(1-t)*(1-t);}
  /** Reload stage 0..3 for progress 0..1 (out / swap / in / ready). */
  public static int reloadStage(float progress){
    if(progress>=1f)return 3;
    if(progress<0.30f)return 0;
    if(progress<0.62f)return 1;
    if(progress<0.88f)return 2;
    return 3;}
  public static String reloadStageName(Family f,int stage){
    switch(f){
      case CYLINDER:return new String[]{"Cylinder out","Eject + load","Cylinder in","Ready"}[stage];
      case BOLT:return new String[]{"Bolt up","Bolt back + load","Bolt forward","Ready"}[stage];
      case LEVER:return new String[]{"Lever down","Load","Lever up","Ready"}[stage];
      case PUMP:return new String[]{"Pump back","Load shells","Pump forward","Ready"}[stage];
      case BOW:return new String[]{"Nock arrow","Draw","Anchor","Ready"}[stage];
      case LAUNCHER:return new String[]{"Open breech","Load round","Close breech","Ready"}[stage];
      case BELT:return new String[]{"Cover open","Belt in","Cover close","Ready"}[stage];
      case ENERGY:return new String[]{"Cell out","Cell swap","Cell in","Charged"}[stage];
      case MELEE:return new String[]{"Grip","Swing","Recover","Ready"}[stage];
      default:return new String[]{"Magazine out","Magazine swap","Magazine in","Ready"}[stage];}}
  /** Viewmodel pose for reload: {dropY 0..1, tiltDeg, magOut 0..1, boltBack 0..1}.
   *  Magazine visibly leaves then returns; bolt/lever/pump cycle; cylinder
   *  swings; bow draws; launcher breech opens — all from real progress. */
  public static float[] reloadPose(Family f,float progress){
    float p=clamp(progress,0,1);
    float drop=(float)Math.sin(Math.min(1f,p*1.15f)*Math.PI); // down then back up
    float tilt=-22f*drop;
    float magOut=0,bolt=0;
    switch(f){
      case MAGAZINE: case ENERGY:
        magOut=p<0.30f?easeOut(p/0.30f):p<0.62f?1f:1f-easeInOut((p-0.62f)/0.26f);
        break;
      case PUMP: // each shell visibly pushed past the lifter, one pulse per shell
        bolt=p<0.16f?easeOut(p/0.16f):p>0.78f?1f-easeInOut((p-0.78f)/0.14f):1f;
        magOut=(p>0.16f&&p<0.78f)?0.5f+0.5f*(float)Math.sin((p-0.16f)/0.62f*Math.PI*10f):bolt*0.4f;
        break;
      case BOLT: case LEVER:
        bolt=p<0.30f?easeOut(p/0.30f):p<0.62f?1f:1f-easeInOut((p-0.62f)/0.26f);
        magOut=bolt*0.4f;break;
      case CYLINDER:
        magOut=p<0.30f?easeOut(p/0.30f):p<0.75f?1f:1f-easeInOut((p-0.75f)/0.20f);
        tilt=-30f*magOut;break;
      case BOW:
        bolt=easeInOut(Math.min(1f,p/0.8f)); // draw builds
        tilt=-8f*bolt;drop=0.25f*bolt;break;
      case LAUNCHER:
        magOut=p<0.35f?easeOut(p/0.35f):p<0.70f?1f:1f-easeInOut((p-0.70f)/0.22f);
        tilt=-16f*magOut;break;
      case BELT:
        magOut=p<0.35f?easeOut(p/0.35f):p<0.72f?1f:1f-easeInOut((p-0.72f)/0.20f);
        break;
      case MELEE:
        bolt=(float)Math.sin(p*Math.PI);tilt=40f*bolt;drop=0;break;}
    return new float[]{drop,tilt,clamp(magOut,0,1),clamp(bolt,0,1)};}
  /** Sound stage boundaries crossed between two progress values (for synced
   *  click/clack sounds at mag-out, mag-in, ready). */
  public static int soundStage(float progress){
    if(progress>=0.98f)return 3;
    if(progress>=0.62f)return 2;
    if(progress>=0.30f)return 1;
    return 0;}
  /** Recoil spring: kick decays smoothly, frame-rate independent. */
  public static float recoilDecay(float recoil,float dt){
    return recoil*(float)Math.exp(-9f*Math.max(0,dt));}
  public static float recoilKick(float weaponRecoil){
    return clamp(weaponRecoil/16f,0.05f,1f);}
  /** ADS blend 0 hip -> 1 aimed (smooth, ~180ms). */
  public static float adsBlend(float cur,boolean aiming,float dt){
    float target=aiming?1f:0f;
    float k=1f-(float)Math.exp(-14f*Math.max(0,dt));
    return clamp(cur+(target-cur)*k,0,1);}
  /** Weapon switch: holster down (0..0.5) then draw up (0.5..1). */
  public static float switchDrop(float progress){
    float p=clamp(progress,0,1);
    return p<0.5f?easeInOut(p/0.5f):1f-easeInOut((p-0.5f)/0.5f);}
  public static final long SWITCH_MS=420;
  /** Grenade throw arm swing 0..1: wind back then throw forward. */
  public static float throwSwing(float progress){
    float p=clamp(progress,0,1);
    return p<0.4f?-easeOut(p/0.4f):-1f+2f*easeInOut((p-0.4f)/0.6f);}
  public static final long THROW_MS=480;
  /** Shield deploy bubble scale with overshoot settle. */
  public static float shieldDeployScale(float progress){
    float p=clamp(progress,0,1);
    float e=easeOut(p);
    return e+0.12f*(float)Math.sin(p*Math.PI)*(1f-p);}
  public static final long SHIELD_DEPLOY_MS=450;
  /** Hit flinch: quick lean that recovers. */
  public static float hitFlinch(long sinceHitMs){
    if(sinceHitMs<0||sinceHitMs>350)return 0;
    float p=sinceHitMs/350f;
    return (float)Math.sin(p*Math.PI);}
  /** Death fall: rotate/fade over 900ms. */
  public static float deathFall(long sinceDeathMs){
    if(sinceDeathMs<0)return 0;
    return easeInOut(Math.min(1f,sinceDeathMs/900f));}
  /** Victory bounce for result hero. */
  public static float victoryBounce(long sinceMs){
    if(sinceMs<0)return 0;
    float p=Math.min(1f,sinceMs/1200f);
    return (float)Math.abs(Math.sin(p*Math.PI*2.5f))*(1f-p);}
  /** Interrupt rule: switching weapon cancels reload, ammo untouched. */
  public static boolean reloadCancelledBySwitch(){return true;}
  static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
}
