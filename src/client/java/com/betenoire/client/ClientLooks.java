package com.betenoire.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.betenoire.net.LookS2C;

/** Which players currently look like Bete Noire, and with how pink a head of hair. Client thread only. */
public final class ClientLooks {
	private ClientLooks() {}

	private static final Map<UUID, Integer> HAIR = new HashMap<>();

	public static void apply(LookS2C p) {
		if (p.active()) {
			HAIR.put(p.player(), Math.max(0, Math.min(7, p.hair())));
		} else {
			HAIR.remove(p.player());
		}
	}

	/** Hair level 0..7, or -1 if this player is not Bete. */
	public static int hair(UUID player) {
		Integer h = HAIR.get(player);
		return h == null ? -1 : h;
	}

	public static void reset() {
		HAIR.clear();
	}
}
