package com.shahriar.tagarena;
import java.util.*;
import java.security.SecureRandom;
/** Local-only profile + friend codes. No account, no database: the code itself
    carries the (public) profile snapshot, checksum-protected. */
public final class ProfileSocial{
  public static final String[] AVATAR_ICONS={"Soldier","Crosshair","Shield","Missile","Ghost","Viper","Star","Bolt"};
  public static final int[] AVATAR_COLORS={0xFF00E5FF,0xFFFF5252,0xFFFFD740,0xFF69F0AE,0xFFCE93D8,0xFFFF9800,0xFF40C4FF,0xFFFF80AB};
  public static final String[] AVATAR_COLOR_NAMES={"Cyan","Red","Gold","Green","Violet","Orange","Sky","Pink"};
  public static final class Profile{
    public String id="",name="Player";public int avatarIcon=0,avatarColor=0,level=1,wins=0,kills=0,matches=0;
    public String favWeapon="";
    /** v2.2: sync secret shared only inside the profile/friend code exchange; profile
        auto-sync updates must prove they know it. updatedAt = newest profile change. */
    public String syncSecret="";public long updatedAt=0;
    public Profile(){}
    public Profile(String id,String name,int ai,int ac,int lvl,int w,int k,int m,String fav){
      this.id=id;this.name=name;avatarIcon=ai;avatarColor=ac;level=lvl;wins=w;kills=k;matches=m;favWeapon=fav==null?"":fav;}
    public String initials(){String n=name==null?"":name.trim();if(n.length()==0)return "?";
      String[] p=n.split("\\s+");String s=""+Character.toUpperCase(p[0].charAt(0));
      if(p.length>1&&p[1].length()>0)s+=Character.toUpperCase(p[1].charAt(0));return s;}
  }
  public static String sanitizeName(String s){
    if(s==null)return "";
    String n=s.replaceAll("[|\\r\\n\\t]"," ").replaceAll("\\s+"," ").trim();
    if(n.length()>18)n=n.substring(0,18).trim();
    return n;}
  // v2.2.1: auto-generated names are practically unique for everyone.
  // Codename + 8-char suffix from a 32-symbol alphabet = 40 bits of entropy
  // (plus codename choice), drawn from SecureRandom: two players generating a
  // name collide with probability ~1 in a trillion. No database/registry is
  // involved — uniqueness comes from the random suffix, stated honestly in UI.
  public static final String[] CODENAMES={"Viper","Ghost","Raptor","Falcon","Shadow","Blaze",
    "Storm","Echo","Nova","Onyx","Raven","Cobra","Lynx","Orion","Vega","Atlas"};
  static final String NAME_SUFFIX_CHARS="ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // 31 unambiguous
  private static final SecureRandom SECURE=new SecureRandom();
  public static String generatedName(Random r){
    Random src=(r instanceof SecureRandom)?r:SECURE;
    StringBuilder sb=new StringBuilder(CODENAMES[src.nextInt(CODENAMES.length)]).append('-');
    for(int i=0;i<8;i++)sb.append(NAME_SUFFIX_CHARS.charAt(src.nextInt(NAME_SUFFIX_CHARS.length())));
    return sb.toString();}
  /** True for names the game itself generated (new 8-char or old 4-digit format). */
  public static boolean isGeneratedName(String n){
    if(n==null)return false;
    for(String c:CODENAMES){
      if(n.matches(c+"-[A-HJ-KM-NP-Z2-9]{8}"))return true;
      if(n.matches(c+"-[0-9]{4}"))return true;}
    return false;}
  /** Bare common/default names that must never be auto-assigned to anyone. */
  public static boolean isCommonDefaultName(String n){
    if(n==null)return true;
    String t=n.trim().toLowerCase(Locale.US);
    return t.length()==0||t.equals("player")||t.equals("hasan")||t.equals("shahriar")
      ||t.equals("guest")||t.equals("user")||t.equals("opponent")||t.equals("bot");}
  /** Existing install: replace only a name the player never chose themselves.
      A chosen name is NEVER overwritten, even if it looks common. */
  public static boolean shouldReplaceWithGenerated(String name,boolean nameChosen){
    if(nameChosen)return false;
    return isCommonDefaultName(name)||isGeneratedName(name==null?"":name.trim());}
  /** In one room/match, duplicate display names get a distinguishing suffix.
      Returns display names parallel to input; first occurrence keeps the name. */
  public static List<String> dedupeDisplayNames(List<String> names){
    List<String> out=new ArrayList<String>();Map<String,Integer> seen=new HashMap<String,Integer>();
    for(String n:names){String base=(n==null||n.trim().length()==0)?"Player":n.trim();
      String key=base.toLowerCase(Locale.US);
      int c=seen.containsKey(key)?seen.get(key)+1:1;seen.put(key,c);
      out.add(c==1?base:base+" ("+c+")");}
    return out;}
  /** Display name for the opponent in a 1v1 when it matches mine. */
  public static String dedupeOpponentName(String mine,String opponent){
    if(opponent==null||opponent.trim().length()==0)return "Opponent";
    if(mine!=null&&mine.trim().equalsIgnoreCase(opponent.trim()))
      return opponent.trim()+" (2)";
    return opponent.trim();}
  public static String newSyncSecret(Random r){
    String chars="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    StringBuilder sb=new StringBuilder();
    for(int i=0;i<14;i++)sb.append(chars.charAt(Math.abs(r.nextInt())%chars.length()));
    return sb.toString();}
  public static boolean validSyncSecret(String s){
    return s!=null&&s.matches("[A-Za-z0-9]{10,32}");}
  public static String newPlayerId(Random r){
    String chars="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";StringBuilder sb=new StringBuilder("TA");
    for(int i=0;i<8;i++)sb.append(chars.charAt(Math.abs(r.nextInt())%chars.length()));return sb.toString();}
  public static int xpFor(int matches,int wins,int kills,int bestStreak){
    return Math.max(0,matches)*20+Math.max(0,wins)*60+Math.max(0,kills)*12+Math.max(0,bestStreak)*15;}
  public static int levelForXp(int xp){int lvl=1;int need=100;int rest=Math.max(0,xp);
    while(rest>=need&&lvl<99){rest-=need;lvl++;need=100+(lvl-1)*60;}return lvl;}
  public static int xpIntoLevel(int xp){int lvl=1;int need=100;int rest=Math.max(0,xp);
    while(rest>=need&&lvl<99){rest-=need;lvl++;need=100+(lvl-1)*60;}return rest;}
  public static int xpForNextLevel(int xp){int lvl=levelForXp(xp);return 100+(lvl-1)*60;}
  static int crc(String s){int c=0xFFFF;for(int i=0;i<s.length();i++){c^=s.charAt(i);
    for(int k=0;k<8;k++)c=(c&1)!=0?(c>>>1)^0xA001:(c>>>1);}return c&0xFFFF;}
  static final String B64="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
  static String b64enc(String s){try{byte[] b=s.getBytes("UTF-8");StringBuilder o=new StringBuilder();
    for(int i=0;i<b.length;i+=3){int n=b.length-i;int v=(b[i]&255)<<16|(n>1?(b[i+1]&255)<<8:0)|(n>2?(b[i+2]&255):0);
      o.append(B64.charAt((v>>18)&63)).append(B64.charAt((v>>12)&63));
      if(n>1)o.append(B64.charAt((v>>6)&63));if(n>2)o.append(B64.charAt(v&63));}
    return o.toString();}catch(Exception e){return "";}}
  static String b64dec(String s){try{List<Byte> out=new ArrayList<Byte>();int buf=0,bits=0;
    for(int i=0;i<s.length();i++){int v=B64.indexOf(s.charAt(i));if(v<0)return null;
      buf=(buf<<6)|v;bits+=6;if(bits>=8){bits-=8;out.add((byte)((buf>>bits)&255));}}
    byte[] b=new byte[out.size()];for(int i=0;i<b.length;i++)b[i]=out.get(i);
    return new String(b,"UTF-8");}catch(Exception e){return null;}}
  public static String profileCode(Profile p){
    String payload="2|"+p.id+"|"+sanitizeName(p.name)+"|"+p.avatarIcon+"|"+p.avatarColor+"|"+p.level
      +"|"+p.wins+"|"+p.kills+"|"+p.matches+"|"+sanitizeName(p.favWeapon)
      +"|"+(p.syncSecret==null?"":p.syncSecret)+"|"+p.updatedAt;
    return "TA-PROFILE-"+b64enc(payload)+"."+String.format(Locale.US,"%04X",crc(payload));}
  public static String friendCode(Profile p){
    String payload="2|"+p.id+"|"+sanitizeName(p.name)+"|"+p.avatarIcon+"|"+p.avatarColor
      +"|"+(p.syncSecret==null?"":p.syncSecret)+"|"+p.updatedAt;
    return "TA-FRIEND-"+b64enc(payload)+"."+String.format(Locale.US,"%04X",crc(payload));}
  /** Accepts a full profile code, a friend code, or text containing one. Null if invalid. */
  public static Profile decode(String text){
    if(text==null)return null;
    String t=text.trim();
    int i=t.indexOf("TA-PROFILE-");boolean full=true;
    if(i<0){i=t.indexOf("TA-FRIEND-");full=false;}
    if(i<0)return null;
    String rest=t.substring(i+(full?11:10)).trim().split("\\s+")[0];
    int dot=rest.lastIndexOf('.');if(dot<=0||dot>=rest.length()-1)return null;
    String payload=b64dec(rest.substring(0,dot));if(payload==null)return null;
    String want=String.format(Locale.US,"%04X",crc(payload));
    if(!want.equalsIgnoreCase(rest.substring(dot+1)))return null;
    String[] p=payload.split("\\|",-1);
    try{
      if(full){if(p.length<10||!(p[0].equals("1")||p[0].equals("2")))return null;
        Profile pr=new Profile(p[1],sanitizeName(p[2]),clampI(Integer.parseInt(p[3]),0,AVATAR_ICONS.length-1),
          clampI(Integer.parseInt(p[4]),0,AVATAR_COLORS.length-1),clampI(Integer.parseInt(p[5]),1,99),
          Math.max(0,Integer.parseInt(p[6])),Math.max(0,Integer.parseInt(p[7])),
          Math.max(0,Integer.parseInt(p[8])),p[9]);
        if(p[0].equals("2")&&p.length>=12){
          pr.syncSecret=validSyncSecret(p[10])?p[10]:"";
          try{pr.updatedAt=Math.max(0,Long.parseLong(p[11]));}catch(Exception e){pr.updatedAt=0;}}
        return validId(pr.id)&&pr.name.length()>0?pr:null;}
      if(p.length<5||!(p[0].equals("1")||p[0].equals("2")))return null;
      Profile pr=new Profile(p[1],sanitizeName(p[2]),clampI(Integer.parseInt(p[3]),0,AVATAR_ICONS.length-1),
        clampI(Integer.parseInt(p[4]),0,AVATAR_COLORS.length-1),1,0,0,0,"");
      if(p[0].equals("2")&&p.length>=7){
        pr.syncSecret=validSyncSecret(p[5])?p[5]:"";
        try{pr.updatedAt=Math.max(0,Long.parseLong(p[6]));}catch(Exception e){pr.updatedAt=0;}}
      return validId(pr.id)&&pr.name.length()>0?pr:null;
    }catch(Exception e){return null;}}
  static int clampI(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
  public static boolean validId(String id){return id!=null&&id.matches("TA[A-Z2-9]{8}");}
  public static String shareText(Profile p){
    return "🎯 TagArena AR player: "+p.name+"  •  Level "+p.level+"\n"
      +"Wins "+p.wins+" • Tags "+p.kills+" • Matches "+p.matches
      +(p.favWeapon.length()>0?" • Favourite: "+p.favWeapon:"")+"\n"
      +"Add me in TagArena AR → FRIENDS → ADD FRIEND, paste this code:\n"+profileCode(p);}
  /** Friends stored locally as newline-joined profile codes. */
  public static List<Profile> parseFriends(String stored){
    List<Profile> out=new ArrayList<Profile>();if(stored==null)return out;
    for(String line:stored.split("\n")){Profile p=decode(line.trim());
      if(p!=null&&findById(out,p.id)==null)out.add(p);}return out;}
  public static String serializeFriends(List<Profile> friends){
    StringBuilder sb=new StringBuilder();
    for(Profile p:friends){if(sb.length()>0)sb.append("\n");sb.append(profileCode(p));}return sb.toString();}
  public static Profile findById(List<Profile> list,String id){
    for(Profile p:list)if(p.id.equals(id))return p;return null;}
  /** Returns: 1 added, 0 already friend (refreshed), -1 is yourself. */
  public static int addFriend(List<Profile> list,Profile p,String myId){
    if(p==null)return -2;if(p.id.equals(myId))return -1;
    Profile old=findById(list,p.id);
    if(old!=null){ // refresh, but never lose a known sync secret / newer timestamp
      if(!validSyncSecret(p.syncSecret)&&validSyncSecret(old.syncSecret))p.syncSecret=old.syncSecret;
      if(p.updatedAt<old.updatedAt)p.updatedAt=old.updatedAt;
      list.remove(old);list.add(0,p);return 0;}
    list.add(0,p);while(list.size()>100)list.remove(list.size()-1);return 1;}
}
