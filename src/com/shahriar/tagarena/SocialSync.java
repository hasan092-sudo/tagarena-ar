package com.shahriar.tagarena;
import java.util.*;
import java.security.MessageDigest;
/** v2.2 social sync + chat protocol. NO database, NO account: everything travels on
    ephemeral MQTT relay topics (QoS0, non-retained, nothing stored by any server) and
    history lives only on the two phones.
    - Profile auto-sync: updates on tagarena/profile/v1/<playerId>, authenticated with a
      secret that only exists inside the profile/friend code the two players exchanged.
    - Chat: DMs on a deterministic pair topic, match chat on a room topic; messages carry
      unique ids, are de-duplicated, ordered, acked, and queued while offline. */
public final class SocialSync{
  public static final int MAX_TEXT=500;
  public static final int MAX_PER_THREAD=200;

  public static String profileTopic(String playerId){
    return "tagarena/profile/v1/"+playerId;}
  public static String dmTopic(String idA,String idB){
    String a=idA.compareTo(idB)<=0?idA:idB, b=idA.compareTo(idB)<=0?idB:idA;
    return "tagarena/chat/v1/dm/"+a+"/"+b;}
  public static String roomChatTopic(String roomCode){
    return "tagarena/chat/v1/room/"+(roomCode==null?"":roomCode.trim().toUpperCase(Locale.US));}
  public static String threadKeyDm(String friendId){return "dm:"+friendId;}
  public static String threadKeyMatch(String roomCode){
    return "match:"+(roomCode==null?"":roomCode.trim().toUpperCase(Locale.US));}

  static String sha16(String s){
    try{MessageDigest md=MessageDigest.getInstance("SHA-256");
      byte[] h=md.digest(s.getBytes("UTF-8"));
      StringBuilder o=new StringBuilder();
      for(int i=0;i<8;i++)o.append(String.format(Locale.US,"%02x",h[i]&0xFF));
      return o.toString();
    }catch(Exception e){return "";}}
  static boolean constEq(String a,String b){
    if(a==null||b==null||a.length()!=b.length())return false;
    int d=0;for(int i=0;i<a.length();i++)d|=a.charAt(i)^b.charAt(i);return d==0;}

  // ---------- Profile auto-sync ----------
  /** Signed profile update. Auth proves knowledge of the exchanged sync secret. */
  public static String encodeProfileUpdate(ProfileSocial.Profile p){
    String body="TAPROFUP1|"+p.id+"|"+p.updatedAt+"|"+ProfileSocial.sanitizeName(p.name)
      +"|"+p.avatarIcon+"|"+p.avatarColor+"|"+p.level+"|"+p.wins+"|"+p.kills+"|"+p.matches
      +"|"+ProfileSocial.sanitizeName(p.favWeapon);
    return body+"|"+sha16((p.syncSecret==null?"":p.syncSecret)+"|"+body);}
  /** Parse without trusting: returns profile snapshot (no secret) or null. */
  public static ProfileSocial.Profile decodeProfileUpdate(String payload,String[] authOut){
    if(payload==null)return null;
    String[] p=payload.trim().split("\\|",-1);
    if(p.length!=12||!p[0].equals("TAPROFUP1")||!ProfileSocial.validId(p[1]))return null;
    try{
      ProfileSocial.Profile pr=new ProfileSocial.Profile(p[1],ProfileSocial.sanitizeName(p[3]),
        ProfileSocial.clampI(Integer.parseInt(p[4]),0,ProfileSocial.AVATAR_ICONS.length-1),
        ProfileSocial.clampI(Integer.parseInt(p[5]),0,ProfileSocial.AVATAR_COLORS.length-1),
        ProfileSocial.clampI(Integer.parseInt(p[6]),1,99),
        Math.max(0,Integer.parseInt(p[7])),Math.max(0,Integer.parseInt(p[8])),
        Math.max(0,Integer.parseInt(p[9])),p[10]);
      pr.updatedAt=Long.parseLong(p[2]);
      if(pr.updatedAt<0||pr.name.length()==0)return null;
      if(authOut!=null&&authOut.length>0)authOut[0]=p[11];
      return pr;
    }catch(Exception e){return null;}}
  /** Merge a received update into the friends list.
      Returns 1 = friend updated, 0 = ignored (unknown/stale/unauthenticated). */
  public static int applyProfileUpdate(List<ProfileSocial.Profile> friends,String payload,String myId){
    String[] auth=new String[1];
    ProfileSocial.Profile up=decodeProfileUpdate(payload,auth);
    if(up==null||up.id.equals(myId))return 0;
    ProfileSocial.Profile old=ProfileSocial.findById(friends,up.id);
    if(old==null)return 0; // only people who added them get auto-updates
    if(!ProfileSocial.validSyncSecret(old.syncSecret))return 0; // old v1 code: re-add to enable sync
    String body=payload.trim().substring(0,payload.trim().lastIndexOf('|'));
    if(!constEq(sha16(old.syncSecret+"|"+body),auth[0]))return 0; // spoofed/tampered
    if(up.updatedAt<=old.updatedAt)return 0; // newest wins; stale/replay ignored
    up.syncSecret=old.syncSecret;
    friends.remove(old);friends.add(0,up);
    return 1;}

