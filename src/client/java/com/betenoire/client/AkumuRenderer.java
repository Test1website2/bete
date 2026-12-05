package com.betenoire.client;

import com.betenoire.BeteNoireMod;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;

/**
 * Akumu is drawn by the vanilla slime renderer and model (inner body, eyes, mouth and translucent shell)
 * with a pink texture: hot-pink body, black eyes with light-pink pupils and a wide jagged grin.
 *
 * If Akumu ever shows a GREEN shell, the shell layer is using the hard-coded slime texture. Fix: add
 * "this.layers.clear();" to this constructor to drop the shell (you keep the pink body and face).
 */
public class AkumuRenderer extends SlimeRenderer {
	public static final Identifier TEXTURE = BeteNoireMod.id("textures/entity/akumu.png");

	public AkumuRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public Identifier getTextureLocation(SlimeRenderState state) {
		return TEXTURE;
	}
}
