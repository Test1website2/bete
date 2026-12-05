package com.betenoire;

/** Something that lives for a while on the server and is stepped once per tick (projectiles, soul orbs...). */
public interface Tickable {
	/** @return false when finished and ready to be removed. */
	boolean tick();
}
