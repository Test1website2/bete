package com.betenoire;

/** Body poses the server asks clients to show on a Bete (see ClientPoses and experimental/PoseMixin.java.txt). */
public enum BetePose {
	NONE,
	/** Mnemophobia: hands clasped behind her back while she stares. */
	HANDS_BEHIND_BACK,
	/** Rhabdophobia: leaning forward, arms thrown back. */
	LEAN_ARMS_BACK,
	/** Basophobia: left arm reaching out - Akumu's hand. */
	LEFT_ARM_FORWARD,
	/** Aicophobia: ducking while Akumu rams. */
	DUCK;

	public static BetePose byOrdinal(int i) {
		BetePose[] all = values();
		return i < 0 || i >= all.length ? NONE : all[i];
	}
}
