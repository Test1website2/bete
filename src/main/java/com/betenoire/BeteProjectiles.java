package com.betenoire;

import java.util.ArrayList;
import java.util.List;

/** Ticks every in-flight Bete projectile and effect (spears, soul orbs...). Server thread only. */
public final class BeteProjectiles {
	private BeteProjectiles() {}

	private static final List<Tickable> ACTIVE = new ArrayList<>();

	public static void add(Tickable thing) {
		ACTIVE.add(thing);
	}

	public static void tick() {
		if (ACTIVE.isEmpty()) {
			return;
		}
		// iterate a copy: hit callbacks are allowed to spawn new projectiles
		for (Tickable s : new ArrayList<>(ACTIVE)) {
			if (!s.tick()) {
				ACTIVE.remove(s);
			}
		}
	}

	/** A copy of everything currently in flight, for the Negative Dome to scan. */
	public static List<Tickable> snapshot() {
		return new ArrayList<>(ACTIVE);
	}

	public static void clear() {
		ACTIVE.clear();
	}
}
