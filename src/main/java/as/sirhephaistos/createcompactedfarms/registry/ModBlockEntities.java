package as.sirhephaistos.createcompactedfarms.registry;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import as.sirhephaistos.createcompactedfarms.coop.CoopPartBlock;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.stress.BlockStressValues;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static BlockEntityType<CoopBlockEntity> COOP;

	private ModBlockEntities() {}

	public static void register() {
		COOP = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateCompactedFarms.id("compacted_coop"),
				FabricBlockEntityTypeBuilder.create((pos, state) -> new CoopBlockEntity(COOP, pos, state), ModBlocks.COMPACTED_COOP).build());

		// Every face of every cell takes feed and gives products.
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> be.itemStorage, COOP);
		ItemStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
			BlockPos c = CoopPartBlock.controller(level, state, pos);
			return c != null && level.getBlockEntity(c) instanceof CoopBlockEntity coop ? coop.itemStorage : null;
		}, ModBlocks.COOP_PART);

		BlockStressValues.IMPACTS.register(ModBlocks.COMPACTED_COOP, () -> FarmsConfig.get().stress);

		// Neither pistons nor contraptions may tear the multiblock apart.
		BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
				state.is(ModBlocks.COMPACTED_COOP) || state.is(ModBlocks.COOP_PART)
						? BlockMovementChecks.CheckResult.FAIL : BlockMovementChecks.CheckResult.PASS);
	}
}
