package com.betenoire;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * A multi-tick ability (windup, teleport sequence, channel...). One runs per player at a time; while it runs
 * the player is "busy": no melee, no second ability, and Akumu cannot block.
 * Create a subclass, then start it with {@link BeteTasks#start}.
 */
public abstract class AbilityTask {
	protected final ServerPlayer player;
	protected final BeteData data;
	protected final ServerLevel level;
	protected int age;

	protected AbilityTask(ServerPlayer player, BeteData data) {
		this.player = player;
		this.data = data;
		this.level = (ServerLevel) player.level();
	}

	/** Called once per server tick. @return false when the ability is finished. */
	public abstract boolean tick();

	/** Called if the task is interrupted (player died, left, changed dimension or stopped being Bete). */
	public void onCancel() {}

	ServerPlayer player() {
		return player;
	}

	BeteData data() {
		return data;
	}

	ServerLevel level() {
		return level;
	}
}
