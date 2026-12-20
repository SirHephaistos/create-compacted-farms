package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.client.ponder.CcfPonderPlugin;
import as.sirhephaistos.createcompactedfarms.farm.FarmData;
import as.sirhephaistos.createcompactedfarms.registry.ModBlockEntities;
import as.sirhephaistos.createcompactedfarms.registry.ModBlocks;
import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class CreateCompactedFarmsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(FarmData.SYNC, (client, handler, buf, sender) -> {
			Object snapshot = FarmData.readClient(buf);
			client.execute(() -> FarmData.applyClient(snapshot));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FarmData.applyClient(null));

		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModBlocks.COMPACTED_COOP, ModBlocks.COOP_PART);
		CoopRenderer.initPartials();
		DevFpsLogger.register();
		BlockEntityRenderers.register(ModBlockEntities.COOP, CoopRenderer::new);
		net.createmod.ponder.foundation.PonderIndex.addPlugin(new CcfPonderPlugin());
		registerTexturePacks();
	}

	/** Optional 64x textures shipped inside the jar (tools/gen_texture_pack_64.py); players enable it in the Resource Packs menu. */
	private static void registerTexturePacks() {
		var mod = FabricLoader.getInstance().getModContainer(CreateCompactedFarms.MOD_ID).orElseThrow();
		ResourceManagerHelper.registerBuiltinResourcePack(CreateCompactedFarms.id("textures_64"), mod,
				Component.literal("Compacted Farms: 64x"), ResourcePackActivationType.NORMAL);
	}
}
