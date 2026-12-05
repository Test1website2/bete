package com.betenoire;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.betenoire.net.DomeS2C;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Negative Dome (Rhabdophobia). A stationary dome that expands from Bete's feet and stands for a few seconds.
 * Every ranged attack inside it - arrows, tridents, fireballs, wind charges, and this mod's own spears - is
 * instantly turned around and sent at whoever fired it, and does double damage. It does not matter who it was
 * aimed at. Bete's own shots pass through untouched, and a reflected shot can never hurt the person who reflected it.
 *
 * Visuals are a two-tone white/black particle shell (the "negative"), a pink rim on the ground and drifting
 * inverted motes. The true colour inversion on the screens of people inside is handled client side.
 */
public final class NegativeDome implements Tickable {
	/** Projectile uuid -> uuid of the Bete whose dome turned it around. */
	private static final Map<UUID, UUID> REFLECTED = new HashMap<>();
	private static boolean doubling;

	private final ServerLevel level;
	private final ServerPlayer caster;
	private final Vec3 center;
	private int age;

	public NegativeDome(ServerLevel level, ServerPlayer caster, Vec3 center) {
		this.level = level;
		this.caster = caster;
		this.center = center;
		announce();
		spawnFx();
	}

	// ------------------------------------------------------------------ damage doubling

