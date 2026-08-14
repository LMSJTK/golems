package com.golems.client;

import com.golems.GolemsMod;
import com.golems.entity.AbstractGolemEntity;
import com.golems.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Identifier;

public class GolemsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		registerRenderer(ModEntities.WOODEN_GOLEM, "wooden_golem");
		registerRenderer(ModEntities.EMERALD_GOLEM, "emerald_golem");
		registerRenderer(ModEntities.OBSIDIAN_GOLEM, "obsidian_golem");
		registerRenderer(ModEntities.GOLDEN_GOLEM, "golden_golem");
		registerRenderer(ModEntities.DIAMOND_GOLEM, "diamond_golem");
		registerRenderer(ModEntities.LAPIS_GOLEM, "lapis_golem");
	}

	private static <T extends AbstractGolemEntity> void registerRenderer(EntityType<T> type, String name) {
		Identifier texture = Identifier.of(GolemsMod.MOD_ID, "textures/entity/" + name + ".png");
		EntityRendererRegistry.register(type, context -> new GolemEntityRenderer<>(context, texture));
	}
}
