package com.shahriar.tagarena;
/** v2.7.1 voice-chat state machine + level math. Pure logic, unit-tested.
    MIC LIVE is only ever true when: user toggled voice ON, RECORD_AUDIO granted,
    a local audio track exists and is enabled, and the peer connection is up.
    Anything else is honestly labelled waiting/muted/failed — never fake-live. */
public final class VoiceLogic{
  public enum State{OFF,WAITING_PERMISSION,ON_WAITING_CALL,ON_CONNECTING,LIVE,FAILED}
  public static State state(boolean voiceOn,boolean permGranted,boolean trackReady,
      boolean trackEnabled,boolean iceConnected,boolean failed){
    if(!voiceOn)return State.OFF;
    if(failed)return State.FAILED;
    if(!permGranted)return State.WAITING_PERMISSION;
    if(!trackReady||!trackEnabled)return State.ON_WAITING_CALL;
    if(!iceConnected)return State.ON_CONNECTING;
    return State.LIVE;}
  public static boolean micLive(State s){return s==State.LIVE;}
  public static String label(State s){
    switch(s){
      case LIVE:return "MIC LIVE";
      case ON_CONNECTING:return "ON (connecting…)";
      case ON_WAITING_CALL:return "ON (starts with live room)";
      case WAITING_PERMISSION:return "ALLOW MIC…";
      case FAILED:return "FAILED — TAP RETRY";
      default:return "OFF";}}
  /** RMS level 0..1 from 16-bit PCM samples (little-endian bytes). */
  public static float rmsLevel(byte[] pcm,int len){
    if(pcm==null||len<2)return 0f;
    double sum=0;int n=0;
    for(int i=0;i+1<len;i+=2){
      int s=(short)((pcm[i]&0xFF)|(pcm[i+1]<<8));
      double v=s/32768.0;sum+=v*v;n++;}
    if(n==0)return 0f;
    double rms=Math.sqrt(sum/n);
    // speech RMS sits ~0.02..0.3; map with sqrt curve so quiet speech still moves the meter
    return clamp01((float)Math.sqrt(rms/0.30));}
  public static float smooth(float prev,float next){
    if(next>prev)return clamp01(prev+(next-prev)*0.65f); // fast attack
    return clamp01(prev+(next-prev)*0.18f);}              // slow release
  public static boolean speaking(float level){return level>0.16f;}
  public static float clamp01(float v){return v<0f?0f:v>1f?1f:v;}
  /** Route decision: headset (wired/BT) wins, else loudspeaker for a game. */
  public static boolean useSpeaker(boolean wiredHeadset,boolean btHeadset){
    return !wiredHeadset&&!btHeadset;}
  /** WebRTC audio constraints that must be requested (echo/noise/gain). */
  public static final String[][] CONSTRAINTS={
    {"echoCancellation","true"},{"noiseSuppression","true"},{"autoGainControl","true"},
    {"googEchoCancellation","true"},{"googNoiseSuppression","true"},
    {"googAutoGainControl","true"},{"googHighpassFilter","true"}};
}
