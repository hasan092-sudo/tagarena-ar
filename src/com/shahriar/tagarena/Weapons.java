package com.shahriar.tagarena;
import java.util.*;
public final class Weapons {
  public enum Kind { HITSCAN, PELLET, PROJECTILE, HOMING, SPLASH_ARC, CHARGE, BEAM, CONE, MELEE }
  public static final class W {
    public final String id,name,desc; public final Kind kind;
    public final float dmg,headMult,rpm,reloadSec,spread,pellets,projSpeed,splash,range,falloff,zoom,recoil;
    public final int mag,reserve,color; public final boolean auto;
    W(String id,String name,Kind k,float dmg,float hm,float rpm,int mag,int res,float reload,float spread,float pellets,float proj,float splash,float range,float fall,float zoom,float recoil,boolean auto,int color,String desc){
      this.id=id;this.name=name;this.kind=k;this.dmg=dmg;this.headMult=hm;this.rpm=rpm;this.mag=mag;this.reserve=res;this.reloadSec=reload;this.spread=spread;this.pellets=pellets;this.projSpeed=proj;this.splash=splash;this.range=range;this.falloff=fall;this.zoom=zoom;this.recoil=recoil;this.auto=auto;this.color=color;this.desc=desc;}
  }
  public static final List<W> ALL = new ArrayList<W>();
  static {
    // dmg per hit vs 500 HP (reference). rpm, mag, reserve, reload s, spread px@1080, pellets, proj px/s, splash px, range m, falloff start m, zoom, recoil
    add(new W("pistol","Pistol",Kind.HITSCAN,28,2.0f,420,17,85,1.1f,6,1,0,0,40,18,1.25f,4,false,0xFFB0BEC5,"Fast, accurate sidearm"));
    add(new W("revolver","Revolver",Kind.HITSCAN,78,2.2f,150,6,36,1.8f,3,1,0,0,50,25,1.4f,10,false,0xFFFFCC80,"Heavy 6-shot hand cannon"));
    add(new W("smg","SMG",Kind.HITSCAN,20,1.7f,900,32,160,1.4f,14,1,0,0,30,12,1.2f,3,true,0xFF80DEEA,"Very fast, close range"));
    add(new W("ar","Assault Rifle",Kind.HITSCAN,32,2.0f,600,30,150,1.6f,8,1,0,0,60,28,1.5f,5,true,0xFFA5D6A7,"All-round auto rifle"));
    add(new W("lmg","LMG",Kind.HITSCAN,28,1.8f,550,75,150,3.2f,16,1,0,0,55,24,1.35f,6,true,0xFFCE93D8,"75-round suppression"));
    add(new W("shotgun","Shotgun",Kind.PELLET,19,1.6f,80,6,30,2.4f,55,8,0,0,22,8,1.15f,14,false,0xFFFFAB91,"8 pellets, huge close damage"));
    add(new W("sniper","Sniper Rifle",Kind.HITSCAN,220,2.5f,35,5,20,2.8f,0.5f,1,0,0,120,80,4.0f,18,false,0xFF90CAF9,"Scope zoom, one-shot headshot"));
    add(new W("dmr","DMR",Kind.HITSCAN,85,2.2f,180,10,50,1.9f,2,1,0,0,90,50,2.5f,9,false,0xFF9FA8DA,"Semi-auto marksman rifle"));
    add(new W("crossbow","Crossbow",Kind.PROJECTILE,170,2.0f,45,1,18,1.6f,1,1,900,0,70,45,2.0f,6,false,0xFFBCAAA4,"Silent bolt projectile"));
    add(new W("bow","Bow",Kind.PROJECTILE,135,2.0f,55,1,24,1.1f,2,1,760,0,60,35,1.8f,4,false,0xFFDCE775,"Arrow projectile, fast reload"));
    add(new W("grenade","Grenade Launcher",Kind.SPLASH_ARC,120,1.0f,60,4,12,2.2f,10,1,620,150,45,30,1.3f,12,false,0xFFFFF176,"Arcing grenades, splash damage"));
    add(new W("missile","Missile Launcher",Kind.HOMING,240,1.0f,25,1,4,3.5f,4,1,520,210,90,60,1.6f,20,false,0xFFFF8A65,"LOCK-ON homing missile, big splash"));
    add(new W("minigun","Minigun",Kind.HITSCAN,17,1.6f,1200,150,300,4.0f,22,1,0,0,40,16,1.2f,2,true,0xFFEF9A9A,"Spin-up, 1200 RPM storm"));
    add(new W("railgun","Railgun",Kind.CHARGE,260,2.0f,30,4,12,2.6f,0,1,0,0,110,90,2.2f,16,false,0xFF80CBC4,"Hold FIRE to charge, piercing beam"));
    add(new W("laser","Laser Gun",Kind.BEAM,14,1.5f,600,100,200,1.8f,0,1,0,0,65,40,1.6f,1,true,0xFFFF5252,"Continuous laser beam"));
    add(new W("freeze","Freeze Gun",Kind.BEAM,9,1.3f,600,80,160,1.8f,3,1,0,0,35,20,1.3f,1,true,0xFF81D4FA,"Slows opponent movement + fire"));
    add(new W("flame","Flamethrower",Kind.CONE,11,1.2f,720,120,240,2.4f,40,1,0,0,14,6,1.1f,1,true,0xFFFF9800,"Short-range fire cone"));
    add(new W("knife","Knife / Melee",Kind.MELEE,150,1.0f,90,999,0,0,0,1,0,0,3,3,1.0f,0,false,0xFFE0E0E0,"Close-range slash, no ammo"));
  }
  static void add(W w){ALL.add(w);}
  public static W byId(String id){for(W w:ALL)if(w.id.equals(id))return w;return ALL.get(0);}
  public static int indexOf(String id){for(int i=0;i<ALL.size();i++)if(ALL.get(i).id.equals(id))return i;return 0;}
}
