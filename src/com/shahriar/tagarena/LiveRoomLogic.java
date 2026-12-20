package com.shahriar.tagarena;
import java.util.*;

/** v2.4 LIVE ROOM logic (pure Java, JVM-tested).
 *  Far Friend / Public: you see the OPPONENT's actual room live (WebRTC video),
 *  he sees yours. Streaming only inside a lobby/match both players joined, only
 *  with explicit per-match camera consent from BOTH sides, one-tap off anytime.
 *  Signalling rides the existing ephemeral relay/direct channel, chunked. */
public final class LiveRoomLogic {
  public enum State{OFF,WAITING_CONSENT,CONNECTING,LIVE,FAILED}
  public boolean myConsent=false,peerConsent=false,cameraOn=true;
  public State state=State.OFF; public String failReason="";
  /** Stream may run only in a joined lobby/match, both consented, camera on. */
  public boolean canStream(boolean inLobbyOrMatch){
    return inLobbyOrMatch&&myConsent&&peerConsent&&cameraOn;}
  /** v2.5.1: permission is a property of the SELECTED MODE, never of whether the
   *  peer has connected yet. The old guard used the connected flag, so a Friend Far
   *  host waiting in the lobby was wrongly told he was in Same Room. */
  public static boolean allowedForMode(String connectKind,boolean publicMode,boolean practice){
    if(practice||"lan".equals(connectKind))return false;
    return publicMode||"online".equals(connectKind)||"manual".equals(connectKind);}
  /** Every lobby entry path, named for regression tests. */
  public static boolean allowedForEntry(String entry){
    if(entry==null)return false;
    return entry.equals("host_friend")||entry.equals("join_friend")
      ||entry.equals("invite_friend")||entry.equals("public_host")
      ||entry.equals("public_join")||entry.equals("manual_host")
      ||entry.equals("manual_join")||entry.equals("rematch_online")
      ||entry.equals("rematch_manual")||entry.equals("rematch_public");}
  public void setMyConsent(boolean c){myConsent=c;
    if(!c)state=State.OFF;
    else if(!peerConsent)state=State.WAITING_CONSENT;}
  /** One tap toggles consent; a FAILED stream retries instead of toggling off. */
  public boolean toggleConsent(){
    if(myConsent&&state==State.FAILED){cameraOnAgain();state=peerConsent?State.CONNECTING:State.WAITING_CONSENT;return true;}
    cameraOnAgain();setMyConsent(!myConsent);return myConsent;}
  public String buttonLabel(boolean peerJoined){
    if(state==State.LIVE)return "LIVE ROOM CAMERA: LIVE \u2713";
    if(state==State.FAILED&&myConsent)return "LIVE ROOM CAMERA: FAILED \u2014 TAP RETRY";
    if(myConsent&&peerConsent)return "LIVE ROOM CAMERA: CONNECTING...";
    if(myConsent)return peerJoined?"LIVE ROOM CAMERA: ON \u2014 waiting for friend consent"
                                   :"LIVE ROOM CAMERA: ON \u2014 waiting for friend";
    return "LIVE ROOM CAMERA: OFF";}
  public void setPeerConsent(boolean c){peerConsent=c;
    if(!c&&(state==State.LIVE||state==State.CONNECTING))
      state=myConsent?State.WAITING_CONSENT:State.OFF;}
  public void cameraOff(){cameraOn=false;myConsent=false;state=State.OFF;}
  public void cameraOnAgain(){cameraOn=true;}
  public void connecting(){state=State.CONNECTING;failReason="";}
  public void live(){state=State.LIVE;failReason="";}
  public void failed(String reason){state=State.FAILED;
    failReason=reason==null||reason.length()==0?"connection failed":reason;}
  public boolean isLive(){return state==State.LIVE;}
  /** Honest fallback text — never fake a live room. */
  public String statusLine(String peerName){
    switch(state){
      case LIVE:return "LIVE: "+peerName+"'s real room";
      case CONNECTING:return "Connecting live room camera...";
      case FAILED:return "Live room failed ("+failReason+") — hologram mode. Tap MORE > LIVE ROOM to retry.";
      case WAITING_CONSENT:return "Waiting for "+peerName+" to allow live room camera.";
      default:return myConsent?"Live room camera ON (waiting for both sides)"
                               :"Live room camera OFF — hologram mode";}}
  // ---- signalling chunking (SDP is too big for one relay/UDP message) ----
  public static final int CHUNK=600;
  public static List<String> chunkMessages(String type,String base64){
    List<String> out=new ArrayList<String>();
    int total=Math.max(1,(base64.length()+CHUNK-1)/CHUNK);
    for(int i=0;i<total;i++){
      int a=i*CHUNK,b=Math.min(base64.length(),a+CHUNK);
      out.add("RTC|"+type+"|"+i+"|"+total+"|"+base64.substring(a,b));}
    return out;}
  /** Reassembler for chunked RTC messages. Returns full payload or null. */
  public static final class Reassembler{
    private String type="";private String[] parts=null;private int got=0;
    public String feed(String msg){
      try{String[] p=msg.split("\\|",5);
        if(p.length<5||!p[0].equals("RTC"))return null;
        int idx=Integer.parseInt(p[2]),total=Integer.parseInt(p[3]);
        if(total<1||total>64||idx<0||idx>=total)return null;
        if(!p[1].equals(type)||parts==null||parts.length!=total){
          type=p[1];parts=new String[total];got=0;}
        if(parts[idx]==null){parts[idx]=p[4];got++;}
        if(got<total)return null;
        StringBuilder sb=new StringBuilder();for(String s:parts)sb.append(s);
        parts=null;got=0;return type+"|"+sb.toString();
      }catch(Exception e){return null;}}
  }
  // ---- look-around pan within the overscan feed ----
  public static final float OVERSCAN=1.4f;
  public float panX=0f,panY=0f;
  public static float clampPan(float v){return Math.max(-1f,Math.min(1f,v));}
  public void dragPan(float dxFrac,float dyFrac){
    panX=clampPan(panX-dxFrac*2.2f);panY=clampPan(panY-dyFrac*2.2f);}
  public void gyroPan(float yawRate,float pitchRate,float dt){
    panX=clampPan(panX+yawRate*dt*0.9f);panY=clampPan(panY+pitchRate*dt*0.9f);}
  /** Renderer translation fractions for the overscanned feed. */
  public float transXFrac(){return -panX*(OVERSCAN-1f)/2f;}
  public float transYFrac(){return -panY*(OVERSCAN-1f)/2f;}
  public void resetPan(){panX=0;panY=0;}
  /** Person-in-feed hit test: skin ratio near crosshair, same thresholds as LAN. */
  public static boolean feedHit(float skinRatio){return skinRatio>0.18f;}
  public static boolean feedHeadHit(float headRatio){return headRatio>0.18f;}
}
