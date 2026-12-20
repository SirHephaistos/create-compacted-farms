package as.sirhephaistos.createcompactedfarms.farm;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data-driven farm types and feeds, reloaded with datapacks and sent to clients (goggles, recipe viewers).
 * <ul>
 * <li>data/&lt;ns&gt;/compacted_farm_types/&lt;id&gt;.json: {"entity":"minecraft:chicken","products":[{"item":"minecraft:egg",
 * "count":1,"ticks_per_animal":9000,"chance":1.0}]}; the farm id is &lt;ns&gt;:&lt;id&gt;.</li>
 * <li>data/&lt;ns&gt;/compacted_farm_feeds/*.json: {"farm":"createcompactedfarms:chicken","item":"...","nbt":{...},
 * "animals":16,"remainder":"...","requires_mod":"..."}; "nbt" may be an object or an SNBT string.</li>
 * </ul>
 * Entries with a missing requires_mod, an unknown item/entity or an unknown farm are skipped with a log line.
 */
public final class FarmData {
	public static final String TYPES_DIR = "compacted_farm_types";
	public static final String FEEDS_DIR = "compacted_farm_feeds";
	public static final ResourceLocation SYNC = CreateCompactedFarms.id("farm_data");

	private record Snapshot(Map<ResourceLocation, FarmType> types, List<FeedEntry> feeds) {
		static final Snapshot EMPTY = new Snapshot(Map.of(), List.of());
	}

	private static volatile Snapshot server = Snapshot.EMPTY;
	private static volatile Snapshot client = Snapshot.EMPTY;

	private FarmData() {}

	private static Snapshot side(boolean clientSide) {
		Snapshot c = client;
		return clientSide && !c.types().isEmpty() ? c : server;
	}

	@Nullable
	public static FarmType type(ResourceLocation id, boolean clientSide) {
		return side(clientSide).types().get(id);
	}

	@Nullable
	public static FarmType type(@Nullable Level level, ResourceLocation id) {
		return type(id, level != null && level.isClientSide);
	}

	public static List<FeedEntry> feeds(boolean clientSide) {
		return side(clientSide).feeds();
	}

	public static Map<ResourceLocation, FarmType> types(boolean clientSide) {
		return side(clientSide).types();
	}

	@Nullable
	public static FeedEntry findFeed(ResourceLocation farm, ItemStack stack, boolean clientSide) {
		if (stack.isEmpty()) return null;
		for (FeedEntry e : feeds(clientSide))
			if (e.farm().equals(farm) && e.matches(stack)) return e;
		return null;
	}

