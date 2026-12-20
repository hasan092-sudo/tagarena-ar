package com.shahriar.tagarena;
import java.util.*;
import java.util.regex.*;
/** In-game update check against GitHub Releases. Pure logic, unit-tested with fixtures.
    The update itself is the full signed APK installed over the old version by Android,
    which preserves profile/settings/friends/stats. No fake delta patching is claimed. */
public final class UpdateLogic{
  /** v2.7.1: NO hardcoded current version. The installed package
      (PackageInfo.versionName/versionCode) is the single source of truth;
      this fallback is only for the impossible case PackageInfo fails. */
  public static final String FALLBACK_VERSION="2.7.1";
  public enum Decision{UPDATE_AVAILABLE,ALREADY_LATEST}
  /** installed >= latest => ALREADY_LATEST, never re-prompt (update-loop fix). */
  public static Decision decide(String latest,String installed){
    return isNewer(latest,installed)?Decision.UPDATE_AVAILABLE:Decision.ALREADY_LATEST;}
  public static final long CACHE_TTL_MS=6L*60*60*1000;
  public static boolean cacheFresh(long cachedAt,long now){
    return cachedAt>0&&now>=cachedAt&&(now-cachedAt)<CACHE_TTL_MS;}
  public static final String LATEST_API="https://api.github.com/repos/hasan092-sudo/tagarena-ar/releases/latest";
  public static final String RELEASES_PAGE="https://github.com/hasan092-sudo/tagarena-ar/releases";
  public static final class Release{
    public String tag="",name="",notes="",apkUrl="",htmlUrl=RELEASES_PAGE;public long apkSize=0;
    public String version(){return stripV(tag);}}
  public static String stripV(String v){if(v==null)return "";
    String s=v.trim();if(s.startsWith("v")||s.startsWith("V"))s=s.substring(1);return s;}
  public static int[] parseVersion(String v){
    String s=stripV(v);int dash=s.indexOf('-');if(dash>=0)s=s.substring(0,dash);
    String[] p=s.split("\\.");int[] out=new int[Math.max(3,p.length)];
    for(int i=0;i<p.length;i++){try{out[i]=Integer.parseInt(p[i].replaceAll("[^0-9]",""));}
      catch(Exception e){out[i]=0;}}return out;}
  /** >0 if a newer than b, 0 equal, <0 older. */
  public static int compareVersions(String a,String b){
    int[] x=parseVersion(a),y=parseVersion(b);int n=Math.max(x.length,y.length);
    for(int i=0;i<n;i++){int xi=i<x.length?x[i]:0,yi=i<y.length?y[i]:0;
      if(xi!=yi)return xi>yi?1:-1;}return 0;}
  public static boolean isNewer(String latest,String current){return compareVersions(latest,current)>0;}
  static String jsonString(String json,String key){
    Matcher m=Pattern.compile("\""+Pattern.quote(key)+"\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
    return m.find()?unescape(m.group(1)):null;}
  static String unescape(String s){
    StringBuilder o=new StringBuilder();
    for(int i=0;i<s.length();i++){char c=s.charAt(i);
      if(c=='\\'&&i+1<s.length()){char n=s.charAt(++i);
        if(n=='n')o.append('\n');else if(n=='r')o.append('\r');else if(n=='t')o.append('\t');
        else if(n=='u'&&i+4<s.length()){try{o.append((char)Integer.parseInt(s.substring(i+1,i+5),16));i+=4;}
          catch(Exception e){o.append('u');}}
        else o.append(n);}
      else o.append(c);}
    return o.toString();}
  /** Parse GitHub /releases/latest JSON. Null when no usable APK asset/tag. */
  public static Release parseLatest(String json){
    if(json==null||json.length()<10)return null;
    Release r=new Release();
    r.tag=jsonString(json,"tag_name");if(r.tag==null||r.tag.length()==0)return null;
    String nm=jsonString(json,"name");r.name=nm==null?("TagArena AR "+r.tag):nm;
    String body=jsonString(json,"body");r.notes=body==null?"":body;
    String html=jsonString(json,"html_url");if(html!=null)r.htmlUrl=html;
    // find .apk asset download url (+ its size if present nearby)
    Matcher m=Pattern.compile("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"").matcher(json);
    if(!m.find())return null;
    r.apkUrl=unescape(m.group(1));
    int from=Math.max(0,m.start()-600);
    Matcher sm=Pattern.compile("\"size\"\\s*:\\s*(\\d+)").matcher(json.substring(from,m.start()));
    long sz=0;while(sm.find()){try{sz=Long.parseLong(sm.group(1));}catch(Exception e){}}
    r.apkSize=sz;
    return r;}
  public static String shortNotes(String notes,int maxLines){
    if(notes==null)return "";
    String[] lines=notes.replace("\r","").split("\n");StringBuilder o=new StringBuilder();int n=0;
    for(String l:lines){String t=l.trim();if(t.length()==0)continue;
      if(n>=maxLines){o.append("\n…");break;}
      if(o.length()>0)o.append("\n");o.append(t.length()>110?t.substring(0,110)+"…":t);n++;}
    return o.toString();}
}
