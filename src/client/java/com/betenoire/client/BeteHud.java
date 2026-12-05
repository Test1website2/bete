package com.betenoire.client;

import java.util.Locale;

import com.betenoire.Ability;
import com.betenoire.BeteBalance;
import com.betenoire.BeteNoireMod;
import com.betenoire.Weapon;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Bottom-right panel: soul hearts, mana bar, Akumu block bar and the five ability icons.
 * All layout numbers are constants at the top so the panel is easy to move or resize.
 */
public final class BeteHud {
	private BeteHud() {}

	private static final int ICON = 24;
	private static final int GAP = 2;
	private static final int STEP = ICON + GAP;
	private static final int MARGIN_RIGHT = 8;
	private static final int ICON_BOTTOM_OFFSET = 54; // distance from the screen bottom to the icon row's top

	private static final Identifier[] ICONS = new Identifier[Ability.values().length];
	private static final Identifier[] WEAPON_ICONS = new Identifier[Weapon.values().length];
	private static final Identifier SOUL_FULL = BeteNoireMod.id("textures/gui/soul_full.png");
	private static final Identifier SOUL_EMPTY = BeteNoireMod.id("textures/gui/soul_empty.png");

	static {
		for (Ability a : Ability.values()) {
			ICONS[a.ordinal()] = BeteNoireMod.id("textures/gui/ability/" + a.name().toLowerCase(Locale.ROOT) + ".png");
		}
		for (Weapon w : Weapon.values()) {
			WEAPON_ICONS[w.ordinal()] = BeteNoireMod.id("textures/gui/weapon_" + w.name().toLowerCase(Locale.ROOT) + ".png");
		}
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, BeteNoireMod.id("bete_hud"), BeteHud::render);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !ClientBeteState.active) {
			return;
		}

		Ability[] abilities = Ability.values();
		int panelW = abilities.length * STEP - GAP;
		int x0 = g.guiWidth() - panelW - MARGIN_RIGHT;
		int iconY = g.guiHeight() - ICON_BOTTOM_OFFSET;
		int blockY = iconY - 7;
		int manaY = blockY - 6;
		int soulsY = manaY - 11;

		// --- souls (6 hearts)
		for (int i = 0; i < BeteBalance.MAX_SOULS; i++) {
			Identifier tex = i < ClientBeteState.souls ? SOUL_FULL : SOUL_EMPTY;
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x0 + i * 9, soulsY, 0f, 0f, 8, 8, 8, 8);
		}

		// --- lock-on readout above the panel
		if (ClientBeteState.lockId >= 0 && mc.level != null) {
			Entity locked = mc.level.getEntity(ClientBeteState.lockId);
			if (locked != null) {
				String text = "LOCK: " + locked.getName().getString()
						+ String.format(Locale.ROOT, "  %.1fm", mc.player.distanceTo(locked));
				g.drawString(mc.font, text, x0 + panelW - mc.font.width(text), soulsY - 22, 0xFFFF59B5, true);
			}
		}

		// --- current weapon (icon + name) at the right end of the souls row
		Weapon weapon = Weapon.byOrdinal(ClientBeteState.weapon);
		int wx = x0 + panelW - 16;
		g.blit(RenderPipelines.GUI_TEXTURED, WEAPON_ICONS[weapon.ordinal()], wx, soulsY - 8, 0f, 0f, 16, 16, 16, 16);
		g.drawString(mc.font, weapon.shortName, wx - 3 - mc.font.width(weapon.shortName), soulsY - 4, 0xFFFFD0EC, true);

		// --- mana bar, with a tick at the 95% line where passive regeneration starts
		bar(g, x0, manaY, panelW, 4, ClientBeteState.shownMana, 0xFF8E63FF, 0xFFC4A8FF);
		int mark = x0 + Math.round(panelW * BeteBalance.REGEN_MANA_THRESHOLD);
		g.fill(mark, manaY - 1, mark + 1, manaY + 5, 0xAAFFFFFF);

		// --- Akumu block bar (pink); red while Akumu is knocked out
		boolean broken = ClientBeteState.block <= 0.01f;
		bar(g, x0, blockY, panelW, 3, ClientBeteState.shownBlock,
				broken ? 0xFFFF3B5C : 0xFFFF59B5, broken ? 0xFFFF8A9E : 0xFFFFA6D8);

		// --- ability icons
		for (Ability a : abilities) {
			int ix = x0 + a.ordinal() * STEP;
			g.blit(RenderPipelines.GUI_TEXTURED, ICONS[a.ordinal()], ix, iconY, 0f, 0f, ICON, ICON, ICON, ICON);

			int rem = ClientBeteState.remaining(a);
			if (rem > 0) {
				int total = Math.max(1, a.cooldownTicks(ClientBeteState.souls));
				float frac = Mth.clamp(rem / (float) total, 0f, 1f);
				g.fill(ix + 1, iconY + 1, ix + ICON - 1, iconY + 1 + Math.round((ICON - 2) * frac), 0xB0100612);
				String s = rem >= 20 ? String.valueOf((rem + 19) / 20) : String.format(Locale.ROOT, "%.1f", rem / 20f);
				g.drawString(mc.font, s, ix + ICON / 2 - mc.font.width(s) / 2, iconY + 8, 0xFFFFFFFF, true);
			} else if (ClientBeteState.mana * BeteBalance.MAX_MANA < a.manaCost) {
				g.fill(ix + 1, iconY + 1, ix + ICON - 1, iconY + ICON - 1, 0x80300040); // not enough mana
			}

			String key = BeteKeys.label(a);
			g.drawString(mc.font, key, ix + 3, iconY + ICON - 10, 0xFFFFD0EC, true);
		}
	}

	private static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int fill, int highlight) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
		g.fill(x, y, x + w, y + h, 0xFF22102B);
		int fw = Math.round(w * Mth.clamp(frac, 0f, 1f));
		if (fw > 0) {
			g.fill(x, y, x + fw, y + h, fill);
			g.fill(x, y, x + fw, y + 1, highlight);
		}
	}
}
