package as.sirhephaistos.createcompactedfarms.command;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import as.sirhephaistos.createcompactedfarms.coop.CoopPartBlock;
import as.sirhephaistos.createcompactedfarms.registry.ModItems;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Development environment only: /ccf place|use|break|feed|status|count|mspt, for automated tests driven by a datapack.
 * Every result is logged with the prefix CCFTEST.
 */
public final class FarmsCommand {
	private FarmsCommand() {}

	public static void registerDebug() {
		if (!FabricLoader.getInstance().isDevelopmentEnvironment()) return;
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(build(registryAccess)));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build(CommandBuildContext ctx) {
		return Commands.literal("ccf").requires(s -> s.hasPermission(2))
				.then(Commands.literal("place").then(Commands.argument("pos", BlockPosArgument.blockPos())
						.executes(c -> place(c, 0))
						.then(Commands.argument("animals", IntegerArgumentType.integer(0))
								.executes(c -> place(c, IntegerArgumentType.getInteger(c, "animals"))))))
				.then(Commands.literal("placeheld").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(FarmsCommand::placeHeld)))
				.then(Commands.literal("use").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(FarmsCommand::use)))
				.then(Commands.literal("break").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(FarmsCommand::breakBlock)))
				.then(Commands.literal("feed").then(Commands.argument("pos", BlockPosArgument.blockPos())
						.then(Commands.argument("item", ItemArgument.item(ctx))
								.then(Commands.argument("count", IntegerArgumentType.integer(1)).executes(FarmsCommand::feed)))))
				.then(Commands.literal("status").then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(FarmsCommand::status)))
				.then(Commands.literal("count").then(Commands.argument("pos", BlockPosArgument.blockPos())
						.then(Commands.argument("item", ItemArgument.item(ctx)).executes(FarmsCommand::count))))
				.then(Commands.literal("mspt").executes(FarmsCommand::mspt));
	}

	private static int log(CommandSourceStack source, String msg) {
		String line = "CCFTEST " + msg;
		CreateCompactedFarms.LOGGER.info(line);
		source.sendSuccess(() -> Component.literal(line), false);
		return 1;
	}

	/** Places a coop through the item's own placement code, as a dispenser would. */
	private static int place(CommandContext<CommandSourceStack> c, int animals) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		ItemStack stack = new ItemStack(ModItems.COMPACTED_COOP, 1);
		if (animals > 0) stack.getOrCreateTagElement("BlockEntityTag").putInt(CoopBlockEntity.ANIMALS, animals);
		InteractionResult result = ModItems.COMPACTED_COOP.place(new DirectionalPlaceContext(level, pos, Direction.DOWN, stack, Direction.UP));
		return log(c.getSource(), "place " + pos.toShortString() + " result=" + result + " consumed=" + stack.isEmpty());
	}

	/** Uses the player's held item on the top face of the block below pos, exactly like a player placing it. */
	private static int placeHeld(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		ItemStack held = player.getMainHandItem();
		String before = held.toString() + held.getTag();
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false);
		InteractionResult result = held.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		return log(c.getSource(), "placeheld " + pos.toShortString() + " held=" + before + " result=" + result + " after=" + player.getMainHandItem());
	}

	/** Right-clicks the block with the executing player's main hand. */
	private static int use(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		BlockState state = player.level().getBlockState(pos);
		String held = player.getMainHandItem().toString();
		InteractionResult result = state.use(player.level(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		return log(c.getSource(), "use " + pos.toShortString() + " held=" + held + " result=" + result + " after=" + player.getMainHandItem());
	}

	/** Breaks the block as the executing player would (survival drops, tool, creative rules). */
	private static int breakBlock(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		boolean ok = player.gameMode.destroyBlock(pos);
		return log(c.getSource(), "break " + pos.toShortString() + " ok=" + ok + " now=" + player.level().getBlockState(pos));
	}

	/** Inserts items through the Transfer API, like a funnel or hopper. */
	private static int feed(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		int count = IntegerArgumentType.getInteger(c, "count");
		ItemStack stack = ItemArgument.getItem(c, "item").createItemStack(1, false);
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, Direction.UP);
		long inserted = 0;
		if (storage != null) {
			try (Transaction tx = Transaction.openOuter()) {
				inserted = storage.insert(ItemVariant.of(stack), count, tx);
				tx.commit();
			}
		}
		return log(c.getSource(), "feed " + pos.toShortString() + " item=" + stack + " storage=" + (storage != null) + " inserted=" + inserted);
	}

	private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof CoopPartBlock) {
			BlockPos ctrl = CoopPartBlock.controller(level, state, pos);
			if (ctrl != null) pos = ctrl;
		}
		int chickens = level.getEntities(EntityType.CHICKEN, e -> true).size();
		int cells = 0;
		for (BlockPos p : as.sirhephaistos.createcompactedfarms.coop.CoopShape.all(pos)) {
			BlockState s = level.getBlockState(p);
			if (s.getBlock() instanceof as.sirhephaistos.createcompactedfarms.coop.CoopBlock
					|| s.getBlock() instanceof CoopPartBlock && CoopPartBlock.controllerPos(s, p).equals(pos)) cells++;
		}
		if (!(level.getBlockEntity(pos) instanceof CoopBlockEntity be))
			return log(c.getSource(), "status " + pos.toShortString() + " none block=" + level.getBlockState(pos) + " cells=" + cells);
		return log(c.getSource(), "status " + pos.toShortString() + " animals=" + be.animals() + " buffer=" + be.buffered()
				+ " produced=" + be.produced() + " producing=" + be.isProducing() + " speed=" + be.getSpeed()
				+ " perMinute=" + be.perMinute() + " chickenEntities=" + chickens
				+ " cells=" + cells + " gameTime=" + level.getGameTime());
	}

	private static int count(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerLevel level = c.getSource().getLevel();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		ItemStack want = ItemArgument.getItem(c, "item").createItemStack(1, false);
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, Direction.UP);
		long total = 0;
		if (storage != null)
			for (StorageView<ItemVariant> view : storage)
				if (!view.isResourceBlank() && view.getResource().isOf(want.getItem())) total += view.getAmount();
		return log(c.getSource(), "count " + pos.toShortString() + " " + want.getItem() + "=" + total + " storage=" + (storage != null)
				+ " gameTime=" + level.getGameTime());
	}

	private static int mspt(CommandContext<CommandSourceStack> c) {
		var server = c.getSource().getServer();
		int entities = 0;
		for (var e : c.getSource().getLevel().getAllEntities()) entities++;
		return log(c.getSource(), "mspt avg=" + String.format(java.util.Locale.ROOT, "%.3f", server.getAverageTickTime())
				+ " entities=" + entities);
	}
}
