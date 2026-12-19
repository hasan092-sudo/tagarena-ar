package com.shahriar.tagarena;

/** v2.5 WALK-AROUND VIEWPOINT (pure Java, JVM-tested).
 *  Shahriar's clarification: "ami phone nia ghurle ar hatle friend ar room ar
 *  charpas phone a dekhte parbo — ami aikhane hatle or ase pase ki ase dekhbo,
 *  ar oi hatle ghurle amar ase pase dekhbe ar marte parbe."
 *  Turning AND walking HERE moves YOUR viewpoint around the friend's live room;
 *  his turning/walking does the same around yours, independently. Gyro heading
 *  + accelerometer step dead-reckoning map to a virtual viewpoint position;
 *  the live feed pans/zooms with parallax and opponent/cover hit zones follow
 *  the same transform, so shooting uses the current viewpoint.
 *  Honest limit: his cameras are fixed — walking shifts the viewpoint WITHIN
 *  what his cameras captured; it cannot reveal behind furniture/walls and the
 *  side gaps stay hatched. Pixels are never invented. ARCore pose is not used
 *  (no ARCore dependency in this build); gyro+steps are the real sensors here.
 *  Camera-rig rules applied (gamedev-camera-systems): frame-rate-independent
 *  exponential smoothing, input deadzone, clamped view, pitch clamped. */
