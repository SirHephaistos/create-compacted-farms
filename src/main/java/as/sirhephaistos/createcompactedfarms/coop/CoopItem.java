package as.sirhephaistos.createcompactedfarms.coop;

import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Places the controller at the targeted position and the 17 invisible parts around and above it. Refused, without
 * using the item, when any of the 18 positions is taken. Animals stored in BlockEntityTag survive breaking.
 */
public class CoopItem extends BlockItem {
	private final CoopBlock coop;

	public CoopItem(CoopBlock block, Properties properties) {
		super(block, properties);
		this.coop = block;
	}

	/** True when all 18 cells around this controller position are replaceable and free of entities. */
	public static boolean hasRoom(Level level, BlockPos controller, BlockPlaceContext ctx) {
		for (BlockPos p : CoopShape.all(controller)) {
			if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p)) return false;
			BlockState s = level.getBlockState(p);
			boolean replaceable = p.equals(ctx.getClickedPos()) ? s.canBeReplaced(ctx) : s.canBeReplaced();
			if (!replaceable) return false;
			if (!level.isUnobstructed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), p, CollisionContext.empty())) return false;
		}
		return true;
	}

	@Override
	public InteractionResult place(BlockPlaceContext ctx) {
		if (!ctx.canPlace()) return InteractionResult.FAIL;
		if (!hasRoom(ctx.getLevel(), ctx.getClickedPos(), ctx)) {
			Player player = ctx.getPlayer();
			if (player != null && !ctx.getLevel().isClientSide)
				player.displayClientMessage(Component.translatable("message.createcompactedfarms.no_room").withStyle(ChatFormatting.RED), true);
			return InteractionResult.FAIL;
		}
		return super.place(ctx);
	}

	@Override
	protected boolean placeBlock(BlockPlaceContext ctx, BlockState state) {
		if (!super.placeBlock(ctx, state)) return false;
		if (!ctx.getLevel().isClientSide) CoopBlock.placeParts(ctx.getLevel(), ctx.getClickedPos());
		return true;
	}

	public static int storedAnimals(ItemStack stack) {
		CompoundTag tag = getBlockEntityData(stack);
		return tag == null ? 0 : tag.getInt(CoopBlockEntity.ANIMALS);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		int animals = storedAnimals(stack);
		tooltip.add(Component.translatable("tooltip.createcompactedfarms.animals", Component.translatable(as.sirhephaistos.createcompactedfarms.farm.FarmType.animalsKey(coop.farm)),
				animals, FarmsConfig.get().maxAnimals).withStyle(animals > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		tooltip.add(Component.translatable("tooltip.createcompactedfarms.coop_hint").withStyle(ChatFormatting.DARK_GRAY));
	}
}
