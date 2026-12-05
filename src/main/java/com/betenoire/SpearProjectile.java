package com.betenoire;

import java.util.Optional;
import java.util.function.BiConsumer;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A pink glowing spear in flight. Simulated on the server (swept ray vs blocks and entities every tick)
 * and drawn with particles, so it needs no custom entity or renderer.
 * Used by the spear weapon form and by Kleptophobia, and can be turned around by a Negative Dome.
 */
public final class SpearProjectile implements Tickable {
	public enum Kind { WEAPON, SOUL }

	private final ServerLevel level;
	private final double speed;
	private final double hitInflate;
	private ServerPlayer owner;
	private Vec3 dir;
	private int maxAge;
	private BiConsumer<SpearProjectile, LivingEntity> onEntityHit;
	private Vec3 pos;
	private int age;
	private Kind kind = Kind.WEAPON;
	private boolean soulStyle;
	private boolean reflected;

	public SpearProjectile(ServerLevel level, ServerPlayer owner, Vec3 start, Vec3 dir, double speed, int maxAge,
			double hitInflate, BiConsumer<SpearProjectile, LivingEntity> onEntityHit) {
		this.level = level;
		this.owner = owner;
		this.pos = start;
		this.dir = dir.normalize();
		this.speed = speed;
		this.maxAge = maxAge;
		this.hitInflate = hitInflate;
		this.onEntityHit = onEntityHit;
	}

	/** Thicker spear with a double helix of soul-light spinning round the shaft (Kleptophobia). */
	public SpearProjectile soulStyle() {
		this.soulStyle = true;
		this.kind = Kind.SOUL;
		return this;
	}

	public Vec3 position() {
		return pos;
	}

	public Vec3 direction() {
		return dir;
	}

	public ServerPlayer owner() {
		return owner;
	}

	public boolean isReflected() {
		return reflected;
	}

	/**
	 * Rhabdophobia: the spear turns around, becomes the reflector's, and flies back at whoever threw it.
	 * A reflected weapon spear does double damage; a reflected soul spear steals the thrower's soul.
	 */
	public void reflect(ServerPlayer reflector) {
		if (reflected) {
			return;
		}
		ServerPlayer original = owner;
		reflected = true;
		owner = reflector;
		if (!original.isRemoved() && original.level() == level) {
			dir = BeteLock.center(original).subtract(pos).normalize();
		} else {
			dir = dir.scale(-1);
		}
		age = 0;
		maxAge = BeteBalance.KLEPTO_MAX_AGE;
		if (kind == Kind.SOUL) {
			onEntityHit = (s, target) -> Kleptophobia.strike(reflector, target);
		} else {
			onEntityHit = (s, target) -> BeteCombat.damage(reflector, target,
					BeteBalance.SPEAR_THROW_DAMAGE * BeteBalance.RHAB_REFLECT_MULTIPLIER, false);
		}
		BeteFx.puff(level, pos, BeteFx.WHITE, 2.0f, 20, 0.3, 0.1);
		BeteFx.puff(level, pos, BeteFx.BLACK, 2.0f, 20, 0.3, 0.1);
		BeteFx.sound(level, pos, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.6f);
	}

	/** @return false once the spear has hit something or run out of range. */
	@Override
	public boolean tick() {
		if (owner.isRemoved() || owner.level() != level) {
			return false;
		}
		Vec3 next = pos.add(dir.scale(speed));
		BlockHitResult block = level.clip(
				new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		boolean hitBlock = block.getType() != HitResult.Type.MISS;
		Vec3 end = hitBlock ? block.getLocation() : next;

		LivingEntity target = firstEntity(pos, end);
		if (target != null) {
			impactFx(target.position().add(0, target.getBbHeight() * 0.5, 0), true);
			onEntityHit.accept(this, target);
			return false;
		}
		if (hitBlock) {
			impactFx(end, false);
			return false;
		}

		pos = next;
		age++;
		drawSpear();
		return age < maxAge;
	}

	private LivingEntity firstEntity(Vec3 from, Vec3 to) {
		AABB search = new AABB(from, to).inflate(1.5);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : level.getEntities(owner, search, x -> BeteCombat.canTarget(owner, x))) {
			AABB bb = e.getBoundingBox().inflate(hitInflate);
			double dist = 0;
			if (!bb.contains(from)) {
				Optional<Vec3> hit = bb.clip(from, to);
				if (hit.isEmpty()) {
					continue;
				}
				dist = from.distanceToSqr(hit.get());
			}
			if (dist < bestDist) {
				bestDist = dist;
				best = (LivingEntity) e;
			}
		}
		return best;
	}

	/** Shaft, bright head, glowing tip and a purple wake - reads as a glowing spear in motion. */
	private void drawSpear() {
		int shaft = reflected ? BeteFx.WHITE : BeteFx.LIGHT;
		int head = reflected ? BeteFx.BLACK : BeteFx.HOT;
		for (int i = 1; i <= 6; i++) {
			BeteFx.puff(level, pos.subtract(dir.scale(i * 0.32)), shaft, 0.7f, 1, 0, 0);
		}
		for (int i = 0; i < 3; i++) {
			BeteFx.puff(level, pos.subtract(dir.scale(i * 0.18)), head, 1.5f - i * 0.3f, 1, 0.02, 0);
		}
		BeteFx.point(level, ParticleTypes.END_ROD, pos, 1, 0.03, 0.0);
		BeteFx.puff(level, pos.subtract(dir.scale(2.2)), reflected ? BeteFx.BLACK : BeteFx.PURPLE, 1.0f, 1, 0.1, 0);
		if (soulStyle) {
			drawHelix();
		}
	}

	private void drawHelix() {
		Vec3[] uv = BeteFx.perpendicular(dir);
		for (int strand = 0; strand < 2; strand++) {
			for (int i = 0; i < 6; i++) {
				double ang = age * 0.9 + i * 0.7 + strand * Math.PI;
				Vec3 at = pos.subtract(dir.scale(i * 0.4))
						.add(uv[0].scale(Math.cos(ang) * 0.28))
						.add(uv[1].scale(Math.sin(ang) * 0.28));
				int color = reflected ? (strand == 0 ? BeteFx.WHITE : BeteFx.BLACK) : (strand == 0 ? BeteFx.HOT : BeteFx.PURPLE);
				BeteFx.puff(level, at, color, 0.9f, 1, 0, 0);
			}
		}
	}

	private void impactFx(Vec3 at, boolean entity) {
		BeteFx.puff(level, at, BeteFx.PINK, 1.6f, 26, 0.35, 0.12);
		BeteFx.puff(level, at, BeteFx.LIGHT, 1.0f, 10, 0.2, 0.2);
		BeteFx.point(level, ParticleTypes.END_ROD, at, 8, 0.25, 0.08);
		BeteFx.sound(level, at, entity ? SoundEvents.TRIDENT_HIT : SoundEvents.TRIDENT_HIT_GROUND, 1.0f, 1.3f);
	}
}
