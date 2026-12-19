package com.shahriar.tagarena;
import java.io.*;import java.net.*;import java.util.*;
import javax.net.ssl.SSLSocketFactory;
/** No-database transport (v2).
    - LAN: UDP broadcast discovery by room code, then direct UDP game packets.
    - Far online / Auto Public: ephemeral signaling via public MQTT brokers (nothing stored,
      QoS0, non-retained), direct UDP hole-punch PREFERRED, and an AUTOMATIC game-data relay
      over the same ephemeral MQTT topics when NAT/UDP blocks direct connection. Multiple
      brokers (plain + TLS) are tried. Every game message carries a unique id and is
      de-duplicated, so direct+relay can never double-apply a hit. No account, no database. */
public final class NetPeer {
  public interface Listener{void onMessage(String msg);void onStatus(String s);void onConnected(String peerName);void onError(String s);}
  private final Listener cb; private DatagramSocket sock;
  private volatile boolean running=false,connected=false,connectedFired=false;
  private volatile boolean directConnected=false,relayConnected=false;
  private InetAddress peerAddr; private int peerPort; private Thread rxThread,punchThread;
  public String myName="Player",peerName="Opponent",roomCode="",mode="lan";
  public volatile String transport="none";
  private final String senderId="s"+Long.toHexString(new Random().nextLong()&0x7fffffffffffffffL);
  private long seq=0; private final GameLogic.MsgDedup dedup=new GameLogic.MsgDedup(1024);
  public NetPeer(Listener cb){this.cb=cb;}
  public boolean isConnected(){return connected;}
  public boolean isDirect(){return directConnected;}
  public boolean isRelay(){return relayConnected&&!directConnected;}

  public void open()throws Exception{ if(sock==null||sock.isClosed()){sock=new DatagramSocket();sock.setSoTimeout(400);} running=true; startRx(); }
  public int localPort(){return sock==null?0:sock.getLocalPort();}
  public String localIp(){try{Enumeration<NetworkInterface> e=NetworkInterface.getNetworkInterfaces();
    while(e.hasMoreElements()){NetworkInterface n=e.nextElement();if(!n.isUp()||n.isLoopback())continue;
      Enumeration<InetAddress> a=n.getInetAddresses();while(a.hasMoreElements()){InetAddress i=a.nextElement();
        if(i instanceof Inet4Address)return i.getHostAddress();}}}catch(Exception ex){}return "127.0.0.1";}

  public static byte[] stunRequest(byte[] tid){byte[] r=new byte[20];r[0]=0;r[1]=1;r[4]=0x21;r[5]=0x12;r[6]=(byte)0xA4;r[7]=0x42;System.arraycopy(tid,0,r,8,12);return r;}
  public static String[] parseStun(byte[] d,int len){
    try{int pos=20;while(pos+4<=len){int type=((d[pos]&0xff)<<8)|(d[pos+1]&0xff);int alen=((d[pos+2]&0xff)<<8)|(d[pos+3]&0xff);
      if((type==0x0020||type==0x0001)&&alen>=8&&d[pos+5]==1){
        int port=((d[pos+6]&0xff)<<8)|(d[pos+7]&0xff);
        int[] ip=new int[4];for(int i=0;i<4;i++)ip[i]=d[pos+8+i]&0xff;
        if(type==0x0020){port^=0x2112;ip[0]^=0x21;ip[1]^=0x12;ip[2]^=0xA4;ip[3]^=0x42;}
        return new String[]{ip[0]+"."+ip[1]+"."+ip[2]+"."+ip[3],String.valueOf(port)};}
      pos+=4+((alen+3)&~3);} }catch(Exception e){}
    return null;}
  public String[] discoverPublic()throws Exception{
    byte[] tid=new byte[12];new Random().nextBytes(tid);byte[] req=stunRequest(tid);
    String[][] servers={{"stun.l.google.com","19302"},{"stun1.l.google.com","19302"},{"stun.cloudflare.com","3478"},{"stun.nextcloud.com","443"}};
    for(String[] s:servers){try{InetAddress a=InetAddress.getByName(s[0]);int p=Integer.parseInt(s[1]);
      sock.send(new DatagramPacket(req,req.length,a,p));
      long end=System.currentTimeMillis()+2200;byte[] buf=new byte[1024];
      while(System.currentTimeMillis()<end){try{DatagramPacket dp=new DatagramPacket(buf,buf.length);sock.receive(dp);
        String[] r=parseStun(buf,dp.getLength());if(r!=null)return r;}catch(SocketTimeoutException te){}}
    }catch(Exception e){}}
    return null;}

