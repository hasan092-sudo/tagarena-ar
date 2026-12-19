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
  // Cover/crouch reduction: NEVER immunity, NEVER blocks the owner's own fire (v2 fix).
  public static float coverReduction(boolean inCover,boolean peeking,boolean crouch,boolean shield){
    float r=0; if(crouch)r=Math.max(r,0.25f);
    if(inCover)r=Math.max(r,peeking?0.30f:0.55f);
    if(shield)r=Math.max(r,0.85f); // legacy callers: front shield, see ShieldState
    return Math.min(0.85f,r);}
  public static boolean ownFireBlocked(boolean inCover,boolean shieldUp){return false;} // v2: always can shoot out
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
    return w!=null&&(w.category.equals("LAUNCHERS")||w.category.equals("SNIPERS")
      ||w.id.equals("railgun")||w.id.equals("gravity_gun")||w.id.equals("musket")
      ||w.id.equals("hand_cannon")||w.id.equals("blunderbuss"));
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
    if(isSpecialAmmo(w))return Math.max(2,w.mag*2);
    int total=mag+reserve;
    if(total<w.mag)return w.mag*3;
    if(reserve<w.mag)return w.mag;
    return Math.max(1,w.mag);
  }
  public static final long EMERGENCY_AMMO_MS=4000L;
  public static boolean emergencyAmmoDue(Weapons.W w,int mag,int reserve,long lastRefillAt,long now){
    return isBasicAmmo(w)&&ammoEmpty(w,mag,reserve)&&(lastRefillAt<=0||now-lastRefillAt>=EMERGENCY_AMMO_MS);
  }
  public static int emergencyAmmoGrant(Weapons.W w){
    return isBasicAmmo(w)?w.mag:0;
  }
  public static long scanCooldownMs(Weapons.W w,int mag,int reserve){
    if(ammoEmpty(w,mag,reserve))return 1200L;
    if(ammoLow(w,mag,reserve))return 2500L;
    return 6000L;
  }

  // ---------- v2 Aim: gyro OFF means exactly zero sensor aim; assist never moves crosshair ----------
  public static final class AimState{
    public boolean gyroOn=false; public float gyroX=0f,gyroY=0f,crossX=0.5f,crossY=0.46f;
    public void setGyro(boolean on){gyroOn=on;if(!on){gyroX=0f;gyroY=0f;}}
    public void onGyroSample(float gx,float gy,float sensitivity){
      if(!gyroOn){gyroX=0f;gyroY=0f;return;}
      gyroX=clamp(gyroX-gy*0.004f*sensitivity,-0.25f,0.25f);
      gyroY=clamp(gyroY-gx*0.004f*sensitivity,-0.20f,0.20f);}
    public float aimX(){return clamp(crossX+(gyroOn?gyroX:0f),0.02f,0.98f);}
    public float aimY(){return clamp(crossY+(gyroOn?gyroY:0f),0.05f,0.95f);}
    /** Aim assist is fire-time magnetism only; it must never move the crosshair by itself. */
    public float assistRadius(int assistLevel){return assistLevel<=0?0f:assistLevel==1?0.045f:0.075f;}
  }
  // ---------- v2 Hitbox: one geometry for drawing AND hit tests, aspect-correct ----------
  /** Drawn enemy half-extents in U units (U=min(W,H)/100). Hitbox = drawn * HITBOX_PAD. */
  public static final float ENEMY_HALF_W_U=10.5f,ENEMY_HALF_H_U=24f,HEAD_R_U=5.2f,HITBOX_PAD=1.30f;
  public static float targetScale(float depthM,float zoom){
    return clamp(16f/Math.max(4f,depthM),0.55f,1.7f)*(zoom>1f?1f+(zoom-1f)*0.35f:1f)*0.9f+0.1f;}
  /** returns {halfW,halfH,headCentreDy,headRx,headRy} in normalized screen fractions. */
  public static float[] hitbox(float depthM,float aspect,float zoom){
    float sc=targetScale(depthM,zoom),a=Math.max(0.5f,aspect);
    float hw=ENEMY_HALF_W_U*sc*HITBOX_PAD/(100f*a),hh=ENEMY_HALF_H_U*sc*HITBOX_PAD/100f;
    float headDy=-ENEMY_HALF_H_U*sc*0.62f/100f;
    float hrx=HEAD_R_U*sc*HITBOX_PAD/(100f*a),hry=HEAD_R_U*sc*HITBOX_PAD/100f;
    return new float[]{hw,hh,headDy,hrx,hry};}
  /** 0=miss,1=body,2=head. Assist widens the box at fire time only. */
  public static int hitTest(float nx,float ny,float tx,float ty,float depthM,float aspect,float zoom,float assistRadius){
    float[] b=hitbox(depthM,aspect,zoom);float a=Math.max(0.5f,aspect);
    float dx=nx-tx,dy=ny-ty;
    float hdx=dx/(b[3]+assistRadius/a),hdy=(dy-b[2])/(b[4]+assistRadius);
    if(hdx*hdx+hdy*hdy<=1f)return 2;
    if(Math.abs(dx)<=b[0]+assistRadius/a&&dy<=b[1]+assistRadius&&dy>=-(b[1]*0.68f+assistRadius))return 1;
    return 0;}
  // ---------- v2 Shield: front-only, has HP, owner always shoots out ----------
  public static final class ShieldState{
    public static final float MAX_HP=320f,FRONT_REDUCTION=0.85f;
    public float hp=0f; public long untilMs=0L;
    public void deploy(long now,long durationMs){hp=MAX_HP;untilMs=now+durationMs;}
    public boolean up(long now){return hp>0&&now<untilMs;}
    /** attackerNx: where the shot comes from (0..1 screen x of attacker). Front = centre band. */
    public static boolean isFrontal(float attackerNx){return Math.abs(attackerNx-0.5f)<=0.38f;}
    /** Apply incoming damage; returns damage that gets through. Flank/rear bypasses shield. */
    public float absorb(float dmg,float attackerNx,long now){
      if(!up(now)||!isFrontal(attackerNx))return dmg;
      float blocked=Math.min(hp,dmg*FRONT_REDUCTION);hp-=blocked;
      return dmg-blocked;}
    public void reset(){hp=0f;untilMs=0L;}
  }
  // ---------- v2 Match rules: long deathmatch, kill refill, duel instant reset ----------
  public static final int[] DM_MINUTES={5,10,15,0}; // 0 = unlimited
  public static int dmMinutes(int idx){return DM_MINUTES[Math.max(0,Math.min(DM_MINUTES.length-1,idx))];}
  public static String dmLabel(int idx){int m=dmMinutes(idx);return m==0?"Unlimited":m+" min";}
  public static boolean dmTimeUp(int minutesIdx,long startMs,long now){
    int m=dmMinutes(minutesIdx);return m>0&&startMs>0&&now-startMs>=m*60000L;}
  public static long dmRemainingMs(int minutesIdx,long startMs,long now){
    int m=dmMinutes(minutesIdx);if(m==0||startMs<=0)return -1L;
    return Math.max(0L,m*60000L-(now-startMs));}
  public static String clockLabel(long ms){if(ms<0)return "--:--";
    long s=(ms+999)/1000;return (s/60)+":"+String.format(Locale.US,"%02d",s%60);}
  /** Full ammo for every weapon (kill refill for BOTH players / duel reset). */
  public static void refillAllAmmo(int[] mag,int[] reserve){
    for(int i=0;i<Weapons.ALL.size()&&i<mag.length;i++){mag[i]=Weapons.ALL.get(i).mag;reserve[i]=Weapons.ALL.get(i).reserve;}}
  public static boolean isFullAmmo(int[] mag,int[] reserve){
    for(int i=0;i<Weapons.ALL.size()&&i<mag.length;i++)
      if(mag[i]!=Weapons.ALL.get(i).mag||reserve[i]!=Weapons.ALL.get(i).reserve)return false;
    return true;}
  // ---------- v2 Message de-duplication (direct + relay must never double-apply) ----------
  public static final class MsgDedup{
    private final LinkedHashSet<String> seen=new LinkedHashSet<String>();
    private final int cap; public MsgDedup(int cap){this.cap=Math.max(16,cap);}
    /** true if this id is new (apply it), false if duplicate (drop it). */
    public synchronized boolean accept(String id){
      if(id==null||id.length()==0)return true;
      if(seen.contains(id))return false;
      seen.add(id);
      while(seen.size()>cap){Iterator<String> it=seen.iterator();it.next();it.remove();}
      return true;}
    public synchronized int size(){return seen.size();}
  }
  public static String relayTopic(String roomCode,String role){
    return "tagarena/"+roomCode.trim().toUpperCase(Locale.US)+"/relay/"+role;}
  public static String signalTopic(String roomCode,String role){
    return "tagarena/"+roomCode.trim().toUpperCase(Locale.US)+"/"+role;}
  public static int clampIdx(int i,int n){return n<=0?0:Math.max(0,Math.min(n-1,i));}
  static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
}
