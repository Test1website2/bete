package com.betenoire;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Small helpers for the pink Glitchtale look, built only from vanilla particles and sounds. */
public final class BeteFx {
	private BeteFx() {}

	public static final int PINK = 0xFF69BE;
	public static final int HOT = 0xFF46A0;
	public static final int LIGHT = 0xFFD0EB;
	public static final int PURPLE = 0xA046D7;
	/** The Negative Dome palette. */
	public static final int WHITE = 0xFFFFFF;
	public static final int BLACK = 0x14101A;

	public static int lerpColor(int a, int b, double t) {
		t = Math.max(0.0, Math.min(1.0, t));
		int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return (r << 16) | (g << 8) | bl;
	}

	public static DustParticleOptions dust(int rgb, float size) {
		return new DustParticleOptions(rgb, size);
	}

	/** A coloured dust burst. spread = random offset in blocks. */
	public static void puff(ServerLevel level, Vec3 at, int rgb, float size, int count, double spread, double speed) {
		level.sendParticles(dust(rgb, size), at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	/** A ring of dust in the plane spanned by u and v. */
	public static void ring(ServerLevel level, Vec3 center, Vec3 u, Vec3 v, double radius, int rgb, float size,
			int points, double phase) {
		for (int i = 0; i < points; i++) {
			double a = phase + 2 * Math.PI * i / points;
			Vec3 at = center.add(u.scale(Math.cos(a) * radius)).add(v.scale(Math.sin(a) * radius));
			puff(level, at, rgb, size, 1, 0, 0);
		}
	}

	/** Two unit vectors perpendicular to dir and to each other. */
	public static Vec3[] perpendicular(Vec3 dir) {
		Vec3 u = dir.cross(new Vec3(0, 1, 0));
		u = u.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : u.normalize();
		Vec3 v = dir.cross(u).normalize();
		return new Vec3[] {u, v};
	}

	public static void point(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	/** Some vanilla sounds (e.g. shield break) are registry holders rather than plain SoundEvents. */
	public static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	/** [right, up] of a view direction. */
	public static Vec3[] viewBasis(Vec3 look) {
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : right.normalize();
		Vec3 up = right.cross(look).normalize();
		return new Vec3[] {right, up};
	}

	/**
	 * A pink glowing spear laid along dir starting at tail. fraction (0..1) is how much has materialised:
	 * the shaft grows first, then the leaf-shaped head appears.
	 */
	public static void spearLine(ServerLevel level, Vec3 tail, Vec3 dir, double length, double fraction,
			int shaftRgb, int headRgb) {
		double shaftEnd = length * 0.78;
		for (double s = 0; s <= shaftEnd * Math.min(1.0, fraction); s += 0.25) {
			puff(level, tail.add(dir.scale(s)), shaftRgb, 0.8f, 1, 0, 0);
		}
		if (fraction < 0.85) {
			return;
		}
		Vec3[] uv = perpendicular(dir);
		Vec3 base = tail.add(dir.scale(shaftEnd));
		for (int i = 0; i <= 6; i++) {
			double t = i / 6.0;
			double w = 0.2 * Math.sin(Math.PI * t);
			Vec3 c = base.add(dir.scale(length * 0.22 * t));
			puff(level, c.add(uv[0].scale(w)), headRgb, 1.1f, 1, 0, 0);
			puff(level, c.subtract(uv[0].scale(w)), headRgb, 1.1f, 1, 0, 0);
		}
		puff(level, tail.add(dir.scale(length)), LIGHT, 1.4f, 2, 0.03, 0);
	}

	/** Akumu's wobbling slime arm from a to b. fraction (0..1) is how far it has stretched. */
	public static void tendril(ServerLevel level, Vec3 from, Vec3 to, double fraction, double phase, int rgb, float size) {
		Vec3 beam = to.subtract(from);
		double len = beam.length();
		if (len < 0.05) {
			return;
		}
		Vec3 dir = beam.scale(1.0 / len);
		Vec3[] uv = perpendicular(dir);
		double reach = len * Math.max(0.0, Math.min(1.0, fraction));
		for (double s = 0; s <= reach; s += 0.35) {
			double w = 0.18 * Math.sin(s * 2.2 + phase) * Math.min(1.0, s);
			Vec3 at = from.add(dir.scale(s)).add(uv[0].scale(w)).add(uv[1].scale(w * 0.6));
			puff(level, at, rgb, size, 1, 0, 0);
		}
		puff(level, from.add(dir.scale(reach)), HOT, size * 1.5f, 3, 0.08, 0);
	}
}
