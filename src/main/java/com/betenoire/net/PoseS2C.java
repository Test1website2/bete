package com.betenoire.net;

import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> everyone: entity entityId should hold pose (BetePose ordinal) for the next `ticks` ticks. */
public record PoseS2C(int entityId, int pose, int ticks) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<PoseS2C> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("pose"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PoseS2C> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PoseS2C::entityId,
			ByteBufCodecs.VAR_INT, PoseS2C::pose,
			ByteBufCodecs.VAR_INT, PoseS2C::ticks,
			PoseS2C::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
