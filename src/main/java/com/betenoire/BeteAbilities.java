package com.betenoire;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Entry point for casting. Validates (active, busy, cooldown, mana), runs the ability and then pays for it.
 * An ability that returns false from its cast (no valid target etc.) costs nothing and starts no cooldown.
 */
public final class BeteAbilities {
	private BeteAbilities() {}

	public static void tryCast(ServerPlayer player, Ability ability) {
		BeteData d = BeteManager.get(player);
		if (!d.active || !player.isAlive()) {
			return;
		}
		ServerLevel level = (ServerLevel) player.level();
		long now = level.getGameTime();

		if (d.isBusy(now) || Stun.isStunned(player)) {
			return; // already mid-ability, or lost in a hallucination
		}
		if (d.onCooldown(ability, now)) {
			int secs = (d.cooldownRemaining(ability, now) + 19) / 20;
			player.displayClientMessage(Component.literal(ability.title + " is recharging (" + secs + "s)")
					.withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (d.mana < ability.manaCost) {
			player.displayClientMessage(Component.literal("Not enough mana for " + ability.title)
					.withStyle(ChatFormatting.DARK_PURPLE), true);
			return;
		}

		if (!execute(player, d, ability)) {
			return;
		}
		d.mana -= ability.manaCost;
		d.regenTimer = 0;
		d.startCooldown(ability, now, ability.cooldownTicks(d.souls));
	}

	/** @return true if the ability actually started. */
	private static boolean execute(ServerPlayer player, BeteData d, Ability ability) {
		return switch (ability) {
			case KLEPTOPHOBIA -> Kleptophobia.cast(player, d);
			case MNEMOPHOBIA -> Mnemophobia.cast(player, d);
			case BASOPHOBIA -> Basophobia.cast(player, d);
			case AICOPHOBIA -> Aicophobia.cast(player, d);
			case RHABDOPHOBIA -> Rhabdophobia.cast(player, d);
		};
	}
}
