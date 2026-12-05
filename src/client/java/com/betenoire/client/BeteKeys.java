package com.betenoire.client;

import java.util.Locale;

import org.lwjgl.glfw.GLFW;

import com.betenoire.Ability;
import com.betenoire.BeteNoireMod;
import com.betenoire.net.BeteActionC2S;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Key bindings. Defaults: Z X C V B for abilities 1, 2, 3, 5, 6, G to switch weapon and R to lock on.
 * Left click (the vanilla attack key) is forwarded to the server while Bete is active.
 * Everything is rebindable in Controls.
 */
public final class BeteKeys {
	private BeteKeys() {}

	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(BeteNoireMod.id("main"));
	public static final KeyMapping[] ABILITY_KEYS = new KeyMapping[Ability.values().length];
	public static KeyMapping weaponKey;
	public static KeyMapping lockKey;

	private static final int[] DEFAULTS = {
			GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B
	};

	public static void register() {
		for (Ability a : Ability.values()) {
			ABILITY_KEYS[a.ordinal()] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
					"key.betenoire.ability." + a.name().toLowerCase(Locale.ROOT),
					InputConstants.Type.KEYSYM,
					DEFAULTS[a.ordinal()],
					CATEGORY));
		}
		weaponKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.betenoire.weapon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
		lockKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.betenoire.lock", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
	}

	public static void tick(Minecraft mc) {
		boolean ready = mc.player != null && ClientBeteState.active && !ClientStun.active();

		for (Ability a : Ability.values()) {
			KeyMapping key = ABILITY_KEYS[a.ordinal()];
			while (key.consumeClick()) {
				if (ready) {
					ClientPlayNetworking.send(new BeteActionC2S(BeteActionC2S.ABILITY, a.ordinal()));
				}
			}
		}
		while (weaponKey.consumeClick()) {
			if (ready) {
				ClientPlayNetworking.send(new BeteActionC2S(BeteActionC2S.CYCLE_WEAPON, 0));
			}
		}

		while (lockKey.consumeClick()) {
			if (ready) {
				ClientPlayNetworking.send(new BeteActionC2S(BeteActionC2S.TOGGLE_LOCK, 0));
			}
		}

		// Holding left click keeps attacking; the server enforces the real attack speed.
		if (ready && mc.screen == null && mc.options.keyAttack.isDown()) {
			ClientPlayNetworking.send(new BeteActionC2S(BeteActionC2S.ATTACK, 0));
		}
	}

	/** Short label for the HUD, e.g. "Z". */
	public static String label(Ability a) {
		return ABILITY_KEYS[a.ordinal()].getTranslatedKeyMessage().getString();
	}
}
