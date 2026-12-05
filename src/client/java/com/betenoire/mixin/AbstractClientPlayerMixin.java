package com.betenoire.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.betenoire.client.BeteSkins;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

/** Swaps the skin returned by AbstractClientPlayer.getSkin() for Bete players (and for the hallucination). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void betenoire$overrideSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin replacement = BeteSkins.replacement(((AbstractClientPlayer) (Object) this).getUUID(), cir.getReturnValue());
		if (replacement != null) {
			cir.setReturnValue(replacement);
		}
	}
}