	/** Registered after Akumu's block, so a block cancels the hit before any doubling happens. */
	public static void init() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(NegativeDome::allowDamage);
	}

	private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (doubling || REFLECTED.isEmpty()) {
			return true;
		}
		Entity direct = source.getDirectEntity();
		UUID reflector = direct == null ? null : REFLECTED.get(direct.getUUID());
		if (reflector == null) {
			return true;
		}
		if (entity.getUUID().equals(reflector)) {
			return false; // a reflected shot never hurts the Bete who reflected it
		}
		// Twice the damage: land one identical extra hit first, then let the original through with fresh i-frames.
		ServerLevel lvl = (ServerLevel) entity.level();
		doubling = true;
		try {
			entity.invulnerableTime = 0;
			entity.hurtServer(lvl, source, amount * (BeteBalance.RHAB_REFLECT_MULTIPLIER - 1f));
			entity.invulnerableTime = 0;
		} finally {
			doubling = false;
		}
		return true;
	}

	public static void clear() {
		REFLECTED.clear();
	}

	// ------------------------------------------------------------------ shape

	/** Eased expansion from 0 to full radius. */
	public double radius() {
		double t = Math.min(1.0, age / (double) BeteBalance.RHAB_EXPAND_TICKS);
		return BeteBalance.RHAB_RADIUS * (1 - (1 - t) * (1 - t));
	}

	private boolean inside(Vec3 p, double r) {
		return p.distanceToSqr(center) <= r * r && p.y >= center.y - 2.0;
	}

	// ------------------------------------------------------------------ lifecycle

	@Override
	public boolean tick() {
		age++;
		double r = radius();
		drawDome(r);
		reflectProjectiles(r);
		reflectSpears(r);
		if (age % 20 == 0) {
			REFLECTED.keySet().removeIf(id -> level.getEntity(id) == null);
		}
		if (age >= BeteBalance.RHAB_DURATION_TICKS) {
			collapseFx();
			return false;
		}
		return true;
	}

	private void announce() {
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(center.x, center.y, center.z) < 160.0 * 160.0
					&& ServerPlayNetworking.canSend(p, DomeS2C.TYPE)) {
				ServerPlayNetworking.send(p, new DomeS2C(center.x, center.y, center.z,
						(float) BeteBalance.RHAB_RADIUS, BeteBalance.RHAB_DURATION_TICKS, BeteBalance.RHAB_EXPAND_TICKS));
			}
		}
	}

	// ------------------------------------------------------------------ reflection

	private void reflectProjectiles(double r) {
		AABB box = new AABB(center.x - r, center.y - 2.0, center.z - r, center.x + r, center.y + r, center.z + r);
		for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box)) {
			if (proj.isRemoved() || !inside(proj.position(), r) || !canReflect(proj)) {
				continue;
			}
			reflect(proj);
		}
	}

	private boolean canReflect(Projectile proj) {
		EntityType<?> type = proj.getType();
		if (type == EntityType.ENDER_PEARL || type == EntityType.FISHING_BOBBER
				|| type == EntityType.FIREWORK_ROCKET || type == EntityType.EXPERIENCE_BOTTLE) {
			return false; // utility items, not attacks
		}
		if (proj.getDeltaMovement().lengthSqr() < 0.01) {
			return false; // arrow stuck in a wall, or a lazy drifter
		}
		Entity owner = proj.getOwner();
		if (owner == caster || REFLECTED.containsKey(proj.getUUID())) {
			return false; // Bete's own shots, or one already turned around
		}
		return true;
	}

	private void reflect(Projectile proj) {
		Entity owner = proj.getOwner();
		Vec3 vel = proj.getDeltaMovement();
		double speed = Math.max(vel.length(), 0.9) * 1.15;

		Vec3 dir;
		if (owner instanceof LivingEntity shooter && shooter.isAlive() && shooter.level() == level) {
			dir = BeteLock.center(shooter).subtract(proj.position()).normalize();
		} else {
			dir = vel.scale(-1).normalize(); // no shooter (dispenser etc.): simply bounce it back
		}
		Vec3 newVel = dir.scale(speed);
		proj.setDeltaMovement(Vec3.ZERO);
		proj.push(newVel.x, newVel.y, newVel.z); // push() also flags the motion for syncing
		proj.setOwner(caster); // it is Bete's attack now, so the original shooter is a legal target
		REFLECTED.put(proj.getUUID(), caster.getUUID());

		Vec3 at = proj.position();
		BeteFx.puff(level, at, BeteFx.WHITE, 1.8f, 12, 0.25, 0.08);
		BeteFx.puff(level, at, BeteFx.BLACK, 1.8f, 12, 0.25, 0.08);
		BeteFx.point(level, ParticleTypes.END_ROD, at, 6, 0.2, 0.05);
		BeteFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.5f);
		BeteFx.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.6f);
	}

	private void reflectSpears(double r) {
		for (Tickable t : BeteProjectiles.snapshot()) {
			if (t instanceof SpearProjectile spear && spear.owner() != caster && !spear.isReflected()
					&& inside(spear.position(), r)) {
				spear.reflect(caster);
			}
		}
	}

	// ------------------------------------------------------------------ visuals

	/** Two-tone checker shell (white / black = a photographic negative), a pink rim and drifting motes. */
	private void drawDome(double r) {
		RandomSource rng = level.getRandom();
		boolean shellTick = age <= BeteBalance.RHAB_EXPAND_TICKS || age % 4 == 0;

		if (shellTick) {
			int n = 110;
			double golden = Math.PI * (3 - Math.sqrt(5));
			for (int i = 0; i < n; i++) {
				double y = (i + 0.5) / n;            // equal-area points over the upper hemisphere
				double ring = Math.sqrt(1 - y * y);
				double theta = golden * i + age * 0.05;
				Vec3 dir = new Vec3(Math.cos(theta) * ring, y, Math.sin(theta) * ring);
				int az = (int) Math.floor((Math.atan2(dir.z, dir.x) + Math.PI) / (2 * Math.PI) * 16);
				int el = (int) Math.floor(y * 6);
				boolean white = ((az + el) & 1) == 0;
				BeteFx.puff(level, center.add(dir.scale(r)), white ? BeteFx.WHITE : BeteFx.BLACK, 1.4f, 1, 0.05, 0);
			}
		}
		if (age % 2 == 0) { // glowing pink rim where the dome meets the ground
			BeteFx.ring(level, center.add(0, 0.15, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r,
					BeteFx.PINK, 1.2f, 36, age * 0.1);
		}
		for (int i = 0; i < 4; i++) { // sparkles on the shell
			double y = rng.nextDouble();
			double theta = rng.nextDouble() * Math.PI * 2;
			double ring = Math.sqrt(1 - y * y);
			Vec3 at = center.add(new Vec3(Math.cos(theta) * ring, y, Math.sin(theta) * ring).scale(r));
			BeteFx.point(level, ParticleTypes.END_ROD, at, 1, 0.05, 0.0);
		}
		for (int i = 0; i < 5; i++) { // inverted motes drifting inside
			Vec3 at = center.add((rng.nextDouble() * 2 - 1) * r * 0.9, rng.nextDouble() * r * 0.8, (rng.nextDouble() * 2 - 1) * r * 0.9);
			if (at.distanceToSqr(center) < r * r) {
				BeteFx.puff(level, at, rng.nextBoolean() ? BeteFx.WHITE : BeteFx.BLACK, 0.6f, 1, 0, 0);
			}
		}
	}

	private void spawnFx() {
		Vec3 mid = center.add(0, 1.0, 0);
		BeteFx.point(level, ParticleTypes.SONIC_BOOM, mid, 1, 0, 0);
		BeteFx.sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 1.6f, 0.7f);
		for (int i = 1; i <= 4; i++) { // shockwave rings racing outward
			BeteFx.ring(level, center.add(0, 0.2, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), i * 2.5,
					i % 2 == 0 ? BeteFx.WHITE : BeteFx.BLACK, 1.6f, 14 + i * 6, i);
		}
	}

	private void collapseFx() {
		BeteFx.puff(level, center.add(0, 2.0, 0), BeteFx.WHITE, 2.4f, 50, 3.0, 0.1);
		BeteFx.puff(level, center.add(0, 2.0, 0), BeteFx.BLACK, 2.4f, 50, 3.0, 0.1);
		BeteFx.ring(level, center.add(0, 0.2, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), BeteBalance.RHAB_RADIUS,
				BeteFx.PINK, 1.6f, 48, 0);
		BeteFx.sound(level, center, SoundEvents.BEACON_DEACTIVATE, 1.4f, 0.8f);
	}
}