	public static void register() {
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return CreateCompactedFarms.id("farm_data");
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				load(manager);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, srv) -> send(handler.player));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((srv, resources, success) -> {
			for (ServerPlayer p : srv.getPlayerList().getPlayers()) send(p);
		});
	}

	// ---------------------------------------------------------------- loading

	private static void load(ResourceManager manager) {
		Map<ResourceLocation, FarmType> types = new LinkedHashMap<>();
		for (Map.Entry<ResourceLocation, Resource> res : manager.listResources(TYPES_DIR, rl -> rl.getPath().endsWith(".json")).entrySet()) {
			ResourceLocation file = res.getKey();
			String path = file.getPath();
			ResourceLocation id = new ResourceLocation(file.getNamespace(), path.substring(TYPES_DIR.length() + 1, path.length() - 5));
			try (Reader reader = res.getValue().openAsReader()) {
				FarmType type = parseType(id, JsonParser.parseReader(reader).getAsJsonObject());
				if (type != null) types.put(id, type);
			} catch (Exception e) {
				CreateCompactedFarms.LOGGER.error("Bad compacted farm type {}: {}", file, e.toString());
			}
		}
		List<FeedEntry> feeds = new ArrayList<>();
		for (Map.Entry<ResourceLocation, Resource> res : manager.listResources(FEEDS_DIR, rl -> rl.getPath().endsWith(".json")).entrySet()) {
			ResourceLocation file = res.getKey();
			try (Reader reader = res.getValue().openAsReader()) {
				FeedEntry entry = parseFeed(file, JsonParser.parseReader(reader).getAsJsonObject(), types);
				if (entry != null) feeds.add(entry);
			} catch (Exception e) {
				CreateCompactedFarms.LOGGER.error("Bad compacted farm feed {}: {}", file, e.toString());
			}
		}
		server = new Snapshot(Map.copyOf(types), List.copyOf(feeds));
		CreateCompactedFarms.LOGGER.info("Loaded {} compacted farm types and {} feeds", types.size(), feeds.size());
	}

	private static boolean modMissing(JsonObject json) {
		return json.has("requires_mod") && !FabricLoader.getInstance().isModLoaded(GsonHelper.getAsString(json, "requires_mod"));
	}

	@Nullable
	private static Item item(ResourceLocation file, String id) {
		Optional<Item> item = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id));
		if (item.isEmpty()) CreateCompactedFarms.LOGGER.warn("{}: unknown item {}, skipped", file, id);
		return item.orElse(null);
	}

	@Nullable
	private static FarmType parseType(ResourceLocation id, JsonObject json) {
		if (modMissing(json)) return null;
		Optional<EntityType<?>> entity = EntityType.byString(GsonHelper.getAsString(json, "entity"));
		if (entity.isEmpty()) {
			CreateCompactedFarms.LOGGER.warn("Compacted farm type {}: unknown entity, skipped", id);
			return null;
		}
		List<FarmType.Product> products = new ArrayList<>();
		JsonArray array = GsonHelper.getAsJsonArray(json, "products");
		for (JsonElement el : array) {
			JsonObject p = el.getAsJsonObject();
			if (modMissing(p)) continue;
			Item item = item(id, GsonHelper.getAsString(p, "item"));
			if (item == null) continue;
			int count = Math.max(1, GsonHelper.getAsInt(p, "count", 1));
			int ticks = GsonHelper.getAsInt(p, "ticks_per_animal");
			if (ticks < 1) throw new IllegalArgumentException("ticks_per_animal must be at least 1");
			float chance = Math.max(0F, Math.min(1F, GsonHelper.getAsFloat(p, "chance", 1F)));
			products.add(new FarmType.Product(item, count, ticks, chance));
		}
		return new FarmType(id, entity.get(), List.copyOf(products));
	}

	@Nullable
	private static FeedEntry parseFeed(ResourceLocation file, JsonObject json, Map<ResourceLocation, FarmType> types)
			throws CommandSyntaxException {
		if (modMissing(json)) return null;
		ResourceLocation farm = new ResourceLocation(GsonHelper.getAsString(json, "farm"));
		if (!types.containsKey(farm)) {
			CreateCompactedFarms.LOGGER.warn("Compacted farm feed {}: unknown farm {}, skipped", file, farm);
			return null;
		}
		Item item = item(file, GsonHelper.getAsString(json, "item"));
		if (item == null) return null;
		CompoundTag nbt = null;
		if (json.has("nbt")) {
			JsonElement el = json.get("nbt");
			if (el.isJsonPrimitive()) nbt = TagParser.parseTag(el.getAsString());
			else {
				Tag tag = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, el);
				if (!(tag instanceof CompoundTag c)) throw new IllegalArgumentException("nbt must be an object");
				nbt = c;
			}
		}
		int animals = GsonHelper.getAsInt(json, "animals", 1);
		if (animals < 1) throw new IllegalArgumentException("animals must be at least 1");
		Item remainder = json.has("remainder") ? item(file, GsonHelper.getAsString(json, "remainder")) : null;
		return new FeedEntry(file, farm, item, nbt, animals, remainder);
	}

	// ---------------------------------------------------------------- sync

	private static void send(ServerPlayer player) {
		Snapshot s = server;
		FriendlyByteBuf buf = PacketByteBufs.create();
		buf.writeCollection(s.types().values(), (b, t) -> {
			b.writeResourceLocation(t.id());
			b.writeId(BuiltInRegistries.ENTITY_TYPE, t.entity());
			b.writeCollection(t.products(), (b2, p) -> {
				b2.writeId(BuiltInRegistries.ITEM, p.item());
				b2.writeVarInt(p.count());
				b2.writeVarInt(p.ticksPerAnimal());
				b2.writeFloat(p.chance());
			});
		});
		buf.writeCollection(s.feeds(), (b, e) -> {
			b.writeResourceLocation(e.id());
			b.writeResourceLocation(e.farm());
			b.writeId(BuiltInRegistries.ITEM, e.item());
			b.writeNbt(e.nbt());
			b.writeVarInt(e.animals());
			b.writeBoolean(e.remainder() != null);
			if (e.remainder() != null) b.writeId(BuiltInRegistries.ITEM, e.remainder());
		});
		ServerPlayNetworking.send(player, SYNC, buf);
	}

	/** Client: reads a sync packet (network thread); apply with {@link #applyClient} on the client thread. */
	public static Object readClient(FriendlyByteBuf buf) {
		List<FarmType> types = buf.readList(b -> new FarmType(b.readResourceLocation(), b.readById(BuiltInRegistries.ENTITY_TYPE),
				b.readList(b2 -> new FarmType.Product(b2.readById(BuiltInRegistries.ITEM), b2.readVarInt(), b2.readVarInt(), b2.readFloat()))));
		List<FeedEntry> feeds = buf.readList(b -> {
			ResourceLocation id = b.readResourceLocation();
			ResourceLocation farm = b.readResourceLocation();
			Item item = b.readById(BuiltInRegistries.ITEM);
			CompoundTag nbt = b.readNbt();
			int animals = b.readVarInt();
			Item remainder = b.readBoolean() ? b.readById(BuiltInRegistries.ITEM) : null;
			return new FeedEntry(id, farm, item, nbt, animals, remainder);
		});
		Map<ResourceLocation, FarmType> map = new LinkedHashMap<>();
		for (FarmType t : types) map.put(t.id(), t);
		return new Snapshot(Map.copyOf(map), List.copyOf(feeds));
	}

	public static void applyClient(@Nullable Object snapshot) {
		client = snapshot instanceof Snapshot s ? s : Snapshot.EMPTY;
	}
}
