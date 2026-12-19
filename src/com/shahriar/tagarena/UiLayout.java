package com.shahriar.tagarena;
import java.util.*;
/** Normalized (0..1 of width/height) button specs shared by the Activity and tap-through tests.
    Every action here MUST have a handler in MainActivity (checked by tests + build script grep). */
public final class UiLayout {
  public static final class Btn{public final String action,label;public final float x,y,w,h;
    Btn(String a,String l,float x,float y,float w,float h){action=a;label=l;this.x=x;this.y=y;this.w=w;this.h=h;}
    public boolean hit(float nx,float ny){return nx>=x&&nx<=x+w&&ny>=y&&ny<=y+h;}}
  public static List<Btn> menu(){return Arrays.asList(
    new Btn("practice","PRACTICE vs BOTS",.22f,.34f,.56f,.085f),
    new Btn("sameroom","SAME ROOM (WiFi/Hotspot)",.22f,.445f,.56f,.085f),
    new Btn("online","ONLINE FAR (Room Code)",.22f,.55f,.56f,.085f),
    new Btn("loadout","WEAPONS / LOADOUT",.22f,.655f,.27f,.075f),
    new Btn("settings","SETTINGS",.51f,.655f,.27f,.075f),
    new Btn("help","HOW TO PLAY + SAFETY",.22f,.75f,.56f,.07f));}
  public static List<Btn> practiceSetup(){return Arrays.asList(
    new Btn("bots1","1 BOT",.14f,.36f,.22f,.08f),new Btn("bots2","2 BOTS",.39f,.36f,.22f,.08f),new Btn("bots3","3 BOTS",.64f,.36f,.22f,.08f),
    new Btn("diff_easy","EASY",.14f,.48f,.22f,.08f),new Btn("diff_normal","NORMAL",.39f,.48f,.22f,.08f),new Btn("diff_hard","HARD",.64f,.48f,.22f,.08f),
    new Btn("mode_elim","TEAM ELIMINATION",.14f,.60f,.35f,.08f),new Btn("mode_dm","DEATHMATCH",.51f,.60f,.35f,.08f),
    new Btn("start_practice","START MATCH",.27f,.74f,.46f,.09f),new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> connectSetup(){return Arrays.asList(
    new Btn("host","HOST ROOM",.14f,.38f,.34f,.10f),new Btn("join","JOIN WITH CODE",.52f,.38f,.34f,.10f),
    new Btn("manual","MANUAL INVITE CODE (no server at all)",.14f,.52f,.72f,.08f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> hostWait(){return Arrays.asList(
    new Btn("share_invite","SHARE INVITE",.27f,.58f,.46f,.08f),
    new Btn("paste_reply","PASTE FRIEND REPLY CODE",.27f,.66f,.46f,.07f),
    new Btn("cancel_net","CANCEL",.27f,.76f,.46f,.07f));}
  public static List<Btn> settings(){return Arrays.asList(
    new Btn("set_name","PLAYER NAME",.14f,.20f,.72f,.07f),
    new Btn("set_fireside","FIRE BUTTON SIDE",.14f,.42f,.35f,.07f),
    new Btn("set_sound","SOUND",.51f,.42f,.35f,.07f),
    new Btn("set_vibrate","VIBRATION",.14f,.52f,.35f,.07f),
    new Btn("set_shake","SCREEN SHAKE",.51f,.52f,.35f,.07f),
    new Btn("set_gyro","GYRO AIM",.14f,.62f,.35f,.07f),
    new Btn("set_person","PERSON DETECT (beta)",.51f,.62f,.35f,.07f),
    new Btn("next_settings","MORE OPTIONS >>",.27f,.74f,.46f,.08f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> settings2(){return Arrays.asList(
    new Btn("set_language","LANGUAGE",.08f,.16f,.40f,.065f),
    new Btn("set_crosshair_style","CROSSHAIR STYLE",.52f,.16f,.40f,.065f),
    new Btn("set_crosshair_color","CROSSHAIR COLOUR",.08f,.245f,.40f,.065f),
    new Btn("set_hud_size","HUD BUTTON SIZE",.52f,.245f,.40f,.065f),
    new Btn("set_hud_opacity","HUD OPACITY",.08f,.33f,.40f,.065f),
    new Btn("set_autofire","AUTO-FIRE",.52f,.33f,.40f,.065f),
    new Btn("set_aimassist","AIM ASSIST",.08f,.415f,.40f,.065f),
    new Btn("set_sfxvol","SFX VOLUME",.52f,.415f,.40f,.065f),
    new Btn("set_musicvol","MUSIC VOLUME",.08f,.50f,.40f,.065f),
    new Btn("set_vibint","VIBRATION POWER",.52f,.50f,.40f,.065f),
    new Btn("set_fps","FPS COUNTER",.08f,.585f,.40f,.065f),
    new Btn("set_colorblind","COLOURBLIND MODE",.52f,.585f,.40f,.065f),
    new Btn("set_dmgnum","DAMAGE NUMBERS",.08f,.67f,.40f,.065f),
    new Btn("set_quality","GRAPHICS QUALITY",.52f,.67f,.40f,.065f),
    new Btn("back_settings","<< BACK",.27f,.78f,.46f,.08f));}
  // sensitivity slider track (drag)
  public static final float[] SENS_TRACK={.14f,.335f,.72f,.045f};
  public static List<Btn> loadoutSlots(){return Arrays.asList(
    new Btn("slot_primary","PRIMARY",.08f,.13f,.40f,.07f),
    new Btn("slot_secondary","SECONDARY",.52f,.13f,.40f,.07f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> weaponGrid(){ // 18 weapons, 3 cols x 6 rows
    List<Btn> out=new ArrayList<Btn>();
    for(int i=0;i<Weapons.ALL.size();i++){int c=i%3,r=i/3;
      out.add(new Btn("weapon_"+Weapons.ALL.get(i).id,Weapons.ALL.get(i).name,.04f+c*.32f,.23f+r*.115f,.29f,.10f));}
    return out;}
  public static List<Btn> pause(){return Arrays.asList(
    new Btn("resume","RESUME",.27f,.36f,.46f,.085f),
    new Btn("restart","RESTART MATCH",.27f,.47f,.46f,.085f),
    new Btn("torch","FLASHLIGHT / NIGHT MODE",.27f,.58f,.46f,.075f),
    new Btn("reconnect","RECONNECT",.27f,.67f,.46f,.075f),
    new Btn("quit_match","QUIT TO MENU",.27f,.76f,.46f,.075f));}
  public static List<Btn> result(){return Arrays.asList(
    new Btn("rematch","REMATCH",.14f,.78f,.34f,.09f),
    new Btn("quit_match","MAIN MENU",.52f,.78f,.34f,.09f));}
  public static List<Btn> help(){return Arrays.asList(new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<List<Btn>> allScreens(){return Arrays.asList(menu(),practiceSetup(),connectSetup(),hostWait(),settings(),settings2(),loadoutSlots(),weaponGrid(),pause(),result(),help());}
  public static Btn hitTest(List<Btn> btns,float nx,float ny){for(Btn b:btns)if(b.hit(nx,ny))return b;return null;}
}