  public static byte[] mqttPacket(int type,byte[] payload){ByteArrayOutputStream o=new ByteArrayOutputStream();o.write(type);
    int n=payload.length;do{int b=n%128;n/=128;if(n>0)b|=0x80;o.write(b);}while(n>0);o.write(payload,0,payload.length);return o.toByteArray();}
  public static byte[] mqttString(String s){byte[] b=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    byte[] o=new byte[2+b.length];o[0]=(byte)(b.length>>8);o[1]=(byte)b.length;System.arraycopy(b,0,o,2,b.length);return o;}
  static byte[] concat(byte[]...parts){ByteArrayOutputStream o=new ByteArrayOutputStream();for(byte[] p:parts)o.write(p,0,p.length);return o.toByteArray();}
  public static final String[][] BROKERS={
    {"broker.hivemq.com","1883","0"},{"broker.emqx.io","1883","0"},
    {"broker.hivemq.com","8883","1"},{"broker.emqx.io","8883","1"},
    {"test.mosquitto.org","1883","0"},{"mqtt.eclipseprojects.io","1883","0"}};
  static final class Mqtt{
    Socket sock;OutputStream out;InputStream in;String broker;
    synchronized void publish(String topic,String payload)throws Exception{
      out.write(mqttPacket(0x30,concat(mqttString(topic),payload.getBytes(java.nio.charset.StandardCharsets.UTF_8))));out.flush();}
    synchronized void ping()throws Exception{out.write(new byte[]{(byte)0xC0,0});out.flush();}
    void close(){try{if(sock!=null)sock.close();}catch(Exception e){}}
  }
  private Mqtt mqttConnect(String[] broker,String subTopic)throws Exception{
    Mqtt m=new Mqtt();m.broker=broker[0]+":"+broker[1];
    m.sock=broker[2].equals("1")?SSLSocketFactory.getDefault().createSocket():new Socket();
    m.sock.connect(new InetSocketAddress(broker[0],Integer.parseInt(broker[1])),6000);
    m.sock.setSoTimeout(9000);
    m.out=m.sock.getOutputStream();m.in=m.sock.getInputStream();
    String cid="tagarena-"+Math.abs(new Random().nextInt(999999999));
    m.out.write(mqttPacket(0x10,concat(mqttString("MQTT"),new byte[]{4,2,0,60},mqttString(cid))));m.out.flush();
    int[] pkt=readMqtt(m.in); if(pkt==null||pkt[0]!=2)throw new IOException("relay refused connection");
    if(subTopic!=null){
      m.out.write(mqttPacket(0x82,concat(new byte[]{0,1},mqttString(subTopic),new byte[]{0})));m.out.flush();
      readMqtt(m.in);
    }
    m.sock.setSoTimeout(0);
    return m;
  }
  public interface SignalCb{void onSignal(String payload);}
  private volatile boolean mqttRun=false; private Mqtt signalMqtt;
  public void mqttSignal(final String topicPub,final String topicSub,final String myPayload,final SignalCb scb){
    mqttRun=true;
    new Thread(new Runnable(){public void run(){
      for(String[] broker:BROKERS){if(!mqttRun||connected)return;try{
        cb.onStatus("Connecting to online relay "+broker[0]+" (nothing stored)...");
        final Mqtt m=mqttConnect(broker,topicSub);signalMqtt=m;
        Thread pub=new Thread(new Runnable(){public void run(){
          while(mqttRun&&!connected){try{m.publish(topicPub,myPayload);Thread.sleep(2500);}catch(Exception e){return;}}}});
        pub.setDaemon(true);pub.start();
        cb.onStatus("Room "+roomCode+" open ONLINE. Waiting for friend to join with this code...");
        while(mqttRun&&!connected){Object[] msg=readMqttMsg(m.in);if(msg==null)break;
          String payload=(String)msg[1]; if(payload!=null&&!payload.equals(myPayload))scb.onSignal(payload);}
        return;
      }catch(Exception e){if(mqttRun&&!connected)cb.onStatus("Relay "+broker[0]+":"+broker[1]+" failed ("+e.getMessage()+"), trying next...");}}
      if(mqttRun&&!connected)cb.onError("Could not reach any online relay. Check internet, or use MANUAL INVITE / SAME ROOM WiFi.");
    }}).start();
  }
  public void stopMqtt(){mqttRun=false;if(signalMqtt!=null)signalMqtt.close();signalMqtt=null;}

