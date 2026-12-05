package com.betenoire.client;

import java.util.UUID;

import com.betenoire.net.StunS2C;

/** The local player's Mnemophobia hallucination, as reported by the server. Client thread only. */
public final class ClientStun {
	private ClientStun() {}

	private static long endTick;
	public static int totalTicks;
	/** Player Bete should look like during the hallucination (used by the skin swap in the model step). */
	public static UUID hallucinatedAs;
	public static UUID bete;

	public static void apply(StunS2C p) {
		if (p.durationTicks() <= 0) {
			endTick = 0;
			totalTicks = 0;
			return;
		}
		endTick = ClientBeteState.tick + p.durationTicks();
		totalTicks = p.durationTicks();
		hallucinatedAs = p.hallucinatedAs();
		bete = p.bete();
	}

	public static boolean active() {
		return ClientBeteState.tick < endTick;
	}

	public static int remaining() {
		return (int) Math.max(0L, endTick - ClientBeteState.tick);
	}

	public static void reset() {
		endTick = 0;
		totalTicks = 0;
		hallucinatedAs = null;
		bete = null;
	}
}
