package com.shahriar.tagarena;
import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.*;
/** No-database P2P transport.
    - LAN: UDP broadcast discovery by room code, then direct UDP game packets.
    - Far online: STUN to learn public address, ephemeral signaling via a public MQTT broker
      (topic = room code, nothing stored, QoS0) OR manual invite-code exchange, then UDP
      hole-punching and direct peer-to-peer game packets. No account, no database. */
public final class NetPeer {
  public interface Listener{void onMessage(String msg);void onStatus(String s);void onConnected(String peerName);void onError(String s);}
  private final Listener cb; private DatagramSocket sock; private volatile boolean running=false,connected=false;
  private InetAddress peerAddr; private int peerPort; private Thread rxThread,punchThread;
  public String myName="Player",peerName="Opponent",roomCode="",mode="lan";
  public NetPeer(Listener cb){this.cb=cb;}
  public boolean isConnected(){return connected;}

  public void open()throws Exception{ if(sock==null||sock.isClosed()){sock=new DatagramSocket();sock.setSoTimeout(400);} running=true; startRx(); }
  public int localPort(){return sock==null?0:sock.getLocalPort();}
  public String localIp(){try{Enumeration<NetworkInterface> e=NetworkInterface.getNetworkInterfaces();
    while(e.hasMoreElements()){NetworkInterface n=e.nextElement();if(!n.isUp()||n.isLoopback())continue;
      Enumeration<InetAddress> a=n.getInetAddresses();while(a.hasMoreElements()){InetAddress i=a.nextElement();
        if(i instanceof Inet4Address)return i.getHostAddress();}}}catch(Exception ex){}return "127.0.0.1";}

  // ---- STUN (RFC 5389) ----
  public static byte[] stunRequest(byte[] tid){byte[] r=new byte[20];r[0]=0;r[1]=1;r[4]=0x21;r[5]=0x12;r[6]=(byte)0xA4;r[7]=0x42;System.arraycopy(tid,0,r,8,12);return r;}
  public static String[] parseStun(byte[] d,int len){ // returns {ip,port} from XOR-MAPPED-ADDRESS or MAPPED-ADDRESS
    try{int pos=20;while(pos+4<=len){int type=((d[pos]&0xff)<<8)|(d[pos+1]&0xff);int alen=((d[pos+2]&0xff)<<8)|(d[pos+3]&0xff);
      if((type==0x0020||type==0x0001)&&alen>=8&&d[pos+5]==1){
        int port=((d[pos+6]&0xff)<<8)|(d[pos+7]&0xff);
        int[] ip=new int[4];for(int i=0;i<4;i++)ip[i]=d[pos+8+i]&0xff;
        if(type==0x0020){port^=0x2112;ip[0]^=0x21;ip[1]^=0x12;ip[2]^=0xA4;ip[3]^=0x42;}
        return new String[]{ip[0]+"."+ip[1]+"."+ip[2]+"."+ip[3],String.valueOf(port)};}
      pos+=4+((alen+3)&~3);} }catch(Exception e){}
    return null;}
  public String[] discoverPublic()throws Exception{ // {ip,port} or null
    byte[] tid=new byte[12];new Random().nextBytes(tid);byte[] req=stunRequest(tid);
    String[][] servers={{"stun.l.google.com","19302"},{"stun1.l.google.com","19302"},{"stun.cloudflare.com","3478"}};
    for(String[] s:servers){try{InetAddress a=InetAddress.getByName(s[0]);int p=Integer.parseInt(s[1]);
      sock.send(new DatagramPacket(req,req.length,a,p));
      long end=System.currentTimeMillis()+2500;byte[] buf=new byte[1024];
      while(System.currentTimeMillis()<end){try{DatagramPacket dp=new DatagramPacket(buf,buf.length);sock.receive(dp);
        String[] r=parseStun(buf,dp.getLength());if(r!=null)return r;}catch(SocketTimeoutException te){}}
    }catch(Exception e){}}
    return null;}