  private volatile boolean relayRun=false; private Mqtt relayMqtt;
  private String relayPubTopic="",relaySubTopic="";
  public void startRelay(final boolean amHost){
    if(relayRun)return;relayRun=true;
    relayPubTopic=GameLogic.relayTopic(roomCode,amHost?"host":"guest");
    relaySubTopic=GameLogic.relayTopic(roomCode,amHost?"guest":"host");
    new Thread(new Runnable(){public void run(){
      int attempt=0;
      while(relayRun&&running){
        for(String[] broker:BROKERS){
          if(!relayRun||!running)return;
          try{
            final Mqtt m=mqttConnect(broker,relaySubTopic);relayMqtt=m;attempt=0;
            if(!connected)cb.onStatus("Online relay ready ("+broker[0]+") — connecting to friend...");
            Thread hello=new Thread(new Runnable(){public void run(){
              while(relayRun&&relayMqtt==m){try{
                if(!directConnected)m.publish(relayPubTopic,"HELLO|"+myName+"|"+roomCode);
                else m.ping();
                Thread.sleep(connected?20000:1800);}catch(Exception e){return;}}}});
            hello.setDaemon(true);hello.start();
            while(relayRun&&relayMqtt==m){
              Object[] msg=readMqttMsg(m.in);if(msg==null)break;
              String payload=(String)msg[1];if(payload!=null)handleIncoming(payload,"relay");
            }
            m.close();
            if(relayRun&&running&&!directConnected)cb.onStatus("Online relay dropped — reconnecting...");
          }catch(Exception e){
            if(relayRun&&running&&!connected)
              cb.onStatus("Relay "+broker[0]+":"+broker[1]+" failed ("+e.getMessage()+"), trying next...");
          }
        }
        attempt++;
        try{Thread.sleep(Math.min(12000L,2500L*attempt));}catch(Exception e){return;}
      }
    }}).start();
  }
  public void stopRelay(){relayRun=false;if(relayMqtt!=null)relayMqtt.close();relayMqtt=null;}

