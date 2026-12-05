package com.betenoire.client;

import java.util.UUID;

import com.betenoire.BeteNoireMod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Decides which skin a player is drawn with. Called from AbstractClientPlayerMixin every time the game asks for a
 * player's skin, so it covers third person, first-person arms, the tab list heads and everything else.
 *
 *  - A Bete Noire gets her own skin, with hair as pink as her souls / Rhabdophobia / health say.
 *  - Mnemophobia: while you are lost in the hallucination, the Bete who stared at you is drawn with the skin
 *    of a random other player on the server instead.
 */
public final class BeteSkins {
	private BeteSkins() {}

	private static final ClientAsset.ResourceTexture[] BODIES = new ClientAsset.ResourceTexture[8];

	private static ClientAsset.ResourceTexture body(int hair) {
		int i = Math.max(0, Math.min(7, hair));
		if (BODIES[i] == null) {
			BODIES[i] = new ClientAsset.ResourceTexture(
					BeteNoireMod.id("skin/bete_" + i),
					BeteNoireMod.id("textures/skin/bete_" + i + ".png"));
		}
		return BODIES[i];
	}

	/** @return the skin to use instead of original, or null to leave it alone. */
	public static PlayerSkin replacement(UUID player, PlayerSkin original) {
		if (original == null) {
			return null;
		}

		// Mnemophobia hallucination: Bete wears someone else's face
		if (ClientStun.active() && ClientStun.hallucinatedAs != null && player.equals(ClientStun.bete)) {
			ClientPacketListener connection = Minecraft.getInstance().getConnection();
			if (connection != null) {
				PlayerInfo info = connection.getPlayerInfo(ClientStun.hallucinatedAs);
				if (info != null) {
					return info.getSkin();
				}
			}
		}

		int hair = ClientLooks.hair(player);
		if (hair < 0) {
			return null;
		}
		// keep the player's own cape / elytra / arm model; only the body texture changes
		return new PlayerSkin(body(hair), original.cape(), original.elytra(), original.model(), original.secure());
	}
}
