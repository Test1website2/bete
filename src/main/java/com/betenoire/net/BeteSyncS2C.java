package com.betenoire.net;

import com.betenoire.Ability;
import com.betenoire.BeteNoireMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: everything the HUD needs about the local player.
 * Mana and block are sent as per-mille (0..1000); cooldowns as remaining ticks per ability;
 * lockId is the entity id of the locked target, or -1.
 */
public record BeteSyncS2C(boolean active, int souls, int manaPermille, int blockPermille, int weapon, int lockId,
		int[] cooldownTicks) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<BeteSyncS2C> TYPE =
			new CustomPacketPayload.Type<>(BeteNoireMod.id("sync"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BeteSyncS2C> CODEC =
			StreamCodec.ofMember(BeteSyncS2C::write, BeteSyncS2C::read);

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeBoolean(active);
		buf.writeVarInt(souls);
		buf.writeVarInt(manaPermille);
		buf.writeVarInt(blockPermille);
		buf.writeVarInt(weapon);
		buf.writeVarInt(lockId + 1); // shifted so -1 stays small and non-negative
		for (int i = 0; i < Ability.values().length; i++) {
			buf.writeVarInt(cooldownTicks[i]);
		}
	}

	private static BeteSyncS2C read(RegistryFriendlyByteBuf buf) {
		boolean active = buf.readBoolean();
		int souls = buf.readVarInt();
		int mana = buf.readVarInt();
		int block = buf.readVarInt();
		int weapon = buf.readVarInt();
		int lockId = buf.readVarInt() - 1;
		int[] cds = new int[Ability.values().length];
		for (int i = 0; i < cds.length; i++) {
			cds[i] = buf.readVarInt();
		}
		return new BeteSyncS2C(active, souls, mana, block, weapon, lockId, cds);
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
