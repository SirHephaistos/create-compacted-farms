package as.sirhephaistos.createcompactedfarms.coop;

import as.sirhephaistos.createcompactedfarms.registry.ModBlocks;
import as.sirhephaistos.createcompactedfarms.registry.ModItems;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible filler of the coop multiblock. Its state stores its cell in the 3x3x4 grid so the controller is found without
 * a block entity. Using, breaking, picking, goggles and item transfer all forward to the controller.
 */
public class CoopPartBlock extends Block implements IProxyHoveringInformation {
	public static final IntegerProperty X = IntegerProperty.create("x", 0, 2);
	public static final IntegerProperty Y = IntegerProperty.create("y", 0, CoopShape.HEIGHT - 1);
	public static final IntegerProperty Z = IntegerProperty.create("z", 0, 2);

	public CoopPartBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(X, 0).setValue(Y, 0).setValue(Z, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(X, Y, Z);
	}

	public BlockState at(int x, int y, int z) {
		return defaultBlockState().setValue(X, x).setValue(Y, y).setValue(Z, z);
	}

	public static BlockPos controllerPos(BlockState state, BlockPos pos) {
		return CoopShape.controllerOf(pos, state.getValue(X), state.getValue(Y), state.getValue(Z));
	}

	/** The controller this part belongs to, or null when the structure is broken. */
	@Nullable
	public static BlockPos controller(BlockGetter level, BlockState state, BlockPos pos) {
		BlockPos c = controllerPos(state, pos);
		return level.getBlockState(c).getBlock() instanceof CoopBlock ? c : null;
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		// One part carries upper.json as its block model so the upper half is meshed with the chunk; the rest are invisible.
		return isUpperAnchor(state) ? RenderShape.MODEL : RenderShape.INVISIBLE;
	}

	public static boolean isUpperAnchor(BlockState state) {
		return state.getValue(X) == CoopShapeConstants.UPPER_PART_X && state.getValue(Y) == CoopShapeConstants.UPPER_PART_Y
				&& state.getValue(Z) == CoopShapeConstants.UPPER_PART_Z;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CoopShape.outline(state.getValue(X), state.getValue(Y), state.getValue(Z));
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
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		BlockPos c = controller(level, state, pos);
		if (c == null) return InteractionResult.PASS;
		return ModBlocks.COMPACTED_COOP.onBlockEntityUse(level, c, be -> be.onUse(player, hand));
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(ModItems.COMPACTED_COOP);
	}

	/** A player breaking any part breaks the controller instead, which drops the coop (not in creative). */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		BlockPos c = controller(level, state, pos);
		if (c != null && !level.isClientSide) {
			if (player.isCreative()) level.setBlock(c, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			else level.destroyBlock(c, true, player);
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/** Any other removal (explosion, command, ...) of a part also takes the whole coop down, dropping it once. */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!state.is(newState.getBlock()) && !level.isClientSide) {
			BlockPos c = controller(level, state, pos);
			if (c != null) level.destroyBlock(c, true);
		}
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
		BlockPos c = controller(level, state, pos);
		return c == null ? pos : c;
	}
}
