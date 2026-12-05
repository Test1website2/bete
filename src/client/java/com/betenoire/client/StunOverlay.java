package com.betenoire.client;

import java.util.Random;

import com.betenoire.BeteNoireMod;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The Mnemophobia hallucination as a screen overlay: a pulsing pink wash, a deep magenta vignette, a few
 * "glitch" scan bars, and a thin timer. Fades in and out. (A shader would be needed for a true background
 * recolour; this is the no-shader approximation.)
 */
public final class StunOverlay {
	private StunOverlay() {}

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, BeteNoireMod.id("stun_overlay"), StunOverlay::render);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		if (!ClientStun.active()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		int w = g.guiWidth();
		int h = g.guiHeight();
		float total = Math.max(1, ClientStun.totalTicks);
		float remaining = ClientStun.remaining();
		float fade = Math.min(Mth.clamp((total - remaining) / 10f, 0f, 1f), Mth.clamp(remaining / 12f, 0f, 1f));
		double pulse = 0.5 + 0.5 * Math.sin(ClientBeteState.tick * 0.25);

		// pink wash
		int wash = (int) (fade * (0x30 + 0x18 * pulse));
		g.fill(0, 0, w, h, (wash << 24) | 0xFF69BE);

		// vignette: ten nested frames, strongest at the very edge
		int step = Math.max(2, Math.min(w, h) / 40);
		for (int i = 0; i < 10; i++) {
			int a = (int) (fade * 0x78 * (1 - i / 10f));
			int c = (a << 24) | 0xB0206F;
			int o = i * step;
			g.fill(o, o, w - o, o + step, c);                       // top
			g.fill(o, h - o - step, w - o, h - o, c);               // bottom
			g.fill(o, o + step, o + step, h - o - step, c);         // left
			g.fill(w - o - step, o + step, w - o, h - o - step, c); // right
		}

		// glitch bars that jump every few ticks
		Random rng = new Random(ClientBeteState.tick / 3);
		for (int k = 0; k < 4; k++) {
			int y = rng.nextInt(h);
			int thick = 1 + rng.nextInt(3);
			int x0 = rng.nextInt(w / 2);
			int x1 = x0 + w / 4 + rng.nextInt(w / 2);
			int a = (int) (fade * 0x44);
			g.fill(x0, y, Math.min(w, x1), y + thick, (a << 24) | (k % 2 == 0 ? 0xFFD0EB : 0xA046D7));
		}

		// timer
		int bw = 90;
		int bx = (w - bw) / 2;
		int by = 16;
		g.fill(bx - 1, by - 1, bx + bw + 1, by + 4, 0xFF000000);
		g.fill(bx, by, bx + bw, by + 3, 0xFF22102B);
		g.fill(bx, by, bx + Math.round(bw * remaining / total), by + 3, 0xFFFF59B5);
		String label = "MNEMOPHOBIA";
		g.drawString(mc.font, label, (w - mc.font.width(label)) / 2, by + 6, 0xFFFFD0EC, true);
	}
}
