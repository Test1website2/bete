package com.betenoire.net;

import com.betenoire.Ability;
import com.betenoire.BeteAbilities;
import com.betenoire.BeteData;
import com.betenoire.BetePose;
import com.betenoire.BeteLock;
import com.betenoire.BeteMelee;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Payload registration, server-side receivers and the HUD sync sender. */
public final class BeteNet {
	private BeteNet() {}

	public static void init() {
		PayloadTypeRegistry.playC2S().register(BeteActionC2S.TYPE, BeteActionC2S.CODEC);
		PayloadTypeRegistry.playS2C().register(BeteSyncS2C.TYPE, BeteSyncS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(StunS2C.TYPE, StunS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(DomeS2C.TYPE, DomeS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(LookS2C.TYPE, LookS2C.CODEC);
		PayloadTypeRegistry.playS2C().register(PoseS2C.TYPE, PoseS2C.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(BeteActionC2S.TYPE,
				(payload, context) -> handleAction(context.player(), payload));
	}

	private static void handleAction(ServerPlayer player, BeteActionC2S payload) {
		switch (payload.action()) {
			case BeteActionC2S.ABILITY -> {
				Ability[] all = Ability.values();
				int i = payload.arg();
				if (i >= 0 && i < all.length) {
					BeteAbilities.tryCast(player, all[i]);
				}
			}
			case BeteActionC2S.ATTACK -> BeteMelee.attack(player);
			case BeteActionC2S.CYCLE_WEAPON -> BeteMelee.cycleWeapon(player);
			case BeteActionC2S.TOGGLE_LOCK -> BeteLock.toggle(player);
			default -> {
			}
		}
	}

	/** Tell every client how a player should look (Bete skin variant, or back to normal). */
	public static void broadcastLook(MinecraftServer server, UUID who, boolean active, int hair) {
		LookS2C payload = new LookS2C(who, active, hair);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(p, LookS2C.TYPE)) {
				ServerPlayNetworking.send(p, payload);
			}
		}
	}

	/** Ask every client to show a pose on this player for `ticks` ticks (BetePose.NONE clears it). */
	public static void broadcastPose(ServerPlayer who, BetePose pose, int ticks) {
		MinecraftServer server = ((net.minecraft.server.level.ServerLevel) who.level()).getServer();
		PoseS2C payload = new PoseS2C(who.getId(), pose.ordinal(), ticks);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(p, PoseS2C.TYPE)) {
				ServerPlayNetworking.send(p, payload);
			}
		}
	}

	public static void sendLook(ServerPlayer to, UUID who, boolean active, int hair) {
		if (ServerPlayNetworking.canSend(to, LookS2C.TYPE)) {
			ServerPlayNetworking.send(to, new LookS2C(who, active, hair));
		}
	}

	/** Sends the HUD snapshot to the player. Clears the dirty flag. */
	public static void sync(ServerPlayer player, BeteData d) {
		d.dirty = false;
		if (!ServerPlayNetworking.canSend(player, BeteSyncS2C.TYPE)) {
			return;
		}
		long now = player.level().getGameTime();
		Ability[] all = Ability.values();
		int[] cooldowns = new int[all.length];
		for (int i = 0; i < all.length; i++) {
			cooldowns[i] = d.cooldownRemaining(all[i], now);
		}
		net.minecraft.world.entity.LivingEntity locked = BeteLock.get(player, d);
		ServerPlayNetworking.send(player, new BeteSyncS2C(
				d.active,
				d.souls,
				Math.round(d.manaFraction() * 1000f),
				Math.round(d.blockFraction() * 1000f),
				d.weapon.ordinal(),
				locked == null ? -1 : locked.getId(),
				cooldowns));
	}
}
