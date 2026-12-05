package com.betenoire;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 1 - Kleptophobia (Soul Steal).
 * Bete pulls out her pink soul, it beats twice, then twists into a spear. After the windup she throws it along
 * her crosshair. Anything it hits dies instantly (ignoring totems) and its soul flies to her, giving
 * +5 max HP / +5 attack / +5 defense per soul, up to 6.
 */
public final class Kleptophobia extends AbilityTask {
	private static final int POINTS = 24;
	private static final int MORPH_START = 12;
	private static final int MORPH_END = 26;

	private Kleptophobia(ServerPlayer player, BeteData data) {
		super(player, data);
	}

	/** @return true if the cast started. */
	public static boolean cast(ServerPlayer player, BeteData data) {
		return BeteTasks.start(player, data, new Kleptophobia(player, data));
	}

	@Override
	public boolean tick() {
		age++;
		Vec3 look = player.getLookAngle();
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		if (right.lengthSqr() < 1.0e-4) {
			right = new Vec3(1, 0, 0);
		}
		right = right.normalize();
		Vec3 up = right.cross(look).normalize();

		double m = clamp01((age - MORPH_START) / (double) (MORPH_END - MORPH_START));
		double e = m * m * (3 - 2 * m); // smoothstep
		double drawBack = age > MORPH_END
				? 0.35 * clamp01((age - MORPH_END) / (double) (BeteBalance.KLEPTO_WINDUP_TICKS - MORPH_END))
				: 0.0;
		double pulse = 1.0 + 0.1 * Math.sin(age * 1.3) * (1 - e);
		Vec3 center = player.getEyePosition().add(look.scale(1.25 - drawBack)).subtract(0, 0.3, 0);
		int color = BeteFx.lerpColor(BeteFx.HOT, BeteFx.LIGHT, e);

		// the soul outline morphs point-by-point from a heart into a spear
		for (int i = 0; i < POINTS; i++) {
			Vec3 heart = heartPoint(i, right, up, 0.028 * pulse * (1 - 0.15 * e));
			Vec3 spear = spearPoint(i, look, right);
			Vec3 offset = heart.scale(1 - e).add(spear.scale(e));
			BeteFx.puff(level, center.add(offset), color, 0.9f, 1, 0, 0);
		}
		if (age % 2 == 0) {
			BeteFx.point(level, ParticleTypes.END_ROD, center, 1, 0.05, 0.0);
		}

		if (age == 1 || age == 9) {
			BeteFx.sound(level, player.position(), SoundEvents.WARDEN_HEARTBEAT, 1.2f, 1.0f);
		}
		if (age == MORPH_START) {
			BeteFx.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.7f);
		}
		if (age == MORPH_END) {
			BeteFx.point(level, ParticleTypes.END_ROD, center.add(look.scale(1.3)), 10, 0.15, 0.05);
			BeteFx.sound(level, player.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.3f, 1.2f);
		}

		if (age >= BeteBalance.KLEPTO_WINDUP_TICKS) {
			release(look);
			return false;
		}
		return true;
	}

	private void release(Vec3 look) {
		Vec3 start = player.getEyePosition().add(look.scale(0.5)).subtract(0, 0.2, 0);
		Vec3 aim = BeteLock.aim(player, data, start); // crosshair, or the locked target
		BeteProjectiles.add(new SpearProjectile(level, player, start, aim,
				BeteBalance.KLEPTO_SPEED, BeteBalance.KLEPTO_MAX_AGE, BeteBalance.KLEPTO_HIT_INFLATE,
				(spear, target) -> strike(player, target)).soulStyle());
		BeteFx.sound(level, player.position(), SoundEvents.TRIDENT_THROW, 1.3f, 0.6f);
		BeteFx.puff(level, start, BeteFx.HOT, 1.6f, 20, 0.25, 0.1);
	}

	// ------------------------------------------------------------------ the hit

	/** The hit itself; also used when a Negative Dome turns a soul spear back on its thrower. */
	static void strike(ServerPlayer caster, LivingEntity target) {
		ServerLevel level = (ServerLevel) target.level();
		Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);

		boolean protectedPlayer = target instanceof ServerPlayer sp
				&& (sp.isCreative() || !caster.canHarmPlayer(sp));
		if (protectedPlayer) {
			BeteFx.puff(level, at, BeteFx.PURPLE, 1.2f, 20, 0.3, 0.05); // fizzles
			return;
		}
		if (target instanceof EnderDragon || target instanceof WitherBoss) {
			BeteCombat.damage(caster, target, BeteBalance.KLEPTO_BOSS_DAMAGE, true); // bosses can't be one-shot
			BeteFx.puff(level, at, BeteFx.HOT, 1.8f, 30, 0.5, 0.1);
			return;
		}

		boolean hasSoul = target instanceof Player || target instanceof Enemy || target instanceof Merchant; // villagers + wandering traders

		// Instant death. The generic-kill damage type bypasses invulnerability, so Totems of Undying do nothing.
		BeteFx.puff(level, at, BeteFx.HOT, 2.0f, 40, 0.5, 0.15);
		BeteFx.point(level, ParticleTypes.SOUL, at, 12, 0.4, 0.05);
		target.invulnerableTime = 0;
		DamageSource kill = level.damageSources().genericKill();
		target.hurtServer(level, kill, Float.MAX_VALUE);

		if (target instanceof ServerPlayer victim) {
			level.getServer().getPlayerList().broadcastSystemMessage(
					Component.literal("").append(caster.getDisplayName())
							.append(Component.literal(" stole the soul of "))
							.append(victim.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		}
		if (hasSoul) {
			BeteProjectiles.add(new SoulOrb(level, caster, at));
		}
	}

	// ------------------------------------------------------------------ shapes

	/** Classic parametric heart, in the view plane, centred on the origin. */
	private static Vec3 heartPoint(int i, Vec3 right, Vec3 up, double scale) {
		double t = 2 * Math.PI * i / POINTS;
		double hx = 16 * Math.pow(Math.sin(t), 3);
		double hy = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
		return right.scale(hx * scale).add(up.scale((hy + 2.5) * scale));
	}

	/** Spear laid along the look direction: 16 shaft points, then 8 for a leaf-shaped head. */
	private static Vec3 spearPoint(int i, Vec3 look, Vec3 right) {
		if (i < 16) {
			double s = i / 15.0;
			return look.scale(-0.9 + 1.8 * s);
		}
		double j = (i - 16) / 7.0;
		double forward = 0.8 + 0.5 * j;
		double lateral = 0.22 * Math.sin(Math.PI * j) * (i % 2 == 0 ? 1 : -1);
		return look.scale(forward).add(right.scale(lateral));
	}

	private static double clamp01(double v) {
		return Math.max(0.0, Math.min(1.0, v));
	}
}
