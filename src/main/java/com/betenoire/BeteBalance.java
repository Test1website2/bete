package com.betenoire;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Every number from the design doc lives here so balancing is a one-file job.
 * The doc is written in Roblox HP; HP_SCALE converts "doc HP" into Minecraft HP
 * (1.0 = 1 Minecraft HP = half a heart).
 * Values marked (assumed) are not in the design doc.
 */
public final class BeteBalance {
	private BeteBalance() {}

	/**
	 * config/betenoire.json - the numbers server owners are most likely to want to change. It is created on first
	 * launch and rewritten on every start so new options always show up. Everything else stays in this file.
	 * (On a dedicated server the server's file is what matters; clients only use these values to draw the HUD.)
	 */
	static final class Config {
		float hpScale = 1.0f;                    // 1 doc HP = this many Minecraft HP (1.0 = half a heart)
		float manaRegenPerSecond = 6f;
		float blockDrainPerHp = 4f;              // Akumu's block bar drained per HP blocked
		double lockRange = 96.0;                 // lock-on / Aicophobia range in blocks
		float kleptophobiaWindupSeconds = 1.5f;
		float stunSeconds = 5f;                  // Mnemophobia, health >= 50%
		float stunSecondsAtLowHealth = 10f;      // Mnemophobia, health near 0%
		double domeRadius = 10.0;                // Rhabdophobia
		float domeSeconds = 5f;
		float rhabdophobiaCooldownSeconds = 100f;
		float rhabdophobiaCooldownSecondsAtMaxSouls = 39f;
		float cooldownMultiplier = 1.0f;         // scales every ability cooldown
		float manaCostMultiplier = 1.0f;         // scales every ability's mana cost
		List<String> allowedPlayers = new ArrayList<>(); // empty = everyone may use /bete; otherwise only these names

		static Config load() {
			Config c = new Config();
			Gson gson = new GsonBuilder().setPrettyPrinting().create();
			try {
				Path file = FabricLoader.getInstance().getConfigDir().resolve("betenoire.json");
				if (Files.exists(file)) {
					try (Reader r = Files.newBufferedReader(file)) {
						Config read = gson.fromJson(r, Config.class);
						if (read != null) {
							c = read;
						}
					}
				}
				c.sanitize();
				Files.writeString(file, gson.toJson(c));
			} catch (Exception e) {
				BeteNoireMod.LOGGER.warn("Could not read/write config/betenoire.json, using defaults", e);
				c = new Config();
			}
			return c;
		}

		void sanitize() {
			hpScale = Math.max(0.05f, hpScale);
			manaRegenPerSecond = Math.max(0f, manaRegenPerSecond);
			blockDrainPerHp = Math.max(0f, blockDrainPerHp);
			lockRange = Math.max(8.0, lockRange);
			kleptophobiaWindupSeconds = Math.max(0.1f, kleptophobiaWindupSeconds);
			stunSeconds = Math.max(0.5f, stunSeconds);
			stunSecondsAtLowHealth = Math.max(stunSeconds, stunSecondsAtLowHealth);
			domeRadius = Math.max(2.0, Math.min(48.0, domeRadius));
			domeSeconds = Math.max(0.5f, domeSeconds);
			rhabdophobiaCooldownSeconds = Math.max(1f, rhabdophobiaCooldownSeconds);
			rhabdophobiaCooldownSecondsAtMaxSouls = Math.max(1f, rhabdophobiaCooldownSecondsAtMaxSouls);
			cooldownMultiplier = Math.max(0.05f, cooldownMultiplier);
			manaCostMultiplier = Math.max(0f, manaCostMultiplier);
			if (allowedPlayers == null) {
				allowedPlayers = new ArrayList<>();
			}
		}
	}

	private static final Config CFG = Config.load();

	public static final float COOLDOWN_MULTIPLIER = CFG.cooldownMultiplier;
	public static final float MANA_COST_MULTIPLIER = CFG.manaCostMultiplier;
	private static final List<String> ALLOWED = CFG.allowedPlayers.stream().map(n -> n.toLowerCase(Locale.ROOT)).toList();

	/** Empty allow-list = everyone. */
	public static boolean mayUse(String playerName) {
		return ALLOWED.isEmpty() || ALLOWED.contains(playerName.toLowerCase(Locale.ROOT));
	}

	public static final float HP_SCALE = CFG.hpScale;

	// Resources
	public static final float MAX_MANA = 100f;
	public static final float MANA_REGEN_PER_TICK = CFG.manaRegenPerSecond / 20f; // assumed 6 / second
	public static final float REGEN_MANA_THRESHOLD = 0.95f;
	public static final float REGEN_HP_PER_SECOND = 1f * HP_SCALE;

	// Akumu block bar
	public static final float BLOCK_MAX = 100f;
	public static final float BLOCK_REGEN_PER_TICK = 0.5f;   // 10 / second once regenerating (assumed)
	public static final int BLOCK_REGEN_DELAY_TICKS = 30;    // pause after taking a block hit (assumed)
	public static final int BLOCK_BREAK_TICKS = 60;          // "a few seconds" with no blocking when drained
	public static final float BLOCK_DRAIN_PER_HP = CFG.blockDrainPerHp;   // bar drained per HP of blocked damage (assumed 4)
	public static final double BLOCK_FRONT_DOT = 0.3;        // ~72 degrees either side of where she faces

	// Lock-on
	public static final double LOCK_RANGE = CFG.lockRange;     // lock breaks beyond this; also Aicophobia's "infinite" range (assumed 96)
	public static final double LOCK_SELECT_REACH = 64.0;   // how far the crosshair can pick a target (assumed)

