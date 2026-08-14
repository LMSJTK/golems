package com.golems.registry;

import com.golems.GolemsMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Spawn eggs and the creative tab they live in. */
public final class ModItems {
	private static final List<Item> SPAWN_EGGS = new ArrayList<>();

	public static final Item WOODEN_GOLEM_SPAWN_EGG =
			registerSpawnEgg("wooden_golem_spawn_egg", ModEntities.WOODEN_GOLEM);
	public static final Item EMERALD_GOLEM_SPAWN_EGG =
			registerSpawnEgg("emerald_golem_spawn_egg", ModEntities.EMERALD_GOLEM);
	public static final Item OBSIDIAN_GOLEM_SPAWN_EGG =
			registerSpawnEgg("obsidian_golem_spawn_egg", ModEntities.OBSIDIAN_GOLEM);
	public static final Item GOLDEN_GOLEM_SPAWN_EGG =
			registerSpawnEgg("golden_golem_spawn_egg", ModEntities.GOLDEN_GOLEM);
	public static final Item DIAMOND_GOLEM_SPAWN_EGG =
			registerSpawnEgg("diamond_golem_spawn_egg", ModEntities.DIAMOND_GOLEM);
	public static final Item LAPIS_GOLEM_SPAWN_EGG =
			registerSpawnEgg("lapis_golem_spawn_egg", ModEntities.LAPIS_GOLEM);

	public static final ItemGroup GOLEMS_GROUP = Registry.register(
			Registries.ITEM_GROUP,
			RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.of(GolemsMod.MOD_ID, "golems")),
			FabricItemGroup.builder()
					.icon(() -> new ItemStack(WOODEN_GOLEM_SPAWN_EGG))
					.displayName(Text.translatable("itemGroup.golems.golems"))
					.entries((context, entries) -> SPAWN_EGGS.forEach(entries::add))
					.build());

	private ModItems() {
	}

	private static Item registerSpawnEgg(String name, EntityType<? extends MobEntity> type) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(GolemsMod.MOD_ID, name));
		Item egg = Registry.register(Registries.ITEM, key, new SpawnEggItem(type, new Item.Settings().registryKey(key)));
		SPAWN_EGGS.add(egg);
		return egg;
	}

	/** Touching this class performs the registry writes above. */
	public static void register() {
	}
}