  public interface TopicCb{void onTopicMessage(String topic,String payload);}
  public interface PayloadSupplier{String get();}
  private Mqtt publicMqtt; private volatile boolean publicRun=false;
  public void mqttPublic(final String topic,final PayloadSupplier supplier,final long republishMs,final TopicCb tcb){
    stopPublic();publicRun=true;
    new Thread(new Runnable(){public void run(){
      int attempt=0;
      while(publicRun){
        boolean anyBroker=false;
        for(String[] broker:BROKERS){
          if(!publicRun)return;
          try{
            cb.onStatus("Connecting to public lobby relay "+broker[0]+" (announcements expire, nothing stored)...");
            final Mqtt m=mqttConnect(broker,topic);publicMqtt=m;anyBroker=true;attempt=0;
            Thread pub=new Thread(new Runnable(){public void run(){
              while(publicRun&&publicMqtt==m){
                try{
                  String payload=supplier==null?null:supplier.get();
                  if(payload!=null)m.publish(topic,payload);else m.ping();
                  Thread.sleep(payload!=null?Math.max(1000L,republishMs):20000L);
                }catch(Exception e){return;}
              }}});
            pub.setDaemon(true);pub.start();
            while(publicRun&&publicMqtt==m){
              Object[] msg=readMqttMsg(m.in);if(msg==null)break;
              if(msg[1]!=null&&msg[2]!=null)tcb.onTopicMessage((String)msg[2],(String)msg[1]);
            }
            m.close();
            if(!publicRun)return;
            cb.onStatus("Public lobby relay disconnected — reconnecting...");
          }catch(Exception e){
            if(!publicRun)return;
            cb.onStatus("Public relay "+broker[0]+":"+broker[1]+" failed ("+e.getMessage()+"), trying next...");
          }
        }
        if(!publicRun)return;
        attempt++;
        if(!anyBroker&&attempt>=2)
          cb.onError("Could not reach the public lobby relay. Check internet, tap SEARCH AGAIN, or use ONLINE FAR / MANUAL INVITE.");
        try{Thread.sleep(Math.min(15000L,3000L*attempt));}catch(Exception e){return;}
      }
    }}).start();
  }
  public void stopPublic(){publicRun=false;if(publicMqtt!=null)publicMqtt.close();publicMqtt=null;}
  // ---------- v2.2 social client: profile sync + chat on ephemeral topics ----------
  public static byte[] mqttSubscribePacket(int packetId,String[] topics){
    java.io.ByteArrayOutputStream body=new java.io.ByteArrayOutputStream();
    body.write((packetId>>8)&0xFF);body.write(packetId&0xFF);
    for(String t:topics){byte[] ts=mqttString(t);body.write(ts,0,ts.length);body.write(0);}
    return mqttPacket(0x82,body.toByteArray());}
  private Mqtt socialMqtt; private volatile boolean socialRun=false,socialConnected=false;
  private String[] socialTopics=new String[0];
  public boolean isSocialConnected(){return socialConnected&&socialMqtt!=null;}
  public synchronized boolean socialPublish(String topic,String payload){
    if(!isSocialConnected())return false;
    try{socialMqtt.publish(topic,payload);return true;}
    catch(Exception e){socialConnected=false;return false;}}
  public void socialSetTopics(String[] topics,TopicCb tcb){
    String[] next=topics==null?new String[0]:topics;
    if(socialRun&&java.util.Arrays.equals(socialTopics,next))return;
    socialTopics=next;socialStart(tcb);}
  public void socialStart(final TopicCb tcb){
    socialStop();socialRun=true;
    final String[] topics=socialTopics;
    new Thread(new Runnable(){public void run(){
      int attempt=0;
      while(socialRun){
        for(String[] broker:BROKERS){
          if(!socialRun)return;
          try{
            Mqtt m=new Mqtt();m.broker=broker[0]+":"+broker[1];
            m.sock=broker[2].equals("1")?SSLSocketFactory.getDefault().createSocket():new Socket();
            m.sock.connect(new InetSocketAddress(broker[0],Integer.parseInt(broker[1])),6000);
            m.sock.setSoTimeout(9000);
            m.out=m.sock.getOutputStream();m.in=m.sock.getInputStream();
            String cid="tagarena-social-"+Math.abs(new Random().nextInt(999999999));
            m.out.write(mqttPacket(0x10,concat(mqttString("MQTT"),new byte[]{4,2,0,60},mqttString(cid))));
            m.out.flush();
            int[] pkt=readMqtt(m.in);if(pkt==null||pkt[0]!=2)throw new IOException("relay refused connection");
            if(topics.length>0){
              m.out.write(mqttSubscribePacket(7,topics));m.out.flush();readMqtt(m.in);}
            m.sock.setSoTimeout(0);
            socialMqtt=m;socialConnected=true;attempt=0;
            cb.onStatus("Social relay connected ("+broker[0]+") — profile sync + chat live, nothing stored.");
            final Mqtt fm=m;
            Thread ping=new Thread(new Runnable(){public void run(){
              while(socialRun&&socialMqtt==fm){
                try{Thread.sleep(25000);fm.ping();}catch(Exception e){return;}}}});
            ping.setDaemon(true);ping.start();
            while(socialRun&&socialMqtt==fm){
              Object[] msg=readMqttMsg(m.in);if(msg==null)break;
              if(msg[1]!=null&&msg[2]!=null)tcb.onTopicMessage((String)msg[2],(String)msg[1]);}
            socialConnected=false;m.close();
            if(!socialRun)return;
            cb.onStatus("Social relay dropped — reconnecting (chat queues safely)...");
          }catch(Exception e){
            socialConnected=false;
            if(!socialRun)return;
          }
        }
        if(!socialRun)return;
        attempt++;
        try{Thread.sleep(Math.min(20000L,3000L*attempt));}catch(Exception e){return;}
      }}}).start();}
  public void socialStop(){socialRun=false;socialConnected=false;
    if(socialMqtt!=null)socialMqtt.close();socialMqtt=null;}

