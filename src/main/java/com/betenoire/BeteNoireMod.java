package com.betenoire;

import com.betenoire.net.BeteNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BeteNoireMod implements ModInitializer {
	public static final String MOD_ID = "betenoire";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModEntities.init();
		BeteNet.init();
		BeteManager.init();
		CommandRegistrationCallback.EVENT.register(
				(dispatcher, registryAccess, environment) -> BeteCommand.register(dispatcher));
		LOGGER.info("Bete Noire loaded. Use /bete to awaken her.");
	}
}
