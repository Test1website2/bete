package com.betenoire.net;

import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "the player pressed one of Bete's keys". One generic payload for every action. */
public record BeteActionC2S(int action, int arg) implements CustomPacketPayload {
	/** arg = Ability ordinal. */
	public static final int ABILITY = 0;
	public static final int CYCLE_WEAPON = 1;
	/** Lock onto the crosshair target, or release the current lock. */
	public static final int TOGGLE_LOCK = 2;
	/** Left click held / pressed: punch, throw the spear or swing the scythe depending on the weapon. */
	public static final int ATTACK = 3;

	public static final CustomPacketPayload.Type<BeteActionC2S> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BeteActionC2S> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BeteActionC2S::action,
			ByteBufCodecs.INT, BeteActionC2S::arg,
			BeteActionC2S::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
