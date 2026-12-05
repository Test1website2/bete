package com.betenoire.client;

import com.betenoire.Ability;
import com.betenoire.net.BeteSyncS2C;

/** The local player's Bete Noire state as last reported by the server. Client thread only. */
public final class ClientBeteState {
	private ClientBeteState() {}

	public static boolean active;
	public static int souls;
	public static int weapon;
	/** Entity id of the locked target, or -1. */
	public static int lockId = -1;
	/** Target values (0..1) from the last sync. */
	public static float mana, block;
	/** Smoothed values for drawing. */
	public static float shownMana, shownBlock;
	/** Client tick at which each ability is ready. Counts down locally between syncs. */
	public static final long[] cooldownEnd = new long[Ability.values().length];
	public static long tick;

	public static void apply(BeteSyncS2C p) {
		boolean justActivated = p.active() && !active;
		active = p.active();
		souls = p.souls();
		weapon = p.weapon();
		lockId = p.lockId();
		mana = p.manaPermille() / 1000f;
		block = p.blockPermille() / 1000f;
		for (int i = 0; i < cooldownEnd.length; i++) {
			cooldownEnd[i] = tick + p.cooldownTicks()[i];
		}
		if (justActivated) {
			shownMana = mana;
			shownBlock = block;
		}
	}

	public static void clientTick() {
		tick++;
		shownMana += (mana - shownMana) * 0.3f;
		shownBlock += (block - shownBlock) * 0.3f;
	}

	public static int remaining(Ability a) {
		return (int) Math.max(0L, cooldownEnd[a.ordinal()] - tick);
	}

	public static void reset() {
		active = false;
		souls = 0;
		weapon = 0;
		lockId = -1;
		mana = block = shownMana = shownBlock = 0f;
		java.util.Arrays.fill(cooldownEnd, 0L);
	}
}
