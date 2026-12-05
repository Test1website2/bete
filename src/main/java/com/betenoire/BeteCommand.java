package com.betenoire;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /bete              toggle Bete Noire on yourself
 * /bete on | off     explicit set
 * /bete souls <0-6>  set stolen souls (testing)
 * /bete status       show current state
 */
public final class BeteCommand {
	private BeteCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("bete")
				.executes(ctx -> toggle(ctx.getSource()))
				.then(Commands.literal("on").executes(ctx -> set(ctx.getSource(), true)))
				.then(Commands.literal("off").executes(ctx -> set(ctx.getSource(), false)))
				.then(Commands.literal("souls")
						.then(Commands.argument("count", IntegerArgumentType.integer(0, BeteBalance.MAX_SOULS))
								.executes(ctx -> souls(ctx.getSource(),
										IntegerArgumentType.getInteger(ctx, "count")))))
				.then(Commands.literal("status").executes(ctx -> status(ctx.getSource()))));
	}

	/** @return the player, or null (after telling them off) if the server's allow-list excludes them. */
	private static ServerPlayer allowedPlayer(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		if (!BeteBalance.mayUse(p.getName().getString())) {
			src.sendFailure(Component.literal("You are not allowed to use Bete Noire on this server."));
			return null;
		}
		return p;
	}

	private static int toggle(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = allowedPlayer(src);
		if (p == null) {
			return 0;
		}
		BeteManager.setActive(p, !BeteManager.get(p).active);
		return 1;
	}

	private static int set(CommandSourceStack src, boolean on) throws CommandSyntaxException {
		ServerPlayer p = allowedPlayer(src);
		if (p == null) {
			return 0;
		}
		BeteManager.setActive(p, on);
		return 1;
	}

	private static int souls(CommandSourceStack src, int count) throws CommandSyntaxException {
		ServerPlayer p = allowedPlayer(src);
		if (p == null) {
			return 0;
		}
		BeteManager.setSouls(p, count);
		src.sendSuccess(() -> Component.literal("Souls set to " + count + "/" + BeteBalance.MAX_SOULS)
				.withStyle(ChatFormatting.LIGHT_PURPLE), false);
		return count;
	}

	private static int status(CommandSourceStack src) throws CommandSyntaxException {
		ServerPlayer p = src.getPlayerOrException();
		BeteData d = BeteManager.get(p);
		String msg = String.format("Bete: %s | souls %d/%d | mana %.0f/%.0f | HP %.1f/%.1f",
				d.active ? "ACTIVE" : "off", d.souls, BeteBalance.MAX_SOULS,
				d.mana, BeteBalance.MAX_MANA, p.getHealth(), p.getMaxHealth());
		src.sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		return 1;
	}
}
