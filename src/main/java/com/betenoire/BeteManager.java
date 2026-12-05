package com.betenoire;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.betenoire.net.BeteNet;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Owns all Bete Noire player state and the per-tick passive logic (mana, block bar, regeneration, HUD sync). */
public final class BeteManager {
	private BeteManager() {}

	private static final Map<UUID, BeteData> DATA = new HashMap<>();

	private static final Identifier SOUL_HP_MODIFIER = BeteNoireMod.id("soul_health");
	private static final Identifier SOUL_ARMOR_MODIFIER = BeteNoireMod.id("soul_defense");

	// ---------------------------------------------------------------- access

	public static BeteData get(Player player) {
		return DATA.computeIfAbsent(player.getUUID(), id -> new BeteData());
	}

	/** State if the player has any, without creating it. */
	public static BeteData peek(Player player) {
		return DATA.get(player.getUUID());
	}

	public static boolean isBete(Player player) {
		BeteData d = DATA.get(player.getUUID());
		return d != null && d.active;
	}

	/** Damage multiplier from stolen souls ("+5 Attack" per soul). */
	public static float damageMultiplier(Player player) {
		BeteData d = DATA.get(player.getUUID());
		return d == null ? 1f : 1f + BeteBalance.SOUL_DAMAGE_BONUS * d.souls;
	}

	// ---------------------------------------------------------------- state changes

