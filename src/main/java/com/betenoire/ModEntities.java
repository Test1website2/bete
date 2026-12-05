package com.betenoire;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;

public final class ModEntities {
	private ModEntities() {}

	public static final ResourceKey<EntityType<?>> AKUMU_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, BeteNoireMod.id("akumu"));

	public static final EntityType<AkumuEntity> AKUMU = Registry.register(BuiltInRegistries.ENTITY_TYPE, AKUMU_KEY,
			EntityType.Builder.of(AkumuEntity::new, MobCategory.MISC)
					.sized(0.52f, 0.52f)
					.clientTrackingRange(10)
					.updateInterval(1) // position updates every tick so the blob glides instead of stepping
					.build(AKUMU_KEY));

	public static void init() {
		FabricDefaultAttributeRegistry.register(AKUMU, Monster.createMonsterAttributes());
	}
}
