package com.betenoire;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Left-click behaviour, driven by a packet from the client so it also works when swinging at air.
 *  FISTS  - 6-punch combo (1 HP each, the 6th knocks the target back)
 *  SPEAR  - throws a pink glowing spear
 *  SCYTHE - wide pink slash
 */
public final class BeteMelee {
	private BeteMelee() {}

	public static void attack(ServerPlayer p) {
		BeteData d = BeteManager.get(p);
		if (!d.active || !p.isAlive() || p.isSpectator() || Stun.isStunned(p)) {
			return;
		}
		ServerLevel level = (ServerLevel) p.level();
		long now = level.getGameTime();
		if (now < d.nextAttackTick || d.isBusy(now)) {
			return;
		}
		switch (d.weapon) {
			case FISTS -> punch(p, d, level, now);
			case SPEAR -> throwSpear(p, d, level, now);
			case SCYTHE -> slash(p, d, level, now);
		}
	}

	public static void cycleWeapon(ServerPlayer p) {
		BeteData d = BeteManager.get(p);
		if (!d.active || !p.isAlive()) {
			return;
		}
		ServerLevel level = (ServerLevel) p.level();
		long now = level.getGameTime();
		if (d.isBusy(now)) {
			return;
		}
		d.weapon = d.weapon.next();
		d.combo = 0;
		d.nextAttackTick = now + BeteBalance.WEAPON_SWITCH_COOLDOWN_TICKS;
		d.dirty = true;

		Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.8)).subtract(0, 0.4, 0);
		BeteFx.puff(level, hand, BeteFx.PINK, 1.2f, 18, 0.25, 0.05);
		BeteFx.point(level, ParticleTypes.END_ROD, hand, 6, 0.2, 0.02);
		BeteFx.sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_PLACE, 1.0f, 1.4f);
		p.displayClientMessage(Component.literal(d.weapon.title).withStyle(ChatFormatting.LIGHT_PURPLE), true);
	}

	// ------------------------------------------------------------------ fists

	private static void punch(ServerPlayer p, BeteData d, ServerLevel level, long now) {
		if (now - d.lastPunchTick > BeteBalance.COMBO_RESET_TICKS) {
			d.combo = 0;
		}
		LivingEntity target = BeteLock.within(p, d, BeteBalance.PUNCH_REACH + 0.6);
		if (target != null && !BeteCombat.clearLine(level, p.getEyePosition(), BeteLock.center(target), p)) {
			target = null;
		}
		if (target == null) {
			target = BeteCombat.raycastLiving(p, BeteBalance.PUNCH_REACH, 0.25);
		}
		if (target == null) {
			d.nextAttackTick = now + BeteBalance.PUNCH_INTERVAL_TICKS; // whiff: swing animation only
			return;
		}

		int step = d.combo + 1; // 1..6
		boolean finisher = step >= BeteBalance.COMBO_LENGTH;
		boolean landed = BeteCombat.damage(p, target, BeteBalance.PUNCH_DAMAGE, false);

		d.lastPunchTick = now;
		d.combo = finisher ? 0 : step;
		d.nextAttackTick = now + (finisher ? BeteBalance.COMBO_FINISH_RECOVERY_TICKS : BeteBalance.PUNCH_INTERVAL_TICKS);
		if (!landed) {
			return;
		}

		Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
		BeteFx.puff(level, at, BeteFx.PINK, 1.0f, 5 + step * 2, 0.25, 0.05);
		BeteFx.sound(level, at, SoundEvents.PLAYER_ATTACK_WEAK, 1.0f, 0.9f + 0.08f * step);
		p.displayClientMessage(Component.literal("Combo " + step + "/" + BeteBalance.COMBO_LENGTH)
				.withStyle(finisher ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_PURPLE), true);

		if (finisher) {
			BeteCombat.knockback(p, target, BeteBalance.COMBO_FINISHER_KNOCKBACK);
			BeteFx.puff(level, at, BeteFx.HOT, 1.8f, 30, 0.45, 0.15);
			BeteFx.point(level, ParticleTypes.CRIT, at, 14, 0.4, 0.3);
			BeteFx.point(level, ParticleTypes.SWEEP_ATTACK, at, 1, 0, 0);
			BeteFx.sound(level, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.8f);
		}
	}

	// ------------------------------------------------------------------ spear

	private static void throwSpear(ServerPlayer p, BeteData d, ServerLevel level, long now) {
		d.nextAttackTick = now + BeteBalance.SPEAR_THROW_COOLDOWN_TICKS;
		Vec3 dir = p.getLookAngle();
		Vec3 start = p.getEyePosition().add(dir.scale(0.7)).subtract(0, 0.15, 0);
		Vec3 aim = BeteLock.aim(p, d, start); // crosshair, or the locked target
		BeteProjectiles.add(new SpearProjectile(level, p, start, aim,
				BeteBalance.SPEAR_SPEED, BeteBalance.SPEAR_MAX_AGE, 0.35,
				(spear, target) -> BeteCombat.damage(p, target, BeteBalance.SPEAR_THROW_DAMAGE, false)));
		BeteFx.sound(level, p.position(), SoundEvents.TRIDENT_THROW, 1.0f, 1.2f);
		BeteFx.puff(level, start, BeteFx.LIGHT, 1.0f, 8, 0.15, 0.05);
	}

	// ------------------------------------------------------------------ scythe

	private static void slash(ServerPlayer p, BeteData d, ServerLevel level, long now) {
		d.nextAttackTick = now + BeteBalance.SCYTHE_COOLDOWN_TICKS;

		double yaw = Math.toRadians(p.getYRot());
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		LivingEntity locked = BeteLock.within(p, d, BeteBalance.SCYTHE_RANGE + 1.5);
		if (locked != null) { // swing toward the locked target
			Vec3 flat = new Vec3(locked.getX() - p.getX(), 0, locked.getZ() - p.getZ());
			if (flat.lengthSqr() > 1.0e-4) {
				fwd = flat.normalize();
			}
		}
		Vec3 origin = p.position();
		double half = Math.toRadians(BeteBalance.SCYTHE_ARC_DEGREES / 2.0);
		double cosHalf = Math.cos(half);
		double range = BeteBalance.SCYTHE_RANGE;

		// --- damage: everything in a flat arc in front of her
		AABB box = p.getBoundingBox().inflate(range, 1.0, range);
		for (Entity e : level.getEntities(p, box, x -> BeteCombat.canTarget(p, x))) {
			LivingEntity target = (LivingEntity) e;
			Vec3 to = target.position().subtract(origin);
			double flat = Math.sqrt(to.x * to.x + to.z * to.z);
			if (flat - target.getBbWidth() / 2.0 > range || Math.abs(to.y) > 2.5) {
				continue;
			}
			if (flat > 0.6 && (to.x * fwd.x + to.z * fwd.z) / flat < cosHalf) {
				continue;
			}
			if (!BeteCombat.clearLine(level, p.getEyePosition(), target.getEyePosition(), p)) {
				continue;
			}
			if (BeteCombat.damage(p, target, BeteBalance.SCYTHE_DAMAGE, false)) {
				BeteCombat.knockback(p, target, BeteBalance.SCYTHE_KNOCKBACK);
				BeteFx.puff(level, target.position().add(0, target.getBbHeight() * 0.6, 0),
						BeteFx.HOT, 1.2f, 8, 0.2, 0.05);
			}
		}

		// --- visuals: a high-to-low crescent with a bright outer edge
		Vec3 center = origin.add(0, 1.05, 0);
		int steps = 14;
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			double a = -half + t * 2 * half;
			double c = Math.cos(a);
			double s = Math.sin(a);
			Vec3 dirA = new Vec3(fwd.x * c - fwd.z * s, 0, fwd.x * s + fwd.z * c);
			double yOff = 0.65 - t * 1.0;
			for (double r = 1.4; r <= range + 0.01; r += 0.55) {
				Vec3 at = center.add(dirA.scale(r)).add(0, yOff * (r / range), 0);
				BeteFx.puff(level, at, r > range - 0.6 ? BeteFx.LIGHT : BeteFx.PINK, 1.2f, 1, 0, 0);
			}
		}
		BeteFx.point(level, ParticleTypes.SWEEP_ATTACK, center.add(fwd.scale(2.0)), 1, 0, 0);
		BeteFx.sound(level, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.7f);
	}
}
