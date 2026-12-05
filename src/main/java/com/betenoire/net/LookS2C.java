package com.betenoire.net;

import java.util.UUID;

import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> everyone: what a player should look like. active=false means "back to their normal skin";
 * hair is 0..6 (souls) or 7 (completely pink: Rhabdophobia / close to death) and picks the skin variant.
 */
public record LookS2C(UUID player, boolean active, int hair) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<LookS2C> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("look"));

	public static final StreamCodec<RegistryFriendlyByteBuf, LookS2C> CODEC =
			StreamCodec.ofMember(LookS2C::write, LookS2C::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeUUID(player);
		buf.writeBoolean(active);
		buf.writeVarInt(hair);
	}

	private static LookS2C read(RegistryFriendlyByteBuf buf) {
		return new LookS2C(buf.readUUID(), buf.readBoolean(), buf.readVarInt());
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
