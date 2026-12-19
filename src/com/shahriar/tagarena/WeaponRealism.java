package com.shahriar.tagarena;

/** v2.5 REALISTIC weapon sound/reload matching (pure Java, JVM-tested).
 *  Shahriar: each weapon's sound, reload time and reload look must match the
 *  real weapon as closely as possible. Sounds are original synthesis matched
 *  to the real type/calibre/action — NOT copied recordings. Reload durations
 *  are realistic real-world values per family (black-powder scaled down for
 *  gameplay, stated honestly). Reload animation stages follow the real
 *  manual of arms (AnimLogic) and run for exactly the reload duration. */
public final class WeaponRealism {
  /** Bundled sound matched to action/calibre. */
  public static String soundName(Weapons.W w){
    String id=w.id;
    if(w.kind==Weapons.Kind.MELEE)return id.contains("baton")||id.equals("taser")?"taser":"slash";
    if(id.equals("taser"))return "taser";
    if(id.contains("suppressed"))return "suppressed";
    if(id.contains("revolver")||id.contains("pepperbox"))return "revolver";
    if(id.equals("musket")||id.equals("flintlock")||id.equals("blunderbuss")
        ||id.equals("hand_cannon"))return "musket";
    if(id.contains("crossbow"))return "crossbow";
    if(id.contains("bow")||id.equals("slingshot")||id.equals("blowgun")
        ||id.equals("atlatl"))return "bow";
    if(w.category.equals("THROWABLES"))return "throw";
    if(w.kind==Weapons.Kind.HOMING||w.kind==Weapons.Kind.SPLASH_ARC
        ||w.category.equals("LAUNCHERS"))return "launch";
    if(w.kind==Weapons.Kind.CHARGE)return "rail";
    if(w.kind==Weapons.Kind.BEAM)
      return w.effect.equals("slow")?"freeze"
        :id.contains("plasma")||id.contains("ion")||id.contains("photon")?"plasma":"laser";
    if(w.kind==Weapons.Kind.CONE)return w.effect.equals("slow")?"freeze":"flame";
    if(w.kind==Weapons.Kind.PROJECTILE)return "bow";
    if(w.kind==Weapons.Kind.PELLET)return "shotgun";
    if(w.category.equals("SNIPERS"))return "sniper";
    if(id.contains("bolt")||id.contains("lever_rifle")||id.contains("hunting"))
      return "bolt";
    if(w.category.equals("PISTOLS"))return "pistol";
    if(w.category.equals("HEAVY")||w.dmg>=42)return "shot_heavy";
    if(w.auto&&w.rpm>=700)return "shot_auto";
    return "shot";}
  /** Playback pitch by calibre/action: heavy = lower, light/fast = higher. */
  public static float pitch(Weapons.W w){
    String id=w.id;
    if(id.contains("suppressed"))return 0.82f;
    if(w.category.equals("HEAVY")||id.contains("anti_materiel"))return 0.78f;
    if(w.category.equals("SNIPERS"))return 0.85f;
    if(w.category.equals("SHOTGUNS"))return 0.88f;
    if(w.category.equals("PISTOLS"))return 1.08f;
    if(w.category.equals("SMGS"))return 1.12f;
    if(id.equals("musket"))return 0.72f;
    if(w.dmg>=60)return 0.85f;
    if(w.dmg<=22)return 1.10f;
    return 1.0f;}
  /** Realistic reload seconds for this weapon (table; Weapons data matches). */
  public static float realisticReloadSec(Weapons.W w){
    String id=w.id,cat=w.category;
    if(w.kind==Weapons.Kind.MELEE)return 0f;
    if(id.equals("musket"))return 6.0f; // real ~15-20s, scaled for gameplay
    if(id.equals("flintlock")||id.equals("blunderbuss")||id.equals("hand_cannon")
        ||id.equals("pepperbox"))return 5.0f;
    if(id.contains("revolver"))return 3.4f; // cylinder + speedloader
    if(id.equals("derringer"))return 2.8f;
    if(cat.equals("PISTOLS"))return 1.8f;
    if(cat.equals("SMGS"))return 2.2f;
    if(id.equals("bolt_sniper")||id.equals("anti_materiel"))return 3.4f;
    if(cat.equals("SNIPERS"))return 2.7f;
    if(id.equals("pump_shotgun")||id.equals("lever_shotgun")
        ||id.equals("sawed_off")||id.equals("slug_shotgun"))return 4.6f; // shell by shell
    if(id.equals("double_barrel"))return 2.7f;
    if(cat.equals("SHOTGUNS"))return 2.9f;
    if(id.equals("minigun")||id.equals("gatling")||id.equals("hmg"))return 7.0f;
    if(cat.equals("HEAVY"))return 5.8f; // belt-fed
    if(id.equals("missile")||id.equals("atgm")||id.equals("manpads"))return 5.5f;
    if(id.equals("mortar"))return 5.0f;
    if(cat.equals("LAUNCHERS"))return 4.2f;
    if(id.contains("crossbow"))return 3.6f;
    if(id.contains("bow")||id.equals("slingshot")||id.equals("blowgun")
        ||id.equals("atlatl")||id.equals("harpoon_gun"))return 1.6f;
    if(cat.equals("THROWABLES"))return 1.1f;
    if(cat.equals("FUTURE"))return 2.0f;
    if(id.equals("battle_rifle")||id.equals("lever_rifle")
        ||id.equals("hunting_rifle")||id.equals("air_rifle"))return 2.8f;
    if(cat.equals("RIFLES"))return 2.4f;
    if(cat.equals("HISTORICAL"))return 3.0f;
    return w.reloadSec;}
  public static boolean reloadMatches(Weapons.W w){
    return Math.abs(w.reloadSec-realisticReloadSec(w))<0.01f;}
  public static final String HONEST=
    "Realistic approximation: sounds are original synthesis matched to each "
    +"weapon's real type/calibre/action (not recordings), reload times match "
    +"real-world values per family (black-powder scaled for gameplay), and "
    +"reload animation follows the real manual of arms for the full duration.";
}
