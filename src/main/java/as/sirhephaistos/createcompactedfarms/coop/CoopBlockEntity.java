package as.sirhephaistos.createcompactedfarms.coop;

import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.farm.FarmData;
import as.sirhephaistos.createcompactedfarms.farm.FarmType;
import as.sirhephaistos.createcompactedfarms.farm.FeedEntry;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Stores animals as a number, no entities. Each product of the farm type has its own fractional accumulator; finished
 * items go to a mixed buffer (capped at {@code bufferSize} items in total) which is pushed round-robin into inventories
 * touching the outside faces of the bottom layer. Feed and products move through the Transfer API on every part:
 * insert-only for feed, extract-only for products and feed remainders.
 */
public class CoopBlockEntity extends KineticBlockEntity {
	public static final String ANIMALS = "Animals";
	private static final int REMAINDER_CAPACITY = 64;

	private int animals;
	/** Fractional production per product item; survives farm type reloads by item id. */
	private final Map<Item, Double> progress = new HashMap<>();
	private long produced;
	private int roundRobin;
	private boolean producing;
	private boolean syncPending;
	private List<CoopShape.Target> targets;
	private List<BlockApiCache<Storage<ItemVariant>, Direction>> caches;

	/** One slot per distinct product item; slots are only ever added, the combined view reads the live list. */
	private final List<Slot> buffer = new ArrayList<>();

	/** Leftovers of automated feeding (empty phials), pushed out with the products. */
	final Slot remainders = new Slot(REMAINDER_CAPACITY);

	private final FeedStorage feed = new FeedStorage();

	public final Storage<ItemVariant> itemStorage = new CombinedStorage<>(List.of(feed,
			FilteringStorage.extractOnlyOf(new CombinedStorage<>(buffer)), FilteringStorage.extractOnlyOf(remainders)));

	public CoopBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	final class Slot extends SingleVariantStorage<ItemVariant> {
		private final long capacity;

		Slot(long capacity) {
			this.capacity = capacity;
		}

		@Override
		protected ItemVariant getBlankVariant() {
			return ItemVariant.blank();
		}

		@Override
		protected long getCapacity(ItemVariant variant) {
			return capacity;
		}

		@Override
		protected void onFinalCommit() {
			changed();
		}
	}

	public ResourceLocation farmId() {
		return getBlockState().getBlock() instanceof CoopBlock c ? c.farm : FarmType.CHICKEN;
	}

	@Nullable
	public FarmType farm() {
		return FarmData.type(level, farmId());
	}

	public int animals() {
		return animals;
	}

	public int buffered() {
		long total = 0;
		for (Slot s : buffer) total += s.amount;
		return (int) total;
	}

	public long produced() {
		return produced;
	}

	public boolean isProducing() {
		return producing;
	}

	/** Main product (first in the farm type) for particles; eggs when unknown. */
	public Item mainProduct() {
		FarmType farm = farm();
		return farm == null || farm.products().isEmpty() ? Items.EGG : farm.products().get(0).item();
	}

	/** Average items per minute of each product at the current speed. */
	public Map<Item, Double> perMinute() {
		Map<Item, Double> map = new java.util.LinkedHashMap<>();
		FarmType farm = farm();
		if (farm == null) return map;
		double factor = FarmType.speedFactor(getSpeed());
		for (FarmType.Product p : farm.products()) map.merge(p.item(), p.perMinute(animals, factor), Double::sum);
		return map;
	}

	private void changed() {
		setChanged();
		syncPending = true;
	}

	/** Ponder scenes and dev commands only. */
	public void setAnimals(int value) {
		animals = Math.max(0, Math.min(FarmsConfig.get().maxAnimals, value));
		changed();
	}

	/** Ponder scenes only: animate without a server. */
	public void setPonderProducing(boolean value) {
		producing = value;
	}

