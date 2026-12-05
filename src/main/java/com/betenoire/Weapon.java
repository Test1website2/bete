package com.betenoire;

/** Bete's melee forms, cycled with a keybind. */
public enum Weapon {
	FISTS("Fists", "Fists"),
	SPEAR("Pink Spear", "Spear"),
	SCYTHE("Pink Scythe", "Scythe");

	public final String title;
	public final String shortName;

	Weapon(String title, String shortName) {
		this.title = title;
		this.shortName = shortName;
	}

	public Weapon next() {
		Weapon[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	public static Weapon byOrdinal(int i) {
		Weapon[] all = values();
		return all[Math.floorMod(i, all.length)];
	}
}
