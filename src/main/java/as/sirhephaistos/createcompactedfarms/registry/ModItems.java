package as.sirhephaistos.createcompactedfarms.registry;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.coop.CoopItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ModItems {
	public static final CoopItem COMPACTED_COOP = new CoopItem(ModBlocks.COMPACTED_COOP, new Item.Properties());

	private ModItems() {}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, CreateCompactedFarms.id("compacted_coop"), COMPACTED_COOP);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CreateCompactedFarms.id("main"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.createcompactedfarms"))
				.icon(() -> new ItemStack(COMPACTED_COOP))
				.displayItems((params, out) -> out.accept(COMPACTED_COOP))
				.build());
	}
}
