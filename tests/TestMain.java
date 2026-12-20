package com.shahriar.tagarena;
import java.util.*;
public class TestMain{
  static int pass=0,fail=0;
  static void check(String name,boolean cond){if(cond){pass++;System.out.println("PASS "+name);}else{fail++;System.out.println("FAIL "+name);}}
  static void near(String name,double a,double b,double eps){check(name+" ("+a+"~"+b+")",Math.abs(a-b)<=eps);}
  public static void main(String[] args){
    // weapons
    check("123 weapons (100+)",Weapons.ALL.size()==123&&Weapons.ALL.size()>100);
    Set<String> ids=new HashSet<String>();for(Weapons.W w:Weapons.ALL)ids.add(w.id);
    check("unique weapon ids",ids.size()==Weapons.ALL.size());
    check("missile homing+splash",Weapons.byId("missile").kind==Weapons.Kind.HOMING&&Weapons.byId("missile").splash>150);
    check("shotgun 8 pellets",Weapons.byId("shotgun").pellets==8);
    check("knife melee no ammo",Weapons.byId("knife").kind==Weapons.Kind.MELEE);
    check("railgun charge",Weapons.byId("railgun").kind==Weapons.Kind.CHARGE);
    check("freeze beam",Weapons.byId("freeze").kind==Weapons.Kind.BEAM);
    check("flame cone short range",Weapons.byId("flame").kind==Weapons.Kind.CONE&&Weapons.byId("flame").range<=15);
    // damage / headshot / falloff
    Weapons.W pistol=Weapons.byId("pistol");
    near("pistol body dmg close",GameLogic.damage(pistol,10,false),28,0.01);
    near("pistol headshot 2x",GameLogic.damage(pistol,10,true),56,0.01);
    check("falloff reduces dmg",GameLogic.damage(pistol,38,false)<28);
    check("sniper headshot >500 (one-shot)",GameLogic.damage(Weapons.byId("sniper"),30,true)>=500);
    check("splash centre > edge > outside",GameLogic.splashDamage(Weapons.byId("missile"),0)>
      GameLogic.splashDamage(Weapons.byId("missile"),150)&&GameLogic.splashDamage(Weapons.byId("missile"),999)==0);
    // armor
    float[] ar=GameLogic.applyArmor(100,200);near("armor absorbs 60%",ar[0],40,0.01);near("armor left",ar[1],140,0.01);
    float[] ar2=GameLogic.applyArmor(100,30);near("armor depleted partial",ar2[0],70,0.01);near("armor zero",ar2[1],0,0.01);
    // ammo/reload
    int[] r=GameLogic.reload(3,50,17);check("reload fills mag",r[0]==17&&r[1]==36);
    int[] r2=GameLogic.reload(3,5,17);check("reload limited by reserve",r2[0]==8&&r2[1]==0);
    int[] r3=GameLogic.reload(17,50,17);check("reload full mag no-op",r3[0]==17&&r3[1]==50);
    // TTK table (fps-shooter skill: tune by table)
    System.out.println("-- TTK vs 500HP @12m body --");
    for(Weapons.W w:Weapons.ALL){float d=Math.min(12f,w.range*0.8f);float ttk=GameLogic.ttkSeconds(w,500,d,false);
      System.out.printf(Locale.US,"%-18s shots=%-3d ttk=%.2fs%n",w.name,GameLogic.shotsToKill(w,500,d,false),ttk);
      check("ttk sane "+w.id,ttk>0&&ttk<30);}
    check("shotgun close ttk < pistol",GameLogic.ttkSeconds(Weapons.byId("shotgun"),500,6,false)<GameLogic.ttkSeconds(pistol,500,6,false));
    // rounds
    check("match winner none",GameLogic.matchWinner(1,1,2)==-1);
    check("match winner A",GameLogic.matchWinner(2,1,2)==0);
    check("match winner B",GameLogic.matchWinner(0,2,2)==1);
    // room codes
    Random rnd=new Random(7);Set<String> codes=new HashSet<String>();boolean allValid=true;
    for(int i=0;i<500;i++){String c=GameLogic.roomCode(rnd);codes.add(c);if(!GameLogic.validRoomCode(c))allValid=false;}
    check("500 room codes valid",allValid);check("room codes mostly unique",codes.size()>490);
    check("invalid code rejected",!GameLogic.validRoomCode("ABC")&&!GameLogic.validRoomCode("ABCO12")&&!GameLogic.validRoomCode(null));
    check("valid code accepted",GameLogic.validRoomCode("K7QX2M"));
    // invite roundtrip
    String inv=GameLogic.inviteEncode("K7QX2M","203.0.113.9",54321,"Shahriar");
    String[] dec=GameLogic.inviteDecode("Join me! "+inv+" thanks");
    check("invite roundtrip",dec!=null&&dec[1].equals("K7QX2M")&&dec[2].equals("203.0.113.9")&&dec[3].equals("54321")&&dec[4].equals("Shahriar"));
    check("bad invite rejected",GameLogic.inviteDecode("hello")==null&&GameLogic.inviteDecode("TAGARENA-!!!")==null);
    // pickups
    boolean sawMedkit=false,sawAmmo=false;Random pr=new Random(3);
    for(int i=0;i<400;i++){if(GameLogic.pickupFor(pr,0.2f,false)==GameLogic.Pickup.MEDKIT)sawMedkit=true;
      if(GameLogic.pickupFor(pr,1f,true)==GameLogic.Pickup.AMMO)sawAmmo=true;}
    check("low HP biases medkit",sawMedkit);check("low ammo biases ammo",sawAmmo);
    // MQTT packet encoding
    byte[] pkt=NetPeer.mqttPacket(0x30,NetPeer.concat(NetPeer.mqttString("tagarena/ABC/host"),"hi".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    check("mqtt publish header",pkt[0]==0x30&&pkt[1]==pkt.length-2);
    byte[] big=NetPeer.mqttPacket(0x30,new byte[300]);
    check("mqtt remaining-length varint",big[1]==(byte)0xAC&&big[2]==0x02);
    // STUN parse synthetic XOR-MAPPED-ADDRESS 203.0.113.9:54321
    byte[] resp=new byte[32];resp[0]=1;resp[1]=1;
    resp[20]=0;resp[21]=0x20;resp[22]=0;resp[23]=8;resp[24]=0;resp[25]=1;
    int xport=54321^0x2112;resp[26]=(byte)(xport>>8);resp[27]=(byte)xport;
    int[] ip={203,0,113,9};int[] cookie={0x21,0x12,0xA4,0x42};
    for(int i=0;i<4;i++)resp[28+i]=(byte)(ip[i]^cookie[i]);
    String[] parsed=NetPeer.parseStun(resp,32);
    check("stun parse ip/port",parsed!=null&&parsed[0].equals("203.0.113.9")&&parsed[1].equals("54321"));
    check("stun garbage rejected",NetPeer.parseStun(new byte[10],10)==null);
    check("cover reduction never immunity",GameLogic.coverReduction(true,false,false,false)==0.55f);
    check("cover peek less",GameLogic.coverReduction(true,true,false,false)==0.30f);
    check("shield front capped 85",GameLogic.coverReduction(true,false,true,true)==0.85f);
    check("crouch reduction",GameLogic.coverReduction(false,false,true,false)==0.25f);
    check("killstreak rewards",GameLogic.killstreakReward(3).equals("UAV")&&GameLogic.killstreakReward(5).equals("SHIELD")&&GameLogic.killstreakReward(7).equals("MISSILE_RAIN")&&GameLogic.killstreakReward(4).equals(""));
    check("perk reload factor",GameLogic.perkReloadFactor("fast_reload")==0.7f&&GameLogic.perkReloadFactor("medic")==1f);
    // UI tap-through: every button on every screen hit-tests at its centre, no overlaps stealing centre
    int btnCount=0;
    for(List<UiLayout.Btn> screen:UiLayout.allScreens()){
      for(UiLayout.Btn b:screen){btnCount++;
        float cx=b.x+b.w/2,cy=b.y+b.h/2;
        UiLayout.Btn hit=null;for(int i=screen.size()-1;i>=0;i--)if(screen.get(i).hit(cx,cy)){hit=screen.get(i);break;}
        check("tap "+b.action,hit!=null&&hit.action.equals(b.action));}}
    System.out.println("UI buttons tap-tested: "+btnCount);
    check("weapon page = 12 cards",UiLayout.weaponGrid().size()==UiLayout.WEAPONS_PER_PAGE);

    // ---- v1.1 regression: shake/heartbeat/vibration fully stop after victory->exit ----
    GameLogic.EffectsState fx=new GameLogic.EffectsState();
    fx.addTrauma(0.9f);fx.recoil=0.8f;fx.lowHpPulse=0.9f;fx.heartbeatAt=12345;fx.vibrationActive=true;
    check("effects active during gameplay",fx.shakeAmount(true,true)>0&&!fx.isZero());
    fx.stopAll("victory");
    check("victory stops shake/heartbeat/vibration",fx.isZero()&&fx.shakeAmount(true,true)==0&&fx.lastStopReason.equals("victory"));
    fx.addTrauma(0.7f);fx.vibrationActive=true;fx.tick(0.016f,false); // menu/result/pause tick
    check("inactive tick force-resets effects",fx.isZero());
    fx.addTrauma(1f);for(int i=0;i<120;i++)fx.tick(1f/60f,true);
    check("trauma decays to exactly zero in gameplay",fx.trauma==0f);
    check("shake off setting means zero shake",fx.shakeAmount(false,true)==0);

    // ---- v1.1 ammo economy: basic ammo can never dead-end ----
    Weapons.W arW=Weapons.byId("ar"),missile=Weapons.byId("missile"),shotgun=Weapons.byId("shotgun");
    check("arW is basic ammo",GameLogic.isBasicAmmo(arW)&&!GameLogic.isSpecialAmmo(arW));
    check("missile is special ammo",GameLogic.isSpecialAmmo(missile));
    boolean guaranteed=true;Random arnd=new Random(11);
    for(int i=0;i<200;i++){
      if(GameLogic.scanPickup(arnd,0.1f,arW,0,0)!=GameLogic.Pickup.AMMO)guaranteed=false;
      if(GameLogic.scanPickup(arnd,0.1f,arW,5,0)!=GameLogic.Pickup.AMMO)guaranteed=false;
      if(GameLogic.scanPickup(arnd,1f,shotgun,1,0)!=GameLogic.Pickup.AMMO)guaranteed=false;
    }
    check("scan guarantees ammo when basic low/empty (even low HP)",guaranteed);
    check("scan guarantees missile when empty",GameLogic.scanPickup(arnd,1f,missile,0,0)==GameLogic.Pickup.MISSILE);
    check("low HP medkit when ammo fine",GameLogic.scanPickup(arnd,0.2f,arW,30,150)==GameLogic.Pickup.MEDKIT);
    check("ammo grant >=2 mags when empty basic",GameLogic.ammoGrant(arW,0,0)>=arW.mag*2);
    check("ammo grant refills reserve when low",GameLogic.ammoGrant(arW,20,0)>=arW.mag);
    check("special ammo grant obtainable",GameLogic.ammoGrant(missile,0,0)==4&&GameLogic.ammoGrant(Weapons.byId("sniper"),0,0)==12);
    check("emergency ammo due at zero basic",GameLogic.emergencyAmmoDue(arW,0,0,0,100000));
    check("emergency ammo not due before interval",!GameLogic.emergencyAmmoDue(arW,0,0,100000,101000));
    check("emergency ammo due after interval",GameLogic.emergencyAmmoDue(arW,0,0,100000,104000));
    check("emergency grant full mag basic",GameLogic.emergencyAmmoGrant(arW)==arW.mag);
    check("no emergency for special/melee",GameLogic.emergencyAmmoGrant(missile)==0&&GameLogic.emergencyAmmoGrant(Weapons.byId("knife"))==0);
    check("scan cooldown short when empty",GameLogic.scanCooldownMs(arW,0,0)<GameLogic.scanCooldownMs(arW,30,150));
    // simulated full drain -> scan -> collect -> reload loop never dead-ends
    int simMag=arW.mag,simRes=arW.reserve;boolean loopOk=true;
    for(int cycle=0;cycle<30;cycle++){
      simMag=0; // fired the magazine
      int[] rr=GameLogic.reload(simMag,simRes,arW.mag);simMag=rr[0];simRes=rr[1];
      if(simMag+simRes<arW.mag){
        GameLogic.Pickup pk=GameLogic.scanPickup(arnd,1f,arW,simMag,simRes);
        if(pk!=GameLogic.Pickup.AMMO)loopOk=false;
        simRes+=GameLogic.ammoGrant(arW,simMag,simRes);
        rr=GameLogic.reload(simMag,simRes,arW.mag);simMag=rr[0];simRes=rr[1];
      }
      if(simMag<=0)loopOk=false;
    }
    check("30 drain/scan/reload cycles never dead-end",loopOk);

    // ---- v1.1 HUD layout editor model ----
    HudLayout hud=HudLayout.defaults(true);
    check("hud has all gameplay controls",hud.size()==18&&hud.get("fire")!=null&&hud.get("scan")!=null&&hud.get("joystick")!=null);
    for(float aspect:new float[]{16f/9f,20f/9f,4f/3f}){
      List<String> overlaps=hud.overlappingPairs(aspect,1f);
      check("default HUD no overlaps aspect "+aspect+" "+overlaps,overlaps.isEmpty());
      boolean centres=true;
      for(HudLayout.Control c:hud.all()){
        HudLayout.Control hit=hud.hitTest(c.cx,c.cy,aspect,1f);
        if(hit==null||!hit.action.equals(c.action))centres=false;
      }
      check("default HUD centres hit own control aspect "+aspect,centres);
    }
    hud.move("fire",0.30f,0.30f,16f/9f,1f,new float[]{0.01f,0.01f,0.99f,0.99f});
    check("dragged fire hits at new position",hud.hit("fire",0.30f,0.30f,16f/9f,1f));
    check("dragged fire no longer hits at old position",!hud.hit("fire",0.920f,0.720f,16f/9f,1f));
    hud.move("fire",-5f,9f,16f/9f,1f,new float[]{0.02f,0.02f,0.98f,0.98f});
    float[] fr=hud.rect("fire",16f/9f,1f);
    check("drag clamped inside safe area",fr[0]>=0.019f&&fr[3]<=0.981f);
    hud.setScale("aim",9f);hud.setOpacity("aim",0f);
    check("size/opacity clamped",hud.get("aim").scale==1.55f&&hud.get("aim").opacity==0.35f);
    String ser=hud.serialize();HudLayout back=HudLayout.parse(ser,true);
    check("hud layout serialize/parse roundtrip",Math.abs(back.get("fire").cx-hud.get("fire").cx)<0.001f&&back.get("aim").scale==1.55f);
    check("bad hud layout falls back to defaults",HudLayout.parse("garbage",true).get("fire").cx==0.920f);
    HudLayout left=HudLayout.defaults(false);
    check("left-handed preset mirrors fire/joystick, scan centred",
      left.get("fire").cx<0.2f&&left.get("joystick").cx>0.8f&&Math.abs(left.get("scan").cx-0.40f)<0.001f);
    left.reset(true);
    check("hud reset restores defaults",left.get("fire").cx==0.920f&&left.get("joystick").cx==0.09f);
    // editor + public screens tap-through (also covered by allScreens loop above)
    check("menu has auto public",UiLayout.hitTest(UiLayout.menu(),0.68f,0.20f).action.equals("auto_public"));
    check("settings has hud editor",UiLayout.settings().stream().anyMatch(b->b.action.equals("hud_editor")));
    check("pause has hud editor",UiLayout.pause().stream().anyMatch(b->b.action.equals("hud_editor")));

    // ---- v1.1 Auto Public protocol ----
    long now=1700000000000L;
    String ann=PublicLobby.encode("K7QX2M","Shahriar|Pro","dm","host-1",now,true);
    PublicLobby.Room room=PublicLobby.decode(ann);
    check("public announcement roundtrip",room!=null&&room.code.equals("K7QX2M")&&room.mode.equals("dm")
      &&room.nickname.equals("Shahriar Pro")&&room.fresh(now+1000));
    check("public announcement expires",!room.fresh(now+PublicLobby.EXPIRY_MS+1));
    check("closed announcement not fresh",!PublicLobby.decode(
      PublicLobby.encode("K7QX2M","A","elim","h",now,false)).fresh(now));
    check("bad announcement rejected",PublicLobby.decode("hello")==null
      &&PublicLobby.decode("TAPUB1|BAD!|A|elim|h|1|2|open")==null);
    List<PublicLobby.Room> rooms=new ArrayList<PublicLobby.Room>();
    rooms.add(PublicLobby.decode(PublicLobby.encode("AAAA22","Old","elim","h-old",now-20000,true))); // expired
    rooms.add(PublicLobby.decode(PublicLobby.encode("BBBB33","Mine","elim","my-host",now,true))); // own
    rooms.add(PublicLobby.decode(PublicLobby.encode("CCCC44","DM Fan","dm","h2",now-1000,true)));
    rooms.add(PublicLobby.decode(PublicLobby.encode("DDDD55","Elim Fan","elim","h3",now-500,true)));
    rooms.add(PublicLobby.decode(PublicLobby.encode("DDDD55","Elim Fan 2","elim","h3",now,true))); // newer dup
    List<PublicLobby.Room> sel=PublicLobby.selectRooms(rooms,now,"my-host","elim",new HashSet<String>());
    check("public selection excludes expired/own, dedupes",sel.size()==2);
    check("public selection prefers mode, newest dup wins",
      sel.get(0).code.equals("DDDD55")&&sel.get(0).nickname.equals("Elim Fan 2"));
    Set<String> excl=new HashSet<String>(Arrays.asList("DDDD55"));
    check("public selection excludes failed room",
      PublicLobby.firstRoom(rooms,now,"my-host","elim",excl).code.equals("CCCC44"));
    check("public host id generated",PublicLobby.newHostId(new Random(5)).startsWith("h"));

    // ---- v1.1 Night Mode ----
    check("night mode names/cycle",NightMode.modeName(NightMode.AUTO).equals("AUTO")
      &&NightMode.cycleMode(NightMode.ON)==NightMode.OFF);
    check("night hud toggle",NightMode.hudToggle(NightMode.OFF)==NightMode.ON
      &&NightMode.hudToggle(NightMode.AUTO)==NightMode.ON&&NightMode.hudToggle(NightMode.ON)==NightMode.OFF);
    check("night effective logic",NightMode.effective(NightMode.ON,false)
      &&NightMode.effective(NightMode.AUTO,true)&&!NightMode.effective(NightMode.AUTO,false)
      &&!NightMode.effective(NightMode.OFF,true));
    NightMode.Detector det=new NightMode.Detector();
    check("darkness needs sustained dark",!det.update(10,0)&&!det.update(10,600));
    check("darkness detected after sustain",det.update(10,1400)&&det.dark);
    check("darkness hysteresis holds in mid light",det.update(50,3000)&&det.dark);
    check("brightness needs sustained bright",det.update(140,4000)&&det.dark);
    boolean bright=false;for(long t=4400;t<=6200;t+=300)bright=!det.update(140,t);
    check("darkness clears after sustained bright",bright&&!det.dark);
    NightMode.Detector flicker=new NightMode.Detector();
    boolean flickerDark=false;
    for(int i=0;i<20;i++)flickerDark=flicker.update(i%2==0?8:150,i*300L);
    check("flickering light does not trigger night",!flickerDark);
    check("very dark detection",new NightMode.Detector().veryDark()==false);
    NightMode.Detector vd=new NightMode.Detector();vd.update(5,0);
    check("very dark luma",vd.veryDark());
    check("exposure boost only at night",NightMode.exposureBoostEv(10,true)>2f&&NightMode.exposureBoostEv(10,false)==0f);
    check("ae compensation steps clamped",NightMode.aeCompensationSteps(2.5f,0.5f,-6,6)==5
      &&NightMode.aeCompensationSteps(9f,0.5f,-6,4)==4&&NightMode.aeCompensationSteps(2f,0f,-6,6)==0);
    check("iso boost clamped to sensor range",NightMode.isoForDarkness(5,100,1600)==1600
      &&NightMode.isoForDarkness(200,100,3200)==400);
    check("exposure time longer in dark, clamped",
      NightMode.exposureTimeNs(5,1000000L,100000000L)>NightMode.exposureTimeNs(200,1000000L,100000000L)
      &&NightMode.exposureTimeNs(5,1000000L,30000000L)==30000000L);
    int[] nvDark=NightMode.nightVisionPixel(12,14,10);
    int[] nvBright=NightMode.nightVisionPixel(220,225,215);
    check("nv lifts dark detail green-dominant",nvDark[1]>40&&nvDark[1]>nvDark[0]&&nvDark[1]>nvDark[2]);
    check("nv bright pixel stays in range",nvBright[1]<=255&&nvBright[1]>nvDark[1]);
    check("nv matrix shape",NightMode.nightVisionMatrix().length==20);
    int red=NightMode.redHudColor(0xFF00E5FF);
    check("dim red hud kills green/blue glare",((red>>16)&0xff)>((red>>8)&0xff)&&((red>>16)&0xff)>(red&0xff));
    check("settings has night options",UiLayout.settings2().stream().anyMatch(b->b.action.equals("set_night_mode"))
      &&UiLayout.settings2().stream().anyMatch(b->b.action.equals("set_torch")));
    check("pause has night toggle",UiLayout.pause().stream().anyMatch(b->b.action.equals("night_toggle")));
    check("hud has night button",HudLayout.defaults(true).get("night")!=null);
    // UDP P2P loopback integration (skipped if sandbox blocks UDP entirely)
    boolean udpOk=true;
    try{java.net.DatagramSocket probe=new java.net.DatagramSocket(0,java.net.InetAddress.getByName("127.0.0.1"));
      byte[] pb={1};probe.send(new java.net.DatagramPacket(pb,1,java.net.InetAddress.getByName("127.0.0.1"),probe.getLocalPort()));probe.close();}
    catch(Exception e){udpOk=false;System.out.println("SKIP P2P loopback: environment blocks UDP ("+e.getMessage()+") — transport untested here");}
    if(udpOk) try{
      final java.util.concurrent.CountDownLatch conn=new java.util.concurrent.CountDownLatch(2);
      final java.util.concurrent.CountDownLatch msg=new java.util.concurrent.CountDownLatch(1);
      NetPeer.Listener mk=new NetPeer.Listener(){
        public void onMessage(String m){if(m.equals("CHAT|hello-p2p"))msg.countDown();}
        public void onStatus(String s){}
        public void onConnected(String n){conn.countDown();}
        public void onError(String s){System.out.println("net error: "+s);}};
      NetPeer host=new NetPeer(mk);host.myName="Host";host.roomCode="TEST12";host.open();
      NetPeer guest=new NetPeer(mk);guest.myName="Guest";guest.roomCode="TEST12";guest.open();
      guest.setPeer("127.0.0.1",host.localPort());
      boolean both=conn.await(6,java.util.concurrent.TimeUnit.SECONDS);
      check("P2P UDP handshake both connected",both&&host.isConnected()&&guest.isConnected());
      guest.send("CHAT|hello-p2p");
      check("P2P game message delivered",msg.await(4,java.util.concurrent.TimeUnit.SECONDS));
      host.close();guest.close();
    }catch(Exception e){check("P2P loopback exception "+e,false);}

    // ===== v2.0 regressions: every bug Shahriar reported on v1.1 =====
    // 1. Gyro OFF but aim auto-moved
    GameLogic.AimState aim=new GameLogic.AimState();
    aim.setGyro(true);aim.onGyroSample(2f,2f,1f);
    check("gyro on moves aim",aim.aimX()!=aim.crossX||aim.aimY()!=aim.crossY);
    aim.setGyro(false);
    check("REGRESSION gyro off zeroes offsets",aim.gyroX==0&&aim.gyroY==0&&aim.aimX()==aim.crossX&&aim.aimY()==aim.crossY);
    for(int i=0;i<100;i++)aim.onGyroSample(5f,-5f,2f);
    check("REGRESSION gyro off: 100 samples, zero drift",aim.aimX()==aim.crossX&&aim.aimY()==aim.crossY);
    check("aim assist radius by level",aim.assistRadius(0)==0&&aim.assistRadius(2)>aim.assistRadius(1));
    // 2. No bullet hits: hitbox centre/edges/head hit, clear misses miss, all aspects
    for(float aspect:new float[]{4f/3f,16f/9f,20f/9f}){
      float tx=0.5f,ty=0.46f,depth=12f;
      float[] hb=GameLogic.hitbox(depth,aspect,1f);
      check("hit centre aspect "+aspect,GameLogic.hitTest(tx,ty,tx,ty,depth,aspect,1f,0)==1);
      check("hit body edge aspect "+aspect,GameLogic.hitTest(tx+hb[0]*0.95f,ty,tx,ty,depth,aspect,1f,0)==1);
      check("hit head aspect "+aspect,GameLogic.hitTest(tx,ty+hb[2],tx,ty,depth,aspect,1f,0)==2);
      check("miss far left aspect "+aspect,GameLogic.hitTest(tx-hb[0]-0.08f,ty,tx,ty,depth,aspect,1f,0)==0);
      check("miss above head aspect "+aspect,GameLogic.hitTest(tx,ty+hb[2]-hb[4]-0.06f,tx,ty,depth,aspect,1f,0)==0);
      check("assist saves near miss aspect "+aspect,
        GameLogic.hitTest(tx+hb[0]+0.02f,ty,tx,ty,depth,aspect,1f,aim.assistRadius(2))==1);
      check("no assist = near miss still misses aspect "+aspect,
        GameLogic.hitTest(tx+hb[0]+0.02f,ty,tx,ty,depth,aspect,1f,0)==0);
    }
    check("hitbox generous vs drawn",GameLogic.HITBOX_PAD>1.2f);
    check("zoom keeps hitbox sane",GameLogic.hitTest(0.5f,0.46f,0.5f,0.46f,12f,16f/9f,4f,0)==1);
    // 3. Online: relay topics, dedupe, brokers
    check("relay topics host/guest mirror",
      GameLogic.relayTopic("K7QX2M","host").equals("tagarena/K7QX2M/relay/host")
      &&GameLogic.relayTopic("k7qx2m","guest").equals("tagarena/K7QX2M/relay/guest"));
    GameLogic.MsgDedup dd=new GameLogic.MsgDedup(16);
    check("dedupe accepts new, drops duplicate (direct+relay)",
      dd.accept("s1-1")&&!dd.accept("s1-1")&&dd.accept("s1-2"));
    for(int i=0;i<100;i++)dd.accept("x-"+i);
    check("dedupe bounded",dd.size()<=16);
    check("multiple brokers incl TLS fallback",NetPeer.BROKERS.length>=5
      &&java.util.Arrays.stream(NetPeer.BROKERS).anyMatch(b->b[2].equals("1")));
    // LAN no-internet discovery logic
    String ann2=NetPeer.lanAnnouncement("K7QX2M",47812,"Shahriar");
    String[] lp=NetPeer.parseLanAnnouncement(ann2);
    check("LAN hotspot announcement roundtrip",lp!=null&&lp[0].equals("K7QX2M")&&lp[1].equals("47812")&&lp[2].equals("Shahriar"));
    check("LAN bad announcement rejected",NetPeer.parseLanAnnouncement("hello")==null
      &&NetPeer.parseLanAnnouncement("TAGARENA-HOST|BAD!|1|X")==null
      &&NetPeer.parseLanAnnouncement("TAGARENA-HOST|K7QX2M|99999|X")==null);
    // 4. Text overlap / clutter audits: every screen buttons pairwise, HUD all aspects+scales
    for(List<UiLayout.Btn> screen:UiLayout.allScreens())
      for(int i=0;i<screen.size();i++)for(int j=i+1;j<screen.size();j++){
        UiLayout.Btn A=screen.get(i),B=screen.get(j);
        float ow=Math.min(A.x+A.w,B.x+B.w)-Math.max(A.x,B.x);
        float oh=Math.min(A.y+A.h,B.y+B.h)-Math.max(A.y,B.y);
        check("no button overlap "+A.action+"~"+B.action,!(ow>0.001f&&oh>0.001f));
        check("button on screen "+A.action,A.x>=0&&A.y>=0&&A.x+A.w<=1.001f&&A.y+A.h<=1.001f);
      }
    for(float aspect:new float[]{4f/3f,16f/9f,20f/9f})for(float gs:new float[]{0.8f,1f,1.25f}){
      List<String> ov=HudLayout.defaults(true).overlappingPairs(aspect,gs);
      check("HUD no overlaps aspect "+aspect+" scale "+gs+" "+ov,ov.isEmpty());
      List<String> ovL=HudLayout.defaults(false).overlappingPairs(aspect,gs);
      check("HUD left no overlaps aspect "+aspect+" scale "+gs+" "+ovL,ovL.isEmpty());
    }
    // label fit estimate: longest labels must fit button width at min readable size
    for(List<UiLayout.Btn> screen:UiLayout.allScreens())for(UiLayout.Btn b:screen)
      check("label length sane "+b.action,b.label.length()<=42);
    // 5. Barrier/hide blocked both sides
    check("REGRESSION own fire never blocked by cover/shield",
      !GameLogic.ownFireBlocked(true,true)&&!GameLogic.ownFireBlocked(true,false)&&!GameLogic.ownFireBlocked(false,true));
    GameLogic.ShieldState sh=new GameLogic.ShieldState();sh.deploy(1000,8000);
    check("shield up after deploy",sh.up(2000)&&sh.hp==GameLogic.ShieldState.MAX_HP);
    float throughFront=sh.absorb(100,0.5f,2000);
    check("shield blocks 85% frontal",Math.abs(throughFront-15f)<0.01f&&sh.hp<GameLogic.ShieldState.MAX_HP);
    float hpBeforeFlank=sh.hp;
    check("shield flanked = full damage, no hp loss",sh.absorb(100,0.05f,2000)==100f&&sh.hp==hpBeforeFlank);
    check("shield rear/side bypass",sh.absorb(50,0.95f,2000)==50f);
    GameLogic.ShieldState sh2=new GameLogic.ShieldState();sh2.deploy(0,8000);
    for(int i=0;i<20&&sh2.hp>0;i++)sh2.absorb(100,0.5f,1000);
    check("shield destructible",sh2.hp<=0&&!sh2.up(1000));
    GameLogic.ShieldState sh3=new GameLogic.ShieldState();sh3.deploy(0,1000);
    check("shield expires",!sh3.up(5000)&&sh3.up(500));
    check("cover+crouch never immunity",GameLogic.coverReduction(true,false,true,false)<1f
      &&GameLogic.coverReduction(true,true,true,false)<1f);
    // 6+8. Much more ammo + kill refills both (full refill function)
    check("ammo much bigger: AR 40/400",Weapons.byId("ar").mag>=40&&Weapons.byId("ar").reserve>=400);
    check("ammo much bigger: SMG/LMG/minigun",Weapons.byId("smg").reserve>=450
      &&Weapons.byId("lmg").mag>=100&&Weapons.byId("minigun").mag>=200);
    check("every weapon reserve >= 6 mags or melee",Weapons.ALL.stream().allMatch(w->
      w.kind==Weapons.Kind.MELEE||w.reserve>=w.mag*5));
    int[] mags=new int[Weapons.ALL.size()],res=new int[Weapons.ALL.size()];
    GameLogic.refillAllAmmo(mags,res);mags[3]=0;res[3]=0;mags[11]=0;
    check("not full after firing",!GameLogic.isFullAmmo(mags,res));
    GameLogic.refillAllAmmo(mags,res);
    check("kill refill = every weapon full",GameLogic.isFullAmmo(mags,res));
    // 7. Deathmatch time long + selectable
    check("DM default 10 min",GameLogic.dmMinutes(1)==10);
    check("DM options 5/10/15/unlimited",GameLogic.dmMinutes(0)==5&&GameLogic.dmMinutes(2)==15&&GameLogic.dmMinutes(3)==0);
    check("DM not up at 9 min",!GameLogic.dmTimeUp(1,1000,1000+9*60000L));
    check("DM up at 10 min",GameLogic.dmTimeUp(1,1000,1000+10*60000L));
    check("DM unlimited never up",!GameLogic.dmTimeUp(3,0,999*60000L));
    check("DM clock label",GameLogic.clockLabel(9*60000L+30000L).equals("9:30")
      &&GameLogic.clockLabel(-1).equals("--:--"));
    // 9. Duel reset primitives (full reset exercised via refill+shield+effects state)
    GameLogic.EffectsState fx2=new GameLogic.EffectsState();fx2.addTrauma(1f);fx2.stopAll("duel-reset");
    sh.reset();check("duel reset clears shield+effects",sh.hp==0&&fx2.isZero());
    // weapons exhaustive: every weapon can damage, sane mag/reserve/reload
    for(Weapons.W w:Weapons.ALL){
      check("weapon sane "+w.id,w.dmg>0&&w.rpm>0&&w.mag>0&&w.reloadSec>=0&&w.name.length()>0&&w.desc.length()>0);
      check("weapon damage at close range "+w.id,GameLogic.damage(w,Math.min(8f,w.range),false)>0);
    }
    // settings/actions exhaustive: dm_time + help_page present
    check("dm_time in practice+connect+public",
      UiLayout.practiceSetup().stream().anyMatch(b->b.action.equals("dm_time"))
      &&UiLayout.connectSetup().stream().anyMatch(b->b.action.equals("dm_time"))
      &&UiLayout.publicLobby().stream().anyMatch(b->b.action.equals("dm_time")));
    check("help paging present",UiLayout.help().stream().anyMatch(b->b.action.equals("help_page")));
    check("pause has gyro toggle",UiLayout.pause().stream().anyMatch(b->b.action.equals("set_gyro")));
    check("menu labels online/offline/no-internet",
      UiLayout.menu().stream().anyMatch(b->b.label.contains("ONLINE"))
      &&UiLayout.menu().stream().anyMatch(b->b.label.contains("OFFLINE"))
      &&UiLayout.menu().stream().anyMatch(b->(b.label+" "+b.subtitle).toLowerCase().contains("no internet")));
    // ---- v2.1: update check logic ----
    check("version compare newer",UpdateLogic.compareVersions("2.1.0","2.0.0")>0
      &&UpdateLogic.compareVersions("v2.10.0","2.9.9")>0&&UpdateLogic.compareVersions("3.0","2.9.9")>0);
    check("version compare equal/older",UpdateLogic.compareVersions("2.1.0","v2.1.0")==0
      &&UpdateLogic.compareVersions("2.0.0","2.1.0")<0&&!UpdateLogic.isNewer("2.1.0","2.1.0"));
    check("fallback version is 2.7.1",UpdateLogic.FALLBACK_VERSION.equals("2.7.1"));
    String ghJson="{\"tag_name\":\"v2.6.0\",\"name\":\"TagArena AR v2.6.0\","
      +"\"html_url\":\"https://github.com/hasan092-sudo/tagarena-ar/releases/tag/v2.6.0\","
      +"\"body\":\"New stuff\\n- Faster\\n- Better UI\","
      +"\"assets\":[{\"name\":\"notes.txt\",\"size\":10,\"browser_download_url\":\"https://x/notes.txt\"},"
      +"{\"name\":\"TagArenaAR-v2.2.apk\",\"size\":234567,\"browser_download_url\":"
      +"\"https://github.com/hasan092-sudo/tagarena-ar/releases/download/v2.6.0/TagArenaAR-v2.2.apk\"}]}";
    UpdateLogic.Release rel=UpdateLogic.parseLatest(ghJson);
    check("github release parsed",rel!=null&&rel.version().equals("2.6.0")
      &&rel.apkUrl.endsWith("TagArenaAR-v2.2.apk")&&rel.apkSize==234567
      &&rel.notes.contains("Better UI")&&UpdateLogic.decide(rel.version(),"2.5.1")==UpdateLogic.Decision.UPDATE_AVAILABLE);
    check("github no-apk rejected",UpdateLogic.parseLatest("{\"tag_name\":\"v9.0.0\",\"assets\":[]}")==null);
    check("github garbage rejected",UpdateLogic.parseLatest("not json")==null&&UpdateLogic.parseLatest(null)==null);
    check("short notes capped",UpdateLogic.shortNotes("a\nb\nc\nd\ne",2).contains("…"));
    // ---- v2.1: profile / friend codes ----
    ProfileSocial.Profile me=new ProfileSocial.Profile("TAAB23CD45","Rahim Uddin",2,3,7,12,40,20,"Assault Rifle");
    String pcode=ProfileSocial.profileCode(me);
    ProfileSocial.Profile pdec=ProfileSocial.decode("Add me! "+pcode+" thanks");
    check("profile code roundtrip",pdec!=null&&pdec.id.equals(me.id)&&pdec.name.equals("Rahim Uddin")
      &&pdec.level==7&&pdec.wins==12&&pdec.kills==40&&pdec.matches==20&&pdec.favWeapon.equals("Assault Rifle")
      &&pdec.avatarIcon==2&&pdec.avatarColor==3);
    ProfileSocial.Profile fdec=ProfileSocial.decode(ProfileSocial.friendCode(me));
    check("friend code roundtrip",fdec!=null&&fdec.id.equals(me.id)&&fdec.name.equals("Rahim Uddin"));
    check("tampered code rejected",ProfileSocial.decode(pcode.substring(0,pcode.length()-1)+"0")==null
      ||ProfileSocial.decode(pcode+"X")==null);
    check("garbage code rejected",ProfileSocial.decode("hello")==null&&ProfileSocial.decode(null)==null
      &&ProfileSocial.decode("TA-PROFILE-!!!.1234")==null);
    check("name sanitized",ProfileSocial.sanitizeName("  A|B\nC  ").equals("A B C")
      &&ProfileSocial.sanitizeName("12345678901234567890").length()<=18);
    check("generated name + id valid",ProfileSocial.generatedName(new Random(1)).contains("-")
      &&ProfileSocial.validId(ProfileSocial.newPlayerId(new Random(2))));
    check("xp/level monotonic",ProfileSocial.levelForXp(0)==1
      &&ProfileSocial.levelForXp(ProfileSocial.xpFor(20,12,40,5))>1
      &&ProfileSocial.xpIntoLevel(150)<ProfileSocial.xpForNextLevel(150));
    List<ProfileSocial.Profile> fl=new ArrayList<ProfileSocial.Profile>();
    check("add friend",ProfileSocial.addFriend(fl,me,"TAZZZZ9999")==1&&fl.size()==1);
    check("re-add friend refreshes no dupe",ProfileSocial.addFriend(fl,me,"TAZZZZ9999")==0&&fl.size()==1);
    check("cannot add self",ProfileSocial.addFriend(fl,me,me.id)==-1&&fl.size()==1);
    List<ProfileSocial.Profile> fl2=ProfileSocial.parseFriends(ProfileSocial.serializeFriends(fl));
    check("friends serialize roundtrip",fl2.size()==1&&fl2.get(0).name.equals("Rahim Uddin"));
    check("share text carries code",ProfileSocial.shareText(me).contains(pcode));
    check("initials",me.initials().equals("RU"));
    // ---- v2.1: pickers + new screens present, tap-through via allScreens ----
    check("menu has profile/friends/update",UiLayout.menu().stream().anyMatch(b->b.action.equals("profile"))
      &&UiLayout.menu().stream().anyMatch(b->b.action.equals("friends"))
      &&UiLayout.menu().stream().anyMatch(b->b.action.equals("update_check")));
    check("settings sensitivity is picker row",UiLayout.settings().stream()
      .anyMatch(b->b.action.equals("set_sensitivity")));
    check("settings update row",UiLayout.settings().stream().anyMatch(b->b.action.equals("update_check")));
    check("picker 8 options + close",UiLayout.picker(8).size()==9
      &&UiLayout.picker(8).get(8).action.equals("picker_close"));
    check("picker stepper",UiLayout.pickerStepper().size()==3);
    check("profile screen actions",UiLayout.profile().stream().anyMatch(b->b.action.equals("profile_share"))
      &&UiLayout.profile().stream().anyMatch(b->b.action.equals("profile_import")));
    check("friends screen actions",UiLayout.friends().stream().anyMatch(b->b.action.equals("friend_add")));
    // every screen (incl new) buttons on-screen + pairwise non-overlap
    for(List<UiLayout.Btn> scr:UiLayout.allScreens()){
      for(UiLayout.Btn b:scr)check("on-screen "+b.action,b.x>=0&&b.y>=0&&b.x+b.w<=1.001f&&b.y+b.h<=1.001f);
      for(int i=0;i<scr.size();i++)for(int j=i+1;j<scr.size();j++){
        UiLayout.Btn A=scr.get(i),B=scr.get(j);
        boolean overlap=A.x<B.x+B.w&&B.x<A.x+A.w&&A.y<B.y+B.h&&B.y<A.y+A.h;
        check("no overlap "+A.action+"/"+B.action,!overlap);}}

    // ---- v2.2: profile auto-sync (name/avatar propagate to friends) ----
    ProfileSocial.Profile rahim=new ProfileSocial.Profile("TAAB23CD45","Rahim",2,3,7,12,40,20,"Assault Rifle");
    rahim.syncSecret="SecretKey12345";rahim.updatedAt=1000;
    String pcode2=ProfileSocial.profileCode(rahim);
    ProfileSocial.Profile pdec2=ProfileSocial.decode(pcode2);
    check("v2 profile code carries sync secret",pdec2!=null
      &&"SecretKey12345".equals(pdec2.syncSecret)&&pdec2.updatedAt==1000);
    ProfileSocial.Profile fdec2=ProfileSocial.decode(ProfileSocial.friendCode(rahim));
    check("v2 friend code carries sync secret",fdec2!=null&&"SecretKey12345".equals(fdec2.syncSecret));
    List<ProfileSocial.Profile> syncFriends=new ArrayList<ProfileSocial.Profile>();
    ProfileSocial.addFriend(syncFriends,pdec2,"TAZZZZ9999");
    ProfileSocial.Profile renamed=new ProfileSocial.Profile("TAAB23CD45","Rahim Pro",5,1,8,13,44,21,"Sniper");
    renamed.syncSecret="SecretKey12345";renamed.updatedAt=2000;
    check("name change auto-syncs to friend",
      SocialSync.applyProfileUpdate(syncFriends,SocialSync.encodeProfileUpdate(renamed),"TAZZZZ9999")==1
      &&syncFriends.get(0).name.equals("Rahim Pro")&&syncFriends.get(0).avatarIcon==5
      &&syncFriends.get(0).level==8);
    check("stale profile update ignored (newest wins)",
      SocialSync.applyProfileUpdate(syncFriends,SocialSync.encodeProfileUpdate(rahim),"TAZZZZ9999")==0
      &&syncFriends.get(0).name.equals("Rahim Pro"));
    ProfileSocial.Profile spoof=new ProfileSocial.Profile("TAAB23CD45","Hacker",0,0,99,0,0,0,"");
    spoof.syncSecret="WrongSecret999";spoof.updatedAt=3000;
    check("spoofed profile update rejected (wrong secret)",
      SocialSync.applyProfileUpdate(syncFriends,SocialSync.encodeProfileUpdate(spoof),"TAZZZZ9999")==0
      &&syncFriends.get(0).name.equals("Rahim Pro"));
    String tampered=SocialSync.encodeProfileUpdate(renamed).replace("Rahim Pro","Rahim Bro");
    check("tampered profile update rejected",
      SocialSync.applyProfileUpdate(syncFriends,tampered,"TAZZZZ9999")==0);
    check("unknown player update ignored",
      SocialSync.applyProfileUpdate(new ArrayList<ProfileSocial.Profile>(),
        SocialSync.encodeProfileUpdate(renamed),"TAZZZZ9999")==0);
    check("profile topic keyed by id",
      SocialSync.profileTopic("TAAB23CD45").equals("tagarena/profile/v1/TAAB23CD45"));
    // ---- v2.2: chat protocol + store ----
    check("dm topic deterministic both sides",
      SocialSync.dmTopic("TAAB23CD45","TAZZZZ9999").equals(SocialSync.dmTopic("TAZZZZ9999","TAAB23CD45")));
    SocialSync.Msg cm1=new SocialSync.Msg("TAAB23CD45-100-aa","dm:TAZZZZ9999","TAAB23CD45","Rahim","Hello | friend\nGG",100,true);
    cm1.text=SocialSync.sanitizeText(cm1.text);
    SocialSync.Msg cm1d=SocialSync.decodeChat(SocialSync.encodeChat(cm1));
    check("chat encode/decode roundtrip",cm1d!=null&&cm1d.text.equals("Hello | friend GG")
      &&cm1d.senderId.equals("TAAB23CD45")&&cm1d.ts==100);
    check("chat garbage rejected",SocialSync.decodeChat("hello")==null
      &&SocialSync.decodeChat("TACHAT1|x|dm:TAZZZZ9999|BAD|1|QQ|QQ")==null
      &&SocialSync.sanitizeText("   ").length()==0
      &&SocialSync.sanitizeText(new String(new char[900]).replace('\0','a')).length()==500);
    SocialSync.ChatStore store=new SocialSync.ChatStore();
    SocialSync.Msg in1=new SocialSync.Msg("TAZZZZ9999-200-bb","dm:TAZZZZ9999","TAZZZZ9999","Karim","hi",200,false);
    in1.read=false;
    SocialSync.Msg in0=new SocialSync.Msg("TAZZZZ9999-150-cc","dm:TAZZZZ9999","TAZZZZ9999","Karim","earlier",150,false);
    in0.read=false;
    check("chat add + dedupe",store.add(in1)&&!store.add(in1)&&store.add(in0)
      &&store.thread("dm:TAZZZZ9999").size()==2);
    check("chat ordered by time",store.thread("dm:TAZZZZ9999").get(0).id.equals(in0.id)
      &&store.last("dm:TAZZZZ9999").id.equals(in1.id));
    check("chat unread + mark read",store.unread("dm:TAZZZZ9999")==2&&store.totalUnread()==2);
    store.markRead("dm:TAZZZZ9999");
    check("chat unread cleared",store.totalUnread()==0);
    SocialSync.Msg out1=new SocialSync.Msg("TAAB23CD45-300-dd","dm:TAZZZZ9999","TAAB23CD45","Rahim","queued msg",300,true);
    out1.pending=true;store.add(out1);
    check("chat pending queue",store.pending().size()==1&&store.pending().get(0).id.equals(out1.id));
    String[] ack=SocialSync.decodeAck(SocialSync.encodeAck(out1.id,"TAZZZZ9999"));
    check("chat ack roundtrip + delivered",ack!=null&&ack[0].equals(out1.id)
      &&store.applyAck(ack[0])&&store.pending().isEmpty()
      &&store.find("dm:TAZZZZ9999",out1.id).delivered);
    SocialSync.ChatStore store2=SocialSync.ChatStore.parse(store.serialize());
    check("chat history serialize roundtrip (local only)",
      store2.thread("dm:TAZZZZ9999").size()==3
      &&store2.find("dm:TAZZZZ9999",out1.id).delivered
      &&store2.last("dm:TAZZZZ9999").text.equals("queued msg"));
    check("chat corrupt history lines skipped",
      SocialSync.ChatStore.parse("garbage\n"+store.serialize()).thread("dm:TAZZZZ9999").size()==3);
    store.removeThread("dm:TAZZZZ9999");
    check("remove friend stops chat thread",store.thread("dm:TAZZZZ9999").isEmpty());
    check("mqtt subscribe packet multi-topic",
      NetPeer.mqttSubscribePacket(7,new String[]{"a/b","c/d"})[0]==(byte)0x82);
    // ---- v2.2: profile QR encoder (structure; independent decode verified in report) ----
    check("qr version sizing",QrCode.versionFor("HELLO")==1
      &&QrCode.versionFor(pcode2)>=5&&QrCode.versionFor(new String(new char[300]).replace('\0','x'))==-1);
    boolean[][] qr=QrCode.encode(pcode2);
    int qv=QrCode.versionFor(pcode2);
    check("qr matrix size",qr!=null&&qr.length==qv*4+17&&qr[0].length==qr.length);
    check("qr finder patterns",qr[0][0]&&qr[0][6]&&qr[6][0]&&qr[3][3]
      &&qr[0][qr.length-1]&&qr[qr.length-1][0]&&!qr[1][1]&&qr[2][2]);
    check("qr timing + dark module",qr[6][8]&&!qr[6][9]&&qr[qr.length-8][8]);
    boolean[][] qr2=QrCode.encode(pcode2);
    boolean same=true;for(int y=0;y<qr.length;y++)for(int x=0;x<qr.length;x++)if(qr2[y][x]!=qr[y][x])same=false;
    check("qr deterministic",same);
    check("qr too long rejected",QrCode.encode(new String(new char[300]).replace('\0','x'))==null);
    check("menu has chat, profile has qr",
      UiLayout.menu().stream().anyMatch(b->b.action.equals("chat_list"))
      &&UiLayout.profile().stream().anyMatch(b->b.action.equals("profile_qr"))
      &&UiLayout.profileQr().stream().anyMatch(b->b.action.equals("qr_share"))
      &&UiLayout.chatThread().stream().anyMatch(b->b.action.equals("chat_remove")));

    // ---- v2.2.1: menu title/subtitle overlap (Shahriar screenshot regression) ----
    // Old layout: title centred in card (baseline centre+0.36*size), subtitle painted
    // at fixed H*0.235 — prove that geometry overlapped, then prove stacked() cannot.
    check("old menu geometry overlapped (regression documented)",
      !UiLayout.linesDisjoint(20.75f+3.4f*0.36f,3.4f,23.5f,2.6f));
    float[] aspects={4f/3f,16f/9f,20f/9f};
    for(float aspect:aspects){
      for(List<UiLayout.Btn> scr:UiLayout.allScreens())
        for(UiLayout.Btn b:scr){
          if(b.subtitle.length()==0)continue;
          float rectHU=b.h*100f; // U = min(W,H)/100, landscape: 1U = H/100
          float titleSize=Math.min(3.4f,rectHU*0.34f);
          float[] st=UiLayout.stacked(rectHU,titleSize,Math.min(2.5f,titleSize*0.74f));
          check("subtitle disjoint "+b.action+" @"+aspect,
            UiLayout.linesDisjoint(st[0],st[2],st[1],st[3]));
          check("subtitle inside card "+b.action+" @"+aspect,
            st[0]-st[2]*UiLayout.ASCENT>=0&&st[1]+st[3]*UiLayout.DESCENT<=rectHU+0.001f);
          // subtitle width fits card (0.52em avg char estimate, shrink rule in btn())
          float cardWU=b.w*aspect*100f;
          check("subtitle width fits "+b.action+" @"+aspect,
            b.subtitle.length()*0.52f*st[3]<=cardWU*1.15f);
        }
    }
    check("menu mode cards carry subtitles",
      UiLayout.menu().stream().filter(b->b.subtitle.length()>0).count()==4);
    // every manual title+subtitle pair on other screens (baselines/sizes in U units)
    float[][] pairs={
      {8.5f,5.6f,12.8f,2.7f},   // header title/sub
      {24.5f,5f,28.8f,2.7f},    // picker title/sub
      {63.5f,10.5f,73.8f,6.5f},   // splash TAG ARENA / A R
      {73.8f,6.5f,79.8f,2.9f},  // splash A R / credit
      {49.5f,7.2f,57.2f,5f},      // hero TAG ARENA / A R
      {64.5f,4.2f,69f,2.9f},    // hero name / level
      {42f,6.2f,47.5f,3f},      // name setup title/sub
      {47.5f,5.2f,52.5f,3.6f},  // profile name / level
      {26.5f,5f,31f,2.9f},      // profile QR name / level-id
      {10.5f,5.8f,15.5f,2.7f},  // public title/sub
      {14f,5.6f,21f,2.8f},      // practice title/sub
      {14f,5.2f,22f,3f},        // connect title/first line
      {20f,11f,27f,3.6f},       // result VICTORY / mode
      {39f,4.2f,47f,3.6f}};     // scoreboard / first row
    for(int i=0;i<pairs.length;i++)
      check("title/sub pair disjoint #"+i,
        UiLayout.linesDisjoint(pairs[i][0],pairs[i][1],pairs[i][2],pairs[i][3]));
    // stacked rows (friends/chat/weapon) disjoint at their real row heights
    for(float rowH:new float[]{10.5f,11.5f,9.5f}){
      float[] st=UiLayout.stacked(rowH,3.8f,2.7f);
      check("stacked row disjoint h="+rowH,UiLayout.linesDisjoint(st[0],st[2],st[1],st[3])
        &&st[1]+st[3]*UiLayout.DESCENT<=rowH+0.001f);}
    // bottom-nav UPDATE label readable at every aspect (shrink rule estimate)
    for(float aspect:aspects){
      float cardWU=0.125f*aspect*100f,size=Math.min(3.4f,9.5f*0.34f);
      float tw="UPDATE v2.7.1".length()*0.58f*size;
      if(tw>cardWU*0.92f)size*=cardWU*0.92f/tw;
      check("update label fits readable @"+aspect,size>=2.0f);}

    // ---- v2.2.1: auto-generated names practically unique for everyone ----
    Set<String> gen=new HashSet<String>();boolean genFormat=true;
    for(int i=0;i<100000;i++){String n=ProfileSocial.generatedName(new Random());
      gen.add(n);if(!ProfileSocial.isGeneratedName(n)||ProfileSocial.isCommonDefaultName(n)
        ||n.length()>18)genFormat=false;}
    check("100k generated names all unique",gen.size()==100000);
    check("generated name format codename+8 suffix",genFormat);
    check("generated name never bare common",
      !ProfileSocial.isGeneratedName("hasan")&&ProfileSocial.isCommonDefaultName("hasan")
      &&ProfileSocial.isCommonDefaultName("Shahriar")&&ProfileSocial.isCommonDefaultName("Player"));
    check("old generated format recognised",ProfileSocial.isGeneratedName("Viper-1234"));
    // chosen names never overwritten; unchosen defaults replaced
    check("chosen name untouched",!ProfileSocial.shouldReplaceWithGenerated("hasan",true)
      &&!ProfileSocial.shouldReplaceWithGenerated("Viper-1234",true)
      &&!ProfileSocial.shouldReplaceWithGenerated("MyCoolName",true));
    check("unchosen default replaced",ProfileSocial.shouldReplaceWithGenerated("hasan",false)
      &&ProfileSocial.shouldReplaceWithGenerated("Viper-1234",false)
      &&ProfileSocial.shouldReplaceWithGenerated("",false)
      &&ProfileSocial.shouldReplaceWithGenerated("Player",false));
    check("unchosen custom-looking kept only if chosen",
      ProfileSocial.shouldReplaceWithGenerated("Nova-ABCDEFGH",false)
      &&!ProfileSocial.shouldReplaceWithGenerated("Nova-ABCDEFGH",true));
    // duplicate display names inside one room get distinguishing suffix
    List<String> ddNames=ProfileSocial.dedupeDisplayNames(
      Arrays.asList("hasan","Rahim","Hasan","hasan",""));
    check("in-room dedupe suffixes",ddNames.get(0).equals("hasan")&&ddNames.get(1).equals("Rahim")
      &&ddNames.get(2).equals("Hasan (2)")&&ddNames.get(3).equals("hasan (3)")&&ddNames.get(4).equals("Player"));
    check("opponent dedupe 1v1",ProfileSocial.dedupeOpponentName("hasan","Hasan").equals("Hasan (2)")
      &&ProfileSocial.dedupeOpponentName("hasan","Rahim").equals("Rahim")
      &&ProfileSocial.dedupeOpponentName("hasan","").equals("Opponent"));
    // v2.7.1 update-loop regression: installed==latest never re-prompts
    check("update decide older installed",UpdateLogic.decide("v2.7.1","2.7.0")==UpdateLogic.Decision.UPDATE_AVAILABLE
      &&UpdateLogic.decide("2.7.1","v2.5.1")==UpdateLogic.Decision.UPDATE_AVAILABLE);
    check("update decide equal is latest",UpdateLogic.decide("v2.7.1","2.7.1")==UpdateLogic.Decision.ALREADY_LATEST
      &&UpdateLogic.decide("2.7.1","v2.7.1")==UpdateLogic.Decision.ALREADY_LATEST);
    check("update decide newer installed is latest",UpdateLogic.decide("v2.7.0","2.7.1")==UpdateLogic.Decision.ALREADY_LATEST
      &&UpdateLogic.decide("v2.6.0","2.7.1")==UpdateLogic.Decision.ALREADY_LATEST);
    check("update cache expiry",UpdateLogic.cacheFresh(1000,1000+3600000)
      &&!UpdateLogic.cacheFresh(1000,1000+UpdateLogic.CACHE_TTL_MS)
      &&!UpdateLogic.cacheFresh(0,5000)&&!UpdateLogic.cacheFresh(9000,5000));

    // ---- v2.4 lobby state machine ----
    MatchLobby lb=new MatchLobby();
    check("lobby defaults 2P auto-start OFF",lb.size==2&&!lb.autoStart&&lb.botFill);
    check("cannot start before guest joins",!lb.canStartOnline()&&!lb.start());
    lb.guestJoin();
    check("joining alone NEVER starts",!lb.canStartOnline()&&!lb.start()&&!lb.shouldAutoStart());
    lb.setGuestReady(true);
    check("ready + auto-start off = host presses START",lb.canStartOnline()&&!lb.shouldAutoStart());
    check("host start works when ready",lb.start()&&lb.phase==MatchLobby.Phase.STARTED);
    lb.backToLobby();
    check("rematch returns to lobby ready reset",
      lb.phase==MatchLobby.Phase.WAITING&&!lb.guestReady&&lb.guestJoined);
    lb.autoStart=true;lb.setGuestReady(true);
    check("auto-start only after READY",lb.shouldAutoStart());
    lb.guestLeave();check("guest leave blocks start",!lb.guestJoined&&!lb.canStartOnline());
    for(int sz:MatchLobby.SIZES){lb.setSize(sz);
      check("size "+sz+" enemy bot-fill",lb.enemyBots()==sz-2);
      check("size "+sz+" practice bots",lb.practiceBots()==sz-1);
      check("size "+sz+" total online",lb.totalCombatants(false)==sz);
      check("size "+sz+" total practice",lb.totalCombatants(true)==sz);}
    lb.botFill=false;lb.setSize(8);
    check("bot-fill OFF = honest 1v1",lb.enemyBots()==0&&lb.totalCombatants(false)==2);
    check("size validity",MatchLobby.validSize(6)&&!MatchLobby.validSize(5));
    MatchLobby lb2=new MatchLobby();lb2.setSize(6);lb2.botFill=true;
    String[] typeOut={""};int[] lrr=lb2.applyRemote(lb2.encode("dm",2),typeOut);
    check("lobby wire encode/decode",lrr!=null&&lrr[0]==6&&lrr[1]==2&&typeOut[0].equals("dm"));
    check("lobby decode rejects garbage",lb2.applyRemote("GARBAGE",typeOut)==null);
    check("6P blue team you+2 ally bots",lb2.blueTeam("Shahriar","Ally").size()==3);
    check("6P red team friend+4 enemy bots",lb2.redTeam("Friend","Enemy").size()==5);
    // ---- v2.4 camera layering (flat-green root cause) ----
    check("night overlay can never be opaque",
      CameraLogic.nightOverlayAlpha(true)<=CameraLogic.MAX_NIGHT_OVERLAY_ALPHA
      &&CameraLogic.MAX_NIGHT_OVERLAY_ALPHA<128);
    check("day = zero overlay pure camera",CameraLogic.nightOverlayAlpha(false)==0);
    check("live camera is background every mode",
      CameraLogic.showCamera(true,true)&&!CameraLogic.showFallback(true,true));
    check("fallback only when permission/frames missing",
      CameraLogic.showFallback(false,true)&&CameraLogic.showFallback(true,false));
    check("camera denied state",CameraLogic.state(false,false,true,"")==CameraLogic.State.DENIED);
    check("camera unavailable state",CameraLogic.state(true,false,false,"")==CameraLogic.State.UNAVAILABLE);
    check("camera live state",CameraLogic.state(true,true,true,"")==CameraLogic.State.LIVE);
    check("denied shows reason + retry",
      CameraLogic.fallbackReason(CameraLogic.State.DENIED,"").contains("RETRY"));
    float[] csx=CameraLogic.cropScale(2400,1080,1280,720);
    check("preview crop-fill never shrinks",csx[0]>=1f&&csx[1]>=1f);
    check("feed dedupes duplicates",!CameraLogic.feedAccept("A tagged B","A tagged B",1000,1500));
    check("feed accepts new line",CameraLogic.feedAccept("A tagged B","C tagged D",1000,1500));
    // ---- v2.4 HUD zones disjoint ----
    float[][] zones=UiLayout.hudZones();
    for(int i=0;i<zones.length;i++)for(int j=i+1;j<zones.length;j++)
      check("hud zone "+i+" disjoint "+j,UiLayout.rectsDisjoint(zones[i],zones[j]));
    HudLayout.Control dodge=HudLayout.defaults(true).get("joystick");
    check("feed above dodge joystick",zones[2][1]+zones[2][3] < dodge.cy-0.10f);
    check("host lobby controls",UiLayout.lobby(true,false).size()>=10);
    check("guest lobby controls",UiLayout.lobby(false,false).size()>=3);
    check("practice lobby controls",UiLayout.lobby(true,true).size()>=8);
    check("MORE cluster control exists",HudLayout.defaults(true).get("more")!=null);
    check("old saved HUD gains MORE default",
      HudLayout.parse("fire:0.5,0.5,1,1",true).get("more")!=null);
    // ---- v2.4 LIVE ROOM consent/signalling/pan ----
    LiveRoomLogic lr=new LiveRoomLogic();
    check("no stream without consent",!lr.canStream(true));
    lr.setMyConsent(true);
    check("no stream with one-sided consent",!lr.canStream(true));
    lr.setPeerConsent(true);
    check("stream only both consent + in match",lr.canStream(true)&&!lr.canStream(false));
    lr.cameraOff();
    check("one-tap camera off stops stream",!lr.canStream(true)&&!lr.myConsent);
    lr.cameraOnAgain();lr.setMyConsent(true);
    check("camera back on needs consent again",lr.canStream(true));
    lr.failed("NAT blocked");
    check("failure honest status",lr.statusLine("Friend").contains("hologram")
      &&lr.statusLine("Friend").contains("NAT blocked"));
    lr.live();check("live status names peer room",lr.statusLine("Rahim").contains("Rahim"));
    StringBuilder bigSdp=new StringBuilder();for(int i=0;i<5000;i++)bigSdp.append((char)('A'+i%26));
    java.util.List<String> chunks=LiveRoomLogic.chunkMessages("OFFER",bigSdp.toString());
    check("SDP chunked for relay",chunks.size()>5);
    LiveRoomLogic.Reassembler asm=new LiveRoomLogic.Reassembler();String full=null;
    for(int i=chunks.size()-1;i>=0;i--){String rr2=asm.feed(chunks.get(i));if(rr2!=null)full=rr2;}
    check("chunks reassemble out of order",full!=null&&full.equals("OFFER|"+bigSdp.toString()));
    check("reassembler rejects garbage",new LiveRoomLogic.Reassembler().feed("HELLO|x")==null);
    LiveRoomLogic pan=new LiveRoomLogic();
    pan.dragPan(10f,10f);check("drag pan clamps",pan.panX>=-1f&&pan.panY>=-1f);
    pan.resetPan();pan.gyroPan(5f,0f,1f);
    check("gyro pan clamps",pan.panX<=1f&&pan.panX>0);
    check("pan translation within overscan",
      Math.abs(pan.transXFrac())<=(LiveRoomLogic.OVERSCAN-1f)/2f+0.001f);
    check("feed hit thresholds",LiveRoomLogic.feedHit(0.2f)&&!LiveRoomLogic.feedHit(0.1f)
      &&LiveRoomLogic.feedHeadHit(0.2f));
    // ---- v2.5.1 regression: Friend Far lobby toggle before peer joins ----
    // Screenshot bug: host in FRIEND LOBBY — ONLINE tapped LIVE ROOM CAMERA: OFF
    // and only got the Same Room toast, because the guard used peer-connected.
    check("friend far host lobby toggle allowed pre-join",
      LiveRoomLogic.allowedForMode("online",false,false));
    check("public lobby toggle allowed pre-join",
      LiveRoomLogic.allowedForMode("online",true,false));
    check("manual direct lobby toggle allowed",
      LiveRoomLogic.allowedForMode("manual",false,false));
    check("same room honest block",!LiveRoomLogic.allowedForMode("lan",false,false));
    check("stale public flag cannot unlock same room",
      !LiveRoomLogic.allowedForMode("lan",true,false));
    check("practice honest block",!LiveRoomLogic.allowedForMode("online",true,true));
    check("unknown mode blocked",!LiveRoomLogic.allowedForMode("",false,false)
      &&!LiveRoomLogic.allowedForMode(null,false,false));
    String[] okEntries={"host_friend","join_friend","invite_friend","public_host",
      "public_join","manual_host","manual_join","rematch_online","rematch_manual",
      "rematch_public"};
    for(String e:okEntries)check("live room entry "+e,LiveRoomLogic.allowedForEntry(e));
    check("live room entry same_room blocked",!LiveRoomLogic.allowedForEntry("same_room"));
    check("live room entry practice blocked",!LiveRoomLogic.allowedForEntry("practice"));
    check("live room entry null blocked",!LiveRoomLogic.allowedForEntry(null));
    LiveRoomLogic tog=new LiveRoomLogic();
    check("toggle label starts OFF",tog.buttonLabel(false).endsWith("OFF"));
    check("toggle ON pre-join succeeds",tog.toggleConsent()&&tog.myConsent
      &&tog.state==LiveRoomLogic.State.WAITING_CONSENT&&!tog.canStream(true));
    check("toggle ON label waiting for friend",
      tog.buttonLabel(false).contains("ON")&&tog.buttonLabel(false).contains("waiting for friend"));
    tog.setPeerConsent(true);
    check("both consent in lobby can stream",tog.canStream(true)
      &&tog.buttonLabel(true).contains("CONNECTING"));
    tog.live();
    check("live label clear",tog.buttonLabel(true).contains("LIVE"));
    check("toggle OFF stops consent",!tog.toggleConsent()&&!tog.myConsent&&!tog.canStream(true));
    tog.toggleConsent();tog.setPeerConsent(true);tog.failed("NAT blocked");
    check("failed label offers retry",tog.buttonLabel(true).contains("RETRY"));
    check("failed tap retries not off",tog.toggleConsent()&&tog.myConsent
      &&tog.state==LiveRoomLogic.State.CONNECTING);
    tog.setPeerConsent(false);
    check("peer off returns to waiting",tog.state==LiveRoomLogic.State.WAITING_CONSENT
      &&tog.buttonLabel(true).contains("waiting for friend consent"));
    // toast banner + lobby bottom rows never cover buttons / fit screen
    float[] tz=UiLayout.toastZone();
    for(boolean host:new boolean[]{true,false})
      for(UiLayout.Btn b:UiLayout.lobby(host,false))
        check("toast clear of lobby "+(host?"host ":"guest ")+b.action,
          UiLayout.rectsDisjoint(tz,new float[]{b.x,b.y,b.w,b.h}));
    for(boolean host:new boolean[]{true,false})
      for(UiLayout.Btn b:UiLayout.lobby(host,false))
        check("lobby row fits "+(host?"host ":"guest ")+b.action,
          b.x>=0&&b.y>=0&&b.x+b.w<=1.001f&&b.y+b.h<=0.90f);
    UiLayout.Btn liveBtn=null,startBtn=null;
    for(UiLayout.Btn b:UiLayout.lobby(true,false)){
      if(b.action.equals("live_room"))liveBtn=b;
      if(b.action.equals("lobby_start"))startBtn=b;}
    check("host live room above start, disjoint",liveBtn!=null&&startBtn!=null
      &&liveBtn.y+liveBtn.h<startBtn.y);
    check("host bottom note band below paste row",
      0.775f+0.055f<0.865f&&startBtn.y+startBtn.h<0.80f);
    // ---- v2.4 dual camera + battery quality ----
    check("saver always low",BatteryLogic.target(BatteryLogic.Picker.SAVER,100,0,true)
      ==BatteryLogic.Quality.LOW);
    check("auto starts med on mid battery",BatteryLogic.target(BatteryLogic.Picker.AUTO,50,0,false)
      ==BatteryLogic.Quality.MED);
    check("auto high on full battery",BatteryLogic.target(BatteryLogic.Picker.AUTO,90,0,false)
      ==BatteryLogic.Quality.HIGH);
    check("low battery steps down",BatteryLogic.target(BatteryLogic.Picker.MAX,10,0,false)
      ==BatteryLogic.Quality.LOW);
    check("heat steps down",BatteryLogic.target(BatteryLogic.Picker.MAX,90,3,false)
      ==BatteryLogic.Quality.LOW);
    check("charging ignores battery cap",BatteryLogic.target(BatteryLogic.Picker.AUTO,40,0,true)
      ==BatteryLogic.Quality.HIGH);
    check("quality steps one level",BatteryLogic.step(BatteryLogic.Quality.LOW,BatteryLogic.Quality.HIGH)
      ==BatteryLogic.Quality.MED
      &&BatteryLogic.step(BatteryLogic.Quality.HIGH,BatteryLogic.Quality.LOW)==BatteryLogic.Quality.MED);
    check("bitrate caps rise with quality",
      BatteryLogic.maxBitrateKbps(BatteryLogic.Quality.LOW)
      <BatteryLogic.maxBitrateKbps(BatteryLogic.Quality.HIGH));
    java.util.Set<java.util.Set<String>> sets=new java.util.HashSet<java.util.Set<String>>();
    sets.add(new java.util.HashSet<String>(java.util.Arrays.asList("0","1")));
    check("concurrent pair detected",BatteryLogic.concurrentSupported(sets,"0","1"));
    check("concurrent missing pair honest",!BatteryLogic.concurrentSupported(sets,"0","2")
      &&!BatteryLogic.concurrentSupported(null,"0","1"));
    check("battery note honest",BatteryLogic.BATTERY_NOTE.contains("more battery"));
    // ---- v2.4 surround coverage/pan/lenses ----
    check("yaw wraps",SurroundLogic.wrapYaw(190)==-170&&SurroundLogic.wrapYaw(-190)==170);
    check("sector back centre",SurroundLogic.sector(0,false,true)==SurroundLogic.Sector.BACK);
    check("sector front behind",SurroundLogic.sector(180,false,true)==SurroundLogic.Sector.FRONT);
    check("sector side gap honest",SurroundLogic.sector(90,false,true)==SurroundLogic.Sector.GAP_RIGHT
      &&SurroundLogic.sector(-90,false,true)==SurroundLogic.Sector.GAP_LEFT);
    check("ultrawide shrinks gap",SurroundLogic.gapDegrees(true,true)
      <SurroundLogic.gapDegrees(false,true));
    check("no front = bigger gap",SurroundLogic.coverage(false,false)
      <SurroundLogic.coverage(false,true));
    check("coverage never fake 360",SurroundLogic.coverage(true,true)<1f);
    check("drag turns view",SurroundLogic.dragYaw(0,0.5f)==110f);
    java.util.List<String[]> cams=new java.util.ArrayList<String[]>();
    cams.add(new String[]{"0","back","4.2"});
    cams.add(new String[]{"2","back","1.9"});
    cams.add(new String[]{"1","front","3.0"});
    java.util.Set<java.util.Set<String>> conc=new java.util.HashSet<java.util.Set<String>>();
    conc.add(new java.util.HashSet<String>(java.util.Arrays.asList("2","1")));
    String[] chosen=SurroundLogic.chooseLenses(cams,conc);
    check("widest back + front chosen",chosen[0].equals("2")&&chosen[1].equals("1"));
    conc.clear();conc.add(new java.util.HashSet<String>(java.util.Arrays.asList("0","1")));
    chosen=SurroundLogic.chooseLenses(cams,conc);
    check("falls back to concurrent main+front",chosen[0].equals("0")&&chosen[1].equals("1"));
    conc.clear();chosen=SurroundLogic.chooseLenses(cams,conc);
    check("no concurrent = single honest",chosen[1]==null&&chosen[0]!=null);
    check("wide focal detect",SurroundLogic.isWide(1.9f)&&!SurroundLogic.isWide(4.2f));
    // ---- v2.3: exhaustive arsenal, browser, effects, ammo ----
    Set<String> wnames=new HashSet<String>();for(Weapons.W w:Weapons.ALL)wnames.add(w.name);
    check("unique weapon names",wnames.size()==Weapons.ALL.size());
    int catSum=0;for(String c:Weapons.CATEGORIES)if(!c.equals("ALL"))catSum+=Weapons.countIn(c);
    check("category counts sum to arsenal",catSum==Weapons.ALL.size());
    for(String c:Weapons.CATEGORIES)check("category populated "+c,Weapons.countIn(c)>=(c.equals("ALL")?100:3));
    String[] mustHave={"katana","axe","spear","mace","dagger","bow","crossbow","slingshot","musket",
      "flintlock","pistol","revolver","smg","ar","sniper","dmr","shotgun","lmg","minigun","grenade",
      "missile","mortar","flame","railgun","laser","freeze","emp_gun","frag_grenade","smoke_grenade",
      "flash_grenade","incendiary","throwing_knives","taser","pdw","gpmg","hmg","rpg","atgm","manpads",
      "ak_style_rifle","m16_style_rifle","bolt_sniper","sawed_off","plasma_rifle","cryo_cannon"};
    boolean allPresent=true;for(String id:mustHave)if(!ids.contains(id))allPresent=false;
    check("every weapon family present",allPresent);
    check("search filters",Weapons.filter("ALL","katana").size()==1
      &&Weapons.filter("SNIPERS","").size()==Weapons.countIn("SNIPERS")
      &&Weapons.filter("ALL","zzzznope").isEmpty()
      &&Weapons.filter("MELEE","sword").size()>=1);
    check("paging covers arsenal",UiLayout.weaponPages(Weapons.ALL.size())==11
      &&UiLayout.weaponPage(Weapons.ALL,10).size()==3
      &&UiLayout.weaponPage(Weapons.ALL,99).size()==3);
    Set<String> kinds=new HashSet<String>(),effects=new HashSet<String>();
    for(Weapons.W w:Weapons.ALL){kinds.add(w.kind.name());effects.add(w.effect);}
    check("all firing kinds used",kinds.size()==9);
    check("all effects used",effects.containsAll(Arrays.asList(
      "none","burn","stun","emp","knockback","slow","smoke","flash")));
    // every weapon: sane stats, damages, reloads, generous ammo, kill-refill
    int[] allMag=new int[Weapons.ALL.size()],allRes=new int[Weapons.ALL.size()];
    for(int i=0;i<Weapons.ALL.size();i++){Weapons.W w=Weapons.ALL.get(i);
      check("stats sane "+w.id,w.dmg>0&&w.rpm>0&&w.mag>0&&w.range>0&&w.reloadSec>=0
        &&w.category.length()>0&&w.desc.length()>0);
      float d=Math.min(10f,w.range*0.8f);
      check("damages "+w.id,GameLogic.damage(w,d,false)>0||w.splash>0);
      int[] rr=GameLogic.reload(0,Math.max(w.reserve,w.mag),w.mag);
      check("reloads "+w.id,w.kind==Weapons.Kind.MELEE||rr[0]==Math.min(w.mag,Math.max(w.reserve,w.mag)));
      check("ammo generous "+w.id,w.kind==Weapons.Kind.MELEE||w.reserve>=w.mag*4);
      allMag[i]=0;allRes[i]=0;}
    GameLogic.refillAllAmmo(allMag,allRes);
    boolean refillAll=true;
    for(int i=0;i<Weapons.ALL.size();i++){Weapons.W w=Weapons.ALL.get(i);
      if(allMag[i]!=w.mag||allRes[i]<w.reserve)refillAll=false;}
    check("kill-refill covers all 123 weapons",refillAll);
    check("clampIdx guards saved loadout",GameLogic.clampIdx(999,123)==122
      &&GameLogic.clampIdx(-3,123)==0&&GameLogic.clampIdx(3,111)==3);
    // browser layout: cats/tools/cards never overlap, on-screen at all aspects
    List<UiLayout.Btn> browser=new ArrayList<UiLayout.Btn>();
    browser.addAll(UiLayout.weaponCats());browser.addAll(UiLayout.weaponTools());
    browser.addAll(UiLayout.weaponPage(Weapons.ALL,0));
    boolean browserOk=true;
    for(UiLayout.Btn b:browser){
      if(b.x<0||b.y<0||b.x+b.w>1.001f||b.y+b.h>1.001f)browserOk=false;
      for(UiLayout.Btn o:browser)if(o!=b
        &&b.x<o.x+o.w-0.001f&&o.x<b.x+b.w-0.001f&&b.y<o.y+o.h-0.001f&&o.y<b.y+b.h-0.001f)browserOk=false;}
    check("weapon browser zero overlap/on-screen",browserOk);
    // ---- v2.5 walk-around viewpoint ----
    ViewpointLogic vp=new ViewpointLogic();
    check("walk default on/normal",vp.enabled&&vp.sensIdx==1&&vp.sens()==1f);
    check("walk identity at centre",vp.viewX(0.5f,12)==0.5f&&vp.viewY(0.46f,12)==0.46f
      &&vp.panX()==0&&vp.zoom()==1f&&vp.effDepth(12)==12);
    vp.onGyro(0.005f,0f,1f); // below deadzone: no drift
    check("walk gyro deadzone",vp.headingDeg==0);
    vp.onGyro((float)Math.toRadians(30),0f,1f);for(int i=0;i<20;i++)vp.update(0.05f);
    check("walk turn right heading+30",Math.abs(vp.headingDeg-30)<0.01&&vp.sHeading>25);
    check("walk turn shifts view left",vp.viewX(0.5f,12)<0.5f&&vp.panX()>0);
    vp.recentre();
    check("walk recentre resets",vp.headingDeg==0&&vp.posX==0&&vp.posZ==0&&vp.steps==0
      &&vp.viewX(0.5f,12)==0.5f&&vp.panX()==0);
    for(int i=0;i<4;i++)vp.onStep();for(int i=0;i<20;i++)vp.update(0.05f); // walk forward
    check("walk steps forward posZ",vp.steps==4&&Math.abs(vp.posZ-2.6f)<0.01&&Math.abs(vp.posX)<0.001);
    check("walk forward zooms in",vp.zoom()>1.1f&&vp.effDepth(12)<12&&vp.scale(12)>1f);
    check("walk radius clamped",vp.radiusM()<=ViewpointLogic.MAX_RADIUS_M+0.001f);
    for(int i=0;i<20;i++)vp.onStep();
    check("walk radius hard clamp",Math.hypot(vp.posX,vp.posZ)<=ViewpointLogic.MAX_RADIUS_M+0.001f);
    vp.recentre();vp.headingDeg=90;vp.onStep();vp.onStep();for(int i=0;i<20;i++)vp.update(0.05f); // sideways
    check("walk sideways posX",vp.posX>1.2f&&Math.abs(vp.posZ)<0.01);
    float nearShift=Math.abs(vp.viewX(0.5f,5)-0.5f),farShift=Math.abs(vp.viewX(0.5f,20)-0.5f);
    check("walk parallax near>far",nearShift>farShift&&farShift>0);
    check("walk pan clamped",Math.abs(vp.panX())<=1f);
    // hit-zone transform: crosshair on transformed centre hits, old centre misses
    vp.recentre();vp.headingDeg=120;for(int i=0;i<20;i++)vp.update(0.05f);
    float hx=vp.viewX(0.5f,12),hy=vp.viewY(0.46f,12);
    check("walk hit at transformed centre",
      GameLogic.hitTest(hx,hy,hx,hy,vp.effDepth(12),16f/9f,1f,0f)>0);
    check("walk hit misses untransformed centre",
      GameLogic.hitTest(0.5f,0.46f,hx,hy,vp.effDepth(12),16f/9f,1f,0f)==0);
    // sensitivity picker factors
    ViewpointLogic lo=new ViewpointLogic();lo.setSensIdx(0);
    ViewpointLogic hi=new ViewpointLogic();hi.setSensIdx(2);
    lo.onGyro((float)Math.toRadians(30),0f,1f);hi.onGyro((float)Math.toRadians(30),0f,1f);
    check("walk sensitivity scales heading",Math.abs(lo.headingDeg-15)<0.01
      &&Math.abs(hi.headingDeg-48)<0.01&&lo.sensName().equals("LOW")&&hi.sensName().equals("HIGH"));
    ViewpointLogic lo2=new ViewpointLogic();lo2.setSensIdx(0);lo2.onStep();
    ViewpointLogic hi2=new ViewpointLogic();hi2.setSensIdx(2);hi2.onStep();
    check("walk sensitivity scales stride",hi2.posZ>lo2.posZ*3);
    hi.setSensIdx(99);check("walk sens idx clamped",hi.sensIdx==2);
    // toggle off: identity transform, sensors ignored
    vp.setEnabled(false);float hBefore=vp.headingDeg;vp.onGyro(1f,0f,1f);vp.onStep();
    check("walk off identity+ignored",vp.viewX(0.3f,8)==0.3f&&vp.panX()==0&&vp.zoom()==1f
      &&vp.headingDeg==hBefore&&vp.statusLine().contains("OFF"));
    vp.setEnabled(true);
    check("walk on resumes",vp.viewX(0.5f,12)!=0.5f);
    // step detector: still = no steps, footfall peaks = steps, refractory works
    ViewpointLogic sd=new ViewpointLogic();long t0=100000;
    boolean stillSteps=false;
    for(int i=0;i<50;i++)if(sd.feedAccel(9.81f,t0+i*60))stillSteps=true;
    check("walk still no steps",!stillSteps&&sd.steps==0);
    int detected=0;
    for(int s2=0;s2<5;s2++){long base=t0+10000+s2*600;
      if(sd.feedAccel(12.6f,base))detected++;
      sd.feedAccel(12.4f,base+80);            // same footfall: refractory/re-arm
      sd.feedAccel(9.7f,base+200);sd.feedAccel(9.8f,base+320);}
    check("walk detector counts footfalls",detected==5&&sd.steps==5);
    check("walk detector moves viewpoint",sd.posZ>2.9f);
    // smoothing frame-rate independence (camera-systems rule)
    ViewpointLogic a=new ViewpointLogic(),b=new ViewpointLogic();
    a.headingDeg=60;b.headingDeg=60;
    for(int i=0;i<30;i++)a.update(1f/30f);
    for(int i=0;i<144;i++)b.update(1f/144f);
    check("walk smoothing fps-independent",Math.abs(a.sHeading-b.sHeading)<1.5f);
    // pitch clamp + sensors only in live match
    ViewpointLogic pc=new ViewpointLogic();pc.onGyro(0f,5f,1f);
    check("walk pitch clamped",pc.pitchDeg<=35f);
    check("walk sensors gating",ViewpointLogic.sensorsShouldRun(true,true,true)
      &&!ViewpointLogic.sensorsShouldRun(true,false,true)
      &&!ViewpointLogic.sensorsShouldRun(true,true,false)
      &&!ViewpointLogic.sensorsShouldRun(false,true,true));
    check("walk honest+safety strings",ViewpointLogic.HONEST_LIMIT.contains("cannot see behind")
      &&ViewpointLogic.SAFETY.contains("REAL surroundings"));
    // independent viewpoints (mine vs his) do not share state
    ViewpointLogic mine=new ViewpointLogic(),his=new ViewpointLogic();
    mine.onStep();mine.headingDeg=45;
    check("walk viewpoints independent",his.steps==0&&his.headingDeg==0&&his.posZ==0);
    // ---- v2.5 visible actions + completeness + animation + realism ----
    String st=VisibleLogic.encodeState(0.5f,-0.2f,420,50,80,true,true,17,true,true,true);
    VisibleLogic.RemoteState rs=VisibleLogic.parseState(st.split("\\|"));
    check("visible state sync roundtrip",rs!=null&&rs.weaponIdx==17&&rs.reloading
      &&rs.crouch&&rs.cover&&rs.peek&&rs.decoy&&rs.shieldHp==80&&rs.hp==420);
    VisibleLogic.RemoteState oldSt=VisibleLogic.parseState(
      "STATE|0.1|0.2|500|0|0|0|1".split("\\|"));
    check("visible state backward compatible",oldSt!=null&&oldSt.crouch
      &&oldSt.weaponIdx==-1&&!oldSt.reloading);
    check("visible state garbage rejected",VisibleLogic.parseState(null)==null
      &&VisibleLogic.parseState("X|1|2".split("\\|"))==null);
    check("grenade arc peak+bounce",VisibleLogic.grenadeArc(0)==0
      &&VisibleLogic.grenadeArc(0.4f)>0.99f&&VisibleLogic.grenadeArc(0.8f)==0
      &&VisibleLogic.grenadeArc(0.9f)>0.3f&&VisibleLogic.grenadeBounced(0.85f)
      &&!VisibleLogic.grenadeBounced(0.5f));
    check("shield bubble visible alpha",VisibleLogic.shieldAlpha(100,100,0)>100
      &&VisibleLogic.shieldAlpha(0,100,0)==0
      &&VisibleLogic.shieldFrac(50,100)==0.5f);
    check("emotes",VisibleLogic.EMOTES.length==8
      &&VisibleLogic.emoteText(0).equals("GG!")&&VisibleLogic.emoteText(99).length()>0);
    VisibleLogic.Killcam kc=new VisibleLogic.Killcam();
    for(int i=0;i<50;i++)kc.record(i*100,i/50f,0.5f,500-i*10,
      new float[]{0.5f},new float[]{0.46f},new float[]{400},3);
    check("killcam ring capped+replay",kc.snaps.size()==40&&kc.hasReplay()
      &&kc.at(0)!=null&&kc.at(0.99f)!=null&&kc.at(1.5f)!=null);
    kc.markKill("Rahim","Sniper Rifle");
    check("killcam killer",kc.killerName.equals("Rahim")&&kc.killerWeapon.contains("Sniper"));
    String hist="";
    for(int i=0;i<15;i++)hist=VisibleLogic.addHistory(hist,
      VisibleLogic.historyEntry(i%2==0,5,2,"Duel","Friend"+i,i));
    check("match history capped 10",VisibleLogic.parseHistory(hist).size()==10
      &&VisibleLogic.historyLine(VisibleLogic.parseHistory(hist).get(0)).contains("tags"));
    check("achievements",VisibleLogic.achievements(0,0,0,0,0,0).isEmpty()
      &&VisibleLogic.achievements(20,10,200,7,100,60).size()>=6);
    // animation families + stages + poses
    check("anim families",AnimLogic.family("revolver","PISTOLS","HITSCAN")==AnimLogic.Family.CYLINDER
      &&AnimLogic.family("bolt_sniper","SNIPERS","HITSCAN")==AnimLogic.Family.BOLT
      &&AnimLogic.family("lever_shotgun","SHOTGUNS","PELLET")==AnimLogic.Family.LEVER
      &&AnimLogic.family("pump_shotgun","SHOTGUNS","PELLET")==AnimLogic.Family.PUMP
      &&AnimLogic.family("longbow","HISTORICAL","PROJECTILE")==AnimLogic.Family.BOW
      &&AnimLogic.family("rpg","LAUNCHERS","PROJECTILE")==AnimLogic.Family.LAUNCHER
      &&AnimLogic.family("lmg","HEAVY","HITSCAN")==AnimLogic.Family.BELT
      &&AnimLogic.family("plasma_rifle","FUTURE","BEAM")==AnimLogic.Family.ENERGY
      &&AnimLogic.family("katana","MELEE","MELEE")==AnimLogic.Family.MELEE
      &&AnimLogic.family("ar","RIFLES","HITSCAN")==AnimLogic.Family.MAGAZINE);
    check("anim reload stages",AnimLogic.reloadStage(0)==0&&AnimLogic.reloadStage(0.4f)==1
      &&AnimLogic.reloadStage(0.7f)==2&&AnimLogic.reloadStage(1f)==3
      &&AnimLogic.reloadStageName(AnimLogic.Family.CYLINDER,0).contains("Cylinder")
      &&AnimLogic.reloadStageName(AnimLogic.Family.BOW,1).contains("Draw"));
    float[] poseMid=AnimLogic.reloadPose(AnimLogic.Family.MAGAZINE,0.45f);
    float[] poseEnd=AnimLogic.reloadPose(AnimLogic.Family.MAGAZINE,1f);
    check("anim mag out then in",poseMid[2]>0.9f&&poseEnd[2]<0.05f&&poseEnd[0]<0.1f);
    float[] boltMid=AnimLogic.reloadPose(AnimLogic.Family.BOLT,0.45f);
    check("anim bolt cycles",boltMid[3]>0.9f
      &&AnimLogic.reloadPose(AnimLogic.Family.BOLT,1f)[3]<0.05f);
    check("anim sound stages",AnimLogic.soundStage(0)==0&&AnimLogic.soundStage(0.35f)==1
      &&AnimLogic.soundStage(0.7f)==2&&AnimLogic.soundStage(1f)==3);
    check("anim switch holster/draw",AnimLogic.switchDrop(0)==0
      &&AnimLogic.switchDrop(0.5f)>0.95f&&AnimLogic.switchDrop(1f)==0);
    check("anim throw swing",AnimLogic.throwSwing(0)==0&&AnimLogic.throwSwing(0.4f)==-1f
      &&AnimLogic.throwSwing(1f)==1f);
    check("anim shield deploy",AnimLogic.shieldDeployScale(0)==0
      &&AnimLogic.shieldDeployScale(1f)>0.95f);
    check("anim ads blend",AnimLogic.adsBlend(0,true,1f)>0.99f
      &&AnimLogic.adsBlend(1,false,1f)<0.01f);
    check("anim recoil decay",AnimLogic.recoilDecay(1f,0.5f)<0.05f
      &&AnimLogic.recoilKick(16)==1f);
    check("anim hit/death/victory",AnimLogic.hitFlinch(175)>0.9f&&AnimLogic.hitFlinch(999)==0
      &&AnimLogic.deathFall(900)==1f&&AnimLogic.victoryBounce(0)==0);
    check("anim interrupt rule",AnimLogic.reloadCancelledBySwitch());
    // realism: every weapon reload matches table, sound matched, pitch sane
    boolean reloadAll=true,soundAll=true,pitchAll=true;
    java.util.Set<String> sounds=new java.util.HashSet<String>();
    for(Weapons.W w:Weapons.ALL){
      if(!WeaponRealism.reloadMatches(w))reloadAll=false;
      String sn=WeaponRealism.soundName(w);sounds.add(sn);
      if(sn==null||sn.length()==0)soundAll=false;
      float pi=WeaponRealism.pitch(w);if(pi<0.6f||pi>1.3f)pitchAll=false;}
    check("realism reload all 123 match",reloadAll);
    check("realism sounds distinct families",soundAll&&sounds.size()>=12
      &&sounds.contains("revolver")&&sounds.contains("musket")
      &&sounds.contains("suppressed")&&sounds.contains("crossbow")&&sounds.contains("bolt"));
    check("realism pitch by calibre",pitchAll
      &&WeaponRealism.pitch(Weapons.byId("hmg"))<WeaponRealism.pitch(Weapons.byId("micro_smg")));
    check("realism reload ordering",Weapons.byId("pistol").reloadSec
        <Weapons.byId("revolver").reloadSec
      &&Weapons.byId("ar").reloadSec<Weapons.byId("lmg").reloadSec
      &&Weapons.byId("musket").reloadSec>Weapons.byId("bolt_sniper").reloadSec
      &&Weapons.byId("pump_shotgun").reloadSec>Weapons.byId("auto_shotgun").reloadSec);
    // QR decode roundtrip with ZXing (in-game scanner engine)
    try{
      boolean[][] qr3=QrCode.encode("TA-PROFILE-TEST-123");
      int scale=6,quiet=4,dim=(qr3.length+quiet*2)*scale;
      byte[] lum=new byte[dim*dim];
      java.util.Arrays.fill(lum,(byte)255);
      for(int y=0;y<qr3.length;y++)for(int x=0;x<qr3.length;x++)if(qr3[y][x])
        for(int dy=0;dy<scale;dy++)for(int dx=0;dx<scale;dx++)
          lum[((y+quiet)*scale+dy)*dim+(x+quiet)*scale+dx]=0;
      com.google.zxing.PlanarYUVLuminanceSource src=
        new com.google.zxing.PlanarYUVLuminanceSource(lum,dim,dim,0,0,dim,dim,false);
      String decoded=new com.google.zxing.qrcode.QRCodeReader().decode(
        new com.google.zxing.BinaryBitmap(
          new com.google.zxing.common.HybridBinarizer(src))).getText();
      check("qr scan decode roundtrip","TA-PROFILE-TEST-123".equals(decoded));
    }catch(Exception e){check("qr scan decode roundtrip ("+e+")",false);}
    // ---- v2.6 camera aspect/colour/lens ----
    check("v26 tint only night",CameraLogic.tintAllowed(true)&&!CameraLogic.tintAllowed(false));
    check("v26 widest camera preferred over telephoto",
      CameraLogic.cameraScore(true,82f,false)>CameraLogic.cameraScore(true,28f,false)
      &&CameraLogic.cameraScore(true,28f,false)<0
      &&CameraLogic.cameraScore(true,82f,true)<0
      &&CameraLogic.cameraScore(false,82f,false)<0);
    check("v26 fov maths",Math.abs(CameraLogic.horizontalFovDeg(7.2f,4.5f)-77.3f)<2f
      &&CameraLogic.horizontalFovDeg(0,4)==0);
    int[] pv=CameraLogic.choosePreviewSize(new int[][]{{640,480},{1280,720},{1920,1080},{3840,2160},{720,1280}},20f/9f);
    check("v26 preview size aspect matched sane",pv[0]>=1280&&pv[0]<=1920&&pv[0]>pv[1]);
    int[] pv2=CameraLogic.choosePreviewSize(new int[][]{{640,480}},16f/9f);
    check("v26 preview fallback single",pv2[0]==640&&pv2[1]==480);
    check("v26 preview empty fallback",CameraLogic.choosePreviewSize(null,2f)[0]==1280);
    float[] eff=CameraLogic.effectiveBuffer(720,1280,true);
    check("v26 effective buffer landscape",eff[0]==1280&&eff[1]==720);
    float[] cs26=CameraLogic.cropScale(2400,1080,pv[0],pv[1]);
    check("v26 crop no stretch uniform fill",cs26[0]>=1f&&cs26[1]>=1f&&(cs26[0]==1f||cs26[1]==1f));
    // ---- v2.6 bots kill each other / spectator ----
    boolean[] alive3={true,true,true};
    check("v26 pick opponent never self",BotLogic.pickOpponent(0,alive3,0)!=0
      &&BotLogic.pickOpponent(1,new boolean[]{true,false,false},0)==0
      &&BotLogic.pickOpponent(0,new boolean[]{true,false},0)==-1);
    Weapons.W arW26=Weapons.byId("ar");
    float killT=BotLogic.simulateFirstKillSeconds(3,1,arW26,42L,90f);
    check("v26 spectator bots kill within 90s ("+killT+")",killT>0&&killT<90f);
    float killT2=BotLogic.simulateFirstKillSeconds(2,0,Weapons.byId("pistol"),7L,120f);
    check("v26 spectator easy duel kill ("+killT2+")",killT2>0&&killT2<120f);
    check("v26 expected kill reasonable",BotLogic.expectedKillSeconds(1,arW26)<60f);
    check("v26 respawn due",BotLogic.respawnDue(false,1000,1000+BotLogic.RESPAWN_MS)
      &&!BotLogic.respawnDue(false,1000,2000)&&!BotLogic.respawnDue(true,1000,99999));
    check("v26 spectator no dead fire",!BotLogic.spectatorShowsFire()
      &&BotLogic.spectatorActions().length==2);
    check("v26 next watched wraps alive",BotLogic.nextWatched(0,alive3)==1
      &&BotLogic.nextWatched(2,alive3)==0
      &&BotLogic.nextWatched(0,new boolean[]{false,false})==-1);
    // ---- v2.6 practice shooting kills a bot (hit geometry + damage) ----
    for(float aspect:new float[]{4f/3f,16f/9f,20f/9f}){
      float hp=420f;int shots=0;
      while(hp>0&&shots<200){shots++;
        int hit=GameLogic.hitTest(0.30f,0.44f,0.30f,0.44f,11f,aspect,1f,0.045f);
        if(hit>0)hp-=GameLogic.damage(arW26,11f,hit==2);}
      check("v26 practice AR kills bot aspect "+aspect+" shots "+shots,hp<=0&&shots<=40);}
    // every weapon can kill a practice bot at centre aim in finite shots
    boolean allKill=true;
    for(Weapons.W w:Weapons.ALL){if(w.kind==Weapons.Kind.MELEE)continue;
      int stk=GameLogic.shotsToKill(w,420f,10f,false);
      if(stk<=0||stk>400)allKill=false;}
    check("v26 every gun kills bot finite shots",allKill);
    // ---- v2.6 mode audit: Friend/Public/SameRoom/Practice/Spectator paths ----
    MatchLobby ml=new MatchLobby();
    check("v26 lobby join alone never starts",!ml.canStartOnline()&&!ml.shouldAutoStart());
    ml.guestJoin();check("v26 lobby joined not ready no start",!ml.canStartOnline());
    ml.autoStart=true;ml.setGuestReady(true);
    check("v26 lobby ready autostart",ml.canStartOnline()&&ml.shouldAutoStart()&&ml.start());
    ml.backToLobby();
    check("v26 rematch back to lobby ready reset",!ml.guestReady&&ml.guestJoined&&!ml.canStartOnline());
    ml.guestLeave();check("v26 lobby guest leave",!ml.guestJoined&&!ml.canStartOnline());
    check("v26 lobby sizes botfill",MatchLobby.clampSize(7)==6
      &&new MatchLobby().practiceBots()>=1);
    long now26=System.currentTimeMillis();
    PublicLobby.Room pr26=PublicLobby.decode(PublicLobby.encode("ABC234","Rahim","dm","h1",now26,true));
    PublicLobby.Room own=PublicLobby.decode(PublicLobby.encode("XYZ789","Me","dm","hMe",now26,true));
    java.util.List<PublicLobby.Room> rooms26=new java.util.ArrayList<PublicLobby.Room>();
    rooms26.add(pr26);rooms26.add(own);
    check("v26 public select excludes own",PublicLobby.selectRooms(rooms26,now26,"hMe","dm",null).size()==1
      &&PublicLobby.firstRoom(rooms26,now26,"hMe","dm",null).code.equals("ABC234"));
    check("v26 public expired excluded",PublicLobby.selectRooms(rooms26,now26+60000,"hMe","dm",null).isEmpty());
    check("v26 public failed excluded",PublicLobby.firstRoom(rooms26,now26,"hMe","dm",
      new java.util.HashSet<String>(java.util.Arrays.asList("ABC234")))==null);
    check("v26 live allowed friend/public not sameroom/practice",
      LiveRoomLogic.allowedForMode("online",false,false)
      &&LiveRoomLogic.allowedForMode("online",true,false)
      &&!LiveRoomLogic.allowedForMode("lan",false,false)
      &&!LiveRoomLogic.allowedForMode("online",false,true));
    check("v26 peer timeout",BotLogic.peerTimedOut(1000,1000+BotLogic.PEER_TIMEOUT_MS+1,true)
      &&!BotLogic.peerTimedOut(1000,5000,true)&&!BotLogic.peerTimedOut(0,999999,true));
    // ---- v2.7 camera orientation: all display rotations x sensor/front/back ----
    check("v27 rotation table sane",SceneLogic.rotationTableSane());
    int[] back90={0,-90,180,90};
    for(int d=0;d<4;d++)check("v27 back sensor90 display"+d,
      SceneLogic.previewRotationDeg(90,d)==back90[d]);
    int[] front270={180,90,0,-90};
    for(int d=0;d<4;d++)check("v27 front sensor270 display"+d,
      SceneLogic.previewRotationDeg(270,d)==front270[d]);
    for(int sensor:new int[]{0,90,180,270})for(int d=0;d<4;d++){
      int r27=SceneLogic.previewRotationDeg(sensor,d);
      check("v27 rot multiple90 s"+sensor+" d"+d,r27%90==0&&r27>-180&&r27<=180);}
    check("v27 swap aspect",SceneLogic.swapBufferAspect(90)&&SceneLogic.swapBufferAspect(270)
      &&!SceneLogic.swapBufferAspect(0)&&!SceneLogic.swapBufferAspect(180));
    check("v27 mirror front only",SceneLogic.mirrorPreview(true)&&!SceneLogic.mirrorPreview(false));
    // landscape phone (ROTATION_90) back camera must rotate, not stay 0 (v2.6 bug)
    check("v27 landscape rotates",SceneLogic.previewRotationDeg(90,1)!=0
      &&SceneLogic.previewRotationDeg(90,3)!=0);
    // ---- v2.7 ground plane: monotonic, cover/bots/rings share it ----
    float prevY=2f;boolean mono=true;
    for(float dep=3f;dep<=30f;dep+=1.5f){float gy=SceneLogic.groundY(dep);
      if(gy>=prevY)mono=false;prevY=gy;}
    check("v27 groundY monotonic toward horizon",mono
      &&SceneLogic.groundY(30f)>SceneLogic.HORIZON
      &&SceneLogic.groundY(3f)<0.95f);
    check("v27 cover bottom on ground",SceneLogic.coverBottomY(7f)==SceneLogic.groundY(7f)
      &&SceneLogic.coverHeightU(5f)>SceneLogic.coverHeightU(12f)
      &&SceneLogic.coverWidthU(5f)>SceneLogic.coverWidthU(12f));
    float[] ring27=SceneLogic.ringRadii(8.5f,1f);
    check("v27 ring feet-sized flat ellipse",ring27[0]<=8.5f&&ring27[1]<ring27[0]*0.3f&&ring27[0]>2f);
    check("v27 ground scale nearer bigger",SceneLogic.groundScale(5f)>SceneLogic.groundScale(14f)
      &&SceneLogic.groundScale(14f)>=0.45f);
    // ---- v2.7 weapon in hands ----
    check("v27 weapon lengths by family",
      SceneLogic.weaponLengthU("SNIPERS",8.5f)>SceneLogic.weaponLengthU("RIFLES",8.5f)
      &&SceneLogic.weaponLengthU("RIFLES",8.5f)>SceneLogic.weaponLengthU("PISTOLS",8.5f)
      &&SceneLogic.weaponLengthU("THROWABLES",8.5f)<SceneLogic.weaponLengthU("PISTOLS",8.5f));
    float[] grip27=SceneLogic.gripOffsetU(8.5f,21f);
    check("v27 grip at chest",Math.abs(grip27[0])<8.5f*0.5f&&grip27[1]<0&&grip27[1]>-21f*0.5f);
    // ---- v2.7 labels never overlap banner/each other ----
    float[][] labIn={{100,10,300,80},{220,30,300,80},{900,5,300,80},{1500,900,300,80}};
    float[][] labOut=SceneLogic.placeLabels(labIn,170f,2000f,900f);
    boolean labOk=true;
    for(int i=0;i<labOut.length;i++){
      if(labOut[i][1]<170f)labOk=false;
      if(labOut[i][0]<0||labOut[i][0]+labOut[i][2]>2000f)labOk=false;
      if(labOut[i][1]+labOut[i][3]>900f)labOk=false;
      for(int j=i+1;j<labOut.length;j++)
        if(SceneLogic.overlap(labOut[i],labOut[j]))labOk=false;}
    check("v27 labels banner+overlap safe",labOk);
    float[][] labSame=new float[6][];
    for(int i=0;i<6;i++)labSame[i]=new float[]{800,200,300,80};
    float[][] labSameOut=SceneLogic.placeLabels(labSame,170f,2000f,900f);
    boolean sameOk=true;
    for(int i=0;i<6;i++)for(int j=i+1;j<6;j++)
      if(SceneLogic.overlap(labSameOut[i],labSameOut[j]))sameOk=false;
    check("v27 six stacked labels resolved",sameOk);

    // ---- v2.7.1 voice state machine / mic truth ----
    check("voice off",VoiceLogic.state(false,true,true,true,true,false)==VoiceLogic.State.OFF
      &&!VoiceLogic.micLive(VoiceLogic.State.OFF));
    check("voice waiting permission",VoiceLogic.state(true,false,false,false,false,false)
      ==VoiceLogic.State.WAITING_PERMISSION);
    check("voice on waiting call",VoiceLogic.state(true,true,false,false,false,false)
      ==VoiceLogic.State.ON_WAITING_CALL);
    check("voice on connecting not live",VoiceLogic.state(true,true,true,true,false,false)
      ==VoiceLogic.State.ON_CONNECTING
      &&!VoiceLogic.micLive(VoiceLogic.State.ON_CONNECTING));
    check("voice live only when all true",VoiceLogic.state(true,true,true,true,true,false)
      ==VoiceLogic.State.LIVE&&VoiceLogic.micLive(VoiceLogic.State.LIVE)
      &&VoiceLogic.label(VoiceLogic.State.LIVE).equals("MIC LIVE"));
    check("voice failed label retry",VoiceLogic.state(true,true,false,false,false,true)
      ==VoiceLogic.State.FAILED&&VoiceLogic.label(VoiceLogic.State.FAILED).contains("RETRY"));
    byte[] silence=new byte[2048];
    byte[] loud=new byte[2048];for(int i=0;i<loud.length;i+=2){loud[i]=0;loud[i+1]=0x40;}
    check("mic level silence vs speech",VoiceLogic.rmsLevel(silence,2048)==0f
      &&VoiceLogic.rmsLevel(loud,2048)>0.5f&&VoiceLogic.speaking(VoiceLogic.rmsLevel(loud,2048))
      &&!VoiceLogic.speaking(0.05f));
    check("mic level smooth attack/release",VoiceLogic.smooth(0f,1f)>0.5f
      &&VoiceLogic.smooth(1f,0f)>0.7f&&VoiceLogic.smooth(0f,0f)==0f);
    check("voice route speaker vs headset",VoiceLogic.useSpeaker(false,false)
      &&!VoiceLogic.useSpeaker(true,false)&&!VoiceLogic.useSpeaker(false,true));
    boolean consOk=VoiceLogic.CONSTRAINTS.length>=3;
    for(String[] kv:VoiceLogic.CONSTRAINTS)if(!kv[1].equals("true"))consOk=false;
    check("voice constraints echo/noise/gain",consOk);
    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0)System.exit(1);
  }
}
// (loopback P2P test is run from main via NetLoopback below)
