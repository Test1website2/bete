package com.betenoire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;

/** Runs the one active {@link AbilityTask} per player. Server thread only. */
public final class BeteTasks {
	private BeteTasks() {}

	private static final Map<UUID, AbilityTask> RUNNING = new HashMap<>();

	/** @return false if the player is already running a task. */
	public static boolean start(ServerPlayer player, BeteData data, AbilityTask task) {
		if (RUNNING.containsKey(player.getUUID())) {
			return false;
		}
		RUNNING.put(player.getUUID(), task);
		data.busy = true;
		return true;
	}

	public static void cancel(ServerPlayer player) {
		AbilityTask t = RUNNING.remove(player.getUUID());
		if (t != null) {
			t.onCancel();
			t.data().busy = false;
		}
	}

	public static void tick() {
		if (RUNNING.isEmpty()) {
			return;
		}
		for (Map.Entry<UUID, AbilityTask> entry : new ArrayList<>(RUNNING.entrySet())) {
			AbilityTask t = entry.getValue();
			ServerPlayer p = t.player();
			BeteData d = t.data();

			boolean valid = !p.isRemoved() && p.isAlive() && d.active && p.level() == t.level();
			boolean keep = valid && t.tick();
			if (!keep) {
				if (!valid) {
					t.onCancel();
				}
				RUNNING.remove(entry.getKey());
				d.busy = false;
			}
		}
	}

	public static void clear() {
		RUNNING.clear();
	}
}
