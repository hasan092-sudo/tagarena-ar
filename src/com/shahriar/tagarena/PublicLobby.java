package com.shahriar.tagarena;
import java.util.*;

/** Auto Public matchmaking protocol — ephemeral announcements only.
 * Announcements are published non-retained to a public MQTT topic and expire
 * quickly; no account, no database, nothing is stored by the game. */
public final class PublicLobby {
  public static final String TOPIC="tagarena/public/v1/rooms";
  public static final long ANNOUNCE_EVERY_MS=3000L;
  public static final long EXPIRY_MS=10000L;
  public static final long SEARCH_MS=6000L;
  public static final long AUTO_JOIN_GRACE_MS=2500L;

  public static final class Room {
    public final String code,nickname,mode,hostId;
    public final long announcedAt,expiresAt;
    public final boolean open;
    Room(String code,String nickname,String mode,String hostId,long announcedAt,long expiresAt,boolean open){
      this.code=code;this.nickname=nickname;this.mode=mode;this.hostId=hostId;
      this.announcedAt=announcedAt;this.expiresAt=expiresAt;this.open=open;}
    public boolean fresh(long now){return open&&expiresAt>now&&GameLogic.validRoomCode(code);}
    public String label(){return nickname+"  •  "+(mode.equals("dm")?"Deathmatch":"Team Elimination")+"  •  "+code;}
  }

  public static String sanitize(String s,int max){
    if(s==null)return "Player";
    String out=s.replace('|',' ').replace(';',' ').replace('\n',' ').replace('\r',' ').trim();
    if(out.length()==0)out="Player";
    return out.length()>max?out.substring(0,max):out;
  }
  public static String encode(String code,String nickname,String mode,String hostId,long now,boolean open){
    return "TAPUB1|"+code.trim().toUpperCase(Locale.US)+"|"+sanitize(nickname,24)+"|"
      +(mode.equals("dm")?"dm":"elim")+"|"+sanitize(hostId,40)+"|"+now+"|"+(now+EXPIRY_MS)+"|"+(open?"open":"closed");
  }
  public static Room decode(String payload){
    if(payload==null)return null;
    String[] p=payload.trim().split("\\|",8);
    if(p.length!=8||!p[0].equals("TAPUB1")||!GameLogic.validRoomCode(p[1]))return null;
    try{
      long announced=Long.parseLong(p[5]),expires=Long.parseLong(p[6]);
      if(expires<=announced||expires-announced>60000L)return null;
      return new Room(p[1].trim().toUpperCase(Locale.US),sanitize(p[2],24),
        p[3].equals("dm")?"dm":"elim",sanitize(p[4],40),announced,expires,p[7].equals("open"));
    }catch(Exception e){return null;}
  }

  /** Fresh, joinable rooms: de-duplicated by code (newest wins), own/failed rooms excluded,
   *  preferred mode first, then earliest announcement. */
  public static List<Room> selectRooms(Collection<Room> rooms,long now,String ownHostId,
                                       String preferredMode,Set<String> excludedCodes){
    Map<String,Room> byCode=new HashMap<String,Room>();
    if(rooms!=null)for(Room r:rooms){
      if(r==null||!r.fresh(now))continue;
      if(ownHostId!=null&&ownHostId.equals(r.hostId))continue;
      if(excludedCodes!=null&&excludedCodes.contains(r.code))continue;
      Room old=byCode.get(r.code);
      if(old==null||r.announcedAt>old.announcedAt)byCode.put(r.code,r);
    }
    List<Room> out=new ArrayList<Room>(byCode.values());
    final String pref=preferredMode==null?"elim":preferredMode;
    Collections.sort(out,new Comparator<Room>(){
      public int compare(Room a,Room b){
        boolean am=a.mode.equals(pref),bm=b.mode.equals(pref);
        if(am!=bm)return am?-1:1;
        int byTime=Long.compare(a.announcedAt,b.announcedAt);
        return byTime!=0?byTime:a.code.compareTo(b.code);
      }});
    return out;
  }
  public static Room firstRoom(Collection<Room> rooms,long now,String ownHostId,
                               String preferredMode,Set<String> excludedCodes){
    List<Room> list=selectRooms(rooms,now,ownHostId,preferredMode,excludedCodes);
    return list.isEmpty()?null:list.get(0);
  }
  public static String newHostId(Random r){
    return "h"+Long.toHexString(r.nextLong()&0x7fffffffffffffffL);
  }
}
