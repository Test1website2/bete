package com.betenoire.net;

import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> nearby clients: a Negative Dome has appeared (the client uses it for the inside-the-dome screen effect). */
public record DomeS2C(double x, double y, double z, float radius, int durationTicks, int expandTicks)
		implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<DomeS2C> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("dome"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DomeS2C> CODEC =
			StreamCodec.ofMember(DomeS2C::write, DomeS2C::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeDouble(x);
		buf.writeDouble(y);
		buf.writeDouble(z);
		buf.writeFloat(radius);
		buf.writeVarInt(durationTicks);
		buf.writeVarInt(expandTicks);
	}

	private static DomeS2C read(RegistryFriendlyByteBuf buf) {
		return new DomeS2C(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
				buf.readVarInt(), buf.readVarInt());
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
