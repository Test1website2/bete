package com.betenoire;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns one Akumu per active Bete, keeps it gliding round her head, and lets abilities borrow it
 * ("perch" it somewhere for a few ticks: at the end of her stretched arm, in front of her to take a hit...).
 */
public final class AkumuManager {
	private AkumuManager() {}

	private record Perch(Vec3 pos, long until) {}

	private static final Map<UUID, AkumuEntity> AKUMUS = new HashMap<>();
	private static final Map<UUID, Perch> PERCHES = new HashMap<>();

	public static void init() {
		// Akumus are never saved on purpose, but if one ever slips into a save file it is removed on load.
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof AkumuEntity a && !AKUMUS.containsValue(a)) {
				world.getServer().execute(a::discard);
			}
		});
	}

	public static void tick(ServerPlayer p, BeteData d) {
		ServerLevel level = (ServerLevel) p.level();
		long now = level.getGameTime();

		AkumuEntity a = AKUMUS.get(p.getUUID());
		if (a == null || a.isRemoved() || a.level() != level) {
			if (a != null && !a.isRemoved()) {
				a.discard();
			}
			a = spawn(level, p);
		}

		Vec3 target = home(p, now);
		Perch perch = PERCHES.get(p.getUUID());
		boolean perched = false;
		if (perch != null) {
			if (now >= perch.until()) {
				PERCHES.remove(p.getUUID());
			} else {
				target = perch.pos();
				perched = true;
			}
		}
		Vec3 cur = a.position();
		Vec3 next = cur.distanceTo(target) > 8.0 ? target : cur.lerp(target, perched ? 0.6 : 0.3);
		a.setPos(next.x, next.y, next.z);
		a.setYRot(p.getYRot());
		a.setYBodyRot(p.getYRot());
		a.setYHeadRot(p.getYRot());
	}

	/** Resting place: a slow orbit round Bete's head with a gentle bob. */
	private static Vec3 home(ServerPlayer p, long now) {
		double t = now * 0.07;
		return p.position().add(Math.cos(t) * 0.95, 1.9 + Math.sin(t * 1.7) * 0.12, Math.sin(t) * 0.95);
	}

	private static AkumuEntity spawn(ServerLevel level, ServerPlayer p) {
		AkumuEntity a = new AkumuEntity(ModEntities.AKUMU, level);
		a.setOwnerId(p.getUUID());
		a.setCustomName(Component.literal("Akumu"));
		Vec3 at = home(p, level.getGameTime());
		a.setPos(at.x, at.y, at.z);
		AKUMUS.put(p.getUUID(), a); // registered before it is added so the load hook does not discard it
		level.addFreshEntity(a);
		BeteFx.puff(level, at, BeteFx.PINK, 1.6f, 24, 0.3, 0.05);
		return a;
	}

	/** Send Akumu to a spot for the next few ticks (the earlier perch is replaced). */
	public static void perch(ServerPlayer owner, Vec3 pos, int ticks) {
		long now = ((ServerLevel) owner.level()).getGameTime();
		PERCHES.put(owner.getUUID(), new Perch(pos, now + ticks));
	}

	public static void remove(UUID owner) {
		AkumuEntity a = AKUMUS.remove(owner);
		if (a != null && !a.isRemoved()) {
			a.discard();
		}
		PERCHES.remove(owner);
	}

	public static void clear() {
		AKUMUS.clear();
		PERCHES.clear();
	}
}
