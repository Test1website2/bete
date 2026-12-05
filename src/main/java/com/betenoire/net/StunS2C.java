package com.betenoire.net;

import java.util.UUID;

import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> victim: start (durationTicks > 0) or end (0) of the Mnemophobia hallucination.
 * hallucinatedAs = the random online player Bete appears as; bete = the caster. The skin swap that uses
 * these two UUIDs arrives with the model step; for now the client only draws the pink overlay.
 */
public record StunS2C(int durationTicks, UUID hallucinatedAs, UUID bete) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<StunS2C> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("stun"));

	public static final StreamCodec<RegistryFriendlyByteBuf, StunS2C> CODEC =
			StreamCodec.ofMember(StunS2C::write, StunS2C::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(durationTicks);
		buf.writeUUID(hallucinatedAs);
		buf.writeUUID(bete);
	}

	private static StunS2C read(RegistryFriendlyByteBuf buf) {
		return new StunS2C(buf.readVarInt(), buf.readUUID(), buf.readUUID());
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
