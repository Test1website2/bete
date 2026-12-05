package com.betenoire;

import com.betenoire.net.BeteNet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * 6 - Rhabdophobia. Bete says the name, leans forward and sweeps her arms back as black and white light is
 * dragged in around her, then the Negative Dome blooms outward from her feet.
 * (The lean and the arm pose are animations and arrive with the model step; here they are particles.)
 */
public final class Rhabdophobia extends AbilityTask {
	private Rhabdophobia(ServerPlayer player, BeteData data) {
		super(player, data);
	}

	public static boolean cast(ServerPlayer player, BeteData data) {
		return BeteTasks.start(player, data, new Rhabdophobia(player, data));
	}

	@Override
	public boolean tick() {
		age++;
		if (Stun.isStunned(player)) {
			return false;
		}
		if (age == 1) {
			data.hairFullUntil = level.getGameTime() + BeteBalance.RHAB_CHARGE_TICKS + BeteBalance.RHAB_DURATION_TICKS + 20;
			say();
			BeteNet.broadcastPose(player, BetePose.LEAN_ARMS_BACK, BeteBalance.RHAB_CHARGE_TICKS + 8);
			BeteFx.sound(level, player.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.3f, 0.8f);
		}

		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		flat = flat.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : flat.normalize();
		Vec3 right = new Vec3(-flat.z, 0, flat.x);

		AkumuManager.perch(player, player.position().add(0, 1.2, 0).subtract(flat.scale(0.9)), 3);

		// arms swept back: two streaks trailing from the shoulders, one white, one black
		Vec3 shoulder = player.position().add(0, 1.35, 0).add(flat.scale(0.25));
		double extend = Math.min(1.0, age / 6.0);
		for (int side = -1; side <= 1; side += 2) {
			Vec3 start = shoulder.add(right.scale(0.3 * side));
			for (double s = 0; s <= 1.4 * extend; s += 0.2) {
				Vec3 at = start.subtract(flat.scale(s)).add(right.scale(0.18 * side * s)).subtract(0, 0.12 * s, 0);
				BeteFx.puff(level, at, side == 1 ? BeteFx.WHITE : BeteFx.BLACK, 1.1f, 1, 0.02, 0);
			}
		}

		// light dragged inward around her
		double radius = 0.2 + 2.0 * (1 - age / (double) BeteBalance.RHAB_CHARGE_TICKS);
		BeteFx.ring(level, player.position().add(0, 1.0, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), radius,
				age % 2 == 0 ? BeteFx.WHITE : BeteFx.BLACK, 1.0f, 12, age * 0.6);

		if (age >= BeteBalance.RHAB_CHARGE_TICKS) {
			BeteProjectiles.add(new NegativeDome(level, player, player.position()));
			return false;
		}
		return true;
	}

	/** "Rhabdophobia!" in chat for everyone nearby. */
	private void say() {
		Component line = Component.literal("<").append(player.getDisplayName())
				.append(Component.literal("> Rhabdophobia")).withStyle(ChatFormatting.LIGHT_PURPLE);
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(player) < 48.0 * 48.0) {
				p.sendSystemMessage(line);
			}
		}
	}
}
