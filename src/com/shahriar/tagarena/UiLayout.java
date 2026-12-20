package com.shahriar.tagarena;
import java.util.*;
/** Normalized (0..1 of width/height) button specs shared by the Activity and tap-through tests.
    Every action here MUST have a handler in MainActivity (checked by tests + build script grep). */
public final class UiLayout {
  public static final class Btn{public final String action,label,subtitle;public final float x,y,w,h;
    Btn(String a,String l,float x,float y,float w,float h){this(a,l,"",x,y,w,h);}
    Btn(String a,String l,String sub,float x,float y,float w,float h){
      action=a;label=l;subtitle=sub==null?"":sub;this.x=x;this.y=y;this.w=w;this.h=h;}
    public boolean hit(float nx,float ny){return nx>=x&&nx<=x+w&&ny>=y&&ny<=y+h;}}
  // ---- v2.2.1 stacked title+subtitle text layout (screenshot regression fix) ----
  // Font box model in U units (U = min(W,H)/100): ascent 0.92em, descent 0.28em.
  // The old menu drew the button title centred in the card and then painted the subtitle
  // at a fixed H fraction, so on ~20:9 phones the subtitle ascent crossed the title
  // descent and the two lines overlapped. stacked() centres the whole two-line block
  // inside the rect and guarantees the boxes never intersect (shrinking if needed).
  public static final float ASCENT=0.92f,DESCENT=0.28f,STACK_GAP=0.9f;
  /** Returns {titleBaselineU, subBaselineU, titleSizeU, subSizeU} offsets from rect top. */
  public static float[] stacked(float rectHU,float titleSize,float subSize){
    float gap=STACK_GAP;
    float total=titleSize*(ASCENT+DESCENT)+gap+subSize*(ASCENT+DESCENT);
    float avail=Math.max(2f,rectHU-1.6f); // 0.8U padding top+bottom
    if(total>avail){float k=avail/total;titleSize*=k;subSize*=k;gap*=k;
      total=titleSize*(ASCENT+DESCENT)+gap+subSize*(ASCENT+DESCENT);}
    float top=(rectHU-total)/2f;
    float titleBase=top+titleSize*ASCENT;
    float subBase=titleBase+titleSize*DESCENT+gap+subSize*ASCENT;
    return new float[]{titleBase,subBase,titleSize,subSize};}
  /** True if two baselines (U units) keep their font boxes disjoint. */
  public static boolean linesDisjoint(float base1,float size1,float base2,float size2){
    return base1+size1*DESCENT<base2-size2*ASCENT;}
  // v2.1 premium menu: hero identity panel left (drawn), mode cards right, bottom nav.
  public static List<Btn> menu(){return Arrays.asList(
    new Btn("auto_public","AUTO PUBLIC  •  ONLINE","Anyone can join • internet needed",.415f,.155f,.545f,.105f),
    new Btn("practice","PRACTICE vs BOTS  •  OFFLINE","Hologram bots • works offline",.415f,.275f,.545f,.095f),
    new Btn("sameroom","SAME ROOM","No internet • hotspot / WiFi",.415f,.385f,.265f,.095f),
    new Btn("online","FRIEND FAR","Online • room code",.695f,.385f,.265f,.095f),
    new Btn("profile","PROFILE",.030f,.845f,.125f,.095f),
    new Btn("friends","FRIENDS",.165f,.845f,.125f,.095f),
    new Btn("chat_list","CHAT",.300f,.845f,.125f,.095f),
    new Btn("loadout","WEAPONS",.435f,.845f,.125f,.095f),
    new Btn("settings","SETTINGS",.570f,.845f,.125f,.095f),
    new Btn("update_check","UPDATE",.705f,.845f,.125f,.095f),
    new Btn("help","HELP",.840f,.845f,.125f,.095f));}
  public static List<Btn> nameSetup(){return Arrays.asList(
    new Btn("name_enter","TYPE MY NAME",.27f,.52f,.46f,.09f),
    new Btn("name_skip","USE A GENERATED NAME",.27f,.63f,.46f,.08f));}
  public static List<Btn> profile(){return Arrays.asList(
    new Btn("back","BACK",.03f,.03f,.15f,.065f),
    new Btn("profile_name","PLAYER NAME",.44f,.185f,.50f,.07f),
    new Btn("profile_avatar_icon","AVATAR ICON",.44f,.265f,.50f,.07f),
    new Btn("profile_avatar_color","AVATAR COLOUR",.44f,.345f,.50f,.07f),
    new Btn("profile_qr","MY PROFILE QR CODE",.44f,.43f,.50f,.075f),
    new Btn("profile_share","SHARE MY PROFILE",.44f,.515f,.50f,.075f),
    new Btn("profile_copy","COPY PROFILE CODE",.44f,.60f,.24f,.07f),
    new Btn("friends","MY FRIENDS",.70f,.60f,.24f,.07f),
    new Btn("profile_import","IMPORT A PROFILE CODE",.44f,.68f,.50f,.07f));}
  public static List<Btn> profileQr(){return Arrays.asList(
    new Btn("back_profile","BACK",.03f,.03f,.15f,.065f),
    new Btn("qr_share","SHARE QR IMAGE",.60f,.34f,.34f,.085f),
    new Btn("profile_copy","COPY PROFILE CODE",.60f,.445f,.34f,.075f),
    new Btn("friend_add","ADD FRIEND (PASTE CODE)",.60f,.535f,.34f,.075f),
    new Btn("friends","MY FRIENDS",.60f,.625f,.34f,.075f));}
  public static List<Btn> chatList(){return Arrays.asList(
    new Btn("back","BACK",.03f,.03f,.15f,.065f),
    new Btn("friends","FRIENDS",.79f,.03f,.18f,.065f));}
  public static List<Btn> chatThread(){return Arrays.asList(
    new Btn("chat_back","BACK",.03f,.03f,.15f,.065f),
    new Btn("chat_invite","INVITE TO MATCH",.60f,.03f,.19f,.065f),
    new Btn("chat_remove","REMOVE FRIEND",.805f,.03f,.165f,.065f));}
  public static List<Btn> friends(){return Arrays.asList(
    new Btn("back","BACK",.03f,.03f,.15f,.065f),
    new Btn("friend_add","ADD FRIEND (PASTE CODE)",.56f,.115f,.40f,.07f),
    new Btn("friend_share_mine","SHARE MY CODE",.56f,.195f,.40f,.07f),
    new Btn("profile_qr","MY PROFILE QR CODE",.56f,.275f,.40f,.07f),
    new Btn("profile","MY PROFILE",.56f,.355f,.40f,.07f),
    new Btn("chat_list","CHAT",.56f,.435f,.40f,.07f),
    new Btn("qr_scan","SCAN FRIEND QR (CAMERA)",.56f,.515f,.40f,.07f));}
  public static List<Btn> update(){return Arrays.asList(
    new Btn("back","BACK",.03f,.03f,.15f,.065f),
    new Btn("update_now","CHECK FOR UPDATE",.27f,.70f,.46f,.09f),
    new Btn("update_install","DOWNLOAD + INSTALL UPDATE",.27f,.70f,.46f,.09f));}
  // Picker sheet: up to 8 option rows + close (options drawn by MainActivity).
  public static List<Btn> picker(int optionCount){
    List<Btn> out=new ArrayList<Btn>();
    int cols=optionCount>5?2:1; int rows=(optionCount+cols-1)/cols;
    float w=cols==2?.30f:.44f, x0=cols==2?.185f:.28f, y0=.30f, h=Math.min(.085f,.48f/Math.max(1,rows));
    for(int i=0;i<optionCount;i++){int c=i%cols,r=i/cols;
      out.add(new Btn("picker_"+i,"",x0+c*(w+.03f),y0+r*(h+.014f),w,h));}
    out.add(new Btn("picker_close","CLOSE",.40f,.845f,.20f,.07f));
    return out;}
  public static List<Btn> pickerStepper(){return Arrays.asList(
    new Btn("picker_minus","−",.30f,.44f,.13f,.11f),
    new Btn("picker_plus","+",.57f,.44f,.13f,.11f),
    new Btn("picker_close","DONE",.40f,.845f,.20f,.07f));}
  public static List<Btn> publicLobby(){return Arrays.asList(
    new Btn("mode_elim","TEAM ELIMINATION",.14f,.20f,.35f,.065f),
    new Btn("mode_dm","DEATHMATCH",.51f,.20f,.35f,.065f),
    new Btn("dm_time","MATCH TIME",.38f,.272f,.24f,.05f),
    new Btn("public_refresh","SEARCH AGAIN",.14f,.80f,.22f,.075f),
    new Btn("public_host_now","HOST PUBLIC NOW",.39f,.80f,.22f,.075f),
    new Btn("cancel_net","CANCEL",.64f,.80f,.22f,.075f));}
  // Dynamic public room rows (public_join_<code>) are drawn by MainActivity under these.
  public static List<Btn> hudEditor(){return Arrays.asList(
    new Btn("hud_size_down","SIZE -",.03f,.845f,.13f,.075f),
    new Btn("hud_size_up","SIZE +",.175f,.845f,.13f,.075f),
    new Btn("hud_opacity_down","OPACITY -",.32f,.845f,.15f,.075f),
    new Btn("hud_opacity_up","OPACITY +",.485f,.845f,.15f,.075f),
    new Btn("hud_left","LEFT-HANDED",.65f,.845f,.16f,.075f),
    new Btn("hud_reset","RESET",.825f,.845f,.145f,.075f),
    new Btn("hud_done","DONE / SAVE",.39f,.925f,.22f,.06f));}
  public static List<Btn> practiceSetup(){return Arrays.asList(
    new Btn("bots1","1 BOT",.14f,.36f,.22f,.08f),new Btn("bots2","2 BOTS",.39f,.36f,.22f,.08f),new Btn("bots3","3 BOTS",.64f,.36f,.22f,.08f),
    new Btn("diff_easy","EASY",.14f,.48f,.22f,.08f),new Btn("diff_normal","NORMAL",.39f,.48f,.22f,.08f),new Btn("diff_hard","HARD",.64f,.48f,.22f,.08f),
    new Btn("mode_elim","DUEL / ELIMINATION",.14f,.60f,.35f,.075f),new Btn("mode_dm","DEATHMATCH",.51f,.60f,.35f,.075f),
    new Btn("dm_time","MATCH TIME",.32f,.695f,.36f,.065f),
    new Btn("start_practice","START MATCH",.14f,.785f,.34f,.09f),
    new Btn("spectate","SPECTATE BOTS",.52f,.785f,.34f,.09f),new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> connectSetup(){return Arrays.asList(
    new Btn("mode_elim","DUEL / ELIMINATION",.14f,.365f,.35f,.065f),new Btn("mode_dm","DEATHMATCH",.51f,.365f,.35f,.065f),
    new Btn("dm_time","MATCH TIME",.32f,.445f,.36f,.06f),
    new Btn("host","HOST ROOM",.14f,.525f,.34f,.095f),new Btn("join","JOIN WITH CODE",.52f,.525f,.34f,.095f),
    new Btn("manual","MANUAL INVITE CODE (no server at all)",.14f,.645f,.72f,.075f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> hostWait(){return Arrays.asList(
    new Btn("share_invite","SHARE INVITE",.27f,.58f,.46f,.08f),
    new Btn("paste_reply","PASTE FRIEND REPLY CODE",.27f,.66f,.46f,.07f),
    new Btn("cancel_net","CANCEL",.27f,.76f,.46f,.07f));}
  public static List<Btn> settings(){return Arrays.asList(
    new Btn("set_name","PLAYER NAME",.14f,.185f,.72f,.065f),
    new Btn("set_sensitivity","AIM SENSITIVITY",.14f,.262f,.72f,.065f),
    new Btn("set_fireside","FIRE BUTTON SIDE",.14f,.415f,.35f,.07f),
    new Btn("set_sound","SOUND",.51f,.42f,.35f,.07f),
    new Btn("set_vibrate","VIBRATION",.14f,.52f,.35f,.07f),
    new Btn("set_shake","SCREEN SHAKE",.51f,.52f,.35f,.07f),
    new Btn("set_gyro","GYRO AIM",.14f,.62f,.35f,.07f),
    new Btn("set_person","PERSON DETECT (beta)",.51f,.62f,.35f,.07f),
    new Btn("hud_editor","HUD LAYOUT EDITOR — DRAG BUTTONS",.14f,.695f,.35f,.065f),
    new Btn("update_check","CHECK FOR UPDATE",.51f,.695f,.35f,.065f),
    new Btn("next_settings","MORE OPTIONS >>",.27f,.775f,.46f,.075f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  public static List<Btn> settings2(){return Arrays.asList(
    new Btn("set_language","LANGUAGE",.08f,.140f,.40f,.058f),
    new Btn("set_crosshair_style","CROSSHAIR STYLE",.52f,.140f,.40f,.058f),
    new Btn("set_crosshair_color","CROSSHAIR COLOUR",.08f,.208f,.40f,.058f),
    new Btn("set_hud_size","HUD BUTTON SIZE",.52f,.208f,.40f,.058f),
    new Btn("set_hud_opacity","HUD OPACITY",.08f,.276f,.40f,.058f),
    new Btn("set_autofire","AUTO-FIRE",.52f,.276f,.40f,.058f),
    new Btn("set_aimassist","AIM ASSIST",.08f,.344f,.40f,.058f),
    new Btn("set_sfxvol","SFX VOLUME",.52f,.344f,.40f,.058f),
    new Btn("set_musicvol","MUSIC VOLUME",.08f,.412f,.40f,.058f),
    new Btn("set_vibint","VIBRATION POWER",.52f,.412f,.40f,.058f),
    new Btn("set_fps","FPS COUNTER",.08f,.480f,.40f,.058f),
    new Btn("set_colorblind","COLOURBLIND MODE",.52f,.480f,.40f,.058f),
    new Btn("set_dmgnum","DAMAGE NUMBERS",.08f,.548f,.40f,.058f),
    new Btn("set_quality","GRAPHICS QUALITY",.52f,.548f,.40f,.058f),
    new Btn("set_night_mode","NIGHT VISION",.08f,.616f,.40f,.058f),
    new Btn("set_night_red","DIM RED HUD",.52f,.616f,.40f,.058f),
    new Btn("set_torch","TORCH / FLASHLIGHT",.08f,.684f,.40f,.058f),
    new Btn("mic_test","MIC TEST (VOICE CHAT)",.52f,.684f,.40f,.058f),
    new Btn("set_walk","WALK-AROUND VIEWPOINT",.08f,.752f,.40f,.058f),
    new Btn("set_walk_sens","WALK SENSITIVITY",.52f,.752f,.40f,.058f),
    new Btn("back_settings","<< BACK",.27f,.828f,.46f,.065f));}
  // sensitivity slider track (drag)
  public static final float[] SENS_TRACK={.14f,.335f,.72f,.045f};
  public static List<Btn> loadoutSlots(){return Arrays.asList(
    new Btn("slot_primary","PRIMARY",.215f,.115f,.365f,.065f),
    new Btn("slot_secondary","SECONDARY",.605f,.115f,.365f,.065f),
    new Btn("back","BACK",.03f,.03f,.16f,.06f));}
  // v2.3 weapon browser: category column + search/paging + 3x4 card grid.
  public static final int WEAPONS_PER_PAGE=12;
  public static List<Btn> weaponCats(){
    List<Btn> out=new ArrayList<Btn>();
    for(int i=0;i<Weapons.CATEGORIES.length;i++)
      out.add(new Btn("weapon_cat_"+i,Weapons.CATEGORIES[i],.025f,.205f+i*.054f,.165f,.048f));
    return out;}
  public static List<Btn> weaponTools(){return Arrays.asList(
    new Btn("weapon_search","SEARCH",.215f,.195f,.20f,.058f),
    new Btn("weapon_prev","< PREV",.675f,.195f,.14f,.058f),
    new Btn("weapon_next","NEXT >",.83f,.195f,.14f,.058f));}
  public static List<Btn> weaponPage(List<Weapons.W> list,int page){
    List<Btn> out=new ArrayList<Btn>();
    int pages=Math.max(1,(list.size()+WEAPONS_PER_PAGE-1)/WEAPONS_PER_PAGE);
    int pg=Math.max(0,Math.min(page,pages-1));
    for(int i=0;i<WEAPONS_PER_PAGE;i++){int idx=pg*WEAPONS_PER_PAGE+i;if(idx>=list.size())break;
      Weapons.W w=list.get(idx);int c=i%3,r=i/3;
      out.add(new Btn("weapon_"+w.id,w.name,w.category+" \u2022 DMG "+Math.round(w.dmg*(w.pellets>1?w.pellets:1)),
        .215f+c*.257f,.270f+r*.137f,.245f,.125f));}
    return out;}
  public static int weaponPages(int count){return Math.max(1,(count+WEAPONS_PER_PAGE-1)/WEAPONS_PER_PAGE);}
  public static List<Btn> weaponGrid(){return weaponPage(Weapons.ALL,0);}
  public static List<Btn> pause(){return Arrays.asList(
    new Btn("resume","RESUME",.27f,.255f,.46f,.07f),
    new Btn("set_gyro","GYRO AIM",.27f,.335f,.46f,.062f),
    new Btn("hud_editor","HUD LAYOUT EDITOR",.27f,.407f,.46f,.062f),
    new Btn("restart","RESTART MATCH",.27f,.479f,.46f,.062f),
    new Btn("night_toggle","NIGHT VISION",.27f,.551f,.46f,.062f),
    new Btn("torch","TORCH / FLASHLIGHT",.27f,.623f,.46f,.062f),
    new Btn("reconnect","RECONNECT",.27f,.695f,.46f,.06f),
    new Btn("quit_match","QUIT TO MENU",.27f,.765f,.46f,.07f));}
  public static List<Btn> result(){return Arrays.asList(
    new Btn("rematch","REMATCH",.08f,.825f,.27f,.085f),
    new Btn("killcam","KILLCAM",.38f,.825f,.24f,.085f),
    new Btn("quit_match","MAIN MENU",.65f,.825f,.27f,.085f));}
  public static List<Btn> help(){return Arrays.asList(new Btn("back","BACK",.03f,.03f,.16f,.06f),
    new Btn("help_page","NEXT PAGE >>",.72f,.90f,.24f,.07f));}
  // v2.4 lobby: host controls size/bot-fill/auto-start + START; guest readies up.
  public static List<Btn> lobby(boolean host,boolean practice){
    List<Btn> out=new ArrayList<Btn>();
    out.add(new Btn("cancel_net","LEAVE",.03f,.03f,.15f,.065f));
    // v2.5.1: right column re-spaced so explanation/note text never sits on a
    // button (screenshot: note text crossed LIVE ROOM CAMERA) and bottom rows
    // finish well inside the screen at ~20:9.
    if(host||practice){
      for(int i=0;i<MatchLobby.SIZES.length;i++)
        out.add(new Btn("lobby_size_"+MatchLobby.SIZES[i],MatchLobby.SIZES[i]+" PLAYERS",
          .545f+i*.112f,.305f,.105f,.065f));
      out.add(new Btn("mode_elim","ELIMINATION",.545f,.385f,.21f,.06f));
      out.add(new Btn("mode_dm","DEATHMATCH",.765f,.385f,.21f,.06f));
      out.add(new Btn("dm_time","MATCH TIME",.545f,.46f,.21f,.055f));
      if(!practice){
        out.add(new Btn("lobby_botfill","BOT FILL",.765f,.46f,.21f,.055f));
        out.add(new Btn("lobby_autostart","AUTO-START",.545f,.53f,.21f,.055f));
        out.add(new Btn("share_invite","INVITE / SHARE CODE",.765f,.53f,.21f,.055f));
      }
      if(!practice)out.add(new Btn("live_room","LIVE ROOM CAMERA",.545f,.60f,.43f,.06f));
      out.add(new Btn("lobby_start",practice?"START MATCH":"START MATCH (HOST)",.545f,.675f,.43f,.085f));
    }else{
      out.add(new Btn("lobby_ready","I AM READY",.545f,.46f,.43f,.085f));
      out.add(new Btn("share_invite","SHARE ROOM CODE",.545f,.56f,.43f,.065f));
      out.add(new Btn("live_room","LIVE ROOM CAMERA",.545f,.64f,.43f,.06f));
    }
    if(!practice)out.add(new Btn("paste_reply","PASTE REPLY CODE",.545f,.775f,.43f,.055f));
    return out;}
  /** v2.4 HUD zones {x,y,w,h} normalized: score, banner, feed, hp, ammo.
      Feed/banner/timer/scoreboard must never overlap each other or controls. */
  public static float[][] hudZones(){
    return new float[][]{
      {.30f,.012f,.40f,.086f},   // score + mode/timer pill
      {.30f,.108f,.40f,.075f},   // round banner pill (below score, never over it)
      {.025f,.292f,.30f,.045f},  // single-line feed (below HP/armor, clear of joystick)
      {.025f,.215f,.24f,.033f},  // HP bar
      {.700f,.900f,.185f,.078f}};// ammo panel
  }
  /** v2.5.1 in-app toast banner zone: top-centre, clear of every lobby button
   *  (the Android toast covered LIVE ROOM CAMERA / START in the screenshot). */
  public static float[] toastZone(){return new float[]{.24f,.012f,.52f,.14f};}
  public static boolean rectsDisjoint(float[] a,float[] b){
    return a[0]+a[2]<=b[0]+0.001f||b[0]+b[2]<=a[0]+0.001f
        ||a[1]+a[3]<=b[1]+0.001f||b[1]+b[3]<=a[1]+0.001f;}
  public static List<List<Btn>> allScreens(){return Arrays.asList(menu(),nameSetup(),profile(),profileQr(),chatList(),chatThread(),friends(),publicLobby(),hudEditor(),practiceSetup(),connectSetup(),hostWait(),settings(),settings2(),loadoutSlots(),weaponGrid(),weaponCats(),weaponTools(),pause(),result(),help(),picker(8),picker(4),pickerStepper(),lobby(true,false),lobby(false,false),lobby(true,true));}
  public static Btn hitTest(List<Btn> btns,float nx,float ny){for(Btn b:btns)if(b.hit(nx,ny))return b;return null;}
}
