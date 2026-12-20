package com.shahriar.tagarena;
import java.util.Random;

/** v2.6 bot-vs-bot + spectator logic (pure Java, JVM-tested).
 *  Root cause of "nobody dies" in Shahriar's v2.5.0 spectator video: bots only
 *  ever shot at the PLAYER. In spectator mode damagePlayer() returned early, so
 *  every bot shot was either "Missed you!" or silently swallowed — bots never
 *  damaged each other, HP stayed full forever, and the spectator FIRE button
 *  did nothing. Bots now genuinely fight each other in spectator mode. */
public final class BotLogic {
  /** Pick a living opponent for bot `self` among `alive[]` (never itself).
   *  Returns -1 when nobody else is alive. Deterministic rotation by seed so
   *  bots spread fire instead of all focusing one target forever. */
  public static int pickOpponent(int self, boolean[] alive, int seed) {
    if (alive == null || alive.length < 2) return -1;
    int n = alive.length;
    for (int k = 1; k <= n; k++) {
      int i = Math.floorMod(self + seed + k, n);
      if (i != self && alive[i]) return i;
    }
    return -1;
  }
  /** Seconds between bot shots vs another bot, by difficulty 0/1/2. */
  public static float shotIntervalSec(int difficulty, Random r) {
    float base = difficulty <= 0 ? 2.4f : difficulty == 1 ? 1.9f : 1.5f;
    return base + (r == null ? 0.4f : r.nextFloat() * 0.9f);
  }
  /** Chance a bot shot hits another bot (they are visible targets, not dodging
   *  like the player). High enough that kills happen in reasonable time. */
  public static float hitChanceVsBot(int difficulty) {
    return difficulty <= 0 ? 0.55f : difficulty == 1 ? 0.68f : 0.80f;
  }
  /** Damage of one bot hit on another bot, scaled by the bot's weapon. */
  public static float damageVsBot(Weapons.W w, Random r) {
    float base = w == null ? 34f : Math.max(16f, Math.min(64f, w.dmg * 0.85f));
    float jitter = r == null ? 1f : 0.8f + r.nextFloat() * 0.45f;
    return base * jitter;
  }
  /** Expected seconds for one bot to kill a full-HP (420) bot, no misses luck. */
  public static float expectedKillSeconds(int difficulty, Weapons.W w) {
    float perShot = hitChanceVsBot(difficulty) * damageVsBot(w, null);
    if (perShot <= 0) return 999f;
    float shots = 420f / perShot;
    return shots * (shotIntervalSec(difficulty, null));
  }
  /** Simulate a spectator bot duel with a seeded RNG: returns seconds until
   *  the first kill, or -1 if nobody died within maxSeconds. Used by tests to
   *  prove bots really damage/kill each other quickly. */
  public static float simulateFirstKillSeconds(int bots, int difficulty,
      Weapons.W w, long seed, float maxSeconds) {
    if (bots < 2) return -1f;
    Random r = new Random(seed);
    float[] hp = new float[bots];
    float[] timer = new float[bots];
    boolean[] alive = new boolean[bots];
    for (int i = 0; i < bots; i++) {
      hp[i] = 420f; alive[i] = true;
      timer[i] = 0.8f + i * 0.45f;
    }
    float dt = 0.05f;
    for (float t = 0; t <= maxSeconds; t += dt) {
      for (int i = 0; i < bots; i++) {
        if (!alive[i]) continue;
        timer[i] -= dt;
        if (timer[i] > 0) continue;
        timer[i] = shotIntervalSec(difficulty, r);
        int foe = pickOpponent(i, alive, (int) (t * 2));
        if (foe < 0) return -1f;
        if (r.nextFloat() < hitChanceVsBot(difficulty)) {
          hp[foe] -= damageVsBot(w, r);
          if (hp[foe] <= 0) return t;
        }
      }
    }
    return -1f;
  }
  /** Respawn delay after a bot is tagged in spectator/deathmatch. */
  public static final long RESPAWN_MS = 2500L;
  public static boolean respawnDue(boolean alive, long diedAt, long now) {
    return !alive && diedAt > 0 && now - diedAt >= RESPAWN_MS;
  }
  /** Spectator controls: FIRE must never be shown dead. The working controls
   *  are JOIN FIGHT (become a player) and NEXT CAMERA (watch another bot). */
  public static String[] spectatorActions() {
    return new String[]{"join_fight", "spectate_next"};
  }
  public static boolean spectatorShowsFire() { return false; }
  /** Next living bot index to watch, wrapping; -1 if none alive. */
  /** Peer silence: no message for this long = connection lost/reconnecting. */
  public static final long PEER_TIMEOUT_MS = 20000L;
  public static boolean peerTimedOut(long lastMsgAt, long now, boolean wasConnected) {
    return wasConnected && lastMsgAt > 0 && now - lastMsgAt > PEER_TIMEOUT_MS;
  }
  public static int nextWatched(int current, boolean[] alive) {
    if (alive == null || alive.length == 0) return -1;
    for (int k = 1; k <= alive.length; k++) {
      int i = Math.floorMod(current + k, alive.length);
      if (alive[i]) return i;
    }
    return -1;
  }
}
