package com.shahriar.tagarena;
import java.util.*;
public class TestMain{
  static int pass=0,fail=0;
  static void check(String name,boolean cond){if(cond){pass++;System.out.println("PASS "+name);}else{fail++;System.out.println("FAIL "+name);}}
  static void near(String name,double a,double b,double eps){check(name+" ("+a+"~"+b+")",Math.abs(a-b)<=eps);}
  public static void main(String[] args){
    // weapons
    check("18 weapons",Weapons.ALL.size()==18);
    Set<String> ids=new HashSet<String>();for(Weapons.W w:Weapons.ALL)ids.add(w.id);
    check("unique weapon ids",ids.size()==18);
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
    check("cover reduction full",GameLogic.coverReduction(true,false,false,false)==0.70f);
    check("cover peek less",GameLogic.coverReduction(true,true,false,false)==0.35f);
    check("shield best capped",GameLogic.coverReduction(true,false,true,true)==0.80f);
    check("crouch reduction",GameLogic.coverReduction(false,false,true,false)==0.30f);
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
    check("weapon grid = 18",UiLayout.weaponGrid().size()==18);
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
    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0)System.exit(1);
  }
}
// (loopback P2P test is run from main via NetLoopback below)
