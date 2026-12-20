package com.shahriar.tagarena;
import android.app.*;import android.content.*;import android.content.pm.PackageManager;
import android.graphics.*;import android.hardware.*;import android.hardware.camera2.*;
import android.media.*;import android.os.*;import android.view.*;import android.widget.*;
import java.util.*;import java.io.*;import java.net.*;
public class MainActivity extends Activity implements SensorEventListener {
  enum Screen{SPLASH,NAME_SETUP,MENU,PROFILE,PROFILE_QR,FRIENDS,CHAT_LIST,CHAT_THREAD,UPDATE,PUBLIC,PRACTICE_SETUP,CONNECT,HOST_WAIT,LOBBY,SETTINGS,SETTINGS2,LOADOUT,HELP,GAME,RESULT,HUD_EDITOR,QR_SCAN}
  Screen screen=Screen.SPLASH; long splashAt=System.currentTimeMillis(); boolean paused=false;
  GameView view; TextureView tex; SharedPreferences prefs;
  Bitmap logoBmp; boolean logoTried=false;
  // settings
  String playerName="Player";String playerId="";boolean nameSet=false,nameChosen=false;int avatarIcon=0,avatarColor=0;
  List<ProfileSocial.Profile> friends=new ArrayList<ProfileSocial.Profile>();
  // v2.2 social: profile auto-sync + chat + QR (ephemeral relay, no database)
  String syncSecret="";long profileUpdatedAt=0;
  NetPeer socialNet;String socialStatus="Social relay starting...";
  long lastProfilePublish=0,lastChatRetry=0;
  SocialSync.ChatStore chatStore=new SocialSync.ChatStore();
  String chatThreadKey="",chatPeerId="",chatPeerName="",matchThreadKey="",matchRoomCode="";
  List<String> chatListKeys=new ArrayList<String>();
  LinearLayout chatBar;EditText chatInput;
  // update check
  String updateStatus="Tap CHECK FOR UPDATE to see if a newer version is on GitHub.";UpdateLogic.Release pendingRelease=null;
  boolean updateBusy=false;int updateProgress=-1;String updatePhase="";
  // v2.7.1 single source of truth: installed package version (never hardcoded)
  String appVersion=UpdateLogic.FALLBACK_VERSION; long appVersionCode=0;
  void readInstalledVersion(){try{
      android.content.pm.PackageInfo pi=getPackageManager().getPackageInfo(getPackageName(),0);
      if(pi.versionName!=null&&pi.versionName.length()>0)appVersion=pi.versionName;
      appVersionCode=android.os.Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
    }catch(Exception e){}}
  // picker sheet (tap-to-change selectors for every option)
  String pickerKey=null,pickerTitle="";String[] pickerOptions=new String[0];int pickerSelected=0;long pickerOpenedAt=0;
  int matchShots=0,matchHits=0;Map<String,Integer> matchKillsByWeapon=new HashMap<String,Integer>(); float sensitivity=1f; boolean fireRight=true,soundOn=true,vibrateOn=true,shakeOn=true,gyroOn=false,personDetect=true;
  int primaryIdx=3,secondaryIdx=0,loadoutSlot=0;
  int weaponCatIdx=0,weaponPage=0;String weaponQuery="";
  long playerBurnUntil=0,playerSlowUntil=0;
  // extra options (all working)
  boolean bangla=false,autoFire=false,fpsOn=false,colorblind=false,dmgNum=true,torchOn=false;
  int nightMode=NightMode.AUTO; boolean nightRedHud=false,nightEffective=false,darkOfferShown=false;
  int crossStyle=0,crossColorIdx=0,hudSizeIdx=1,hudOpacityIdx=2,aimAssist=1,sfxVolIdx=2,musicVolIdx=1,vibIntIdx=1,qualityIdx=1,accentIdx=0;
  String perk="fast_reload"; static final String[] PERKS={"fast_reload","extra_armor","silent","swift","medic"};
  static final String[] PERK_NAMES={"Fast Reload","Extra Armour","Silent Step","Swift Dodge","Medic"};
  static final int[] ACCENTS={0xFF00E5FF,0xFFFF5252,0xFFFFD740,0xFF69F0AE,0xFFCE93D8,0xFFFF9800};
  int fpsCount=0,fpsShown=0;long fpsAt=0;
  String bannerText="";long bannerUntil=0; // v2.5.1 in-app toast (top zone, UiLayout.toastZone)
  // cover / streaks / extras
  static class Cover{float x,y,depth;String name;Cover(float x,float y,float d,String n){this.x=x;this.y=y;depth=d;name=n;}}
  List<Cover> covers=new ArrayList<Cover>(); Cover inCover=null;
  boolean crouch=false; long decoyUntil=0,smokeUntil=0,uavUntil=0,flashScreenUntil=0;
  GameLogic.ShieldState shield=new GameLogic.ShieldState(); float remoteShieldHp=0; boolean remoteCover=false,remoteCrouch=false;
  int shieldsLeft=2,decoysLeft=1,streak=0,bestStreak=0; String grenadeType="frag";
  float pingX=-1,pingY=-1;long pingMarkAt=0; int netPingMs=-1;long lastNetPing=0;
  boolean statsSaved=false;
  // setup choices
  int botCount=2,difficulty=1; String matchType="elim",connectKind="lan"; boolean amHost=false;
  int dmTimeIdx=1; long dmEndsAt=0,lastNetCheck=0; boolean wasOnline=true; int helpPage=0; long lastActionAt=0; String lastAction=""; boolean connecting=false;
  // net
  NetPeer net; String roomCode="",netStatus="",manualInvite="",manualReply=""; boolean netIsManual=false,rematchMine=false,rematchPeer=false;
  boolean publicMode=false,publicHosting=false;
  // v2.4 lobby + camera state
  MatchLobby lobby=new MatchLobby(); boolean lobbyPractice=false,myReady=false,moreOpen=false;
  String cameraError=""; boolean cameraDenied=false,hasCamera=true; long lastCamFrameAt=0,lastBotStateSend=0;
  // v2.4 LIVE ROOM: opponent's real room streamed to you, yours to him (WebRTC)
  LiveRoomLogic liveRoom=new LiveRoomLogic(); VideoCall videoCall=null;
  FrameLayout rootRef=null; volatile float feedSkin=0,feedHead=0;
  LiveRoomLogic.Reassembler rtcAsm=new LiveRoomLogic.Reassembler();
  java.util.List<String> pendingRtc=new ArrayList<String>(); long lastGyroAt=0;
  // v2.4 dual camera + battery
  boolean dualCam=true; int qualityIdx2=0;
  // v2.5 visible actions: opponent weapon/state, emotes, voice, killcam, history
  int remoteWeaponIdx=3; boolean remoteReloading=false,remotePeek=false,remoteDecoy=false;
  long remoteMuzzleAt=0,remoteSwitchAt=0,shieldDeployAt=0,throwAt=0,switchAt=0,deathAt=0;
  int remoteEmote=-1; long remoteEmoteAt=0; int myEmote=-1; long myEmoteAt=0;
  boolean voiceOn=false,micLive=false; long lastShotSyncAt=0,lastKillcamAt=0;
  // v2.7.1 voice: truthful state + speaking levels + settings mic test
  volatile float micLevel=0,peerLevel=0; boolean voiceFailed=false;
  volatile boolean micTestOn=false,micTestPending=false; volatile float micTestLevel=0;
  volatile String micTestResult=""; Thread micTestThread=null;
  VoiceLogic.State voiceState(){
    boolean perm=checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
      ==PackageManager.PERMISSION_GRANTED;
    return VoiceLogic.state(voiceOn,perm,
      videoCall!=null&&videoCall.micAvailable,
      videoCall!=null&&videoCall.micOn,
      videoCall!=null&&videoCall.iceConnected,voiceFailed);}
  void applyVoiceRouting(boolean on){try{
      AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);if(am==null)return;
      if(on){am.setMode(AudioManager.MODE_IN_COMMUNICATION);
        boolean wired=am.isWiredHeadsetOn();
        boolean bt=am.isBluetoothScoAvailableOffCall()&&am.isBluetoothScoOn();
        am.setSpeakerphoneOn(VoiceLogic.useSpeaker(wired,bt));}
      else{am.setSpeakerphoneOn(false);am.setMode(AudioManager.MODE_NORMAL);}
    }catch(Exception e){}}
  VisibleLogic.Killcam killcam=new VisibleLogic.Killcam(); boolean killcamOpen=false;
  boolean spectating=false; long qrScanStartedAt=0; float adsBlend=0;
  int spectateIdx=0; long lastPeerMsgAt=0; boolean peerTimeoutWarned=false; int previewW=1280,previewH=720; float camFovDeg=0;
  int camSensorOrientation=90; boolean camFrontFacing=false; int frontSensorOrientation=270;
  java.util.Map<Target,float[]> labelRects=new java.util.HashMap<Target,float[]>();
  int reloadSoundStage=0; long reloadStartedAt=0; // 0 AUTO 1 SAVER 2 BALANCED 3 MAX
  TextureView frontTex=null; CameraDevice frontCam=null; CameraCaptureSession frontSession=null;
  HandlerThread frontThread=null; Handler frontHandler=null; boolean frontPreviewOn=false;
  boolean dualWarned=false;
  BatteryLogic.Quality curQuality=BatteryLogic.Quality.LOW;
  float surroundYaw=0; SurroundLogic.Sector surroundSector=SurroundLogic.Sector.BACK;
  // v2.5 walk-around viewpoint: turn + walk here, viewpoint moves around his room
  ViewpointLogic viewpoint=new ViewpointLogic(); boolean walkOn=true; int walkSensIdx=1; boolean walkWarned=false; String publicHostId="",publicState=""; long publicStartedAt=0,publicHostSince=0;
  List<PublicLobby.Room> publicRooms=new ArrayList<PublicLobby.Room>(); Set<String> publicFailed=new HashSet<String>();
  // match state
  boolean inMatch=false,multi=false; int round=1,winsP=0,winsO=0,tagsP=0,tagsO=0,deathsP=0;
  float playerHp=500,playerArmor=0; int grenades=2; long matchStart=0,roundEndAt=0; String roundBanner="";
  int curWeapon=3; int[] magAmmo=new int[Weapons.ALL.size()]; int[] reserveAmmo=new int[Weapons.ALL.size()];
  boolean reloading=false; long reloadEnd=0; double nextShotAt=0; float spinUp=0,charge=0; boolean fireHeld=false,aimHeld=false;
  GameLogic.AimState aim=new GameLogic.AimState(); float zoom=1f,lockTime=0; Target locked=null;
  static class Tracer{float x1,y1,x2,y2,life;int color;Tracer(float a,float b,float c,float d,int col){x1=a;y1=b;x2=c;y2=d;color=col;life=0.14f;}}
  List<Tracer> tracers=new ArrayList<Tracer>();
  GameLogic.EffectsState fx=new GameLogic.EffectsState(); int matchGeneration=0;
  float dodgeX=0,dodgeY=0; long lastStateSend=0,lastScanAt=0,scanStart=0,pendingSince=0,lastEmergencyAmmoAt=0; GameLogic.Pickup pendingPickup=null; float pickupX=.5f,pickupY=.8f;
  boolean wheelOpen=false,chatOpen=false; long hitmarkAt=0,damageDirAt=0; float damageDirAng=0; long slashAt=0,muzzleAt=0;
  long wheelOpenedAt=0,resultAt=0,screenChangedAt=0,pressedAt=0; Screen lastScreen=Screen.MENU; String pressedAction="";
  HudLayout hudLayout; String hudSelected="fire"; Screen hudReturn=Screen.SETTINGS; boolean hudDragging=false;
  float safeL=0.008f,safeT=0.008f,safeR=0.992f,safeB=0.992f; float hudDragDX=0,hudDragDY=0;
  List<Target> targets=new ArrayList<Target>(); List<Proj> projs=new ArrayList<Proj>();
  List<Particle> parts=new ArrayList<Particle>(); List<FloatText> texts=new ArrayList<FloatText>();
  List<String> feed=new ArrayList<String>(); List<Long> feedAt=new ArrayList<Long>();
  Map<Integer,String> pointerRole=new HashMap<Integer,String>(); Map<Integer,float[]> pointerLast=new HashMap<Integer,float[]>();
  SensorManager sensors; Vibrator vib;
  // camera
  CameraDevice cam; CameraCaptureSession camSession; ImageReader reader; HandlerThread camThread; Handler camHandler;
  volatile float personRatio=0,headRatio=0,previewLuma=-1f; boolean cameraActive=false;
  NightMode.Detector darkDetector=new NightMode.Detector();
  CameraCharacteristics camChars; boolean flashAvailable=false,manualSensor=false;
  android.util.Range<Integer> aeCompRange,isoRange; android.util.Rational aeCompStep;
  android.util.Range<Long> exposureRange;
  Random rnd=new Random(); long lastFrame=0; Handler ui=new Handler(Looper.getMainLooper());
  static class Target{float x,y,baseX,baseY,depth=14,hp=500,maxHp=500,armor=0,phase,shootT=3,telegraph=0,slowUntil=0,flash=0,burnUntil=0;String name;boolean alive=true,bot=true;int score=0;int weaponIdx=3;long diedAt=0,hitAt=0,muzzleAt=0;
    Target(String n,float x,float y,float hp){name=n;this.x=x;this.y=y;baseX=x;baseY=y;this.hp=hp;maxHp=hp;phase=(float)(Math.random()*6.28);}}
  static class Proj{float x,y,tx,ty,t=0,dur;Weapons.W w;Target tgt;boolean homing;Proj(float x,float y,float tx,float ty,float dur,Weapons.W w,Target t,boolean h){this.x=x;this.y=y;this.tx=tx;this.ty=ty;this.dur=dur;this.w=w;tgt=t;homing=h;}}
  static class Particle{float x,y,vx,vy,life,maxLife;int color;float size;Particle(float x,float y,float vx,float vy,float l,int c,float s){this.x=x;this.y=y;this.vx=vx;this.vy=vy;life=l;maxLife=l;color=c;size=s;}}
  static class FloatText{float x,y,life=1;String s;int color;FloatText(float x,float y,String s,int c){this.x=x;this.y=y;this.s=s;color=c;}}
  static class BtnPx{String action,label;RectF r;int color;BtnPx(String a,String l,RectF r,int c){action=a;label=l;this.r=r;color=c;}}
  List<BtnPx> buttons=new ArrayList<BtnPx>();

  protected void onCreate(Bundle b){super.onCreate(b);
    readInstalledVersion(); // v2.7.1 before any UI shows a version
    prefs=getSharedPreferences("tagarena",MODE_PRIVATE);
    playerId=prefs.getString("playerId","");
    if(!ProfileSocial.validId(playerId)){playerId=ProfileSocial.newPlayerId(new Random());prefs.edit().putString("playerId",playerId).apply();}
    nameSet=prefs.getBoolean("nameSet",false);
    nameChosen=prefs.getBoolean("nameChosen",false);
    playerName=prefs.getString("name","");
    if(!nameSet){
      // First run: unique generated placeholder until the player chooses/skips.
      playerName=ProfileSocial.generatedName(new java.security.SecureRandom());
    }else if(ProfileSocial.shouldReplaceWithGenerated(playerName,nameChosen)){
      // v2.2.1 update: a name the player never chose (old generated format or a
      // bare common default) becomes a practically-unique generated name.
      // A name the player typed themselves is never overwritten.
      playerName=ProfileSocial.generatedName(new java.security.SecureRandom());
      prefs.edit().putString("name",playerName).apply();}
    avatarIcon=prefs.getInt("avatarIcon",0);avatarColor=prefs.getInt("avatarColor",0);
    syncSecret=prefs.getString("syncSecret","");
    if(!ProfileSocial.validSyncSecret(syncSecret)){syncSecret=ProfileSocial.newSyncSecret(new Random());
      prefs.edit().putString("syncSecret",syncSecret).apply();}
    profileUpdatedAt=prefs.getLong("profileUpdatedAt",0);
    chatStore=SocialSync.ChatStore.parse(prefs.getString("chatStore",""));
    friends=ProfileSocial.parseFriends(prefs.getString("friends",""));sensitivity=prefs.getFloat("sens",1f);
    fireRight=prefs.getBoolean("fireRight",true);soundOn=prefs.getBoolean("sound",true);
    vibrateOn=prefs.getBoolean("vib",true);shakeOn=prefs.getBoolean("shake",true);
    gyroOn=prefs.getBoolean("gyro",false);aim.setGyro(gyroOn);personDetect=prefs.getBoolean("person",true);
    primaryIdx=GameLogic.clampIdx(prefs.getInt("primary",3),Weapons.ALL.size());
    secondaryIdx=GameLogic.clampIdx(prefs.getInt("secondary",0),Weapons.ALL.size());curWeapon=primaryIdx;
    bangla=prefs.getBoolean("bangla",false);autoFire=prefs.getBoolean("autofire",false);
    fpsOn=prefs.getBoolean("fps",false);colorblind=prefs.getBoolean("cb",false);dmgNum=prefs.getBoolean("dmgnum",true);
    crossStyle=prefs.getInt("crossStyle",0);crossColorIdx=prefs.getInt("crossColor",0);
    hudSizeIdx=prefs.getInt("hudSize",1);hudOpacityIdx=prefs.getInt("hudOp",2);aimAssist=prefs.getInt("assist",1);
    sfxVolIdx=prefs.getInt("sfxvol",2);musicVolIdx=prefs.getInt("musicvol",1);vibIntIdx=prefs.getInt("vibint",1);
    qualityIdx=prefs.getInt("quality",1);accentIdx=prefs.getInt("accent",0);perk=prefs.getString("perk","fast_reload");
    hudLayout=HudLayout.parse(prefs.getString("hudLayout",null),fireRight);screenChangedAt=System.currentTimeMillis();
    dmTimeIdx=prefs.getInt("dmTimeIdx",1);walkOn=prefs.getBoolean("walkOn",true);walkSensIdx=prefs.getInt("walkSens",1);
    viewpoint.setEnabled(walkOn);viewpoint.setSensIdx(walkSensIdx);dualCam=prefs.getBoolean("dualCam",true);qualityIdx2=prefs.getInt("qualityPicker",0);nightMode=prefs.getInt("nightMode",NightMode.AUTO);nightRedHud=prefs.getBoolean("nightRed",false);
    torchOn=prefs.getBoolean("torch",false);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    FrameLayout root=new FrameLayout(this);rootRef=root;
    tex=new TextureView(this);root.addView(tex,new FrameLayout.LayoutParams(-1,-1));
    view=new GameView(this);view.setBackgroundColor(0x00000000);root.addView(view,new FrameLayout.LayoutParams(-1,-1));
    // v2.2 free-text chat input bar (real keyboard), shown in chat thread + in-game chat
    chatBar=new LinearLayout(this);chatBar.setOrientation(LinearLayout.HORIZONTAL);
    chatBar.setBackgroundColor(0xE6081A33);chatBar.setPadding(16,10,16,10);
    chatInput=new EditText(this);chatInput.setHint("Type a message...");
    chatInput.setTextColor(0xFFFFFFFF);chatInput.setHintTextColor(0xFF90A4AE);
    chatInput.setSingleLine(true);chatInput.setMaxLines(1);
    chatInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);
    chatBar.addView(chatInput,lp);
    Button sendBtn=new Button(this);sendBtn.setText("SEND");
    sendBtn.setOnClickListener(new View.OnClickListener(){
      public void onClick(View v){sendChatFromInput();}});
    chatBar.addView(sendBtn,new LinearLayout.LayoutParams(-2,-2));
    chatInput.setOnEditorActionListener(new TextView.OnEditorActionListener(){
      public boolean onEditorAction(TextView v,int actionId,KeyEvent e){
        sendChatFromInput();return true;}});
    FrameLayout.LayoutParams barLp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
    chatBar.setVisibility(View.GONE);
    root.addView(chatBar,barLp);
    frontTex=new TextureView(this);frontTex.setVisibility(View.GONE);
    android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
    FrameLayout.LayoutParams pipLp=new FrameLayout.LayoutParams(
      (int)(dm.widthPixels*0.17f),(int)(dm.widthPixels*0.17f*9/16f));
    pipLp.leftMargin=(int)(dm.widthPixels*0.025f);pipLp.topMargin=(int)(dm.heightPixels*0.075f);
    root.addView(frontTex,pipLp);
    startBatteryLoop();
    setContentView(root);
    startSocial();
    vib=(Vibrator)getSystemService(VIBRATOR_SERVICE);
    sensors=(SensorManager)getSystemService(SENSOR_SERVICE);
    tex.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
      public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){maybeStartCamera();}
      public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){configurePreviewTransform();}
      public boolean onSurfaceTextureDestroyed(SurfaceTexture s){stopCamera();return true;}
      public void onSurfaceTextureUpdated(SurfaceTexture s){}});
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{android.Manifest.permission.CAMERA},7);
    Art.fonts(this);SoundFx.init(this);SoundFx.setVolume(sfxVolIdx/3f);
    MusicFx.init(this);MusicFx.track("menu");MusicFx.update(musicVolIdx);
    lastFrame=System.currentTimeMillis();
    ui.postDelayed(new Runnable(){public void run(){frame();ui.postDelayed(this,16);}},16);
  }
  public void onRequestPermissionsResult(int rc,String[] p,int[] g){super.onRequestPermissionsResult(rc,p,g);
    if(rc==11){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED){
        if(micTestPending){micTestPending=false;startMicTest();}
        else if(!voiceOn)toggleVoice(); // granted -> mic turns on by itself
        else if(videoCall!=null)videoCall.ensureMic(true);}
      else{voiceFailed=false;toast("Microphone denied — voice chat stays off. Allow mic in Android Settings to use it.");}}
    if(rc==7){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)maybeStartCamera();
      else{cameraDenied=true;cameraError="permission denied";toast("Camera denied — tap RETRY CAMERA in the lobby/game and allow it for real-room AR.");}}}
  String tr(String en){if(!bangla)return en;
    String[][] m={{"PRACTICE vs BOTS","বটদের সাথে অনুশীলন"},{"SAME ROOM (WiFi/Hotspot)","একই ঘর (WiFi/Hotspot)"},
    {"ONLINE FAR (Room Code)","দূর থেকে অনলাইন (রুম কোড)"},{"WEAPONS / LOADOUT","অস্ত্র / লোডআউট"},{"SETTINGS","সেটিংস"},
    {"HOW TO PLAY + SAFETY","কীভাবে খেলবে + নিরাপত্তা"},{"START MATCH","ম্যাচ শুরু"},{"BACK","পিছনে"},{"HOST ROOM","রুম তৈরি"},
    {"JOIN WITH CODE","কোড দিয়ে যোগ দাও"},{"FIRE","গুলি"},{"AIM","নিশানা"},{"RELOAD","রিলোড"},{"SWITCH","বদলাও"},
    {"WEAPONS","অস্ত্র"},{"CHAT","চ্যাট"},{"SCAN FLOOR FOR PICKUPS","মেঝে স্ক্যান করো"},{"RESUME","চালিয়ে যাও"},
    {"RESTART MATCH","আবার শুরু"},{"QUIT TO MENU","মেনুতে যাও"},{"REMATCH","আবার খেলো"},{"MAIN MENU","প্রধান মেনু"},
    {"COVER","আড়াল"},{"CROUCH","বসো"},{"SHIELD","ঢাল"},{"DECOY","নকল"},{"PING","চিহ্ন"},
    {"AUTO PUBLIC — PLAY NOW","অটো পাবলিক — এখনই খেলো"},{"SCAN FLOOR","মেঝে স্ক্যান"},{"SCAN FLOOR — AMMO","মেঝে স্ক্যান — গুলি"},
    {"HUD LAYOUT EDITOR — DRAG BUTTONS","HUD সাজাও — বাটন টানো"},{"HUD LAYOUT EDITOR","HUD সাজাও"},{"NIGHT","রাত"},{"NIGHT VISION","নাইট ভিশন"}};
    for(String[] e:m)if(e[0].equals(en))return e[1];return en;}
  void toast(final String s){ui.post(new Runnable(){public void run(){
    bannerText=s;bannerUntil=System.currentTimeMillis()+2600+Math.min(2400,s.length()*22);
    if(view!=null)view.invalidate();}});}
  void savePrefs(){prefs.edit().putString("name",playerName).putFloat("sens",sensitivity).putBoolean("fireRight",fireRight)
    .putBoolean("sound",soundOn).putBoolean("vib",vibrateOn).putBoolean("shake",shakeOn).putBoolean("gyro",gyroOn)
    .putBoolean("person",personDetect).putInt("primary",primaryIdx).putInt("secondary",secondaryIdx)
    .putBoolean("bangla",bangla).putBoolean("autofire",autoFire).putBoolean("fps",fpsOn).putBoolean("cb",colorblind)
    .putBoolean("dmgnum",dmgNum).putInt("crossStyle",crossStyle).putInt("crossColor",crossColorIdx)
    .putInt("hudSize",hudSizeIdx).putInt("hudOp",hudOpacityIdx).putInt("assist",aimAssist)
    .putInt("sfxvol",sfxVolIdx).putInt("musicvol",musicVolIdx).putInt("vibint",vibIntIdx)
    .putInt("quality",qualityIdx).putInt("accent",accentIdx).putString("perk",perk)
    .putString("hudLayout",hudLayout==null?"":hudLayout.serialize())
    .putString("playerId",playerId).putBoolean("nameSet",nameSet).putBoolean("nameChosen",nameChosen).putInt("avatarIcon",avatarIcon).putInt("avatarColor",avatarColor)
    .putString("friends",ProfileSocial.serializeFriends(friends))
    .putString("syncSecret",syncSecret).putLong("profileUpdatedAt",profileUpdatedAt)
    .putString("chatStore",chatStore.serialize())
    .putInt("dmTimeIdx",dmTimeIdx).putBoolean("walkOn",walkOn).putInt("walkSens",walkSensIdx).putBoolean("dualCam",dualCam).putInt("qualityPicker",qualityIdx2).putInt("nightMode",nightMode).putBoolean("nightRed",nightRedHud).putBoolean("torch",torchOn).apply();}
  void registerGyro(){aim.setGyro(gyroOn);
    if(sensors==null)return;
    sensors.unregisterListener(this);
    if(gyroOn||liveRoom.isLive()){Sensor s=sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
      if(s!=null)sensors.registerListener(this,s,
        gyroOn?SensorManager.SENSOR_DELAY_GAME:SensorManager.SENSOR_DELAY_UI);
      else if(gyroOn){gyroOn=false;aim.setGyro(false);toast("No gyroscope on this phone — gyro aim OFF.");}}
    // v2.5: step sensor low-rate, ONLY in a live match with walk-around on (battery)
    if(ViewpointLogic.sensorsShouldRun(walkOn,inMatch&&screen==Screen.GAME,liveRoom.isLive())){
      Sensor acc=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
      if(acc!=null)sensors.registerListener(this,acc,SensorManager.SENSOR_DELAY_UI);}}
  protected void onResume(){super.onResume();applyNightPreviewTransform();maybeStartCamera();maybeStartFrontPreview();
    maybeStartLiveRoom();registerGyro();MusicFx.update(musicVolIdx);
    publishProfileUpdate();retryPendingChat();}
  protected void onDestroy(){if(socialNet!=null)socialNet.socialStop();super.onDestroy();}
  protected void onPause(){super.onPause();stopCamera();stopFrontPreview();
    if(videoCall!=null)stopLiveRoom(false); // no camera/encoder in background
    if(sensors!=null)sensors.unregisterListener(this);
    aim.gyroX=0;aim.gyroY=0;MusicFx.pause();
    if(screen==Screen.GAME&&inMatch)paused=true;stopEffects("activity-pause");}
  public void onSensorChanged(SensorEvent e){
    long now=System.currentTimeMillis();
    if(e.sensor.getType()==Sensor.TYPE_ACCELEROMETER){
      // v2.5 walking here moves the viewpoint around his room (step dead-reckoning)
      if(liveRoom.isLive()&&inMatch){
        float mag=(float)Math.sqrt(e.values[0]*e.values[0]+e.values[1]*e.values[1]
          +e.values[2]*e.values[2]);
        if(viewpoint.feedAccel(mag,now))applyFeedPan();}
      return;}
    if(liveRoom.isLive()){float dt=lastGyroAt==0?0.016f:Math.min(0.1f,(now-lastGyroAt)/1000f);
      liveRoom.gyroPan(-e.values[1],-e.values[0],dt);
      surroundYaw=SurroundLogic.gyroYaw(surroundYaw,-e.values[1],dt);
      viewpoint.onGyro(-e.values[1],-e.values[0],dt);
      viewpoint.update(dt);applyFeedPan();}
    lastGyroAt=now;
    if(!gyroOn){aim.gyroX=0;aim.gyroY=0;return;} // gyro OFF: zero sensor aim, no drift
    aim.onGyroSample(e.values[0],e.values[1],sensitivity);}
  public void onAccuracyChanged(Sensor s,int a){}
  public void onBackPressed(){if(pickerKey!=null){pickerKey=null;return;}
    if(wheelOpen||chatOpen){wheelOpen=false;chatOpen=false;return;}
    if(screen==Screen.CHAT_THREAD){screen=Screen.CHAT_LIST;return;}
    if(screen==Screen.PROFILE_QR){screen=Screen.PROFILE;return;}
    if(screen==Screen.NAME_SETUP){nameSet=true;savePrefs();screen=Screen.MENU;return;}
    if(screen==Screen.SPLASH){screen=nameSet?Screen.MENU:Screen.NAME_SETUP;return;}
    if(screen==Screen.HUD_EDITOR){onAction("hud_done");return;}
    if(screen==Screen.PUBLIC){onAction("cancel_net");return;}
    if(screen==Screen.GAME){paused=!paused;if(paused)stopEffects("pause");return;}
    if(screen==Screen.SETTINGS2){screen=Screen.SETTINGS;return;}
    if(screen==Screen.HOST_WAIT||screen==Screen.LOBBY){if(multi&&net!=null&&net.isConnected())net.send("QUIT");goMenu("back-cancel");return;}
    if(screen==Screen.RESULT){goMenu("back-result");return;}
    if(screen!=Screen.MENU){stopEffects("menu");screen=Screen.MENU;return;}super.onBackPressed();}
  boolean activeGameplay(){return screen==Screen.GAME&&inMatch&&!paused;}
  void stopEffects(String reason){fx.stopAll(reason);fireHeld=false;aimHeld=false;charge=0;spinUp=0;
    try{if(vib!=null)vib.cancel();}catch(Exception e){}}
  void goMenu(String reason){spectating=false;killcamOpen=false;stopLiveRoom(true);connecting=false;matchGeneration++;stopEffects(reason);paused=false;inMatch=false;wheelOpen=false;chatOpen=false;
    if(net!=null){net.close();net=null;}publicMode=false;publicHosting=false;
    multi=false;lobbyPractice=false;screen=Screen.MENU;}

  // ---------- Camera2 preview + person-detect analysis ----------
  void requestCamera(){cameraDenied=false;cameraError="";
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{android.Manifest.permission.CAMERA},7);
    else maybeStartCamera();}
  void maybeStartCamera(){if(cam!=null||tex==null||!tex.isAvailable())return;
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
      cameraDenied=true;cameraError="permission denied";return;}
    try{CameraManager cm=(CameraManager)getSystemService(CAMERA_SERVICE);String id=null;
      // v2.6: pick the widest sensible BACK camera. The first back camera on
      // many phones is telephoto/macro/depth — that zoomed the bed to fill
      // the screen in Shahriar's video. Main wide/ultrawide shows the room.
      float bestScore=-1e9f;
      for(String cid:cm.getCameraIdList()){CameraCharacteristics ch=cm.getCameraCharacteristics(cid);
        Integer f=ch.get(CameraCharacteristics.LENS_FACING);
        boolean back=f!=null&&f==CameraCharacteristics.LENS_FACING_BACK;
        float fov=0;try{
          android.util.SizeF phys=ch.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
          float[] focals=ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
          if(phys!=null&&focals!=null&&focals.length>0){
            float minF=1e9f;for(float fl:focals)if(fl>0)minF=Math.min(minF,fl);
            fov=CameraLogic.horizontalFovDeg(Math.max(phys.getWidth(),phys.getHeight()),minF);}
        }catch(Exception e){}
        boolean depthOnly=false;try{
          int[] caps2=ch.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
          boolean hasColor=false,hasDepth=false;
          if(caps2!=null)for(int c:caps2){
            if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE)hasColor=true;
            if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT)hasDepth=true;}
          depthOnly=hasDepth&&!hasColor;
        }catch(Exception e){}
        float score=CameraLogic.cameraScore(back,fov,depthOnly);
        if(score>bestScore){bestScore=score;id=cid;camChars=ch;camFovDeg=fov;}}
      if(camChars!=null){
        Integer so=camChars.get(CameraCharacteristics.SENSOR_ORIENTATION);
        if(so!=null)camSensorOrientation=so;
        Integer lf=camChars.get(CameraCharacteristics.LENS_FACING);
        camFrontFacing=lf!=null&&lf==CameraCharacteristics.LENS_FACING_FRONT;
        Boolean fl=camChars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
        flashAvailable=fl!=null&&fl;
        aeCompRange=camChars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
        aeCompStep=camChars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP);
        isoRange=camChars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        exposureRange=camChars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
        int[] caps=camChars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
        manualSensor=false;
        if(caps!=null)for(int c:caps)if(c==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)manualSensor=true;
      }
      if(id==null){hasCamera=false;cameraError="no camera on this phone";return;}
      camThread=new HandlerThread("cam");camThread.start();camHandler=new Handler(camThread.getLooper());
      final String fid=id;
      cm.openCamera(fid,new CameraDevice.StateCallback(){
        public void onOpened(CameraDevice d){cam=d;startPreview();}
        public void onDisconnected(CameraDevice d){d.close();cam=null;cameraActive=false;cameraError="camera disconnected";}
        public void onError(CameraDevice d,int e){d.close();cam=null;cameraActive=false;cameraError="camera error "+e;}},camHandler);
    }catch(Exception e){cameraActive=false;cameraError=e.getMessage()==null?"camera failed to open":e.getMessage();}}
  void startPreview(){try{
      SurfaceTexture st=tex.getSurfaceTexture();
      // v2.6: preview size chosen from the HAL list, aspect matched to the
      // view — fixed 1280x720 on a 20:9 phone stretched/zoomed the room.
      int[] chosen=new int[]{1280,720};
      try{android.hardware.camera2.params.StreamConfigurationMap map=
          camChars==null?null:camChars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        if(map!=null){android.util.Size[] outs=map.getOutputSizes(SurfaceTexture.class);
          if(outs!=null){int[][] arr=new int[outs.length][2];
            for(int i=0;i<outs.length;i++){arr[i][0]=outs[i].getWidth();arr[i][1]=outs[i].getHeight();}
            float va=tex.getWidth()>0&&tex.getHeight()>0?tex.getWidth()/(float)tex.getHeight():20f/9f;
            chosen=CameraLogic.choosePreviewSize(arr,va);}}
      }catch(Exception e){}
      previewW=chosen[0];previewH=chosen[1];
      st.setDefaultBufferSize(previewW,previewH);
      applyNightPreviewTransform(); // clear any leaked tint outside Night Mode
      configurePreviewTransform();
      Surface surf=new Surface(st);
      reader=ImageReader.newInstance(640,480,ImageFormat.YUV_420_888,2);
      reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener(){
        long last=0;public void onImageAvailable(ImageReader r){Image img=null;
          try{img=r.acquireLatestImage();if(img==null)return;
            long now=System.currentTimeMillis();
            if(now-last>260){last=now;analyzeFrame(img);}
          }catch(Exception e){}finally{if(img!=null)img.close();}}},camHandler);
      List<Surface> outs=Arrays.asList(surf,reader.getSurface());
      cam.createCaptureSession(outs,new CameraCaptureSession.StateCallback(){
        public void onConfigured(CameraCaptureSession s){camSession=s;try{
          s.setRepeatingRequest(buildPreviewRequest(surf).build(),new CameraCaptureSession.CaptureCallback(){
            public void onCaptureCompleted(CameraCaptureSession ss,CaptureRequest r,TotalCaptureResult res){
              cameraActive=true;cameraError="";lastCamFrameAt=System.currentTimeMillis();}},camHandler);
        }catch(Exception e){cameraActive=false;cameraError="preview failed: "+e.getMessage();}}
        public void onConfigureFailed(CameraCaptureSession s){cameraActive=false;cameraError="preview could not be configured";}},camHandler);
    }catch(Exception e){cameraActive=false;cameraError="preview failed: "+e.getMessage();}}
  /** v2.7 ROOT-CAUSE FIX: the old transform only scaled (centre-crop) and
   *  never rotated, so in landscape the room was rotated 90 degrees (ground
   *  vertical, trees sideways) and stretched long. Now the full Camera2
   *  transform: sensor orientation + display rotation, swapped bufferRect
   *  for sideways sensors, aspect-fill scale (true aspect, no stretch),
   *  front camera mirrored. */
  void configurePreviewTransform(){applyPreviewTransform(tex,previewW,previewH,camSensorOrientation,camFrontFacing);}
  void applyPreviewTransform(TextureView tv,int bufW,int bufH,int sensorOrientation,boolean frontFacing){
    try{if(tv==null||tv.getWidth()==0||tv.getHeight()==0||bufW<=0||bufH<=0)return;
      int vw=tv.getWidth(),vh=tv.getHeight();
      int rotation=Surface.ROTATION_0;
      try{rotation=getWindowManager().getDefaultDisplay().getRotation();}catch(Exception e){}
      Matrix m=new Matrix();
      RectF viewRect=new RectF(0,0,vw,vh);
      RectF bufferRect=SceneLogic.swapBufferAspect(sensorOrientation)
        ?new RectF(0,0,bufH,bufW):new RectF(0,0,bufW,bufH);
      bufferRect.offset(viewRect.centerX()-bufferRect.centerX(),
        viewRect.centerY()-bufferRect.centerY());
      m.setRectToRect(viewRect,bufferRect,Matrix.ScaleToFit.FILL);
      float scale=Math.max((float)vh/bufH,(float)vw/bufW);
      m.postScale(scale,scale,viewRect.centerX(),viewRect.centerY());
      int rotateDeg=SceneLogic.previewRotationDeg(sensorOrientation,rotation);
      if(rotateDeg!=0)m.postRotate(rotateDeg,viewRect.centerX(),viewRect.centerY());
      if(SceneLogic.mirrorPreview(frontFacing))
        m.postScale(-1f,1f,viewRect.centerX(),viewRect.centerY());
      tv.setTransform(m);}catch(Exception e){}}
  CaptureRequest.Builder buildPreviewRequest(Surface surf)throws Exception{
    CaptureRequest.Builder b=cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
    b.addTarget(surf);if(reader!=null)b.addTarget(reader.getSurface());
    b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
    // v2.6 natural colour: auto white balance + fast colour correction, no
    // scene-mode tint, zoom locked to 1.0 (full sensor, widest real room).
    try{b.set(CaptureRequest.CONTROL_AWB_MODE,CaptureRequest.CONTROL_AWB_MODE_AUTO);}catch(Exception e){}
    try{b.set(CaptureRequest.COLOR_CORRECTION_MODE,CaptureRequest.COLOR_CORRECTION_MODE_FAST);}catch(Exception e){}
    try{b.set(CaptureRequest.CONTROL_SCENE_MODE,CaptureRequest.CONTROL_SCENE_MODE_DISABLED);}catch(Exception e){}
    try{if(android.os.Build.VERSION.SDK_INT>=30)b.set(CaptureRequest.CONTROL_ZOOM_RATIO,1.0f);}catch(Exception e){}
    try{android.graphics.Rect active=camChars==null?null:
        camChars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
      if(active!=null)b.set(CaptureRequest.SCALER_CROP_REGION,active);}catch(Exception e){}
    b.set(CaptureRequest.FLASH_MODE,torchOn&&flashAvailable?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);
    float luma=previewLuma<0?60f:previewLuma;
    if(nightEffective&&!torchOn&&manualSensor&&isoRange!=null&&exposureRange!=null){
      // Real manual sensor boost where the device exposes it.
      b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF);
      b.set(CaptureRequest.SENSOR_SENSITIVITY,NightMode.isoForDarkness(luma,isoRange.getLower(),isoRange.getUpper()));
      b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,NightMode.exposureTimeNs(luma,exposureRange.getLower(),exposureRange.getUpper()));
    }else{
      b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON);
      if(aeCompRange!=null&&aeCompStep!=null){
        float step=aeCompStep.floatValue();
        int steps=nightEffective?NightMode.aeCompensationSteps(
          NightMode.exposureBoostEv(luma,true),step,aeCompRange.getLower(),aeCompRange.getUpper()):0;
        b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,steps);
      }
    }
    return b;
  }
  void applyCameraSettings(){
    applyNightPreviewTransform();
    try{if(cam!=null&&camSession!=null&&tex.isAvailable()){
      Surface surf=new Surface(tex.getSurfaceTexture());
      camSession.setRepeatingRequest(buildPreviewRequest(surf).build(),new CameraCaptureSession.CaptureCallback(){
        public void onCaptureCompleted(CameraCaptureSession ss,CaptureRequest r,TotalCaptureResult res){
          cameraActive=true;lastCamFrameAt=System.currentTimeMillis();}},camHandler);
    }}catch(Exception e){}
  }
  void applyNightPreviewTransform(){
    try{
      if(android.os.Build.VERSION.SDK_INT>=31&&tex!=null){
        if(CameraLogic.tintAllowed(nightEffective)){
          android.graphics.ColorMatrix cm=new android.graphics.ColorMatrix(NightMode.nightVisionMatrix());
          tex.setRenderEffect(android.graphics.RenderEffect.createColorFilterEffect(
            new android.graphics.ColorMatrixColorFilter(cm)));
        }else tex.setRenderEffect(null);
      }
    }catch(Exception e){}
  }
  void setNightMode(int mode,String why){
    nightMode=mode;savePrefs();updateNightEffective(why,true);
  }
  void updateNightEffective(String why,boolean announce){
    boolean eff=NightMode.effective(nightMode,darkDetector.dark);
    if(eff!=nightEffective){
      nightEffective=eff;applyCameraSettings();
      if(announce)addFeed(eff?("Night Vision ON"+(why.length()>0?" — "+why:"")):"Night Vision OFF");
      if(eff&&darkDetector.veryDark()&&!torchOn)
        addFeed("Very dark: TORCH in Pause/Settings lights the real room");
    }
  }
  void analyzeFrame(Image img){
    // Mean preview luminance for darkness detection (sampled Y plane).
    try{Image.Plane yPlane=img.getPlanes()[0];java.nio.ByteBuffer yb=yPlane.getBuffer();
      int w=img.getWidth(),h=img.getHeight(),row=yPlane.getRowStride();
      long sum=0;int n=0;
      for(int yy=0;yy<h;yy+=12)for(int xx=0;xx<w;xx+=12){sum+=yb.get(yy*row+xx)&0xff;n++;}
      if(n>0){previewLuma=sum/(float)n;
        boolean wasDark=darkDetector.dark;
        darkDetector.update(previewLuma,System.currentTimeMillis());
        if(darkDetector.dark&&!wasDark){
          ui.post(new Runnable(){public void run(){
            if(nightMode==NightMode.AUTO)updateNightEffective("dark room detected",true);
            else if(nightMode==NightMode.OFF&&!darkOfferShown){darkOfferShown=true;
              addFeed("Dark room detected — tap NIGHT for night vision");toast("Dark room detected — tap NIGHT for night vision");}
          }});
        }else if(!darkDetector.dark&&wasDark){
          ui.post(new Runnable(){public void run(){darkOfferShown=false;updateNightEffective("",true);}});
        }
      }
    }catch(Exception e){}
    if(screen==Screen.QR_SCAN)decodeQrFrame(img);
    if(personDetect&&screen==Screen.GAME)analyzePerson(img);
  }
  void decodeQrFrame(Image img){ // ZXing decode of camera Y plane (profile QR)
    try{Image.Plane yPlane=img.getPlanes()[0];
      int w=img.getWidth(),h=img.getHeight(),row=yPlane.getRowStride();
      java.nio.ByteBuffer yb=yPlane.getBuffer();
      byte[] data=new byte[w*h];
      for(int yy=0;yy<h;yy++){yb.position(yy*row);yb.get(data,yy*w,w);}
      com.google.zxing.PlanarYUVLuminanceSource src=
        new com.google.zxing.PlanarYUVLuminanceSource(data,w,h,0,0,w,h,false);
      com.google.zxing.BinaryBitmap bmp=new com.google.zxing.BinaryBitmap(
        new com.google.zxing.common.HybridBinarizer(src));
      String text=new com.google.zxing.qrcode.QRCodeReader().decode(bmp).getText();
      if(text!=null&&text.length()>0)ui.post(new Runnable(){public void run(){
        if(screen!=Screen.QR_SCAN)return;
        screen=Screen.FRIENDS;importProfileCode(text.trim());}});
    }catch(Exception e){/* no QR in frame yet — keep scanning */}}
  void analyzePerson(Image img){ // skin-tone blob heuristic near crosshair (beta, phone-untested)
    try{Image.Plane[] pl=img.getPlanes();int w=img.getWidth(),h=img.getHeight();
      java.nio.ByteBuffer yb=pl[0].getBuffer(),ub=pl[1].getBuffer(),vb=pl[2].getBuffer();
      int yRow=pl[0].getRowStride(),uRow=pl[1].getRowStride(),uPix=pl[1].getPixelStride();
      float cx=aim.crossX,cy=aim.crossY;int skin=0,tot=0,skinH=0,totH=0;
      for(int yy=(int)(h*(cy-.16f));yy<h*(cy+.16f);yy+=6)for(int xx=(int)(w*(cx-.12f));xx<w*(cx+.12f);xx+=6){
        if(xx<0||yy<0||xx>=w||yy>=h)continue;
        int Y=yb.get(yy*yRow+xx)&0xff;int ui=(yy/2)*uRow+(xx/2)*uPix;
        if(ui>=ub.capacity()||ui>=vb.capacity())continue;
        int U=ub.get(ui)&0xff,V=vb.get(ui)&0xff;tot++;
        boolean skinPx=Y>70&&U>77&&U<140&&V>130&&V<180;
        if(skinPx)skin++;
        if(yy<h*(cy-.05f)){totH++;if(skinPx)skinH++;}}
      personRatio=tot>0?(float)skin/tot:0;headRatio=totH>0?(float)skinH/totH:0;
    }catch(Exception e){personRatio=0;headRatio=0;}}
  void stopCamera(){cameraActive=false;try{if(camSession!=null)camSession.close();}catch(Exception e){}
    try{if(cam!=null)cam.close();}catch(Exception e){}cam=null;camSession=null;
    try{if(reader!=null)reader.close();}catch(Exception e){}reader=null;
    if(camThread!=null){camThread.quitSafely();camThread=null;}}

  // ---------- Match setup ----------
  void resetAmmo(){for(int i=0;i<Weapons.ALL.size();i++){magAmmo[i]=Weapons.ALL.get(i).mag;reserveAmmo[i]=Weapons.ALL.get(i).reserve;}}
  // ---------- v2.4 lobby ----------
  void enterLobby(boolean practice){
    lobbyPractice=practice;if(practice){publicMode=false;publicHosting=false;}
    inMatch=false;paused=false;moreOpen=false;
    lobby.backToLobby();myReady=false;
    if(practice){lobby.guestJoined=false;lobby.guestReady=false;}
    screen=Screen.LOBBY;requestCamera();maybeStartCamera();
    if(!practice)sendLobby();}
  void sendLobby(){if(multi||net!=null){if(net!=null&&net.isConnected())
    net.send(lobby.encode(matchType,dmTimeIdx));}}
  // v2.5.1 root-cause fix: allowed by SELECTED MODE (Friend Far/Public/manual),
  // not by multi (peer-connected). A host waiting for his friend can turn it ON;
  // consent is re-sent on connect, streaming starts when both have consented.
  boolean liveRoomAllowed(){
    return LiveRoomLogic.allowedForMode(connectKind,publicMode,lobbyPractice);}
  BatteryLogic.Picker qualityPicker(){
    return BatteryLogic.Picker.values()[Math.max(0,Math.min(3,qualityIdx2))];}
  void startBatteryLoop(){
    ui.postDelayed(new Runnable(){public void run(){
      try{batteryTick();}catch(Exception e){}
      startBatteryLoop();}},5000);}
  void batteryTick(){
    if(videoCall==null)return;
    int pct=100;boolean charging=false;
    try{android.content.Intent bi=registerReceiver(null,
        new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
      if(bi!=null){int lvl=bi.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1);
        int scale=bi.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,100);
        if(lvl>=0&&scale>0)pct=lvl*100/scale;
        int st=bi.getIntExtra(android.os.BatteryManager.EXTRA_STATUS,-1);
        charging=st==android.os.BatteryManager.BATTERY_STATUS_CHARGING
          ||st==android.os.BatteryManager.BATTERY_STATUS_FULL;}}catch(Exception e){}
    int thermal=0;
    try{if(android.os.Build.VERSION.SDK_INT>=29){
      android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);
      thermal=pm.getCurrentThermalStatus();}}catch(Exception e){}
    BatteryLogic.Quality target=BatteryLogic.target(qualityPicker(),pct,thermal,charging);
    BatteryLogic.Quality next=BatteryLogic.step(curQuality,target);
    if(next!=curQuality){
      boolean down=BatteryLogic.steppedDown(curQuality,next);
      curQuality=next;videoCall.setQuality(next);
      if(down)toast(BatteryLogic.stepDownNotice(next,pct,thermal));
      else addFeed("Video quality up: "+BatteryLogic.label(next));}}
  void maybeStartFrontPreview(){
    if(!dualCam||frontPreviewOn||videoCall!=null||!inMatch||screen!=Screen.GAME)return;
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return;
    if(!VideoCall.dualSupported(this)){
      if(!dualWarned){dualWarned=true;
        toast("This phone cannot run front+back cameras together — single camera mode.");}
      return;}
    try{
      CameraManager cm=(CameraManager)getSystemService(CAMERA_SERVICE);
      String frontId=null;
      for(String id:cm.getCameraIdList()){
        CameraCharacteristics fch=cm.getCameraCharacteristics(id);
        Integer f=fch.get(CameraCharacteristics.LENS_FACING);
        if(f!=null&&f==CameraCharacteristics.LENS_FACING_FRONT){frontId=id;
          Integer fso=fch.get(CameraCharacteristics.SENSOR_ORIENTATION);
          if(fso!=null)frontSensorOrientation=fso;break;}}
      if(frontId==null||frontTex==null||!frontTex.isAvailable())return;
      if(frontThread==null){frontThread=new HandlerThread("frontcam");frontThread.start();
        frontHandler=new Handler(frontThread.getLooper());}
      frontTex.setVisibility(View.VISIBLE);
      cm.openCamera(frontId,new CameraDevice.StateCallback(){
        public void onOpened(CameraDevice d){frontCam=d;frontPreviewOn=true;
          try{SurfaceTexture st=frontTex.getSurfaceTexture();
            st.setDefaultBufferSize(640,360);
            ui.post(new Runnable(){public void run(){
              applyPreviewTransform(frontTex,640,360,frontSensorOrientation,true);}});
            final Surface surf=new Surface(st);
            d.createCaptureSession(java.util.Collections.singletonList(surf),
              new CameraCaptureSession.StateCallback(){
                public void onConfigured(CameraCaptureSession ss){frontSession=ss;
                  try{CaptureRequest.Builder b=frontCam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                    b.addTarget(surf);ss.setRepeatingRequest(b.build(),null,frontHandler);
                  }catch(Exception e){}}
                public void onConfigureFailed(CameraCaptureSession ss){}},frontHandler);
          }catch(Exception e){}}
        public void onDisconnected(CameraDevice d){d.close();frontCam=null;frontPreviewOn=false;}
        public void onError(CameraDevice d,int e){d.close();frontCam=null;frontPreviewOn=false;
          ui.post(new Runnable(){public void run(){
            toast("Front camera could not start with back camera — single camera mode.");}});}
      },frontHandler);
    }catch(Exception e){frontPreviewOn=false;}}
  void stopFrontPreview(){
    frontPreviewOn=false;
    try{if(frontSession!=null)frontSession.close();}catch(Exception e){}
    try{if(frontCam!=null)frontCam.close();}catch(Exception e){}
    frontSession=null;frontCam=null;
    if(frontTex!=null)frontTex.setVisibility(View.GONE);}
  void maybeStartLiveRoom(){
    if(videoCall!=null||!liveRoomAllowed())return;
    boolean inLobbyOrMatch=screen==Screen.LOBBY||screen==Screen.GAME||inMatch;
    if(!liveRoom.canStream(inLobbyOrMatch))return;
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
      requestCamera();toast("Allow camera permission for live room video.");return;}
    boolean dual=dualCam&&VideoCall.dualSupported(this);
    if(dualCam&&!dual&&!dualWarned){dualWarned=true;
      toast("This phone cannot run front+back together — live room uses back camera only.");}
    liveRoom.connecting();stopCamera();stopFrontPreview(); // WebRTC capturers own cameras while streaming
    final VideoCall vc=new VideoCall(this,new VideoCall.Cb(){
      public void onSignal(String msg){if(net!=null&&net.isConnected())net.send(msg);}
      public void onLive(){ui.post(new Runnable(){public void run(){
        liveRoom.live();liveRoom.resetPan();viewpoint.recentre();surroundYaw=0;registerGyro();
        micLive=voiceOn&&videoCall!=null&&videoCall.micOn;
        if(walkOn&&!walkWarned){walkWarned=true;toast(ViewpointLogic.SAFETY);}
        toast("LIVE: you see "+peerDisplay()+"'s real room — drag or turn phone to look around.");}});}
      public void onFailed(final String reason){ui.post(new Runnable(){public void run(){
        if(videoCall!=null){liveRoom.failed(reason);stopLiveRoom(false);
          toast("Live room failed: "+reason+" — hologram mode. MORE > LIVE ROOM retries.");}}});}
      public void onPersonRatio(float skin,float head){feedSkin=skin;feedHead=head;}
      public void onMicLevel(float level){micLevel=VoiceLogic.smooth(micLevel,level);}
      public void onPeerLevel(float level){peerLevel=VoiceLogic.smooth(peerLevel,level);}
    });
    videoCall=vc;
    try{rootRef.addView(vc.remoteRenderer,1,new FrameLayout.LayoutParams(-1,-1));
      android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
      FrameLayout.LayoutParams myPip=new FrameLayout.LayoutParams(
        (int)(dm.widthPixels*0.17f),(int)(dm.widthPixels*0.17f*9/16f));
      myPip.leftMargin=(int)(dm.widthPixels*0.025f);myPip.topMargin=(int)(dm.heightPixels*0.075f);
      rootRef.addView(vc.localFrontRenderer,myPip);
      FrameLayout.LayoutParams hisPip=new FrameLayout.LayoutParams(
        (int)(dm.widthPixels*0.17f),(int)(dm.widthPixels*0.17f*9/16f));
      hisPip.leftMargin=(int)(dm.widthPixels*0.805f);hisPip.topMargin=(int)(dm.heightPixels*0.02f);
      rootRef.addView(vc.remoteFrontRenderer,hisPip);}catch(Exception e){}
    vc.remoteRenderer.setScaleX(LiveRoomLogic.OVERSCAN);
    vc.remoteRenderer.setScaleY(LiveRoomLogic.OVERSCAN);
    curQuality=BatteryLogic.Quality.LOW;
    vc.start(amHost,dual,checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED,voiceOn);
    for(String m:pendingRtc)vc.onRemoteSignal(m);
    pendingRtc.clear();}
  void stopLiveRoom(boolean resetConsent){
    if(videoCall!=null){try{rootRef.removeView(videoCall.remoteRenderer);
        rootRef.removeView(videoCall.localFrontRenderer);
        rootRef.removeView(videoCall.remoteFrontRenderer);}catch(Exception e){}
      videoCall.close();videoCall=null;}
    if(inMatch&&screen==Screen.GAME)maybeStartFrontPreview();
    feedSkin=0;feedHead=0;pendingRtc.clear();micLive=false;micLevel=0;peerLevel=0;applyVoiceRouting(false);
    if(resetConsent){liveRoom.myConsent=false;liveRoom.peerConsent=false;liveRoom.state=LiveRoomLogic.State.OFF;}
    if(screen==Screen.GAME||screen==Screen.LOBBY)maybeStartCamera();}
  void applyFeedPan(){
    if(videoCall==null)return;
    android.view.View r=videoCall.remoteRenderer;
    // v2.5: drag pan + walk-around viewpoint pan/zoom on the same feed
    float px=LiveRoomLogic.clampPan(liveRoom.panX+viewpoint.panX());
    float py=LiveRoomLogic.clampPan(liveRoom.panY+viewpoint.panY());
    float ov=LiveRoomLogic.OVERSCAN*viewpoint.zoom();
    r.setScaleX(ov);r.setScaleY(ov);
    r.setTranslationX(-px*(ov-1f)/2f*r.getWidth());
    r.setTranslationY(-py*(ov-1f)/2f*r.getHeight());
    android.view.View fr=videoCall.remoteFrontRenderer;
    if(surroundSector==SurroundLogic.Sector.FRONT&&fr!=null){
      fr.setScaleX(ov);fr.setScaleY(ov);
      fr.setTranslationX(-px*(ov-1f)/2f*fr.getWidth());
      fr.setTranslationY(-py*(ov-1f)/2f*fr.getHeight());}
    // Surround: turning ~180 shows his front camera (behind him) fullscreen.
    SurroundLogic.Sector sec=SurroundLogic.sector(surroundYaw,videoCall.wideUsed,
      videoCall.dualActive||liveRoom.isLive());
    if(sec!=surroundSector){
      surroundSector=sec;
      boolean frontFull=sec==SurroundLogic.Sector.FRONT;
      try{
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        FrameLayout.LayoutParams full=new FrameLayout.LayoutParams(-1,-1);
        FrameLayout.LayoutParams pip=new FrameLayout.LayoutParams(
          (int)(dm.widthPixels*0.17f),(int)(dm.widthPixels*0.17f*9/16f));
        pip.leftMargin=(int)(dm.widthPixels*0.805f);pip.topMargin=(int)(dm.heightPixels*0.02f);
        videoCall.remoteFrontRenderer.setLayoutParams(frontFull?full:pip);
        videoCall.remoteRenderer.setLayoutParams(frontFull?pip:full);
        videoCall.remoteFrontRenderer.setScaleX(frontFull?LiveRoomLogic.OVERSCAN*viewpoint.zoom():1f);
        videoCall.remoteFrontRenderer.setScaleY(frontFull?LiveRoomLogic.OVERSCAN*viewpoint.zoom():1f);
      }catch(Exception e){}}}
  void hostStartMatch(){
    if(lobbyPractice){lobby.startPractice();startMatch(false);return;}
    if(!lobby.canStartOnline()){
      toast(lobby.guestJoined?"Waiting for your friend to tap I AM READY."
        :"Waiting for a player to join — share the room code.");return;}
    lobby.start();if(net!=null){net.stopPublic();publicHosting=false;
      net.send("START|"+matchType+"|"+dmTimeIdx+"|"+lobby.size+"|"+(lobby.botFill?1:0));}
    startMatch(true);}
  void startMatch(boolean isMulti){
    matchGeneration++;stopEffects("match-start");
    multi=isMulti;inMatch=true;paused=false;screen=Screen.GAME;wheelOpen=false;chatOpen=false;moreOpen=false;
    viewpoint.recentre();surroundYaw=0;
    applyNightPreviewTransform();requestCamera();maybeStartCamera();maybeStartFrontPreview();maybeStartLiveRoom();registerGyro();
    winsP=0;winsO=0;tagsP=0;tagsO=0;deathsP=0;matchShots=0;matchHits=0;matchKillsByWeapon.clear();round=1;rematchMine=false;rematchPeer=false;streak=0;bestStreak=0;statsSaved=false;
    curWeapon=primaryIdx;resetAmmo();
    if(multi){matchRoomCode=roomCode;matchThreadKey=SocialSync.threadKeyMatch(roomCode);
      refreshSocialTopics();
      if(net!=null&&net.isConnected())
        net.send("PROFILEUP|"+SocialSync.encodeProfileUpdate(myProfile()));}
    startRound();
    addFeed(spectating?"SPECTATOR MODE — watch the bots fight (PAUSE > QUIT to leave)":matchType.equals("dm")?("DEATHMATCH — "+GameLogic.dmLabel(dmTimeIdx)+", most tags wins"):"DUEL — best of 3, both reset on every tag");
  }
  void startRound(){
    playerHp=500;playerArmor=perk.equals("extra_armor")?100:0;grenades=2;projs.clear();pendingPickup=null;pendingSince=0;scanStart=0;lastEmergencyAmmoAt=0;fx.stopAll("round-start");
    inCover=null;crouch=false;shieldsLeft=2;decoysLeft=1;shield.reset();decoyUntil=0;smokeUntil=0;tracers.clear();
    covers.clear();covers.add(new Cover(0.16f,0.64f,7,"Crate"));covers.add(new Cover(0.84f,0.64f,8,"Barrel"));
    covers.add(new Cover(0.5f,0.74f,5,"Barrier"));covers.add(new Cover(0.30f,0.52f,12,"Pillar"));covers.add(new Cover(0.70f,0.52f,12,"Pillar"));
    aim.crossX=.5f;aim.crossY=.46f;dodgeX=0;dodgeY=0;locked=null;lockTime=0;reloading=false;
    targets.clear();
    String[] botNames={"Viper","Ghost","Raptor","Falcon","Cobra","Wolf","Tiger"};
    float[] bxs={.30f,.70f,.5f,.20f,.80f,.38f,.62f};
    float[] bys={.44f,.44f,.34f,.52f,.52f,.30f,.30f};
    if(multi){Target t=new Target(peerDisplay(),.5f,.46f,500);t.bot=false;t.depth=12;targets.add(t);
      for(int i=0;i<lobby.enemyBots();i++){Target b=new Target(botNames[i%botNames.length],bxs[i%7],bys[i%7],420);
        b.depth=11+i*3;b.shootT=2.6f+i;b.phase=i*1.7f;b.weaponIdx=(i*17+3)%Weapons.ALL.size();targets.add(b);}}
    else{int nb=lobbyPractice?lobby.practiceBots():Math.max(1,botCount);
      if(spectating)nb=Math.max(3,nb); // spectator needs bots fighting each other
      for(int i=0;i<nb;i++){Target t=new Target(botNames[i%botNames.length],bxs[i%7],bys[i%7],420);
        t.depth=11+i*3;t.shootT=2.2f+i;t.phase=i*1.7f;t.weaponIdx=(i*23+5)%Weapons.ALL.size();targets.add(t);}}
    roundBanner=matchType.equals("dm")?"DEATHMATCH":"ROUND "+round;roundEndAt=System.currentTimeMillis()+900;
    if(round==1||matchStart==0){matchStart=System.currentTimeMillis();
      int mins=GameLogic.dmMinutes(dmTimeIdx);dmEndsAt=mins>0?matchStart+mins*60000L:0;}
  }
  void addFeed(String s){long now=System.currentTimeMillis();
    if(!feed.isEmpty()&&!CameraLogic.feedAccept(feed.get(0),s,feedAt.get(0),now))return;
    feed.add(0,s);feedAt.add(0,now);while(feed.size()>4){feed.remove(feed.size()-1);feedAt.remove(feedAt.size()-1);}}
  void addText(float x,float y,String s,int c){if(!dmgNum&&s.startsWith("-"))return;
    while(texts.size()>24)texts.remove(0);texts.add(new FloatText(x,y,s,c));}
  void burst(float x,float y,int color,int n,float speed){n=(int)(n*(qualityIdx==0?0.4f:qualityIdx==1?1f:1.8f));
    while(parts.size()>420)parts.remove(0); // long-session bound
    for(int i=0;i<n;i++){double a=rnd.nextDouble()*6.28;float sp=speed*(0.3f+rnd.nextFloat());
    parts.add(new Particle(x,y,(float)Math.cos(a)*sp,(float)Math.sin(a)*sp,0.45f+rnd.nextFloat()*0.4f,color,3+rnd.nextFloat()*5));}}
  Weapons.W weapon(){return Weapons.ALL.get(curWeapon);}
  float aimX(){return aim.aimX();}
  float aimY(){return aim.aimY();}

  float viewAspect(){return view!=null&&view.getHeight()>0?view.getWidth()/(float)view.getHeight():16f/9f;}
  Target targetAt(float nx,float ny,boolean[] headOut){return targetAt(nx,ny,headOut,true);}
  Target targetAt(float nx,float ny,boolean[] headOut,boolean useAssist){
    Target best=null;float bestD=1e9f;boolean bestHead=false;
    float assist=useAssist?aim.assistRadius(aimAssist+(System.currentTimeMillis()<uavUntil?1:0)):0f;
    for(Target t:targets){if(!t.alive)continue;
      float vx=viewpoint.viewX(t.x,t.depth),vy=viewpoint.viewY(t.y,t.depth);
      int hit=GameLogic.hitTest(nx,ny,vx,vy,viewpoint.effDepth(t.depth),viewAspect(),aimHeld?zoom:1f,assist);
      if(hit>0){float d=(float)Math.hypot(nx-vx,ny-vy);
        if(d<bestD){bestD=d;best=t;bestHead=hit==2;}}}
    if(headOut!=null)headOut[0]=bestHead;
    return best;}
  float targetScale(Target t){return GameLogic.targetScale(viewpoint.effDepth(t.depth),aimHeld?zoom:1f)*viewpoint.scale(t.depth);}

  void applyDamageToTarget(Target t,float dmg,boolean head,Weapons.W w){
    applyDamageToTarget(t,dmg,head,w.name);applyWeaponEffect(t,w);}
  /** Distinct status effect per weapon (burn/stun/EMP/knockback/smoke/flash/slow). */
  void applyWeaponEffect(Target t,Weapons.W w){
    if(t==null||w==null||w.effect.equals("none"))return;long now=System.currentTimeMillis();
    if(w.effect.equals("burn")){t.burnUntil=now+3000;burst(t.x,t.y,0xFFFF7043,12,0.3f);addText(t.x,t.y-.22f,"BURNING",0xFFFF7043);}
    else if(w.effect.equals("stun")){t.shootT+=1.6f;t.slowUntil=now+1600;addText(t.x,t.y-.22f,"STUNNED",0xFFFFD740);}
    else if(w.effect.equals("emp")){t.shootT+=2.2f;t.slowUntil=now+3000;burst(t.x,t.y,0xFF7C4DFF,14,0.3f);addText(t.x,t.y-.22f,"EMP!",0xFFB388FF);}
    else if(w.effect.equals("knockback")){t.depth=GameLogic.clamp(t.depth+2.5f,6f,26f);t.baseX=GameLogic.clamp(t.baseX+(t.x<0.5f?-0.08f:0.08f),0.08f,0.92f);addText(t.x,t.y-.22f,"KNOCKED BACK",0xFFFFCC80);}
    else if(w.effect.equals("slow")){t.slowUntil=now+3000;addText(t.x,t.y-.22f,"SLOWED",0xFF81D4FA);}
    else if(w.effect.equals("smoke")){smokeUntil=now+5000;burst(t.x,t.y,0xFFB0BEC5,26,0.35f);addText(t.x,t.y-.22f,"SMOKE",0xFFCFD8DC);}
    else if(w.effect.equals("flash")){t.shootT+=2.5f;t.slowUntil=now+2500;burst(t.x,t.y,0xFFFFFFFF,20,0.35f);addText(t.x,t.y-.22f,"FLASHED",0xFFFFFFFF);}
    if(multi&&!t.bot&&net!=null)net.send("EFFECT|"+w.effect);}
  void applyDamageToTarget(Target t,float dmg,boolean head,String wname){
    if(t==null||!t.alive)return;
    float[] r=GameLogic.applyArmor(dmg,t.armor);t.armor=r[1];t.hp-=r[0];t.flash=1f;t.hitAt=System.currentTimeMillis();
    addText(t.x+(rnd.nextFloat()-.5f)*.06f,t.y-.16f,(head?"HEADSHOT ":"")+"-"+Math.round(r[0]),head?0xFFFF5252:0xFFFFFFFF);
    hitmarkAt=System.currentTimeMillis();matchHits++;SoundFx.play(soundOn,"hit");burst(t.x,t.y,head?0xFFFF5252:0xFF80DEEA,head?14:7,0.25f);
    if(multi&&!t.bot&&net!=null)net.send("HIT|"+r[0]+"|"+(head?1:0)+"|"+wname);
    if(multi&&t.bot&&!amHost&&net!=null)net.send("HITBOT|"+(targets.indexOf(t)-1)+"|"+r[0]+"|"+(head?1:0)+"|"+wname);
    if(t.hp<=0){t.hp=0;t.alive=false;t.diedAt=System.currentTimeMillis();t.score++;tagsP++;
      Integer kw=matchKillsByWeapon.get(wname);matchKillsByWeapon.put(wname,kw==null?1:kw+1);
      GameLogic.refillAllAmmo(magAmmo,reserveAmmo);grenades=Math.max(grenades,2);
      addText(.5f,.60f,"AMMO REFILLED — BOTH PLAYERS",0xFF69F0AE);
      if(multi&&net!=null)net.send("REFILL");
      winsCheckAfterTag(t);
      addFeed("You tagged "+t.name+" with "+wname);SoundFx.play(soundOn,"tag");vibrate(120);
      streak++;bestStreak=Math.max(bestStreak,streak);killstreakCheck();
      burst(t.x,t.y,0xFFFFD740,36,0.45f);fx.trauma=Math.min(1f,fx.trauma+0.45f);}}
  void killstreakCheck(){String r=GameLogic.killstreakReward(streak);if(r.equals(""))return;
    if(r.equals("UAV")){uavUntil=System.currentTimeMillis()+25000;roundBanner="KILLSTREAK: UAV REVEAL!";addFeed("UAV: enemies revealed on radar + aim assist up (25s)");}
    else if(r.equals("SHIELD")){playerArmor=Math.min(200,playerArmor+150);shieldsLeft++;roundBanner="KILLSTREAK: EXTRA SHIELD!";addFeed("+150 armour, +1 deployable shield");}
    else if(r.equals("MISSILE_RAIN")){roundBanner="KILLSTREAK: MISSILE RAIN!";addFeed("Missiles raining on enemies!");
      for(Target t:new ArrayList<Target>(targets))if(t.alive)applyDamageToTarget(t,90,false,"Missile Rain");}
    roundEndAt=Math.max(roundEndAt,System.currentTimeMillis()+1500);SoundFx.play(soundOn,"win");}
  /** v2.6: bot damages/kills another bot (spectator). Score + feed + respawn. */
  void damageBotByBot(Target attacker,Target victim,float dmg){
    if(victim==null||!victim.alive)return;
    float[] r=GameLogic.applyArmor(dmg,victim.armor);victim.armor=r[1];victim.hp-=r[0];
    victim.flash=1f;victim.hitAt=System.currentTimeMillis();
    addText(victim.x,victim.y-.18f,"-"+Math.round(r[0]),0xFFFFFFFF);
    burst(victim.x,victim.y,0xFF80DEEA,7,0.25f);SoundFx.play(soundOn,"hit");
    if(victim.hp<=0){victim.hp=0;victim.alive=false;victim.diedAt=System.currentTimeMillis();
      attacker.score++;tagsO++; // scoreboard progresses while spectating
      addFeed(attacker.name+" tagged "+victim.name+" with "
        +Weapons.ALL.get(attacker.weaponIdx).name);
      addText(victim.x,victim.y-.26f,"TAGGED OUT!",0xFFFFD740);
      burst(victim.x,victim.y,0xFFFFD740,30,0.4f);SoundFx.play(soundOn,"tag");
      GameLogic.refillAllAmmo(magAmmo,reserveAmmo);}}
  void damagePlayer(float dmg,String from){damagePlayer(dmg,from,0.5f);}
  void damagePlayer(float dmg,String from,float attackerNx){
    if(spectating)return; // spectator watches, never tagged
    if(playerHp<=0||paused)return;
    long nowMs=System.currentTimeMillis();
    if(shield.up(nowMs)){
      float before=dmg;dmg=shield.absorb(dmg,attackerNx,nowMs);
      if(dmg<before){addText(.5f,.56f,shield.hp>0?"SHIELD BLOCKED":"SHIELD DESTROYED!",0xFF00E5FF);
        SoundFx.play(soundOn,"shieldblock");}
      else addText(.5f,.56f,"FLANKED — shield bypassed!",0xFFFFCC80);}
    float red=GameLogic.coverReduction(inCover!=null,aimHeld,crouch,false);
    if(red>0){dmg*= (1f-red);addText(.5f,.58f,"COVER -"+Math.round(red*100)+"%",0xFF69F0AE);}
    float[] r=GameLogic.applyArmor(dmg,playerArmor);playerArmor=r[1];playerHp-=r[0];
    damageDirAt=System.currentTimeMillis();damageDirAng=(float)(rnd.nextDouble()*6.28);
    addText(.5f,.62f,"-"+Math.round(r[0]),0xFFFF8A65);fx.trauma=Math.min(1f,fx.trauma+0.35f);vibrate(70);
    SoundFx.play(soundOn,"hurt");
    if(playerHp<=0){playerHp=0;deathAt=System.currentTimeMillis();deathsP++;tagsO++;streak=0;killcam.markKill(from,Weapons.ALL.get(remoteWeaponIdx).name);addFeed(from+" tagged YOU");
      GameLogic.refillAllAmmo(magAmmo,reserveAmmo);grenades=Math.max(grenades,2);
      if(multi&&net!=null){net.send("DEAD|"+from);net.send("REFILL");}
      winsCheckAfterTag(null);}}
  void winsCheckAfterTag(Target tagged){
    // v2: ANY kill refills BOTH players' ammo (done at kill site + REFILL message),
    // and BOTH players reset fully and immediately; next round starts at once.
    if(matchType.equals("dm")){
      if(GameLogic.dmTimeUp(dmTimeIdx,matchStart,System.currentTimeMillis())){endMatch(tagsP>tagsO);return;}
      roundBanner="TAGGED! Both reset — ammo full";roundEndAt=System.currentTimeMillis()+900;
      final int gen=matchGeneration;
      ui.postDelayed(new Runnable(){public void run(){if(gen!=matchGeneration||!inMatch||screen!=Screen.GAME)return;
        resetBothForNextRound();}},700);
      return;}
    boolean allBotsDown=true;for(Target t:targets)if(t.alive)allBotsDown=false;
    if(playerHp<=0){winsO++;roundBanner="TAGGED OUT! Both reset";}
    else if(allBotsDown){winsP++;roundBanner="ROUND WON! Both reset";}
    else return;
    int w=GameLogic.matchWinner(winsP,winsO,2);
    final int gen=matchGeneration;
    if(w>=0){ui.postDelayed(new Runnable(){public void run(){if(gen==matchGeneration&&inMatch)endMatch(winsP>=2);}},1500);
      roundEndAt=System.currentTimeMillis()+1500;}
    else{round++;roundEndAt=System.currentTimeMillis()+900;
      ui.postDelayed(new Runnable(){public void run(){if(gen==matchGeneration&&inMatch&&screen==Screen.GAME)startRound();}},700);}}
  void resetBothForNextRound(){
    playerHp=500;playerArmor=perk.equals("extra_armor")?100:0;grenades=2;
    GameLogic.refillAllAmmo(magAmmo,reserveAmmo);reloading=false;
    inCover=null;crouch=false;shield.reset();decoyUntil=0;smokeUntil=0;
    aim.crossX=.5f;aim.crossY=.46f;dodgeX=0;dodgeY=0;locked=null;lockTime=0;
    viewpoint.recentre();surroundYaw=0;applyFeedPan();
    fx.stopAll("duel-reset");projs.clear();tracers.clear();pendingPickup=null;
    for(Target t:targets){t.alive=true;t.hp=t.maxHp;t.armor=0;t.x=t.baseX;t.y=t.baseY;t.flash=0;}
    roundBanner=matchType.equals("dm")?"FIGHT!":"ROUND "+round;
    roundEndAt=System.currentTimeMillis()+700;}
  void endMatch(boolean won){matchGeneration++;inMatch=false;paused=false;wheelOpen=false;chatOpen=false;
    stopEffects(won?"victory":"defeat");screen=Screen.RESULT;resultAt=System.currentTimeMillis();
    if(won)for(int i=0;i<46;i++)parts.add(new Particle(0.15f+rnd.nextFloat()*0.7f,0.12f+rnd.nextFloat()*0.25f,
      (rnd.nextFloat()-.5f)*0.18f,0.10f+rnd.nextFloat()*0.16f,1.4f+rnd.nextFloat(),
      ACCENTS[i%ACCENTS.length],4+rnd.nextFloat()*4));
    if(!statsSaved){statsSaved=true;SharedPreferences.Editor e=prefs.edit();
      e.putInt("stat_matches",prefs.getInt("stat_matches",0)+1);
      e.putInt("stat_wins",prefs.getInt("stat_wins",0)+(won?1:0));
      e.putInt("stat_tags",prefs.getInt("stat_tags",0)+tagsP);
      e.putInt("stat_deaths",prefs.getInt("stat_deaths",0)+deathsP);
      e.putInt("stat_best_streak",Math.max(prefs.getInt("stat_best_streak",0),bestStreak));
      e.putInt("stat_shots",prefs.getInt("stat_shots",0)+matchShots);
      e.putInt("stat_hits",prefs.getInt("stat_hits",0)+matchHits);
      String fav=prefs.getString("stat_fav_weapon","");int favK=prefs.getInt("stat_fav_kills",0);
      for(Map.Entry<String,Integer> en:matchKillsByWeapon.entrySet()){
        int tot=prefs.getInt("stat_kills_"+en.getKey(),0)+en.getValue();
        e.putInt("stat_kills_"+en.getKey(),tot);
        if(tot>favK){favK=tot;fav=en.getKey();}}
      e.putString("stat_fav_weapon",fav);e.putInt("stat_fav_kills",favK);
      e.putString("matchHistory",VisibleLogic.addHistory(prefs.getString("matchHistory",""),
        VisibleLogic.historyEntry(won,tagsP,deathsP,matchType.equals("dm")?"Deathmatch":"Duel",
          multi?peerDisplay():"Bots",System.currentTimeMillis())));
      e.apply();}
    SoundFx.play(soundOn,won?"win":"lose"); /* no victory vibration: effects must be fully stopped */}
  void vibrate(long ms){
    boolean uiTest=screen==Screen.SETTINGS||screen==Screen.SETTINGS2;
    if(!activeGameplay()&&!uiTest)return;
    if(vibrateOn&&vib!=null){try{fx.vibrationActive=true;long d=ms*(vibIntIdx==0?1:vibIntIdx==1?2:3)/2;
    int amp=vibIntIdx==0?90:vibIntIdx==1?180:255;
    vib.vibrate(VibrationEffect.createOneShot(Math.max(10,d),amp));}catch(Exception e){}}}

  // ---------- Firing ----------
  void tryFire(){
    Weapons.W w=weapon();long now=System.currentTimeMillis();
    if(spectating)return; // no FIRE in spectator: JOIN FIGHT / NEXT CAMERA instead
    if(reloading||playerHp<=0||paused||wheelOpen||chatOpen)return;
    // v2: cover/shield NEVER block your own shots — you always shoot out.
    if(now<roundEndAt&&roundBanner.startsWith("ROUND"))return;
    if(w.kind==Weapons.Kind.MELEE){if(now<nextShotAt)return;slashAt=now;SoundFx.playWeapon(soundOn,w);nextShotAt=now+60000.0/w.rpm;
      boolean[] head={false};Target t=targetAt(aimX(),aimY(),head);
      if(t!=null&&t.depth<=6.5f)applyDamageToTarget(t,w.dmg,false,w);
      else if(multi&&((personDetect&&connectKind.equals("lan")&&personRatio>0.30f)||(liveRoom.isLive()&&feedSkin>0.30f)))applyDamageToTarget(targets.isEmpty()?null:targets.get(0),w.dmg,false,w);
      else addText(aimX(),aimY()-.08f,"Too far — get closer!",0xFFFFCC80);
      return;}
    if(magAmmo[curWeapon]<=0){SoundFx.play(soundOn,"empty");
      addText(.5f,.7f,reserveAmmo[curWeapon]>0?"RELOADING...":"NO AMMO — SCAN FLOOR (ammo guaranteed)",0xFFFF5252);
      if(reserveAmmo[curWeapon]>0)startReload();else scanFloor();return;}
    if(w.kind==Weapons.Kind.CHARGE)return; // fires on release
    if(w.id.equals("minigun")&&spinUp<0.6f)return;
    double interval=60000.0/w.rpm;if(w.id.equals("minigun"))interval=60000.0/(w.rpm*Math.min(1f,spinUp/1.2f+0.25f));
    if(now<nextShotAt)return;
    nextShotAt=Math.max(now,nextShotAt)+interval;if(nextShotAt<now)nextShotAt=now+interval;
    magAmmo[curWeapon]--;matchShots++;muzzleAt=now;syncShot(now);fx.recoil=Math.min(1f,fx.recoil+w.recoil/16f);
    fx.trauma=Math.min(1f,fx.trauma+(shakeOn?w.recoil/220f:0));vibrate(w.recoil>10?45:18);
    SoundFx.playWeapon(soundOn,w);
    float ax=aimX(),ay=aimY();
    switch(w.kind){
      case HITSCAN: case PELLET: {
        int pellets=(int)w.pellets;
        for(int i=0;i<pellets;i++){
          float sx=ax+(rnd.nextFloat()-.5f)*2*w.spread/900f,sy=ay+(rnd.nextFloat()-.5f)*2*w.spread/900f;
          boolean[] head={false};Target t=targetAt(sx,sy,head);
          tracers.add(new Tracer(fireRight?0.72f:0.28f,0.86f,sx,sy,w.color));
          if(t!=null)applyDamageToTarget(t,GameLogic.damage(w,t.depth,head[0]),head[0],w);
          else if(multi&&personDetect&&connectKind.equals("lan")&&personRatio>0.18f&&!targets.isEmpty())
            applyDamageToTarget(targets.get(0),GameLogic.damage(w,8,headRatio>0.18f),headRatio>0.18f,w);
          else if(multi&&liveRoom.isLive()&&LiveRoomLogic.feedHit(feedSkin)&&!targets.isEmpty())
            applyDamageToTarget(targets.get(0),GameLogic.damage(w,8,LiveRoomLogic.feedHeadHit(feedHead)),
              LiveRoomLogic.feedHeadHit(feedHead),w);
          burst(sx,sy,0xFFFFF59D,2,0.08f);}
        break;}
      case BEAM: case CONE: {
        boolean[] head={false};Target t=targetAt(ax,ay,head);
        if(t==null&&w.kind==Weapons.Kind.CONE){ // cone: nearest target near crosshair
          float bd=0.16f;for(Target c:targets)if(c.alive){float d=(float)Math.hypot(c.x-ax,c.y-ay);if(d<bd){bd=d;t=c;}}}
        if(t!=null&&(w.kind==Weapons.Kind.BEAM||t.depth<=16f)){
          applyDamageToTarget(t,GameLogic.damage(w,t.depth,head[0]),head[0],w);
          if(w.id.equals("freeze"))t.slowUntil=now+3000;}
        break;}
      case PROJECTILE: case SPLASH_ARC: case HOMING: {
        boolean[] head={false};Target t=(w.kind==Weapons.Kind.HOMING&&locked!=null)?locked:targetAt(ax,ay,head);
        float tx=t!=null?t.x:ax,ty=t!=null?t.y:ay;
        float dur=GameLogic.clamp((t!=null?t.depth:16)*55f/w.projSpeed,0.35f,2.2f);
        projs.add(new Proj(.72f,.86f,tx,ty,dur,w,t,w.kind==Weapons.Kind.HOMING));
        if(w.kind==Weapons.Kind.HOMING){addFeed("Missile away!");locked=null;lockTime=0;}
        break;}
      default:break;}
    if(magAmmo[curWeapon]==0)startReload();
  }
  void releaseCharge(){
    Weapons.W w=weapon();if(w.kind!=Weapons.Kind.CHARGE||charge<0.25f){charge=0;return;}
    if(magAmmo[curWeapon]<=0){charge=0;startReload();return;}
    magAmmo[curWeapon]--;matchShots++;syncShot(System.currentTimeMillis());float power=0.4f+0.6f*Math.min(1f,charge);charge=0;
    muzzleAt=System.currentTimeMillis();fx.trauma=Math.min(1f,fx.trauma+0.5f);vibrate(90);SoundFx.playWeapon(soundOn,w);
    boolean any=false;
    for(Target t:new ArrayList<Target>(targets)){if(!t.alive)continue;
      boolean[] head={false};Target at=targetAt(aimX(),aimY(),head);
      float d=(float)Math.hypot(t.x-aimX(),(t.y-aimY())*1.4f);
      if(d<0.10f*targetScale(t)){applyDamageToTarget(t,GameLogic.damage(w,t.depth,head[0]&&at==t)*power,head[0]&&at==t,w);any=true;}} // piercing: all in line
    if(!any)burst(aimX(),aimY(),0xFF80CBC4,10,0.2f);
    if(magAmmo[curWeapon]==0)startReload();}
  void toggleVoice(){
    if(!voiceOn){
      if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
          !=PackageManager.PERMISSION_GRANTED){
        requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},11);
        toast("Allow microphone — voice turns on by itself after you allow it");return;}
      voiceOn=true;voiceFailed=false;applyVoiceRouting(true);
      if(videoCall!=null){
        if(videoCall.ensureMic(true))
          toast(videoCall.iceConnected?"Voice chat ON — your mic is LIVE to "+peerDisplay()
            :"Voice ON — mic goes live as the call connects");
        else{voiceFailed=true;
          toast("Mic could not start on this phone — tap VOICE to retry, or test it in SETTINGS > MORE OPTIONS > MIC TEST");}}
      else toast("Voice ON — mic goes live when Live Room connects (both must allow camera)");
    }else{voiceOn=false;micLive=false;micLevel=0;applyVoiceRouting(false);
      if(videoCall!=null)videoCall.setMic(false);
      toast("Voice chat OFF — mic muted");}}
  void toggleMicTest(){
    if(micTestOn){stopMicTest("Mic test stopped.");return;}
    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
        !=PackageManager.PERMISSION_GRANTED){
      micTestPending=true;
      requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},11);
      toast("Allow microphone to test it");return;}
    startMicTest();}
  void startMicTest(){
    stopMicTest(null);micTestOn=true;micTestLevel=0;
    micTestResult="Listening 5s — speak now…";
    micTestThread=new Thread(new Runnable(){public void run(){
      AudioRecord rec=null;float peak=0;
      try{int rate=16000;
        int min=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT);
        rec=new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION,rate,
          AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,4096));
        if(rec.getState()!=AudioRecord.STATE_INITIALIZED)
          throw new IllegalStateException("mic busy or unavailable");
        rec.startRecording();
        byte[] buf=new byte[2048];long end=System.currentTimeMillis()+5000;
        while(micTestOn&&System.currentTimeMillis()<end){
          int n=rec.read(buf,0,buf.length);
          if(n>0){float lv=VoiceLogic.rmsLevel(buf,n);
            micTestLevel=VoiceLogic.smooth(micTestLevel,lv);
            if(lv>peak)peak=lv;}
          else Thread.sleep(20);}
        micTestResult=!micTestOn?"Mic test stopped."
          :peak>0.16f?"Mic works ✓ — your voice was heard clearly."
          :peak>0.05f?"Mic hears a little — speak closer / check mic hole."
          :"No voice heard ✗ — check mic permission and that nothing covers the mic.";
      }catch(final Exception e){
        micTestResult="Mic test failed: "+e.getMessage()+" — tap MIC TEST to retry.";
      }finally{micTestOn=false;micTestLevel=0;
        try{if(rec!=null){rec.stop();rec.release();}}catch(Exception e){}}}});
    micTestThread.start();}
  void stopMicTest(String msg){
    micTestOn=false;
    if(msg!=null)micTestResult=msg;}
  void syncShot(long now){if(multi&&net!=null&&now-lastShotSyncAt>=90){
      lastShotSyncAt=now;net.send("SHOT|"+curWeapon);}}
  void throwGrenade(){throwAt=System.currentTimeMillis();
    if(multi&&net!=null)net.send("GRENADE|"+grenadeType);
    if(grenadeType.equals("smoke")){if(grenades<=0){addText(.5f,.7f,"No grenades — scan floor",0xFFFFCC80);return;}
      grenades--;smokeUntil=System.currentTimeMillis()+7000;addFeed("Smoke! Bots/enemy accuracy down 7s");
      SoundFx.play(soundOn,"scan");burst(aimX(),aimY(),0xFFB0BEC5,40,0.35f);
      if(multi&&net!=null)net.send("SMOKE");return;}
    if(grenadeType.equals("flash")){if(grenades<=0){addText(.5f,.7f,"No grenades — scan floor",0xFFFFCC80);return;}
      grenades--;SoundFx.play(soundOn,"lock");burst(aimX(),aimY(),0xFFFFFFFF,30,0.4f);
      for(Target t:targets)if(t.bot){t.shootT+=2.5f;t.slowUntil=System.currentTimeMillis()+2500;}
      addFeed("Flash! Bots stunned 2.5s");if(multi&&net!=null)net.send("FLASH");return;}
    if(grenades<=0){addText(.5f,.7f,"No grenades — scan floor for pickups",0xFFFFCC80);SoundFx.play(soundOn,"empty");return;}
    grenades--;SoundFx.play(soundOn,"launch");vibrate(40);
    boolean[] head={false};Target t=targetAt(aimX(),aimY(),head);
    Weapons.W gw=new Weapons.W("throw","Grenade",Weapons.Kind.SPLASH_ARC,130,1,60,1,0,0,0,1,600,170,40,30,1,0,false,0xFFFFF176,"");
    projs.add(new Proj(.3f,.88f,t!=null?t.x:aimX(),t!=null?t.y:aimY(),0.85f,gw,t,false));
    addFeed("Grenade thrown! ("+grenades+" left)");}
  float reloadProgress(long now){if(!reloading)return 0;
    long total=Math.max(1,reloadEnd-reloadStartedAt);
    return Math.max(0f,Math.min(1f,(now-reloadStartedAt)/(float)total));}
  void startReload(){Weapons.W w=weapon();if(reloading||w.kind==Weapons.Kind.MELEE)return;
    if(magAmmo[curWeapon]>=w.mag)return;
    if(reserveAmmo[curWeapon]<=0){
      if(GameLogic.emergencyAmmoDue(w,magAmmo[curWeapon],reserveAmmo[curWeapon],lastEmergencyAmmoAt,System.currentTimeMillis())){
        grantEmergencyAmmo();return;}
      addText(.5f,.7f,"No reserve — SCAN FLOOR: ammo guaranteed",0xFFFF5252);scanFloor();return;}
    reloading=true;reloadStartedAt=System.currentTimeMillis();reloadSoundStage=0;
    reloadEnd=reloadStartedAt+(long)(w.reloadSec*1000*GameLogic.perkReloadFactor(perk));SoundFx.play(soundOn,"reload");}
  void finishReload(){int[] r=GameLogic.reload(magAmmo[curWeapon],reserveAmmo[curWeapon],weapon().mag);
    magAmmo[curWeapon]=r[0];reserveAmmo[curWeapon]=r[1];reloading=false;addText(.5f,.72f,"Reloaded",0xFFA5D6A7);}
  void grantEmergencyAmmo(){
    Weapons.W w=weapon();int add=GameLogic.emergencyAmmoGrant(w);if(add<=0)return;
    lastEmergencyAmmoAt=System.currentTimeMillis();reserveAmmo[curWeapon]+=add;
    addText(.5f,.68f,"EMERGENCY AMMO +"+add+" — reloading",0xFF69F0AE);
    addFeed("Emergency ammo delivered: +"+add+" "+w.name);SoundFx.play(soundOn,"pickup");startReload();}
  void scanFloor(){long now=System.currentTimeMillis();
    if(scanStart>0)return;
    if(pendingPickup!=null){collectPickup();return;} // scan button never dead-ends on a waiting crate
    long cooldown=GameLogic.scanCooldownMs(weapon(),magAmmo[curWeapon],reserveAmmo[curWeapon]);
    if(now-lastScanAt<cooldown){
      long left=(cooldown-(now-lastScanAt)+999)/1000;
      addText(.5f,.74f,"Scanner ready in "+left+"s"+(GameLogic.ammoEmpty(weapon(),magAmmo[curWeapon],reserveAmmo[curWeapon])?" — emergency ammo coming":""),0xFFFFCC80);return;}
    scanStart=now;SoundFx.play(soundOn,"scan");addFeed("Scanning floor for pickups...");}
  void collectPickup(){if(pendingPickup==null)return;
    switch(pendingPickup){
      case AMMO:{Weapons.W cw=weapon();int add=GameLogic.ammoGrant(cw,magAmmo[curWeapon],reserveAmmo[curWeapon]);
        reserveAmmo[curWeapon]+=add;
        // Reserve refill: no basic weapon is left at zero after an ammo crate.
        for(int i=0;i<Weapons.ALL.size();i++){Weapons.W bw=Weapons.ALL.get(i);
          if(GameLogic.isBasicAmmo(bw)&&magAmmo[i]+reserveAmmo[i]<bw.mag)reserveAmmo[i]=bw.mag-magAmmo[i];}
        addText(pickupX,pickupY-.1f,"+"+add+" "+cw.name+" ammo",0xFFA5D6A7);
        if(magAmmo[curWeapon]<=0)startReload();break;}
      case MISSILE:{int mi=Weapons.indexOf("missile");reserveAmmo[mi]+=2;addText(pickupX,pickupY-.1f,"+2 Missiles",0xFFFF8A65);break;}
      case MEDKIT:{int heal=perk.equals("medic")?280:180;playerHp=Math.min(500,playerHp+heal);addText(pickupX,pickupY-.1f,"+"+heal+" HP",0xFF69F0AE);break;}
      case ARMOR:{playerArmor=Math.min(200,playerArmor+120);addText(pickupX,pickupY-.1f,"+120 Armor",0xFF80DEEA);break;}
      case GRENADE:{grenades+=2;addText(pickupX,pickupY-.1f,"+2 Grenades",0xFFFFF176);break;}}
    SoundFx.play(soundOn,"pickup");vibrate(60);burst(pickupX,pickupY,0xFFFFD740,18,0.3f);pendingPickup=null;pendingSince=0;}

  // ---------- Frame update ----------
  void frame(){long now=System.currentTimeMillis();
    micLive=VoiceLogic.micLive(voiceState()); // v2.7.1 indicator never lies
    micLevel=VoiceLogic.smooth(micLevel,micLive?micLevel:0);
    peerLevel=VoiceLogic.smooth(peerLevel,peerLevel*0.9f);float dt=Math.min(0.05f,(now-lastFrame)/1000f);lastFrame=now;
    fpsCount++;if(now-fpsAt>=1000){fpsShown=fpsCount;fpsCount=0;fpsAt=now;}
    if(screen==Screen.SPLASH&&now-splashAt>1200)screen=nameSet?Screen.MENU:Screen.NAME_SETUP;
    if(screen!=lastScreen){lastScreen=screen;screenChangedAt=now;
      MusicFx.track(screen==Screen.GAME?(nightEffective?"night":"battle"):"menu");
      if(screen!=Screen.GAME)stopEffects("screen-change");}
    fx.tick(dt,activeGameplay());
    if(activeGameplay())updateGame(dt,now);
    updateNightEffective("",false);
    publicTick(now);
    if(multi&&net!=null&&net.isConnected()
        &&BotLogic.peerTimedOut(lastPeerMsgAt,now,true)&&!peerTimeoutWarned){
      peerTimeoutWarned=true;
      addFeed("Connection lost — reconnecting automatically. PAUSE > RECONNECT if it stays.");
      toast("Connection lost — reconnecting...");}
    if(now-lastProfilePublish>45000)publishProfileUpdate();
    if(now-lastChatRetry>15000){lastChatRetry=now;retryPendingChat();}
    boolean wantBar=screen==Screen.CHAT_THREAD||(screen==Screen.GAME&&chatOpen&&!paused);
    if(chatBar!=null&&(chatBar.getVisibility()==View.VISIBLE)!=wantBar)
      chatBar.setVisibility(wantBar?View.VISIBLE:View.GONE);
    if(multi&&connectKind.equals("online")&&inMatch&&now-lastNetCheck>4000){lastNetCheck=now;
      boolean online=hasInternet();
      if(!online&&wasOnline)addFeed("Internet lost! Relay will reconnect automatically. Direct link may keep working.");
      if(online&&!wasOnline)addFeed("Internet back — reconnecting relay...");
      wasOnline=online;}
    if(screen==Screen.RESULT){ // victory confetti only; no shake/heartbeat/vibration
      for(Particle pt:new ArrayList<Particle>(parts)){pt.life-=dt;pt.x+=pt.vx*dt;pt.y+=pt.vy*dt;pt.vy+=0.05f*dt;if(pt.life<=0)parts.remove(pt);}}
    view.invalidate();}
  void updateGame(float dt,long now){
    Weapons.W w=weapon();
    zoom+= ((aimHeld?w.zoom:1f)-zoom)*Math.min(1f,dt*10);
    /* trauma/recoil decay owned by fx.tick in frame() */
    if(fireHeld){spinUp+=dt;if(w.kind==Weapons.Kind.CHARGE)charge=Math.min(1.2f,charge+dt);
      else if(w.auto||autoFire||w.kind==Weapons.Kind.BEAM||w.kind==Weapons.Kind.CONE)tryFire();}
    else{spinUp=Math.max(0,spinUp-dt*2);}
    adsBlend=AnimLogic.adsBlend(adsBlend,aimHeld,dt);
    if(reloading){float rp=reloadProgress(now);
      int ss=AnimLogic.soundStage(rp);
      if(ss>reloadSoundStage){reloadSoundStage=ss;
        SoundFx.play(soundOn,ss>=3?"lock":"click");} // mag-out / mag-in / ready clicks
      if(now>=reloadEnd)finishReload();}
    if(inMatch&&now-lastKillcamAt>=100){lastKillcamAt=now;
      int n=targets.size();float[] kx=new float[n],ky=new float[n],kh=new float[n];
      for(int i=0;i<n;i++){kx[i]=targets.get(i).x;ky[i]=targets.get(i).y;kh[i]=targets.get(i).hp;}
      killcam.record(now,aimX(),aimY(),playerHp,kx,ky,kh,curWeapon);}
    // lock-on
    if(w.kind==Weapons.Kind.HOMING){boolean[] h={false};Target t=targetAt(aimX(),aimY(),h);
      if(t!=null&&t.alive){lockTime+=dt;if(lockTime>0.8f&&locked!=t){locked=t;SoundFx.play(soundOn,"lock");addText(t.x,t.y-.24f,"LOCKED",0xFFFF5252);}}
      else{lockTime=0;if(locked!=null&&!locked.alive)locked=null;}}
    // scan floor
    if(scanStart>0&&now-scanStart>1100){scanStart=0;lastScanAt=now;pendingSince=now;
      pendingPickup=GameLogic.scanPickup(rnd,playerHp/500f,weapon(),magAmmo[curWeapon],reserveAmmo[curWeapon]);
      pickupX=0.34f+rnd.nextFloat()*0.32f;pickupY=0.70f+rnd.nextFloat()*0.07f;
      addFeed("Pickup found: "+pendingPickup.name()+" — tap it (auto-collects in 8s)");SoundFx.play(soundOn,"pickup");}
    if(pendingPickup!=null&&pendingSince>0&&now-pendingSince>8000){
      addFeed("Pickup auto-collected: "+pendingPickup.name());collectPickup();}
    if(GameLogic.emergencyAmmoDue(weapon(),magAmmo[curWeapon],reserveAmmo[curWeapon],lastEmergencyAmmoAt,now))
      grantEmergencyAmmo();
    // targets move / bots shoot
    for(Target t:targets){
      if(!t.alive){ // v2.6: deathmatch/spectator bots respawn and keep fighting
        if(t.bot&&(spectating||matchType.equals("dm")||multi)&&BotLogic.respawnDue(false,t.diedAt,now)){
          t.alive=true;t.hp=t.maxHp;t.armor=0;t.x=t.baseX;t.y=t.baseY;t.flash=0;
          t.shootT=1.2f+rnd.nextFloat();addText(t.x,t.y-.22f,t.name+" is back!",0xFF69F0AE);
          burst(t.x,t.y,0xFF69F0AE,16,0.3f);}
        continue;}
      t.flash=Math.max(0,t.flash-dt*5);
      if(now<t.burnUntil){t.hp-=14f*dt;if(rnd.nextFloat()<0.5f)burst(t.x,t.y,0xFFFF7043,2,0.15f);
        if(t.hp<=0)applyDamageToTarget(t,1,false,"Burn");}
      boolean slowed=now<t.slowUntil;float sp=(slowed?0.35f:1f)*(0.55f+difficulty*0.3f);
      if(t.bot&&multi&&!amHost){/* host-simulated: position/hp arrive via BOTSTATE */}
      else if(t.bot){t.phase+=dt*sp;
        t.x=GameLogic.clamp(t.baseX+(float)Math.sin(t.phase*1.3f)*0.16f,0.08f,0.92f);
        t.y=GameLogic.clamp(t.baseY+(float)Math.sin(t.phase*2.1f)*0.05f,0.18f,0.72f);
        t.depth=GameLogic.clamp(13f+(float)Math.sin(t.phase*0.7f)*5f,6f,22f);
        if(spectating&&now>roundEndAt){ // v2.6: bots genuinely fight EACH OTHER
          t.shootT-=dt*(slowed?0.4f:1f);
          if(t.shootT<0.55f&&t.shootT>0)t.telegraph=1f;else t.telegraph=0;
          if(t.shootT<=0){t.shootT=BotLogic.shotIntervalSec(difficulty,rnd);t.telegraph=0;
            t.muzzleAt=now;SoundFx.play(soundOn,"shot");
            boolean[] aliveArr=new boolean[targets.size()];
            for(int i2=0;i2<targets.size();i2++)aliveArr[i2]=targets.get(i2).alive;
            int foeIdx=BotLogic.pickOpponent(targets.indexOf(t),aliveArr,(int)(now/700));
            if(foeIdx>=0){Target foe=targets.get(foeIdx);
              tracers.add(new Tracer(t.x,t.y-0.04f,foe.x,foe.y,Weapons.ALL.get(t.weaponIdx).color));
              if(rnd.nextFloat()<BotLogic.hitChanceVsBot(difficulty))
                damageBotByBot(t,foe,BotLogic.damageVsBot(Weapons.ALL.get(t.weaponIdx),rnd));
              else addText(foe.x,foe.y-.20f,"Missed!",0xFFB0BEC5);}}}
        else if(now>roundEndAt&&playerHp>0){t.shootT-=dt*(slowed?0.4f:1f);
          if(t.shootT<0.55f&&t.shootT>0)t.telegraph=1f;else t.telegraph=0;
          if(t.shootT<=0){t.shootT=(2.6f-difficulty*0.55f)+rnd.nextFloat()*1.4f;t.telegraph=0;
            float dodgeFactor=1f-Math.min(0.75f,(float)Math.hypot(dodgeX,dodgeY)*(perk.equals("swift")?1.1f:0.8f));
            if(inCover!=null)dodgeFactor*=0.35f; if(crouch)dodgeFactor*=0.7f;
            if(now<decoyUntil)dodgeFactor*=0.25f; if(now<smokeUntil)dodgeFactor*=0.4f;
            if(perk.equals("silent"))dodgeFactor*=0.8f;
            float hitChance=(0.30f+difficulty*0.16f)*dodgeFactor;
            SoundFx.play(soundOn,"shot");
            if(rnd.nextFloat()<hitChance){float bd=16+rnd.nextFloat()*22;
              if(multi&&amHost&&rnd.nextFloat()<0.5f&&net!=null)net.send("HIT|"+bd+"|0|"+t.name);
              else damagePlayer(bd,t.name,t.x);}
            else addText(.5f+(rnd.nextFloat()-.5f)*.3f,.55f,"Missed you!",0xFFB0BEC5);}}}
      else{ // remote opponent avatar follows their dodge position
        t.x=GameLogic.clamp(0.5f+remoteDodgeX*0.34f,0.08f,0.92f);
        t.y=GameLogic.clamp(0.46f+remoteDodgeY*0.16f,0.18f,0.72f);}}
    // projectiles
    for(Proj p:new ArrayList<Proj>(projs)){p.t+=dt;
      if(p.homing&&p.tgt!=null&&p.tgt.alive){p.tx=p.tgt.x;p.ty=p.tgt.y;}
      float k=Math.min(1f,p.t/p.dur);
      p.x+=(p.tx-p.x)*Math.min(1f,dt*(p.homing?3.2f:6f));p.y+=(p.ty-p.y)*Math.min(1f,dt*(p.homing?3.2f:6f));
      if(rnd.nextFloat()<0.7f)parts.add(new Particle(p.x,p.y,(rnd.nextFloat()-.5f)*.05f,0.05f,0.35f,p.w.color,4));
      if(k>=1f||(p.tgt!=null&&Math.hypot(p.x-p.tx,p.y-p.ty)<0.02f&&p.t>0.25f)){
        projs.remove(p);explode(p);}}
    for(Particle p:new ArrayList<Particle>(parts)){p.life-=dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=0.12f*dt;if(p.life<=0)parts.remove(p);}
    for(FloatText t:new ArrayList<FloatText>(texts)){t.life-=dt*0.9f;t.y-=dt*0.07f;if(t.life<=0)texts.remove(t);}
    // v2: aim assist NEVER moves the crosshair — it is fire-time hitbox magnetism only.
    for(Tracer tr:new ArrayList<Tracer>(tracers)){tr.life-=dt;if(tr.life<=0)tracers.remove(tr);}
    if(matchType.equals("dm")&&GameLogic.dmTimeUp(dmTimeIdx,matchStart,now)){endMatch(tagsP>tagsO);return;}
    if(now<playerBurnUntil&&playerHp>0){playerHp-=10f*dt;if(playerHp<=0)damagePlayer(1,"Burn");}
    // low-HP heartbeat
    fx.lowHpPulse=(playerHp>0&&playerHp<170)?0.55f+0.45f*(float)Math.sin(now/160.0):0f;
    if(playerHp>0&&playerHp<170&&now-fx.heartbeatAt>950){fx.heartbeatAt=now;vibrate(55);SoundFx.play(soundOn,"hurt");}
    // net ping measure
    if(multi&&net!=null&&net.isConnected()&&now-lastNetPing>2000){lastNetPing=now;net.send("NETPING|"+now);}
    if(multi&&amHost&&net!=null&&net.isConnected()&&now-lastBotStateSend>250){lastBotStateSend=now;
      for(int i=1;i<targets.size();i++){Target b=targets.get(i);
        net.send("BOTSTATE|"+(i-1)+"|"+b.hp+"|"+(b.alive?1:0)+"|"+b.x+"|"+b.y+"|"+b.depth);}}
    // send state
    if(multi&&net!=null&&net.isConnected()&&now-lastStateSend>110){lastStateSend=now;
      net.send(VisibleLogic.encodeState(dodgeX,dodgeY,playerHp,playerArmor,shield.up(now)?shield.hp:0,inCover!=null,crouch,curWeapon,reloading,aimHeld&&inCover!=null,now<decoyUntil));}
  }
  float remoteDodgeX=0,remoteDodgeY=0;
  void explode(Proj p){
    burst(p.tx,p.ty,p.w.color,p.w.splash>0?34:12,0.4f);SoundFx.play(soundOn,p.w.splash>0?"boom":SoundFx.weaponSound(p.w));
    if(p.w.splash>0){fx.trauma=Math.min(1f,fx.trauma+0.4f);vibrate(80);}
    for(Target t:targets){if(!t.alive)continue;
      float px=(float)Math.hypot((t.x-p.tx)*900f,(t.y-p.ty)*900f);
      if(p.w.splash>0){float d=GameLogic.splashDamage(p.w,px);
        if(d>0)applyDamageToTarget(t,d,false,p.w);}
      else if(t==p.tgt||px<70f){boolean[] h={false};targetAt(p.tx,p.ty,h);
        applyDamageToTarget(t,GameLogic.damage(p.w,t.depth,h[0]),h[0],p.w);}}}

  void applyTorch(){applyCameraSettings();}
  String statsLine(){return "Matches "+prefs.getInt("stat_matches",0)+" • Wins "+prefs.getInt("stat_wins",0)+
    " • Tags "+prefs.getInt("stat_tags",0)+" • Best streak "+prefs.getInt("stat_best_streak",0);}
  // ---------- Networking actions ----------
  NetPeer.Listener netListener=new NetPeer.Listener(){
    public void onMessage(final String m){ui.post(new Runnable(){public void run(){handleNet(m);}});}
    public void onStatus(final String s){ui.post(new Runnable(){public void run(){netStatus=s;}});}
    public void onConnected(final String name){ui.post(new Runnable(){public void run(){connecting=false;
      multi=true;lobby.guestJoin();lastPeerMsgAt=System.currentTimeMillis();peerTimeoutWarned=false;
      netStatus="Connected to "+name+" — in the lobby.";publicState=netStatus;addFeed(name+" joined the lobby");
      if(screen!=Screen.GAME&&screen!=Screen.RESULT)screen=Screen.LOBBY;
      requestCamera();maybeStartCamera();
      liveRoom.peerConsent=false;
      if(!liveRoomAllowed()){liveRoom.myConsent=false;liveRoom.state=LiveRoomLogic.State.OFF;}
      if(net!=null){net.send(lobby.encode(matchType,dmTimeIdx));
        net.send("CAMCONSENT|"+(liveRoom.myConsent?1:0));
        net.send("PROFILEUP|"+SocialSync.encodeProfileUpdate(myProfile()));
        if(myReady)net.send("READY|1");} // ready tapped before connect survives
      // Joining alone NEVER starts: host presses START (auto-start still waits for READY).
      if(amHost&&lobby.shouldAutoStart())hostStartMatch();
      }});}
    public void onError(final String s){ui.post(new Runnable(){public void run(){connecting=false;netStatus=s;toast(s);
      if(publicMode&&!inMatch){publicState=s;
        if(roomCode.length()>0&&!publicHosting)publicFailed.add(roomCode);
        if(screen==Screen.HOST_WAIT||screen==Screen.LOBBY){screen=Screen.PUBLIC;
          connecting=false;publicSearch();}}}});}};
  void handleNet(String m){lastPeerMsgAt=System.currentTimeMillis();peerTimeoutWarned=false;String[] p=m.split("\\|");
    try{
    if(p[0].equals("START")){matchType=p.length>1?p[1]:"elim";
      if(p.length>2)try{dmTimeIdx=Integer.parseInt(p[2]);}catch(Exception e){}
      if(p.length>3)try{lobby.setSize(Integer.parseInt(p[3]));}catch(Exception e){}
      if(p.length>4)lobby.botFill=p[4].equals("1");
      lobby.phase=MatchLobby.Phase.STARTED;if(net!=null)net.stopPublic();publicHosting=false;
      if(!inMatch)startMatch(true);}
    else if(p[0].equals("LOBBY")){String[] typeOut={matchType};
      int[] r=lobby.applyRemote(m,typeOut);
      if(r!=null){matchType=typeOut[0];dmTimeIdx=r[1];
        if(screen!=Screen.GAME&&screen!=Screen.RESULT)screen=Screen.LOBBY;}}
    else if(p[0].equals("CAMCONSENT")){boolean c=p.length>1&&p[1].equals("1")&&liveRoomAllowed();
      liveRoom.setPeerConsent(c);
      addFeed(peerDisplay()+(c?" allowed live room camera":" turned live room camera OFF"));
      if(c)maybeStartLiveRoom();else if(videoCall!=null)stopLiveRoom(false);}
    else if(p[0].equals("CAMOFF")){liveRoom.setPeerConsent(false);
      addFeed(peerDisplay()+" turned camera OFF — hologram mode");
      if(videoCall!=null)stopLiveRoom(false);}
    else if(p[0].equals("RTCICE")){if(videoCall!=null)videoCall.onRemoteSignal(m);
      else pendingRtc.add(m);}
    else if(p[0].equals("RTC")){String full=rtcAsm.feed(m);
      if(full!=null){if(videoCall!=null)videoCall.onRemoteSignal(full);else pendingRtc.add(full);}}
    else if(p[0].equals("READY")){boolean r=p.length>1&&p[1].equals("1");
      lobby.setGuestReady(r);addFeed(peerDisplay()+(r?" is READY":" is not ready"));
      if(amHost&&lobby.shouldAutoStart())hostStartMatch();}
    else if(p[0].equals("BOTSTATE")&&p.length>=7&&!amHost){
      try{int bi=Integer.parseInt(p[1])+1;
        if(bi>=1&&bi<targets.size()){Target b=targets.get(bi);
          b.hp=Float.parseFloat(p[2]);b.alive=p[3].equals("1");
          b.x=Float.parseFloat(p[4]);b.y=Float.parseFloat(p[5]);b.depth=Float.parseFloat(p[6]);}
      }catch(Exception e){}}
    else if(p[0].equals("HITBOT")&&p.length>=5&&amHost){
      try{int bi=Integer.parseInt(p[1])+1;
        if(bi>=1&&bi<targets.size()&&targets.get(bi).alive){
          Target b=targets.get(bi);float[] rr=GameLogic.applyArmor(Float.parseFloat(p[2]),b.armor);
          b.armor=rr[1];b.hp-=rr[0];b.flash=1f;
          if(b.hp<=0){b.hp=0;b.alive=false;tagsO++;addFeed(peerDisplay()+" tagged "+b.name);
            GameLogic.refillAllAmmo(magAmmo,reserveAmmo);if(net!=null)net.send("REFILL");
            winsCheckAfterTag(b);}}
      }catch(Exception e){}}
    else if(p[0].equals("STATE")){VisibleLogic.RemoteState rs=VisibleLogic.parseState(p);
      if(rs!=null){remoteDodgeX=rs.dodgeX;remoteDodgeY=rs.dodgeY;
        remoteShieldHp=rs.shieldHp;remoteCover=rs.cover;remoteCrouch=rs.crouch;
        remoteReloading=rs.reloading;remotePeek=rs.peek;remoteDecoy=rs.decoy;
        if(VisibleLogic.validWeaponIdx(rs.weaponIdx,Weapons.ALL.size())
            &&rs.weaponIdx!=remoteWeaponIdx){remoteWeaponIdx=rs.weaponIdx;
          remoteSwitchAt=System.currentTimeMillis();
          addFeed(peerDisplay()+" switched to "+Weapons.ALL.get(remoteWeaponIdx).name);}
        if(!targets.isEmpty()&&!targets.get(0).bot){targets.get(0).hp=rs.hp;
          targets.get(0).armor=rs.armor;targets.get(0).weaponIdx=remoteWeaponIdx;
          if(targets.get(0).hp>0)targets.get(0).alive=true;}}}
    else if(p[0].equals("HIT")&&p.length>=4){damagePlayer(Float.parseFloat(p[1]),peerDisplay());
      addFeed(peerDisplay()+" hit you with "+p[3]+(p[2].equals("1")?" (headshot)":""));}
    else if(p[0].equals("DEAD")){ // opponent confirmed tagged out (any cause)
      if(!targets.isEmpty()&&!targets.get(0).bot&&targets.get(0).alive){
        Target t=targets.get(0);t.hp=0;t.alive=false;t.diedAt=System.currentTimeMillis();
        tagsP++;GameLogic.refillAllAmmo(magAmmo,reserveAmmo);grenades=Math.max(grenades,2);
        addFeed("You tagged "+t.name);SoundFx.play(soundOn,"tag");winsCheckAfterTag(t);}}
    else if(p[0].equals("REFILL")){GameLogic.refillAllAmmo(magAmmo,reserveAmmo);grenades=Math.max(grenades,2);
      addText(.5f,.60f,"AMMO REFILLED — BOTH PLAYERS",0xFF69F0AE);}
    else if(p[0].equals("CHAT")&&p.length>=2)addFeed(peerDisplay()+": "+p[1]);
    else if(p[0].equals("CHAT2")&&p.length>=2){
      SocialSync.Msg cm=SocialSync.decodeChat(m.substring(6));
      if(cm!=null)receiveChat(cm);}
    else if(p[0].equals("CHATACK")&&p.length>=2){
      if(chatStore.applyAck(p[1]))savePrefs();}
    else if(p[0].equals("PROFILEUP")&&p.length>=2){
      String payload=m.substring(10);
      if(SocialSync.applyProfileUpdate(friends,payload,playerId)==1){
        savePrefs();ProfileSocial.Profile f=friends.get(0);
        if(net!=null)net.peerName=f.name;
        if(!targets.isEmpty()&&!targets.get(0).bot)targets.get(0).name=f.name;
        addFeed("Friend profile auto-updated: "+f.name);}
      else{ // not a friend (public): still show their current name
        SocialSync.Msg dummy=null;
        ProfileSocial.Profile up=SocialSync.decodeProfileUpdate(payload,null);
        if(up!=null&&net!=null){net.peerName=up.name;
          if(!targets.isEmpty()&&!targets.get(0).bot)targets.get(0).name=up.name;}}}
    else if(p[0].equals("NETPING")&&net!=null)net.send("NETPONG|"+(p.length>1?p[1]:"0"));
    else if(p[0].equals("NETPONG")&&p.length>1)netPingMs=(int)(System.currentTimeMillis()-Long.parseLong(p[1]));
    else if(p[0].equals("FLASH")){flashScreenUntil=System.currentTimeMillis()+1600;addFeed("Flashed by opponent!");}
    else if(p[0].equals("SMOKE")){smokeUntil=System.currentTimeMillis()+7000;addFeed("Opponent used smoke");}
    else if(p[0].equals("EFFECT")&&p.length>1){long en=System.currentTimeMillis();
      if(p[1].equals("burn")){playerBurnUntil=en+3000;addFeed("You are BURNING!");}
      else if(p[1].equals("flash")){flashScreenUntil=en+1600;addFeed("Flashed by opponent!");}
      else if(p[1].equals("smoke")){smokeUntil=en+5000;addFeed("Opponent smoke!");}
      else if(p[1].equals("stun")||p[1].equals("emp")||p[1].equals("slow")){playerSlowUntil=en+2500;addFeed("Slowed by opponent ("+p[1]+")");}
      else if(p[1].equals("knockback")){dodgeX=GameLogic.clamp(dodgeX+(rnd.nextFloat()-.5f)*1.2f,-1f,1f);addFeed("Knocked back!");}}
    else if(p[0].equals("SHOT")&&p.length>=2){ // opponent firing: muzzle + tracer visible
      try{int wi=Integer.parseInt(p[1]);
        if(VisibleLogic.validWeaponIdx(wi,Weapons.ALL.size()))remoteWeaponIdx=wi;}catch(Exception e){}
      remoteMuzzleAt=System.currentTimeMillis();
      if(!targets.isEmpty()){Target t=targets.get(0);
        tracers.add(new Tracer(viewpoint.viewX(t.x,t.depth),viewpoint.viewY(t.y,t.depth),
          0.5f+(rnd.nextFloat()-.5f)*0.2f,0.55f,Weapons.ALL.get(remoteWeaponIdx).color));}
      SoundFx.play(soundOn,"shot");}
    else if(p[0].equals("GRENADE")&&p.length>=2){ // thrown grenade arc visible to me too
      String gt=p[1];long gn=System.currentTimeMillis();
      float sx=targets.isEmpty()?0.5f:viewpoint.viewX(targets.get(0).x,targets.get(0).depth);
      float sy=targets.isEmpty()?0.46f:viewpoint.viewY(targets.get(0).y,targets.get(0).depth);
      Weapons.W gw=Weapons.byId(gt.equals("smoke")?"smoke_grenade":gt.equals("flash")?"flash_grenade":"frag_grenade");
      projs.add(new Proj(sx,sy,0.5f,0.72f,0.95f,gw,null,false));
      addFeed(peerDisplay()+" threw a "+gt+" grenade!");SoundFx.play(soundOn,"throw");}
    else if(p[0].equals("EMOTE")&&p.length>=2){try{remoteEmote=Integer.parseInt(p[1]);
      remoteEmoteAt=System.currentTimeMillis();
      addFeed(peerDisplay()+": "+VisibleLogic.emoteText(remoteEmote));}catch(Exception e){}}
    else if(p[0].equals("SHIELDUP")){addFeed(peerDisplay()+" deployed a SHIELD — flank or break it!");
      SoundFx.play(soundOn,"shieldblock");}
    else if(p[0].equals("DECOYUP")){remoteDecoy=true;
      addFeed(peerDisplay()+" deployed a DECOY hologram!");}
    else if(p[0].equals("MARK")&&p.length>=3){pingX=Float.parseFloat(p[1]);pingY=Float.parseFloat(p[2]);pingMarkAt=System.currentTimeMillis();addFeed("Opponent pinged a spot");}
    else if(p[0].equals("REMATCH")){rematchPeer=true;addFeed("Opponent wants rematch — back to lobby");
      inMatch=false;enterLobby(false);}
    else if(p[0].equals("RESTART")){addFeed("Opponent restarted the match");paused=false;startMatch(true);}
    else if(p[0].equals("QUIT")){toast("Opponent left the match.");goMenu("peer-quit");}
    }catch(Exception e){}}
  void ensureNet(){if(net==null)net=new NetPeer(netListener);net.myName=playerName;}
  String peerDisplay(){return ProfileSocial.dedupeOpponentName(playerName,net!=null?net.peerName:"Opponent");}
  boolean hasInternet(){try{android.net.ConnectivityManager cm=
      (android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
    android.net.NetworkInfo ni=cm==null?null:cm.getActiveNetworkInfo();
    return ni!=null&&ni.isConnected();}catch(Exception e){return true;}}
  boolean onlineGuard(String what){
    if(hasInternet())return true;
    toast("No internet — "+what+" needs internet. Practice and Same Room WiFi work offline.");
    netStatus="No internet connection. Turn on WiFi/mobile data, then retry. Practice/Same Room work offline.";
    publicState=netStatus;return false;}
  // ---------- Auto Public (ephemeral announcements, no database/account) ----------
  void startAutoPublic(){
    if(!onlineGuard("AUTO PUBLIC ONLINE")){screen=Screen.PUBLIC;publicMode=true;publicState=netStatus;return;}
    stopEffects("auto-public");publicMode=true;publicHosting=false;connectKind="online";
    publicFailed.clear();publicRooms.clear();publicHostId=PublicLobby.newHostId(rnd);
    screen=Screen.PUBLIC;publicSearch();}
  void publicSearch(){
    ensureNet();amHost=false;publicHosting=false;publicRooms.clear();
    publicStartedAt=System.currentTimeMillis();
    publicState="Searching for an open public room...";
    netStatus=publicState;
    net.mqttPublic(PublicLobby.TOPIC,null,PublicLobby.ANNOUNCE_EVERY_MS,new NetPeer.TopicCb(){
      public void onTopicMessage(String topic,String payload){
        final PublicLobby.Room room=PublicLobby.decode(payload);if(room==null)return;
        ui.post(new Runnable(){public void run(){
          if(!publicMode||publicHosting||screen!=Screen.PUBLIC)return;
          for(int i=publicRooms.size()-1;i>=0;i--)if(publicRooms.get(i).code.equals(room.code))publicRooms.remove(i);
          if(room.open)publicRooms.add(room);
          publicState="Found "+PublicLobby.selectRooms(publicRooms,System.currentTimeMillis(),publicHostId,matchType,publicFailed).size()
            +" open public room(s) — joining the first...";
        }});}});
  }
  void publicTick(long now){
    if(!publicMode||screen!=Screen.PUBLIC||publicHosting||inMatch)return;
    long elapsed=now-publicStartedAt;
    PublicLobby.Room room=PublicLobby.firstRoom(publicRooms,now,publicHostId,matchType,publicFailed);
    if(room!=null&&elapsed>=PublicLobby.AUTO_JOIN_GRACE_MS){joinPublicRoom(room);return;}
    if(elapsed>=PublicLobby.SEARCH_MS){
      publicState="No open room found — hosting a public room for the next player...";
      publicHost();}
  }
  void joinPublicRoom(PublicLobby.Room room){
    if(net!=null)net.stopPublic();
    publicHosting=false;connectKind="online";
    publicState="Joining "+room.nickname+"'s public room ("+room.code+")...";
    matchType=room.mode;joinRoom(room.code);}
  void publicHost(){
    if(net!=null)net.stopPublic();
    publicHosting=true;connectKind="online";hostRoom();}
  void startPublicAnnouncement(){
    if(net==null)return;
    net.mqttPublic(PublicLobby.TOPIC,new NetPeer.PayloadSupplier(){
      public String get(){
        if(!publicMode||!publicHosting)return null;
        return PublicLobby.encode(roomCode,playerName,matchType,publicHostId,System.currentTimeMillis(),true);
      }},PublicLobby.ANNOUNCE_EVERY_MS,new NetPeer.TopicCb(){
      public void onTopicMessage(String topic,String payload){/* hosting: ignore other rooms */}});
  }
  void hostRoom(){
    if(connecting){toast("Already connecting — wait or cancel first.");return;}
    lobbyPractice=false;if(!connectKind.equals("online")){publicMode=false;publicHosting=false;}
    if(connectKind.equals("online")&&!onlineGuard("ONLINE FAR")){screen=Screen.CONNECT;return;}
    connecting=true;
    ensureNet();amHost=true;roomCode=GameLogic.roomCode(rnd);net.roomCode=roomCode;netIsManual=connectKind.equals("manual");
    screen=Screen.LOBBY;netStatus=publicMode?"Opening your public room...":"Opening room — share the code, then press START when your friend is ready.";
    if(publicMode){publicState=netStatus;publicHostSince=System.currentTimeMillis();startPublicAnnouncement();}
    manualInvite="";manualReply="";
    new Thread(new Runnable(){public void run(){try{net.open();
      if(connectKind.equals("lan")){net.lanHost();}
      else{ // online or manual: learn public address first
        ui.post(new Runnable(){public void run(){netStatus="Finding your public address (STUN)...";}});
        String[] pub=net.discoverPublic();
        String ip=pub!=null?pub[0]:net.localIp();int port=pub!=null?Integer.parseInt(pub[1]):net.localPort();
        manualInvite=GameLogic.inviteEncode(roomCode,ip,port,playerName);
        if(connectKind.equals("manual")){
          ui.post(new Runnable(){public void run(){netStatus="Share your invite code with your friend (any app). Then paste their reply code here.";}});}
        else{net.mode="online";net.startRelay(true);
          String base="tagarena/"+roomCode;
          net.mqttSignal(base+"/host",base+"/guest",manualInvite,new NetPeer.SignalCb(){
            public void onSignal(String payload){String[] inv=GameLogic.inviteDecode(payload);
              if(inv!=null){net.peerName=inv.length>4?inv[4]:"Opponent";net.setPeer(inv[2],Integer.parseInt(inv[3]));}}});}
      }}catch(Exception e){ui.post(new Runnable(){public void run(){netStatus="Failed: "+e.getMessage()+" — retry or use manual invite.";}});}}}).start();}
  void joinRoom(final String code){
    if(connecting){toast("Already connecting — wait or cancel first.");return;}
    lobbyPractice=false;if(!connectKind.equals("online")){publicMode=false;publicHosting=false;}
    if(connectKind.equals("online")&&!onlineGuard("ONLINE FAR")){screen=Screen.CONNECT;return;}
    connecting=true;
    ensureNet();amHost=false;roomCode=code.trim().toUpperCase(Locale.US);net.roomCode=roomCode;netIsManual=false;
    screen=Screen.LOBBY;netStatus="Joining room "+roomCode+"...";
    if(publicMode)publicState=netStatus;
    new Thread(new Runnable(){public void run(){try{net.open();
      if(connectKind.equals("lan"))net.lanJoin();
      else{net.mode="online";net.startRelay(false);
        String[] pub=net.discoverPublic();
        String ip=pub!=null?pub[0]:net.localIp();int port=pub!=null?Integer.parseInt(pub[1]):net.localPort();
        manualInvite=GameLogic.inviteEncode(roomCode,ip,port,playerName);
        String base="tagarena/"+roomCode;
        net.mqttSignal(base+"/guest",base+"/host",manualInvite,new NetPeer.SignalCb(){
          public void onSignal(String payload){String[] inv=GameLogic.inviteDecode(payload);
            if(inv!=null){net.peerName=inv.length>4?inv[4]:"Opponent";net.setPeer(inv[2],Integer.parseInt(inv[3]));}}});}
    }catch(Exception e){ui.post(new Runnable(){public void run(){netStatus="Join failed: "+e.getMessage();}});}}}).start();}
  void manualJoin(final String invite){
    String[] inv=GameLogic.inviteDecode(invite);
    if(inv==null){toast("That invite code is not valid. Copy the full TAGARENA-... code.");return;}
    ensureNet();amHost=false;lobbyPractice=false;publicMode=false;publicHosting=false;
    roomCode=inv[1];net.roomCode=roomCode;netIsManual=true;connectKind="manual";
    screen=Screen.LOBBY;netStatus="Creating your reply code...";
    new Thread(new Runnable(){public void run(){try{net.open();net.peerName=inv.length>4?inv[4]:"Opponent";
      String[] pub=net.discoverPublic();
      String ip=pub!=null?pub[0]:net.localIp();int port=pub!=null?Integer.parseInt(pub[1]):net.localPort();
      manualReply=GameLogic.inviteEncode(roomCode,ip,port,playerName);
      ui.post(new Runnable(){public void run(){netStatus="Send this reply code back to your friend. Waiting for direct connection...";}});
      net.setPeer(inv[2],Integer.parseInt(inv[3]));
    }catch(Exception e){ui.post(new Runnable(){public void run(){netStatus="Failed: "+e.getMessage();}});}}}).start();}
  void shareText(String s){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");
    i.putExtra(Intent.EXTRA_TEXT,s);startActivity(Intent.createChooser(i,"Share invite"));}
  void inputDialog(String title,String hint,String initial,final java.util.function.Consumer<String> ok){
    final EditText et=new EditText(this);et.setHint(hint);if(initial!=null)et.setText(initial);
    new AlertDialog.Builder(this).setTitle(title).setView(et)
      .setPositiveButton("OK",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){ok.accept(et.getText().toString());}})
      .setNegativeButton("Cancel",null).show();}


  // ---------- v2.2 social sync + chat (ephemeral relay, no database) ----------
  String[] socialTopics(){
    List<String> topics=new ArrayList<String>();
    for(ProfileSocial.Profile f:friends){
      topics.add(SocialSync.profileTopic(f.id));
      topics.add(SocialSync.dmTopic(playerId,f.id));}
    if(matchRoomCode.length()>0)topics.add(SocialSync.roomChatTopic(matchRoomCode));
    return topics.toArray(new String[0]);}
  void startSocial(){
    if(socialNet==null)socialNet=new NetPeer(new NetPeer.Listener(){
      public void onMessage(String m){}
      public void onStatus(final String st){ui.post(new Runnable(){public void run(){
        socialStatus=st;}});}
      public void onConnected(String n){}
      public void onError(String st){}});
    socialNet.socialSetTopics(socialTopics(),new NetPeer.TopicCb(){
      public void onTopicMessage(final String topic,final String payload){
        ui.post(new Runnable(){public void run(){handleSocial(topic,payload);}});}});
    publishProfileUpdate();retryPendingChat();}
  void refreshSocialTopics(){startSocial();}
  void profileChanged(){
    profileUpdatedAt=System.currentTimeMillis();savePrefs();publishProfileUpdate();}
  void publishProfileUpdate(){
    lastProfilePublish=System.currentTimeMillis();
    if(socialNet==null||!nameSet)return;
    socialNet.socialPublish(SocialSync.profileTopic(playerId),
      SocialSync.encodeProfileUpdate(myProfile()));}
  void handleSocial(String topic,String payload){
    if(payload.startsWith("TAPROFUP1|")){
      String before=friends.isEmpty()?"":friends.get(0).name;
      if(SocialSync.applyProfileUpdate(friends,payload,playerId)==1){
        savePrefs();
        ProfileSocial.Profile f=friends.get(0);
        toast("Friend profile auto-updated: "+f.name);
        if(chatPeerId.equals(f.id))chatPeerName=f.name;}
      return;}
    if(payload.startsWith("TACHATACK1|")){
      String[] ack=SocialSync.decodeAck(payload);
      if(ack!=null&&chatStore.applyAck(ack[0]))savePrefs();
      return;}
    if(payload.startsWith("TACHAT1|")){
      SocialSync.Msg m=SocialSync.decodeChat(payload);
      if(m!=null)receiveChat(m);
      return;}}
  void receiveChat(SocialSync.Msg m){
    if(m.senderId.equals(playerId))return;
    if(m.thread.startsWith("dm:")){
      // DM thread key is from sender view: dm:<other>. Normalise to dm:<senderId> for me.
      if(ProfileSocial.findById(friends,m.senderId)==null)return; // non-friend DM ignored
      m.thread=SocialSync.threadKeyDm(m.senderId);}
    m.mine=false;
    boolean viewing=(screen==Screen.CHAT_THREAD&&chatThreadKey.equals(m.thread))
      ||(screen==Screen.GAME&&chatOpen&&matchThreadKey.equals(m.thread));
    m.read=viewing;
    if(chatStore.add(m)){
      savePrefs();SoundFx.play(soundOn,"pickup");
      if(!viewing)toast("Chat from "+m.senderName+": "+m.text);
      else addFeed(m.senderName+": "+m.text);
      // ack so sender sees delivered (DM + match room topics)
      String ackTopic=m.thread.startsWith("dm:")
        ?SocialSync.dmTopic(playerId,m.senderId)
        :SocialSync.roomChatTopic(m.thread.substring(6));
      if(socialNet!=null)socialNet.socialPublish(ackTopic,SocialSync.encodeAck(m.id,playerId));
      if(multi&&net!=null&&m.thread.equals(matchThreadKey))
        net.send("CHATACK|"+m.id);}}
  boolean deliverChat(SocialSync.Msg m){
    boolean sent=false;
    if(m.thread.startsWith("dm:")){
      String friendId=m.thread.substring(3);
      if(socialNet!=null)sent=socialNet.socialPublish(
        SocialSync.dmTopic(playerId,friendId),SocialSync.encodeChat(m));}
    else if(m.thread.startsWith("match:")){
      String code=m.thread.substring(6);
      if(multi&&net!=null&&net.isConnected()){net.send("CHAT2|"+SocialSync.encodeChat(m));sent=true;}
      if(socialNet!=null&&socialNet.socialPublish(
          SocialSync.roomChatTopic(code),SocialSync.encodeChat(m)))sent=true;}
    m.pending=!sent;
    return sent;}
  void sendChatMessage(String thread,String rawText){
    String text=SocialSync.sanitizeText(rawText);
    if(text.length()==0){toast("Type a message first.");return;}
    if(thread.startsWith("dm:")&&ProfileSocial.findById(friends,thread.substring(3))==null){
      toast("That friend was removed — chat stopped.");return;}
    SocialSync.Msg m=new SocialSync.Msg(
      SocialSync.newMsgId(playerId,System.currentTimeMillis(),rnd),thread,
      playerId,playerName,text,System.currentTimeMillis(),true);
    m.read=true;
    chatStore.add(m);
    boolean sent=deliverChat(m);
    savePrefs();
    if(!sent)toast(hasInternet()?"Chat queued — sending when relay connects..."
      :"No internet — message queued, sends when you are back online.");
    if(screen==Screen.GAME)addFeed(playerName+": "+text);}
  void retryPendingChat(){
    if(socialNet==null||!socialNet.isSocialConnected())return;
    boolean changed=false;
    for(SocialSync.Msg m:chatStore.pending()){
      if(deliverChat(m))changed=true;}
    if(changed)savePrefs();}
  void sendChatFromInput(){
    if(chatInput==null)return;
    String text=chatInput.getText().toString();
    if(SocialSync.sanitizeText(text).length()==0)return;
    chatInput.setText("");
    if(screen==Screen.CHAT_THREAD)sendChatMessage(chatThreadKey,text);
    else if(screen==Screen.GAME&&chatOpen){
      if(multi)sendChatMessage(matchThreadKey,text);
      else{addFeed(playerName+": "+SocialSync.sanitizeText(text));
        ui.postDelayed(new Runnable(){public void run(){
          if(inMatch)addFeed((targets.isEmpty()?"Bot":targets.get(0).name)+": Let's go!");}},900);}}}
  void openChatThread(String key){
    chatThreadKey=key;
    if(key.startsWith("dm:")){
      chatPeerId=key.substring(3);
      ProfileSocial.Profile f=ProfileSocial.findById(friends,chatPeerId);
      chatPeerName=f!=null?f.name:"Friend";}
    else{chatPeerId="";chatPeerName="Match chat";}
    chatStore.markRead(key);savePrefs();
    screen=Screen.CHAT_THREAD;}
  void shareQrImage(){
    try{
      ProfileSocial.Profile me=myProfile();
      boolean[][] qr=QrCode.encode(ProfileSocial.profileCode(me));
      if(qr==null){shareProfile();return;}
      int scale=18,quiet=4,dim=(qr.length+quiet*2)*scale;
      Bitmap img=Bitmap.createBitmap(dim,dim+170,Bitmap.Config.ARGB_8888);
      Canvas c=new Canvas(img);Paint pp=new Paint(Paint.ANTI_ALIAS_FLAG);
      pp.setColor(0xFF02102E);c.drawRect(0,0,dim,dim+170,pp);
      pp.setColor(0xFFFFFFFF);c.drawRect(0,0,dim,dim,pp);
      pp.setColor(0xFF000000);
      for(int y=0;y<qr.length;y++)for(int x=0;x<qr.length;x++)
        if(qr[y][x])c.drawRect((x+quiet)*scale,(y+quiet)*scale,(x+quiet+1)*scale,(y+quiet+1)*scale,pp);
      pp.setColor(0xFFFFFFFF);pp.setTextAlign(Paint.Align.CENTER);
      pp.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));pp.setTextSize(54);
      c.drawText(me.name+"  •  TagArena AR",dim/2,dim+75,pp);
      pp.setTextSize(38);pp.setColor(0xFF00E5FF);
      c.drawText("Scan or paste my profile code to add me",dim/2,dim+135,pp);
      File f=new File(getCacheDir(),"tagarena-qr.png");
      FileOutputStream out=new FileOutputStream(f);
      img.compress(Bitmap.CompressFormat.PNG,100,out);out.close();
      android.net.Uri uri=android.net.Uri.parse("content://com.shahriar.tagarena.update/"+f.getName());
      Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");
      i.putExtra(Intent.EXTRA_STREAM,uri);
      i.putExtra(Intent.EXTRA_TEXT,ProfileSocial.shareText(me));
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(Intent.createChooser(i,"Share my TagArena AR QR code"));
    }catch(Exception e){toast("QR share failed: "+e.getMessage()+" — code share still works.");shareProfile();}}

  // ---------- v2.1 profile / friends ----------
  ProfileSocial.Profile myProfile(){
    int matches=prefs.getInt("stat_matches",0),wins=prefs.getInt("stat_wins",0),
        kills=prefs.getInt("stat_tags",0),best=prefs.getInt("stat_best_streak",0);
    int xp=ProfileSocial.xpFor(matches,wins,kills,best);
    ProfileSocial.Profile me=new ProfileSocial.Profile(playerId,playerName,avatarIcon,avatarColor,
      ProfileSocial.levelForXp(xp),wins,kills,matches,prefs.getString("stat_fav_weapon",""));
    me.syncSecret=syncSecret;me.updatedAt=profileUpdatedAt;return me;}
  int myXp(){return ProfileSocial.xpFor(prefs.getInt("stat_matches",0),prefs.getInt("stat_wins",0),
    prefs.getInt("stat_tags",0),prefs.getInt("stat_best_streak",0));}
  void copyText(String label,String s){
    try{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
      cm.setPrimaryClip(ClipData.newPlainText(label,s));toast("Copied — paste it anywhere to share.");}
    catch(Exception e){toast("Copy failed: "+e.getMessage());}}
  void shareProfile(){
    ProfileSocial.Profile me=myProfile();
    try{ // profile card image + text via system share sheet
      Bitmap card=Bitmap.createBitmap(1200,630,Bitmap.Config.ARGB_8888);
      Canvas c=new Canvas(card);Paint pp=new Paint(Paint.ANTI_ALIAS_FLAG);
      LinearGradient g=new LinearGradient(0,0,1200,630,0xFF02102E,0xFF0A2A5E,Shader.TileMode.CLAMP);
      pp.setShader(g);c.drawRect(0,0,1200,630,pp);pp.setShader(null);
      pp.setColor(ProfileSocial.AVATAR_COLORS[avatarColor%ProfileSocial.AVATAR_COLORS.length]);
      c.drawCircle(210,250,130,pp);
      pp.setColor(0xFF02102E);pp.setTextAlign(Paint.Align.CENTER);pp.setTextSize(110);
      pp.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
      c.drawText(me.initials(),210,290,pp);
      pp.setColor(0xFFFFFFFF);pp.setTextAlign(Paint.Align.LEFT);pp.setTextSize(84);
      c.drawText(me.name,400,220,pp);
      pp.setTextSize(46);pp.setColor(0xFF00E5FF);
      c.drawText("TAG ARENA AR  •  Level "+me.level,400,300,pp);
      pp.setColor(0xFFCFD8DC);pp.setTextSize(42);
      c.drawText("Wins "+me.wins+"  •  Tags "+me.kills+"  •  Matches "+me.matches,400,380,pp);
      if(me.favWeapon.length()>0)c.drawText("Favourite: "+me.favWeapon,400,445,pp);
      pp.setColor(0xFF90A4AE);pp.setTextSize(34);
      c.drawText("Add me: FRIENDS → ADD FRIEND → paste my code",400,540,pp);
      File f=new File(getCacheDir(),"tagarena-profile.png");
      FileOutputStream out=new FileOutputStream(f);card.compress(Bitmap.CompressFormat.PNG,100,out);out.close();
      android.net.Uri uri=android.net.Uri.parse("content://com.shahriar.tagarena.update/"+f.getName());
      Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");
      i.putExtra(Intent.EXTRA_STREAM,uri);i.putExtra(Intent.EXTRA_TEXT,ProfileSocial.shareText(me));
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(Intent.createChooser(i,"Share my TagArena AR profile"));
    }catch(Exception e){shareText(ProfileSocial.shareText(me));}}
  void importProfileCode(String code){
    ProfileSocial.Profile p=ProfileSocial.decode(code);
    if(p==null){toast("That code is not valid. Paste the full TA-PROFILE-... or TA-FRIEND-... code.");return;}
    int r=ProfileSocial.addFriend(friends,p,playerId);
    if(r==-1){toast("That is your own profile code — share it with a friend instead.");return;}
    savePrefs();screen=Screen.FRIENDS;refreshSocialTopics();publishProfileUpdate();
    toast(r==1?("Friend added: "+p.name+" (Level "+p.level+")"):("Friend updated: "+p.name));}
  void inviteFriend(ProfileSocial.Profile f){
    connectKind="online";publicMode=false;screen=Screen.HOST_WAIT;
    toast("Creating a room for "+f.name+" — then tap SHARE INVITE to send the code.");
    hostRoom();}
  // ---------- v2.1 tap-to-change pickers (every option, DOB/male-female style) ----------
  void openPicker(String key,String title,String[] options,int selected){
    pickerKey=key;pickerTitle=title;pickerOptions=options;
    pickerSelected=Math.max(0,Math.min(options.length-1,selected));
    pickerOpenedAt=System.currentTimeMillis();}
  String[] onOff(){return new String[]{"OFF","ON"};}
  boolean openSettingPicker(String a){
    if(a.equals("set_fireside"))openPicker(a,"Fire button side",new String[]{"LEFT","RIGHT"},fireRight?1:0);
    else if(a.equals("set_sound"))openPicker(a,"Sound",onOff(),soundOn?1:0);
    else if(a.equals("set_vibrate"))openPicker(a,"Vibration",onOff(),vibrateOn?1:0);
    else if(a.equals("set_shake"))openPicker(a,"Screen shake",onOff(),shakeOn?1:0);
    else if(a.equals("set_gyro"))openPicker(a,"Gyro aim",new String[]{"OFF — aim never moves by itself","ON — move phone to aim"},gyroOn?1:0);
    else if(a.equals("set_person"))openPicker(a,"Person detect (beta)",new String[]{"OFF — hologram avatar","ON — camera detects opponent"},personDetect?1:0);
    else if(a.equals("set_language"))openPicker(a,"Language / ভাষা",new String[]{"English","বাংলা"},bangla?1:0);
    else if(a.equals("set_crosshair_style"))openPicker(a,"Crosshair style",new String[]{"Cross","Dot","Circle"},crossStyle);
    else if(a.equals("set_crosshair_color"))openPicker(a,"Crosshair colour",new String[]{"White","Cyan","Yellow","Pink","Green"},crossColorIdx);
    else if(a.equals("set_hud_size"))openPicker(a,"HUD button size",new String[]{"Small","Medium","Large"},hudSizeIdx);
    else if(a.equals("set_hud_opacity"))openPicker(a,"HUD opacity",new String[]{"25%","50%","75%","100%"},hudOpacityIdx);
    else if(a.equals("set_autofire"))openPicker(a,"Auto-fire",onOff(),autoFire?1:0);
    else if(a.equals("set_aimassist"))openPicker(a,"Aim assist",new String[]{"OFF","LOW","HIGH"},aimAssist);
    else if(a.equals("set_sfxvol"))openPicker(a,"SFX volume",new String[]{"Mute","Low","Medium","High"},sfxVolIdx);
    else if(a.equals("set_musicvol"))openPicker(a,"Music volume",new String[]{"Mute","Low","Medium","High"},musicVolIdx);
    else if(a.equals("set_vibint"))openPicker(a,"Vibration power",new String[]{"LOW","MEDIUM","HIGH"},vibIntIdx);
    else if(a.equals("set_fps"))openPicker(a,"FPS counter",onOff(),fpsOn?1:0);
    else if(a.equals("set_colorblind"))openPicker(a,"Colourblind mode",onOff(),colorblind?1:0);
    else if(a.equals("set_dmgnum"))openPicker(a,"Damage numbers",onOff(),dmgNum?1:0);
    else if(a.equals("set_quality"))openPicker(a,"Graphics quality",new String[]{"LOW","MEDIUM","HIGH"},qualityIdx);
    else if(a.equals("set_night_mode"))openPicker(a,"Night vision",new String[]{"OFF","AUTO — detects darkness","ON"},nightMode);
    else if(a.equals("set_night_red"))openPicker(a,"Dim red HUD (night)",onOff(),nightRedHud?1:0);
    else if(a.equals("set_torch"))openPicker(a,"Torch / flashlight",onOff(),torchOn?1:0);
    else if(a.equals("set_sensitivity"))openPicker(a,"Aim sensitivity",new String[]{"stepper"},0);
    else if(a.equals("set_walk"))openPicker(a,"Walk-around viewpoint (live room)",
      new String[]{"OFF — drag / turn only","ON — turn + walk here, look around his room"},walkOn?1:0);
    else if(a.equals("set_walk_sens"))openPicker(a,"Walk-around sensitivity",
      new String[]{"LOW","NORMAL","HIGH"},walkSensIdx);
    else if(a.equals("dm_time")){String[] o=new String[GameLogic.DM_MINUTES.length];
      for(int i=0;i<o.length;i++)o[i]=GameLogic.dmLabel(i);openPicker(a,"Match time (Deathmatch)",o,dmTimeIdx);}
    else if(a.equals("perk_cycle")){int i=0;for(int k=0;k<PERKS.length;k++)if(PERKS[k].equals(perk))i=k;
      openPicker(a,"Perk",PERK_NAMES,i);}
    else if(a.equals("color_cycle"))openPicker(a,"Weapon colour",
      new String[]{"Cyan","Red","Gold","Green","Violet","Orange"},accentIdx);
    else if(a.equals("profile_avatar_icon"))openPicker(a,"Avatar icon",ProfileSocial.AVATAR_ICONS,avatarIcon);
    else if(a.equals("profile_avatar_color"))openPicker(a,"Avatar colour",ProfileSocial.AVATAR_COLOR_NAMES,avatarColor);
    else return false;
    return true;}
  void applyPicker(int idx){
    String a=pickerKey;if(a==null)return;
    if(a.equals("set_fireside")){fireRight=idx==1;toast("Fire side saved. Drag buttons anytime in HUD LAYOUT EDITOR.");}
    else if(a.equals("set_sound"))soundOn=idx==1;
    else if(a.equals("set_vibrate")){vibrateOn=idx==1;vibrate(60);}
    else if(a.equals("set_shake"))shakeOn=idx==1;
    else if(a.equals("set_gyro")){gyroOn=idx==1;aim.setGyro(gyroOn);registerGyro();
      toast(gyroOn?"Gyro aim ON — move phone to aim":"Gyro aim OFF — crosshair stays where you put it");}
    else if(a.equals("set_person")){personDetect=idx==1;
      toast(personDetect?"Person detect ON (beta), phone-untested.":"Person detect OFF: hologram avatar.");}
    else if(a.equals("set_language")){bangla=idx==1;toast(bangla?"ভাষা: বাংলা":"Language: English");}
    else if(a.equals("set_crosshair_style"))crossStyle=idx;
    else if(a.equals("set_crosshair_color"))crossColorIdx=idx;
    else if(a.equals("set_hud_size"))hudSizeIdx=idx;
    else if(a.equals("set_hud_opacity"))hudOpacityIdx=idx;
    else if(a.equals("set_autofire"))autoFire=idx==1;
    else if(a.equals("set_aimassist"))aimAssist=idx;
    else if(a.equals("set_sfxvol")){sfxVolIdx=idx;SoundFx.setVolume(sfxVolIdx/3f);SoundFx.play(soundOn,"pickup");}
    else if(a.equals("set_musicvol")){musicVolIdx=idx;MusicFx.update(musicVolIdx);}
    else if(a.equals("set_vibint")){vibIntIdx=idx;vibrate(80);}
    else if(a.equals("set_fps"))fpsOn=idx==1;
    else if(a.equals("set_colorblind"))colorblind=idx==1;
    else if(a.equals("set_dmgnum"))dmgNum=idx==1;
    else if(a.equals("set_quality"))qualityIdx=idx;
    else if(a.equals("set_night_mode")){setNightMode(idx,"settings");
      toast("Night Vision: "+NightMode.modeName(nightMode));}
    else if(a.equals("set_night_red"))nightRedHud=idx==1;
    else if(a.equals("set_torch")){torchOn=idx==1;applyCameraSettings();
      toast(torchOn?(flashAvailable?"Torch ON — real flashlight":"Torch ON — no flash unit, screen glow only"):"Torch OFF");}
    else if(a.equals("set_walk")){walkOn=idx==1;viewpoint.setEnabled(walkOn);registerGyro();applyFeedPan();
      toast(walkOn?("Walk-around ON. "+ViewpointLogic.SAFETY):"Walk-around OFF");}
    else if(a.equals("set_walk_sens")){walkSensIdx=idx;viewpoint.setSensIdx(idx);
      toast("Walk-around sensitivity: "+viewpoint.sensName());}
    else if(a.equals("dm_time")){dmTimeIdx=idx;toast("Match time: "+GameLogic.dmLabel(dmTimeIdx));}
    else if(a.equals("perk_cycle")){perk=PERKS[idx];toast("Perk: "+PERK_NAMES[idx]);}
    else if(a.equals("color_cycle"))accentIdx=idx;
    else if(a.equals("profile_avatar_icon")){avatarIcon=idx;profileChanged();}
    else if(a.equals("profile_avatar_color")){avatarColor=idx;profileChanged();}
    pickerSelected=idx;savePrefs();pickerKey=null;}
  // ---------- v2.1 in-game update check (GitHub Releases) ----------
  void checkForUpdate(){
    if(updateBusy){toast("Update check already running...");return;}
    if(!hasInternet()){updateStatus="No internet — connect WiFi/mobile data, then tap CHECK FOR UPDATE again.";
      pendingRelease=null;return;}
    updateBusy=true;updatePhase="Checking GitHub for the latest version...";updateProgress=-1;
    updateStatus=updatePhase;
    new Thread(new Runnable(){public void run(){
      try{
        HttpURLConnection c=(HttpURLConnection)new URL(UpdateLogic.LATEST_API).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(15000);
        c.setRequestProperty("Accept","application/vnd.github+json");
        c.setRequestProperty("User-Agent","TagArenaAR/"+appVersion);
        int code=c.getResponseCode();
        if(code!=200)throw new IOException("GitHub answered HTTP "+code);
        BufferedReader br=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
        StringBuilder sb=new StringBuilder();String line;
        while((line=br.readLine())!=null)sb.append(line).append("\n");br.close();
        final UpdateLogic.Release rel=UpdateLogic.parseLatest(sb.toString());
        ui.post(new Runnable(){public void run(){updateBusy=false;updatePhase="";
          if(rel==null){pendingRelease=null;
            updateStatus="GitHub reply had no downloadable APK. Try again later, or open:\n"+UpdateLogic.RELEASES_PAGE;}
          else if(UpdateLogic.decide(rel.version(),appVersion)==UpdateLogic.Decision.UPDATE_AVAILABLE){pendingRelease=rel;
            updateStatus="Update available: v"+rel.version()+"  (you have v"+appVersion+")\n"
              +"Tap DOWNLOAD + INSTALL UPDATE. Your profile, friends, settings and stats stay safe.";}
          else{pendingRelease=null;
            updateStatus="You have the latest version ✓  (v"+appVersion+") — no update needed.";}}});
      }catch(final Exception e){
        ui.post(new Runnable(){public void run(){updateBusy=false;updatePhase="";pendingRelease=null;
          updateStatus="Update check failed: "+e.getMessage()+"\nCheck internet and tap CHECK FOR UPDATE to retry.";}});}
    }}).start();}
  void downloadAndInstallUpdate(){
    if(pendingRelease==null){checkForUpdate();return;}
    if(updateBusy)return;
    if(!hasInternet()){updateStatus="No internet — download needs internet. Reconnect and retry.";return;}
    if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
      updateStatus="Android needs your permission to install updates from TagArena AR.\n"
        +"Allow it on the next screen, come back, and tap DOWNLOAD + INSTALL UPDATE again.";
      try{Intent i=new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        android.net.Uri.parse("package:"+getPackageName()));startActivity(i);}
      catch(Exception e){toast("Open Settings → Apps → TagArena AR → Install unknown apps, allow it, then retry.");}
      return;}
    updateBusy=true;updateProgress=0;updatePhase="Downloading v"+pendingRelease.version()+"...";
    final UpdateLogic.Release rel=pendingRelease;
    new Thread(new Runnable(){public void run(){
      try{
        HttpURLConnection c=(HttpURLConnection)new URL(rel.apkUrl).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","TagArenaAR/"+appVersion);
        c.setInstanceFollowRedirects(true);
        int code=c.getResponseCode();if(code!=200)throw new IOException("Download HTTP "+code);
        long total=c.getContentLengthLong();if(total<=0)total=rel.apkSize;
        File out=new File(getCacheDir(),"tagarena-update.apk");
        InputStream in=c.getInputStream();FileOutputStream fos=new FileOutputStream(out);
        byte[] buf=new byte[16384];long done=0;int n;
        while((n=in.read(buf))>0){fos.write(buf,0,n);done+=n;
          if(total>0)updateProgress=(int)Math.min(100,done*100/total);}
        fos.close();in.close();
        if(out.length()<10000)throw new IOException("Downloaded file looks incomplete ("+out.length()+" bytes)");
        ui.post(new Runnable(){public void run(){updateBusy=false;updateProgress=100;updatePhase="";
          updateStatus="Download complete — Android installer opening.\n"
            +"Tap Install/Update there. Your profile, friends and settings are preserved.";
          try{android.net.Uri uri=android.net.Uri.parse("content://com.shahriar.tagarena.update/tagarena-update.apk");
            Intent i=new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri,"application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);}
          catch(Exception e){updateStatus="Installer could not open: "+e.getMessage()
            +"\nThe update file is downloaded; tap DOWNLOAD + INSTALL UPDATE to retry.";}}});
      }catch(final Exception e){
        ui.post(new Runnable(){public void run(){updateBusy=false;updateProgress=-1;updatePhase="";
          updateStatus="Download failed: "+e.getMessage()+"\nTap DOWNLOAD + INSTALL UPDATE to retry.";}});}
    }}).start();}

  // ---------- Button actions (every UiLayout action handled here) ----------
  void onAction(String a){
    long nowA=System.currentTimeMillis();
    boolean rapidOk=a.equals("fire")||a.equals("aim")||a.startsWith("weapon_")||a.startsWith("hudctl_")
      ||a.equals("picker_minus")||a.equals("picker_plus")||a.equals("hud_size_up")||a.equals("hud_size_down")||a.equals("hud_opacity_up")||a.equals("hud_opacity_down");
    if(!rapidOk&&a.equals(lastAction)&&nowA-lastActionAt<280)return; // rapid-tap guard
    lastAction=a;lastActionAt=nowA;
    SoundFx.play(soundOn,"click");
    if(a.equals("picker_close")){pickerKey=null;return;}
    if(a.equals("picker_minus")||a.equals("picker_plus")){
      sensitivity=GameLogic.clamp(sensitivity+(a.equals("picker_plus")?0.1f:-0.1f),0.5f,2f);
      sensitivity=Math.round(sensitivity*10f)/10f;savePrefs();return;}
    if(a.startsWith("picker_")){try{applyPicker(Integer.parseInt(a.substring(7)));}catch(Exception e){}return;}
    if(paused&&(a.equals("night_toggle")||a.equals("torch"))){
      openSettingPicker(a.equals("torch")?"set_torch":"set_night_mode");return;}
    if(openSettingPicker(a))return; // every option = tap-to-change picker sheet
    if(a.equals("back")){screen=Screen.MENU;}
    else if(a.equals("name_enter"))inputDialog("Your player name","Type your name",nameSet?playerName:"",
      new java.util.function.Consumer<String>(){public void accept(String v){
        String n=ProfileSocial.sanitizeName(v);
        if(n.length()==0){toast("Name cannot be empty — or tap USE A GENERATED NAME.");return;}
        playerName=n;nameSet=true;nameChosen=true;savePrefs();profileChanged();screen=Screen.MENU;
        toast("Welcome, "+playerName+"! Change it anytime in PROFILE.");}});
    else if(a.equals("name_skip")){playerName=ProfileSocial.generatedName(new java.security.SecureRandom());nameSet=true;nameChosen=false;savePrefs();profileChanged();
      screen=Screen.MENU;toast("Your name: "+playerName+" — change it anytime in PROFILE.");}
    else if(a.equals("profile"))screen=Screen.PROFILE;
    else if(a.equals("profile_qr"))screen=Screen.PROFILE_QR;
    else if(a.equals("back_profile"))screen=Screen.PROFILE;
    else if(a.equals("qr_share"))shareQrImage();
    else if(a.equals("chat_list"))screen=Screen.CHAT_LIST;
    else if(a.equals("chat_back"))screen=Screen.CHAT_LIST;
    else if(a.startsWith("chat_open_")){try{int i=Integer.parseInt(a.substring(10));
      if(i>=0&&i<chatListKeys.size())openChatThread(chatListKeys.get(i));}catch(Exception e){}}
    else if(a.startsWith("friend_chat_")){try{int i=Integer.parseInt(a.substring(12));
      if(i>=0&&i<friends.size())openChatThread(SocialSync.threadKeyDm(friends.get(i).id));}catch(Exception e){}}
    else if(a.equals("chat_invite")){ProfileSocial.Profile f=ProfileSocial.findById(friends,chatPeerId);
      if(f!=null)inviteFriend(f);else toast("Invite works for friends — add them first.");}
    else if(a.equals("chat_remove")){ProfileSocial.Profile f=ProfileSocial.findById(friends,chatPeerId);
      if(f!=null){friends.remove(f);chatStore.removeThread(SocialSync.threadKeyDm(f.id));
        savePrefs();refreshSocialTopics();toast("Removed friend: "+f.name+" — chat stopped.");}
      screen=Screen.CHAT_LIST;}
    else if(a.equals("friends"))screen=Screen.FRIENDS;
    else if(a.equals("update_check")){screen=Screen.UPDATE;checkForUpdate();}
    else if(a.equals("update_now"))checkForUpdate();
    else if(a.equals("update_install"))downloadAndInstallUpdate();
    else if(a.equals("profile_name")||a.equals("set_name"))inputDialog("Player name","Your name",playerName,
      new java.util.function.Consumer<String>(){public void accept(String v){
        String n=ProfileSocial.sanitizeName(v);
        if(n.length()==0){toast("Name cannot be empty.");return;}
        playerName=n;nameSet=true;nameChosen=true;savePrefs();profileChanged();
        toast("Name saved: "+playerName+" — friends who added you auto-update when both online.");}});
    else if(a.equals("profile_share"))shareProfile();
    else if(a.equals("profile_copy"))copyText("TagArena AR profile code",ProfileSocial.profileCode(myProfile()));
    else if(a.equals("profile_import")||a.equals("friend_add"))inputDialog("Add friend",
      "Paste TA-PROFILE-... or TA-FRIEND-... code",null,
      new java.util.function.Consumer<String>(){public void accept(String v){importProfileCode(v);}});
    else if(a.equals("friend_share_mine"))shareText(ProfileSocial.shareText(myProfile()));
    else if(a.startsWith("friend_invite_")){try{int i=Integer.parseInt(a.substring(14));
      if(i>=0&&i<friends.size())inviteFriend(friends.get(i));}catch(Exception e){}}
    else if(a.startsWith("friend_remove_")){try{int i=Integer.parseInt(a.substring(14));
      if(i>=0&&i<friends.size()){toast("Removed friend: "+friends.get(i).name+" — chat stopped.");
        chatStore.removeThread(SocialSync.threadKeyDm(friends.get(i).id));
        friends.remove(i);savePrefs();refreshSocialTopics();}}catch(Exception e){}}
    else if(a.equals("practice"))screen=Screen.PRACTICE_SETUP;
    else if(a.equals("auto_public"))startAutoPublic();
    else if(a.equals("public_refresh")){publicMode=true;connectKind="online";screen=Screen.PUBLIC;
      if(!onlineGuard("AUTO PUBLIC ONLINE"))return;
      if(net!=null){net.close();net=null;}connecting=false;publicSearch();}
    else if(a.equals("public_host_now")){publicMode=true;connectKind="online";screen=Screen.PUBLIC;
      if(!onlineGuard("AUTO PUBLIC ONLINE"))return;connecting=false;publicHost();}
    else if(a.startsWith("public_join_")){String code=a.substring(12);
      PublicLobby.Room found=null;for(PublicLobby.Room r:publicRooms)if(r.code.equals(code))found=r;
      if(found!=null)joinPublicRoom(found);else toast("That public room just closed — searching again.");}
    else if(a.equals("hud_editor")){stopEffects("hud-editor");hudReturn=screen;screen=Screen.HUD_EDITOR;}
    else if(a.equals("hud_done")){savePrefs();screen=hudReturn==Screen.GAME?Screen.GAME:hudReturn;
      if(screen==Screen.GAME)paused=true;toast("HUD layout saved on this phone.");}
    else if(a.equals("hud_reset")){hudLayout.reset(fireRight);savePrefs();toast("HUD layout reset to default.");}
    else if(a.equals("hud_left")){hudLayout.applyLeftHandedPreset();fireRight=false;savePrefs();toast("Left-handed HUD preset applied.");}
    else if(a.equals("hud_size_down")){HudLayout.Control c=hudLayout.get(hudSelected);if(c!=null)hudLayout.setScale(hudSelected,c.scale-0.1f);savePrefs();}
    else if(a.equals("hud_size_up")){HudLayout.Control c=hudLayout.get(hudSelected);if(c!=null)hudLayout.setScale(hudSelected,c.scale+0.1f);savePrefs();}
    else if(a.equals("hud_opacity_down")){HudLayout.Control c=hudLayout.get(hudSelected);if(c!=null)hudLayout.setOpacity(hudSelected,c.opacity-0.1f);savePrefs();}
    else if(a.equals("hud_opacity_up")){HudLayout.Control c=hudLayout.get(hudSelected);if(c!=null)hudLayout.setOpacity(hudSelected,c.opacity+0.1f);savePrefs();}
    else if(a.equals("sameroom")){connectKind="lan";publicMode=false;publicHosting=false;screen=Screen.CONNECT;}
    else if(a.equals("online")){connectKind="online";publicMode=false;publicHosting=false;screen=Screen.CONNECT;}
    else if(a.equals("loadout"))screen=Screen.LOADOUT;
    else if(a.equals("settings"))screen=Screen.SETTINGS;
    else if(a.equals("help"))screen=Screen.HELP;
    else if(a.equals("bots1"))botCount=1;else if(a.equals("bots2"))botCount=2;else if(a.equals("bots3"))botCount=3;
    else if(a.equals("diff_easy"))difficulty=0;else if(a.equals("diff_normal"))difficulty=1;else if(a.equals("diff_hard"))difficulty=2;
    else if(a.equals("mode_elim")){matchType="elim";sendLobby();}else if(a.equals("mode_dm")){matchType="dm";sendLobby();}
    else if(a.equals("dm_time")){dmTimeIdx=(dmTimeIdx+1)%GameLogic.DM_MINUTES.length;savePrefs();sendLobby();
      toast("Match time: "+GameLogic.dmLabel(dmTimeIdx)+(matchType.equals("dm")?"":" (applies to Deathmatch)"));}
    else if(a.equals("help_page")){helpPage=(helpPage+1)%2;}
    else if(a.equals("start_practice"))enterLobby(true);
    else if(a.equals("host"))hostRoom();
    else if(a.equals("join")){if(connectKind.equals("manual"))inputDialog("Paste host invite code","TAGARENA-...",null,new java.util.function.Consumer<String>(){public void accept(String s){manualJoin(s);}});
      else inputDialog("Enter room code","6-letter code from host",null,new java.util.function.Consumer<String>(){public void accept(String s){
        if(GameLogic.validRoomCode(s))joinRoom(s);else toast("Room code must be 6 characters (letters/numbers, no O/0/I/1).");}});}
    else if(a.equals("manual")){connectKind="manual";publicMode=false;publicHosting=false;screen=Screen.CONNECT;
      toast("Manual mode: host shares invite code, friend pastes it and sends reply code back. No server at all.");}
    else if(a.equals("share_invite")){
      if(netIsManual&&!amHost&&manualReply.length()>0)shareText("TagArena AR reply code:\n"+manualReply);
      else if(netIsManual||connectKind.equals("online"))shareText("Play TagArena AR with me! Room code: "+roomCode+(manualInvite.length()>0?"\nInvite: "+manualInvite:""));
      else shareText("Play TagArena AR with me! Same WiFi/hotspot, JOIN with room code: "+roomCode);}
    else if(a.equals("paste_reply"))inputDialog("Paste friend reply code","TAGARENA-...",null,new java.util.function.Consumer<String>(){public void accept(String s){
      String[] inv=GameLogic.inviteDecode(s);
      if(inv==null){toast("Invalid reply code.");return;}
      ensureNet();net.peerName=inv.length>4?inv[4]:"Opponent";net.setPeer(inv[2],Integer.parseInt(inv[3]));netStatus="Connecting directly to friend...";}});
    else if(a.equals("cancel_net"))goMenu("cancel-net");
    else if(a.equals("set_name")){/* handled above (picker intercept section) */}
    else if(a.equals("set_fireside")){fireRight=!fireRight;savePrefs();toast("Fire side saved. Use HUD LAYOUT EDITOR to drag buttons anywhere.");}
    else if(a.equals("set_sound")){soundOn=!soundOn;savePrefs();}
    else if(a.equals("set_vibrate")){vibrateOn=!vibrateOn;savePrefs();vibrate(60);}
    else if(a.equals("set_shake")){shakeOn=!shakeOn;savePrefs();}
    else if(a.equals("set_gyro")){gyroOn=!gyroOn;aim.setGyro(gyroOn);savePrefs();registerGyro();
      toast(gyroOn?"Gyro aim ON — move phone to aim":"Gyro aim OFF — crosshair stays where you put it");}
    else if(a.equals("set_person")){personDetect=!personDetect;savePrefs();
      toast(personDetect?"Person detect ON (beta): same-room hits use camera skin-tone detection. Untested until you confirm.":"Person detect OFF: same-room uses hologram avatar.");}
    else if(a.equals("slot_primary"))loadoutSlot=0;
    else if(a.equals("slot_secondary"))loadoutSlot=1;
    else if(a.startsWith("weapon_cat_")){try{weaponCatIdx=Integer.parseInt(a.substring(11));}catch(Exception e){}
      weaponPage=0;}
    else if(a.equals("weapon_search"))inputDialog("Search "+Weapons.ALL.size()+" weapons",
      "Name, type or effect — empty clears",weaponQuery,
      new java.util.function.Consumer<String>(){public void accept(String v){
        weaponQuery=v==null?"":v.trim();weaponPage=0;
        toast(weaponQuery.length()==0?"Search cleared — all weapons":
          Weapons.filter(Weapons.CATEGORIES[weaponCatIdx],weaponQuery).size()+" weapon(s) match \""+weaponQuery+"\"");}});
    else if(a.equals("weapon_prev")||a.equals("weapon_next")){
      int pages=UiLayout.weaponPages(Weapons.filter(Weapons.CATEGORIES[weaponCatIdx],weaponQuery).size());
      weaponPage=(weaponPage+(a.equals("weapon_next")?1:-1)+pages)%pages;}
    else if(a.startsWith("weapon_")){int idx=Weapons.indexOf(a.substring(7));
      if(screen==Screen.LOADOUT){if(loadoutSlot==0)primaryIdx=idx;else secondaryIdx=idx;savePrefs();}
      else{curWeapon=idx;wheelOpen=false;addFeed("Weapon: "+weapon().name);reloading=false;switchAt=System.currentTimeMillis();}}
    else if(a.equals("resume")){stopEffects("resume");paused=false;}
    else if(a.equals("restart")){paused=false;
      if(multi&&net!=null&&net.isConnected())net.send("RESTART");
      startMatch(multi);}
    else if(a.equals("quit_match")){if(multi&&net!=null&&net.isConnected())net.send("QUIT");goMenu("quit-match");}
    else if(a.equals("rematch")){rematchMine=true;
      if(multi){if(net!=null&&net.isConnected()){net.send("REMATCH");inMatch=false;enterLobby(false);
          toast("Back to lobby — host presses START for the rematch.");}
        else{toast("Opponent disconnected — back to menu to reconnect.");goMenu("rematch-disconnected");}}
      else enterLobby(true);}
    else if(a.startsWith("lobby_size_")){try{lobby.setSize(Integer.parseInt(a.substring(11)));}catch(Exception e){}
      botCount=lobby.practiceBots();sendLobby();
      toast(lobby.size+" players total"+(lobbyPractice?" (you + "+lobby.practiceBots()+" bots)"
        :" (2 online + "+lobby.enemyBots()+" bot-fill)"));}
    else if(a.equals("lobby_botfill")){lobby.botFill=!lobby.botFill;sendLobby();
      toast("Bot fill "+(lobby.botFill?"ON — bots fill the match to "+lobby.size+" players":"OFF — 1 vs 1 only"));}
    else if(a.equals("lobby_autostart")){lobby.autoStart=!lobby.autoStart;sendLobby();
      toast(lobby.autoStart?"Auto-start ON — starts when your friend is READY"
        :"Auto-start OFF — you press START");}
    else if(a.equals("lobby_ready")){myReady=!myReady;
      if(net!=null&&net.isConnected())net.send("READY|"+(myReady?1:0));
      toast(myReady?"READY — waiting for host to start":"Not ready");}
    else if(a.equals("lobby_start"))hostStartMatch();
    else if(a.equals("more")){moreOpen=!moreOpen;}
    else if(a.equals("live_room")){
      if(!liveRoomAllowed()){toast(lobbyPractice
        ?"Live room is for Friend Far / Public — Practice bots stand in your real room."
        :"Live room is for Friend Far / Public — Same Room already shows the real person.");return;}
      boolean retry=liveRoom.myConsent&&liveRoom.state==LiveRoomLogic.State.FAILED;
      boolean on=liveRoom.toggleConsent();
      if(net!=null&&net.isConnected())net.send("CAMCONSENT|"+(on?1:0));
      if(on){toast(retry?"Retrying live room video..."
        :liveRoom.peerConsent?"Starting live room video..."
        :lobby.guestJoined?"Live room camera ON — waiting for "+peerDisplay()+" to also turn it ON. Streams only to him, only in this lobby/match."
        :"Live room camera ON — it will stream when your friend joins and also turns it ON. Nothing streams yet.");
        maybeStartLiveRoom();}
      else{stopLiveRoom(false);liveRoom.state=LiveRoomLogic.State.OFF;
        toast("Live room camera OFF — hologram mode.");}}
    else if(a.equals("dual_cam")){dualCam=!dualCam;savePrefs();
      if(!dualCam)stopFrontPreview();else maybeStartFrontPreview();
      toast(dualCam?"Dual camera ON — front PiP + back room view (live room picks it up next session)"
                   :"Dual camera OFF — back camera only, less battery");}
    else if(a.equals("quality")){qualityIdx2=(qualityIdx2+1)%4;savePrefs();batteryTick();
      toast("Video quality: "+qualityPicker().name()
        +(qualityIdx2==1?" — lowest battery drain":""));}
    else if(a.equals("cam_off")){
      liveRoom.cameraOff();
      if(net!=null&&net.isConnected())net.send("CAMOFF");
      stopLiveRoom(false);
      toast("Your camera is OFF — nothing is streaming. Hologram mode.");}
    else if(a.equals("walk_toggle")){walkOn=!walkOn;viewpoint.setEnabled(walkOn);savePrefs();
      registerGyro();applyFeedPan();
      toast(walkOn?("Walk-around ON — turn + walk here to look around his room. "+ViewpointLogic.SAFETY)
                  :"Walk-around OFF — drag / turn phone only");}
    else if(a.equals("walk_recentre")){viewpoint.recentre();surroundYaw=0;liveRoom.resetPan();
      applyFeedPan();addFeed("View recentred on "+peerDisplay()+"'s room");}
    else if(a.equals("walk_sens")){walkSensIdx=(walkSensIdx+1)%3;viewpoint.setSensIdx(walkSensIdx);
      savePrefs();toast("Walk-around sensitivity: "+viewpoint.sensName());}
    else if(a.equals("emote")){myEmote=(myEmote+1)%VisibleLogic.EMOTES.length;
      myEmoteAt=System.currentTimeMillis();
      if(multi&&net!=null)net.send("EMOTE|"+myEmote);
      addFeed(playerName+": "+VisibleLogic.emoteText(myEmote));}
    else if(a.equals("voice"))toggleVoice();
    else if(a.equals("mic_test"))toggleMicTest();
    else if(a.equals("qr_scan")){screen=Screen.QR_SCAN;qrScanStartedAt=System.currentTimeMillis();
      requestCamera();maybeStartCamera();
      toast("Point camera at a friend's profile QR code");}
    else if(a.equals("join_fight")){ // spectator becomes a real player, same match
      spectating=false;playerHp=500;playerArmor=perk.equals("extra_armor")?100:0;
      GameLogic.refillAllAmmo(magAmmo,reserveAmmo);reloading=false;
      addFeed("You joined the fight! Bots now target YOU.");toast("JOINED — fight!");
      SoundFx.play(soundOn,"win");}
    else if(a.equals("spectate_next")){ // watch another living bot
      boolean[] aliveArr=new boolean[targets.size()];
      for(int i2=0;i2<targets.size();i2++)aliveArr[i2]=targets.get(i2).alive;
      int nx=BotLogic.nextWatched(spectateIdx,aliveArr);
      if(nx>=0){spectateIdx=nx;aim.crossX=targets.get(nx).x;aim.crossY=targets.get(nx).y;
        toast("Watching "+targets.get(nx).name);SoundFx.play(soundOn,"click");}
      else toast("No bot alive right now — they respawn in seconds");}
    else if(a.equals("spectate")){spectating=true;matchType="dm";spectateIdx=0;enterLobby(true);
      toast("SPECTATOR: watch the bots fight — tap PAUSE > QUIT to leave");}
    else if(a.equals("killcam")){killcamOpen=!killcamOpen;
      if(!killcam.hasReplay())toast("No killcam yet — it records the last seconds of a match");}
    else if(a.equals("camera_retry")){requestCamera();maybeStartCamera();
      toast(cameraActive?"Camera is live — real room behind the game":"Starting camera... allow permission if asked");}
    else if(a.equals("next_settings"))screen=Screen.SETTINGS2;
    else if(a.equals("back_settings"))screen=Screen.SETTINGS;
    else if(a.equals("set_language")){bangla=!bangla;savePrefs();toast(bangla?"ভাষা: বাংলা":"Language: English");}
    else if(a.equals("set_crosshair_style")){crossStyle=(crossStyle+1)%3;savePrefs();}
    else if(a.equals("set_crosshair_color")){crossColorIdx=(crossColorIdx+1)%5;savePrefs();}
    else if(a.equals("set_hud_size")){hudSizeIdx=(hudSizeIdx+1)%3;savePrefs();}
    else if(a.equals("set_hud_opacity")){hudOpacityIdx=(hudOpacityIdx+1)%4;savePrefs();}
    else if(a.equals("set_autofire")){autoFire=!autoFire;savePrefs();}
    else if(a.equals("set_aimassist")){aimAssist=(aimAssist+1)%3;savePrefs();}
    else if(a.equals("set_sfxvol")){sfxVolIdx=(sfxVolIdx+1)%4;savePrefs();SoundFx.setVolume(sfxVolIdx/3f);SoundFx.play(soundOn,"pickup");}
    else if(a.equals("set_musicvol")){musicVolIdx=(musicVolIdx+1)%4;savePrefs();MusicFx.update(musicVolIdx);}
    else if(a.equals("set_vibint")){vibIntIdx=(vibIntIdx+1)%3;savePrefs();vibrate(80);}
    else if(a.equals("set_fps")){fpsOn=!fpsOn;savePrefs();}
    else if(a.equals("set_colorblind")){colorblind=!colorblind;savePrefs();}
    else if(a.equals("set_dmgnum")){dmgNum=!dmgNum;savePrefs();}
    else if(a.equals("set_quality")){qualityIdx=(qualityIdx+1)%3;savePrefs();}
    else if(a.equals("perk_cycle")){int i=0;for(int k=0;k<PERKS.length;k++)if(PERKS[k].equals(perk))i=k;
      perk=PERKS[(i+1)%PERKS.length];savePrefs();toast("Perk: "+PERK_NAMES[(i+1)%PERKS.length]);}
    else if(a.equals("color_cycle")){accentIdx=(accentIdx+1)%ACCENTS.length;savePrefs();}
    else if(a.equals("torch")||a.equals("set_torch")){torchOn=!torchOn;savePrefs();applyCameraSettings();
      toast(torchOn?(flashAvailable?"Torch ON — real flashlight":"Torch ON — no flash unit found, screen glow only"):"Torch OFF");}
    else if(a.equals("night")||a.equals("night_toggle")){
      setNightMode(NightMode.hudToggle(nightMode),"manual");
      toast("Night Vision "+NightMode.modeName(nightMode)+(nightEffective?" (active)":""));}
    else if(a.equals("set_night_mode")){setNightMode(NightMode.cycleMode(nightMode),"settings");
      toast("Night Vision: "+NightMode.modeName(nightMode)+(nightMode==NightMode.AUTO?" — auto-detects darkness":""));}
    else if(a.equals("set_night_red")){nightRedHud=!nightRedHud;savePrefs();
      toast(nightRedHud?"Dim red HUD ON in night vision":"Dim red HUD OFF");}
    else if(a.equals("reconnect")){if(publicMode&&!inMatch){screen=Screen.PUBLIC;publicSearch();}
      else if(multi&&net!=null){addFeed("Reconnecting... transport: "+net.transport);
        if(connectKind.equals("online"))net.startRelay(amHost);
        net.send(VisibleLogic.encodeState(dodgeX,dodgeY,playerHp,playerArmor,0,false,false,curWeapon,false,false,false));
        toast(net.isConnected()?"Connected via "+net.transport:"Reconnecting via relay/direct...");}
      else toast("Reconnect only in multiplayer");}
    else if(a.equals("cover")){if(inCover!=null){inCover=null;addFeed("Left cover");}
      else{ // nearest cover
        Cover best=null;float bd=1e9f;for(Cover c:covers){float d=(float)Math.hypot(c.x-0.5f,c.y-0.6f)+c.depth*0.01f;if(d<bd){bd=d;best=c;}}
        inCover=best;crouch=false;addFeed("Behind "+(best!=null?best.name:"cover")+" — damage -70%. Hold AIM to peek.");
        SoundFx.play(soundOn,"pickup");vibrate(50);}}
    else if(a.startsWith("cover_")){int i=Integer.parseInt(a.substring(6));
      if(i<covers.size()){inCover=covers.get(i);addFeed("Behind "+inCover.name+" — damage -70%. Hold AIM to peek.");}}
    else if(a.equals("crouch")){crouch=!crouch;addFeed(crouch?"Crouching — damage -30%, harder to hit":"Standing");}
    else if(a.equals("shield")){if(shieldsLeft<=0){addText(.5f,.7f,"No shields left — killstreak/pickups give more",0xFFFFCC80);}
      else{shieldsLeft--;shield.deploy(System.currentTimeMillis(),8000);
        shieldDeployAt=System.currentTimeMillis();if(multi&&net!=null)net.send("SHIELDUP");
        addFeed("Shield up! Blocks FRONT fire ("+Math.round(GameLogic.ShieldState.MAX_HP)+" HP), you shoot out freely. Flanked = bypassed.");
        SoundFx.play(soundOn,"lock");vibrate(70);}}
    else if(a.equals("decoy")){if(decoysLeft<=0){addText(.5f,.7f,"No decoy left this round",0xFFFFCC80);}
      else{decoysLeft--;decoyUntil=System.currentTimeMillis()+8000;if(multi&&net!=null)net.send("DECOYUP");addFeed("Decoy hologram deployed — enemies shoot it!");
        SoundFx.play(soundOn,"scan");}}
    else if(a.equals("ping_marker")){pingX=aimX();pingY=aimY();pingMarkAt=System.currentTimeMillis();
      addFeed("Ping marked");SoundFx.play(soundOn,"click");
      if(multi&&net!=null)net.send("MARK|"+pingX+"|"+pingY);}
    else if(a.equals("grenade_type")){grenadeType=grenadeType.equals("frag")?"smoke":grenadeType.equals("smoke")?"flash":"frag";
      addFeed("Grenade type: "+grenadeType.toUpperCase(Locale.US));}
    // in-game
    else if(a.equals("fire")){/* hold handled in touch */}
    else if(a.equals("aim")){/* hold handled in touch */}
    else if(a.equals("reload"))startReload();
    else if(a.equals("switch")){curWeapon=(curWeapon==primaryIdx)?secondaryIdx:primaryIdx;reloading=false;switchAt=System.currentTimeMillis();addFeed("Weapon: "+weapon().name);SoundFx.play(soundOn,"reload");}
    else if(a.equals("wheel")){wheelOpen=!wheelOpen;if(wheelOpen)wheelOpenedAt=System.currentTimeMillis();}
    else if(a.equals("grenade"))throwGrenade();
    else if(a.equals("scan"))scanFloor();
    else if(a.equals("pickup"))collectPickup();
    else if(a.equals("chat"))chatOpen=!chatOpen;
    else if(a.startsWith("quickchat_")){String[] msgs={"GG!","Nice shot!","Come on!","Need ammo!","Watch out!","Rematch?"};
      int i=Integer.parseInt(a.substring(10));String msg=msgs[Math.min(i,msgs.length-1)];
      chatOpen=false;
      if(multi)sendChatMessage(matchThreadKey,msg);
      else{addFeed(playerName+": "+msg);
        ui.postDelayed(new Runnable(){public void run(){if(inMatch)addFeed((targets.isEmpty()?"Bot":targets.get(0).name)+": Let's go!");}},900);}}
    else if(a.equals("pause")){paused=true;stopEffects("pause");}
  }

  // ---------- View: drawing + touch ----------
  class GameView extends View{
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); RectF tmp=new RectF();
    GameView(Context c){super(c);setFocusable(true);}
    float W,H,U; // U = unit
    public WindowInsets onApplyWindowInsets(WindowInsets insets){
      try{android.graphics.Insets si=insets.getSystemWindowInsets();
        if(getWidth()>0&&getHeight()>0){
          safeL=Math.max(0.008f,si.left/(float)getWidth());safeR=1f-Math.max(0.008f,si.right/(float)getWidth());
          safeT=Math.max(0.008f,si.top/(float)getHeight());safeB=1f-Math.max(0.008f,si.bottom/(float)getHeight());}
      }catch(Exception e){}
      return super.onApplyWindowInsets(insets);}
    float mapX(float nx){return (safeL+nx*(safeR-safeL))*W;}
    float mapY(float ny){return (safeT+ny*(safeB-safeT))*H;}
    RectF mapRect(UiLayout.Btn b){return new RectF(mapX(b.x),mapY(b.y),mapX(b.x+b.w),mapY(b.y+b.h));}
    float easeOut(float t){t=GameLogic.clamp(t,0f,1f);return 1f-(1f-t)*(1f-t)*(1f-t);}
    protected void onDraw(Canvas cv){W=getWidth();H=getHeight();U=Math.min(W,H)/100f;buttons.clear();
      long now=System.currentTimeMillis();
      float shx=0,shy=0;
      float shake=fx.shakeAmount(shakeOn,activeGameplay());
      if(shake>0){float amp=shake*U*1.25f;double t=now/1000.0;
        shx=(float)(Math.sin(t*47.0)+0.55*Math.sin(t*71.0))*0.5f*amp;
        shy=(float)(Math.cos(t*53.0)+0.55*Math.sin(t*83.0))*0.5f*amp;}
      float trans=easeOut((now-screenChangedAt)/260f);
      cv.save();cv.translate(shx+(1f-trans)*W*0.035f,shy);
      if(screen==Screen.GAME||screen==Screen.RESULT||screen==Screen.LOBBY){
        if(!cameraActive&&!liveRoom.isLive()&&liveRoom.state!=LiveRoomLogic.State.CONNECTING)drawFallbackRoom(cv);
        if(screen==Screen.LOBBY)drawLobby(cv);else drawGame(cv);}
      else{drawMenuBg(cv);
        if(screen==Screen.SPLASH)drawSplash(cv);
        else if(screen==Screen.NAME_SETUP)drawNameSetup(cv);
        else if(screen==Screen.MENU)drawMenu(cv);
        else if(screen==Screen.PROFILE)drawProfile(cv);
        else if(screen==Screen.PROFILE_QR)drawProfileQr(cv);
        else if(screen==Screen.FRIENDS)drawFriends(cv);
        else if(screen==Screen.CHAT_LIST)drawChatList(cv);
        else if(screen==Screen.CHAT_THREAD)drawChatThread(cv);
        else if(screen==Screen.UPDATE)drawUpdate(cv);
        else if(screen==Screen.PUBLIC)drawPublic(cv);
        else if(screen==Screen.HUD_EDITOR)drawHudEditor(cv);
        else if(screen==Screen.PRACTICE_SETUP)drawPracticeSetup(cv);
        else if(screen==Screen.CONNECT)drawConnect(cv);
        else if(screen==Screen.HOST_WAIT)drawHostWait(cv);
        else if(screen==Screen.SETTINGS)drawSettings(cv);
        else if(screen==Screen.SETTINGS2)drawSettings2(cv);
        else if(screen==Screen.LOADOUT)drawLoadout(cv);
        else if(screen==Screen.HELP)drawHelp(cv);
        else if(screen==Screen.QR_SCAN)drawQrScan(cv);}
      drawPicker(cv);
      drawBanner(cv,now);
      cv.restore();
      if(trans<1f){p.setColor(((int)(120*(1f-trans))<<24)|0x000000);cv.drawRect(0,0,W,H,p);}}
    void drawBanner(Canvas cv,long now){ // v2.5.1 toast: top zone, never over buttons
      if(bannerText.length()==0||now>bannerUntil)return;
      float[] z=UiLayout.toastZone();
      int lines=Math.max(1,Math.min(3,(bannerText.length()+51)/52));
      RectF r=new RectF(W*z[0],H*z[1],W*(z[0]+z[2]),H*z[1]+U*(6f+lines*4.4f));
      panel(cv,r,0xE60A1C30,0xFF00E5FF);
      wrapText(cv,bannerText,r.centerX(),r.top+U*5.2f,2.8f,0xFFFFFFFF,52);}
    void text(Canvas cv,String s,float x,float y,float size,int color,Paint.Align al,boolean bold){
      p.setColor(color);p.setTextSize(size*U);p.setTextAlign(al);
      boolean bengali=false;for(int i=0;i<s.length();i++)if(s.charAt(i)>=0x0980&&s.charAt(i)<=0x09FF){bengali=true;break;}
      p.setTypeface(bengali?Art.bangla():(bold&&size>=4.2f?Art.display():Art.body(bold)));
      p.setShadowLayer(4,0,2,0xAA000000);cv.drawText(s,x,y,p);p.clearShadowLayer();}
    void panel(Canvas cv,RectF r,int fill,int stroke){ // v2.3 glass panel
      p.setColor(0x66000000);cv.drawRoundRect(new RectF(r.left,r.top+U*0.8f,r.right,r.bottom+U*0.8f),U*2.2f,U*2.2f,p);
      LinearGradient pg=new LinearGradient(r.left,r.top,r.left,r.bottom,fill,
        (fill&0xFF000000)|0x06182B,Shader.TileMode.CLAMP);
      p.setShader(pg);cv.drawRoundRect(r,U*2.2f,U*2.2f,p);p.setShader(null);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.30f);p.setColor(stroke);
      cv.drawRoundRect(r,U*2.2f,U*2.2f,p);
      p.setStrokeWidth(U*0.22f);p.setColor(0x55FFFFFF);
      cv.drawLine(r.left+U*2.4f,r.top+U*0.55f,r.right-U*2.4f,r.top+U*0.55f,p);
      p.setStyle(Paint.Style.FILL);}
    void btn(Canvas cv,String action,String label,RectF r,int color,boolean selected){
      btn(cv,action,label,"",r,color,selected);}
    void btn(Canvas cv,String action,String label,String subtitle,RectF r,int color,boolean selected){
      buttons.add(new BtnPx(action,label,new RectF(r),color));
      float opacity=0.45f+hudOpacityIdx*0.18f;
      HudLayout.Control hc=hudLayout==null?null:hudLayout.get(action);
      if(hc!=null&&(screen==Screen.GAME||screen==Screen.HUD_EDITOR))opacity*=hc.opacity;
      int alpha=(int)(255*GameLogic.clamp(opacity,0.12f,1f));
      if(nightEffective&&nightRedHud&&screen==Screen.GAME)color=NightMode.redHudColor(color);
      boolean pressed=action.equals(pressedAction)&&System.currentTimeMillis()-pressedAt<150;
      RectF d=new RectF(r);
      if(pressed){float ix=r.width()*0.035f,iy=r.height()*0.07f;d.inset(ix,iy);}
      if(screen!=Screen.GAME&&screen!=Screen.HUD_EDITOR){
        float enter=easeOut((System.currentTimeMillis()-screenChangedAt-buttons.size()*45)/300f);
        d.offset(0,(1f-enter)*U*2.2f);}
      p.setColor(0x55000000);cv.drawRoundRect(new RectF(d.left,d.top+U*0.7f,d.right,d.bottom+U*0.7f),U*2f,U*2f,p);
      LinearGradient bg=new LinearGradient(d.left,d.top,d.left,d.bottom,
        selected||pressed?(alpha<<24)|0x0E5A6E:(alpha<<24)|0x16283F,
        selected||pressed?(alpha<<24)|0x083344:(alpha<<24)|0x0A1626,Shader.TileMode.CLAMP);
      p.setShader(bg);cv.drawRoundRect(d,U*2f,U*2f,p);p.setShader(null);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*(selected?0.42f:0.28f));
      p.setColor(selected||pressed?0xFF00E5FF:color);cv.drawRoundRect(d,U*2f,U*2f,p);p.setStyle(Paint.Style.FILL);
      if(screen!=Screen.GAME){p.setColor(selected?0xFF69F0AE:color);
        cv.drawRoundRect(new RectF(d.left+U*0.9f,d.top+d.height()*0.22f,d.left+U*1.7f,d.bottom-d.height()*0.22f),U*0.4f,U*0.4f,p);}
      String shown=tr(label);float size=Math.min(3.4f,d.height()/U*0.34f);
      p.setTextSize(size*U);p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
      float tw=p.measureText(shown);
      if(tw>d.width()*0.92f&&tw>0)size*=d.width()*0.92f/tw;
      int titleColor=nightEffective&&nightRedHud&&screen==Screen.GAME?0xFFFF8A80:0xFFFFFFFF;
      if(subtitle!=null&&subtitle.length()>0){
        // v2.2.1: title+subtitle as one centred stack (UiLayout.stacked) — the
        // subtitle is never painted at a fixed fraction over the title again.
        String sub=tr(subtitle);float subSize=Math.min(2.5f,size*0.74f);
        p.setTextSize(subSize*U);p.setTypeface(Typeface.DEFAULT);
        float sw=p.measureText(sub);
        if(sw>d.width()*0.92f&&sw>0)subSize*=d.width()*0.92f/sw;
        float[] st=UiLayout.stacked(d.height()/U,size,subSize);
        text(cv,shown,d.centerX(),d.top+st[0]*U,st[2],titleColor,Paint.Align.CENTER,true);
        text(cv,sub,d.centerX(),d.top+st[1]*U,st[3],0xFFB0BEC5,Paint.Align.CENTER,false);
      }else{
        text(cv,shown,d.centerX(),d.centerY()+size*U*0.36f,size,titleColor,Paint.Align.CENTER,true);}}
    void btns(Canvas cv,List<UiLayout.Btn> list,Set<String> selected){
      for(UiLayout.Btn b:list){RectF r=mapRect(b);
        String label=b.label;
        if(b.action.equals("set_fireside"))label="FIRE SIDE: "+(fireRight?"RIGHT":"LEFT");
        if(b.action.equals("set_sound"))label="SOUND: "+(soundOn?"ON":"OFF");
        if(b.action.equals("set_vibrate"))label="VIBRATION: "+(vibrateOn?"ON":"OFF");
        if(b.action.equals("set_shake"))label="SHAKE: "+(shakeOn?"ON":"OFF");
        if(b.action.equals("set_gyro"))label="GYRO AIM: "+(gyroOn?"ON":"OFF");
        if(b.action.equals("set_person"))label="PERSON DETECT: "+(personDetect?"ON":"OFF");
        if(b.action.equals("set_name")||b.action.equals("profile_name"))label="PLAYER NAME:  "+playerName+"   ›";
        if(b.action.equals("set_sensitivity"))label="AIM SENSITIVITY:  "+String.format(Locale.US,"%.1f",sensitivity)+"   ›";
        if(b.action.equals("profile_avatar_icon"))label="AVATAR ICON:  "+ProfileSocial.AVATAR_ICONS[avatarIcon]+"   ›";
        if(b.action.equals("profile_avatar_color"))label="AVATAR COLOUR:  "+ProfileSocial.AVATAR_COLOR_NAMES[avatarColor]+"   ›";
        if(b.action.equals("update_check"))label=b.w<0.2f?"UPDATE v"+appVersion:"CHECK FOR UPDATE  (v"+appVersion+")";
        if(b.action.equals("slot_primary"))label="PRIMARY: "+Weapons.ALL.get(primaryIdx).name;
        if(b.action.equals("slot_secondary"))label="SECONDARY: "+Weapons.ALL.get(secondaryIdx).name;
        if(b.action.equals("set_language"))label="LANGUAGE: "+(bangla?"বাংলা":"English");
        if(b.action.equals("set_crosshair_style"))label="CROSSHAIR: "+(crossStyle==0?"Cross":crossStyle==1?"Dot":"Circle");
        if(b.action.equals("set_crosshair_color"))label="CROSSHAIR COLOUR: "+new String[]{"White","Cyan","Yellow","Pink","Green"}[crossColorIdx];
        if(b.action.equals("set_hud_size"))label="HUD SIZE: "+new String[]{"Small","Medium","Large"}[hudSizeIdx];
        if(b.action.equals("set_hud_opacity"))label="HUD OPACITY: "+(hudOpacityIdx+1)+"/4";
        if(b.action.equals("set_autofire"))label="AUTO-FIRE: "+(autoFire?"ON":"OFF");
        if(b.action.equals("set_aimassist"))label="AIM ASSIST: "+new String[]{"OFF","LOW","HIGH"}[aimAssist];
        if(b.action.equals("set_sfxvol"))label="SFX VOLUME: "+sfxVolIdx+"/3";
        if(b.action.equals("set_musicvol"))label="MUSIC VOLUME: "+musicVolIdx+"/3";
        if(b.action.equals("set_vibint"))label="VIBRATION POWER: "+new String[]{"LOW","MED","HIGH"}[vibIntIdx];
        if(b.action.equals("set_fps"))label="FPS COUNTER: "+(fpsOn?"ON":"OFF");
        if(b.action.equals("set_colorblind"))label="COLOURBLIND: "+(colorblind?"ON":"OFF");
        if(b.action.equals("set_dmgnum"))label="DAMAGE NUMBERS: "+(dmgNum?"ON":"OFF");
        if(b.action.equals("set_quality"))label="GRAPHICS: "+new String[]{"LOW","MED","HIGH"}[qualityIdx];
        if(b.action.equals("set_night_mode"))label="NIGHT VISION: "+NightMode.modeName(nightMode);
        if(b.action.equals("set_night_red"))label="DIM RED HUD: "+(nightRedHud?"ON":"OFF");
        if(b.action.equals("set_torch"))label="TORCH: "+(torchOn?"ON":"OFF");
        if(b.action.equals("set_walk"))label="WALK-AROUND: "+(walkOn?"ON":"OFF");
        if(b.action.equals("set_walk_sens"))label="WALK SENSITIVITY: "+viewpoint.sensName();
        if(b.action.equals("dm_time"))label="MATCH TIME: "+GameLogic.dmLabel(dmTimeIdx);
        if(b.action.equals("help_page"))label=helpPage==0?"NEXT PAGE >>":"<< PREV PAGE";
        if(b.action.equals("night_toggle"))label="NIGHT VISION: "+NightMode.modeName(nightMode)+(nightEffective?" • ACTIVE":"");
        if(b.action.equals("torch"))label="TORCH / FLASHLIGHT: "+(torchOn?"ON":"OFF");
        if(b.action.startsWith("set_")&&!label.endsWith("›"))label=label+"   ›";
        btn(cv,b.action,label,b.subtitle,r,0xFF00B8D4,selected!=null&&selected.contains(b.action));}}
    Set<String> sel(String...a){return new HashSet<String>(Arrays.asList(a));}
    void header(Canvas cv,String title,String sub){ // v2.3 design system header
      text(cv,"TAG ARENA AR",W*0.5f,H*0.042f,2.3f,0xFFFFD740,Paint.Align.CENTER,true);
      text(cv,title,W*0.5f,H*0.092f,5.8f,0xFFFFFFFF,Paint.Align.CENTER,true);
      if(sub!=null&&sub.length()>0)text(cv,sub,W*0.5f,H*0.132f,2.7f,0xFF9FB6C9,Paint.Align.CENTER,false);
      LinearGradient hg=new LinearGradient(W*0.40f,0,W*0.60f,0,
        new int[]{0x0000E5FF,0xFF00E5FF,0xFFFFD740,0x00FFD740},null,Shader.TileMode.CLAMP);
      p.setShader(hg);cv.drawRoundRect(new RectF(W*0.40f,H*0.148f,W*0.60f,H*0.148f+U*0.6f),U,U,p);p.setShader(null);}
    void drawAvatar(Canvas cv,float cx,float cy,float r,int icon,int colorIdx,String initials){
      int col=ProfileSocial.AVATAR_COLORS[Math.abs(colorIdx)%ProfileSocial.AVATAR_COLORS.length];
      p.setColor(0x3300E5FF);cv.drawCircle(cx,cy,r*1.18f,p);
      LinearGradient g=new LinearGradient(cx-r,cy-r,cx+r,cy+r,col,0xFF0A2A5E,Shader.TileMode.CLAMP);
      p.setShader(g);cv.drawCircle(cx,cy,r,p);p.setShader(null);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.5f);p.setColor(0xFFFFFFFF);
      cv.drawCircle(cx,cy,r,p);p.setStyle(Paint.Style.FILL);
      String glyph=icon==1?"◎":icon==2?"⛨":icon==3?"➤":icon==4?"◉":icon==5?"◆":icon==6?"★":icon==7?"⚡":initials;
      text(cv,glyph,cx,cy+r*0.36f,r/U*0.85f,0xFFFFFFFF,Paint.Align.CENTER,true);}
    void drawNameSetup(Canvas cv){
      drawLogo(cv,W/2,H*0.24f,U*11f,1f);
      text(cv,"WELCOME TO TAG ARENA AR",W/2,H*0.42f,6.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"What is YOUR player name? It shows in matches, public rooms and friends.",W/2,H*0.475f,3f,0xFFB0BEC5,Paint.Align.CENTER,false);
      btns(cv,UiLayout.nameSetup(),null);
      text(cv,"Generated names carry a unique random code, so no two players share one.",W/2,H*0.755f,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);
      text(cv,"You can change your name anytime in PROFILE.",W/2,H*0.80f,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawProfile(Canvas cv){
      header(cv,"MY PROFILE","Your own profile — share it, friends add you with your code");
      ProfileSocial.Profile me=myProfile();int xp=myXp();
      RectF card=new RectF(W*0.045f,H*0.175f,W*0.405f,H*0.80f);
      panel(cv,card,0xE6081A33,0xFF00B8D4);
      drawAvatar(cv,card.centerX(),H*0.33f,U*8.5f,avatarIcon,avatarColor,me.initials());
      text(cv,me.name,card.centerX(),H*0.475f,5.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"LEVEL "+me.level,card.centerX(),H*0.525f,3.6f,0xFFFFD740,Paint.Align.CENTER,true);
      RectF xpBar=new RectF(card.left+U*3,H*0.555f,card.right-U*3,H*0.585f);
      panel(cv,xpBar,0xAA000000,0xFF546E7A);
      float frac=ProfileSocial.xpForNextLevel(xp)==0?1f:
        ProfileSocial.xpIntoLevel(xp)/(float)ProfileSocial.xpForNextLevel(xp);
      p.setColor(0xFFFFD740);cv.drawRect(xpBar.left,xpBar.top,xpBar.left+xpBar.width()*frac,xpBar.bottom,p);
      text(cv,xp+" XP",card.centerX(),H*0.625f,2.7f,0xFFB0BEC5,Paint.Align.CENTER,false);
      int shots=prefs.getInt("stat_shots",0),hits=prefs.getInt("stat_hits",0);
      String acc=shots>0?Math.round(hits*100f/shots)+"%":"—";
      text(cv,"Wins "+me.wins+"   •   Tags "+me.kills+"   •   Matches "+me.matches,card.centerX(),H*0.68f,3f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"Accuracy "+acc+(me.favWeapon.length()>0?"   •   Favourite: "+me.favWeapon:""),card.centerX(),H*0.725f,2.9f,0xFFB0BEC5,Paint.Align.CENTER,false);
      text(cv,"ID "+me.id+"  •  "+friends.size()+" friend(s)",card.centerX(),H*0.765f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);
      btns(cv,UiLayout.profile(),null);
      java.util.List<String> hist=VisibleLogic.parseHistory(prefs.getString("matchHistory",""));
      if(!hist.isEmpty()){text(cv,"RECENT MATCHES",W*0.69f,H*0.695f,2.8f,0xFFFFD740,Paint.Align.CENTER,true);
        for(int i=0;i<Math.min(3,hist.size());i++)
          text(cv,VisibleLogic.historyLine(hist.get(i)),W*0.69f,H*(0.725f+i*0.032f),2.5f,0xFFB0BEC5,Paint.Align.CENTER,false);}
      java.util.List<String> ach=VisibleLogic.achievements(me.matches,me.wins,me.kills,
        prefs.getInt("stat_best_streak",0),shots,hits);
      if(!ach.isEmpty())text(cv,"★ "+ach.get(ach.size()-1)+(ach.size()>1?"  +"+(ach.size()-1)+" more":""),
        card.centerX(),H*0.795f,2.6f,0xFFFFD740,Paint.Align.CENTER,true);
      text(cv,"Name/avatar changes auto-update for friends who added you (when both online).",
        W*0.69f,H*0.80f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawFriends(Canvas cv){
      header(cv,"FRIENDS","Add by code, invite straight into a match — list stays on your phone");
      RectF card=new RectF(W*0.045f,H*0.175f,W*0.52f,H*0.80f);
      panel(cv,card,0xE6081A33,0xFF00B8D4);
      if(friends.isEmpty()){
        text(cv,"No friends yet",card.centerX(),H*0.36f,4.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
        wrapText(cv,"Tap ADD FRIEND and paste a friend's TA-PROFILE code, or SHARE MY CODE so they can add you.",
          card.centerX(),H*0.45f,3f,0xFFB0BEC5,34);
      }else{
        float y=H*0.205f;
        for(int i=0;i<Math.min(5,friends.size());i++){
          ProfileSocial.Profile f=friends.get(i);
          RectF row=new RectF(card.left+U*2,y,card.right-U*2,y+U*10.5f);
          panel(cv,row,0xCC0D2440,0xFF1E5A78);
          drawAvatar(cv,row.left+U*6,row.centerY(),U*4.2f,f.avatarIcon,f.avatarColor,f.initials());
          float[] fst=UiLayout.stacked(row.height()/U,3.6f,2.6f);
          text(cv,f.name,row.left+U*12,row.top+fst[0]*U,fst[2],0xFFFFFFFF,Paint.Align.LEFT,true);
          text(cv,"Level "+f.level+" • Wins "+f.wins+" • Tags "+f.kills,row.left+U*12,row.top+fst[1]*U,fst[3],0xFF9FB6C9,Paint.Align.LEFT,false);
          int fu=chatStore.unread(SocialSync.threadKeyDm(f.id));
          btn(cv,"friend_chat_"+i,"CHAT"+(fu>0?" ("+fu+")":""),new RectF(row.right-U*39,row.top+U*1.6f,row.right-U*27.5f,row.bottom-U*1.6f),0xFF00E5FF,fu>0);
          btn(cv,"friend_invite_"+i,"INVITE",new RectF(row.right-U*26.5f,row.top+U*1.6f,row.right-U*14.5f,row.bottom-U*1.6f),0xFF69F0AE,false);
          btn(cv,"friend_remove_"+i,"REMOVE",new RectF(row.right-U*13.5f,row.top+U*1.6f,row.right-U*1.2f,row.bottom-U*1.6f),0xFFFF5252,false);
          y+=U*11.6f;}
        if(friends.size()>5)text(cv,"+ "+(friends.size()-5)+" more friend(s) saved",card.centerX(),y+U*2,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);
      }
      btns(cv,UiLayout.friends(),null);
      wrapText(cv,"Names auto-update when both of you are online. Chat works in-game and here — no database, history only on your phones.",
        W*0.76f,H*0.545f,2.7f,0xFFFFCC80,38);
      text(cv,(socialNet!=null&&socialNet.isSocialConnected()
          ?"● Social relay connected":"○ Social relay connecting... (chat queues safely)"),
        W*0.76f,H*0.68f,2.7f,0xFF69F0AE,Paint.Align.CENTER,false);}

    void drawQrMatrix(Canvas cv,boolean[][] qr,float cx,float cy,float sizePx){
      if(qr==null){text(cv,"QR unavailable — use COPY PROFILE CODE",cx,cy,3f,0xFFFFCC80,Paint.Align.CENTER,true);return;}
      int quiet=4;float cell=sizePx/(qr.length+quiet*2);
      float x0=cx-sizePx/2,y0=cy-sizePx/2;
      p.setColor(0xFFFFFFFF);
      cv.drawRoundRect(new RectF(x0-U,y0-U,x0+sizePx+U,y0+sizePx+U),U*2,U*2,p);
      p.setColor(0xFF000000);
      for(int y=0;y<qr.length;y++)for(int x=0;x<qr.length;x++)
        if(qr[y][x])cv.drawRect(x0+(x+quiet)*cell,y0+(y+quiet)*cell,
          x0+(x+quiet+1)*cell+0.5f,y0+(y+quiet+1)*cell+0.5f,p);}
    void drawProfileQr(Canvas cv){
      header(cv,"MY PROFILE QR","Friends scan this with any QR app, or paste the code in ADD FRIEND");
      ProfileSocial.Profile me=myProfile();
      RectF card=new RectF(W*0.045f,H*0.175f,W*0.55f,H*0.86f);
      panel(cv,card,0xE6081A33,0xFF00B8D4);
      drawAvatar(cv,W*0.13f,H*0.27f,U*5.5f,avatarIcon,avatarColor,me.initials());
      text(cv,me.name,W*0.20f,H*0.265f,5f,0xFFFFFFFF,Paint.Align.LEFT,true);
      text(cv,"Level "+me.level+"  •  ID "+me.id,W*0.20f,H*0.31f,2.9f,0xFF9FB6C9,Paint.Align.LEFT,false);
      drawQrMatrix(cv,QrCode.encode(ProfileSocial.profileCode(me)),
        card.centerX(),H*0.575f,Math.min(W*0.34f,H*0.46f));
      btns(cv,UiLayout.profileQr(),null);
      wrapText(cv,"In-game QR scanning is on the roadmap — for now friends scan with any QR app and paste the code, or you SHARE QR IMAGE. Manual code always works.",
        W*0.77f,H*0.76f,2.7f,0xFF90A4AE,36);}
    void drawQrScan(Canvas cv){
      // camera preview is behind (TextureView); frame + instructions on top
      p.setColor(0x66000000);cv.drawRect(0,0,W,H*0.16f,p);cv.drawRect(0,H*0.86f,W,H,p);
      header(cv,"SCAN FRIEND QR","Point the camera at your friend's profile QR code");
      float sz=Math.min(W,H)*0.52f;
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.8f);p.setColor(0xFF69F0AE);
      cv.drawRect(W/2-sz/2,H/2-sz/2,W/2+sz/2,H/2+sz/2,p);p.setStyle(Paint.Style.FILL);
      text(cv,cameraActive?"Scanning… hold steady":"Starting camera… allow permission if asked",
        W/2,H*0.90f,3f,0xFFFFFFFF,Paint.Align.CENTER,true);
      btn(cv,"friends","CANCEL",new RectF(W*0.03f,H*0.03f,W*0.18f,H*0.095f),0xFFFF5252,false);}
    void drawChatList(Canvas cv){
      header(cv,"CHAT","Friend chats + match chat — history only on your phone, no database");
      btns(cv,UiLayout.chatList(),null);
      // build rows: friends first (even without messages), then match/other threads
      chatListKeys.clear();
      List<String> keys=new ArrayList<String>();
      for(ProfileSocial.Profile f:friends)keys.add(SocialSync.threadKeyDm(f.id));
      for(String k:chatStore.threadKeysByRecent())if(!keys.contains(k))keys.add(k);
      RectF card=new RectF(W*0.045f,H*0.175f,W*0.955f,H*0.90f);
      panel(cv,card,0xE6081A33,0xFF00B8D4);
      if(keys.isEmpty()){
        text(cv,"No chats yet",card.centerX(),H*0.38f,4.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
        wrapText(cv,"Add a friend from FRIENDS, then chat here or inside a match. Messages send when both phones are online; offline messages queue safely.",
          card.centerX(),H*0.47f,3f,0xFFB0BEC5,58);
        return;}
      float y=H*0.195f;int shown=0;
      for(String key:keys){
        if(shown>=5)break;
        chatListKeys.add(key);
        String title;int icon=0,color=0;String initials="?";
        if(key.startsWith("dm:")){
          ProfileSocial.Profile f=ProfileSocial.findById(friends,key.substring(3));
          title=f!=null?f.name:"Friend";icon=f!=null?f.avatarIcon:0;
          color=f!=null?f.avatarColor:0;initials=f!=null?f.initials():"?";}
        else title="Match chat ("+key.substring(6)+")";
        SocialSync.Msg last=chatStore.last(key);
        int unread=chatStore.unread(key);
        RectF row=new RectF(card.left+U*2,y,card.right-U*2,y+U*11.5f);
        panel(cv,row,unread>0?0xCC0E3A4D:0xCC0D2440,unread>0?0xFF00E5FF:0xFF1E5A78);
        drawAvatar(cv,row.left+U*6.5f,row.centerY(),U*4.4f,icon,color,initials);
        float[] cst=UiLayout.stacked(row.height()/U,3.8f,2.7f);
        text(cv,title,row.left+U*13,row.top+cst[0]*U,cst[2],0xFFFFFFFF,Paint.Align.LEFT,true);
        String preview=last==null?"Tap to start chatting":
          (last.mine?"You: ":"")+last.text+(last.pending?"  (queued)":"");
        if(preview.length()>52)preview=preview.substring(0,52)+"…";
        text(cv,preview,row.left+U*13,row.top+cst[1]*U,cst[3],0xFF9FB6C9,Paint.Align.LEFT,false);
        if(last!=null)text(cv,SocialSync.timeLabel(last.ts,System.currentTimeMillis()),
          row.right-U*3,row.top+U*4.2f,2.6f,0xFF90A4AE,Paint.Align.RIGHT,false);
        if(unread>0){p.setColor(0xFFFF5252);
          cv.drawCircle(row.right-U*5,row.bottom-U*3.4f,U*3.2f,p);
          text(cv,unread>9?"9+":String.valueOf(unread),row.right-U*5,row.bottom-U*2.2f,2.8f,
            0xFFFFFFFF,Paint.Align.CENTER,true);}
        buttons.add(new BtnPx("chat_open_"+shown,"",new RectF(row),0));
        y+=U*12.6f;shown++;}
      if(keys.size()>5)text(cv,"+ "+(keys.size()-5)+" more chat(s) saved on this phone",
        card.centerX(),y+U*2,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawChatThread(Canvas cv){
      header(cv,chatPeerName.toUpperCase(Locale.US),
        chatThreadKey.startsWith("dm:")
          ?"Direct chat • sends when both online • queued safely offline"
          :"Match chat • continues here after the match");
      for(UiLayout.Btn b:UiLayout.chatThread()){
        if(!chatThreadKey.startsWith("dm:")&&!b.action.equals("chat_back"))continue;
        btn(cv,b.action,b.label,mapRect(b),0xFF00B8D4,false);}
      RectF card=new RectF(W*0.045f,H*0.175f,W*0.955f,H*0.80f);
      panel(cv,card,0xE6081A33,0xFF00B8D4);
      List<SocialSync.Msg> msgs=chatStore.thread(chatThreadKey);
      if(msgs.isEmpty()){
        text(cv,"No messages yet — type below and tap SEND",card.centerX(),H*0.42f,3.6f,
          0xFFB0BEC5,Paint.Align.CENTER,false);return;}
      int maxShow=7;int from=Math.max(0,msgs.size()-maxShow);
      float y=H*0.205f;
      for(int i=from;i<msgs.size();i++){
        SocialSync.Msg m=msgs.get(i);
        String body=m.text;
        List<String> lines=new ArrayList<String>();
        String rest=body;
        while(rest.length()>44){int cut=rest.lastIndexOf(' ',44);if(cut<14)cut=44;
          lines.add(rest.substring(0,cut));rest=rest.substring(cut).trim();}
        lines.add(rest);
        float bh=U*(4.6f+lines.size()*3.9f);
        float bw=W*0.52f;
        float bx=m.mine?card.right-U*3-bw:card.left+U*3;
        RectF bubble=new RectF(bx,y,bx+bw,y+bh);
        panel(cv,bubble,m.mine?0xCC0E4D5C:0xCC132A45,m.mine?0xFF00E5FF:0xFF2A5A78);
        float ty=y+U*4.4f;
        for(String line:lines){
          text(cv,line,bx+U*2.4f,ty,3f,0xFFFFFFFF,Paint.Align.LEFT,false);ty+=U*3.9f;}
        String meta=(m.mine?"You":m.senderName)+"  •  "
          +SocialSync.timeLabel(m.ts,System.currentTimeMillis())
          +(m.mine?(m.delivered?"  •  delivered":m.pending?"  •  queued":"  •  sent"):"");
        text(cv,meta,m.mine?bubble.right-U*2.4f:bubble.left+U*2.4f,y+bh-U*1.1f,2.3f,
          0xFF9FB6C9,m.mine?Paint.Align.RIGHT:Paint.Align.LEFT,false);
        y+=bh+U*1.7f;
        if(y>H*0.78f)break;}}
    void drawUpdate(Canvas cv){
      header(cv,"UPDATE","In-game update from GitHub — profile, friends and settings stay safe");
      drawLogo(cv,W/2,H*0.27f,U*7.5f,1f);
      text(cv,"TagArena AR  v"+appVersion,W/2,H*0.415f,5f,0xFFFFFFFF,Paint.Align.CENTER,true);
      if(pendingRelease!=null)
        text(cv,"NEW VERSION  v"+pendingRelease.version()+"  AVAILABLE",W/2,H*0.465f,4f,0xFF69F0AE,Paint.Align.CENTER,true);
      float y=H*0.515f;
      for(String line:updateStatus.split("\n")){wrapText(cv,line,W/2,y,3f,0xFFFFFFFF,66);y+=U*4.6f;}
      if(pendingRelease!=null&&pendingRelease.notes.length()>0){
        String notes=y<H*0.60f?UpdateLogic.shortNotes(pendingRelease.notes,2):"";
        for(String line:notes.split("\n")){wrapText(cv,line,W/2,y,2.6f,0xFFB0BEC5,72);y+=U*4f;}}
      if(updateBusy||updateProgress>=0){
        RectF bar=new RectF(W*0.27f,H*0.645f,W*0.73f,H*0.675f);
        panel(cv,bar,0xAA000000,0xFF00B8D4);
        float frac=updateProgress<0?(0.5f+0.5f*(float)Math.sin(System.currentTimeMillis()/240.0)):updateProgress/100f;
        p.setColor(0xFF00E5FF);cv.drawRect(bar.left,bar.top,bar.left+bar.width()*frac,bar.bottom,p);
        text(cv,updatePhase+(updateProgress>=0?"  "+updateProgress+"%":""),W/2,H*0.632f,2.9f,0xFF00E5FF,Paint.Align.CENTER,true);}
      // one primary action at a time: install when update known, else check
      for(UiLayout.Btn b:UiLayout.update()){
        if(b.action.equals("update_install")&&pendingRelease==null)continue;
        if(b.action.equals("update_now")&&pendingRelease!=null)continue;
        btn(cv,b.action,updateBusy?"WORKING...":b.label,mapRect(b),0xFF69F0AE,pendingRelease!=null);}
      text(cv,"Only the game updates — Android installs over the old version and keeps your data.",
        W/2,H*0.86f,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawPicker(Canvas cv){
      if(pickerKey==null)return;
      long now=System.currentTimeMillis();
      float in=easeOut((now-pickerOpenedAt)/240f);
      p.setColor(((int)(170*in)<<24)|0x000000);cv.drawRect(0,0,W,H,p);
      float slide=(1f-in)*H*0.10f;
      RectF sheet=new RectF(W*0.13f,H*0.16f+slide,W*0.87f,H*0.94f+slide);
      panel(cv,sheet,0xF2081A33,0xFF00E5FF);
      text(cv,pickerTitle,W/2,H*0.245f+slide,5f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"Tap to choose — applies and saves instantly",W/2,H*0.288f+slide,2.7f,0xFF9FB6C9,Paint.Align.CENTER,false);
      if(pickerKey.equals("set_sensitivity")){
        text(cv,String.format(Locale.US,"%.1f",sensitivity),W/2,H*0.52f+slide,11,0xFF00E5FF,Paint.Align.CENTER,true);
        text(cv,"0.5 = slow and steady   •   2.0 = very fast",W/2,H*0.60f+slide,2.9f,0xFFB0BEC5,Paint.Align.CENTER,false);
        for(UiLayout.Btn b:UiLayout.pickerStepper()){
          RectF r=mapRect(b);r.offset(0,slide);
          btn(cv,b.action,b.label,r,0xFF00B8D4,false);}
        return;}
      List<UiLayout.Btn> rows=UiLayout.picker(pickerOptions.length);
      for(int i=0;i<pickerOptions.length&&i<rows.size();i++){
        UiLayout.Btn b=rows.get(i);RectF r=mapRect(b);r.offset(0,slide);
        boolean sel=i==pickerSelected;
        btn(cv,b.action,(sel?"✓  ":"")+pickerOptions[i],r,sel?0xFF69F0AE:0xFF00B8D4,sel);}
      UiLayout.Btn close=rows.get(rows.size()-1);
      RectF cr=mapRect(close);cr.offset(0,slide);
      btn(cv,close.action,close.label,cr,0xFFFF5252,false);}
    void drawArtCover(Canvas cv,String name,int dimAlpha){
      Bitmap b=Art.bmp(MainActivity.this,name);if(b==null)return;
      float scale=Math.max(W/(float)b.getWidth(),H/(float)b.getHeight());
      float dw=b.getWidth()*scale,dh=b.getHeight()*scale;
      p.setFilterBitmap(true);p.setAlpha(255);
      cv.drawBitmap(b,null,new RectF((W-dw)/2,(H-dh)/2,(W+dw)/2,(H+dh)/2),p);
      if(dimAlpha>0){p.setColor((dimAlpha<<24)|0x020A18);cv.drawRect(0,0,W,H,p);}}
    void drawMenuBg(Canvas cv){ // v2.3: bundled arena artwork + animated light
      long now=System.currentTimeMillis();
      drawArtCover(cv,screen==Screen.SPLASH?"splash_bg":"menu_bg",screen==Screen.MENU?70:105);
      LinearGradient g=new LinearGradient(0,0,W,H,0xFF010816,0xFF0A2450,Shader.TileMode.CLAMP);
      p.setShader(g);cv.drawRect(0,0,W,H,p);p.setShader(null);
      float drift=(float)Math.sin(now/2600.0)*W*0.05f;
      RadialGradient aurora=new RadialGradient(W*0.78f+drift,H*0.10f,W*0.55f,0x3300E5FF,0x00000000,Shader.TileMode.CLAMP);
      p.setShader(aurora);cv.drawRect(0,0,W,H,p);p.setShader(null);
      RadialGradient aurora2=new RadialGradient(W*0.08f-drift,H*0.92f,W*0.45f,0x2269F0AE,0x00000000,Shader.TileMode.CLAMP);
      p.setShader(aurora2);cv.drawRect(0,0,W,H,p);p.setShader(null);
      for(int i=0;i<46;i++){float sx=((i*137.5f)%100)/100f*W,sy=((i*89.3f)%62)/100f*H;
        float tw=0.35f+0.65f*(float)Math.abs(Math.sin(now/900.0+i));
        p.setColor(((int)(140*tw)<<24)|0xBFEFFF);cv.drawCircle(sx,sy,U*0.22f,p);}
      p.setStyle(Paint.Style.STROKE);
      for(int i=0;i<4;i++){p.setColor(0x1C00E5FF);p.setStrokeWidth(U*0.3f);
        float rr=U*(12+i*8)+ (float)Math.sin(now/1400.0+i)*U*0.5f;
        cv.drawCircle(W*0.20f,H*0.34f,rr,p);}
      p.setColor(0x2A00E5FF);
      for(int i=0;i<=12;i++){float x=W*i/12f;cv.drawLine(W*0.5f+(x-W*0.5f)*0.22f,H*0.78f,x,H,p);}
      for(int i=0;i<5;i++){float y=H*0.78f+(H*0.22f)*(i*i)/16f;cv.drawLine(0,y,W,y,p);}
      p.setStyle(Paint.Style.FILL);}
    /** Final approved TagArena AR logo (logo-game.webp): hologram soldier locked
        in a premium cyan crosshair+tag, red target dot, deep navy. Drawn from the embedded
        bitmap so splash/menu match the launcher icon exactly; vector fallback below
        only if the bitmap ever fails to decode. r = symbol radius in px. */
    void drawLogo(Canvas cv,float cx,float cy,float r,float alpha){
      int a=(int)(255*GameLogic.clamp(alpha,0f,1f));
      if(!logoTried){logoTried=true;
        try{int id=getResources().getIdentifier("logo_game","drawable",getPackageName());
          if(id!=0)logoBmp=BitmapFactory.decodeResource(getResources(),id);}catch(Exception e){logoBmp=null;}}
      if(logoBmp!=null){
        float size=r*2.6f;
        p.setStyle(Paint.Style.FILL);p.setAlpha(a);p.setFilterBitmap(true);
        cv.drawBitmap(logoBmp,null,new RectF(cx-size/2,cy+size*0.07f-size/2,cx+size/2,cy+size*0.07f+size/2),p);
        p.setAlpha(255);return;}
      p.setColor((a<<24)|0x00E7F2);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*0.11f);p.setStrokeCap(Paint.Cap.BUTT);
      cv.drawArc(new RectF(cx-r,cy-r,cx+r,cy+r),138,262,false,p);
      p.setStrokeWidth(Math.max(1f,r*0.045f));
      cv.drawLine(cx,cy-r*0.95f,cx,cy+r*0.75f,p);
      cv.drawLine(cx-r*0.95f,cy,cx+r*0.95f,cy,p);
      p.setStyle(Paint.Style.FILL);
      Path t=new Path();
      t.moveTo(cx-r*0.61f,cy+r*0.78f);
      t.lineTo(cx-r*0.53f,cy+r*0.48f);
      t.quadTo(cx-r*0.28f,cy+r*0.80f,cx,cy+r*0.75f);
      t.lineTo(cx+r*0.78f,cy+r*0.63f);
      t.lineTo(cx,cy+r*1.37f);
      t.close();
      cv.drawPath(t,p);
    }
    void drawSplash(Canvas cv){
      long now=System.currentTimeMillis();float k=easeOut((now-splashAt)/650f);
      float pulse=1f+0.03f*(float)Math.sin(now/300.0);
      drawLogo(cv,W/2,H*0.36f,U*17f*pulse*(0.7f+0.3f*k),k);
      text(cv,"TAG ARENA",W/2,H*0.635f,10.5f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"A R",W/2,H*0.738f,6.5f,0xFF00E5FF,Paint.Align.CENTER,true);
      text(cv,"Real-room AR shooter • Engineered by Shahriar Hasan",W/2,H*0.798f,2.9f,0xFFB0BEC5,Paint.Align.CENTER,false);
      RectF bar=new RectF(W*0.36f,H*0.845f,W*0.64f,H*0.862f);
      panel(cv,bar,0xAA0B1C2A,0xFF00B8D4);p.setColor(0xFF00E5FF);
      cv.drawRect(bar.left,bar.top,bar.left+bar.width()*Math.min(1f,(now-splashAt)/1200f),bar.bottom,p);
      text(cv,"v"+appVersion,W/2,H*0.91f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawMenu(Canvas cv){
      long now=System.currentTimeMillis();
      float bob=(float)Math.sin(now/650.0)*U*0.35f;
      // hero identity panel (left)
      RectF hero=new RectF(W*0.045f,H*0.115f,W*0.385f,H*0.795f);
      panel(cv,hero,0xB3081A33,0xFF00B8D4);
      Bitmap heroBmp=Art.bmp(MainActivity.this,"hero");
      if(heroBmp!=null){p.setFilterBitmap(true);p.setAlpha(150);
        cv.drawBitmap(heroBmp,null,new RectF(hero.right-U*19f,hero.bottom-U*24f,hero.right-U*1f,hero.bottom-U*1f),p);p.setAlpha(255);}
      drawLogo(cv,hero.centerX(),H*0.30f+bob,U*10.5f,1f);
      text(cv,"TAG ARENA",hero.centerX(),H*0.495f,7.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"A R",hero.centerX(),H*0.572f,5f,0xFF00E5FF,Paint.Align.CENTER,true);
      ProfileSocial.Profile me=myProfile();
      drawAvatar(cv,W*0.105f,H*0.655f,U*4.6f,avatarIcon,avatarColor,me.initials());
      text(cv,me.name,W*0.155f,H*0.645f,4.2f,0xFFFFFFFF,Paint.Align.LEFT,true);
      text(cv,"Level "+me.level+"  •  "+myXp()+" XP",W*0.155f,H*0.69f,2.9f,0xFFFFD740,Paint.Align.LEFT,false);
      text(cv,"Wins "+me.wins+"  •  Tags "+me.kills+"  •  Matches "+me.matches,hero.centerX(),H*0.755f,2.6f,0xFF9FB6C9,Paint.Align.CENTER,false);
      // mode cards (right) with subtitles
      btns(cv,UiLayout.menu(),sel("auto_public"));
      int unread=chatStore.totalUnread();
      if(unread>0){float bx=mapX(0.425f),by=mapY(0.845f);
        p.setColor(0xFFFF5252);cv.drawCircle(bx,by,U*3.4f,p);
        text(cv,unread>9?"9+":String.valueOf(unread),bx,by+U*1.2f,3f,0xFFFFFFFF,Paint.Align.CENTER,true);}
      text(cv,Weapons.ALL.size()+" weapons • low-life cover finder • night vision • no database",
        W*0.687f,H*0.545f,2.8f,0xFFCFD8DC,Paint.Align.CENTER,false);
      text(cv,"Clear your play space. Watch where you walk!",W*0.687f,H*0.60f,3f,0xFFFFCC80,Paint.Align.CENTER,true);
      text(cv,"Engineered by Shahriar Hasan  •  v"+appVersion,W*0.687f,H*0.655f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);
      if(friends.size()>0)text(cv,friends.size()+" friend(s) saved — invite them from FRIENDS",
        W*0.687f,H*0.705f,2.8f,0xFF69F0AE,Paint.Align.CENTER,false);}
    void wrapText(Canvas cv,String str,float cx,float y,float size,int color,int maxChars){
      String rest=str==null?"":str;
      while(rest.length()>0){
        String line=rest;
        if(rest.length()>maxChars){int cut=rest.lastIndexOf(' ',maxChars);if(cut<12)cut=maxChars;line=rest.substring(0,cut);}
        text(cv,line,cx,y,size,color,Paint.Align.CENTER,false);y+=U*(size+1.5f);
        rest=rest.substring(line.length()).trim();
      }
    }
    void drawLobby(Canvas cv){
      long now=System.currentTimeMillis();
      p.setColor(cameraActive?0x59020A18:0x33020A18);cv.drawRect(0,0,W,H,p);
      String title=lobbyPractice?"PRACTICE LOBBY — OFFLINE":
        publicMode?"PUBLIC LOBBY — ONLINE":
        connectKind.equals("lan")?"SAME ROOM LOBBY — NO INTERNET":
        connectKind.equals("manual")?"MANUAL LOBBY — DIRECT":"FRIEND LOBBY — ONLINE";
      text(cv,title,W/2,H*0.075f,5.4f,0xFFFFFFFF,Paint.Align.CENTER,true);
      // left panel: room + teams over the real camera
      RectF card=new RectF(W*0.035f,H*0.115f,W*0.515f,H*0.90f);
      panel(cv,card,0xC4081A33,0xFF00B8D4);
      float y=H*0.175f;
      if(!lobbyPractice){
        text(cv,"ROOM CODE",card.centerX(),y,2.7f,0xFF9FB6C9,Paint.Align.CENTER,true);y+=U*7.5f;
        text(cv,roomCode.length()>0?roomCode:"------",card.centerX(),y,9.5f,0xFF00E5FF,Paint.Align.CENTER,true);y+=U*5.5f;
        wrapText(cv,netStatus.length()>0?netStatus:"Waiting...",card.centerX(),y,2.8f,0xFFFFFFFF,40);
        y+=U*11f;
      }else{
        text(cv,"Your real room is the arena — bots stand in it.",card.centerX(),y,3f,0xFFFFFFFF,Paint.Align.CENTER,true);
        y+=U*6f;
        text(cv,"Difficulty: "+new String[]{"EASY","NORMAL","HARD"}[difficulty],card.centerX(),y,2.9f,0xFFB0BEC5,Paint.Align.CENTER,false);
        y+=U*7f;
      }
      // teams
      text(cv,"BLUE TEAM",W*0.065f,y,3f,0xFF40C4FF,Paint.Align.LEFT,true);
      text(cv,"RED TEAM",W*0.315f,y,3f,0xFFFF8A80,Paint.Align.LEFT,true);y+=U*5.2f;
      List<String> blue=lobbyPractice?Arrays.asList(playerName+" (You)"):lobby.blueTeam(playerName,"Ally");
      List<String> red;
      if(lobbyPractice){red=new ArrayList<String>();
        String[] bn={"Viper","Ghost","Raptor","Falcon","Cobra","Wolf","Tiger"};
        for(int i=0;i<lobby.practiceBots();i++)red.add(bn[i%7]+" (Bot)");}
      else if(lobby.guestJoined)red=lobby.redTeam(peerDisplay(),"Enemy");
      else red=Arrays.asList("Waiting for player...");
      int rows=Math.max(blue.size(),red.size());
      for(int i=0;i<rows;i++){
        if(i<blue.size())text(cv,"• "+blue.get(i),W*0.065f,y,2.9f,0xFFFFFFFF,Paint.Align.LEFT,false);
        if(i<red.size())text(cv,"• "+red.get(i),W*0.315f,y,2.9f,0xFFFFFFFF,Paint.Align.LEFT,false);
        y+=U*4.8f;}
      y+=U*1.5f;
      String readyLine=lobbyPractice?"Press START when ready.":
        !lobby.guestJoined?"Waiting for a player to join — joining alone never starts the match.":
        amHost?(lobby.guestReady?"Friend is READY — press START!":"Friend joined — waiting for READY.")
              :(myReady?"You are READY — host presses START.":"Tap I AM READY when you are set.");
      wrapText(cv,readyLine,card.centerX(),y,2.9f,0xFFFFCC80,42);
      // camera status + retry (never silently fake the room)
      CameraLogic.State cs=CameraLogic.state(
        checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED,
        cameraActive,hasCamera,cameraError);
      if(cs!=CameraLogic.State.LIVE){
        btn(cv,"camera_retry","RETRY CAMERA",new RectF(W*0.545f,H*0.115f,W*0.975f,H*0.175f),0xFFFFD740,false);
        wrapText(cv,CameraLogic.fallbackReason(cs,cameraError),W*0.76f,H*0.205f,2.6f,0xFFFFCC80,44);
      }else text(cv,"● LIVE CAMERA — your real room",W*0.76f,H*0.155f,2.8f,0xFF69F0AE,Paint.Align.CENTER,true);
      // right controls
      boolean host=lobbyPractice||amHost;
      if(host){
        text(cv,"MATCH SIZE — total players",W*0.545f,H*0.285f,2.9f,0xFF00E5FF,Paint.Align.LEFT,true);
        // v2.5.1: note sits BELOW the buttons (was drawn across LIVE ROOM CAMERA)
        boolean pasteShown=!lobbyPractice&&netIsManual&&amHost;
        String note=lobbyPractice?"You + bots in your room":
          liveRoom.myConsent?"● LIVE ROOM CAMERA ON — streams only when your friend joins + turns his ON":
          "2 online players + bot-fill to size (more online humans coming)";
        text(cv,note,W*0.76f,H*(pasteShown?0.865f:0.80f),2.5f,
          liveRoom.myConsent&&!lobbyPractice?0xFF69F0AE:0xFF90A4AE,Paint.Align.CENTER,liveRoom.myConsent);
      }else{
        text(cv,"Host controls: "+lobby.size+" players • "+(matchType.equals("dm")?"Deathmatch":"Elimination")
          +" • bot-fill "+(lobby.botFill?"ON":"OFF"),W*0.76f,H*0.315f,3f,0xFFFFFFFF,Paint.Align.CENTER,true);
        wrapText(cv,"The match starts only when the host presses START.",W*0.76f,H*0.375f,2.9f,0xFFB0BEC5,42);
        if(liveRoom.myConsent)text(cv,"● LIVE ROOM CAMERA ON — waiting for both sides",
          W*0.76f,H*0.745f,2.5f,0xFF69F0AE,Paint.Align.CENTER,true);
      }
      if(!lobbyPractice&&liveRoomAllowed()&&cs==CameraLogic.State.LIVE){
        // two short lines in the free band above the controls — never over a button
        text(cv,"LIVE ROOM: see his real room live, he sees yours — both turn it ON.",
          W*0.76f,H*0.205f,2.45f,0xFFB0BEC5,Paint.Align.CENTER,false);
        text(cv,"Dual front+back camera when supported; quality saves battery.",
          W*0.76f,H*0.24f,2.45f,0xFF90A4AE,Paint.Align.CENTER,false);}
      for(UiLayout.Btn b:UiLayout.lobby(host,lobbyPractice)){
        if(b.action.equals("paste_reply")&&!(netIsManual&&amHost))continue;
        String lab=b.label;
        if(b.action.equals("lobby_botfill"))lab="BOT FILL: "+(lobby.botFill?"ON":"OFF");
        if(b.action.equals("lobby_autostart"))lab="AUTO-START: "+(lobby.autoStart?"ON":"OFF");
        if(b.action.equals("lobby_ready"))lab=myReady?"READY ✓ (tap to undo)":"I AM READY";
        if(b.action.equals("lobby_start")&&!lobbyPractice)
          lab=lobby.canStartOnline()?"START MATCH ▶":lobby.guestJoined?"WAITING FOR READY...":"WAITING FOR PLAYER...";
        if(b.action.equals("dm_time"))lab="MATCH TIME: "+GameLogic.dmLabel(dmTimeIdx);
        if(b.action.equals("live_room"))lab=liveRoom.buttonLabel(lobby.guestJoined);
        boolean sel=(b.action.equals("live_room")&&liveRoom.myConsent)
          ||b.action.equals("lobby_size_"+lobby.size)
          ||b.action.equals(matchType.equals("dm")?"mode_dm":"mode_elim")
          ||(b.action.equals("lobby_ready")&&myReady)
          ||(b.action.equals("lobby_start")&&(lobbyPractice||lobby.canStartOnline()));
        btn(cv,b.action,lab,mapRect(b),b.action.equals("lobby_start")?0xFF69F0AE:0xFF00B8D4,sel);}
    }
    void drawPublic(Canvas cv){
      long now=System.currentTimeMillis();
      text(cv,"AUTO PUBLIC — ONLINE",W/2,H*0.105f,5.8f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"One tap public matchmaking • nickname + quick-chat only • no account, no database",
        W/2,H*0.155f,2.7f,0xFFB0BEC5,Paint.Align.CENTER,false);
      btns(cv,UiLayout.publicLobby(),sel(matchType.equals("dm")?"mode_dm":"mode_elim"));
      // animated searching / hosting indicator (smooth pulse, no jitter)
      float pulse=0.5f+0.5f*(float)Math.sin(now/280.0);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.55f);
      for(int i=0;i<3;i++){p.setColor(((int)(70+120*pulse*(1-i*0.25f))<<24)|0x00E5FF);
        cv.drawCircle(W/2,H*0.375f,U*(4.0f+i*2.8f+pulse*0.8f),p);}
      p.setStyle(Paint.Style.FILL);p.setColor(0xFF00E5FF);cv.drawCircle(W/2,H*0.375f,U*2.0f,p);
      String headline=!hasInternet()?"NO INTERNET — AUTO PUBLIC NEEDS INTERNET":
        publicHosting?("HOSTING PUBLIC ROOM  "+roomCode):
        (amHost?"OPENING PUBLIC ROOM":"SEARCHING PUBLIC ROOMS");
      text(cv,headline,W/2,H*0.462f,4.3f,0xFF00E5FF,Paint.Align.CENTER,true);
      wrapText(cv,publicState.length()>0?publicState:netStatus,W/2,H*0.505f,2.9f,0xFFFFFFFF,62);
      if(publicHosting){
        text(cv,"Anyone tapping AUTO PUBLIC can join your lobby. You press START.",
          W/2,H*0.575f,2.9f,0xFFFFCC80,Paint.Align.CENTER,true);
        text(cv,"Waiting "+Math.max(0,(now-publicHostSince)/1000)+"s • "+playerName+" • "+
          (matchType.equals("dm")?"Deathmatch":"Team Elimination"),W/2,H*0.625f,2.8f,0xFFB0BEC5,Paint.Align.CENTER,false);
      }else{
        List<PublicLobby.Room> rooms=PublicLobby.selectRooms(publicRooms,now,publicHostId,matchType,publicFailed);
        if(rooms.isEmpty()){
          long left=Math.max(0,(PublicLobby.SEARCH_MS-(now-publicStartedAt)+999)/1000);
          text(cv,"No open room yet — you will host publicly in "+left+"s if nobody appears.",
            W/2,H*0.585f,2.9f,0xFFFFCC80,Paint.Align.CENTER,true);
        }else{
          text(cv,"OPEN PUBLIC ROOMS — joining first lobby, or tap one:",W/2,H*0.555f,2.9f,0xFF69F0AE,Paint.Align.CENTER,true);
          for(int i=0;i<Math.min(3,rooms.size());i++){
            PublicLobby.Room r=rooms.get(i);
            RectF row=new RectF(W*0.20f,H*(0.585f+i*0.062f),W*0.80f,H*(0.585f+i*0.062f)+U*5.4f);
            btn(cv,"public_join_"+r.code,r.label(),row,0xFF69F0AE,i==0);
          }
        }
      }
      text(cv,"Public rooms are announced for seconds only and expire. Nothing is stored.",
        W/2,H*0.925f,2.5f,0xFF90A4AE,Paint.Align.CENTER,false);
    }
    float hudGlobalScale(){return hudSizeIdx==0?0.8f:hudSizeIdx==1?1f:1.25f;}
    RectF hudRectPx(String action){
      float[] r=hudLayout.rect(action,W/Math.max(1f,H),hudGlobalScale());
      return new RectF(mapX(r[0]),mapY(r[1]),mapX(r[2]),mapY(r[3]));
    }
    void hudBtn(Canvas cv,String action,String label,int color,boolean active){
      HudLayout.Control c=hudLayout.get(action);if(c==null)return;
      RectF r=hudRectPx(action);
      if(nightEffective&&nightRedHud)color=NightMode.redHudColor(color);
      if(c.circle){
        buttons.add(new BtnPx(action,label,new RectF(r),color));
        float cx=r.centerX(),cy=r.centerY(),rad=Math.min(r.width(),r.height())/2f;
        boolean pressed=action.equals(pressedAction)&&System.currentTimeMillis()-pressedAt<150;
        if(pressed)rad*=0.94f;
        float opacity=(0.45f+hudOpacityIdx*0.18f)*c.opacity;
        int alpha=(int)(255*GameLogic.clamp(opacity,0.12f,1f));
        p.setColor(active||pressed?color:(alpha<<24)|0x12202E);cv.drawCircle(cx,cy,rad,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.55f);p.setColor(color);cv.drawCircle(cx,cy,rad,p);
        p.setStyle(Paint.Style.FILL);
        text(cv,tr(label),cx,cy+U*1.4f,Math.max(2.4f,rad/U*0.34f),0xFFFFFFFF,Paint.Align.CENTER,true);
      }else btn(cv,action,label,r,color,active);
    }
    // HUD editor preview maps normalized y 0..1 into 0.09..0.80 of the screen.
    float editorPxX(float nx){return mapX(nx);}
    float editorPxY(float ny){return H*(0.09f+ny*0.71f);}
    float editorNormX(float px){return GameLogic.clamp((px/W-safeL)/Math.max(0.01f,safeR-safeL),0f,1f);}
    float editorNormY(float py){return GameLogic.clamp((py/H-0.09f)/0.71f,0f,1f);}
    void drawHudEditor(Canvas cv){
      text(cv,"HUD LAYOUT EDITOR",W/2,H*0.055f,5.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
      // preview frame + mock readouts so overlaps are visible while arranging
      RectF frame=new RectF(mapX(0),editorPxY(0),mapX(1),editorPxY(1));
      panel(cv,frame,0xAA0B1C2A,0xFF00B8D4);
      p.setColor(0x33263238);cv.drawRect(frame.left,frame.top,frame.right,frame.bottom,p);
      text(cv,"HP 500 / 500",frame.left+U*2,editorPxY(0.245f),2.5f,0xFF69F0AE,Paint.Align.LEFT,true);
      text(cv,"ROUND 1 • 0 — 0",W/2,editorPxY(0.06f),2.7f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"AMMO 40 / 400",mapX(0.792f),editorPxY(0.955f),2.8f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"+",W/2,editorPxY(0.46f),5f,0xAAFFFFFF,Paint.Align.CENTER,true);
      for(HudLayout.Control c:hudLayout.all()){
        float[] nr=hudLayout.rect(c.action,W/Math.max(1f,H),hudGlobalScale());
        RectF r=new RectF(editorPxX(nr[0]),editorPxY(nr[1]),editorPxX(nr[2]),editorPxY(nr[3]));
        buttons.add(new BtnPx("hudctl_"+c.action,c.label,new RectF(r),0));
        boolean sel=c.action.equals(hudSelected);
        if(c.circle){
          p.setColor(sel?0xCC0E4D5C:0xAA12202E);
          cv.drawCircle(r.centerX(),r.centerY(),Math.min(r.width(),r.height())/2f,p);
          p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*(sel?0.7f:0.4f));
          p.setColor(sel?0xFFFFD740:0xFF00B8D4);
          cv.drawCircle(r.centerX(),r.centerY(),Math.min(r.width(),r.height())/2f,p);p.setStyle(Paint.Style.FILL);
          text(cv,c.label,r.centerX(),r.centerY()+U*1.1f,2.7f,0xFFFFFFFF,Paint.Align.CENTER,true);
        }else{
          panel(cv,r,sel?0xCC0E4D5C:0xAA12202E,sel?0xFFFFD740:0xFF00B8D4);
          String shown=c.label;float size=2.6f;p.setTextSize(size*U);
          p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
          float tw=p.measureText(shown);if(tw>r.width()*0.92f&&tw>0)size*=r.width()*0.92f/tw;
          text(cv,shown,r.centerX(),r.centerY()+size*U*0.36f,size,0xFFFFFFFF,Paint.Align.CENTER,true);
        }
      }
      HudLayout.Control sel=hudLayout.get(hudSelected);
      String info=sel==null?"Tap a button, then drag it anywhere.":
        "Selected: "+sel.label+" • size "+Math.round(sel.scale*100)+"% • opacity "+Math.round(sel.opacity*100)+"% — drag to move";
      text(cv,info,W/2,H*0.825f,2.9f,0xFFFFCC80,Paint.Align.CENTER,true);
      btns(cv,UiLayout.hudEditor(),null);
    }
    void drawPracticeSetup(Canvas cv){
      text(cv,"PRACTICE vs BOTS — OFFLINE",W/2,H*0.14f,5.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,"Hologram bots in your room — they move and shoot back. Dodge with the joystick!",W/2,H*0.21f,2.8f,0xFFB0BEC5,Paint.Align.CENTER,false);
      text(cv,"BOTS",W*0.14f,H*0.33f,3,0xFF00E5FF,Paint.Align.LEFT,true);
      text(cv,"DIFFICULTY",W*0.14f,H*0.455f,3,0xFF00E5FF,Paint.Align.LEFT,true);
      text(cv,"MODE",W*0.14f,H*0.575f,3,0xFF00E5FF,Paint.Align.LEFT,true);
      text(cv,"Deathmatch time applies when DEATHMATCH is selected. Duel resets both on every tag.",
        W/2,H*0.765f,2.5f,0xFF90A4AE,Paint.Align.CENTER,false);
      btns(cv,UiLayout.practiceSetup(),sel("bots"+botCount,difficulty==0?"diff_easy":difficulty==1?"diff_normal":"diff_hard",matchType.equals("dm")?"mode_dm":"mode_elim"));}
    void drawConnect(Canvas cv){
      String title=connectKind.equals("lan")?"SAME ROOM (no internet needed)":connectKind.equals("online")?"FRIEND ONLINE FAR — ROOM CODE":"MANUAL INVITE — NO SERVER AT ALL";
      text(cv,title,W/2,H*0.14f,5.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
      String[] lines=connectKind.equals("lan")?
        new String[]{"NO INTERNET NEEDED. Turn on one phone's hotspot,","other phone joins that hotspot WiFi (mobile data can be OFF).","Host creates a room code. Friend JOINs with the code.","Direct phone-to-phone on the local network."}:
        connectKind.equals("online")?
        new String[]{"ONLINE: play from far away. Host gets a 6-character room code.","Friend joins with the code from anywhere (internet needed).","Direct phone-to-phone first, automatic relay backup.","Nothing is stored anywhere. No account, no database."}:
        new String[]{"Host shares an invite code (WhatsApp, anything).","Friend pastes it, sends a reply code back.","100% direct peer-to-peer. No server, no database."};
      float y=H*0.22f;for(String l:lines){text(cv,l,W/2,y,3,0xFFCFD8DC,Paint.Align.CENTER,false);y+=U*4.6f;}
      btns(cv,UiLayout.connectSetup(),sel(connectKind.equals("manual")?"manual":"",matchType.equals("dm")?"mode_dm":"mode_elim"));
      if(connectKind.equals("online"))text(cv,"Direct phone-to-phone first; if your network blocks it, an automatic relay carries the game. Nothing is stored.",W/2,H*0.765f,2.5f,0xFF90A4AE,Paint.Align.CENTER,false);
      else if(connectKind.equals("lan"))text(cv,"Same Room works with NO internet: one phone hotspot + other joins it.",W/2,H*0.765f,2.5f,0xFF90A4AE,Paint.Align.CENTER,false);
      if(netStatus.length()>0)wrapText(cv,netStatus,W/2,H*0.83f,2.7f,0xFFFFCC80,64);}
    void drawHostWait(Canvas cv){
      text(cv,amHost?"YOUR ROOM":"JOINING ROOM",W/2,H*0.16f,5.5f,0xFFFFFFFF,Paint.Align.CENTER,true);
      panel(cv,new RectF(W*0.22f,H*0.22f,W*0.78f,H*0.40f),0xCC0B2A3F,0xFF00E5FF);
      text(cv,roomCode,W/2,H*0.345f,11,0xFF00E5FF,Paint.Align.CENTER,true);
      text(cv,"room code — tell your friend",W/2,H*0.385f,2.6f,0xFFB0BEC5,Paint.Align.CENTER,false);
      // wrap status
      String s=netStatus;int max=44;float y=H*0.46f;
      while(s.length()>0){String line=s.length()<=max?s:s.substring(0,s.lastIndexOf(' ',max)>0?s.lastIndexOf(' ',max):max);
        text(cv,line,W/2,y,2.9f,0xFFFFFFFF,Paint.Align.CENTER,false);y+=U*4.4f;s=s.substring(line.length()).trim();}
      if(netIsManual&&!amHost&&manualReply.length()>0)text(cv,"Reply code ready — tap SHARE INVITE to send it back",W/2,y+U*2,2.7f,0xFFFFCC80,Paint.Align.CENTER,true);
      for(UiLayout.Btn b:UiLayout.hostWait()){
        if(b.action.equals("paste_reply")&&!(netIsManual&&amHost))continue;
        RectF r=mapRect(b);
        btn(cv,b.action,b.action.equals("share_invite")&&(netIsManual&&!amHost)?"SHARE REPLY CODE":b.label,r,0xFF00B8D4,false);}}
    void drawSettings(Canvas cv){
      header(cv,"SETTINGS","Tap any row to choose — like a date / male-female picker");
      btns(cv,UiLayout.settings(),null);
      text(cv,"Every option opens a clean picker. All settings save on this phone only.",
        W/2,H*0.905f,2.7f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawSettings2(Canvas cv){
      header(cv,"MORE OPTIONS","Tap any row to choose");
      btns(cv,UiLayout.settings2(),null);
      if(micTestOn||micTestResult.length()>0){
        float bx=W*0.52f,by=H*0.905f,bw=W*0.40f;
        p.setColor(0xFF10233A);cv.drawRoundRect(new RectF(bx,by,bx+bw,by+H*0.022f),U,U,p);
        p.setColor(micTestLevel>0.16f?0xFF69F0AE:0xFFFFD740);
        cv.drawRoundRect(new RectF(bx,by,bx+bw*Math.min(1f,micTestLevel),by+H*0.022f),U,U,p);
        text(cv,micTestResult,W*0.72f,H*0.955f,2.6f,0xFFFFCC80,Paint.Align.CENTER,false);}}
    void drawLoadout(Canvas cv){
      header(cv,"WEAPONS / LOADOUT",Weapons.ALL.size()+" weapons — every family and era. Pick PRIMARY, then SECONDARY.");
      btns(cv,UiLayout.loadoutSlots(),sel(loadoutSlot==0?"slot_primary":"slot_secondary"));
      int selIdx=loadoutSlot==0?primaryIdx:secondaryIdx;
      drawWeaponBrowser(cv,selIdx,false);
      Weapons.W w=Weapons.ALL.get(selIdx);
      int pi=0;for(int k=0;k<PERKS.length;k++)if(PERKS[k].equals(perk))pi=k;
      btn(cv,"perk_cycle","PERK: "+PERK_NAMES[pi],new RectF(W*0.215f,H*0.915f,W*0.58f,H*0.97f),0xFFCE93D8,false);
      btn(cv,"color_cycle","WEAPON COLOUR",new RectF(W*0.605f,H*0.915f,W*0.97f,H*0.97f),ACCENTS[accentIdx],false);
      text(cv,w.name+": "+w.desc,W*0.592f,H*0.885f,2.7f,0xFFFFCC80,Paint.Align.CENTER,true);}

    /** v2.3 categorised browser for all weapons: category column, search, paging,
        sprite cards. Used by LOADOUT and the in-game WEAPONS wheel. */
    void drawWeaponBrowser(Canvas cv,int selIdx,boolean inGame){
      List<Weapons.W> list=Weapons.filter(Weapons.CATEGORIES[weaponCatIdx],weaponQuery);
      int pages=UiLayout.weaponPages(list.size());
      if(weaponPage>=pages)weaponPage=pages-1;if(weaponPage<0)weaponPage=0;
      for(UiLayout.Btn b:UiLayout.weaponCats()){
        int ci=Integer.parseInt(b.action.substring(11));
        String lab=b.label+" "+Weapons.countIn(b.label.equals("ALL")?null:b.label);
        btn(cv,b.action,lab,mapRect(b),0xFF00B8D4,ci==weaponCatIdx);}
      for(UiLayout.Btn b:UiLayout.weaponTools()){
        String lab=b.label;
        if(b.action.equals("weapon_search"))
          lab=weaponQuery.length()>0?"SEARCH: "+weaponQuery:"SEARCH "+Weapons.ALL.size()+" WEAPONS";
        btn(cv,b.action,lab,mapRect(b),0xFFFFD740,b.action.equals("weapon_search")&&weaponQuery.length()>0);}
      text(cv,"Page "+(weaponPage+1)+" / "+pages+"  •  "+list.size()+" shown",
        W*0.565f,H*0.242f,2.6f,0xFF9FB6C9,Paint.Align.CENTER,false);
      if(list.isEmpty()){
        text(cv,"No weapons match \""+weaponQuery+"\"",W*0.592f,H*0.48f,4f,0xFFFFCC80,Paint.Align.CENTER,true);
        text(cv,"Tap SEARCH and clear the text to see all "+Weapons.ALL.size()+" weapons.",
          W*0.592f,H*0.545f,2.9f,0xFFB0BEC5,Paint.Align.CENTER,false);return;}
      Bitmap sheet=Art.bmp(MainActivity.this,"weapons_sheet");
      long now=System.currentTimeMillis();int order=0;
      for(UiLayout.Btn b:UiLayout.weaponPage(list,weaponPage)){
        int idx=Weapons.indexOf(b.action.substring(7));Weapons.W w=Weapons.ALL.get(idx);
        RectF base=mapRect(b);RectF r=new RectF(base);
        if(inGame){float item=easeOut((now-wheelOpenedAt-order*16)/200f);order++;
          float ix=r.width()*(1f-item)*0.14f,iy=r.height()*(1f-item)*0.26f;r.inset(ix,iy);
          r.offset(0,(1f-item)*U*2.2f);}
        buttons.add(new BtnPx(b.action,b.label,new RectF(r),w.color));
        panel(cv,r,idx==selIdx?0xE60E4D5C:0xD90A1E33,idx==selIdx?0xFFFFD740:w.color);
        if(sheet!=null){p.setFilterBitmap(true);p.setAlpha(235);
          float sw=r.width()*0.62f,sh=sw*0.50f;
          cv.drawBitmap(sheet,Art.weaponSrc(idx,sheet),
            new RectF(r.centerX()-sw/2,r.top+U*0.6f,r.centerX()+sw/2,r.top+U*0.6f+sh),p);p.setAlpha(255);}
        float textTop=r.top+r.height()*0.52f;
        float[] wst=UiLayout.stacked(r.height()*0.46f/U,2.85f,2.25f);
        String sub=inGame?(magAmmo[idx]+" / "+reserveAmmo[idx]+"  •  "+w.category)
          :(w.category+" • DMG "+Math.round(w.dmg*(w.pellets>1?w.pellets:1))+" • MAG "+(w.mag>900?"∞":w.mag)
            +(w.effect.equals("none")?"":" • "+w.effect.toUpperCase(Locale.US)));
        text(cv,w.name,r.centerX(),textTop+wst[0]*U,wst[2],0xFFFFFFFF,Paint.Align.CENTER,true);
        text(cv,sub,r.centerX(),textTop+wst[1]*U,wst[3],0xFFB0BEC5,Paint.Align.CENTER,false);}}
    void drawHelp(Canvas cv){
      text(cv,"HOW TO PLAY  ("+(helpPage+1)+"/2)",W/2,H*0.12f,5.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
      String[] page1={"• Drag on screen to aim. Gyro Aim OFF = crosshair never moves by itself.",
        "• Hold AIM to zoom, FIRE to shoot. Aim assist helps hits, never moves your aim.",
        "• Left joystick = dodge. Moving makes bots/opponent miss more.",
        "• SCAN FLOOR finds pickups. Tap the crate. Ammo is plentiful now.",
        "• Any kill refills BOTH players' ammo to full. Duel: both reset at once.",
        "• WEAPONS wheel = all "+Weapons.ALL.size()+" weapons. SWITCH swaps loadout. RELOAD reloads.",
        "• Missile: keep crosshair on target until LOCKED, then fire — it homes in.",
        "• Railgun: hold FIRE to charge, release. Knife only works up close.",
        "• Headshots do bonus damage. Armor absorbs 60% until it breaks.",
        "• SHIELD blocks FRONT fire only and has HP. You always shoot out freely.",
        "• COVER/CROUCH reduce damage, never block your shots. Flanking bypasses shield.",
        "• LOW LIFE: arrows show nearest cover + distance. Scan = medkit first."};
      String[] page2={"• PRACTICE = OFFLINE vs bots. SAME ROOM WiFi = OFFLINE LAN, no internet.",
        "• FRIEND ONLINE FAR + AUTO PUBLIC = ONLINE (internet needed).",
        "• Online: direct phone-to-phone first; if network blocks it, automatic",
        "  relay carries the game. No account, no database, nothing stored.",
        "• Deathmatch time: 5 / 10 / 15 min / Unlimited (default 10).",
        "• LIVE ROOM walk-around: turn + walk HERE and your viewpoint moves",
        "  around his real room; he does the same around yours. RECENTRE in MORE.",
        "  His cameras are fixed: walking cannot see behind furniture/walls.",
        "  Watch your REAL surroundings while walking!",
        "• Killstreaks: 3 tags UAV, 5 extra shield, 7 missile rain. DECOY draws fire.",
        "• Grenades: frag / smoke / flash. PING marks a spot. Quick-chat in CHAT.",
        "• NIGHT: night vision for dark rooms (AUTO detects darkness, torch lights room).",
        "• HUD EDITOR (Settings/Pause): drag every button anywhere, size/opacity,",
        "  left-handed preset, reset. Saved on your phone.",
        "• PROFILE: your name/avatar/level/stats. Share your profile code;",
        "  FRIENDS: add by code, INVITE sends a match room code.",
        "• UPDATE (menu/Settings): checks GitHub, downloads + installs the",
        "  new version in-game. Profile/friends/settings are preserved.","SAFETY: Clear furniture/trip hazards. Never run while looking at the phone.",
        "Do not play in public places where people may misunderstand. Play safe!"};
      String[] lines=helpPage==0?page1:page2;
      float y=H*0.20f;for(String l:lines){if(l.length()>0)
        text(cv,l,W*0.07f,y,2.85f,l.startsWith("SAFETY")?0xFFFFCC80:0xFFECEFF1,Paint.Align.LEFT,false);y+=U*5.4f;}
      btns(cv,UiLayout.help(),null);}
    void drawFallbackRoom(Canvas cv){ // bundled arena art when camera off/denied
      drawArtCover(cv,nightEffective?"arena_night":"arena_day",30);
      LinearGradient g=new LinearGradient(0,0,0,H,0x66263238,0x66102027,Shader.TileMode.CLAMP);
      p.setShader(g);cv.drawRect(0,0,W,H,p);p.setShader(null);
      p.setColor(0xFF37474F);cv.drawRect(W*0.08f,H*0.08f,W*0.92f,H*0.62f,p); // back wall
      p.setColor(0xFF546E7A);cv.drawRect(W*0.62f,H*0.16f,W*0.86f,H*0.44f,p); // window
      p.setColor(0xFF78909C);for(int i=1;i<3;i++)cv.drawRect(W*0.62f+i*W*0.08f,H*0.16f,W*0.625f+i*W*0.08f,H*0.44f,p);
      p.setColor(0xFF1B2A32);Path floor=new Path();floor.moveTo(0,H);floor.lineTo(W,H);floor.lineTo(W*0.92f,H*0.62f);floor.lineTo(W*0.08f,H*0.62f);floor.close();cv.drawPath(floor,p);
      p.setStyle(Paint.Style.STROKE);p.setColor(0x4400E5FF);p.setStrokeWidth(U*0.25f);
      for(int i=0;i<=8;i++){float x=W*i/8f;cv.drawLine(W*0.5f+(x-W*0.5f)*0.18f,H*0.62f,x,H,p);}
      for(int i=1;i<5;i++){float y=H*0.62f+H*0.38f*i*i/16f;cv.drawLine(0,y,W,y,p);}
      p.setStyle(Paint.Style.FILL);
      if(!cameraActive&&!liveRoom.isLive()&&liveRoom.state!=LiveRoomLogic.State.CONNECTING){
        CameraLogic.State cs=CameraLogic.state(
          checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED,
          false,hasCamera,cameraError);
        panel(cv,new RectF(W*0.24f,H*0.115f,W*0.76f,H*0.185f),0xCC201408,0xFFFFD740);
        text(cv,"CAMERA OFF — fallback room (not your real room)",W/2,H*0.148f,3f,0xFFFFD740,Paint.Align.CENTER,true);
        text(cv,CameraLogic.fallbackReason(cs,cameraError),W/2,H*0.178f,2.4f,0xFFFFFFFF,Paint.Align.CENTER,false);}}
    /** Realistic shaded cover objects (no wireframe labelled boxes). */
    void drawCoverObject(Canvas cv,Cover c,float cx,float cy,float cw,float ch,boolean glow){
      float l=cx-cw/2,t=cy-ch/2,r=cx+cw/2,b=cy+ch/2;
      p.setColor(0x55000000);cv.drawOval(new RectF(l-cw*0.08f,b-U*1.6f,r+cw*0.08f,b+U*1.8f),p); // ground shadow
      if(c.name.equals("Barrel")){
        LinearGradient g=new LinearGradient(l,0,r,0,new int[]{0xFF37474F,0xFF78909C,0xFF263238},null,Shader.TileMode.CLAMP);
        p.setShader(g);cv.drawRoundRect(new RectF(l,t+ch*0.08f,r,b),cw*0.18f,cw*0.18f,p);p.setShader(null);
        p.setColor(0xFF90A4AE);cv.drawOval(new RectF(l,t,r,t+ch*0.16f),p);
        p.setColor(0xFF546E7A);cv.drawOval(new RectF(l+cw*0.08f,t+ch*0.02f,r-cw*0.08f,t+ch*0.14f),p);
        p.setColor(0xFFFFD740);cv.drawRect(l,t+ch*0.34f,r,t+ch*0.42f,p);cv.drawRect(l,t+ch*0.72f,r,t+ch*0.80f,p);
      }else if(c.name.equals("Pillar")){
        LinearGradient g=new LinearGradient(l,0,r,0,new int[]{0xFF4E342E,0xFF8D6E63,0xFF3E2723},null,Shader.TileMode.CLAMP);
        p.setShader(g);cv.drawRect(l+cw*0.18f,t+ch*0.10f,r-cw*0.18f,b-ch*0.08f,p);p.setShader(null);
        p.setColor(0xFF6D4C41);cv.drawRect(l,t,r,t+ch*0.12f,p);cv.drawRect(l,b-ch*0.10f,r,b,p);
        p.setColor(0x33000000);
        for(int i=1;i<4;i++)cv.drawRect(l+cw*0.18f+i*cw*0.16f,t+ch*0.12f,l+cw*0.20f+i*cw*0.16f,b-ch*0.10f,p);
      }else if(c.name.equals("Barrier")){
        LinearGradient g=new LinearGradient(0,t,0,b,new int[]{0xFF90A4AE,0xFF546E7A},null,Shader.TileMode.CLAMP);
        p.setShader(g);Path bp=new Path();bp.moveTo(l,b);bp.lineTo(l+cw*0.10f,t+ch*0.18f);
        bp.lineTo(r-cw*0.10f,t+ch*0.18f);bp.lineTo(r,b);bp.close();cv.drawPath(bp,p);p.setShader(null);
        p.setColor(0xFFFFD740);
        for(int i=0;i<4;i++){float x=l+cw*(0.10f+i*0.22f);
          Path hz=new Path();hz.moveTo(x,b);hz.lineTo(x+cw*0.10f,b);hz.lineTo(x+cw*0.16f,t+ch*0.55f);
          hz.lineTo(x+cw*0.06f,t+ch*0.55f);hz.close();cv.drawPath(hz,p);}
        p.setColor(0xFF37474F);cv.drawRect(l+cw*0.08f,t+ch*0.14f,r-cw*0.08f,t+ch*0.22f,p);
      }else{ // Crate: wooden planks + frame + top face
        p.setColor(0xFF8D6E63);Path top=new Path();top.moveTo(l,t+ch*0.12f);top.lineTo(l+cw*0.14f,t);
        top.lineTo(r,t);top.lineTo(r-cw*0.14f,t+ch*0.12f);top.close();cv.drawPath(top,p);
        LinearGradient g=new LinearGradient(0,t,0,b,new int[]{0xFFA1887F,0xFF6D4C41},null,Shader.TileMode.CLAMP);
        p.setShader(g);cv.drawRect(l,t+ch*0.12f,r,b,p);p.setShader(null);
        p.setColor(0x55000000);
        for(int i=1;i<4;i++)cv.drawRect(l,t+ch*0.12f+i*ch*0.22f,r,t+ch*0.14f+i*ch*0.22f,p);
        // solid crate: shaded side face + frame battens (no wireframe cross)
        p.setColor(0xFF5D4037);Path side=new Path();side.moveTo(r,t+ch*0.12f);
        side.lineTo(r+cw*0.10f,t);side.lineTo(r+cw*0.10f,b-ch*0.06f);side.lineTo(r,b);
        side.close();cv.drawPath(side,p);
        p.setColor(0xFF4E342E);
        cv.drawRect(l,t+ch*0.12f,l+cw*0.09f,b,p);cv.drawRect(r-cw*0.09f,t+ch*0.12f,r,b,p);
        cv.drawRect(l,b-ch*0.10f,r,b,p);
        p.setColor(0x33FFFFFF);cv.drawRect(l+cw*0.09f,t+ch*0.14f,r-cw*0.09f,t+ch*0.20f,p);
      }
      if(glow){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.55f);p.setColor(0xFF69F0AE);
        cv.drawRoundRect(new RectF(l-U*0.8f,t-U*0.8f,r+U*0.8f,b+U*0.8f),U*1.6f,U*1.6f,p);p.setStyle(Paint.Style.FILL);}}
    void drawCovers(Canvas cv,long now,boolean personMode){
      boolean low=activeGameplay()&&playerHp>0&&playerHp<170;
      if(!personMode)for(int i=0;i<covers.size();i++){Cover c=covers.get(i);
        // v2.7 one ground plane: cover bottom sits on groundY(depth),
        // size from the same perspective scale as bots/rings. No floating.
        float cx=viewpoint.viewX(c.x,c.depth)*W;
        float groundBottom=viewpoint.viewY(SceneLogic.coverBottomY(c.depth),c.depth)*H;
        float sc=SceneLogic.groundScale(c.depth)*viewpoint.scale(c.depth);
        float cw=U*SceneLogic.coverWidthU(c.depth)*viewpoint.scale(c.depth),
          ch=U*SceneLogic.coverHeightU(c.depth)*viewpoint.scale(c.depth);
        float cy=groundBottom-ch/2;
        boolean glow=low||nightEffective||inCover==c;
        drawCoverObject(cv,c,cx,cy,cw,ch,glow);
        if(inCover==c)text(cv,"YOU ARE HERE",cx,cy-ch/2-U*2,2.6f,0xFF69F0AE,Paint.Align.CENTER,true);
        buttons.add(new BtnPx("cover_"+i,"",new RectF(cx-cw/2,cy-ch/2,cx+cw/2,cy+ch/2),0));}
      if(low){ // cover finder arrows + distance, red pulse (active gameplay only)
        float pulse=fx.lowHpPulse>0?fx.lowHpPulse:0.55f+0.45f*(float)Math.sin(now/160.0);
        RadialGradient rg=new RadialGradient(W/2,H/2,Math.max(W,H)*0.60f,0x00000000,
          ((int)(170*pulse)<<24)|0xFF0000,Shader.TileMode.CLAMP);
        p.setShader(rg);cv.drawRect(0,0,W,H,p);p.setShader(null);
        text(cv,bangla?"জীবন কম! আড়ালে যাও!":"LOW LIFE — GET TO COVER!",W/2,H*0.145f,4.2f,0xFFFF5252,Paint.Align.CENTER,true);
        if(personMode){
          text(cv,"Move to a wall / furniture side, or tap SHIELD!",W/2,H*0.185f,3.2f,0xFFFFCC80,Paint.Align.CENTER,true);
          drawArrow(cv,W*0.08f,H*0.5f,-1,0);drawArrow(cv,W*0.92f,H*0.5f,1,0);}
        else{List<Cover> sorted=new ArrayList<Cover>(covers);
          Collections.sort(sorted,new Comparator<Cover>(){public int compare(Cover a,Cover b){return Float.compare(a.depth,b.depth);}});
          for(int i=0;i<Math.min(2,sorted.size());i++){Cover c=sorted.get(i);
            float dx=viewpoint.viewX(c.x,c.depth)-0.5f,dy=viewpoint.viewY(c.y,c.depth)-0.55f;float len=(float)Math.max(0.001,Math.hypot(dx,dy));
            float ax=W/2+dx/len*U*26,ay=H*0.55f+dy/len*U*26;
            drawArrow(cv,ax,ay,dx/len,dy/len);
            text(cv,c.name+" "+Math.round(c.depth)+"m",ax,ay+U*7,3.2f,0xFF69F0AE,Paint.Align.CENTER,true);}}}}
    void drawArrow(Canvas cv,float x,float y,float dx,float dy){
      p.setColor(0xFF69F0AE);Path a=new Path();float sz=U*4.6f;
      float px=-dy,py=dx;
      a.moveTo(x+dx*sz,y+dy*sz);a.lineTo(x-dx*sz*0.6f+px*sz*0.7f,y-dy*sz*0.6f+py*sz*0.7f);
      a.lineTo(x-dx*sz*0.6f-px*sz*0.7f,y-dy*sz*0.6f-py*sz*0.7f);a.close();cv.drawPath(a,p);}
    /** v2.7 detailed solid hologram soldier: helmet+visor, armoured torso,
     *  arms bent to the weapon grip, legs with boots/knee pads. Proportions
     *  from bw/bh (same geometry as hitbox). Walk swing, shooting lean,
     *  hit flash and slowed states animated. Not a stick figure. */
    void drawSoldier(Canvas cv,Target t,float cx,float cy,float bw,float bh,
        float sc,int col,long now,boolean slowed){
      float walk=(float)Math.sin(now/150.0+t.phase*3)*(slowed?0.35f:1f);
      float lean=(t.telegraph>0||now-t.muzzleAt<160)?bw*0.10f:0f;
      float bob=Math.abs(walk)*bh*0.015f;
      float hipY=cy+bh*0.30f-bob,shY=cy-bh*0.34f-bob,headCy=cy-bh*0.62f-bob;
      int dark=(col&0x00FFFFFF)|0xB3000000,mid=(col&0x00FFFFFF)|0xE6000000;
      int light=0xE6FFFFFF;
      p.setStyle(Paint.Style.FILL);
      // legs: thigh + shin polygons with walk swing, boots on the ground
      for(int side=-1;side<=1;side+=2){
        float swing=walk*side*bw*0.42f;
        float hipX=cx+side*bw*0.34f,kneeX=cx+side*bw*0.40f+swing*0.55f;
        float footX=cx+side*bw*0.42f+swing,footY=cy+bh*0.98f;
        float kneeY=cy+bh*0.64f-bob*0.5f;
        limb(cv,hipX,hipY,kneeX,kneeY,bw*0.30f,dark);
        limb(cv,kneeX,kneeY,footX,footY-bh*0.05f,bw*0.24f,mid);
        p.setColor(dark); // boot
        cv.drawRoundRect(new RectF(footX-bw*0.20f,footY-bh*0.06f,
          footX+bw*0.34f,footY),U*0.7f,U*0.7f,p);
        p.setColor(light); // knee pad
        cv.drawCircle(kneeX,kneeY,bw*0.15f,p);
      }
      // torso: armoured vest with plates, belt, backpack hint
      p.setColor(dark);
      cv.drawRoundRect(new RectF(cx-bw*0.78f+lean,shY-bh*0.04f,
        cx-bw*0.55f+lean,hipY+bh*0.06f),U*1.2f,U*1.2f,p); // backpack edge
      Path torso=new Path();
      torso.moveTo(cx-bw*0.72f+lean,shY);torso.lineTo(cx+bw*0.72f+lean,shY);
      torso.lineTo(cx+bw*0.52f,hipY);torso.lineTo(cx-bw*0.52f,hipY);torso.close();
      LinearGradient tg=new LinearGradient(cx-bw,shY,cx+bw,hipY,
        mid,dark,Shader.TileMode.CLAMP);
      p.setShader(tg);cv.drawPath(torso,p);p.setShader(null);
      p.setColor(light); // chest plate + centre light
      cv.drawRoundRect(new RectF(cx-bw*0.46f+lean,shY+bh*0.07f,
        cx+bw*0.46f+lean,shY+bh*0.30f),U*1.4f,U*1.4f,p);
      p.setColor(0xFFFFD740);cv.drawCircle(cx+lean,shY+bh*0.185f,U*1.15f*sc,p);
      p.setColor(dark); // belt + pouches
      cv.drawRect(cx-bw*0.54f,hipY-bh*0.045f,cx+bw*0.54f,hipY+bh*0.045f,p);
      for(int i=-1;i<=1;i++)cv.drawRoundRect(new RectF(
        cx+i*bw*0.34f-bw*0.13f,hipY+bh*0.05f,cx+i*bw*0.34f+bw*0.13f,
        hipY+bh*0.16f),U*0.6f,U*0.6f,p);
      // shoulder pads
      p.setColor(mid);
      cv.drawCircle(cx-bw*0.74f+lean,shY+bh*0.03f,bw*0.30f,p);
      cv.drawCircle(cx+bw*0.74f+lean,shY+bh*0.03f,bw*0.30f,p);
      // arms bent forward to the weapon grip (grip anchor from SceneLogic)
      float[] grip=SceneLogic.gripOffsetU(bw/U,bh/U);
      float gx=cx+grip[0]*U,gy=cy+grip[1]*U-bob;
      limb(cv,cx-bw*0.74f+lean,shY+bh*0.05f,cx-bw*0.30f,cy-bh*0.02f-bob,bw*0.24f,mid);
      limb(cv,cx-bw*0.30f,cy-bh*0.02f-bob,gx,gy,bw*0.20f,dark);
      limb(cv,cx+bw*0.74f+lean,shY+bh*0.05f,cx+bw*0.85f,cy-bh*0.06f-bob,bw*0.24f,mid);
      limb(cv,cx+bw*0.85f,cy-bh*0.06f-bob,gx+bw*0.85f,gy-bh*0.02f,bw*0.20f,dark);
      // head: helmet dome + visor + chin guard (not a bare circle)
      p.setColor(mid);
      cv.drawCircle(cx+lean,headCy,U*4.3f*sc,p);
      Path helm=new Path();
      helm.addArc(new RectF(cx+lean-U*4.9f*sc,headCy-U*5.2f*sc,
        cx+lean+U*4.9f*sc,headCy+U*3.4f*sc),180,180);
      helm.lineTo(cx+lean+U*4.9f*sc,headCy+U*0.6f*sc);
      helm.lineTo(cx+lean-U*4.9f*sc,headCy+U*0.6f*sc);helm.close();
      p.setColor(dark);cv.drawPath(helm,p);
      p.setColor(0xE60B1C2A); // visor
      cv.drawRoundRect(new RectF(cx+lean-U*3.6f*sc,headCy-U*1.5f*sc,
        cx+lean+U*3.6f*sc,headCy+U*1.1f*sc),U*1.3f*sc,U*1.3f*sc,p);
      p.setColor(0xFF69F0AE); // visor glint
      cv.drawRect(cx+lean-U*3.2f*sc,headCy-U*1.1f*sc,
        cx+lean+U*0.6f*sc,headCy-U*0.45f*sc,p);
      p.setColor(dark); // chin guard + helmet stripe
      cv.drawRoundRect(new RectF(cx+lean-U*2.6f*sc,headCy+U*2.2f*sc,
        cx+lean+U*2.6f*sc,headCy+U*3.9f*sc),U*0.9f,U*0.9f,p);
      p.setColor(col);
      cv.drawRect(cx+lean-U*0.55f*sc,headCy-U*5.1f*sc,
        cx+lean+U*0.55f*sc,headCy-U*1.8f*sc,p);
      // hologram scanlines over the body (subtle, never wireframe)
      p.setColor(0x22FFFFFF);
      for(float yy=shY;yy<hipY;yy+=U*1.7f)
        cv.drawRect(cx-bw*0.66f,yy,cx+bw*0.66f,yy+U*0.35f,p);
      if(now-t.muzzleAt<110){p.setColor(0xFFFFF59D);
        cv.drawCircle(gx+bw*1.7f,gy-bh*0.04f,U*2.0f*sc,p);
        p.setColor(0x88FFCC80);cv.drawCircle(gx+bw*1.7f,gy-bh*0.04f,U*3.4f*sc,p);}
    }
    /** Thick limb segment (tapered quad) between two joints. */
    void limb(Canvas cv,float x1,float y1,float x2,float y2,float w,int color){
      float dx=x2-x1,dy=y2-y1,len=(float)Math.max(1f,Math.hypot(dx,dy));
      float px=-dy/len*w/2,py=dx/len*w/2;
      Path q=new Path();
      q.moveTo(x1+px,y1+py);q.lineTo(x1-px,y1-py);
      q.lineTo(x2-px*0.78f,y2-py*0.78f);q.lineTo(x2+px*0.78f,y2+py*0.78f);
      q.close();p.setColor(color);p.setStyle(Paint.Style.FILL);cv.drawPath(q,p);
      p.setColor(color);cv.drawCircle(x1,y1,w*0.42f,p);cv.drawCircle(x2,y2,w*0.36f,p);
    }
    void drawTarget(Canvas cv,Target t){
      float sc=targetScale(t);float cx=viewpoint.viewX(t.x,t.depth)*W,cy=viewpoint.viewY(t.y,t.depth)*H;
      if(!t.alive){ // death fall animation, then gone
        float df=AnimLogic.deathFall(System.currentTimeMillis()-t.diedAt);
        if(df>=1f||t.diedAt==0)return;
        cv.save();cv.translate(cx,cy);cv.rotate(df*72f);cv.translate(-cx,-cy);
        p.setAlpha((int)(255*(1f-df)));}
      float bw=U*8.5f*sc,bh=U*21f*sc;long now=System.currentTimeMillis();boolean slowed=now<t.slowUntil;
      int col=t.flash>0.3f?0xFFFFFFFF:slowed?0xFF81D4FA:colorblind?0xFFFF9800:t.bot?0xFF00E5FF:0xFFFF5252;
      if(nightEffective){
        p.setColor(0x3369F0AE);cv.drawCircle(cx,cy,bh*0.95f,p);
        p.setColor(0x2269F0AE);cv.drawCircle(cx,cy,bh*1.25f,p);}
      // v2.7 DETAILED solid hologram soldier (armour, helmet, limbs with
      // real proportions) — the old enemy sprite sheet was a blue stick
      // figure in Shahriar's screenshot. Drawn vector, animated walk/shoot/
      // hit/slowed, feet on the shared ground plane.
      float feetY=cy+bh*0.98f;
      p.setColor(0x55000000);
      cv.drawOval(new RectF(cx-bw*0.95f,feetY-U*0.7f*sc,cx+bw*0.95f,feetY+U*0.9f*sc),p);
      drawSoldier(cv,t,cx,cy,bw,bh,sc,col,now,slowed);
      // hologram ground ring so the soldier stands IN the real room
      float[] ring=SceneLogic.ringRadii(bw/U,sc);
      p.setStyle(Paint.Style.STROKE);p.setColor((col&0x00FFFFFF)|0x99000000);p.setStrokeWidth(U*0.4f);
      cv.drawOval(new RectF(cx-ring[0]*U,feetY-ring[1]*U,cx+ring[0]*U,feetY+ring[1]*U),p);
      p.setStyle(Paint.Style.FILL);
      if(t.telegraph>0){p.setColor(0xFFFF1744);cv.drawCircle(cx+bw*0.9f,cy-bh*0.2f,U*1.1f,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0x88FF1744);cv.drawLine(cx+bw*0.9f,cy-bh*0.2f,W/2,H*0.55f,p);p.setStyle(Paint.Style.FILL);}
      if(locked==t){p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFF1744);p.setStrokeWidth(U*0.5f);
        cv.drawCircle(cx,cy,bh*0.85f,p);p.setStyle(Paint.Style.FILL);
        text(cv,"LOCKED",cx,cy-bh*1.02f,3.2f,0xFFFF1744,Paint.Align.CENTER,true);}
      else if(weapon().kind==Weapons.Kind.HOMING&&lockTime>0.05f){
        p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFCC80);p.setStrokeWidth(U*0.5f);
        cv.drawArc(new RectF(cx-bh*0.85f,cy-bh*0.85f,cx+bh*0.85f,cy+bh*0.85f),-90,360*Math.min(1f,lockTime/0.8f),false,p);p.setStyle(Paint.Style.FILL);}
      // v2.5 opponent-visible: held weapon sprite in hands + muzzle flash
      Weapons.W tw=Weapons.ALL.get(Math.max(0,Math.min(Weapons.ALL.size()-1,
        t.bot?t.weaponIdx:remoteWeaponIdx)));
      Bitmap twSheet=Art.bmp(MainActivity.this,"weapons_sheet");
      if(twSheet!=null){ // v2.7 weapon gripped in the hands: grip anchor at
        // chest, length by category, never floating detached beside him.
        float[] grip=SceneLogic.gripOffsetU(bw/U,bh/U);
        float gx=cx+grip[0]*U,gy=cy+grip[1]*U;
        float ww=SceneLogic.weaponLengthU(tw.category,bw/U)*U,wh=ww*0.42f;
        boolean reloadingPose=!t.bot&&remoteReloading;
        cv.save();cv.rotate(reloadingPose?24f:6f,gx,gy);
        p.setFilterBitmap(true);
        cv.drawBitmap(twSheet,Art.weaponSrc(t.bot?t.weaponIdx:remoteWeaponIdx,twSheet),
          new RectF(gx,gy-wh*0.55f,gx+ww,gy+wh*0.45f),p);
        cv.restore();
        // hands over the grip so it reads as held
        p.setColor(col);cv.drawCircle(gx+ww*0.16f,gy+wh*0.18f,U*1.15f*sc,p);
        cv.drawCircle(gx+ww*0.52f,gy+wh*0.05f,U*1.05f*sc,p);}
      if(!t.bot&&now-remoteMuzzleAt<90){p.setColor(0xFFFFF59D);
        cv.drawCircle(cx+bw*1.85f,cy-bh*0.10f,U*2.6f*sc,p);
        p.setColor(0x88FFCC80);cv.drawCircle(cx+bw*1.85f,cy-bh*0.10f,U*4.4f*sc,p);}
      if(!t.bot&&remoteReloading)text(cv,"RELOADING",cx,cy-bh*0.98f,2.7f,0xFFFFCC80,Paint.Align.CENTER,true);
      if(!t.bot&&remoteCrouch)text(cv,"CROUCHED",cx,cy+bh*1.24f,2.5f,0xFFB0BEC5,Paint.Align.CENTER,true);
      if(!t.bot&&remotePeek)text(cv,"PEEKING",cx+bw*1.7f,cy-bh*0.55f,2.5f,0xFFFFCC80,Paint.Align.LEFT,true);
      if(!t.bot&&remoteCover)text(cv,"IN COVER",cx,cy+bh*1.40f,2.5f,0xFF69F0AE,Paint.Align.CENTER,true);
      if(!t.bot&&remoteDecoy){p.setStyle(Paint.Style.STROKE);p.setColor(0xAAFFD740);
        p.setStrokeWidth(U*0.45f);float ddx=cx-bw*2.6f;
        cv.drawCircle(ddx,cy-bh*0.62f,U*3.6f*sc,p);
        cv.drawRect(ddx-bw*0.7f,cy-bh*0.38f,ddx+bw*0.7f,cy+bh*0.9f,p);
        p.setStyle(Paint.Style.FILL);
        text(cv,"DECOY",ddx,cy-bh*0.95f,2.5f,0xFFFFD740,Paint.Align.CENTER,true);}
      if(!t.bot&&remoteShieldHp>0){ // shield bubble around opponent, HP visible
        int sa=VisibleLogic.shieldAlpha(remoteShieldHp,GameLogic.ShieldState.MAX_HP,now);
        p.setColor((sa<<24)|0x00E5FF);
        cv.drawOval(new RectF(cx-bw*1.9f,cy-bh*1.05f,cx+bw*1.9f,cy+bh*1.15f),p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.55f);
        p.setColor(0xCC00E5FF);
        cv.drawOval(new RectF(cx-bw*1.9f,cy-bh*1.05f,cx+bw*1.9f,cy+bh*1.15f),p);
        p.setStyle(Paint.Style.FILL);
        text(cv,"SHIELD "+Math.round(remoteShieldHp),cx,cy-bh*1.14f,2.6f,0xFF00E5FF,Paint.Align.CENTER,true);}
      if(!t.bot&&remoteEmote>=0&&now-remoteEmoteAt<2600){
        panel(cv,new RectF(cx-U*11,cy-bh*1.42f,cx+U*11,cy-bh*1.42f+U*7f),0xDD0B1C2A,0xFFFFD740);
        text(cv,VisibleLogic.emoteText(remoteEmote),cx,cy-bh*1.42f+U*5f,3.4f,0xFFFFFFFF,Paint.Align.CENTER,true);}
      // v2.6 ONE clean label plate above the head: name, HP bar, weapon —
      // stacked rows inside one panel, never overlapping each other.
      if(t.alive){
        float plateW=Math.max(bw*2.3f,U*17f),plateH=U*10.5f;
        float[] lr=labelRects.get(t);
        float plateTop=lr!=null?lr[1]:Math.max(H*0.19f,cy-bh*0.98f-plateH);
        float plateLeft=lr!=null?lr[0]:cx-plateW/2;
        if(lr!=null){plateW=lr[2];plateH=lr[3];}
        RectF plate=new RectF(plateLeft,plateTop,plateLeft+plateW,plateTop+plateH);
        float plateCx=plate.centerX();
        panel(cv,plate,0xCC0B1C2A,col);
        text(cv,t.name+(slowed?" ❄":"")+"  •  "+Math.round(Math.max(0,t.hp))+" HP",
          plateCx,plateTop+U*3.6f,2.9f,0xFFFFFFFF,Paint.Align.CENTER,true);
        RectF bar=new RectF(plate.left+U*1.6f,plateTop+U*4.6f,plate.right-U*1.6f,plateTop+U*6.1f);
        p.setColor(0xAA000000);cv.drawRect(bar,p);
        p.setColor(t.hp/t.maxHp>0.35f?0xFF69F0AE:0xFFFF5252);
        cv.drawRect(bar.left,bar.top,bar.left+bar.width()*Math.max(0,t.hp/t.maxHp),bar.bottom,p);
        text(cv,"▸ "+tw.name,plateCx,plateTop+U*9.6f,2.6f,tw.color,Paint.Align.CENTER,true);
        if(spectating&&targets.indexOf(t)==spectateIdx){
          p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFD740);p.setStrokeWidth(U*0.5f);
          float[] sring=SceneLogic.ringRadii(bw/U,sc);
          cv.drawOval(new RectF(cx-sring[0]*U*1.12f,feetY-sring[1]*U*1.3f,cx+sring[0]*U*1.12f,feetY+sring[1]*U*1.3f),p);
          p.setStyle(Paint.Style.FILL);}}
      if(!t.alive){p.setAlpha(255);cv.restore();}}
    void drawGun(Canvas cv){
      Weapons.W w=weapon();long now=System.currentTimeMillis();
      // v2.5 realistic animation: reload pose timed to real reload, switch
      // holster/draw, ADS moves gun to centre, throw swing, recoil kick.
      float[] pose=reloading?AnimLogic.reloadPose(
        AnimLogic.family(w.id,w.category,w.kind.name()),reloadProgress(now))
        :new float[]{0,0,0,0};
      float switchDrop=AnimLogic.switchDrop((now-switchAt)/(float)AnimLogic.SWITCH_MS);
      float throwSwing=now-throwAt<AnimLogic.THROW_MS
        ?AnimLogic.throwSwing((now-throwAt)/(float)AnimLogic.THROW_MS):0;
      float hipX=fireRight?0.735f:0.265f;
      float gx=W*(hipX+(0.5f-hipX)*adsBlend*0.75f);
      float gy=H*0.99f+fx.recoil*U*3f+pose[0]*U*7f+switchDrop*U*16f
        -Math.abs(throwSwing)*U*4f-adsBlend*U*3f;
      float dir=fireRight?1:-1;
      cv.save();cv.translate(gx,gy);cv.scale(dir,1);
      cv.rotate(fx.recoil*-4f+pose[1]+throwSwing*28f);
      p.setColor(0xFF212B33);p.setStyle(Paint.Style.FILL);
      Path g=new Path();
      if(w.id.equals("knife")){g.moveTo(0,0);g.lineTo(U*4,-U*16);g.lineTo(U*7,-U*15);g.lineTo(U*5,0);g.close();}
      else if(w.id.equals("bow")||w.id.equals("crossbow")){g.moveTo(-U*6,0);g.lineTo(U*2,-U*20);g.lineTo(U*5,-U*19);g.lineTo(U*3,0);g.close();}
      else if(w.id.equals("missile")||w.id.equals("grenade")){g.moveTo(-U*7,0);g.lineTo(-U*6,-U*24);g.lineTo(U*3,-U*26);g.lineTo(U*6,0);g.close();}
      else if(w.id.equals("minigun")||w.id.equals("lmg")){g.moveTo(-U*8,0);g.lineTo(-U*5,-U*20);g.lineTo(U*6,-U*20);g.lineTo(U*8,0);g.close();}
      else if(w.id.equals("sniper")||w.id.equals("dmr")||w.id.equals("railgun")){g.moveTo(-U*3,0);g.lineTo(U*1,-U*30);g.lineTo(U*4,-U*30);g.lineTo(U*6,0);g.close();}
      else if(w.id.equals("shotgun")||w.id.equals("flame")||w.id.equals("freeze")){g.moveTo(-U*5,0);g.lineTo(-U*2,-U*22);g.lineTo(U*4,-U*22);g.lineTo(U*7,0);g.close();}
      else{g.moveTo(-U*4,0);g.lineTo(-U*1,-U*19);g.lineTo(U*4,-U*19);g.lineTo(U*7,0);g.close();}
      cv.drawPath(g,p);
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.4f);p.setColor(w.color);cv.drawPath(g,p);p.setStyle(Paint.Style.FILL);
      p.setColor(ACCENTS[accentIdx]);cv.drawRect(-U*1,-U*15,U*4,-U*13.6f,p); // accent stripe
      if(w.kind!=Weapons.Kind.MELEE){
        p.setColor(0xFF141E26);cv.drawRect(U*0.6f,-U*21.5f,U*2.6f,-U*18.6f,p); // barrel
        float magDrop=pose[2]*U*9f; // magazine/cylinder/cell visibly out, then back in
        p.setColor(0xFF2E3D49);Path mag=new Path();mag.moveTo(U*0.2f,-U*8+magDrop);mag.lineTo(U*3.4f,-U*8+magDrop);
        mag.lineTo(U*4.4f,-U*1.5f+magDrop);mag.lineTo(U*1.4f,-U*1.5f+magDrop);mag.close();
        p.setAlpha((int)(255*(1f-pose[2]*0.55f)));cv.drawPath(mag,p);p.setAlpha(255); // magazine
        if(pose[3]>0.05f){p.setColor(0xFF90A4AE); // bolt/lever/pump/draw visibly cycled
          cv.drawRect(U*0.4f,-U*13f+pose[3]*U*3.2f,U*3.6f,-U*11.4f+pose[3]*U*3.2f,p);}
        p.setColor(0xFF1B2833);Path grip=new Path();grip.moveTo(-U*2.6f,-U*7);grip.lineTo(U*0.4f,-U*7);
        grip.lineTo(-U*0.8f,0);grip.lineTo(-U*3.6f,0);grip.close();cv.drawPath(grip,p); // grip
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.32f);p.setColor(0xFF546E7A);
        for(int i=0;i<3;i++)cv.drawLine(-U*0.5f,-U*(11+i*2.2f),U*3.8f,-U*(11+i*2.2f),p); // handguard vents
        p.setStyle(Paint.Style.FILL);p.setColor(w.color);cv.drawCircle(U*1.6f,-U*17.2f,U*0.65f,p); // charge light
      }
      if(w.id.equals("sniper")||w.id.equals("dmr")){p.setColor(0xFF10181F);cv.drawCircle(U*1.5f,-U*21,U*2.4f,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xFF90CAF9);cv.drawCircle(U*1.5f,-U*21,U*2.4f,p);p.setStyle(Paint.Style.FILL);}
      if(now-slashAt<220&&w.id.equals("knife")){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*1.2f);p.setColor(0xCCFFFFFF);
        cv.drawArc(new RectF(-U*16,-U*30,U*16,U*2),200,110,false,p);p.setStyle(Paint.Style.FILL);}
      if(now-muzzleAt<70&&w.kind!=Weapons.Kind.MELEE){ // muzzle flash
        float mx=U*1.5f,my=-U*(w.id.equals("sniper")?30:20);
        p.setColor(0xFFFFF59D);Path f=new Path();
        for(int i=0;i<8;i++){double a=i*Math.PI/4;float r=(i%2==0?U*6:U*2.4f);
          float px=mx+(float)Math.cos(a)*r,py=my+(float)Math.sin(a)*r;
          if(i==0)f.moveTo(px,py);else f.lineTo(px,py);}f.close();cv.drawPath(f,p);}
      cv.restore();
      if(reloading)text(cv,AnimLogic.reloadStageName(
          AnimLogic.family(w.id,w.category,w.kind.name()),
          AnimLogic.reloadStage(reloadProgress(now)))+"…",
        gx,gy-U*34f,2.8f,0xFFFFCC80,Paint.Align.CENTER,true);
      Bitmap wsheet=Art.bmp(MainActivity.this,"weapons_sheet");
      if(wsheet!=null){float gw=U*26f,gh=gw*0.55f;float gx0=fireRight?W-gw-U*2:U*2;
        p.setFilterBitmap(true);p.setAlpha(225);
        cv.drawBitmap(wsheet,Art.weaponSrc(curWeapon,wsheet),
          new RectF(gx0,H-gh-U*1.5f+fx.recoil*U*2+switchDrop*U*14f+pose[0]*U*5f,gx0+gw,H-U*1.5f+fx.recoil*U*2+switchDrop*U*14f+pose[0]*U*5f),p);p.setAlpha(255);}
      // beam / flame visuals to crosshair
      if(fireHeld&&(w.kind==Weapons.Kind.BEAM||w.kind==Weapons.Kind.CONE)&&magAmmo[curWeapon]>0){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w.kind==Weapons.Kind.CONE?U*7f:U*1.1f);
        p.setColor((w.color&0x00FFFFFF)|(w.kind==Weapons.Kind.CONE?0x66000000:0xCC000000));
        cv.drawLine(gx,H*0.80f,aimX()*W,aimY()*H,p);p.setStyle(Paint.Style.FILL);}}
    void drawGame(Canvas cv){
      long now=System.currentTimeMillis();
      if(nightEffective){
        // v2.4 ROOT-CAUSE FIX: v2.3 painted OPAQUE green with SCREEN blend over the
        // GameView canvas, covering the camera TextureView behind it = flat green room.
        // Night vision now only tints: RenderEffect matrix on the preview itself plus
        // this alpha-capped translucent overlay. The real room always shows through.
        p.setColor((CameraLogic.nightOverlayAlpha(true)<<24)|0x1C5A2E);
        cv.drawRect(0,0,W,H,p);
        p.setColor((CameraLogic.nightScanlineAlpha(true)<<24)|0x000000);
        for(float y=0;y<H;y+=U*1.6f)cv.drawRect(0,y,W,y+U*0.45f,p);
        RadialGradient nvg=new RadialGradient(W/2,H/2,Math.max(W,H)*0.62f,0x00000000,0x66031A08,Shader.TileMode.CLAMP);
        p.setShader(nvg);cv.drawRect(0,0,W,H,p);p.setShader(null);
        text(cv,"NIGHT VISION"+(previewLuma>=0?" • light "+Math.round(previewLuma):""),
          mapX(0.025f),mapY(0.315f),2.5f,0xFF69F0AE,Paint.Align.LEFT,true);
      }
      boolean lanPerson=multi&&personDetect&&connectKind.equals("lan")&&cameraActive;
      boolean feedPerson=multi&&liveRoom.isLive();
      boolean personMode=lanPerson||feedPerson;
      drawCovers(cv,now,lanPerson);
      // v2.7 label plates resolved together: below the top banner/score and
      // never overlapping each other (Viper/Ghost overlapped the banner).
      labelRects.clear();
      {java.util.List<Target> labelled=new ArrayList<Target>();
       java.util.List<float[]> rects=new ArrayList<float[]>();
       for(Target t:targets)if(t.alive&&(!personMode||t.bot)){
         float sc2=targetScale(t);
         float cx2=viewpoint.viewX(t.x,t.depth)*W,cy2=viewpoint.viewY(t.y,t.depth)*H;
         float bw2=U*8.5f*sc2,bh2=U*21f*sc2;
         float pw=Math.max(bw2*2.3f,U*17f),ph=U*10.5f;
         labelled.add(t);rects.add(new float[]{cx2-pw/2,cy2-bh2*0.98f-ph,pw,ph});}
       float bannerBottom=spectating?H*0.185f:H*0.108f;
       float[][] placed=SceneLogic.placeLabels(
         rects.toArray(new float[rects.size()][]),bannerBottom,W,H*0.76f);
       for(int i=0;i<labelled.size();i++)labelRects.put(labelled.get(i),placed[i]);}
      for(Target t:targets)if(!personMode||t.bot)drawTarget(cv,t);
      if(now<decoyUntil){ // decoy hologram of you
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.5f);p.setColor(ACCENTS[accentIdx]);
        float dx=W*0.38f,dy=H*0.52f;cv.drawCircle(dx,dy-U*9,U*3.6f,p);
        cv.drawRect(dx-U*5,dy-U*5,dx+U*5,dy+U*11,p);p.setStyle(Paint.Style.FILL);
        text(cv,"DECOY",dx,dy-U*14,2.8f,ACCENTS[accentIdx],Paint.Align.CENTER,true);}
      if(now<smokeUntil){p.setColor(0x55B0BEC5);for(int i=0;i<7;i++)
        cv.drawCircle(W*(0.3f+i*0.07f),H*(0.45f+(i%3)*0.05f),U*9,p);}
      if(pingX>=0&&now-pingMarkAt<6000){float px=pingX*W,py=pingY*H;
        p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFD740);p.setStrokeWidth(U*0.6f);
        cv.drawCircle(px,py,U*3.4f,p);cv.drawLine(px,py-U*6,px,py-U*3.4f,p);p.setStyle(Paint.Style.FILL);
        text(cv,"PING",px,py-U*7,2.8f,0xFFFFD740,Paint.Align.CENTER,true);}
      if(shield.up(now)){ // shield bubble around YOU, HP/decay visible
        float dep=AnimLogic.shieldDeployScale((now-shieldDeployAt)/(float)AnimLogic.SHIELD_DEPLOY_MS);
        int sa=VisibleLogic.shieldAlpha(shield.hp,GameLogic.ShieldState.MAX_HP,now);
        p.setColor((sa/2<<24)|0x00E5FF);
        cv.drawOval(new RectF(W*(0.5f-0.46f*dep),H*(0.55f-0.52f*dep),
          W*(0.5f+0.46f*dep),H*(0.55f+0.52f*dep)),p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xAA00E5FF);p.setStrokeWidth(U*1.6f);
        cv.drawArc(new RectF(W*0.30f,H*0.22f,W*0.70f,H*0.90f),205,130,false,p);p.setStyle(Paint.Style.FILL);
        float sf=Math.max(0,shield.hp/GameLogic.ShieldState.MAX_HP);
        RectF sb=new RectF(W*0.42f,H*0.205f,W*0.58f,H*0.228f);
        panel(cv,sb,0xAA000000,0xFF00E5FF);p.setColor(0xFF00E5FF);
        cv.drawRect(sb.left,sb.top,sb.left+sb.width()*sf,sb.bottom,p);
        text(cv,"SHIELD "+Math.round(shield.hp)+" HP • "+Math.ceil((shield.untilMs-now)/1000.0)+"s",
          W/2,H*0.20f,2.9f,0xFF00E5FF,Paint.Align.CENTER,true);}
      if(torchOn&&(!cameraActive||!flashAvailable)){p.setColor(0x33FFF9C4);cv.drawRect(0,0,W,H,p);}
      if(now<flashScreenUntil){p.setColor(0xE6FFFFFF);cv.drawRect(0,0,W,H,p);
        text(cv,"FLASHED!",W/2,H*0.5f,7,0xFF37474F,Paint.Align.CENTER,true);}
      if(personMode){ // detection indicator instead of avatar (real opponent)
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.5f);
        float detRatio=feedPerson?feedSkin:personRatio;
        p.setColor(detRatio>0.18f?0xFF69F0AE:0x88FFFFFF);
        cv.drawRect(W*(aimX()-.12f),H*(aimY()-.16f),W*(aimX()+.12f),H*(aimY()+.16f),p);p.setStyle(Paint.Style.FILL);
        text(cv,detRatio>0.18f?"PERSON DETECTED — FIRE!":"Aim at opponent's body",W/2,H*0.195f,3.1f,detRatio>0.18f?0xFF69F0AE:0xFFFFFFFF,Paint.Align.CENTER,true);
        if(!targets.isEmpty()){Target pt=targets.get(0);
          text(cv,pt.name,W*(aimX()),H*(aimY()-.20f),3.2f,0xFFFFFFFF,Paint.Align.CENTER,true);
          RectF pb=new RectF(W*(aimX()-.10f),H*(aimY()-.185f),W*(aimX()+.10f),H*(aimY()-.185f)+U*1.6f);
          panel(cv,pb,0xAA000000,0xFFFFFFFF);p.setColor(pt.hp>170?0xFF69F0AE:0xFFFF5252);
          cv.drawRect(pb.left,pb.top,pb.left+pb.width()*Math.max(0,pt.hp/500f),pb.bottom,p);}}
      // projectiles
      for(Proj pr:projs){p.setColor(pr.w.color);float sz=U*(pr.w.kind==Weapons.Kind.HOMING?2.6f:1.7f);
        float arcK=Math.min(1f,pr.t/Math.max(0.01f,pr.dur));
        float arcH=(pr.w.kind==Weapons.Kind.SPLASH_ARC||pr.w.category.equals("THROWABLES"))
          ?VisibleLogic.grenadeArc(arcK)*U*13f:0;
        if(arcH>0){p.setColor(0x55000000); // ground shadow under the arc
          cv.drawOval(new RectF(pr.x*W-U*2.4f,pr.y*H-U*0.8f,pr.x*W+U*2.4f,pr.y*H+U*0.8f),p);
          p.setColor(pr.w.color);}
        cv.drawCircle(pr.x*W,pr.y*H-arcH,sz,p);
        if(arcH>0)text(cv,pr.w.name,pr.x*W,pr.y*H-arcH-U*3.4f,2.4f,0xFFFFFFFF,Paint.Align.CENTER,true);
        if(pr.w.kind==Weapons.Kind.HOMING){p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFF8A65);cv.drawCircle(pr.x*W,pr.y*H,sz*1.9f,p);p.setStyle(Paint.Style.FILL);}}
      for(Particle pt:parts){p.setColor((pt.color&0x00FFFFFF)|((int)(200*Math.max(0,pt.life/pt.maxLife))<<24));
        cv.drawCircle(pt.x*W,pt.y*H,pt.size*U*0.35f,p);}
      for(Tracer tr:tracers){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.55f);
        p.setColor((tr.color&0x00FFFFFF)|((int)(220*Math.max(0,Math.min(1,tr.life/0.14f)))<<24));
        cv.drawLine(tr.x1*W,tr.y1*H,tr.x2*W,tr.y2*H,p);p.setStyle(Paint.Style.FILL);}
      if(!spectating)drawGun(cv);
      // sniper scope
      if(aimHeld&&weapon().zoom>=2.5f){p.setColor(0xE6000000);Path mask=new Path();mask.setFillType(Path.FillType.EVEN_ODD);
        mask.addRect(0,0,W,H,Path.Direction.CW);mask.addCircle(aimX()*W,aimY()*H,U*34,Path.Direction.CCW);cv.drawPath(mask,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xFF90CAF9);p.setStrokeWidth(U*0.4f);
        cv.drawCircle(aimX()*W,aimY()*H,U*34,p);
        cv.drawLine(aimX()*W-U*34,aimY()*H,aimX()*W+U*34,aimY()*H,p);
        cv.drawLine(aimX()*W,aimY()*H-U*34,aimX()*W,aimY()*H+U*34,p);p.setStyle(Paint.Style.FILL);}
      if(multi&&liveRoomAllowed()){
        if(liveRoom.isLive()){
          panel(cv,new RectF(mapX(0.025f),mapY(0.012f),mapX(0.295f),mapY(0.062f)),0xCC200505,0xFFFF5252);
          text(cv,"● YOUR CAMERA IS LIVE → "+peerDisplay()
            +(micLive?("  •  ● MIC LIVE"+(VoiceLogic.speaking(micLevel)?" (speaking)":"")):"")
            +(VoiceLogic.speaking(peerLevel)?"  •  🔊 "+peerDisplay()+" speaking":""),
            mapX(0.038f),mapY(0.047f),2.5f,0xFFFFFFFF,Paint.Align.LEFT,true);
          text(cv,"LIVE: "+peerDisplay()+"'s real room — turn + WALK here to look around his room",
            W/2,mapY(0.225f),2.6f,0xFF69F0AE,Paint.Align.CENTER,true);
          text(cv,viewpoint.statusLine()+"  •  "+ViewpointLogic.SAFETY,
            W/2,mapY(0.292f),2.35f,0xFFFFCC80,Paint.Align.CENTER,true);
          boolean wide=videoCall!=null&&videoCall.wideUsed;
          text(cv,SurroundLogic.headingLabel(surroundYaw,wide,true)
            +"  •  coverage "+Math.round(SurroundLogic.coverage(wide,true)*100)+"%",
            W/2,mapY(0.262f),2.5f,0xFFB0BEC5,Paint.Align.CENTER,true);
          // compass: F=his front(back cam) B=behind(front cam), hatched = gap
          float ccx=W*0.5f,ccy=mapY(0.155f),cr=U*4.6f;
          p.setColor(0xAA0B1C2A);cv.drawCircle(ccx,ccy,cr,p);
          p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.35f);p.setColor(0xFF00B8D4);
          cv.drawCircle(ccx,ccy,cr,p);
          float backHalf=(wide?SurroundLogic.WIDE_FOV:SurroundLogic.BACK_FOV)/2f;
          p.setColor(0xFF69F0AE);p.setStrokeWidth(U*0.9f);
          cv.drawArc(new RectF(ccx-cr,ccy-cr,ccx+cr,ccy+cr),-90-backHalf,backHalf*2,false,p);
          p.setColor(0xFF40C4FF);
          cv.drawArc(new RectF(ccx-cr,ccy-cr,ccx+cr,ccy+cr),
            90-SurroundLogic.FRONT_FOV/2f,SurroundLogic.FRONT_FOV,false,p);
          p.setColor(0xFFFFD740);p.setStrokeWidth(U*0.55f);
          double ha=Math.toRadians(surroundYaw-90);
          cv.drawLine(ccx,ccy,ccx+(float)Math.cos(ha)*cr,ccy+(float)Math.sin(ha)*cr,p);
          p.setStyle(Paint.Style.FILL);
          text(cv,"F",ccx,ccy-cr-U*1.2f,2.4f,0xFF69F0AE,Paint.Align.CENTER,true);
          text(cv,"B",ccx,ccy+cr+U*3.4f,2.4f,0xFF40C4FF,Paint.Align.CENTER,true);
          if(surroundSector==SurroundLogic.Sector.GAP_LEFT
              ||surroundSector==SurroundLogic.Sector.GAP_RIGHT){
            p.setColor(0x66000000);cv.drawRect(0,0,W,H,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.3f);p.setColor(0x55FFFFFF);
            for(float hx=-H;hx<W;hx+=U*6f)cv.drawLine(hx,H,hx+H,0,p);
            p.setStyle(Paint.Style.FILL);
            text(cv,"GAP — no camera on this side (front+back are opposite; "
              +"seamless 360 needs a 360 camera)",W/2,H*0.42f,3f,0xFFFFD740,Paint.Align.CENTER,true);}
        }else if(liveRoom.myConsent||liveRoom.state==LiveRoomLogic.State.FAILED){
          text(cv,liveRoom.statusLine(peerDisplay()),W/2,mapY(0.225f),2.5f,0xFFFFCC80,Paint.Align.CENTER,true);}}
      // crosshair
      float cx=aimX()*W,cy=aimY()*H;boolean[] hh={false};Target onT=targetAt(aimX(),aimY(),hh);
      int[] crossCols={0xFFFFFFFF,0xFF00E5FF,0xFFFFD740,0xFFFF80AB,0xFF69F0AE};
      int cc=onT!=null?(colorblind?0xFFFF9800:0xFFFF5252):crossCols[crossColorIdx];
      p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(U*0.45f);p.setColor(cc);
      float gap=U*(2.2f+weapon().spread*0.05f),len=U*3.2f;
      if(crossStyle==0){cv.drawLine(cx-gap-len,cy,cx-gap,cy,p);cv.drawLine(cx+gap,cy,cx+gap+len,cy,p);
        cv.drawLine(cx,cy-gap-len,cx,cy-gap,p);cv.drawLine(cx,cy+gap,cx,cy+gap+len,p);
        cv.drawCircle(cx,cy,U*0.5f,p);}
      else if(crossStyle==1){p.setStyle(Paint.Style.FILL);cv.drawCircle(cx,cy,U*0.9f,p);}
      else{cv.drawCircle(cx,cy,U*3.4f,p);p.setStyle(Paint.Style.FILL);cv.drawCircle(cx,cy,U*0.5f,p);}
      p.setStyle(Paint.Style.FILL);
      if(now-hitmAtSafe()<180){p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFD740);p.setStrokeWidth(U*0.6f);
        float d=U*2.6f;cv.drawLine(cx-d,cy-d,cx-d*0.4f,cy-d*0.4f,p);cv.drawLine(cx+d,cy-d,cx+d*0.4f,cy-d*0.4f,p);
        cv.drawLine(cx-d,cy+d,cx-d*0.4f,cy+d*0.4f,p);cv.drawLine(cx+d,cy+d,cx+d*0.4f,cy+d*0.4f,p);p.setStyle(Paint.Style.FILL);}
      if(weapon().kind==Weapons.Kind.CHARGE&&charge>0){p.setStyle(Paint.Style.STROKE);p.setColor(0xFF80CBC4);p.setStrokeWidth(U*0.9f);
        cv.drawArc(new RectF(cx-U*6,cy-U*6,cx+U*6,cy+U*6),-90,360*Math.min(1f,charge),false,p);p.setStyle(Paint.Style.FILL);
        text(cv,"CHARGE "+Math.round(Math.min(1f,charge)*100)+"% — release FIRE",cx,cy+U*10,2.8f,0xFF80CBC4,Paint.Align.CENTER,true);}
      if(weapon().id.equals("minigun")&&fireHeld&&spinUp<0.6f)text(cv,"SPINNING UP...",cx,cy+U*10,3,0xFFFFCC80,Paint.Align.CENTER,true);
      // damage direction
      if(now-damageDirAt<900){p.setStyle(Paint.Style.STROKE);p.setColor(0xCCFF1744);p.setStrokeWidth(U*1.4f);
        cv.drawArc(new RectF(W/2-U*16,H/2-U*16,W/2+U*16,H/2+U*16),(float)Math.toDegrees(damageDirAng)-35,70,false,p);p.setStyle(Paint.Style.FILL);}
      // low HP vignette (never on pause/result/menu)
      if(activeGameplay()&&playerHp<170&&playerHp>0){RadialGradient rg=new RadialGradient(W/2,H/2,Math.max(W,H)*0.62f,0x00000000,0xAAFF0000,Shader.TileMode.CLAMP);
        p.setShader(rg);cv.drawRect(0,0,W,H,p);p.setShader(null);}
      if(myEmote>=0&&now-myEmoteAt<2600){
        panel(cv,new RectF(W/2-U*11,H*0.30f,W/2+U*11,H*0.30f+U*7f),0xDD0B1C2A,0xFF69F0AE);
        text(cv,VisibleLogic.emoteText(myEmote),W/2,H*0.30f+U*5f,3.4f,0xFFFFFFFF,Paint.Align.CENTER,true);}
      if(screen==Screen.GAME)drawHud(cv,now);
      for(FloatText t:texts)text(cv,t.s,t.x*W,t.y*H,3.6f,(t.color&0x00FFFFFF)|((int)(255*Math.max(0,Math.min(1,t.life)))<<24),Paint.Align.CENTER,true);
      if(now<roundEndAt&&roundBanner.length()>0){
        float[] bz=UiLayout.hudZones()[1];
        panel(cv,new RectF(mapX(bz[0]),mapY(bz[1]),mapX(bz[0]+bz[2]),mapY(bz[1]+bz[3])),0xAA0B1C2A,0xFFFFD740);
        text(cv,roundBanner,W/2,mapY(bz[1]+bz[3]*0.68f),5.2f,0xFFFFD740,Paint.Align.CENTER,true);}
      if(playerHp<=0)text(cv,"TAGGED OUT!",W/2,H*0.40f,9,0xFFFF5252,Paint.Align.CENTER,true);
      if(wheelOpen&&screen==Screen.GAME&&!paused)drawWheel(cv);
      if(chatOpen&&screen==Screen.GAME&&!paused)drawChat(cv);
      if(paused&&screen==Screen.GAME){p.setColor(0xB3000000);cv.drawRect(0,0,W,H,p);
        text(cv,"PAUSED",W/2,H*0.245f,8,0xFFFFFFFF,Paint.Align.CENTER,true);
        List<UiLayout.Btn> pb=new ArrayList<UiLayout.Btn>();
        for(UiLayout.Btn b:UiLayout.pause())if(multi||!b.action.equals("reconnect"))pb.add(b);
        btns(cv,pb,sel(torchOn?"torch":"",nightEffective?"night_toggle":""));}
      if(screen==Screen.RESULT)drawResult(cv);}
    long hitmAtSafe(){return hitmarkAt;}
    void drawHud(Canvas cv,long now){
      Weapons.W w=weapon();
      // top-centre score (safe-area aware, clear of chat/pause)
      panel(cv,new RectF(mapX(0.30f),mapY(0.012f),mapX(0.70f),mapY(0.098f)),0xAA0B1C2A,0xFF00B8D4);
      String score=spectating?("BOT TAGS  "+tagsO+"  •  SPECTATOR")
        :matchType.equals("dm")?("TAGS  "+tagsP+" — "+tagsO):
        ("ROUND "+round+"   •   "+winsP+" — "+winsO+"   •   best of 3");
      text(cv,score,W/2,mapY(0.052f),3.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
      String modeLine=(multi?(publicMode?"AUTO PUBLIC • ONLINE":connectKind.equals("lan")?"SAME ROOM • OFFLINE LAN":"FRIEND • ONLINE"):"PRACTICE • OFFLINE")
        +(matchType.equals("dm")?"  •  "+GameLogic.clockLabel(GameLogic.dmRemainingMs(dmTimeIdx,matchStart,now)):"")
        +(multi&&net!=null?"  •  "+net.transport.toUpperCase(Locale.US):"")
        +(streak>=2?"  •  STREAK x"+streak:"")+(now<uavUntil?"  •  UAV":"");
      text(cv,modeLine,W/2,mapY(0.088f),2.45f,0xFFB0BEC5,Paint.Align.CENTER,false);
      // radar under pause button, top-left
      float rx=mapX(0.065f),ry=mapY(0.145f),rr=U*5.2f;
      p.setColor(0xAA0B1C2A);cv.drawCircle(rx,ry,rr,p);
      p.setStyle(Paint.Style.STROKE);p.setColor(0xFF00B8D4);p.setStrokeWidth(U*0.3f);cv.drawCircle(rx,ry,rr,p);cv.drawCircle(rx,ry,rr*0.55f,p);p.setStyle(Paint.Style.FILL);
      p.setColor(0xFF69F0AE);cv.drawCircle(rx+viewpoint.sPosX*rr*0.22f,ry-viewpoint.sPosZ*rr*0.22f,U*0.9f,p);
      for(Target t:targets)if(t.alive){p.setColor(colorblind?0xFFFF9800:0xFFFF5252);
        cv.drawCircle(rx+(t.x-0.5f)*rr*1.7f,ry+(t.y-0.46f)*rr*1.7f,U*1.0f,p);}
      // HP + armor below radar (never under gameplay buttons by default)
      RectF hpBar=new RectF(mapX(0.025f),mapY(0.215f),mapX(0.265f),mapY(0.248f));
      panel(cv,hpBar,0xAA000000,0xFFFFFFFF);
      p.setColor(playerHp>170?0xFF69F0AE:0xFFFF5252);
      cv.drawRect(hpBar.left,hpBar.top,hpBar.left+hpBar.width()*Math.max(0,playerHp/500f),hpBar.bottom,p);
      text(cv,"HP "+Math.round(playerHp)+" / 500",hpBar.left+U*1.5f,hpBar.bottom-U*1.0f,2.9f,0xFFFFFFFF,Paint.Align.LEFT,true);
      if(playerArmor>0){RectF ab=new RectF(mapX(0.025f),mapY(0.252f),mapX(0.265f),mapY(0.274f));
        panel(cv,ab,0xAA000000,0xFF80DEEA);
        p.setColor(0xFF80DEEA);cv.drawRect(ab.left,ab.top,ab.left+ab.width()*(playerArmor/200f),ab.bottom,p);
        text(cv,"ARMOR "+Math.round(playerArmor),ab.left+U*1.5f,ab.bottom-U*0.35f,2.1f,0xFF06222B,Paint.Align.LEFT,true);}
      // v2.4 feed: ONE line in its own zone (below HP, clear of joystick/buttons)
      if(!feed.isEmpty()&&now-feedAt.get(0)<=4500){
        float[] fz=UiLayout.hudZones()[2];
        String fl=feed.get(0);if(fl.length()>40)fl=fl.substring(0,40)+"…";
        panel(cv,new RectF(mapX(fz[0]),mapY(fz[1]),mapX(fz[0]+fz[2]),mapY(fz[1]+fz[3])),0x990B1C2A,0xFF00B8D4);
        text(cv,fl,mapX(fz[0])+U*1.6f,mapY(fz[1]+fz[3]*0.70f),2.55f,0xE6FFFFFF,Paint.Align.LEFT,false);}
      if(fpsOn)text(cv,fpsShown+" FPS",mapX(0.16f),mapY(0.045f),2.7f,0xFF69F0AE,Paint.Align.LEFT,true);
      if(multi&&netPingMs>=0)text(cv,"PING "+netPingMs+"ms",mapX(0.16f),mapY(0.08f),2.7f,netPingMs<120?0xFF69F0AE:0xFFFFCC80,Paint.Align.LEFT,true);
      // weapon + ammo readout: own panel, clear of buttons/scan by default
      RectF ammoPanel=new RectF(mapX(0.700f),mapY(0.900f),mapX(0.885f),mapY(0.978f));
      panel(cv,ammoPanel,0xAA0B1C2A,MagLow()?0xFFFF5252:0xFF00B8D4);
      String ammo=w.kind==Weapons.Kind.MELEE?"∞":magAmmo[curWeapon]+" / "+reserveAmmo[curWeapon];
      text(cv,w.name,ammoPanel.centerX(),mapY(0.930f),2.9f,w.color,Paint.Align.CENTER,true);
      text(cv,ammo,ammoPanel.centerX(),mapY(0.970f),4.8f,MagLow()?0xFFFF5252:0xFFFFFFFF,Paint.Align.CENTER,true);
      boolean empty=GameLogic.ammoEmpty(w,magAmmo[curWeapon],reserveAmmo[curWeapon]);
      boolean low=GameLogic.ammoLow(w,magAmmo[curWeapon],reserveAmmo[curWeapon]);
      if(reloading)text(cv,"RELOADING...",W/2,H*0.66f,3.6f,0xFFFFCC80,Paint.Align.CENTER,true);
      else if(empty)text(cv,GameLogic.isBasicAmmo(w)?"NO AMMO — emergency refill coming • SCAN FLOOR":
        "NO "+w.name.toUpperCase(Locale.US)+" AMMO — SCAN FLOOR",W/2,H*0.66f,3.5f,0xFFFF5252,Paint.Align.CENTER,true);
      else if(low)text(cv,"LOW AMMO — SCAN FLOOR (ammo guaranteed)",W/2,H*0.66f,3.3f,0xFFFFCC80,Paint.Align.CENTER,true);
      if(spectating){ // v2.6 spectator: NO dead FIRE — working JOIN FIGHT + NEXT CAMERA
        panel(cv,new RectF(mapX(0.30f),mapY(0.115f),mapX(0.70f),mapY(0.175f)),0xDD0B1C2A,0xFFFFD740);
        String watching=spectateIdx>=0&&spectateIdx<targets.size()
          ?"  •  watching "+targets.get(spectateIdx).name:"";
        text(cv,"SPECTATING — bots are fighting"+watching,W/2,mapY(0.155f),3.4f,0xFFFFD740,Paint.Align.CENTER,true);
        btn(cv,"join_fight","JOIN FIGHT",new RectF(mapX(0.735f),mapY(0.78f),mapX(0.975f),mapY(0.90f)),0xFF69F0AE,false);
        btn(cv,"spectate_next","NEXT CAMERA",new RectF(mapX(0.025f),mapY(0.78f),mapX(0.265f),mapY(0.90f)),0xFF00B8D4,false);
        hudBtn(cv,"pause","❚❚",0xFF00B8D4,paused);
        return;}
      // all gameplay buttons come from the saved HUD layout (draggable in the editor)
      hudBtn(cv,"fire","FIRE",colorblind?0xFFFF9800:0xFFFF5252,fireHeld);
      hudBtn(cv,"aim","AIM",0xFF00B8D4,aimHeld);
      hudBtn(cv,"reload","RELOAD",0xFF00B8D4,reloading);
      hudBtn(cv,"switch","SWITCH",0xFF00B8D4,false);
      hudBtn(cv,"wheel","WEAPONS",0xFF00B8D4,wheelOpen);
      hudBtn(cv,"grenade","GRENADE x"+grenades,0xFF00B8D4,false);
      hudBtn(cv,"cover",inCover!=null?"LEAVE":"COVER",inCover!=null?0xFF69F0AE:0xFF00B8D4,inCover!=null);
      hudBtn(cv,"shield","SHIELD x"+shieldsLeft,0xFF00B8D4,shield.up(now));
      hudBtn(cv,"chat","CHAT",0xFF00B8D4,chatOpen);
      hudBtn(cv,"more",moreOpen?"LESS":"MORE",0xFFFFD740,moreOpen);
      if(moreOpen){ // compact expandable secondary cluster
        hudBtn(cv,"grenade_type","TYPE: "+grenadeType.toUpperCase(Locale.US),0xFF00B8D4,false);
        hudBtn(cv,"crouch",crouch?"STAND":"CROUCH",crouch?0xFF69F0AE:0xFF00B8D4,crouch);
        hudBtn(cv,"decoy","DECOY x"+decoysLeft,0xFF00B8D4,now<decoyUntil);
        hudBtn(cv,"ping_marker","PING",0xFF00B8D4,false);
        hudBtn(cv,"night","NIGHT",nightEffective?0xFF69F0AE:0xFF00B8D4,nightEffective);
        if(!cameraActive&&!liveRoom.isLive())btn(cv,"camera_retry","RETRY CAMERA",
          new RectF(mapX(0.735f),mapY(0.375f),mapX(0.905f),mapY(0.435f)),0xFFFFD740,false);
        if(liveRoomAllowed())btn(cv,"live_room",
          liveRoom.isLive()?"LIVE ROOM: LIVE ✓":liveRoom.state==LiveRoomLogic.State.FAILED&&liveRoom.myConsent
            ?"LIVE ROOM: RETRY":liveRoom.myConsent?"LIVE ROOM: ON — WAITING":"LIVE ROOM: OFF",
          new RectF(mapX(0.560f),mapY(0.375f),mapX(0.725f),mapY(0.435f)),0xFF69F0AE,liveRoom.myConsent);
        btn(cv,"dual_cam","DUAL CAM: "+(dualCam?"ON":"OFF"),
          new RectF(mapX(0.560f),mapY(0.515f),mapX(0.725f),mapY(0.575f)),0xFF00B8D4,dualCam);
        btn(cv,"quality","QUALITY: "+qualityPicker().name(),
          new RectF(mapX(0.735f),mapY(0.515f),mapX(0.905f),mapY(0.575f)),0xFF00B8D4,false);
        if(liveRoom.myConsent||videoCall!=null)btn(cv,"cam_off","CAMERA OFF",
          new RectF(mapX(0.560f),mapY(0.445f),mapX(0.725f),mapY(0.505f)),0xFFFF5252,false);
        btn(cv,"walk_toggle","WALK-AROUND: "+(walkOn?"ON":"OFF"),
          new RectF(mapX(0.560f),mapY(0.585f),mapX(0.725f),mapY(0.645f)),0xFF69F0AE,walkOn);
        btn(cv,"walk_recentre","RECENTRE VIEW",
          new RectF(mapX(0.735f),mapY(0.585f),mapX(0.905f),mapY(0.645f)),0xFF00B8D4,false);
        btn(cv,"walk_sens","WALK SENS: "+viewpoint.sensName(),
          new RectF(mapX(0.560f),mapY(0.655f),mapX(0.725f),mapY(0.715f)),0xFF00B8D4,false);
        btn(cv,"emote","EMOTE: "+VisibleLogic.emoteText(myEmote<0?0:myEmote),
          new RectF(mapX(0.560f),mapY(0.725f),mapX(0.725f),mapY(0.785f)),0xFFFFD740,false);
        btn(cv,"voice","VOICE: "+VoiceLogic.label(voiceState()),
          new RectF(mapX(0.735f),mapY(0.725f),mapX(0.905f),mapY(0.785f)),
          micLive?0xFFFF5252:0xFF00B8D4,voiceOn);}
      if(darkDetector.dark&&nightMode==NightMode.OFF&&!moreOpen)
        text(cv,"Dark — tap MORE > NIGHT",mapX(0.975f),mapY(0.285f),2.6f,0xFF69F0AE,Paint.Align.RIGHT,true);
      hudBtn(cv,"pause","❚❚",0xFF00B8D4,paused);
      // joystick dodge at its layout position
      RectF jr=hudRectPx("joystick");float jx=jr.centerX(),jy=jr.centerY(),jrad=Math.min(jr.width(),jr.height())/2f;
      p.setColor(0x660B1C2A);cv.drawCircle(jx,jy,jrad,p);
      p.setStyle(Paint.Style.STROKE);p.setColor(0xFF00B8D4);p.setStrokeWidth(U*0.35f);cv.drawCircle(jx,jy,jrad,p);p.setStyle(Paint.Style.FILL);
      p.setColor(0xCC00E5FF);cv.drawCircle(jx+dodgeX*jrad*0.58f,jy+dodgeY*jrad*0.58f,jrad*0.38f,p);
      text(cv,"DODGE",jx,jy+jrad+U*3.6f,2.4f,0xFFB0BEC5,Paint.Align.CENTER,true);
      buttons.add(new BtnPx("joystick","",new RectF(jr),0));
      // scan floor (layout position; label always tells the truth)
      String scanLabel=scanStart>0?"SCANNING...":pendingPickup!=null?"COLLECT "+pendingPickup.name():
        empty||low?"SCAN FLOOR — AMMO":"SCAN FLOOR";
      hudBtn(cv,"scan",scanLabel,0xFFFFD740,scanStart>0||pendingPickup!=null);
      if(scanStart>0){float k=Math.min(1f,(now-scanStart)/1100f);
        RectF sr=hudRectPx("scan");p.setColor(0xFFFFD740);
        cv.drawRect(sr.left,sr.bottom+U*0.5f,sr.left+sr.width()*k,sr.bottom+U*1.2f,p);}
      if(pendingPickup!=null){float px=mapX(pickupX),py=mapY(pickupY);
        boolean med=pendingPickup==GameLogic.Pickup.MEDKIT;
        float ps=(med&&playerHp<170?1.35f:1f)*(1f+0.06f*(float)Math.sin(now/180.0));
        if(nightEffective){p.setColor(0x44FFD740);cv.drawCircle(px,py,U*11*ps,p);}
        panel(cv,new RectF(px-U*7.5f*ps,py-U*5f*ps,px+U*7.5f*ps,py+U*5f*ps),0xDD3E2723,med?0xFF69F0AE:0xFFFFD740);
        Bitmap pk=Art.bmp(MainActivity.this,"pickups");
        if(pk!=null){int pi=pendingPickup==GameLogic.Pickup.MEDKIT?0:pendingPickup==GameLogic.Pickup.ARMOR?2:
            pendingPickup==GameLogic.Pickup.GRENADE?3:pendingPickup==GameLogic.Pickup.MISSILE?5:1;
          p.setFilterBitmap(true);cv.drawBitmap(pk,Art.pickupSrc(pi,pk),
            new RectF(px-U*4.2f*ps,py-U*8.6f*ps,px+U*4.2f*ps,py-U*0.2f*ps),p);}
        text(cv,pendingPickup.name(),px,py+U*1.2f,3.4f,0xFFFFD740,Paint.Align.CENTER,true);
        buttons.add(new BtnPx("pickup","",new RectF(px-U*9,py-U*6.5f,px+U*9,py+U*6.5f),0));}
    }
    boolean MagLow(){return weapon().kind!=Weapons.Kind.MELEE&&magAmmo[curWeapon]<=Math.max(2,weapon().mag/5);}
    void drawWheel(Canvas cv){long now=System.currentTimeMillis();
      float open=easeOut((now-wheelOpenedAt)/220f);
      p.setColor(((int)(210*open)<<24)|0x020A18);cv.drawRect(0,0,W,H,p);
      text(cv,"CHOOSE WEAPON",W/2,H*0.085f,5.6f,0xFFFFFFFF,Paint.Align.CENTER,true);
      text(cv,Weapons.ALL.size()+" weapons — category, search, page. Tap one to equip.",
        W/2,H*0.132f,2.8f,0xFF9FB6C9,Paint.Align.CENTER,false);
      drawWeaponBrowser(cv,curWeapon,true);
      text(cv,"Back / WEAPONS button closes this",W*0.592f,H*0.885f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);}
    void drawChat(Canvas cv){String[] msgs={"GG!","Nice shot!","Come on!","Need ammo!","Watch out!","Rematch?"};
      p.setColor(0xB3000000);cv.drawRect(0,0,W,H,p);
      text(cv,multi?"MATCH CHAT — type below or tap a quick message":"CHAT — type below or tap a quick message",
        W/2,H*0.10f,3.8f,0xFFFFFFFF,Paint.Align.CENTER,true);
      List<SocialSync.Msg> recent=multi?chatStore.thread(matchThreadKey):new ArrayList<SocialSync.Msg>();
      float ry=H*0.155f;
      int from=Math.max(0,recent.size()-4);
      for(int i=from;i<recent.size();i++){SocialSync.Msg m=recent.get(i);
        String line=(m.mine?"You":m.senderName)+": "+m.text;
        if(line.length()>58)line=line.substring(0,58)+"…";
        text(cv,line,W/2,ry,2.9f,0xFFCFD8DC,Paint.Align.CENTER,false);ry+=U*4.4f;}
      for(int i=0;i<msgs.length;i++){RectF r=new RectF(W*0.36f,H*(0.36f+i*0.082f),W*0.64f,H*(0.36f+i*0.082f)+U*7f);
        btn(cv,"quickchat_"+i,msgs[i],r,0xFF00B8D4,false);}}
    void drawResult(Canvas cv){long now=System.currentTimeMillis();
      float in=easeOut((now-resultAt)/420f);
      boolean won=matchType.equals("dm")?tagsP>tagsO:winsP>winsO;
      drawArtCover(cv,won?"victory_bg":"defeat_bg",120);
      p.setColor(((int)(120*in)<<24)|0x000000);cv.drawRect(0,0,W,H,p);
      float pop=0.82f+0.18f*in+(in<1f?(float)Math.sin(in*Math.PI)*0.05f:0f);
      text(cv,won?"VICTORY!":"DEFEAT",W/2,H*0.20f,11*pop,won?0xFFFFD740:0xFFFF5252,Paint.Align.CENTER,true);
      text(cv,matchType.equals("dm")?"Deathmatch":"Team Elimination",W/2,H*0.27f,3.6f,0xFFB0BEC5,Paint.Align.CENTER,false);
      int rowCount=1+(multi?targets.size():targets.size());
      float panelBot=Math.min(0.80f,0.44f+rowCount*0.052f+0.10f);
      panel(cv,new RectF(W*0.16f,H*0.32f,W*0.84f,H*panelBot),0xDD0B1C2A,0xFF00B8D4);
      text(cv,"SCOREBOARD",W/2,H*0.385f,4.2f,0xFF00E5FF,Paint.Align.CENTER,true);
      float y=H*0.445f;float rowH=Math.min(U*6.2f,(H*(panelBot-0.52f))/Math.max(1,rowCount));
      text(cv,playerName+" (You)",W*0.24f,y,3.6f,0xFFFFFFFF,Paint.Align.LEFT,true);
      text(cv,"Tags "+tagsP+"  •  Rounds "+winsP,W*0.78f,y,3.4f,0xFF69F0AE,Paint.Align.RIGHT,true);y+=rowH;
      if(multi){text(cv,peerDisplay(),W*0.24f,y,3.6f,0xFFFFFFFF,Paint.Align.LEFT,true);
        text(cv,"Tags "+tagsO+"  •  Rounds "+winsO,W*0.78f,y,3.4f,0xFFFF8A65,Paint.Align.RIGHT,true);y+=rowH;}
      for(Target t:targets){if(multi&&!t.bot)continue;
        text(cv,t.name+" (Bot)",W*0.22f,y,3.3f,0xFFFFFFFF,Paint.Align.LEFT,true);
        text(cv,"HP left "+Math.round(Math.max(0,t.hp)),W*0.78f,y,3.1f,0xFFFF8A65,Paint.Align.RIGHT,false);y+=rowH;}
      text(cv,"MVP: "+(tagsP>=tagsO?playerName:(multi?peerDisplay():"Bots"))+"  •  Best streak x"+bestStreak,W/2,y+U*1.5f,3.2f,0xFFFFD740,Paint.Align.CENTER,true);
      text(cv,statsLine(),W/2,y+U*6f,2.6f,0xFF90A4AE,Paint.Align.CENTER,false);
      if(rematchMine&&multi&&!rematchPeer)text(cv,"Waiting for opponent rematch — lobby opens when they accept",W/2,H*0.805f,2.8f,0xFFFFCC80,Paint.Align.CENTER,false);
      if(killcamOpen&&killcam.hasReplay()){
        VisibleLogic.Snap sn=killcam.at((now-resultAt)/4000f);
        panel(cv,new RectF(W*0.22f,H*0.10f,W*0.78f,H*0.34f),0xE6081A33,0xFFFF5252);
        text(cv,"KILLCAM — last seconds"+(killcam.killerName.length()>0
          ?"  •  tagged by "+killcam.killerName+" ("+killcam.killerWeapon+")":""),
          W/2,H*0.145f,2.9f,0xFFFF5252,Paint.Align.CENTER,true);
        if(sn!=null){for(int i=0;i<sn.tx.length;i++){
            float kx=W*(0.22f+sn.tx[i]*0.56f),ky=H*(0.16f+sn.ty[i]*0.16f);
            p.setColor(sn.thp[i]>0?0xFF00E5FF:0xFFFF5252);cv.drawCircle(kx,ky,U*2.2f,p);}
          p.setStyle(Paint.Style.STROKE);p.setColor(0xFFFFFFFF);p.setStrokeWidth(U*0.4f);
          float ax=W*(0.22f+sn.aimX*0.56f),ay=H*(0.16f+sn.aimY*0.16f);
          cv.drawLine(ax-U*3,ay,ax+U*3,ay,p);cv.drawLine(ax,ay-U*3,ax,ay+U*3,p);
          p.setStyle(Paint.Style.FILL);
          text(cv,"Your HP "+Math.round(sn.myHp)+"  •  "+Weapons.ALL.get(sn.weaponIdx).name,
            W/2,H*0.325f,2.6f,0xFFB0BEC5,Paint.Align.CENTER,false);}}
      btns(cv,UiLayout.result(),null);}

    // touch
    public boolean onTouchEvent(MotionEvent e){
      int act=e.getActionMasked();int idx=e.getActionIndex();int pid=e.getPointerId(idx);
      float x=e.getX(idx),y=e.getY(idx);
      if(act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN){
        if(screen==Screen.SPLASH){screen=nameSet?Screen.MENU:Screen.NAME_SETUP;return true;}

        BtnPx hit=null;for(int i=buttons.size()-1;i>=0;i--)if(buttons.get(i).r.contains(x,y)){hit=buttons.get(i);break;}
        if(screen==Screen.RESULT&&hit!=null&&!hit.action.equals("rematch")&&!hit.action.equals("quit_match")&&!hit.action.equals("killcam"))hit=null;
        if(pickerKey!=null&&hit!=null&&!hit.action.startsWith("picker_"))hit=null;
        if(paused&&screen==Screen.GAME&&pickerKey==null&&hit!=null&&!(hit.action.equals("resume")||hit.action.equals("restart")
          ||hit.action.equals("quit_match")||hit.action.equals("hud_editor")||hit.action.equals("torch")
          ||hit.action.equals("reconnect")))hit=null;
        if(hit!=null){
          pressedAction=hit.action;pressedAt=System.currentTimeMillis();
          if(screen==Screen.HUD_EDITOR&&hit.action.startsWith("hudctl_")){
            hudSelected=hit.action.substring(7);hudDragging=true;pointerRole.put(pid,"huddrag");
            HudLayout.Control c=hudLayout.get(hudSelected);
            hudDragDX=c==null?0:c.cx-editorNormX(x);hudDragDY=c==null?0:c.cy-editorNormY(y);
            SoundFx.play(soundOn,"click");return true;}
          if(hit.action.equals("fire")&&activeGameplay()){pointerRole.put(pid,"fire");fireHeld=true;charge=0;
            if(!weapon().auto&&weapon().kind!=Weapons.Kind.CHARGE)tryFire();}
          else if(hit.action.equals("aim")&&activeGameplay()){pointerRole.put(pid,"aim");aimHeld=true;}
          else if(hit.action.equals("joystick")&&activeGameplay()){pointerRole.put(pid,"joy");updateJoy(x,y);}
          else{pointerRole.put(pid,"btn");onAction(hit.action);}
          return true;}
        if(activeGameplay()){pointerRole.put(pid,"aimdrag");pointerLast.put(pid,new float[]{x,y});}
        return true;}
      if(act==MotionEvent.ACTION_MOVE){
        for(int i=0;i<e.getPointerCount();i++){int id=e.getPointerId(i);String role=pointerRole.get(id);
          float px=e.getX(i),py=e.getY(i);
          if("huddrag".equals(role)&&screen==Screen.HUD_EDITOR){
            hudLayout.move(hudSelected,editorNormX(px)+hudDragDX,editorNormY(py)+hudDragDY,
              W/Math.max(1f,H),hudGlobalScale(),new float[]{safeL,safeT,safeR,safeB});}
          else if("aimdrag".equals(role)&&activeGameplay()){float[] last=pointerLast.get(id);
            if(last!=null){if(liveRoom.isLive()){liveRoom.dragPan((px-last[0])/W,(py-last[1])/H);
                surroundYaw=SurroundLogic.dragYaw(surroundYaw,(px-last[0])/W);applyFeedPan();}
              aim.crossX=GameLogic.clamp(aim.crossX+(px-last[0])/W*1.6f*sensitivity/(aimHeld?zoom:1f),0.02f,0.98f);
              aim.crossY=GameLogic.clamp(aim.crossY+(py-last[1])/H*1.6f*sensitivity/(aimHeld?zoom:1f),0.05f,0.95f);}
            pointerLast.put(id,new float[]{px,py});}
          else if("joy".equals(role)&&activeGameplay())updateJoy(px,py);
          else if("sens".equals(role)){float[] tr=UiLayout.SENS_TRACK;
            setSens(px,new RectF(mapX(tr[0]),mapY(tr[1]),mapX(tr[0]+tr[2]),mapY(tr[1]+tr[3])));}}
        return true;}
      if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP||act==MotionEvent.ACTION_CANCEL){
        String role=pointerRole.remove(pid);pointerLast.remove(pid);
        if("huddrag".equals(role)){hudDragging=false;savePrefs();}
        if("fire".equals(role)){fireHeld=false;if(activeGameplay())releaseCharge();else charge=0;spinUp=0;}
        if("aim".equals(role))aimHeld=false;
        if("joy".equals(role)){dodgeX*=0.3f;dodgeY*=0.3f;}
        if(act==MotionEvent.ACTION_CANCEL)stopEffects("touch-cancel");
        return true;}
      return true;}
    void setSens(float x,RectF track){sensitivity=GameLogic.clamp(0.5f+1.5f*(x-track.left)/track.width(),0.5f,2f);savePrefs();}
    void updateJoy(float x,float y){RectF jr=hudRectPx("joystick");
      float jx=jr.centerX(),jy=jr.centerY(),rad=Math.max(U*4f,Math.min(jr.width(),jr.height())/2f);
      dodgeX=GameLogic.clamp((x-jx)/(rad*0.8f),-1f,1f);dodgeY=GameLogic.clamp((y-jy)/(rad*0.8f),-1f,1f);}
  }
}
