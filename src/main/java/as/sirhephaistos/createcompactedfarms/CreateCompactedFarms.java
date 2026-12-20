package as.sirhephaistos.createcompactedfarms;

import as.sirhephaistos.createcompactedfarms.command.FarmsCommand;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.farm.FarmData;
import as.sirhephaistos.createcompactedfarms.registry.ModBlockEntities;
import as.sirhephaistos.createcompactedfarms.registry.ModBlocks;
import as.sirhephaistos.createcompactedfarms.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CreateCompactedFarms implements ModInitializer {
	public static final String MOD_ID = "createcompactedfarms";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		FarmsConfig.load();
		ModBlocks.register();
		ModItems.register();
		ModBlockEntities.register();
		FarmData.register();
		FarmsCommand.registerDebug();
		LOGGER.info("Create Compacted Farms: the coop is open.");
	}
}
