package com.shahriar.tagarena;
import java.util.*;

/** v2.4 lobby state machine (pure Java, JVM-tested).
 *  Honest architecture: the relay/direct transport is 1 human vs 1 human, so the
 *  selectable match size 2/4/6/8 is TOTAL combatants — extra slots are filled by
 *  host-simulated bots when bot-fill is ON. The selector is never dead: in practice
 *  it sets bot count, online it sets bot-fill count. More online humans is roadmap. */
public final class MatchLobby {
  public static final int[] SIZES={2,4,6,8};
  public static final int MAX_HUMANS=2;
  public enum Phase{WAITING,READY,STARTED}
  public int size=2; public boolean botFill=true,autoStart=false;
  public boolean guestJoined=false,guestReady=false,hostReady=true;
  public Phase phase=Phase.WAITING;
  public static boolean validSize(int s){for(int v:SIZES)if(v==s)return true;return false;}
  public static int clampSize(int s){int best=2,bd=99;for(int v:SIZES){int d=Math.abs(v-s);if(d<bd){bd=d;best=v;}}return best;}
  public void setSize(int s){size=clampSize(s);}
  /** Enemy bots added on top of the human opponent (online) — 0 when bot-fill off. */
  public int enemyBots(){return botFill?Math.max(0,size-MAX_HUMANS):0;}
  /** Practice bots for the selected total size (you + bots). */
  public int practiceBots(){return Math.max(1,size-1);}
  /** Ally bots on your team (visual/support) so teams read size/2 vs size/2 online. */
  public int allyBots(){return botFill?Math.max(0,size/2-1):0;}
  public int totalCombatants(boolean practice){
    return practice?1+practiceBots():MAX_HUMANS+enemyBots();}
  public void guestJoin(){guestJoined=true;guestReady=false;phase=Phase.WAITING;}
  public void guestLeave(){guestJoined=false;guestReady=false;phase=Phase.WAITING;}
  public void setGuestReady(boolean r){if(guestJoined){guestReady=r;phase=r?Phase.READY:Phase.WAITING;}}
  /** Host may start online only when the guest has joined AND readied.
   *  Joining alone never starts (autoStart still waits for ready). */
  public boolean canStartOnline(){return guestJoined&&guestReady&&phase!=Phase.STARTED;}
  public boolean shouldAutoStart(){return autoStart&&canStartOnline();}
  public boolean start(){if(!canStartOnline())return false;phase=Phase.STARTED;return true;}
  public boolean startPractice(){phase=Phase.STARTED;return true;}
  /** Rematch returns to lobby: ready flags reset, settings kept. */
  public void backToLobby(){phase=Phase.WAITING;guestReady=false;hostReady=true;}
  public List<String> blueTeam(String you,String allyPrefix){
    List<String> t=new ArrayList<String>();t.add(you+" (You)");
    for(int i=0;i<allyBots();i++)t.add(allyPrefix+" "+(i+1)+" (Bot)");
    return t;}
  public List<String> redTeam(String opponent,String enemyPrefix){
    List<String> t=new ArrayList<String>();t.add(opponent);
    for(int i=0;i<enemyBots();i++)t.add(enemyPrefix+" "+(i+1)+" (Bot)");
    return t;}
  /** Wire format: LOBBY|size|botFill|autoStart|matchType|dmTimeIdx */
  public String encode(String matchType,int dmTimeIdx){
    return "LOBBY|"+size+"|"+(botFill?1:0)+"|"+(autoStart?1:0)+"|"+matchType+"|"+dmTimeIdx;}
  public int[] applyRemote(String msg,String[] typeOut){
    try{String[] p=msg.split("\\|");
      if(p.length<6||!p[0].equals("LOBBY"))return null;
      setSize(Integer.parseInt(p[1]));botFill=p[2].equals("1");autoStart=p[3].equals("1");
      if(typeOut!=null&&typeOut.length>0)typeOut[0]=p[4];
      return new int[]{size,Integer.parseInt(p[5])};
    }catch(Exception e){return null;}}
}
