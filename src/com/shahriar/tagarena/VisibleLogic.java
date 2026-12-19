package com.shahriar.tagarena;
import java.util.*;

/** v2.5 VISIBLE ACTIONS + completeness extras (pure Java, JVM-tested).
 *  Shahriar: shield taken, grenade thrown, who holds what and shoots with
 *  what — EVERYTHING must be visible to both players. This module holds the
 *  shared math/encodings: extended STATE sync (weapon/reload/crouch/peek/
 *  decoy/shield), grenade arc+bounce, shield bubble decay, emotes, killcam
 *  snapshot ring, local match history, achievements. */
public final class VisibleLogic {
  // ---- extended player state sync (backward compatible: extra fields) ----
  public static final class RemoteState{
    public float dodgeX,dodgeY,hp,armor,shieldHp;
    public boolean cover,crouch,peek,decoy,reloading;
    public int weaponIdx=-1;}
  public static String encodeState(float dx,float dy,float hp,float armor,
      float shieldHp,boolean cover,boolean crouch,int weaponIdx,
      boolean reloading,boolean peek,boolean decoy){
    return "STATE|"+dx+"|"+dy+"|"+hp+"|"+armor+"|"+shieldHp+"|"+(cover?1:0)
      +"|"+(crouch?1:0)+"|"+weaponIdx+"|"+(reloading?1:0)+"|"+(peek?1:0)
      +"|"+(decoy?1:0);}
  public static RemoteState parseState(String[] p){
    if(p==null||p.length<5||!p[0].equals("STATE"))return null;
    try{RemoteState r=new RemoteState();
      r.dodgeX=Float.parseFloat(p[1]);r.dodgeY=Float.parseFloat(p[2]);
      r.hp=Float.parseFloat(p[3]);r.armor=Float.parseFloat(p[4]);
      if(p.length>5)r.shieldHp=Float.parseFloat(p[5]);
      if(p.length>6)r.cover=p[6].equals("1");
      if(p.length>7)r.crouch=p[7].equals("1");
      if(p.length>8)r.weaponIdx=Integer.parseInt(p[8]);
      if(p.length>9)r.reloading=p[9].equals("1");
      if(p.length>10)r.peek=p[10].equals("1");
      if(p.length>11)r.decoy=p[11].equals("1");
      return r;}catch(Exception e){return null;}}
  public static boolean validWeaponIdx(int idx,int count){return idx>=0&&idx<count;}
  // ---- grenade arc: parabola + one visible bounce before detonation ----
  /** Height fraction 0..1 along flight k=0..1 (arc up, bounce at k=0.8). */
  public static float grenadeArc(float k){
    k=clamp(k,0f,1f);
    if(k<0.8f){float t=k/0.8f;return 4f*t*(1f-t);}        // main arc, peak mid
    float t=(k-0.8f)/0.2f;return 0.35f*4f*t*(1f-t);}       // small bounce
  public static boolean grenadeBounced(float k){return k>=0.8f;}
  // ---- shield bubble: visible HP fraction + decay pulse ----
  public static float shieldFrac(float hp,float maxHp){
    return maxHp<=0?0:clamp(hp/maxHp,0f,1f);}
  public static int shieldAlpha(float hp,float maxHp,long nowMs){
    float f=shieldFrac(hp,maxHp);if(f<=0)return 0;
    float pulse=0.75f+0.25f*(float)Math.sin(nowMs/180.0);
    return (int)(40+120*f*pulse);} // always clearly visible while up
  // ---- emotes / quick signals (synced, shown above the player) ----
  public static final String[] EMOTES={"GG!","Nice shot!","Come on!","Watch out!",
    "Need ammo!","Rematch?","★","⚡"};
  public static String emoteText(int idx){
    return EMOTES[Math.max(0,Math.min(EMOTES.length-1,idx))];}
  // ---- killcam: ring of snapshots, replayed on the result screen ----
  public static final class Snap{
    public long at;public float aimX,aimY,myHp;
    public float[] tx,ty,thp;public int weaponIdx;public String killer="";
    Snap(long at,float ax,float ay,float hp,float[] x,float[] y,float[] h,int w){
      this.at=at;aimX=ax;aimY=ay;myHp=hp;tx=x;ty=y;thp=h;weaponIdx=w;}}
  public static final class Killcam{
    public static final int MAX=40; // ~4s at 10Hz
    public final List<Snap> snaps=new ArrayList<Snap>();
    public String killerName="",killerWeapon="";
    public void record(long now,float ax,float ay,float myHp,
        float[] tx,float[] ty,float[] thp,int weaponIdx){
      snaps.add(new Snap(now,ax,ay,myHp,tx.clone(),ty.clone(),thp.clone(),weaponIdx));
      while(snaps.size()>MAX)snaps.remove(0);}
    public void markKill(String killer,String weapon){
      killerName=killer==null?"":killer;killerWeapon=weapon==null?"":weapon;}
    public boolean hasReplay(){return snaps.size()>=5;}
    /** Snapshot for replay progress 0..1 (loops). */
    public Snap at(float progress){
      if(snaps.isEmpty())return null;
      float p=progress-(float)Math.floor(progress);
      int i=Math.min(snaps.size()-1,(int)(p*snaps.size()));
      return snaps.get(i);}
    public void clear(){snaps.clear();killerName="";killerWeapon="";}}
  // ---- local match history (phone only, no database) ----
  public static final int HISTORY_MAX=10;
  public static String historyEntry(boolean won,int tags,int deaths,String mode,
      String opponent,long atMs){
    String opp=(opponent==null?"":opponent).replace("|"," ").replace(";"," ");
    return (won?"W":"L")+"|"+tags+"|"+deaths+"|"+mode+"|"+opp+"|"+atMs;}
  public static String addHistory(String stored,String entry){
    List<String> list=parseHistory(stored);
    list.add(0,entry);
    while(list.size()>HISTORY_MAX)list.remove(list.size()-1);
    StringBuilder sb=new StringBuilder();
    for(String e:list){if(sb.length()>0)sb.append(";");sb.append(e);}
    return sb.toString();}
  public static List<String> parseHistory(String stored){
    List<String> out=new ArrayList<String>();
    if(stored==null||stored.length()==0)return out;
    for(String e:stored.split(";"))if(e.split("\\|").length>=6)out.add(e);
    return out;}
  public static String historyLine(String entry){
    String[] p=entry.split("\\|",6);if(p.length<6)return entry;
    return (p[0].equals("W")?"WIN ":"LOSS")+"  "+p[1]+" tags / "+p[2]+" deaths  •  "
      +p[3]+(p[4].length()>0?" vs "+p[4]:"");}
  // ---- achievements (local stats, honest thresholds) ----
  public static List<String> achievements(int matches,int wins,int tags,
      int bestStreak,int shots,int hits){
    List<String> out=new ArrayList<String>();
    if(matches>=1)out.add("First Match");
    if(wins>=1)out.add("First Win");
    if(wins>=10)out.add("10 Wins");
    if(tags>=50)out.add("50 Tags");
    if(tags>=200)out.add("200 Tags");
    if(bestStreak>=3)out.add("Streak x3");
    if(bestStreak>=7)out.add("Streak x7");
    if(shots>=100&&hits*2>=shots)out.add("Sharpshooter 50%+");
    return out;}
  static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
}