	private Slot slotFor(Item item) {
		for (Slot s : buffer) if (!s.variant.isBlank() && s.variant.isOf(item)) return s;
		for (Slot s : buffer) if (s.amount == 0) {
			s.variant = ItemVariant.of(item);
			return s;
		}
		Slot s = new Slot(Long.MAX_VALUE);
		s.variant = ItemVariant.of(item);
		buffer.add(s);
		return s;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null) return;
		if (level.isClientSide) {
			clientParticles();
			return;
		}

		FarmType farm = farm();
		int capacity = FarmsConfig.get().bufferSize;
		double factor = FarmType.speedFactor(getSpeed());
		int stored = buffered();
		boolean run = farm != null && animals > 0 && factor > 0 && stored < capacity && !farm.products().isEmpty();
		if (run) {
			for (FarmType.Product p : farm.products()) {
				double acc = progress.getOrDefault(p.item(), 0.0) + p.eventsPerTick(animals, factor);
				int events = (int) acc;
				acc -= events;
				progress.put(p.item(), acc);
				if (events <= 0) continue;
				int items = 0;
				if (p.chance() >= 1F) items = events * p.count();
				else for (int i = 0; i < events; i++) if (level.random.nextFloat() < p.chance()) items += p.count();
				items = Math.min(items, capacity - stored);
				if (items <= 0) continue;
				Slot slot = slotFor(p.item());
				slot.amount += items;
				stored += items;
				produced += items;
				changed();
			}
		}
		if (producing != run) {
			producing = run;
			syncPending = true;
		}
		pushOutputs();
		if (syncPending && level.getGameTime() % 10 == 0) {
			syncPending = false;
			sendData();
		}
	}

	private void pushOutputs() {
		if (buffered() <= 0 && remainders.amount <= 0) return;
		if (!(level instanceof ServerLevel server)) return;
		if (caches == null) {
			targets = CoopShape.outputs(getBlockPos());
			caches = new ArrayList<>(targets.size());
			for (CoopShape.Target t : targets) caches.add(BlockApiCache.create(ItemStorage.SIDED, server, t.pos()));
		}
		int n = targets.size();
		for (int i = 0; i < n; i++) {
			int idx = (roundRobin + i) % n;
			Storage<ItemVariant> target = caches.get(idx).find(targets.get(idx).side());
			if (target == null || target == itemStorage) continue;
			long moved = 0;
			for (Slot s : buffer) moved += StorageUtil.move(s, target, v -> true, Long.MAX_VALUE, null);
			moved += StorageUtil.move(remainders, target, v -> true, Long.MAX_VALUE, null);
			if (moved > 0) {
				roundRobin = (idx + 1) % n;
				return;
			}
		}
	}

	/** Client: a few product crumbs at the chute exit and a puff now and then while producing. */
	private void clientParticles() {
		if (!producing || animals <= 0) return;
		var r = level.random;
		BlockPos p = getBlockPos();
		if (r.nextInt(12) == 0) {
			double x = p.getX() + CoopShapeConstants.CHUTE_EXIT_X / 16.0, y = p.getY() + CoopShapeConstants.CHUTE_EXIT_Y / 16.0,
					z = p.getZ() + CoopShapeConstants.CHUTE_EXIT_Z / 16.0;
			level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(mainProduct())), x, y, z,
					(r.nextDouble() - 0.5) * 0.05, 0.05, (r.nextDouble() - 0.5) * 0.05);
		}
		if (r.nextInt(80) == 0)
			level.addParticle(ParticleTypes.CLOUD, p.getX() + 0.5 + (r.nextDouble() - 0.5) * 2, p.getY() + 2.05,
					p.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2, 0, 0.01, 0);
	}

	/** Right-click: feed the held stack; empty hand shows the status, and with sneak also takes the buffer. */
	public InteractionResult onUse(Player player, InteractionHand hand) {
		if (level == null) return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		ResourceLocation farmId = farmId();
		if (held.isEmpty()) {
			if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			if (level.isClientSide) return InteractionResult.SUCCESS;
			if (player.isShiftKeyDown() && buffered() > 0) {
				for (Slot s : buffer) {
					while (s.amount > 0 && !s.variant.isBlank()) {
						int count = (int) Math.min(s.amount, s.variant.getItem().getMaxStackSize());
						player.getInventory().placeItemBackInInventory(s.variant.toStack(count));
						s.amount -= count;
					}
				}
				level.playSound(null, getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.0F);
				changed();
			}
			player.displayClientMessage(status(), true);
			return InteractionResult.SUCCESS;
		}

		FeedEntry entry = FarmData.findFeed(farmId, held, level.isClientSide);
		if (level.isClientSide) return entry != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
		if (entry == null) return InteractionResult.PASS;
		int room = (FarmsConfig.get().maxAnimals - animals) / entry.animals();
		int n = Math.min(room, held.getCount());
		if (n <= 0) {
			player.displayClientMessage(Component.translatable("message.createcompactedfarms.full",
					Component.translatable(FarmType.animalsKey(farmId)), FarmsConfig.get().maxAnimals).withStyle(ChatFormatting.GOLD), true);
			return InteractionResult.CONSUME; // never let a spawn egg spawn a mob on top of a full farm
		}
		animals += n * entry.animals();
		if (!player.getAbilities().instabuild) {
			held.shrink(n);
			if (entry.remainder() != null) player.getInventory().placeItemBackInInventory(new ItemStack(entry.remainder(), n));
		}
		fedEffects();
		changed();
		player.displayClientMessage(status(), true);
		return InteractionResult.SUCCESS;
	}

	private void fedEffects() {
		if (!(level instanceof ServerLevel server)) return;
		BlockPos p = getBlockPos();
		server.playSound(null, p, SoundEvents.CHICKEN_AMBIENT, SoundSource.BLOCKS, 0.8F, 1.0F);
		server.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 2.1, p.getZ() + 0.5, 6, 0.8, 0.1, 0.8, 0);
	}

	private static String fmt(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}

	/** "Chickens: 512 / 1024 | Egg 68.3/min, Feather 13.7/min | Buffer: 3 / 64" */
	public Component status() {
		MutableComponent rates = Component.empty();
		boolean first = true;
		for (Map.Entry<Item, Double> e : perMinute().entrySet()) {
			if (!first) rates.append(", ");
			first = false;
			rates.append(Component.translatable("message.createcompactedfarms.rate", new ItemStack(e.getKey()).getHoverName(), fmt(e.getValue())));
		}
		return Component.translatable("message.createcompactedfarms.status", Component.translatable(FarmType.animalsKey(farmId())),
				animals, FarmsConfig.get().maxAnimals, rates, buffered(), FarmsConfig.get().bufferSize).withStyle(ChatFormatting.YELLOW);
	}

	/** Called by the controller when removed: spill the buffers. Animals leave with the item via the loot table. */
	void dropBuffers() {
		if (level == null || level.isClientSide) return;
		BlockPos p = getBlockPos();
		for (Slot s : buffer) dropAll(s, p);
		dropAll(remainders, p);
	}

	private void dropAll(Slot storage, BlockPos p) {
		while (storage.amount > 0 && !storage.variant.isBlank()) {
			int count = (int) Math.min(storage.amount, storage.variant.getItem().getMaxStackSize());
			Containers.dropItemStack(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, storage.variant.toStack(count));
			storage.amount -= count;
		}
		storage.amount = 0;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos p = getBlockPos();
		return new AABB(p.getX() - 1, p.getY() - 1, p.getZ() - 1, p.getX() + 2, p.getY() + CoopShape.HEIGHT + 1, p.getZ() + 2);
	}

	private static ListTag writeSlots(List<Slot> slots) {
		ListTag list = new ListTag();
		for (Slot s : slots) {
			if (s.amount <= 0 || s.variant.isBlank()) continue;
			CompoundTag t = new CompoundTag();
			t.put("Item", s.variant.toNbt());
			t.putLong("Count", s.amount);
			list.add(t);
		}
		return list;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putInt(ANIMALS, animals);
		tag.put("Buffer", writeSlots(buffer));
		tag.putBoolean("Producing", producing);
		if (!clientPacket) {
			CompoundTag prog = new CompoundTag();
			progress.forEach((item, v) -> prog.putDouble(BuiltInRegistries.ITEM.getKey(item).toString(), v));
			tag.put("Progress", prog);
			tag.putLong("Produced", produced);
			tag.putInt("RoundRobin", roundRobin);
			tag.put("Remainders", writeSlots(List.of(remainders)));
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		animals = tag.getInt(ANIMALS);
		for (Slot s : buffer) {
			s.amount = 0;
			s.variant = ItemVariant.blank();
		}
		for (Tag t : tag.getList("Buffer", Tag.TAG_COMPOUND)) {
			CompoundTag c = (CompoundTag) t;
			ItemVariant v = ItemVariant.fromNbt(c.getCompound("Item"));
			if (v.isBlank()) continue;
			slotFor(v.getItem()).amount += c.getLong("Count");
		}
		producing = tag.getBoolean("Producing");
		if (!clientPacket) {
			progress.clear();
			CompoundTag prog = tag.getCompound("Progress");
			for (String key : prog.getAllKeys()) {
				ResourceLocation id = ResourceLocation.tryParse(key);
				if (id != null) BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> progress.put(item, prog.getDouble(key)));
			}
			produced = tag.getLong("Produced");
			roundRobin = tag.getInt("RoundRobin");
			remainders.amount = 0;
			remainders.variant = ItemVariant.blank();
			ListTag rem = tag.getList("Remainders", Tag.TAG_COMPOUND);
			if (!rem.isEmpty()) {
				remainders.variant = ItemVariant.fromNbt(rem.getCompound(0).getCompound("Item"));
				remainders.amount = remainders.variant.isBlank() ? 0 : rem.getCompound(0).getLong("Count");
			}
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		FarmsConfig.Data cfg = FarmsConfig.get();
		int stored = buffered();
		tooltip.add(Component.literal("    ").append(Component.translatable("goggles.createcompactedfarms.compacted_coop"))
				.withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal("     ").append(Component.translatable("goggles.createcompactedfarms.animals",
				Component.translatable(FarmType.animalsKey(farmId())), animals, cfg.maxAnimals)).withStyle(ChatFormatting.AQUA));
		for (Map.Entry<Item, Double> e : perMinute().entrySet())
			tooltip.add(Component.literal("     ").append(Component.translatable("goggles.createcompactedfarms.per_minute",
					new ItemStack(e.getKey()).getHoverName(), fmt(e.getValue()))).withStyle(ChatFormatting.AQUA));
		tooltip.add(Component.literal("     ").append(Component.translatable("goggles.createcompactedfarms.buffer",
				stored, cfg.bufferSize)).withStyle(stored >= cfg.bufferSize ? ChatFormatting.RED : ChatFormatting.DARK_AQUA));
		if (Math.abs(getSpeed()) < cfg.minRpm)
			tooltip.add(Component.literal("     ").append(Component.translatable("goggles.createcompactedfarms.needs_rpm",
					(int) cfg.minRpm)).withStyle(ChatFormatting.GOLD));
		return true;
	}

	/** Insert-only view of the animal count: each accepted feed item adds its animals, refused beyond the cap. */
	private final class FeedStorage extends SnapshotParticipant<Integer> implements InsertionOnlyStorage<ItemVariant> {
		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
			if (maxAmount < 0) throw new IllegalArgumentException("negative amount");
			FeedEntry entry = FarmData.findFeed(farmId(), resource.toStack(), false);
			if (entry == null) return 0;
			long n = Math.min(maxAmount, (FarmsConfig.get().maxAnimals - animals) / entry.animals());
			if (n <= 0) return 0;
			Item remainder = entry.remainder();
			if (remainder != null) n = remainders.insert(ItemVariant.of(remainder), n, tx);
			if (n <= 0) return 0;
			updateSnapshots(tx);
			animals += (int) n * entry.animals();
			return n;
		}

		@Override
		protected Integer createSnapshot() {
			return animals;
		}

		@Override
		protected void readSnapshot(Integer snapshot) {
			animals = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			changed();
		}
	}
}
