package com.golems;

import com.golems.config.GolemsConfig;
import com.golems.construction.GolemConstruction;
import com.golems.registry.ModEntities;
import com.golems.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GolemsMod implements ModInitializer {
	public static final String MOD_ID = "golems";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// The config is read first: golems bake some of it into their goal lists at
		// construction time, so it has to exist before the first entity is spawned.
		GolemsConfig.load();

		ModEntities.register();
		ModItems.register();
		GolemConstruction.register();

		LOGGER.info("Golems loaded with {} golem types", ModEntities.all().size());
	}
}
