package com.betenoire;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.betenoire.net.BeteNet;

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
 * 2 - Mnemophobia (the 7 year coma, "Fear Stare").
 * Bete stares at the closest person who is looking back at her. A beam of pink light locks onto them, then they
 * are pulled into a hallucination: they stand still and cannot act. The lower their health, the longer it lasts.
 * Fails if nobody is facing her or they are too far away. Ignores blocking: Akumu and shields cannot stop a stare.
 */
public final class Mnemophobia extends AbilityTask {
	private final LivingEntity target;

	private Mnemophobia(ServerPlayer player, BeteData data, LivingEntity target) {
		super(player, data);
		this.target = target;
	}

	/** @return true if a target was found and the stare began. */
	public static boolean cast(ServerPlayer player, BeteData data) {
		LivingEntity target = findTarget(player);
		if (target == null) {
			player.displayClientMessage(Component.literal("Nobody is looking at you.")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		return BeteTasks.start(player, data, new Mnemophobia(player, data, target));
	}

	// ------------------------------------------------------------------ targeting

	/** Closest living thing that Bete is staring toward, that is facing her, within range and in line of sight. */
	private static LivingEntity findTarget(ServerPlayer caster) {
		ServerLevel level = (ServerLevel) caster.level();
		Vec3 eye = caster.getEyePosition();
		Vec3 look = caster.getLookAngle();
		AABB box = caster.getBoundingBox().inflate(BeteBalance.MNEMO_RANGE);

		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : level.getEntities(caster, box, x -> BeteCombat.canTarget(caster, x))) {
			LivingEntity t = (LivingEntity) e;
			if (Stun.isStunned(t)) {
				continue;
			}
			if (t instanceof ServerPlayer tp && !caster.canHarmPlayer(tp)) {
				continue;
			}
			Vec3 toTarget = t.getEyePosition().subtract(eye);
			double dist = toTarget.length();
			if (dist < 0.5 || dist > BeteBalance.MNEMO_RANGE) {
				continue;
			}
			Vec3 dir = toTarget.scale(1.0 / dist);
			if (look.dot(dir) < BeteBalance.MNEMO_BETE_FACING_DOT) {
				continue; // she is not staring toward them
			}
			if (t.getLookAngle().dot(dir.scale(-1)) < BeteBalance.MNEMO_TARGET_FACING_DOT) {
				continue; // they are looking away from her
			}
			if (!BeteCombat.clearLine(level, eye, t.getEyePosition(), caster)) {
				continue;
			}
			if (dist < bestDist) {
				bestDist = dist;
				best = t;
			}
		}
		return best;
	}

	/** Stun length: 5s, rising linearly to 10s as health drops from 50% to 0%. */
	private static int stunTicks(LivingEntity t) {
		float frac = t.getHealth() / Math.max(1f, t.getMaxHealth());
		float low = BeteBalance.MNEMO_LOW_HP_FRACTION;
		if (frac >= low) {
			return BeteBalance.MNEMO_STUN_TICKS;
		}
		double k = (low - frac) / low;
		return (int) Math.round(BeteBalance.MNEMO_STUN_TICKS
				+ (BeteBalance.MNEMO_STUN_LOW_HP_TICKS - BeteBalance.MNEMO_STUN_TICKS) * k);
	}

	/** A random other player for Bete to appear as; falls back to the caster when nobody else is online. */
	private static UUID pickHallucination(ServerPlayer caster, LivingEntity victim) {
		List<ServerPlayer> pool = new ArrayList<>(level(caster).getServer().getPlayerList().getPlayers());
		pool.removeIf(p -> p == caster || p == victim);
		if (pool.isEmpty()) {
			return caster.getUUID();
		}
		return pool.get(level(caster).getRandom().nextInt(pool.size())).getUUID();
	}

	private static ServerLevel level(ServerPlayer p) {
		return (ServerLevel) p.level();
	}

	// ------------------------------------------------------------------ the stare

	private boolean targetStillValid() {
		if (target.isRemoved() || !target.isAlive() || target.level() != level) {
			return false;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 toTarget = target.getEyePosition().subtract(eye);
		double dist = toTarget.length();
		if (dist < 0.5 || dist > BeteBalance.MNEMO_RANGE + 3.0) {
			return false;
		}
		Vec3 dir = toTarget.scale(1.0 / dist);
		if (target.getLookAngle().dot(dir.scale(-1)) < 0.1) {
			return false; // looked away mid-stare
		}
		return BeteCombat.clearLine(level, eye, target.getEyePosition(), player);
	}

	@Override
	public boolean tick() {
		age++;
		if (Stun.isStunned(player) || !targetStillValid()) {
			BeteNet.broadcastPose(player, BetePose.NONE, 0);
			player.displayClientMessage(Component.literal("The stare was broken.")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}

		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : right.normalize();
		Vec3 targetEye = target.getEyePosition();
		Vec3 beam = targetEye.subtract(eye);
		double len = beam.length();
		Vec3 dir = beam.scale(1.0 / len);
		Vec3[] uv = BeteFx.perpendicular(dir);
		double progress = Math.min(1.0, age / (BeteBalance.MNEMO_STARE_TICKS * 0.8));

		// glowing eyes
		for (int side = -1; side <= 1; side += 2) {
			Vec3 pupil = eye.add(look.scale(0.32)).add(right.scale(0.13 * side)).subtract(0, 0.02, 0);
			BeteFx.puff(level, pupil, BeteFx.HOT, 0.8f, 1, 0, 0);
		}

		// the beam creeps out toward them in a loose pink spiral
		for (double s = 0.6; s < len * progress; s += 1.0) {
			double ang = s * 1.5 + age * 0.6;
			Vec3 at = eye.add(dir.scale(s)).add(uv[0].scale(Math.cos(ang) * 0.12)).add(uv[1].scale(Math.sin(ang) * 0.12));
			BeteFx.puff(level, at, BeteFx.PINK, 0.8f, 1, 0, 0);
		}

		// a ring closes in around their head
		double shrink = 1.6 - 1.2 * (age / (double) BeteBalance.MNEMO_STARE_TICKS);
		BeteFx.ring(level, targetEye, uv[0], uv[1], shrink, BeteFx.LIGHT, 0.7f, 14, age * 0.5);

		if (age == 1) {
			BeteNet.broadcastPose(player, BetePose.HANDS_BEHIND_BACK, BeteBalance.MNEMO_STARE_TICKS + 12);
			BeteFx.sound(level, player.position(), SoundEvents.ENDERMAN_STARE, 1.0f, 0.6f);
			BeteFx.sound(level, target.position(), SoundEvents.ENDERMAN_STARE, 1.2f, 0.6f);
		}
		if (age >= BeteBalance.MNEMO_STARE_TICKS) {
			land();
			return false;
		}
		return true;
	}

	private void land() {
		int ticks = stunTicks(target);
		Stun.apply(target, ticks, player, pickHallucination(player, target));

		Vec3 head = target.getEyePosition();
		BeteFx.puff(level, head, BeteFx.PINK, 2.5f, 60, 0.6, 0.2);
		BeteFx.point(level, ParticleTypes.END_ROD, head, 20, 0.5, 0.1);
		Vec3[] flat = {new Vec3(1, 0, 0), new Vec3(0, 0, 1)};
		for (int i = 1; i <= 3; i++) {
			BeteFx.ring(level, head.subtract(0, 0.4, 0), flat[0], flat[1], i * 0.7, BeteFx.HOT, 1.2f, 20, 0);
		}
		BeteFx.sound(level, target.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1.0f, 0.8f);
		BeteFx.sound(level, player.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f, 1.2f);

		player.displayClientMessage(Component.literal(String.format("Mnemophobia: %s is lost in the dream (%.1fs)",
				target.getName().getString(), ticks / 20f)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
		if (target instanceof ServerPlayer victim) {
			victim.displayClientMessage(Component.literal("You can't look away...")
					.withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), true);
		}
	}
}
