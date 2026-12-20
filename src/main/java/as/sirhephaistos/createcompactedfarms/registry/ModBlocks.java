package as.sirhephaistos.createcompactedfarms.registry;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlock;
import as.sirhephaistos.createcompactedfarms.coop.CoopPartBlock;
import as.sirhephaistos.createcompactedfarms.farm.FarmType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	private static BlockBehaviour.Properties coopProperties() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F, 6.0F).sound(SoundType.WOOD)
				.noOcclusion().pushReaction(PushReaction.BLOCK)
				.isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false);
	}

	public static final CoopBlock COMPACTED_COOP = new CoopBlock(coopProperties(), FarmType.CHICKEN);
	public static final CoopPartBlock COOP_PART = new CoopPartBlock(coopProperties().noLootTable());

	private ModBlocks() {}

	public static void register() {
		Registry.register(BuiltInRegistries.BLOCK, CreateCompactedFarms.id("compacted_coop"), COMPACTED_COOP);
		Registry.register(BuiltInRegistries.BLOCK, CreateCompactedFarms.id("coop_part"), COOP_PART);
	}
}