  public boolean isPublicRunning(){return publicRun;}
  private int[] readMqtt(InputStream in)throws Exception{Object[] m=readMqttMsg(in);return m==null?null:new int[]{(Integer)m[0]};}
  private Object[] readMqttMsg(InputStream in)throws Exception{
    int type=in.read();if(type<0)return null;int mult=1,len=0,b,guard=0;
    do{b=in.read();if(b<0)return null;len+=(b&127)*mult;mult*=128;if(++guard>4)return null;}while((b&128)!=0);
    if(len<0||len>262144)return null;
    byte[] body=new byte[len];int got=0;while(got<len){int r=in.read(body,got,len-got);if(r<0)return null;got+=r;}
    String payload=null,topic=null;
    if((type&0xF0)==0x30&&len>2){int tl=((body[0]&0xff)<<8)|(body[1]&0xff);
      if(2+tl<=len){topic=new String(body,2,tl,java.nio.charset.StandardCharsets.UTF_8);
        payload=new String(body,2+tl,len-2-tl,java.nio.charset.StandardCharsets.UTF_8);}}
    return new Object[]{type>>4,payload,topic};}

  public static String lanAnnouncement(String code,int port,String name){
    return "TAGARENA-HOST|"+code+"|"+port+"|"+name.replace("|"," ");}
  /** returns {code,port,name} or null. Pure: JVM-tested discovery parsing. */
  public static String[] parseLanAnnouncement(String m){
    if(m==null)return null;String[] p=m.split("\\|");
    if(p.length<4||!p[0].equals("TAGARENA-HOST")||!GameLogic.validRoomCode(p[1]))return null;
    try{int port=Integer.parseInt(p[2]);if(port<1||port>65535)return null;}catch(Exception e){return null;}
    return new String[]{p[1].toUpperCase(java.util.Locale.US),p[2],p[3]};}
  public void lanHost(){mode="lan";new Thread(new Runnable(){public void run(){
    cb.onStatus("Room "+roomCode+" open on this WiFi/hotspot (offline LAN). Friend: JOIN and enter the code.");
    while(running&&!connected){try{DatagramSocket bs=new DatagramSocket();bs.setBroadcast(true);
      String m=lanAnnouncement(roomCode,localPort(),myName);byte[] d=m.getBytes(java.nio.charset.StandardCharsets.UTF_8);
      bs.send(new DatagramPacket(d,d.length,InetAddress.getByName("255.255.255.255"),47811));bs.close();
      Thread.sleep(900);}catch(Exception e){try{Thread.sleep(900);}catch(Exception x){}}}}}).start();}
  public void lanJoin(){mode="lan";new Thread(new Runnable(){public void run(){
    cb.onStatus("Searching this WiFi/hotspot for room "+roomCode+" ...");
    try{DatagramSocket ls=new DatagramSocket(47811);ls.setSoTimeout(15000);byte[] buf=new byte[512];
      long end=System.currentTimeMillis()+15000;
      while(System.currentTimeMillis()<end&&!connected){DatagramPacket dp=new DatagramPacket(buf,buf.length);ls.receive(dp);
        String m=new String(buf,0,dp.getLength(),java.nio.charset.StandardCharsets.UTF_8);
        String[] p=parseLanAnnouncement(m);
        if(p!=null&&p[0].equalsIgnoreCase(roomCode)){
          peerName=p[2];setPeer(dp.getAddress().getHostAddress(),Integer.parseInt(p[1]));ls.close();return;}}
      ls.close();if(!connected)cb.onError("Room not found on this WiFi. Same WiFi/hotspot? Host room open? Then retry — or use ONLINE FAR.");
    }catch(Exception e){if(!connected)cb.onError("Search failed: "+e.getMessage()+" — check WiFi and retry.");}}}).start();}