  // ---------- Chat ----------
  public static final class Msg{
    public String id="",thread="",senderId="",senderName="",text="";
    public long ts=0;public boolean mine=false,pending=false,delivered=false,read=true;
    public Msg(){}
    public Msg(String id,String thread,String senderId,String senderName,String text,long ts,boolean mine){
      this.id=id;this.thread=thread;this.senderId=senderId;this.senderName=senderName;
      this.text=text;this.ts=ts;this.mine=mine;}}
  public static String sanitizeText(String s){
    if(s==null)return "";
    String t=s.replace('\r',' ').replace('\n',' ').trim();
    if(t.length()>MAX_TEXT)t=t.substring(0,MAX_TEXT).trim();
    return t;}
  public static String newMsgId(String senderId,long ts,Random r){
    return senderId+"-"+ts+"-"+Integer.toHexString(Math.abs(r.nextInt()));}
  public static String encodeChat(Msg m){
    return "TACHAT1|"+m.id+"|"+m.thread+"|"+m.senderId+"|"+m.ts
      +"|"+ProfileSocial.b64enc(ProfileSocial.sanitizeName(m.senderName))
      +"|"+ProfileSocial.b64enc(m.text);}
  public static Msg decodeChat(String payload){
    if(payload==null)return null;
    String[] p=payload.trim().split("\\|",-1);
    if(p.length!=7||!p[0].equals("TACHAT1"))return null;
    if(!ProfileSocial.validId(p[3]))return null;
    if(!(p[2].startsWith("dm:")||p[2].startsWith("match:")))return null;
    String name=ProfileSocial.b64dec(p[5]),text=ProfileSocial.b64dec(p[6]);
    if(name==null||text==null)return null;
    text=sanitizeText(text);if(text.length()==0)return null;
    try{long ts=Long.parseLong(p[4]);if(ts<=0)return null;
      Msg m=new Msg(p[1],p[2],p[3],ProfileSocial.sanitizeName(name),text,ts,false);
      if(m.id.length()<8||m.id.length()>80)return null;
      return m;
    }catch(Exception e){return null;}}
  public static String encodeAck(String msgId,String myId){
    return "TACHATACK1|"+msgId+"|"+myId;}
  public static String[] decodeAck(String payload){
    if(payload==null)return null;
    String[] p=payload.trim().split("\\|",-1);
    if(p.length!=3||!p[0].equals("TACHATACK1")||!ProfileSocial.validId(p[2]))return null;
    return new String[]{p[1],p[2]};}