	// Souls (Kleptophobia)
	public static final int MAX_SOULS = 6;
	public static final float SOUL_MAX_HP = 5f * HP_SCALE;
	public static final double SOUL_ARMOR = 1.5;          // "+5 Defense" per soul
	public static final float SOUL_DAMAGE_BONUS = 0.05f;  // "+5 Attack" per soul = +5% damage

	// Melee combo (fists)
	public static final int COMBO_LENGTH = 6;
	public static final float PUNCH_DAMAGE = 1f * HP_SCALE;
	public static final int COMBO_RESET_TICKS = 25;
	public static final double PUNCH_REACH = 3.6;
	public static final int PUNCH_INTERVAL_TICKS = 5;           // (assumed)
	public static final int COMBO_FINISH_RECOVERY_TICKS = 12;   // (assumed)
	public static final double COMBO_FINISHER_KNOCKBACK = 1.4;  // (assumed)

	// Spear form (thrown with left click)
	public static final float SPEAR_THROW_DAMAGE = 4f * HP_SCALE; // (assumed)
	public static final int SPEAR_THROW_COOLDOWN_TICKS = 20;      // (assumed)
	public static final double SPEAR_SPEED = 1.8;                 // blocks per tick
	public static final int SPEAR_MAX_AGE = 20;

	// Scythe form (wide slash with left click)
	public static final float SCYTHE_DAMAGE = 3f * HP_SCALE;      // (assumed)
	public static final double SCYTHE_RANGE = 3.4;
	public static final double SCYTHE_ARC_DEGREES = 140;
	public static final int SCYTHE_COOLDOWN_TICKS = 16;           // (assumed)
	public static final double SCYTHE_KNOCKBACK = 0.6;

	public static final int WEAPON_SWITCH_COOLDOWN_TICKS = 6;

	// Kleptophobia
	public static final int KLEPTO_WINDUP_TICKS = Math.round(CFG.kleptophobiaWindupSeconds * 20f); // "after a few seconds" (assumed 1.5s)
	public static final double KLEPTO_SPEED = 2.6;           // blocks per tick
	public static final int KLEPTO_MAX_AGE = 40;             // ~100 blocks of range
	public static final double KLEPTO_HIT_INFLATE = 0.45;
	public static final float KLEPTO_BOSS_DAMAGE = 20f * HP_SCALE; // bosses can't be one-shot (assumed)
	public static final int SOUL_ORB_TICKS = 18;

	// Basophobia
	public static final float BASO_GRAB_DAMAGE = 1f * HP_SCALE;
	public static final float BASO_KICK_DAMAGE = 6f * HP_SCALE;
	public static final float BASO_IMPACT_DAMAGE = 6f * HP_SCALE;
	public static final double BASO_RANGE = 7.0;               // (assumed)
	public static final int BASO_GRAB_TICKS = 8;               // Akumu's arm reaching out (assumed)
	public static final double BASO_LAUNCH_SPEED = 0.75;       // how hard the target is thrown up (~4 blocks)
	public static final int BASO_CHASE_MAX_TICKS = 18;
	public static final double BASO_KICK_DISTANCE = 2.2;
	public static final double BASO_SLAM_SPEED = 1.8;
	public static final int BASO_KNOCKDOWN_TICKS = 30;         // time spent on the floor after impact (assumed)

	// Aicophobia
	public static final float AICO_STAB_DAMAGE = 12f * HP_SCALE;
	public static final float AICO_RAM_DAMAGE = 6f * HP_SCALE;
	public static final int AICO_CONJURE_TICKS = 20;           // "waits for a second"
	public static final int AICO_STAB_DELAY_TICKS = 6;         // the dodge window after she appears (assumed)
	public static final double AICO_STAB_REACH = 3.0;
	public static final double AICO_TOO_CLOSE = 1.0;           // "aiming gets messed up" when this close
	public static final int AICO_RAM_DELAY_TICKS = 8;          // Bete ducks, then Akumu rams
	public static final double AICO_RAM_KNOCKBACK = 1.6;

	// Mnemophobia
	public static final double MNEMO_RANGE = 24.0;               // "far away" cut-off (assumed)
	public static final int MNEMO_STARE_TICKS = 14;              // time to lock on (assumed)
	public static final double MNEMO_BETE_FACING_DOT = 0.35;     // she must be staring toward them
	public static final double MNEMO_TARGET_FACING_DOT = 0.5;    // they must be looking at her (~60 degrees)
	// stun lengths in ticks
	public static final int MNEMO_STUN_TICKS = Math.round(CFG.stunSeconds * 20f);
	public static final int MNEMO_STUN_LOW_HP_TICKS = Math.round(CFG.stunSecondsAtLowHealth * 20f);
	public static final float MNEMO_LOW_HP_FRACTION = 0.5f;

	// Rhabdophobia
	public static final double RHAB_RADIUS = CFG.domeRadius;     // (assumed 10)
	public static final int RHAB_DURATION_TICKS = Math.round(CFG.domeSeconds * 20f); // how long the dome stands (assumed 5s)
	public static final int RHAB_CHARGE_TICKS = 10;          // lean-forward / arms-back wind-up (assumed)
	public static final int RHAB_EXPAND_TICKS = 8;
	public static final float RHAB_REFLECT_MULTIPLIER = 2f;
	public static final int RHAB_COOLDOWN_NO_SOULS = Math.round(CFG.rhabdophobiaCooldownSeconds * 20f);
	public static final int RHAB_COOLDOWN_MAX_SOULS = Math.round(CFG.rhabdophobiaCooldownSecondsAtMaxSouls * 20f);
}
