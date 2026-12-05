package com.betenoire;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Auto-lock. Aim at something and press the lock key to lock on; press again (or lock something else) to let go.
 * While locked, the spear throw, Kleptophobia, punches and the scythe all aim at the target, and Aicophobia
 * can only be used on a locked target. The lock breaks if the target dies, leaves the dimension or gets too far.
 */
public final class BeteLock {
	private BeteLock() {}

	/** The validated locked target, or null. */
	public static LivingEntity get(ServerPlayer p, BeteData d) {
		if (d.lockTarget == null) {
			return null;
		}
		Entity e = ((ServerLevel) p.level()).getEntity(d.lockTarget);
		if (e instanceof LivingEntity le && le.isAlive() && !le.isSpectator()
				&& p.distanceToSqr(le) <= BeteBalance.LOCK_RANGE * BeteBalance.LOCK_RANGE) {
			return le;
		}
		return null;
	}

	/** The locked target only if it is within maxDist. */
	public static LivingEntity within(ServerPlayer p, BeteData d, double maxDist) {
		LivingEntity t = get(p, d);
		return t != null && p.distanceTo(t) <= maxDist ? t : null;
	}

	/** Where to aim at a living thing: roughly its chest. */
	public static Vec3 center(LivingEntity t) {
		return t.position().add(0, t.getBbHeight() * 0.6, 0);
	}

	/** Direction to fire from `from`: toward the locked target if there is one, otherwise where Bete is looking. */
	public static Vec3 aim(ServerPlayer p, BeteData d, Vec3 from) {
		LivingEntity t = get(p, d);
		if (t == null) {
			return p.getLookAngle();
		}
		Vec3 dir = center(t).subtract(from);
		return dir.lengthSqr() < 1.0e-6 ? p.getLookAngle() : dir.normalize();
	}

	/**
	 * Target for point-blank moves (Basophobia): the lock if it is in range, else whatever the crosshair is on,
	 * else the nearest thing roughly in front of her.
	 */
	public static LivingEntity pickTarget(ServerPlayer p, BeteData d, double range) {
		ServerLevel level = (ServerLevel) p.level();
		LivingEntity locked = within(p, d, range);
		if (locked != null) {
			return locked;
		}
		LivingEntity looked = BeteCombat.raycastLiving(p, range, 0.5);
		if (looked != null) {
			return looked;
		}
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(range), x -> BeteCombat.canTarget(p, x))) {
			Vec3 to = BeteLock.center((LivingEntity) e).subtract(eye);
			double dist = to.length();
			if (dist < 0.1 || dist > range || to.scale(1.0 / dist).dot(look) < 0.6) {
				continue;
			}
			if (dist < bestDist && BeteCombat.clearLine(level, eye, eye.add(to), p)) {
				best = (LivingEntity) e;
				bestDist = dist;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ key press + upkeep

	public static void toggle(ServerPlayer p) {
		BeteData d = BeteManager.get(p);
		if (!d.active || !p.isAlive() || Stun.isStunned(p)) {
			return;
		}
		ServerLevel level = (ServerLevel) p.level();
		LivingEntity current = get(p, d);
		LivingEntity looked = BeteCombat.raycastLiving(p, BeteBalance.LOCK_SELECT_REACH, 0.6);

		if (current != null && (looked == null || looked == current)) {
			d.lockTarget = null;
			d.dirty = true;
			p.displayClientMessage(Component.literal("Lock released").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (looked != null) {
			d.lockTarget = looked.getUUID();
			d.dirty = true;
			Vec3 mid = looked.position().add(0, looked.getBbHeight() * 0.5, 0);
			double r = Math.max(0.6, looked.getBbWidth());
			for (int i = 1; i <= 3; i++) {
				BeteFx.ring(level, mid, new Vec3(1, 0, 0), new Vec3(0, 0, 1), r * (1.0 + i * 0.35), BeteFx.HOT, 1.0f, 16, 0);
			}
			BeteFx.point(level, ParticleTypes.END_ROD, mid, 6, 0.3, 0.05);
			BeteFx.sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.6f);
			p.displayClientMessage(Component.literal("Locked on: " + looked.getName().getString())
					.withStyle(ChatFormatting.LIGHT_PURPLE), true);
			return;
		}
		p.displayClientMessage(Component.literal("No target to lock onto").withStyle(ChatFormatting.GRAY), true);
	}

	/** Per-tick: drop an invalid lock, and draw the pink reticle round the target. */
	public static void tick(ServerPlayer p, BeteData d) {
		if (d.lockTarget == null) {
			return;
		}
		LivingEntity t = get(p, d);
		if (t == null) {
			d.lockTarget = null;
			d.dirty = true;
			p.displayClientMessage(Component.literal("Lock lost").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (p.tickCount % 4 == 0) {
			Vec3 mid = t.position().add(0, t.getBbHeight() * 0.5, 0);
			double r = Math.max(0.5, t.getBbWidth() * 0.85);
			BeteFx.ring((ServerLevel) p.level(), mid, new Vec3(1, 0, 0), new Vec3(0, 0, 1), r,
					BeteFx.HOT, 0.6f, 10, p.tickCount * 0.15);
		}
	}
}
