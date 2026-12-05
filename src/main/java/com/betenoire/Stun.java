package com.betenoire;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import com.betenoire.net.StunS2C;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Mnemophobia's stun. A stunned entity cannot walk or jump (movement + jump attributes pinned to zero),
 * cannot attack, use items (so no ender pearls, chorus fruit or potions to escape), break or use blocks.
 * Mobs get their AI switched off for the duration. Everything is restored when the stun ends.
 */
public final class Stun {
	private Stun() {}

	private static final class Entry {
		final LivingEntity entity;
		long endTick;
		boolean hadNoAi;
		int age;

		Entry(LivingEntity entity, long endTick) {
			this.entity = entity;
			this.endTick = endTick;
		}
	}

	private static final Map<UUID, Entry> ACTIVE = new HashMap<>();
	private static final Identifier SPEED_ID = BeteNoireMod.id("stun_speed");
	private static final Identifier JUMP_ID = BeteNoireMod.id("stun_jump");

	// ---------------------------------------------------------------- queries

	public static boolean isStunned(Entity e) {
		return ACTIVE.containsKey(e.getUUID());
	}

	// ---------------------------------------------------------------- apply / release

	/** Stun without the hallucination overlay (used by Basophobia's juggle). Only ever lengthens an existing stun. */
	public static void applySilent(LivingEntity target, int ticks) {
		begin(target, ticks);
	}

	private static void begin(LivingEntity target, int ticks) {
		long end = target.level().getGameTime() + ticks;
		Entry old = ACTIVE.get(target.getUUID());
		if (old != null) {
			old.endTick = Math.max(old.endTick, end);
			pin(target);
			return;
		}
		Entry entry = new Entry(target, end);
		if (target instanceof Mob mob) {
			entry.hadNoAi = mob.isNoAi();
			mob.setNoAi(true);
		}
		ACTIVE.put(target.getUUID(), entry);
		pin(target);
	}

	public static void apply(LivingEntity target, int ticks, ServerPlayer source, UUID hallucinatedAs) {
		begin(target, ticks);

		if (target instanceof ServerPlayer victim && ServerPlayNetworking.canSend(victim, StunS2C.TYPE)) {
			ServerPlayNetworking.send(victim, new StunS2C(ticks, hallucinatedAs, source.getUUID()));
		}
	}

	/** Pin walking speed and jump strength to zero. Transient modifiers, so they never get saved. */
	private static void pin(LivingEntity t) {
		AttributeInstance speed = t.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, -1.0,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		AttributeInstance jump = t.getAttribute(Attributes.JUMP_STRENGTH);
		if (jump != null) {
			jump.addOrUpdateTransientModifier(new AttributeModifier(JUMP_ID, -1.0,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void unpin(LivingEntity t, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance inst = t.getAttribute(attribute);
		if (inst != null) {
			inst.removeModifier(id);
		}
	}

	private static void release(Entry e) {
		LivingEntity t = e.entity;
		unpin(t, Attributes.MOVEMENT_SPEED, SPEED_ID);
		unpin(t, Attributes.JUMP_STRENGTH, JUMP_ID);
		if (t instanceof Mob mob) {
			mob.setNoAi(e.hadNoAi);
		}
		if (!t.isRemoved()) {
			if (t instanceof ServerPlayer p && ServerPlayNetworking.canSend(p, StunS2C.TYPE)) {
				ServerPlayNetworking.send(p, new StunS2C(0, p.getUUID(), p.getUUID()));
			}
			if (t.isAlive() && t.level() instanceof ServerLevel level) {
				Vec3 head = t.position().add(0, t.getBbHeight() + 0.2, 0);
				BeteFx.puff(level, head, BeteFx.LIGHT, 1.4f, 14, 0.3, 0.05);
			}
		}
	}

	// ---------------------------------------------------------------- ticking

	public static void tick() {
		if (ACTIVE.isEmpty()) {
			return;
		}
		Iterator<Entry> it = ACTIVE.values().iterator();
		while (it.hasNext()) {
			Entry e = it.next();
			LivingEntity t = e.entity;
			if (t.isRemoved() || !t.isAlive() || t.level().getGameTime() >= e.endTick) {
				release(e);
				it.remove();
				continue;
			}
			e.age++;
			if (e.age % 20 == 0) {
				pin(t); // in case something stripped the modifiers
			}
			if (e.age % 3 == 0 && t.level() instanceof ServerLevel level) {
				// rotating pink halo above the head
				Vec3 head = t.position().add(0, t.getBbHeight() + 0.35, 0);
				BeteFx.ring(level, head, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 0.42, BeteFx.PINK, 0.8f, 8, e.age * 0.35);
			}
		}
	}

	/** Called when the server is stopping so mobs are not saved with their AI switched off. */
	public static void releaseAll() {
		for (Entry e : ACTIVE.values()) {
			unpin(e.entity, Attributes.MOVEMENT_SPEED, SPEED_ID);
			unpin(e.entity, Attributes.JUMP_STRENGTH, JUMP_ID);
			if (e.entity instanceof Mob mob) {
				mob.setNoAi(e.hadNoAi);
			}
		}
		ACTIVE.clear();
	}

	// ---------------------------------------------------------------- action blocking

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> releaseAll());

		// Server-side only; the client registers matching cancels (ClientStun) so nothing is predicted.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
				!level.isClientSide() && isStunned(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
				!level.isClientSide() && isStunned(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) ->
				!level.isClientSide() && isStunned(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) ->
				!level.isClientSide() && isStunned(player) ? InteractionResult.FAIL : InteractionResult.PASS);
	}
}
