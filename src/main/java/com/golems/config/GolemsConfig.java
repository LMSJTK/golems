package com.golems.config;

import com.golems.GolemsMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Plain-JSON config, written to {@code config/golems.json} on first launch.
 *
 * <p>Values are read once at startup. Several of them (notably the obsidian golem's
 * target list) are consulted while a golem builds its goal list, so changing them
 * requires a restart rather than a reload.
 */
public final class GolemsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static GolemsConfig instance = new GolemsConfig();

	// --- Obsidian golem: the "reverse iron golem" ------------------------------
	/** Attack villagers on sight. This is what makes it the inverse of an iron golem. */
	public boolean obsidianGolemAttacksVillagers = true;
	/** Attack iron golems, which will fight back. */
	public boolean obsidianGolemAttacksIronGolems = true;
	/** Attack wandering traders. */
	public boolean obsidianGolemAttacksTraders = true;
	/** Attack players on sight. Off by default so they are safe to keep around. */
	public boolean obsidianGolemAttacksPlayers = false;
	/** Attack zombies, skeletons and friends. Off by default: they are its allies. */
	public boolean obsidianGolemAttacksHostileMobs = false;

	// --- Golden golem ----------------------------------------------------------
	/** Minimum ticks between golden nugget drops. */
	public int goldenGolemMinNuggetDelay = 6000;
	/** Maximum ticks between golden nugget drops. */
	public int goldenGolemMaxNuggetDelay = 12000;
	/** How many nuggets drop at once. */
	public int goldenGolemNuggetsPerDrop = 1;

	// --- Wooden golem ----------------------------------------------------------
	/** How far the wooden golem will look for a spot to plant, in blocks. */
	public int woodenGolemPlantRange = 12;
	/** Ticks between successful plantings. */
	public int woodenGolemPlantCooldown = 60;
	/** How many stacks of saplings/flowers the golem can carry. */
	public int woodenGolemCapacity = 8;
	/** Pick up saplings and flowers that are lying on the ground nearby. */
	public boolean woodenGolemPicksUpItems = true;

	// --- Emerald golem ---------------------------------------------------------
	/** Ticks before a sold-out emerald golem restocks its trades. */
	public int emeraldGolemRestockInterval = 12000;
	/** Number of trades offered. Clamped to the size of the trade pool. */
	public int emeraldGolemTradeCount = 5;

	// --- Lapis golem -----------------------------------------------------------
	/** Radius in blocks of the lapis golem's buff aura. */
	public double lapisGolemAuraRadius = 8.0;
	/** Ticks between aura pulses. */
	public int lapisGolemAuraInterval = 100;

	// --- Construction ----------------------------------------------------------
	/** Allow building golems by placing a carved pumpkin on a block pattern. */
	public boolean golemConstructionEnabled = true;

	public static GolemsConfig get() {
		return instance;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(GolemsMod.MOD_ID + ".json");
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				GolemsConfig read = GSON.fromJson(reader, GolemsConfig.class);
				if (read != null) {
					instance = read;
				}
			} catch (IOException | RuntimeException e) {
				GolemsMod.LOGGER.error("Could not read {}, falling back to defaults", path, e);
				instance = new GolemsConfig();
			}
		}
		save(path);
	}

	private static void save(Path path) {
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			GolemsMod.LOGGER.error("Could not write {}", path, e);
		}
	}
}
