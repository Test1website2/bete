package com.betenoire;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Passive: Akumu automatically blocks attacks coming from in front of Bete, paid for from the pink block bar.
 * When the bar hits zero Akumu is knocked out for a few seconds, then the bar regenerates (see BeteManager).
 * Moves that "ignore normal block" (Aicophobia) bypass this via BeteCombat.isIgnoringAkumuBlock().
 */
public final class AkumuBlock {
	private AkumuBlock() {}

	public static void init() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(AkumuBlock::allowDamage);
	}

	/** @return false to cancel the damage (blocked). */
	private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer p)) {
			return true;
		}
		BeteData d = BeteManager.peek(p);
		if (d == null || !d.active || amount <= 0f || BeteCombat.isIgnoringAkumuBlock()) {
			return true;
		}
		ServerLevel level = (ServerLevel) p.level();
		if (d.isBusy(level.getGameTime()) || d.block <= 0f) {
			return true;
		}
		if (source.is(DamageTypeTags.BYPASSES_SHIELD)) {
			return true; // fall, fire, magic, void ... Akumu can't block those
		}
		Vec3 from = source.getSourcePosition();
		if (from == null) {
			return true;
		}

		// Is the attack coming from in front of her?
		double yaw = Math.toRadians(p.getYRot());
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 toSource = new Vec3(from.x - p.getX(), 0, from.z - p.getZ());
		double len = toSource.length();
		if (len > 1.0e-4) {
			toSource = toSource.scale(1.0 / len);
			if (toSource.dot(fwd) < BeteBalance.BLOCK_FRONT_DOT) {
				return true;
			}
		} else {
			toSource = fwd;
		}

		// Akumu takes the hit
		d.block -= amount * BeteBalance.BLOCK_DRAIN_PER_HP;
		d.dirty = true;
		boolean broken = d.block <= 0f;
		if (broken) {
			d.block = 0f;
			d.blockDelay = BeteBalance.BLOCK_BREAK_TICKS;
		} else {
			d.blockDelay = BeteBalance.BLOCK_REGEN_DELAY_TICKS;
		}
		blockFx(level, p, toSource, broken);
		return false;
	}

	private static void blockFx(ServerLevel level, ServerPlayer p, Vec3 toSource, boolean broken) {
		Vec3 center = p.position().add(0, 1.0, 0).add(toSource.scale(0.9));
		Vec3 right = new Vec3(-toSource.z, 0, toSource.x);
		for (int i = -2; i <= 2; i++) {
			for (int j = -1; j <= 1; j++) {
				Vec3 at = center.add(right.scale(i * 0.35)).add(0, j * 0.45, 0);
				BeteFx.puff(level, at, BeteFx.PINK, 1.3f, 2, 0.05, 0);
			}
		}
		AkumuManager.perch(p, center, 8); // Akumu leaps in front of her to take the hit
		BeteFx.sound(level, p.position(), SoundEvents.SLIME_BLOCK_HIT, 1.2f, 0.8f);

		if (broken) {
			Vec3 chest = p.position().add(0, 1.0, 0);
			BeteFx.puff(level, chest, BeteFx.HOT, 1.8f, 40, 0.6, 0.1);
			BeteFx.sound(level, p.position(), SoundEvents.SHIELD_BREAK, 1.0f, 1.0f);
			p.displayClientMessage(Component.literal("Akumu is stunned!").withStyle(ChatFormatting.RED), true);
		}
	}
}