  /** Local-only chat history: threads, dedupe, ordering, unread, pending queue. */
  public static final class ChatStore{
    public final Map<String,List<Msg>> threads=new LinkedHashMap<String,List<Msg>>();
    public List<Msg> thread(String key){
      List<Msg> l=threads.get(key);
      if(l==null){l=new ArrayList<Msg>();threads.put(key,l);}
      return l;}
    public Msg find(String key,String msgId){
      List<Msg> l=threads.get(key);if(l==null)return null;
      for(Msg m:l)if(m.id.equals(msgId))return m;return null;}
    /** Add if new. Returns true when actually added (dedupe by id). Keeps order + cap. */
    public boolean add(Msg m){
      if(m==null||m.id.length()==0)return false;
      List<Msg> l=thread(m.thread);
      for(Msg old:l)if(old.id.equals(m.id))return false;
      l.add(m);
      Collections.sort(l,new Comparator<Msg>(){
        public int compare(Msg a,Msg b){
          int byTs=Long.compare(a.ts,b.ts);
          return byTs!=0?byTs:a.id.compareTo(b.id);}});
      while(l.size()>MAX_PER_THREAD)l.remove(0);
      return true;}
    public int unread(String key){
      int n=0;List<Msg> l=threads.get(key);
      if(l!=null)for(Msg m:l)if(!m.mine&&!m.read)n++;
      return n;}
    public int totalUnread(){
      int n=0;for(String k:threads.keySet())n+=unread(k);return n;}
    public void markRead(String key){
      List<Msg> l=threads.get(key);
      if(l!=null)for(Msg m:l)m.read=true;}
    public Msg last(String key){
      List<Msg> l=threads.get(key);
      return (l==null||l.isEmpty())?null:l.get(l.size()-1);}
    public List<Msg> pending(){
      List<Msg> out=new ArrayList<Msg>();
      for(List<Msg> l:threads.values())for(Msg m:l)if(m.mine&&m.pending)out.add(m);
      Collections.sort(out,new Comparator<Msg>(){
        public int compare(Msg a,Msg b){return Long.compare(a.ts,b.ts);}});
      return out;}
    /** Mark my message delivered by ack. True if it changed state. */
    public boolean applyAck(String msgId){
      for(List<Msg> l:threads.values())for(Msg m:l)
        if(m.mine&&m.id.equals(msgId)&&!m.delivered){
          m.delivered=true;m.pending=false;return true;}
      return false;}
    public void removeThread(String key){threads.remove(key);}
    public List<String> threadKeysByRecent(){
      List<String> keys=new ArrayList<String>(threads.keySet());
      Collections.sort(keys,new Comparator<String>(){
        public int compare(String a,String b){
          Msg la=last(a),lb=last(b);
          long ta=la==null?0:la.ts,tb=lb==null?0:lb.ts;
          return Long.compare(tb,ta);}});
      return keys;}
    // Serialize: one message per line, b64 fields — safe for SharedPreferences.
    public String serialize(){
      StringBuilder sb=new StringBuilder();
      for(List<Msg> l:threads.values())for(Msg m:l){
        if(sb.length()>0)sb.append("\n");
        sb.append("1|").append(ProfileSocial.b64enc(m.id)).append("|")
          .append(ProfileSocial.b64enc(m.thread)).append("|").append(m.senderId).append("|")
          .append(ProfileSocial.b64enc(m.senderName)).append("|")
          .append(ProfileSocial.b64enc(m.text)).append("|").append(m.ts).append("|")
          .append(m.mine?1:0).append("|").append(m.pending?1:0).append("|")
          .append(m.delivered?1:0).append("|").append(m.read?1:0);}
      return sb.toString();}
    public static ChatStore parse(String stored){
      ChatStore store=new ChatStore();
      if(stored==null||stored.length()==0)return store;
      for(String line:stored.split("\n")){
        String[] p=line.trim().split("\\|",-1);
        if(p.length!=11||!p[0].equals("1"))continue;
        try{
          String id=ProfileSocial.b64dec(p[1]),thread=ProfileSocial.b64dec(p[2]);
          String name=ProfileSocial.b64dec(p[4]),text=ProfileSocial.b64dec(p[5]);
          if(id==null||thread==null||name==null||text==null)continue;
          Msg m=new Msg(id,thread,p[3],name,text,Long.parseLong(p[6]),p[7].equals("1"));
          m.pending=p[8].equals("1");m.delivered=p[9].equals("1");m.read=p[10].equals("1");
          store.add(m);
        }catch(Exception e){/* skip corrupt line, keep the rest */}}
      return store;}}
  public static String timeLabel(long ts,long now){
    java.text.SimpleDateFormat hm=new java.text.SimpleDateFormat("HH:mm",Locale.US);
    java.text.SimpleDateFormat day=new java.text.SimpleDateFormat("yyyyMMdd",Locale.US);
    if(day.format(new java.util.Date(ts)).equals(day.format(new java.util.Date(now))))
      return hm.format(new java.util.Date(ts));
    return new java.text.SimpleDateFormat("dd MMM HH:mm",Locale.US).format(new java.util.Date(ts));}
}
