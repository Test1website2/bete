package com.betenoire;

/**
 * The five Bete Noire abilities. "slot" keeps the numbering from the design doc (1, 2, 3, 5, 6).
 * Base cooldowns are in ticks (20 ticks = 1 second).
 */
public enum Ability {
	KLEPTOPHOBIA(1, "Kleptophobia", "Soul Steal", 35 * 20, 30f),
	MNEMOPHOBIA(2, "Mnemophobia", "The 7 Year Coma", 20 * 20, 20f),
	BASOPHOBIA(3, "Basophobia", "Get Dunked On", 20 * 20, 20f),
	AICOPHOBIA(5, "Aicophobia", "Absolutely Played, Bozo", 20 * 20, 25f),
	RHABDOPHOBIA(6, "Rhabdophobia", "Negative Dome", BeteBalance.RHAB_COOLDOWN_NO_SOULS, 40f);

	public final int slot;
	public final String title;
	public final String nickname;
	public final int baseCooldownTicks;
	/** Mana cost. The design doc gives no costs, so these are placeholders. */
	public final float manaCost;

	Ability(int slot, String title, String nickname, int baseCooldownTicks, float manaCost) {
		this.slot = slot;
		this.title = title;
		this.nickname = nickname;
		this.baseCooldownTicks = baseCooldownTicks;
		this.manaCost = manaCost * BeteBalance.MANA_COST_MULTIPLIER;
	}

	/** Cooldown after taking soul count into account. Only Rhabdophobia scales with souls. */
	public int cooldownTicks(int souls) {
		if (this == RHABDOPHOBIA) {
			float t = Math.min(1f, souls / (float) BeteBalance.MAX_SOULS);
			return Math.round((BeteBalance.RHAB_COOLDOWN_NO_SOULS
					+ (BeteBalance.RHAB_COOLDOWN_MAX_SOULS - BeteBalance.RHAB_COOLDOWN_NO_SOULS) * t)
					* BeteBalance.COOLDOWN_MULTIPLIER);
		}
		return Math.round(baseCooldownTicks * BeteBalance.COOLDOWN_MULTIPLIER);
	}
}