  // ---- minimal MQTT 3.1.1 client (QoS0, anonymous public broker, ephemeral signaling only) ----
  public static byte[] mqttPacket(int type,byte[] payload){ByteArrayOutputStream o=new ByteArrayOutputStream();o.write(type);
    int n=payload.length;do{int b=n%128;n/=128;if(n>0)b|=0x80;o.write(b);}while(n>0);o.write(payload,0,payload.length);return o.toByteArray();}
  public static byte[] mqttString(String s){byte[] b=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    byte[] o=new byte[2+b.length];o[0]=(byte)(b.length>>8);o[1]=(byte)b.length;System.arraycopy(b,0,o,2,b.length);return o;}
  static byte[] concat(byte[]...parts){ByteArrayOutputStream o=new ByteArrayOutputStream();for(byte[] p:parts)o.write(p,0,p.length);return o.toByteArray();}
  private Socket mqtt; private volatile boolean mqttRun=false;
  public interface SignalCb{void onSignal(String payload);}
  public void mqttSignal(final String topicPub,final String topicSub,final String myPayload,final SignalCb scb){
    new Thread(new Runnable(){public void run(){
      String[] brokers={"broker.hivemq.com","broker.emqx.io","test.mosquitto.org"};
      for(String host:brokers){try{
        cb.onStatus("Connecting to signaling relay (no data stored)...");
        mqtt=new Socket();mqtt.connect(new InetSocketAddress(host,1883),6000);mqtt.setSoTimeout(8000);
        OutputStream out=mqtt.getOutputStream();InputStream in=mqtt.getInputStream();
        String cid="tagarena-"+roomCode+"-"+Math.abs(new Random().nextInt(999999));
        out.write(mqttPacket(0x10,concat(mqttString("MQTT"),new byte[]{4,2,0,60},mqttString(cid))));out.flush();
        int[] pkt=readMqtt(in); if(pkt==null||pkt[0]!=2)throw new IOException("relay refused");
        out.write(mqttPacket(0x82,concat(new byte[]{0,1},mqttString(topicSub),new byte[]{0})));out.flush();
        readMqtt(in); // suback
        mqtt.setSoTimeout(0); // wait for friend as long as needed
        mqttRun=true;
        final OutputStream fout=out;
        Thread pub=new Thread(new Runnable(){public void run(){ // republish until connected (peer may join later)
          while(mqttRun&&!connected){try{fout.write(mqttPacket(0x30,concat(mqttString(topicPub),myPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8))));fout.flush();Thread.sleep(2500);}catch(Exception e){return;}}}});
        pub.setDaemon(true);pub.start();
        cb.onStatus("Room "+roomCode+" open. Waiting for friend to join with this code...");
        while(mqttRun&&!connected){Object[] m=readMqttMsg(in);if(m==null)break;
          String payload=(String)m[1]; if(payload!=null&&!payload.equals(myPayload)){scb.onSignal(payload);}}
        return;
      }catch(Exception e){cb.onStatus("Relay "+host+" failed ("+e.getMessage()+"), trying next...");}}
      if(!connected)cb.onError("Could not reach signaling relay. Check internet, or use MANUAL INVITE CODE (works with no server at all).");
    }}).start();
  }
  public interface TopicCb{void onTopicMessage(String topic,String payload);}
  public interface PayloadSupplier{String get();}
  private Socket publicMqtt; private volatile boolean publicRun=false;
  /** Ephemeral public-lobby session: subscribes to one public topic and optionally
   *  republishes a non-retained announcement. Reconnects while active; stopPublic() ends it.
   *  Used only for Auto Public matchmaking — announcements expire, nothing is stored. */
  public void mqttPublic(final String topic,final PayloadSupplier supplier,final long republishMs,final TopicCb tcb){
    stopPublic();publicRun=true;
    new Thread(new Runnable(){public void run(){
      String[] brokers={"broker.hivemq.com","broker.emqx.io","test.mosquitto.org"};
      int attempt=0;
      while(publicRun){
        boolean anyBroker=false;
        for(String host:brokers){
          if(!publicRun)return;
          try{
            cb.onStatus("Connecting to public lobby relay (announcements expire, nothing stored)...");
            publicMqtt=new Socket();publicMqtt.connect(new InetSocketAddress(host,1883),6000);
            publicMqtt.setSoTimeout(10000);
            final OutputStream out=publicMqtt.getOutputStream();InputStream in=publicMqtt.getInputStream();
            String cid="tagarena-pub-"+Math.abs(new Random().nextInt(999999999));
            out.write(mqttPacket(0x10,concat(mqttString("MQTT"),new byte[]{4,2,0,60},mqttString(cid))));out.flush();
            int[] pkt=readMqtt(in);if(pkt==null||pkt[0]!=2)throw new IOException("relay refused connection");
            out.write(mqttPacket(0x82,concat(new byte[]{0,1},mqttString(topic),new byte[]{0})));out.flush();
            readMqtt(in); // suback
            anyBroker=true;attempt=0;
            final Socket sessionSock=publicMqtt;
            Thread pub=new Thread(new Runnable(){public void run(){
              while(publicRun&&publicMqtt==sessionSock&&!sessionSock.isClosed()){
                try{
                  String payload=supplier==null?null:supplier.get();
                  if(payload!=null)out.write(mqttPacket(0x30,concat(mqttString(topic),
                    payload.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
                  else out.write(new byte[]{(byte)0xC0,0}); // PINGREQ keepalive
                  out.flush();
                  Thread.sleep(payload!=null?Math.max(1000L,republishMs):20000L);
                }catch(Exception e){return;}
              }}});
            pub.setDaemon(true);pub.start();
            publicMqtt.setSoTimeout(0);
            while(publicRun&&publicMqtt==sessionSock){
              Object[] m=readMqttMsg(in);if(m==null)break;
              if(m[1]!=null&&m[2]!=null)tcb.onTopicMessage((String)m[2],(String)m[1]);
            }
            try{sessionSock.close();}catch(Exception ignored){}
            if(!publicRun)return;
            cb.onStatus("Public lobby relay disconnected — reconnecting...");
          }catch(Exception e){
            if(!publicRun)return;
            cb.onStatus("Public relay "+host+" failed ("+e.getMessage()+"), trying next...");
          }
        }
        if(!publicRun)return;
        attempt++;
        if(!anyBroker&&attempt>=2){
          cb.onError("Could not reach the public lobby relay. Check internet, tap SEARCH AGAIN, or use ONLINE FAR / MANUAL INVITE.");
          // keep retrying slowly in background until user cancels
        }
        try{Thread.sleep(Math.min(15000L,3000L*attempt));}catch(Exception e){return;}
      }
    }}).start();
  }
  public void stopPublic(){publicRun=false;try{if(publicMqtt!=null)publicMqtt.close();}catch(Exception e){}publicMqtt=null;}
  public boolean isPublicRunning(){return publicRun;}
  private int[] readMqtt(InputStream in)throws Exception{Object[] m=readMqttMsg(in);return m==null?null:new int[]{(Integer)m[0]};}
  private Object[] readMqttMsg(InputStream in)throws Exception{
    int type=in.read();if(type<0)return null;int mult=1,len=0,b;
    do{b=in.read();if(b<0)return null;len+=(b&127)*mult;mult*=128;}while((b&128)!=0);
    byte[] body=new byte[len];int got=0;while(got<len){int r=in.read(body,got,len-got);if(r<0)return null;got+=r;}
    String payload=null,topic=null;
    if((type&0xF0)==0x30&&len>2){int tl=((body[0]&0xff)<<8)|(body[1]&0xff);
      if(2+tl<=len){topic=new String(body,2,tl,java.nio.charset.StandardCharsets.UTF_8);
        payload=new String(body,2+tl,len-2-tl,java.nio.charset.StandardCharsets.UTF_8);}}
    return new Object[]{type>>4,payload,topic};}
  public void stopMqtt(){mqttRun=false;try{if(mqtt!=null)mqtt.close();}catch(Exception e){}}

  // ---- LAN discovery ----
  public void lanHost(){mode="lan";new Thread(new Runnable(){public void run(){
    cb.onStatus("Room "+roomCode+" open on this WiFi/hotspot. Friend: JOIN and enter the code.");
    while(running&&!connected){try{DatagramSocket bs=new DatagramSocket();bs.setBroadcast(true);
      String m="TAGARENA-HOST|"+roomCode+"|"+localPort()+"|"+myName;byte[] d=m.getBytes(java.nio.charset.StandardCharsets.UTF_8);
      bs.send(new DatagramPacket(d,d.length,InetAddress.getByName("255.255.255.255"),47811));bs.close();
      Thread.sleep(900);}catch(Exception e){try{Thread.sleep(900);}catch(Exception x){}}}}}).start();}
  public void lanJoin(){mode="lan";new Thread(new Runnable(){public void run(){
    cb.onStatus("Searching this WiFi/hotspot for room "+roomCode+" ...");
    try{DatagramSocket ls=new DatagramSocket(47811);ls.setSoTimeout(12000);byte[] buf=new byte[512];
      long end=System.currentTimeMillis()+12000;
      while(System.currentTimeMillis()<end&&!connected){DatagramPacket dp=new DatagramPacket(buf,buf.length);ls.receive(dp);
        String m=new String(buf,0,dp.getLength(),java.nio.charset.StandardCharsets.UTF_8);
        String[] p=m.split("\\|");if(p.length>=4&&p[0].equals("TAGARENA-HOST")&&p[1].equalsIgnoreCase(roomCode)){
          peerName=p[3];setPeer(dp.getAddress().getHostAddress(),Integer.parseInt(p[2]));ls.close();return;}}
      ls.close();if(!connected)cb.onError("Room not found on this WiFi. Same WiFi/hotspot? Host room open? Then retry.");
    }catch(Exception e){if(!connected)cb.onError("Search failed: "+e.getMessage()+" — check WiFi and retry.");}}}).start();}

  public void setPeer(String ip,int port){
    try{peerAddr=InetAddress.getByName(ip);peerPort=port;}catch(Exception e){cb.onError("Bad peer address");return;}
    cb.onStatus("Found peer "+ip+":"+port+" — punching direct connection...");
    if(punchThread!=null)punchThread.interrupt();
    punchThread=new Thread(new Runnable(){public void run(){
      long end=System.currentTimeMillis()+20000;
      while(running&&System.currentTimeMillis()<end){sendRaw("HELLO|"+myName+"|"+roomCode);
        try{Thread.sleep(connected?4000:350);}catch(Exception e){return;}}
      if(running&&!connected)cb.onError("Direct connection failed (network may block peer-to-peer / need TURN relay). Try same WiFi/hotspot, or another network, then retry.");
    }});punchThread.setDaemon(true);punchThread.start();}

  private void startRx(){if(rxThread!=null&&rxThread.isAlive())return;
    rxThread=new Thread(new Runnable(){public void run(){byte[] buf=new byte[2048];
      while(running){try{DatagramPacket dp=new DatagramPacket(buf,buf.length);sock.receive(dp);
        String m=new String(buf,0,dp.getLength(),java.nio.charset.StandardCharsets.UTF_8);
        if(m.startsWith("HELLO|")){String[] p=m.split("\\|");
          if(peerAddr==null||!dp.getAddress().equals(peerAddr)||dp.getPort()!=peerPort){peerAddr=dp.getAddress();peerPort=dp.getPort();}
          if(p.length>1)peerName=p[1];
          if(!connected){connected=true;stopMqtt();cb.onConnected(peerName);}
          sendRaw("HELLOACK|"+myName);
        }else if(m.startsWith("HELLOACK|")){String[] p=m.split("\\|");if(p.length>1)peerName=p[1];
          if(!connected){connected=true;stopMqtt();cb.onConnected(peerName);}}
        else cb.onMessage(m);
      }catch(SocketTimeoutException te){}catch(Exception e){if(running){try{Thread.sleep(200);}catch(Exception x){}}}}}});
    rxThread.setDaemon(true);rxThread.start();}
  public void send(String msg){sendRaw(msg);}
  private void sendRaw(String msg){if(sock==null||peerAddr==null)return;
    try{byte[] d=msg.getBytes(java.nio.charset.StandardCharsets.UTF_8);
      sock.send(new DatagramPacket(d,d.length,peerAddr,peerPort));}catch(Exception e){}}
  public void close(){running=false;connected=false;stopMqtt();stopPublic();
    try{if(sock!=null)sock.close();}catch(Exception e){}sock=null;peerAddr=null;}
}
