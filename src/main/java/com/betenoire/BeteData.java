package com.betenoire;

import java.util.Arrays;
import java.util.UUID;

/** Per-player Bete Noire state. Server-side only, accessed from the server thread. */
public final class BeteData {
	public boolean active;
	public int souls;
	public float mana = BeteBalance.MAX_MANA;
	public int regenTimer;

	/** Akumu's pink block bar. */
	public float block = BeteBalance.BLOCK_MAX;
	/** Ticks before the block bar may regenerate again. */
	public int blockDelay;

	// Melee
	public Weapon weapon = Weapon.FISTS;
	public int combo;
	public long lastPunchTick = Long.MIN_VALUE / 2;
	public long nextAttackTick;

	/** Last skin variant broadcast to clients (-1 = normal skin, -2 = never sent). */
	public int lookHair = -2;
	/** Her hair stays completely pink until this game tick (Rhabdophobia). */
	public long hairFullUntil;

	/** Entity Bete is locked onto (auto-aim), or null. */
	public UUID lockTarget;
	/** Fall damage is cancelled until this game tick (Basophobia's leap). */
	public long noFallUntil;

	/** True while an AbilityTask is running; also usable as a short timed lock via busyUntil. */
	public boolean busy;
	public long busyUntil;

	/** Game-time tick at which each ability becomes ready again. */
	public final long[] cooldownUntil = new long[Ability.values().length];

	/** Set whenever something the client HUD shows changed, so a sync goes out next tick. */
	public boolean dirty = true;

	public float manaFraction() {
		return mana / BeteBalance.MAX_MANA;
	}

	public float blockFraction() {
		return block / BeteBalance.BLOCK_MAX;
	}

	public boolean isBusy(long now) {
		return busy || now < busyUntil;
	}

	public boolean onCooldown(Ability a, long now) {
		return now < cooldownUntil[a.ordinal()];
	}

	public int cooldownRemaining(Ability a, long now) {
		return (int) Math.max(0L, cooldownUntil[a.ordinal()] - now);
	}

	public void startCooldown(Ability a, long now, int ticks) {
		cooldownUntil[a.ordinal()] = now + ticks;
		dirty = true;
	}

	public void resetCooldowns() {
		Arrays.fill(cooldownUntil, 0L);
		dirty = true;
	}
}
