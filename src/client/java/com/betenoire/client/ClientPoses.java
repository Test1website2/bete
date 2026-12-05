package com.betenoire.client;

import java.util.HashMap;
import java.util.Map;

import com.betenoire.BetePose;
import com.betenoire.net.PoseS2C;

/** Poses the server has asked us to show, keyed by entity id. Client thread only. */
public final class ClientPoses {
	private ClientPoses() {}

	private record Entry(BetePose pose, long until) {}

	private static final Map<Integer, Entry> POSES = new HashMap<>();

	public static void apply(PoseS2C p) {
		BetePose pose = BetePose.byOrdinal(p.pose());
		if (pose == BetePose.NONE || p.ticks() <= 0) {
			POSES.remove(p.entityId());
		} else {
			POSES.put(p.entityId(), new Entry(pose, ClientBeteState.tick + p.ticks()));
		}
	}

	/** Current pose of an entity (NONE if it has none). Used by the optional pose mixin. */
	public static BetePose get(int entityId) {
		Entry e = POSES.get(entityId);
		return e == null || ClientBeteState.tick >= e.until() ? BetePose.NONE : e.pose();
	}

	public static void clientTick() {
		POSES.values().removeIf(e -> ClientBeteState.tick >= e.until());
	}

	public static void reset() {
		POSES.clear();
	}
}