  public void setPeer(String ip,int port){
    try{peerAddr=InetAddress.getByName(ip);peerPort=port;}catch(Exception e){cb.onError("Bad peer address");return;}
    if(!connected)cb.onStatus("Found friend — trying direct connection (relay backup is on)...");
    if(punchThread!=null)punchThread.interrupt();
    punchThread=new Thread(new Runnable(){public void run(){
      long end=System.currentTimeMillis()+60000;
      while(running&&System.currentTimeMillis()<end){sendRawUdp("HELLO|"+myName+"|"+roomCode);
        try{Thread.sleep(directConnected?5000:350);}catch(Exception e){return;}}
    }});punchThread.setDaemon(true);punchThread.start();}

  private void markConnected(String via){
    boolean wasDirect=directConnected;
    if(via.equals("direct")||via.equals("lan"))directConnected=true;
    if(via.equals("relay"))relayConnected=true;
    connected=true;
    transport=directConnected?(mode.equals("lan")?"lan":"direct"):"relay";
    stopMqtt();
    if(!connectedFired){connectedFired=true;cb.onConnected(peerName);}
    else if(directConnected&&!wasDirect)
      cb.onStatus("Direct connection established — switched from relay to direct (faster).");
  }
  private void handleIncoming(String m,String via){
    if(m.startsWith("HELLO|")){String[] p=m.split("\\|");
      if(p.length>1)peerName=p[1];
      boolean first=!connected;
      markConnected(via);
      if(via.equals("relay")&&relayMqtt!=null){try{relayMqtt.publish(relayPubTopic,"HELLOACK|"+myName);}catch(Exception e){}}
      else sendRawUdp("HELLOACK|"+myName);
      if(first)cb.onStatus(via.equals("relay")
        ?"Connected ONLINE via relay (direct was blocked by network) — game on!"
        :"Connected directly phone-to-phone — game on!");
    }else if(m.startsWith("HELLOACK|")){String[] p=m.split("\\|");if(p.length>1)peerName=p[1];
      markConnected(via);
    }else if(m.startsWith("M|")){
      int i1=m.indexOf('|',2);if(i1<0)return;int i2=m.indexOf('|',i1+1);if(i2<0)return;
      String id=m.substring(2,i2);
      if(id.startsWith(senderId+"-"))return;
      if(!dedup.accept(id))return;
      cb.onMessage(m.substring(i2+1));
    }else cb.onMessage(m);
  }
  private void startRx(){if(rxThread!=null&&rxThread.isAlive())return;
    rxThread=new Thread(new Runnable(){public void run(){byte[] buf=new byte[4096];
      while(running){try{DatagramPacket dp=new DatagramPacket(buf,buf.length);sock.receive(dp);
        String m=new String(buf,0,dp.getLength(),java.nio.charset.StandardCharsets.UTF_8);
        if(m.startsWith("HELLO|")||m.startsWith("HELLOACK|")){
          if(peerAddr==null||!dp.getAddress().equals(peerAddr)||dp.getPort()!=peerPort){
            peerAddr=dp.getAddress();peerPort=dp.getPort();}
          handleIncoming(m,mode.equals("lan")?"lan":"direct");
        }else handleIncoming(m,"direct");
      }catch(SocketTimeoutException te){}catch(Exception e){if(running){try{Thread.sleep(200);}catch(Exception x){}}}}}});
    rxThread.setDaemon(true);rxThread.start();}
  public void send(String msg){
    String wrapped="M|"+senderId+"-"+(++seq)+"|"+msg;
    if(directConnected&&peerAddr!=null){sendRawUdp(wrapped);return;}
    if(relayRun&&relayMqtt!=null){try{relayMqtt.publish(relayPubTopic,wrapped);return;}catch(Exception e){}}
    if(peerAddr!=null)sendRawUdp(wrapped);
  }
  private void sendRawUdp(String msg){if(sock==null||peerAddr==null)return;
    try{byte[] d=msg.getBytes(java.nio.charset.StandardCharsets.UTF_8);
      sock.send(new DatagramPacket(d,d.length,peerAddr,peerPort));}catch(Exception e){}}
  public void close(){running=false;connected=false;connectedFired=false;
    directConnected=false;relayConnected=false;transport="none";
    stopMqtt();stopPublic();stopRelay();
    if(punchThread!=null)punchThread.interrupt();
    try{if(sock!=null)sock.close();}catch(Exception e){}sock=null;peerAddr=null;}
}
