package com.betenoire;

import com.betenoire.net.BeteNet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 5 - Aicophobia ("absolutely played, bozo").
 * Needs a locked target; the range is effectively infinite. Bete conjures a spear and waits a second (the target
 * sees a pink ring closing in on their feet), teleports behind them and stabs. A hit deals 12 HP, then Bete ducks
 * and Akumu rams the target for 6 more, knocking them away. Ignores Akumu's block.
 *
 * Easy to dodge, as in the original: after she appears there is a short wind-up. Moving out of the spear's line
 * (running away, strafing) makes it miss, and so does running right up to her - the aim breaks when you are too close.
 */
public final class Aicophobia extends AbilityTask {
	private static final int RECOVER_TICKS = 8;

	private enum Phase { CONJURE, STAB_WINDUP, RAM_WAIT, RECOVER }

	private final LivingEntity target;
	private Phase phase = Phase.CONJURE;
	private int phaseAge;
	private Vec3 stabDir = new Vec3(0, 0, 1);

	private Aicophobia(ServerPlayer player, BeteData data, LivingEntity target) {
		super(player, data);
		this.target = target;
	}

	public static boolean cast(ServerPlayer player, BeteData data) {
		LivingEntity target = BeteLock.get(player, data);
		if (target == null) {
			player.displayClientMessage(Component.literal("Aicophobia needs a lock-on target (aim at someone and press the lock key)")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		if (findSpot(player, target) == null) {
			player.displayClientMessage(Component.literal("There is no room to appear behind them")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		return BeteTasks.start(player, data, new Aicophobia(player, data, target));
	}

	// ------------------------------------------------------------------ teleport spot

	/** A free spot directly behind the target (or failing that beside them), or null. */
	private static Vec3 findSpot(ServerPlayer player, LivingEntity target) {
		double yaw = Math.toRadians(target.getYRot());
		Vec3 facing = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 side = new Vec3(-facing.z, 0, facing.x);
		Vec3[] directions = {facing.scale(-1), side, side.scale(-1), facing};
		double[] distances = {1.7, 1.3, 2.3};
		for (Vec3 dir : directions) {
			for (double dist : distances) {
				for (double lift : new double[] {0.0, 1.0}) {
					Vec3 spot = target.position().add(dir.scale(dist)).add(0, lift, 0);
					if (isFree(player, spot)) {
						return spot;
					}
				}
			}
		}
		return null;
	}

	private static boolean isFree(ServerPlayer player, Vec3 spot) {
		AABB box = player.getBoundingBox().move(spot.x - player.getX(), spot.y - player.getY(), spot.z - player.getZ());
		return ((net.minecraft.server.level.ServerLevel) player.level()).noCollision(player, box);
	}

	// ------------------------------------------------------------------ the sequence

	@Override
	public boolean tick() {
		age++;
		phaseAge++;
		if (Stun.isStunned(player) || target.isRemoved() || !target.isAlive() || target.level() != level) {
			return false;
		}
		switch (phase) {
			case CONJURE -> {
				if (!tickConjure()) {
					return false;
				}
			}
			case STAB_WINDUP -> tickStabWindup();
			case RAM_WAIT -> {
				if (phaseAge >= BeteBalance.AICO_RAM_DELAY_TICKS) {
					ram();
					next(Phase.RECOVER);
				}
			}
			case RECOVER -> {
				if (phaseAge >= RECOVER_TICKS) {
					return false;
				}
			}
		}
		return true;
	}

	private void next(Phase p) {
		phase = p;
		phaseAge = 0;
	}

	/** Spear materialises beside her while a ring closes in around the target's feet. @return false to abort. */
	private boolean tickConjure() {
		Vec3 look = player.getLookAngle();
		Vec3[] basis = BeteFx.viewBasis(look);
		double frac = Math.min(1.0, phaseAge / 10.0);
		Vec3 base = player.getEyePosition().add(basis[0].scale(0.55)).subtract(0, 0.2, 0).add(look.scale(0.3));
		BeteFx.spearLine(level, base.subtract(look.scale(0.9)), look, 2.2, frac, BeteFx.LIGHT, BeteFx.HOT);

		double r = 1.8 - 1.1 * (phaseAge / (double) BeteBalance.AICO_CONJURE_TICKS);
		BeteFx.ring(level, target.position().add(0, 0.15, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r,
				BeteFx.HOT, 0.9f, 14, age * 0.4);

		if (phaseAge == 1) {
			BeteFx.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f);
		}
		if (phaseAge == 10) {
			BeteFx.sound(level, player.position(), SoundEvents.WARDEN_SONIC_CHARGE, 0.8f, 1.6f);
			BeteFx.sound(level, target.position(), SoundEvents.WARDEN_SONIC_CHARGE, 0.8f, 1.6f);
		}
		if (phaseAge < BeteBalance.AICO_CONJURE_TICKS) {
			return true;
		}

		Vec3 spot = findSpot(player, target);
		if (spot == null) {
			player.displayClientMessage(Component.literal("There is no room to appear behind them")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		teleportTo(spot);
		next(Phase.STAB_WINDUP);
		return true;
	}

	private void teleportTo(Vec3 spot) {
		Vec3 from = player.position();
		int n = (int) Math.min(40, from.distanceTo(spot) / 0.6);
		for (int i = 0; i <= n; i++) { // afterimage streak
			BeteFx.puff(level, from.lerp(spot, n == 0 ? 1.0 : i / (double) n).add(0, 1.0, 0), BeteFx.PINK, 1.4f, 2, 0.15, 0);
		}
		BeteFx.puff(level, from.add(0, 1.0, 0), BeteFx.HOT, 2.0f, 40, 0.4, 0.1);
		BeteFx.point(level, ParticleTypes.REVERSE_PORTAL, from.add(0, 1.0, 0), 30, 0.3, 0.2);
		BeteFx.sound(level, from, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.4f);

		// face the target from the new spot
		Vec3 eyeAtSpot = spot.add(0, player.getEyeHeight(), 0);
		Vec3 toTarget = BeteLock.center(target).subtract(eyeAtSpot);
		double flat = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
		float yaw = (float) (Math.toDegrees(Math.atan2(toTarget.z, toTarget.x)) - 90.0);
		float pitch = (float) -Math.toDegrees(Math.atan2(toTarget.y, flat));
		stabDir = toTarget.normalize();

		if (player.isPassenger()) {
			player.stopRiding();
		}
		player.connection.teleport(spot.x, spot.y, spot.z, yaw, pitch);

		BeteFx.puff(level, spot.add(0, 1.0, 0), BeteFx.HOT, 2.0f, 40, 0.4, 0.1);
		BeteFx.point(level, ParticleTypes.REVERSE_PORTAL, spot.add(0, 1.0, 0), 30, 0.3, 0.2);
		BeteFx.sound(level, spot, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.0f);
	}

	/** Spear drawn back along the stab line - the target's only warning, and their window to move. */
	private void tickStabWindup() {
		Vec3 eye = player.getEyePosition();
		BeteFx.spearLine(level, eye.add(stabDir.scale(-0.6)), stabDir, 2.2, 1.0, BeteFx.LIGHT, BeteFx.HOT);
		if (phaseAge >= BeteBalance.AICO_STAB_DELAY_TICKS) {
			thrust();
		}
	}

	private void thrust() {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(stabDir.scale(BeteBalance.AICO_STAB_REACH));

		// the thrust streak
		for (double s = 0.4; s <= BeteBalance.AICO_STAB_REACH; s += 0.3) {
			BeteFx.puff(level, eye.add(stabDir.scale(s)), BeteFx.LIGHT, 1.1f, 1, 0.03, 0);
		}
		BeteFx.spearLine(level, eye.add(stabDir.scale(0.8)), stabDir, 2.2, 1.0, BeteFx.LIGHT, BeteFx.HOT);
		BeteFx.sound(level, player.position(), SoundEvents.TRIDENT_THROW, 1.2f, 1.5f);

		// does the spear actually meet them? (they may have run, strafed, or run up to her)
		AABB box = target.getBoundingBox().inflate(0.4);
		boolean inLine = box.clip(eye, end).isPresent();
		boolean tooClose = eye.distanceTo(BeteLock.center(target)) < BeteBalance.AICO_TOO_CLOSE;
		boolean landed = inLine && !tooClose
				&& BeteCombat.damage(player, target, BeteBalance.AICO_STAB_DAMAGE, true); // ignores Akumu's block

		if (landed) {
			Vec3 at = BeteLock.center(target);
			BeteFx.puff(level, at, BeteFx.HOT, 2.0f, 40, 0.4, 0.15);
			BeteFx.point(level, ParticleTypes.CRIT, at, 16, 0.4, 0.3);
			BeteFx.sound(level, at, SoundEvents.TRIDENT_HIT, 1.3f, 1.0f);
			BeteFx.sound(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 1.3f, 0.8f);
			BeteNet.broadcastPose(player, BetePose.DUCK, BeteBalance.AICO_RAM_DELAY_TICKS);
			next(Phase.RAM_WAIT);
		} else {
			player.displayClientMessage(Component.literal(tooClose ? "Too close - the aim broke" : "The spear missed")
					.withStyle(ChatFormatting.GRAY), true);
			next(Phase.RECOVER);
		}
	}

	/** Bete ducks; Akumu bursts out of her and slams into the target. */
	private void ram() {
		if (!target.isAlive()) {
			return;
		}
		Vec3 from = player.position().add(0, 0.9, 0);
		Vec3 to = BeteLock.center(target);
		AkumuManager.perch(player, to, 6); // Akumu rams
		for (int i = 0; i <= 6; i++) {
			BeteFx.puff(level, from.lerp(to, i / 6.0), BeteFx.PINK, 2.4f, 8, 0.25, 0.02);
		}
		BeteFx.puff(level, to, BeteFx.HOT, 2.6f, 50, 0.5, 0.2);
		BeteFx.point(level, ParticleTypes.POOF, to, 12, 0.4, 0.1);
		BeteFx.sound(level, to, SoundEvents.SLIME_BLOCK_HIT, 1.4f, 0.5f);
		BeteFx.sound(level, to, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.9f);

		if (BeteCombat.damage(player, target, BeteBalance.AICO_RAM_DAMAGE, true)) {
			BeteCombat.knockback(player, target, BeteBalance.AICO_RAM_KNOCKBACK);
		}
	}
}
