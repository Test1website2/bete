package com.betenoire;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A stolen soul arcing from the victim into Bete. Grants the soul when it arrives. */
public final class SoulOrb implements Tickable {
	private final ServerLevel level;
	private final ServerPlayer owner;
	private final Vec3 from;
	private int age;

	public SoulOrb(ServerLevel level, ServerPlayer owner, Vec3 from) {
		this.level = level;
		this.owner = owner;
		this.from = from;
	}

	@Override
	public boolean tick() {
		if (owner.isRemoved() || owner.level() != level) {
			return false;
		}
		age++;
		double t = Math.min(1.0, age / (double) BeteBalance.SOUL_ORB_TICKS);
		double e = t * t * (3 - 2 * t);
		Vec3 to = owner.position().add(0, owner.getBbHeight() * 0.6, 0);
		Vec3 control = from.add(to).scale(0.5).add(0, 2.2, 0);
		Vec3 pos = bezier(from, control, to, e);

		BeteFx.puff(level, pos, BeteFx.HOT, 1.8f, 3, 0.06, 0);
		BeteFx.puff(level, pos, BeteFx.LIGHT, 1.0f, 2, 0.18, 0);
		BeteFx.point(level, ParticleTypes.END_ROD, pos, 1, 0.05, 0.0);

		if (age >= BeteBalance.SOUL_ORB_TICKS) {
			arrive();
			return false;
		}
		return true;
	}

	private void arrive() {
		BeteData d = BeteManager.peek(owner);
		Vec3 chest = owner.position().add(0, 1.0, 0);
		if (d == null || !d.active) {
			return;
		}
		if (d.souls >= BeteBalance.MAX_SOULS) {
			BeteFx.puff(level, chest, BeteFx.PINK, 1.2f, 20, 0.4, 0.05);
			owner.displayClientMessage(Component.literal("Soul absorbed - already at " + BeteBalance.MAX_SOULS + " souls")
					.withStyle(ChatFormatting.LIGHT_PURPLE), true);
			return;
		}

		BeteManager.setSouls(owner, d.souls + 1);

		// expanding ring + rising spiral
		for (int i = 0; i < 28; i++) {
			double a = 2 * Math.PI * i / 28;
			Vec3 ring = chest.add(Math.cos(a) * 1.3, 0, Math.sin(a) * 1.3);
			BeteFx.puff(level, ring, BeteFx.HOT, 1.4f, 1, 0, 0);
			Vec3 spiral = chest.add(Math.cos(a * 2) * 0.6, -0.8 + i * 0.1, Math.sin(a * 2) * 0.6);
			BeteFx.puff(level, spiral, BeteFx.LIGHT, 1.0f, 1, 0, 0);
		}
		BeteFx.sound(level, owner.position(), SoundEvents.PLAYER_LEVELUP, 1.0f, 1.6f);
		BeteFx.sound(level, owner.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.6f);
		owner.displayClientMessage(Component.literal("Soul stolen! " + d.souls + "/" + BeteBalance.MAX_SOULS
				+ "   +5 HP  +5 ATK  +5 DEF").withStyle(ChatFormatting.LIGHT_PURPLE), true);
	}

	private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, double t) {
		double u = 1 - t;
		return a.scale(u * u).add(b.scale(2 * u * t)).add(c.scale(t * t));
	}
}
