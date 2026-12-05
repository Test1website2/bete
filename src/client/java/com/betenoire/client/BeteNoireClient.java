package com.betenoire.client;

import com.betenoire.BeteNoireMod;
import com.betenoire.ModEntities;
import com.betenoire.net.BeteSyncS2C;
import com.betenoire.net.DomeS2C;
import com.betenoire.net.LookS2C;
import com.betenoire.net.PoseS2C;
import com.betenoire.net.StunS2C;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class BeteNoireClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BeteKeys.register();
		EntityRendererRegistry.register(ModEntities.AKUMU, AkumuRenderer::new);
		BeteHud.register();
		StunOverlay.register();
		DomeOverlay.register();

		ClientPlayNetworking.registerGlobalReceiver(BeteSyncS2C.TYPE,
				(payload, context) -> ClientBeteState.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(StunS2C.TYPE,
				(payload, context) -> ClientStun.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(DomeS2C.TYPE,
				(payload, context) -> ClientDomes.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(LookS2C.TYPE,
				(payload, context) -> ClientLooks.apply(payload));
		ClientPlayNetworking.registerGlobalReceiver(PoseS2C.TYPE,
				(payload, context) -> ClientPoses.apply(payload));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			ClientBeteState.clientTick();
			ClientDomes.clientTick(mc);
			ClientPoses.clientTick();
			BeteKeys.tick(mc);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			ClientBeteState.reset();
			ClientStun.reset();
			ClientDomes.reset();
			ClientLooks.reset();
			ClientPoses.reset();
		});

		// While Bete, the vanilla attack on a mob/player is cancelled here so only our own attack packet is used.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (level.isClientSide() && (ClientStun.active()
					|| (ClientBeteState.active && entity instanceof LivingEntity))) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});

		// While stunned (Mnemophobia) nothing can be attacked, mined, placed or used. The server enforces it too.
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
				level.isClientSide() && ClientStun.active() ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) ->
				level.isClientSide() && ClientStun.active() ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) ->
				level.isClientSide() && ClientStun.active() ? InteractionResult.FAIL : InteractionResult.PASS);

		BeteNoireMod.LOGGER.info("Bete Noire client ready.");
	}
}