public final class ViewpointLogic {
  public static final String[] SENS_NAMES={"LOW","NORMAL","HIGH"};
  public static final float[] SENS_FACTORS={0.5f,1.0f,1.6f};
  public static final float MAX_RADIUS_M=3.0f;   // virtual walk radius around his room
  public static final float STRIDE_M=0.65f;      // average step length
  public static final float GYRO_DEADZONE=0.012f; // rad/s — ignore hand tremor/drift
  public static final String SAFETY="WALK-AROUND: watch your REAL surroundings while walking!";
  public static final String HONEST_LIMIT=
    "His cameras are fixed: walking shifts your viewpoint inside what they captured — "
    +"it cannot see behind furniture or walls. Side gaps stay hatched.";
  public boolean enabled=true;
  public int sensIdx=1;
  // raw (target) state from sensors
  public float headingDeg=0f,pitchDeg=0f,posX=0f,posZ=0f;
  public int steps=0;
  // smoothed state actually rendered (exp smoothing, frame-rate independent)
  public float sHeading=0f,sPitch=0f,sPosX=0f,sPosZ=0f;
  // step detector state
  private float baseline=9.81f;private boolean armed=true;private long lastStepAt=0;
  public float sens(){return SENS_FACTORS[Math.max(0,Math.min(2,sensIdx))];}
  public String sensName(){return SENS_NAMES[Math.max(0,Math.min(2,sensIdx))];}
  public void setEnabled(boolean on){enabled=on;}
  public void setSensIdx(int i){sensIdx=Math.max(0,Math.min(2,i));}
  /** Recentre: viewpoint back to his room centre, facing his back camera. */
  public void recentre(){headingDeg=0;pitchDeg=0;posX=0;posZ=0;steps=0;
    sHeading=0;sPitch=0;sPosX=0;sPosZ=0;armed=true;}
  /** Gyro sample. yawRate/pitchRate rad/s, already signed like SurroundLogic
   *  (turning right = positive heading). Deadzone kills drift when still. */
  public void onGyro(float yawRate,float pitchRate,float dt){
    if(!enabled||dt<=0)return;
    if(Math.abs(yawRate)>GYRO_DEADZONE)
      headingDeg=SurroundLogic.wrapYaw(headingDeg
        +(float)Math.toDegrees(yawRate)*dt*sens());
    if(Math.abs(pitchRate)>GYRO_DEADZONE)
      pitchDeg=clamp(pitchDeg+(float)Math.toDegrees(pitchRate)*dt*sens(),-35f,35f);}
  /** One detected step: advance the virtual viewpoint in the facing direction. */
  public void onStep(){
    if(!enabled)return;
    double h=Math.toRadians(headingDeg);
    float stride=STRIDE_M*sens();
    posX+=(float)Math.sin(h)*stride;
    posZ+=(float)Math.cos(h)*stride;
    float r=(float)Math.hypot(posX,posZ);
    if(r>MAX_RADIUS_M){posX*=MAX_RADIUS_M/r;posZ*=MAX_RADIUS_M/r;} // clamped view
    steps++;}
  /** Accelerometer magnitude (incl. gravity) -> step detection.
   *  Peak above a slow gravity baseline, refractory + re-arm so one footfall
   *  counts once and standing still counts never. Returns true on a step. */
  public boolean feedAccel(float magnitude,long nowMs){
    if(!enabled)return false;
    baseline+=(magnitude-baseline)*0.02f; // slow gravity estimate
    float dev=magnitude-baseline;
    if(armed&&dev>1.9f&&nowMs-lastStepAt>=320){
      armed=false;lastStepAt=nowMs;onStep();return true;}
    if(dev<0.6f)armed=true;
    return false;}
  /** Advance smoothing toward the sensor state. rate 7/s: responsive, no jitter,
   *  same feel at any frame rate (1-exp(-rate*dt)). */
  public void update(float dt){
    if(dt<=0)return;
    float k=1f-(float)Math.exp(-7f*Math.min(dt,0.1f));
    float dh=SurroundLogic.wrapYaw(headingDeg-sHeading);
    sHeading=SurroundLogic.wrapYaw(sHeading+dh*k);
    sPitch+=(pitchDeg-sPitch)*k;
    sPosX+=(posX-sPosX)*k;
    sPosZ+=(posZ-sPosZ)*k;}
  // ---- view transform (single source: feed, targets, covers, hit test) ----
  /** Feed pan from viewpoint: heading + sideways walk. -1..1 like LiveRoomLogic. */
  public float panX(){return enabled?clamp(sHeading/70f+sPosX*0.16f,-1f,1f):0f;}
  public float panY(){return enabled?clamp(-sPitch/60f,-1f,1f):0f;}
  /** Walking forward zooms into his room; walking back widens. */
  public float zoom(){return enabled?1f+clamp(sPosZ*0.055f,-0.12f,0.18f):1f;}
  /** Nearer objects shift more than far ones when you walk sideways. */
  public static float parallax(float depth){return clamp(0.9f/Math.max(2f,depth),0.03f,0.30f);}
  public float viewX(float x,float depth){
    if(!enabled)return x;
    return 0.5f+(x-0.5f-sHeading*0.0042f-sPosX*parallax(depth))*zoom();}
  public float viewY(float y,float depth){
    if(!enabled)return y;
    return 0.5f+(y-0.5f+sPitch*0.0035f)*zoom();}
  /** Apparent size grows as you walk toward his room, more for near objects. */
  public float scale(float depth){
    if(!enabled)return 1f;
    return zoom()*(1f+clamp(sPosZ*0.30f/Math.max(2f,depth),-0.10f,0.16f));}
  /** Effective distance for hitbox/damage from the current viewpoint. */
  public float effDepth(float depth){
    if(!enabled)return depth;
    return clamp(depth-sPosZ*0.8f,3f,40f);}
  public float radiusM(){return (float)Math.hypot(sPosX,sPosZ);}
  public boolean moved(){return enabled&&(steps>0||Math.abs(sHeading)>1f);}
  /** Sensors run low-rate and ONLY in a live match with walk-around on. */
  public static boolean sensorsShouldRun(boolean enabled,boolean inMatch,boolean live){
    return enabled&&inMatch&&live;}
  public String statusLine(){
    if(!enabled)return "WALK-AROUND OFF — drag / turn phone only";
    return "WALK-AROUND ON ("+sensName()+") — turn + walk to look around his room"
      +(steps>0?" • "+steps+" steps • "+String.format(java.util.Locale.US,"%.1f",radiusM())+"m":"");}
  static float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
}