	public static void setActive(ServerPlayer player, boolean on) {
		BeteData d = get(player);
		if (d.active == on) {
			return;
		}
		if (!on) {
			BeteTasks.cancel(player);
		}
		d.active = on;
		d.mana = BeteBalance.MAX_MANA;
		d.block = BeteBalance.BLOCK_MAX;
		d.blockDelay = 0;
		d.regenTimer = 0;
		d.combo = 0;
		d.busy = false;
		d.busyUntil = 0;
		d.lockTarget = null;
		d.noFallUntil = 0;
		d.resetCooldowns();
		applyStats(player, d);

		ServerLevel level = (ServerLevel) player.level();
		if (on) {
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0, player.getZ(),
					80, 0.4, 0.9, 0.4, 0.15);
			level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1.0, player.getZ(),
					40, 0.5, 0.9, 0.5, 0.05);
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.5f);
			player.displayClientMessage(
					Component.literal("Bete Noire has awakened...").withStyle(ChatFormatting.LIGHT_PURPLE), true);
		} else {
			player.displayClientMessage(
					Component.literal("Bete Noire fades away.").withStyle(ChatFormatting.GRAY), true);
			AkumuManager.remove(player.getUUID());
		}
		syncLook(player, d);
		BeteNet.sync(player, d);
	}

	public static void setSouls(ServerPlayer player, int souls) {
		BeteData d = get(player);
		int old = d.souls;
		d.souls = Math.max(0, Math.min(BeteBalance.MAX_SOULS, souls));
		applyStats(player, d);
		if (d.active && d.souls > old) {
			player.heal(BeteBalance.SOUL_MAX_HP * (d.souls - old));
		}
		syncLook(player, d);
		BeteNet.sync(player, d);
	}

	/** Skin variant for her hair: souls 0..6, or 7 (completely pink) for Rhabdophobia / near death. */
	private static int hairLevel(ServerPlayer p, BeteData d) {
		long now = p.level().getGameTime();
		boolean full = now < d.hairFullUntil || p.getHealth() <= p.getMaxHealth() * 0.3f;
		return full ? 7 : Math.min(BeteBalance.MAX_SOULS, d.souls);
	}

	/** Broadcast a skin change to every client, but only when it actually changed. */
	static void syncLook(ServerPlayer p, BeteData d) {
		int want = d.active ? hairLevel(p, d) : -1;
		if (want == d.lookHair) {
			return;
		}
		d.lookHair = want;
		BeteNet.broadcastLook(((ServerLevel) p.level()).getServer(), p.getUUID(), want >= 0, Math.max(0, want));
	}

	/** Re-applies the soul bonuses (+max HP, +defense) as transient attribute modifiers. Idempotent. */
	public static void applyStats(ServerPlayer player, BeteData d) {
		AttributeInstance hp = player.getAttribute(Attributes.MAX_HEALTH);
		AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
		boolean bonus = d.active && d.souls > 0;

		if (bonus) {
			if (hp != null) {
				hp.addOrUpdateTransientModifier(new AttributeModifier(SOUL_HP_MODIFIER,
						BeteBalance.SOUL_MAX_HP * d.souls, AttributeModifier.Operation.ADD_VALUE));
			}
			if (armor != null) {
				armor.addOrUpdateTransientModifier(new AttributeModifier(SOUL_ARMOR_MODIFIER,
						BeteBalance.SOUL_ARMOR * d.souls, AttributeModifier.Operation.ADD_VALUE));
			}
		} else {
			if (hp != null) {
				hp.removeModifier(SOUL_HP_MODIFIER);
			}
			if (armor != null) {
				armor.removeModifier(SOUL_ARMOR_MODIFIER);
			}
		}
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	// ---------------------------------------------------------------- events + ticking

	public static void init() {
		AkumuManager.init();
		AkumuBlock.init();
		NegativeDome.init(); // must come after AkumuBlock so blocks cancel before damage is doubled
		Stun.init();
		ServerTickEvents.END_SERVER_TICK.register(BeteManager::tick);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Stun.tick();
			BeteTasks.tick();
			BeteProjectiles.tick();
		});

		// Bete's attacks come from our own left-click packet, so cancel the vanilla hit (server side).
		// The client registers the matching cancel so the vanilla attack packet is never sent.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (!level.isClientSide() && entity instanceof LivingEntity && isBete(player)) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		// Transient attribute modifiers are lost on relog / respawn, so re-apply them. Also refresh the HUD.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer p = handler.getPlayer();
			BeteData d = DATA.get(p.getUUID());
			// show the newcomer every Bete that is already out
			for (Map.Entry<UUID, BeteData> e : DATA.entrySet()) {
				if (e.getValue().active && e.getValue().lookHair >= 0) {
					BeteNet.sendLook(p, e.getKey(), true, e.getValue().lookHair);
				}
			}
			if (d != null && d.active) {
				applyStats(p, d);
				d.lookHair = -2; // force a rebroadcast so everyone sees her again
				syncLook(p, d);
				BeteNet.sync(p, d);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				AkumuManager.remove(handler.getPlayer().getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			BeteData d = DATA.get(newPlayer.getUUID());
			if (d != null && d.active) {
				applyStats(newPlayer, d);
				d.dirty = true;
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DATA.clear();
			BeteProjectiles.clear();
			BeteTasks.clear();
			NegativeDome.clear();
			AkumuManager.clear();
		});
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			BeteData d = DATA.get(p.getUUID());
			if (d == null || !d.active) {
				continue;
			}
			if (!p.isAlive()) {
				AkumuManager.remove(p.getUUID());
				continue;
			}
			tickPlayer(p, d);
		}
	}

	private static void tickPlayer(ServerPlayer p, BeteData d) {
		// Mana regeneration
		if (d.mana < BeteBalance.MAX_MANA) {
			d.mana = Math.min(BeteBalance.MAX_MANA, d.mana + BeteBalance.MANA_REGEN_PER_TICK);
		}

		// Akumu block bar: waits for its delay, then refills
		if (d.blockDelay > 0) {
			d.blockDelay--;
		} else if (d.block < BeteBalance.BLOCK_MAX) {
			d.block = Math.min(BeteBalance.BLOCK_MAX, d.block + BeteBalance.BLOCK_REGEN_PER_TICK);
		}

		// Passive: regenerate ~1 HP per second while mana >= 95%
		if (d.manaFraction() >= BeteBalance.REGEN_MANA_THRESHOLD && p.getHealth() < p.getMaxHealth()) {
			if (++d.regenTimer >= 20) {
				d.regenTimer = 0;
				p.heal(BeteBalance.REGEN_HP_PER_SECOND);
			}
		} else {
			d.regenTimer = 0;
		}

		// Lock-on upkeep, and no fall damage while Basophobia's leap is in progress
		BeteLock.tick(p, d);
		if (p.level().getGameTime() < d.noFallUntil) {
			p.resetFallDistance();
		}

		// Safety net in case attribute modifiers were dropped
		if (p.tickCount % 100 == 0) {
			applyStats(p, d);
		}

		// Faint ambient aura
		if (p.tickCount % 5 == 0) {
			((ServerLevel) p.level()).sendParticles(ParticleTypes.WITCH,
					p.getX(), p.getY() + 0.1, p.getZ(), 1, 0.3, 0.05, 0.3, 0.01);
		}

		// Akumu follows her; her hair tracks her souls / Rhabdophobia / how close to death she is
		AkumuManager.tick(p, d);
		syncLook(p, d);

		// HUD sync: immediately when something discrete changed, otherwise 4x per second for the bars
		if (d.dirty || p.tickCount % 5 == 0) {
			BeteNet.sync(p, d);
		}
	}
}
