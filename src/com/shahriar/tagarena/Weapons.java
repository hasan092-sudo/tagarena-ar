package com.shahriar.tagarena;
import java.util.*;
public final class Weapons {
  public static final String[] CATEGORIES={"ALL","MELEE","HISTORICAL","PISTOLS","SMGS","RIFLES",
    "SNIPERS","SHOTGUNS","HEAVY","LAUNCHERS","FUTURE","THROWABLES"};
  public enum Kind { HITSCAN, PELLET, PROJECTILE, HOMING, SPLASH_ARC, CHARGE, BEAM, CONE, MELEE }
  public static final class W {
    public final String id,name,desc,category,effect; public final Kind kind;
    public final float dmg,headMult,rpm,reloadSec,spread,pellets,projSpeed,splash,range,falloff,zoom,recoil;
    public final int mag,reserve,color; public final boolean auto;
    W(String id,String name,Kind k,float dmg,float hm,float rpm,int mag,int res,float reload,float spread,float pellets,float proj,float splash,float range,float fall,float zoom,float recoil,boolean auto,int color,String desc){
      this(id,name,"RIFLES","none",k,dmg,hm,rpm,mag,res,reload,spread,pellets,proj,splash,range,fall,zoom,recoil,auto,color,desc);}
    W(String id,String name,String cat,String effect,Kind k,float dmg,float hm,float rpm,int mag,int res,float reload,float spread,float pellets,float proj,float splash,float range,float fall,float zoom,float recoil,boolean auto,int color,String desc){
      this.id=id;this.name=name;category=cat;this.effect=effect;this.kind=k;this.dmg=dmg;this.headMult=hm;this.rpm=rpm;this.mag=mag;this.reserve=res;this.reloadSec=reload;this.spread=spread;this.pellets=pellets;this.projSpeed=proj;this.splash=splash;this.range=range;this.falloff=fall;this.zoom=zoom;this.recoil=recoil;this.auto=auto;this.color=color;this.desc=desc;}
  }
  public static final List<W> ALL = new ArrayList<W>();
  static {
    // dmg per hit vs 500 HP (reference). rpm, mag, reserve, reload s, spread px@1080, pellets, proj px/s, splash px, range m, falloff start m, zoom, recoil
    add(new W("pistol","Pistol","PISTOLS","none",Kind.HITSCAN,28,2.0f,420,24,240,1.8f,6,1,0,0,40,18,1.25f,4,false,0xFFB0BEC5,"Fast, accurate sidearm"));
    add(new W("revolver","Revolver","PISTOLS","none",Kind.HITSCAN,78,2.2f,150,8,96,3.4f,3,1,0,0,50,25,1.4f,10,false,0xFFFFCC80,"Heavy hand cannon"));
    add(new W("smg","SMG","SMGS","none",Kind.HITSCAN,20,1.7f,900,45,450,2.2f,14,1,0,0,30,12,1.2f,3,true,0xFF80DEEA,"Very fast, close range"));
    add(new W("ar","Assault Rifle","RIFLES","none",Kind.HITSCAN,32,2.0f,600,40,400,2.4f,8,1,0,0,60,28,1.5f,5,true,0xFFA5D6A7,"All-round auto rifle"));
    add(new W("lmg","LMG","HEAVY","none",Kind.HITSCAN,28,1.8f,550,100,600,5.8f,16,1,0,0,55,24,1.35f,6,true,0xFFCE93D8,"100-round suppression"));
    add(new W("shotgun","Shotgun","SHOTGUNS","knockback",Kind.PELLET,19,1.6f,80,8,80,2.9f,55,8,0,0,22,8,1.15f,14,false,0xFFFFAB91,"8 pellets, huge close damage"));
    add(new W("sniper","Sniper Rifle","SNIPERS","none",Kind.HITSCAN,220,2.5f,35,6,60,2.7f,0.5f,1,0,0,120,80,4.0f,18,false,0xFF90CAF9,"Scope zoom, one-shot headshot"));
    add(new W("dmr","DMR","SNIPERS","none",Kind.HITSCAN,85,2.2f,180,15,150,2.7f,2,1,0,0,90,50,2.5f,9,false,0xFF9FA8DA,"Semi-auto marksman rifle"));
    add(new W("crossbow","Crossbow","HISTORICAL","none",Kind.PROJECTILE,170,2.0f,45,1,40,3.6f,1,1,900,0,70,45,2.0f,6,false,0xFFBCAAA4,"Silent bolt projectile"));
    add(new W("bow","Bow","HISTORICAL","none",Kind.PROJECTILE,135,2.0f,55,1,60,1.6f,2,1,760,0,60,35,1.8f,4,false,0xFFDCE775,"Arrow projectile, fast reload"));
    add(new W("grenade","Grenade Launcher","LAUNCHERS","none",Kind.SPLASH_ARC,120,1.0f,60,6,36,4.2f,10,1,620,150,45,30,1.3f,12,false,0xFFFFF176,"Arcing grenades, splash damage"));
    add(new W("missile","Missile Launcher","LAUNCHERS","none",Kind.HOMING,240,1.0f,25,2,12,5.5f,4,1,520,210,90,60,1.6f,20,false,0xFFFF8A65,"LOCK-ON homing missile, big splash"));
    add(new W("minigun","Minigun","HEAVY","none",Kind.HITSCAN,17,1.6f,1200,200,1000,7f,22,1,0,0,40,16,1.2f,2,true,0xFFEF9A9A,"Spin-up, 1200 RPM storm"));
    add(new W("railgun","Railgun","FUTURE","none",Kind.CHARGE,260,2.0f,30,6,36,2f,0,1,0,0,110,90,2.2f,16,false,0xFF80CBC4,"Hold FIRE to charge, piercing beam"));
    add(new W("laser","Laser Gun","FUTURE","burn",Kind.BEAM,14,1.5f,600,150,900,2f,0,1,0,0,65,40,1.6f,1,true,0xFFFF5252,"Continuous laser beam"));
    add(new W("freeze","Freeze Gun","FUTURE","slow",Kind.BEAM,9,1.3f,600,120,720,2f,3,1,0,0,35,20,1.3f,1,true,0xFF81D4FA,"Slows opponent movement + fire"));
    add(new W("flame","Flamethrower","HEAVY","burn",Kind.CONE,11,1.2f,720,180,900,5.8f,40,1,0,0,14,6,1.1f,1,true,0xFFFF9800,"Short-range fire cone"));
    add(new W("knife","Knife / Melee","MELEE","none",Kind.MELEE,150,1.0f,90,999,0,0f,0,1,0,0,3,3,1.0f,0,false,0xFFE0E0E0,"Close-range slash, no ammo"));
    // ---- v2.3: all weapons in the world, old and new (51 more, 69 total) ----
    add(new W("sword","Knight Sword","MELEE","none",Kind.MELEE,175,1.0f,70,999,0,0f,0,1,0,0,4,4,1,0,false,0xFFCFD8DC,"Long reach, heavy slash"));
    add(new W("katana","Katana","MELEE","none",Kind.MELEE,160,1.2f,110,999,0,0f,0,1,0,0,4,4,1,0,false,0xFFFF8A80,"Fast precision cuts"));
    add(new W("axe","Battle Axe","MELEE","knockback",Kind.MELEE,210,1.0f,50,999,0,0f,0,1,0,0,3.5f,3.5f,1,0,false,0xFFFFAB91,"Slow, crushing chop"));
    add(new W("spear","War Spear","MELEE","none",Kind.MELEE,165,1.1f,75,999,0,0f,0,1,0,0,5.5f,5.5f,1,0,false,0xFFA1887F,"Longest melee reach"));
    add(new W("mace","Spiked Mace","MELEE","stun",Kind.MELEE,185,1.0f,55,999,0,0f,0,1,0,0,3.5f,3.5f,1,0,false,0xFF90A4AE,"Stunning heavy blows"));
    add(new W("dagger","Dagger","MELEE","none",Kind.MELEE,110,1.3f,160,999,0,0f,0,1,0,0,3,3,1,0,false,0xFFB39DDB,"Very fast stabs"));
    add(new W("war_hammer","War Hammer","MELEE","knockback",Kind.MELEE,240,1.0f,42,999,0,0f,0,1,0,0,3.5f,3.5f,1,0,false,0xFFFFD54F,"Huge knockback smash"));
    add(new W("staff","Battle Staff","MELEE","stun",Kind.MELEE,130,1.0f,100,999,0,0f,0,1,0,0,5,5,1,0,false,0xFF80CBC4,"Long staff, stunning sweeps"));
    add(new W("slingshot","Slingshot","HISTORICAL","stun",Kind.PROJECTILE,55,1.8f,90,1,80,1.6f,6,1,620,0,35,18,1.2f,2,false,0xFFD7CCC8,"Stones that stun"));
    add(new W("musket","Musket","HISTORICAL","none",Kind.HITSCAN,190,2.0f,18,1,30,6f,9,1,0,0,70,35,1.4f,16,false,0xFFBCAAA4,"One huge shot, slow reload"));
    add(new W("flintlock","Flintlock Pistol","HISTORICAL","none",Kind.HITSCAN,120,2.0f,30,1,40,5f,10,1,0,0,35,16,1.2f,12,false,0xFFFFCC80,"Pirate-era hand cannon"));
    add(new W("blunderbuss","Blunderbuss","HISTORICAL","knockback",Kind.PELLET,22,1.4f,35,1,30,5f,80,10,0,0,18,7,1.1f,20,false,0xFFFFAB91,"10-pellet antique blast"));
    add(new W("longbow","Longbow","HISTORICAL","none",Kind.PROJECTILE,175,2.2f,40,1,50,1.6f,1,1,920,0,85,55,2.2f,5,false,0xFFAED581,"Long-range power arrows"));
    add(new W("hand_cannon","Hand Cannon","HISTORICAL","knockback",Kind.SPLASH_ARC,170,1.0f,22,1,25,5f,14,1,520,130,45,28,1.2f,20,false,0xFF8D6E63,"Explosive cannon balls"));
    add(new W("machine_pistol","Machine Pistol","PISTOLS","none",Kind.HITSCAN,16,1.6f,1000,36,360,1.8f,20,1,0,0,26,11,1.15f,3,true,0xFF80DEEA,"Full-auto pocket SMG"));
    add(new W("heavy_pistol","Heavy Pistol","PISTOLS","none",Kind.HITSCAN,52,2.1f,260,12,144,1.8f,5,1,0,0,45,22,1.35f,8,false,0xFFFFD54F,"Hard-hitting sidearm"));
    add(new W("compact_pistol","Compact Pistol","PISTOLS","none",Kind.HITSCAN,24,1.9f,480,18,216,1.8f,8,1,0,0,34,15,1.2f,3,false,0xFFB0BEC5,"Quick reload, easy control"));
    add(new W("burst_pistol","Burst Pistol","PISTOLS","none",Kind.HITSCAN,26,1.9f,700,27,270,1.8f,7,1,0,0,38,18,1.3f,4,true,0xFFA5D6A7,"Rapid burst fire"));
    add(new W("micro_smg","Micro SMG","SMGS","none",Kind.HITSCAN,15,1.6f,1100,40,480,2.2f,24,1,0,0,24,10,1.1f,3,true,0xFF4DD0E1,"Fastest fire rate"));
    add(new W("tactical_smg","Tactical SMG","SMGS","none",Kind.HITSCAN,24,1.8f,750,38,456,2.2f,10,1,0,0,38,18,1.35f,4,true,0xFF81C784,"Accurate, longer range"));
    add(new W("heavy_smg","Heavy SMG","SMGS","none",Kind.HITSCAN,30,1.8f,620,34,408,2.2f,13,1,0,0,34,15,1.25f,6,true,0xFFBA68C8,"Big-calibre SMG punch"));
    add(new W("battle_rifle","Battle Rifle","RIFLES","none",Kind.HITSCAN,46,2.1f,420,25,300,2.8f,6,1,0,0,75,40,1.7f,8,true,0xFFA5D6A7,"Powerful full-power rounds"));
    add(new W("carbine","Carbine","RIFLES","none",Kind.HITSCAN,29,1.9f,680,36,432,2.4f,7,1,0,0,52,24,1.45f,4,true,0xFFC5E1A5,"Light, fast handling"));
    add(new W("burst_rifle","Burst Rifle","RIFLES","none",Kind.HITSCAN,36,2.0f,800,30,360,2.4f,4,1,0,0,62,32,1.6f,5,true,0xFF9CCC65,"Precise burst fire"));
    add(new W("lever_rifle","Lever Rifle","RIFLES","none",Kind.HITSCAN,95,2.2f,110,10,120,2.8f,2,1,0,0,80,45,1.8f,11,false,0xFFD7CCC8,"Cowboy lever action"));
    add(new W("bullpup_rifle","Bullpup Rifle","RIFLES","none",Kind.HITSCAN,31,2.0f,640,42,504,2.4f,8,1,0,0,58,27,1.55f,5,true,0xFF80CBC4,"Compact, big magazine"));
    add(new W("anti_materiel","Anti-Materiel Rifle","SNIPERS","knockback",Kind.HITSCAN,320,2.2f,22,4,40,3.4f,0.4f,1,0,0,140,95,4.5f,24,false,0xFF64B5F6,"Massive .50-cal class shot"));
    add(new W("scout_rifle","Scout Rifle","SNIPERS","none",Kind.HITSCAN,130,2.3f,90,8,96,2.7f,1,1,0,0,95,60,3.0f,12,false,0xFF90CAF9,"Fast bolt, mobile sniper"));
    add(new W("hunting_rifle","Hunting Rifle","SNIPERS","none",Kind.HITSCAN,150,2.4f,60,6,72,2.7f,1,1,0,0,100,65,3.2f,14,false,0xFFA1887F,"Classic scoped hunter"));
    add(new W("pump_shotgun","Pump Shotgun","SHOTGUNS","knockback",Kind.PELLET,21,1.6f,65,7,84,4.6f,48,8,0,0,24,9,1.15f,15,false,0xFFFFAB91,"Pump-action power"));
    add(new W("auto_shotgun","Auto Shotgun","SHOTGUNS","knockback",Kind.PELLET,15,1.5f,240,12,144,2.9f,52,8,0,0,20,8,1.1f,11,true,0xFFFF8A65,"Full-auto pellet storm"));
    add(new W("double_barrel","Double Barrel","SHOTGUNS","knockback",Kind.PELLET,26,1.6f,90,2,60,2.7f,60,10,0,0,20,8,1.1f,22,false,0xFFBCAAA4,"Two huge barrels"));
    add(new W("slug_shotgun","Slug Shotgun","SHOTGUNS","none",Kind.HITSCAN,115,1.9f,70,6,72,4.6f,3,1,0,0,55,28,1.6f,16,false,0xFFFFCC80,"Single heavy slug"));
    add(new W("saw","Squad Automatic","HEAVY","none",Kind.HITSCAN,26,1.8f,700,120,720,5.8f,15,1,0,0,52,23,1.3f,6,true,0xFFCE93D8,"120-round belt feed"));
    add(new W("gatling","Gatling Gun","HEAVY","none",Kind.HITSCAN,19,1.6f,1000,160,960,7f,20,1,0,0,42,17,1.2f,3,true,0xFFEF9A9A,"Rotating multi-barrel"));
    add(new W("rocket_launcher","Rocket Launcher","LAUNCHERS","none",Kind.PROJECTILE,230,1.0f,35,1,20,4.2f,6,1,680,190,80,55,1.5f,18,false,0xFFFF8A65,"Straight rocket, big splash"));
    add(new W("mortar","Mortar","LAUNCHERS","none",Kind.SPLASH_ARC,260,1.0f,20,1,15,5f,18,1,460,240,70,45,1.3f,22,false,0xFFFFF176,"High-arc heavy shell"));
    add(new W("recoilless","Recoilless Rifle","LAUNCHERS","knockback",Kind.PROJECTILE,210,1.0f,40,1,20,4.2f,4,1,820,160,85,60,1.8f,14,false,0xFFA5D6A7,"Fast anti-armour shell"));
    add(new W("airburst","Airburst Launcher","LAUNCHERS","none",Kind.SPLASH_ARC,95,1.0f,90,8,48,4.2f,12,1,640,170,50,32,1.35f,10,false,0xFFFFE082,"Bursting air shells"));
    add(new W("plasma_rifle","Plasma Rifle","FUTURE","burn",Kind.PROJECTILE,58,1.7f,360,30,360,2f,4,1,760,60,60,38,1.5f,5,true,0xFF69F0AE,"Burning plasma bolts"));
    add(new W("plasma_pistol","Plasma Pistol","FUTURE","burn",Kind.PROJECTILE,44,1.8f,300,18,216,2f,5,1,700,40,42,25,1.3f,4,false,0xFF00E5FF,"Compact plasma sidearm"));
    add(new W("emp_gun","EMP Blaster","FUTURE","emp",Kind.BEAM,18,1.2f,420,60,600,2f,2,1,0,0,45,28,1.4f,2,true,0xFF7C4DFF,"Slows + delays enemy fire"));
    add(new W("tesla_arc","Tesla Arc Gun","FUTURE","stun",Kind.BEAM,16,1.3f,540,90,720,2f,5,1,0,0,32,18,1.25f,1,true,0xFF40C4FF,"Lightning that stuns"));
    add(new W("sonic_blaster","Sonic Blaster","FUTURE","knockback",Kind.CONE,26,1.1f,240,24,288,2f,34,1,0,0,20,10,1.15f,6,false,0xFFB388FF,"Sound-wave knockback"));
    add(new W("gravity_gun","Gravity Cannon","FUTURE","knockback",Kind.CHARGE,190,1.2f,36,8,64,2f,2,1,0,120,55,38,1.6f,14,false,0xFF8C9EFF,"Charged gravity blast"));
    add(new W("frag_grenade","Frag Grenades","THROWABLES","none",Kind.SPLASH_ARC,150,1.0f,55,4,40,1.1f,10,1,600,180,42,28,1.2f,6,false,0xFFFFF176,"Thrown fragmentation grenades"));
    add(new W("smoke_grenade","Smoke Grenades","THROWABLES","smoke",Kind.SPLASH_ARC,45,1.0f,55,4,40,1.1f,10,1,600,170,42,28,1.2f,4,false,0xFFB0BEC5,"Damage + smoke screen"));
    add(new W("flash_grenade","Flash Grenades","THROWABLES","flash",Kind.SPLASH_ARC,45,1.0f,55,4,40,1.1f,10,1,600,170,42,28,1.2f,4,false,0xFFFFFFFF,"Damage + blinding flash"));
    add(new W("incendiary","Incendiary Grenades","THROWABLES","burn",Kind.SPLASH_ARC,110,1.0f,50,4,40,1.1f,10,1,580,175,42,28,1.2f,6,false,0xFFFF7043,"Burning splash damage"));
    add(new W("throwing_knives","Throwing Knives","THROWABLES","none",Kind.PROJECTILE,95,2.0f,120,6,72,1.1f,3,1,820,0,38,22,1.3f,3,false,0xFFE0E0E0,"Silent thrown blades"));
    add(new W("taser","Taser / Stun Gun","THROWABLES","stun",Kind.HITSCAN,48,1.2f,120,4,48,1.1f,4,1,0,0,16,9,1.15f,5,false,0xFFFFD740,"Electric stun, close range"));

    // ---- v2.3 exhaustive expansion: every weapon family/era represented (111 total) ----
    add(new W("club","War Club","MELEE","stun",Kind.MELEE,140,1.0f,85,999,0,0f,0,1,0,0,3.5f,3.5f,1,0,false,0xFFA1887F,"Ancient stunning club"));
    add(new W("rapier","Rapier","MELEE","none",Kind.MELEE,145,1.4f,120,999,0,0f,0,1,0,0,4.5f,4.5f,1,0,false,0xFFCFD8DC,"Fencing thrusts"));
    add(new W("scimitar","Scimitar","MELEE","none",Kind.MELEE,165,1.1f,95,999,0,0f,0,1,0,0,4,4,1,0,false,0xFFFFD54F,"Curved cavalry blade"));
    add(new W("trident","Trident","MELEE","none",Kind.MELEE,175,1.1f,65,999,0,0f,0,1,0,0,5.5f,5.5f,1,0,false,0xFF4FC3F7,"Three-pronged spear"));
    add(new W("nunchaku","Nunchaku","MELEE","stun",Kind.MELEE,105,1.0f,180,999,0,0f,0,1,0,0,3.5f,3.5f,1,0,false,0xFFBA68C8,"Blinding fast flails"));
    add(new W("halberd","Halberd","MELEE","knockback",Kind.MELEE,200,1.0f,48,999,0,0f,0,1,0,0,5.5f,5.5f,1,0,false,0xFF90A4AE,"Axe-spear polearm"));
    add(new W("recurve_bow","Recurve Bow","HISTORICAL","none",Kind.PROJECTILE,150,2.1f,50,1,60,1.6f,1,1,840,0,72,45,2.0f,4,false,0xFFDCE775,"Olympic recurve power"));
    add(new W("compound_bow","Compound Bow","HISTORICAL","none",Kind.PROJECTILE,185,2.2f,42,1,50,1.6f,1,1,980,0,80,55,2.4f,5,false,0xFFAED581,"Pulley-powered arrows"));
    add(new W("pistol_crossbow","Pistol Crossbow","HISTORICAL","none",Kind.PROJECTILE,95,1.9f,70,1,70,3.6f,3,1,680,0,42,24,1.4f,3,false,0xFFBCAAA4,"One-hand bolt shooter"));
    add(new W("repeating_crossbow","Repeating Crossbow","HISTORICAL","none",Kind.PROJECTILE,80,1.7f,180,10,120,3.6f,6,1,720,0,48,28,1.5f,4,true,0xFFD7CCC8,"Magazine-fed bolts"));
    add(new W("pepperbox","Pepperbox Revolver","HISTORICAL","none",Kind.HITSCAN,62,1.9f,200,6,72,5f,12,1,0,0,32,15,1.2f,9,false,0xFFFFCC80,"Multi-barrel antique"));
    add(new W("derringer","Derringer","PISTOLS","none",Kind.HITSCAN,68,2.0f,140,2,60,2.8f,9,1,0,0,24,11,1.1f,10,false,0xFFFFD54F,"Tiny two-shot pocket gun"));
    add(new W("target_pistol","Target Pistol","PISTOLS","none",Kind.HITSCAN,34,2.3f,300,10,150,1.8f,1,1,0,0,55,32,1.6f,3,false,0xFFB0BEC5,"Olympic precision"));
    add(new W("pdw","PDW","SMGS","none",Kind.HITSCAN,23,1.8f,850,42,504,2.2f,11,1,0,0,40,20,1.4f,4,true,0xFF4DD0E1,"Personal defence weapon"));
    add(new W("suppressed_smg","Suppressed SMG","SMGS","none",Kind.HITSCAN,21,1.8f,800,36,432,2.2f,8,1,0,0,36,17,1.35f,3,true,0xFF78909C,"Quiet close-quarters"));
    add(new W("classic_smg","Classic SMG","SMGS","none",Kind.HITSCAN,22,1.7f,650,32,384,2.2f,15,1,0,0,32,14,1.2f,5,true,0xFFA1887F,"WW2-era submachine gun"));
    add(new W("ak_style_rifle","AK-Style Rifle","RIFLES","none",Kind.HITSCAN,38,2.0f,560,36,432,2.4f,11,1,0,0,62,30,1.5f,7,true,0xFFFFAB91,"Hard-hitting, rugged"));
    add(new W("m16_style_rifle","M16-Style Rifle","RIFLES","none",Kind.HITSCAN,31,2.0f,720,36,432,2.4f,6,1,0,0,66,34,1.6f,4,true,0xFFA5D6A7,"Accurate, fast bursts"));
    add(new W("g36_style_rifle","G36-Style Rifle","RIFLES","none",Kind.HITSCAN,33,2.0f,620,36,432,2.4f,7,1,0,0,60,29,1.7f,5,true,0xFF81C784,"Polymer service rifle"));
    add(new W("aug_style_rifle","AUG-Style Bullpup","RIFLES","none",Kind.HITSCAN,32,2.0f,660,40,480,2.4f,7,1,0,0,60,29,1.8f,5,true,0xFF80CBC4,"Scoped bullpup rifle"));
    add(new W("famas_style_rifle","FAMAS-Style Bullpup","RIFLES","none",Kind.HITSCAN,30,1.9f,900,30,420,2.4f,10,1,0,0,56,26,1.5f,5,true,0xFF9CCC65,"Very fast bullpup"));
    add(new W("scar_style_rifle","SCAR-Style Rifle","RIFLES","none",Kind.HITSCAN,40,2.1f,540,28,336,2.4f,7,1,0,0,68,36,1.7f,7,true,0xFFFFD54F,"Heavy special-forces rifle"));
    add(new W("bolt_sniper","Bolt-Action Sniper","SNIPERS","none",Kind.HITSCAN,240,2.5f,32,5,60,3.4f,0.5f,1,0,0,125,85,4.2f,19,false,0xFF64B5F6,"Classic bolt-action power"));
    add(new W("semi_sniper","Semi-Auto Sniper","SNIPERS","none",Kind.HITSCAN,165,2.3f,110,10,100,2.7f,1,1,0,0,105,70,3.4f,13,false,0xFF90CAF9,"Fast follow-up shots"));
    add(new W("lever_shotgun","Lever Shotgun","SHOTGUNS","knockback",Kind.PELLET,20,1.6f,75,6,72,4.6f,50,8,0,0,23,9,1.15f,15,false,0xFFBCAAA4,"Lever-action scattergun"));
    add(new W("sawed_off","Sawed-Off Shotgun","SHOTGUNS","knockback",Kind.PELLET,28,1.5f,100,2,60,4.6f,85,10,0,0,14,6,1.05f,24,false,0xFFFF8A65,"Devastating point-blank"));
    add(new W("gpmg","GPMG","HEAVY","none",Kind.HITSCAN,34,1.9f,650,100,700,5.8f,14,1,0,0,65,32,1.45f,7,true,0xFFBA68C8,"General-purpose machine gun"));
    add(new W("hmg","Heavy Machine Gun","HEAVY","knockback",Kind.HITSCAN,52,1.9f,480,80,560,7f,13,1,0,0,80,42,1.6f,10,true,0xFFEF5350,".50-cal class suppression"));
    add(new W("aa12_style","AA-12 Style Auto Shotgun","SHOTGUNS","knockback",Kind.PELLET,16,1.5f,300,20,200,2.9f,54,8,0,0,21,8,1.1f,12,true,0xFFFF7043,"Drum-fed auto shotgun"));
    add(new W("rpg","RPG Launcher","LAUNCHERS","none",Kind.PROJECTILE,250,1.0f,30,1,20,4.2f,8,1,600,200,75,50,1.4f,19,false,0xFFFF8A65,"Shoulder-fired rocket"));
    add(new W("atgm","Guided AT Missile","LAUNCHERS","none",Kind.HOMING,300,1.0f,18,1,12,5.5f,3,1,480,230,100,70,1.8f,22,false,0xFFFF7043,"Heavy guided missile"));
    add(new W("manpads","MANPADS Launcher","LAUNCHERS","none",Kind.HOMING,220,1.0f,22,1,14,5.5f,3,1,700,180,110,75,2.0f,18,false,0xFFFFAB91,"Fast lock-on missile"));
    add(new W("underbarrel_gl","Underbarrel Grenade Launcher","LAUNCHERS","none",Kind.SPLASH_ARC,105,1.0f,70,4,40,4.2f,9,1,600,140,45,30,1.3f,10,false,0xFFFFF176,"Rifle-mounted grenades"));
    add(new W("napalm","Napalm Launcher","LAUNCHERS","burn",Kind.SPLASH_ARC,130,1.0f,40,4,32,4.2f,12,1,540,190,48,30,1.3f,12,false,0xFFFF5722,"Burning splash shells"));
    add(new W("ion_cannon","Ion Cannon","FUTURE","emp",Kind.CHARGE,230,1.3f,28,6,48,2f,1,1,0,100,95,70,2.0f,15,false,0xFF7C4DFF,"Charged ion blast + EMP"));
    add(new W("photon_rifle","Photon Rifle","FUTURE","burn",Kind.BEAM,20,1.6f,500,120,840,2f,0,1,0,0,75,48,1.8f,1,true,0xFFFFFF00,"Pure light beam"));
    add(new W("cryo_cannon","Cryo Cannon","FUTURE","slow",Kind.CONE,20,1.2f,420,90,720,2f,30,1,0,0,24,12,1.2f,2,true,0xFF81D4FA,"Freezing cone, heavy slow"));
    add(new W("acid_sprayer","Acid Sprayer","FUTURE","burn",Kind.CONE,17,1.1f,600,120,840,2f,36,1,0,0,18,8,1.1f,1,true,0xFF69F0AE,"Corrosive acid cone"));
    add(new W("shuriken","Shuriken","THROWABLES","none",Kind.PROJECTILE,70,1.8f,180,8,96,1.1f,4,1,860,0,34,19,1.25f,2,false,0xFFCFD8DC,"Spinning ninja stars"));
    add(new W("molotov","Molotov Cocktails","THROWABLES","burn",Kind.SPLASH_ARC,100,1.0f,50,4,40,1.1f,10,1,560,165,40,26,1.2f,5,false,0xFFFF7043,"Burning bottles"));
    add(new W("sticky_grenade","Sticky Grenades","THROWABLES","none",Kind.SPLASH_ARC,170,1.0f,45,4,40,1.1f,6,1,640,150,44,30,1.25f,6,false,0xFFFFF176,"Sticks, then explodes"));
    add(new W("emp_grenade","EMP Grenades","THROWABLES","emp",Kind.SPLASH_ARC,60,1.0f,55,4,40,1.1f,10,1,600,180,42,28,1.2f,4,false,0xFF7C4DFF,"EMP blast slows + delays"));
    add(new W("boomerang","Boomerang","THROWABLES","none",Kind.PROJECTILE,85,1.6f,90,4,48,1.1f,3,1,780,0,36,20,1.3f,3,false,0xFFFFCC80,"Returns to your hand"));
    add(new W("chakram","Chakram","THROWABLES","none",Kind.PROJECTILE,95,1.7f,140,6,72,1.1f,2,1,900,0,42,24,1.35f,2,false,0xFFCFD8DC,"Spinning ring blade"));
    add(new W("whip","Battle Whip","MELEE","slow",Kind.MELEE,55,1.3f,110,999,9999,0f,8,1,0,0,9,6,1.0f,2,false,0xFFFFAB91,"Cracking reach + slow"));
    add(new W("stun_baton","Stun Baton","MELEE","stun",Kind.MELEE,60,1.2f,130,999,9999,0f,4,1,0,0,7,5,1.0f,1,false,0xFF80DEEA,"Electric melee stun"));
    add(new W("sai","Twin Sai","MELEE","none",Kind.MELEE,58,1.5f,220,999,9999,0f,3,1,0,0,6,4,1.0f,1,false,0xFFB0BEC5,"Fast twin daggers"));
    add(new W("blowgun","Blowgun","HISTORICAL","slow",Kind.PROJECTILE,45,1.4f,70,8,96,1.6f,2,1,620,0,30,16,1.2f,1,false,0xFFA5D6A7,"Silent poison darts"));
    add(new W("atlatl","Atlatl Spear Thrower","HISTORICAL","none",Kind.PROJECTILE,120,1.8f,40,3,36,1.6f,4,1,700,0,44,26,1.3f,5,false,0xFFD7CCC8,"Ancient spear launcher"));
    add(new W("harpoon_gun","Harpoon Gun","HISTORICAL","knockback",Kind.PROJECTILE,140,1.5f,45,2,24,1.6f,3,1,760,0,48,28,1.4f,8,false,0xFF4DD0E1,"Heavy barbed harpoon"));
    add(new W("flare_gun","Flare Gun","PISTOLS","burn",Kind.SPLASH_ARC,70,1.0f,60,4,48,1.8f,10,1,520,120,40,24,1.2f,6,false,0xFFFF7043,"Burning signal flare"));
    add(new W("air_rifle","Air Rifle","RIFLES","none",Kind.HITSCAN,36,1.8f,240,12,240,2.8f,2,1,0,0,52,30,1.5f,2,false,0xFF90CAF9,"Quiet pellet precision"));
    add(new W("paintball","Paintball Marker","RIFLES","slow",Kind.PROJECTILE,26,1.2f,420,40,480,2.4f,14,1,640,0,34,18,1.25f,2,true,0xFFFF80AB,"Paint splat slows"));
    add(new W("net_launcher","Net Launcher","LAUNCHERS","slow",Kind.SPLASH_ARC,85,1.0f,50,3,36,4.2f,8,1,560,150,38,22,1.2f,7,false,0xFF69F0AE,"Capture net, heavy slow"));

  }
  static void add(W w){ALL.add(w);}
  public static W byId(String id){for(W w:ALL)if(w.id.equals(id))return w;return ALL.get(0);}
  public static int indexOf(String id){for(int i=0;i<ALL.size();i++)if(ALL.get(i).id.equals(id))return i;return 0;}
  /** Category + search filter for the weapon browser/wheel. */
  public static List<W> filter(String category,String query){
    List<W> out=new ArrayList<W>();
    String q=query==null?"":query.trim().toLowerCase(Locale.US);
    for(W w:ALL){
      if(category!=null&&!category.equals("ALL")&&!w.category.equals(category))continue;
      if(q.length()>0&&!(w.name.toLowerCase(Locale.US).contains(q)||w.id.contains(q)
        ||w.desc.toLowerCase(Locale.US).contains(q)
        ||w.category.toLowerCase(Locale.US).contains(q)))continue;
      out.add(w);}
    return out;}
  public static int countIn(String category){return filter(category,"").size();}
}
