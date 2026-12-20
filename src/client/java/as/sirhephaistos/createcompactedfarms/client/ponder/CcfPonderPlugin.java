package as.sirhephaistos.createcompactedfarms.client.ponder;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public class CcfPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return CreateCompactedFarms.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(BuiltInRegistries.ITEM.getKey(ModItems.COMPACTED_COOP))
				.addStoryBoard("compacted_coop", CoopScenes::coop);
	}
}
