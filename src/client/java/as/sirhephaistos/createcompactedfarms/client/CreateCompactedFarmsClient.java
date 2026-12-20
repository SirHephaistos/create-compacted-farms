package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.client.ponder.CcfPonderPlugin;
import as.sirhephaistos.createcompactedfarms.farm.FarmData;
import as.sirhephaistos.createcompactedfarms.registry.ModBlockEntities;
import as.sirhephaistos.createcompactedfarms.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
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

		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.COMPACTED_COOP, RenderType.cutout());
		CoopRenderer.initPartials();
		BlockEntityRenderers.register(ModBlockEntities.COOP, CoopRenderer::new);
		net.createmod.ponder.foundation.PonderIndex.addPlugin(new CcfPonderPlugin());
	}
}
