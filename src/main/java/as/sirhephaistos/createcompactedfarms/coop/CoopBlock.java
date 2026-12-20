package as.sirhephaistos.createcompactedfarms.coop;

import as.sirhephaistos.createcompactedfarms.registry.ModBlockEntities;
import as.sirhephaistos.createcompactedfarms.registry.ModBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Controller of a compacted farm, at the bottom centre of its 3x3x4 structure. Renders the whole structure, takes a
 * vertical shaft from below and holds the block entity.
 */
public class CoopBlock extends KineticBlock implements IBE<CoopBlockEntity> {
	/** Id of the data-driven farm type (data/<ns>/compacted_farm_types). */
	public final ResourceLocation farm;

	public CoopBlock(Properties properties, ResourceLocation farm) {
		super(properties);
		this.farm = farm;
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return Direction.Axis.Y;
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	public SpeedLevel getMinimumRequiredSpeedLevel() {
		return SpeedLevel.MEDIUM;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CoopShape.outline(CoopShape.CX, CoopShape.CY, CoopShape.CZ);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	@Override
	public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return onBlockEntityUse(level, pos, be -> be.onUse(player, hand));
	}

	/** Fills the 35 other cells; called by {@link CoopItem} after it checked that they are all free. */
	public static void placeParts(Level level, BlockPos controller) {
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < CoopShape.HEIGHT; y++)
				for (int z = 0; z < 3; z++)
					if (!CoopShape.isController(x, y, z))
						level.setBlock(CoopShape.cell(controller, x, y, z), ModBlocks.COOP_PART.at(x, y, z), Block.UPDATE_ALL);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!state.is(newState.getBlock())) {
			if (level.getBlockEntity(pos) instanceof CoopBlockEntity be) be.dropBuffers();
			if (!level.isClientSide) removeParts(level, pos);
		}
		super.onRemove(state, level, pos, newState, moving);
	}

	private static void removeParts(Level level, BlockPos controller) {
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < CoopShape.HEIGHT; y++)
				for (int z = 0; z < 3; z++) {
					if (CoopShape.isController(x, y, z)) continue;
					BlockPos p = CoopShape.cell(controller, x, y, z);
					BlockState s = level.getBlockState(p);
					if (s.is(ModBlocks.COOP_PART) && CoopPartBlock.controllerPos(s, p).equals(controller))
						level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				}
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<CoopBlockEntity> getBlockEntityClass() {
		return CoopBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CoopBlockEntity> getBlockEntityType() {
		return ModBlockEntities.COOP;
	}
}
