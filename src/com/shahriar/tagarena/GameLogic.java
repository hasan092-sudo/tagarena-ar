package com.shahriar.tagarena;
import java.util.*;
public final class GameLogic {
  public static final int MAX_HP=500, MAX_ARMOR=200;
  // Damage after range falloff + headshot. dist in metres (avatar depth).
  public static float damage(Weapons.W w,float distM,boolean head){
    float d=w.dmg;
    if(distM>w.falloff){ float t=Math.min(1f,(distM-w.falloff)/Math.max(1f,w.range-w.falloff)); d*= (1f-0.55f*t); }
    if(distM>w.range) d*=0.25f;
    if(head) d*=w.headMult;
    return d;
  }
  public static float splashDamage(Weapons.W w,float pxFromCentre){
    if(w.splash<=0||pxFromCentre>w.splash) return 0;
    return w.dmg*(1f-0.7f*(pxFromCentre/w.splash));
  }
  // Armor absorbs 60% until depleted. Returns {hpDamage, armorLeft}
  public static float[] applyArmor(float dmg,float armor){
    float absorbed=Math.min(armor,dmg*0.6f);
    return new float[]{dmg-absorbed,armor-absorbed};
  }
  public static int shotsToKill(Weapons.W w,float hp,float distM,boolean head){
    float per=damage(w,distM,head)*w.pellets; if(per<=0)return 999;
    return (int)Math.ceil(hp/per);
  }
  public static float ttkSeconds(Weapons.W w,float hp,float distM,boolean head){
    int s=shotsToKill(w,hp,distM,head); float interval=60f/w.rpm;
    float reloads=(s-1)/Math.max(1,w.mag);
    return (s-1)*interval + reloads*w.reloadSec;
  }
  // Reload: returns {newMag,newReserve}
  public static int[] reload(int mag,int reserve,int magSize){
    int need=magSize-mag; int take=Math.min(need,reserve);
    return new int[]{mag+take,reserve-take};
  }
  public static boolean roundWinner(int winsA,int winsB,int winsNeeded){return winsA>=winsNeeded||winsB>=winsNeeded;}
  public static int matchWinner(int winsA,int winsB,int winsNeeded){ // -1 none,0 A,1 B
    if(winsA>=winsNeeded)return 0; if(winsB>=winsNeeded)return 1; return -1;
  }
  private static final String CODE_CHARS="ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // no I,L,O,0,1
  public static String roomCode(Random r){StringBuilder b=new StringBuilder();for(int i=0;i<6;i++)b.append(CODE_CHARS.charAt(r.nextInt(CODE_CHARS.length())));return b.toString();}
  public static boolean validRoomCode(String c){
    if(c==null)return false; c=c.trim().toUpperCase(Locale.US);
    if(c.length()!=6)return false;
    for(char ch:c.toCharArray()) if(CODE_CHARS.indexOf(ch)<0)return false;
    return true;
  }
  public enum Pickup{AMMO,MISSILE,MEDKIT,ARMOR,GRENADE}
  public static Pickup pickupFor(Random r,float hpFrac,boolean lowAmmo){
    float x=r.nextFloat();
    if(hpFrac<0.45f&&x<0.40f)return Pickup.MEDKIT;
    if(lowAmmo&&x<0.55f)return Pickup.AMMO;
    if(x<0.45f)return Pickup.AMMO; if(x<0.62f)return Pickup.ARMOR;
    if(x<0.78f)return Pickup.GRENADE; if(x<0.90f)return Pickup.MEDKIT; return Pickup.MISSILE;
  }
  // Manual invite code: base64url of "TA1|code|ip|port|name" — no server, share via any app.
  public static String inviteEncode(String code,String ip,int port,String name){
    String raw="TA1|"+code+"|"+ip+"|"+port+"|"+name.replace("|"," ");
    return "TAGARENA-"+Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }
  public static String[] inviteDecode(String s){
    try{ s=s.trim(); int i=s.indexOf("TAGARENA-"); if(i<0)return null; s=s.substring(i+9).split("\\s")[0];
      String raw=new String(Base64.getUrlDecoder().decode(s),java.nio.charset.StandardCharsets.UTF_8);
      String[] p=raw.split("\\|",5); if(p.length<4||!p[0].equals("TA1"))return null; return p;
    }catch(Exception e){return null;}
  }
  // Cover damage reduction 0..0.85 (max of sources, not stacked)
  public static float coverReduction(boolean inCover,boolean peeking,boolean crouch,boolean shield){
    float r=0; if(crouch)r=Math.max(r,0.30f);
    if(inCover)r=Math.max(r,peeking?0.35f:0.70f);
    if(shield)r=Math.max(r,0.80f);
    return Math.min(0.85f,r);}
  public static String killstreakReward(int streak){ // "" none
    if(streak==3)return "UAV"; if(streak==5)return "SHIELD"; if(streak==7)return "MISSILE_RAIN"; return "";}
  public static float perkReloadFactor(String perk){return "fast_reload".equals(perk)?0.7f:1f;}

