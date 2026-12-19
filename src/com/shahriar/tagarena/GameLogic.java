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
  public static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
}
