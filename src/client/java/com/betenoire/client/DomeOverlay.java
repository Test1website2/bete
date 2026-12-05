package com.betenoire.client;

import java.util.Random;

import com.betenoire.BeteNoireMod;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Screen treatment for anyone standing inside a Negative Dome: a bright washed-out "negative" look with a heavy
 * dark vignette, scan lines and black/white glitch bars. This is the shader-free fallback. For true colour
 * inversion see experimental/NegativeInversion.java.txt, which switches the white wash off automatically.
 */
public final class DomeOverlay {
	private DomeOverlay() {}

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, BeteNoireMod.id("dome_overlay"), DomeOverlay::render);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		float fade = ClientDomes.fade;
		if (fade <= 0.02f) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();

		if (!ClientDomes.realInversion) {
			g.fill(0, 0, w, h, ((int) (fade * 0x50) << 24) | 0xFFFFFF); // washed-out negative
		}

		// dark vignette, strongest at the very edge
		int step = Math.max(2, Math.min(w, h) / 36);
		for (int i = 0; i < 8; i++) {
			int a = (int) (fade * 0x90 * (1 - i / 8f));
			int c = (a << 24) | 0x0A0810;
			int o = i * step;
			g.fill(o, o, w - o, o + step, c);
			g.fill(o, h - o - step, w - o, h - o, c);
			g.fill(o, o + step, o + step, h - o - step, c);
			g.fill(w - o - step, o + step, w - o, h - o - step, c);
		}

		// faint scan lines
		int lineA = (int) (fade * 0x28);
		for (int y = 0; y < h; y += 6) {
			g.fill(0, y, w, y + 1, (lineA << 24) | 0x000000);
		}

		// glitch bars, alternating white and black
		Random rng = new Random(ClientBeteState.tick / 2);
		for (int k = 0; k < 5; k++) {
			int y = rng.nextInt(h);
			int thick = 1 + rng.nextInt(3);
			int x0 = rng.nextInt(w / 2);
			int x1 = Math.min(w, x0 + w / 5 + rng.nextInt(w / 2));
			int a = (int) (fade * 0x55);
			g.fill(x0, y, x1, y + thick, (a << 24) | (k % 2 == 0 ? 0xFFFFFF : 0x000000));
		}
	}
}
