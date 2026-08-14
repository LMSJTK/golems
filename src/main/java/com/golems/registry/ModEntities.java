package com.golems.registry;

import com.golems.GolemsMod;
import com.golems.entity.AbstractGolemEntity;
import com.golems.entity.DiamondGolemEntity;
import com.golems.entity.EmeraldGolemEntity;
import com.golems.entity.GoldenGolemEntity;
import com.golems.entity.LapisGolemEntity;
import com.golems.entity.ObsidianGolemEntity;
import com.golems.entity.WoodenGolemEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Every golem type in the mod.
 *
 * <p>Adding a new one is three lines: a constant here, an attribute line in
 * {@link #register()}, and a renderer in {@code GolemsClient}.
 */
public final class ModEntities {
	/** Iron golem hitbox, so the shared model and pathfinding behave the same. */
	private static final float WIDTH = 1.4F;
	private static final float HEIGHT = 2.7F;
	private static final float EYE_HEIGHT = 2.3F;

	private static final List<EntityType<? extends AbstractGolemEntity>> ALL = new ArrayList<>();

	public static final EntityType<WoodenGolemEntity> WOODEN_GOLEM =
			register("wooden_golem", WoodenGolemEntity::new);

	public static final EntityType<EmeraldGolemEntity> EMERALD_GOLEM =
			register("emerald_golem", EmeraldGolemEntity::new);

	public static final EntityType<ObsidianGolemEntity> OBSIDIAN_GOLEM =
			register("obsidian_golem", ObsidianGolemEntity::new, builder -> builder.makeFireImmune());

	public static final EntityType<GoldenGolemEntity> GOLDEN_GOLEM =
			register("golden_golem", GoldenGolemEntity::new);

	public static final EntityType<DiamondGolemEntity> DIAMOND_GOLEM =
			register("diamond_golem", DiamondGolemEntity::new);

	public static final EntityType<LapisGolemEntity> LAPIS_GOLEM =
			register("lapis_golem", LapisGolemEntity::new);

	private ModEntities() {
	}

	private static <T extends AbstractGolemEntity> EntityType<T> register(
			String name, EntityType.EntityFactory<T> factory) {
		return register(name, factory, UnaryOperator.identity());
	}

	private static <T extends AbstractGolemEntity> EntityType<T> register(
			String name, EntityType.EntityFactory<T> factory, UnaryOperator<EntityType.Builder<T>> customizer) {
		RegistryKey<EntityType<?>> key =
				RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(GolemsMod.MOD_ID, name));

		EntityType.Builder<T> builder = EntityType.Builder.create(factory, SpawnGroup.MISC)
				.dimensions(WIDTH, HEIGHT)
				.eyeHeight(EYE_HEIGHT)
				.maxTrackingRange(10);

		EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, key, customizer.apply(builder).build(key));
		ALL.add(type);
		return type;
	}

	/** Registers attributes. Touching this class is what performs the registry writes above. */
	public static void register() {
		FabricDefaultAttributeRegistry.register(WOODEN_GOLEM, WoodenGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(EMERALD_GOLEM, EmeraldGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(OBSIDIAN_GOLEM, ObsidianGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GOLDEN_GOLEM, GoldenGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(DIAMOND_GOLEM, DiamondGolemEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(LAPIS_GOLEM, LapisGolemEntity.createAttributes());
	}

	public static List<EntityType<? extends AbstractGolemEntity>> all() {
		return Collections.unmodifiableList(ALL);
	}
}