  // ---------- Effects lifecycle (v1.1 shake/vibration regression fix) ----------
  /** Single owner for shake/heartbeat/vibration state. Anything that is not active,
   *  unpaused gameplay must call stopAll() so no effect can leak into menus/results. */
  public static final class EffectsState{
    public float trauma=0f,recoil=0f,lowHpPulse=0f;
    public long heartbeatAt=0L;
    public boolean vibrationActive=false;
    public String lastStopReason="";
    public void addTrauma(float amount){trauma=clamp(trauma+Math.max(0f,amount),0f,1f);}
    public void tick(float dt,boolean activeGameplay){
      if(!activeGameplay){stopAll("inactive");return;}
      trauma=Math.max(0f,trauma-Math.max(0f,dt)*1.8f);
      recoil=Math.max(0f,recoil-Math.max(0f,dt)*6f);
      if(trauma<0.001f)trauma=0f;
      if(recoil<0.001f)recoil=0f;
    }
    public void stopAll(String reason){
      trauma=0f;recoil=0f;lowHpPulse=0f;heartbeatAt=0L;vibrationActive=false;
      lastStopReason=reason==null?"":reason;
    }
    public boolean isZero(){return trauma==0f&&recoil==0f&&lowHpPulse==0f&&heartbeatAt==0L&&!vibrationActive;}
    public float shakeAmount(boolean shakeOn,boolean activeGameplay){
      return (shakeOn&&activeGameplay)?trauma*trauma:0f;
    }
  }

  // ---------- Ammo economy (v1.1: basic ammo can never dead-end) ----------
  public static boolean isSpecialAmmo(Weapons.W w){
    return w!=null&&(w.id.equals("missile")||w.id.equals("grenade")||w.id.equals("railgun")||w.id.equals("sniper"));
  }
  public static boolean isBasicAmmo(Weapons.W w){return w!=null&&w.kind!=Weapons.Kind.MELEE&&!isSpecialAmmo(w);}
  public static boolean ammoLow(Weapons.W w,int mag,int reserve){
    return w!=null&&w.kind!=Weapons.Kind.MELEE&&(mag+reserve)<w.mag;
  }
  public static boolean ammoEmpty(Weapons.W w,int mag,int reserve){
    return w!=null&&w.kind!=Weapons.Kind.MELEE&&mag+reserve<=0;
  }
  /** Scan-floor result with guarantees, not pure chance:
   *  empty basic/special weapon -> ammo; low basic ammo -> ammo; only then low-HP medkit/random. */
  public static Pickup scanPickup(Random r,float hpFrac,Weapons.W current,int mag,int reserve){
    if(current!=null&&current.kind!=Weapons.Kind.MELEE){
      if(ammoEmpty(current,mag,reserve))return current.id.equals("missile")?Pickup.MISSILE:Pickup.AMMO;
      if(isBasicAmmo(current)&&ammoLow(current,mag,reserve))return Pickup.AMMO;
      if(isSpecialAmmo(current)&&reserve<=0&&mag<=Math.max(1,current.mag/2))
        return current.id.equals("missile")?Pickup.MISSILE:Pickup.AMMO;
    }
    if(hpFrac<0.34f)return Pickup.MEDKIT;
    return pickupFor(r,hpFrac,false);
  }
  /** Reserve granted by an ammo crate. Basic weapons get at least two magazines when low;
   *  special weapons stay scarce but always obtainable. */
  public static int ammoGrant(Weapons.W w,int mag,int reserve){
    if(w==null||w.kind==Weapons.Kind.MELEE)return 0;
    if(w.id.equals("missile"))return 2;
    if(w.id.equals("grenade")||w.id.equals("railgun"))return 2;
    if(w.id.equals("sniper"))return 5;
    int total=mag+reserve;
    if(total<w.mag)return w.mag*2;
    if(reserve<w.mag)return w.mag;
    return Math.max(1,w.mag/2);
  }
  public static final long EMERGENCY_AMMO_MS=4000L;
  public static boolean emergencyAmmoDue(Weapons.W w,int mag,int reserve,long lastRefillAt,long now){
    return isBasicAmmo(w)&&ammoEmpty(w,mag,reserve)&&(lastRefillAt<=0||now-lastRefillAt>=EMERGENCY_AMMO_MS);
  }
  public static int emergencyAmmoGrant(Weapons.W w){
    return isBasicAmmo(w)?Math.max(1,(w.mag+1)/2):0;
  }
  public static long scanCooldownMs(Weapons.W w,int mag,int reserve){
    if(ammoEmpty(w,mag,reserve))return 1200L;
    if(ammoLow(w,mag,reserve))return 2500L;
    return 6000L;
  }
  public static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
}
