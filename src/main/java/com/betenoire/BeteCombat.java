package com.betenoire;

import java.util.Optional;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Damage, knockback and targeting helpers shared by melee, abilities and projectiles. */
public final class BeteCombat {
	private BeteCombat() {}

	/** True only while one of our own hits is being dealt, so Akumu knows to let it through. */
	private static boolean ignoreAkumuBlock;

	public static boolean isIgnoringAkumuBlock() {
		return ignoreAkumuBlock;
	}

	/**
	 * Deals Bete damage. Resets the target's hit cooldown first so rapid multi-hit moves all land.
	 * Damage is scaled by Bete's stolen-soul attack bonus.
	 *
	 * @return true if the target actually took damage
	 */
	public static boolean damage(ServerPlayer attacker, LivingEntity target, float amount, boolean ignoreBlock) {
		ServerLevel level = (ServerLevel) target.level();
		float scaled = amount * BeteManager.damageMultiplier(attacker);
		boolean previous = ignoreAkumuBlock;
		ignoreAkumuBlock = ignoreBlock;
		try {
			target.invulnerableTime = 0;
			DamageSource source = level.damageSources().playerAttack(attacker);
			return target.hurtServer(level, source, scaled);
		} finally {
			ignoreAkumuBlock = previous;
		}
	}

	/** Pushes the target directly away from the attacker. */
	public static void knockback(ServerPlayer attacker, LivingEntity target, double strength) {
		target.knockback(strength, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
	}

	/** Sets an entity's velocity and makes sure a player's own client hears about it. */
	public static void launch(LivingEntity target, Vec3 velocity) {
		// push() adds to the motion AND flags it for syncing, so zero it first to get a plain "set"
		target.setDeltaMovement(Vec3.ZERO);
		target.push(velocity.x, velocity.y, velocity.z);
		if (target instanceof ServerPlayer sp) {
			sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
		}
	}

	public static boolean canTarget(Entity owner, Entity e) {
		return e != owner && !(e instanceof AkumuEntity) && e instanceof LivingEntity le && le.isAlive() && !le.isSpectator();
	}

	/** True if there is no solid block between the two points. */
	public static boolean clearLine(ServerLevel level, Vec3 from, Vec3 to, Entity context) {
		BlockHitResult r = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
		return r.getType() == HitResult.Type.MISS;
	}

	/** Closest living entity along the player's look direction, or null. Forgiving hitbox via inflate. */
	public static LivingEntity raycastLiving(ServerPlayer p, double reach, double inflate) {
		ServerLevel level = (ServerLevel) p.level();
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		Vec3 end = eye.add(look.scale(reach));
		AABB search = p.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);

		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : level.getEntities(p, search, x -> canTarget(p, x))) {
			AABB bb = e.getBoundingBox().inflate(inflate);
			Vec3 hitPoint = eye;
			double dist = 0;
			if (!bb.contains(eye)) {
				Optional<Vec3> hit = bb.clip(eye, end);
				if (hit.isEmpty()) {
					continue;
				}
				hitPoint = hit.get();
				dist = eye.distanceToSqr(hitPoint);
			}
			if (dist < bestDist && clearLine(level, eye, hitPoint, p)) {
				best = (LivingEntity) e;
				bestDist = dist;
			}
		}
		return best;
	}
}
