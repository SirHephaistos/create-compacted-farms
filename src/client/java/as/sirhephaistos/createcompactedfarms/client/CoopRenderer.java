package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import as.sirhephaistos.createcompactedfarms.farm.FarmType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static as.sirhephaistos.createcompactedfarms.coop.CoopShapeConstants.*;

/**
 * The moving parts of the Compacted Coop only: the shaft half below, the collector turning with the shaft, the scrolling
 * belt (optionally carrying product items), the gauge needle, the live animal counter and the optional weather vane.
 * All static geometry is ordinary block models meshed with the chunk: block.json on the controller and upper.json on one
 * part block. Moving parts are drawn only within the configured animationDistance (none when animations is off), the
 * counter only within 16 blocks; nothing here allocates per frame.
 */
public class CoopRenderer extends KineticBlockEntityRenderer<CoopBlockEntity> {
	private static final float PX = 1F / 16F;
	private static final int COUNTER_DISTANCE = 16;
	private static final Quaternionf FACE_NORTH = Axis.YP.rotationDegrees(180);
	private static final Quaternionf LIE_FLAT = Axis.XP.rotationDegrees(90);

	private static PartialModel COLLECTOR, BELT, NEEDLE, VANE;
	private static SpriteShiftEntry BELT_SHIFT;

	/** Counter text and its width per value, built once per value shown. */
	private record CounterText(FormattedCharSequence text, int width) {}

	private static final Int2ObjectOpenHashMap<CounterText> COUNTER_TEXT = new Int2ObjectOpenHashMap<>();
	private static final Map<Item, ItemStack> BELT_STACKS = new IdentityHashMap<>();

	private final Font font;
	private final BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();

	public static void initPartials() {
		COLLECTOR = partial("collector");
		BELT = partial("belt");
		NEEDLE = partial("needle");
		VANE = partial("vane");
		BELT_SHIFT = SpriteShifter.get(CreateCompactedFarms.id(BELT_TEXTURE), CreateCompactedFarms.id(BELT_SCROLL_TEXTURE));
	}

	private static PartialModel partial(String name) {
		return PartialModel.of(CreateCompactedFarms.id("block/compacted_coop/" + name));
	}

	private static Boolean vanePresent;

	/** The vane is optional: drawn only when a resource pack provides its model. Checked once per session. */
	private static boolean vanePresent() {
		if (vanePresent == null)
			vanePresent = Minecraft.getInstance().getResourceManager()
					.getResource(CreateCompactedFarms.id("models/block/compacted_coop/vane.json")).isPresent();
		return vanePresent;
	}

	public CoopRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
		this.font = context.getFont();
	}

	@Override
	public int getViewDistance() {
		return Math.max(COUNTER_DISTANCE, FarmsConfig.get().animationDistance);
	}

	@Override
	protected void renderSafe(CoopBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		Level level = be.getLevel();
		BlockPos pos = be.getBlockPos();
		FarmsConfig.Data config = FarmsConfig.get();
		double distSqr = cameraDistanceSqr(level, pos);
		int animals = be.animals();
		if (distSqr <= COUNTER_DISTANCE * COUNTER_DISTANCE) renderCounter(animals, ms, buffer);
		if (!config.animations || distSqr > (double) config.animationDistance * config.animationDistance) return;

		BlockState state = be.getBlockState();
		float time = AnimationTickHolder.getRenderTime(level);
		float speed = Math.abs(be.getSpeed());
		float speedFactor = Math.min(speed / FarmsConfig.get().minRpm, 2F);

		standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN), be, light)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));

		// Collector: turns whenever the shaft turns.
		float angle = getAngleForBe(be, pos, Direction.Axis.Y);
		CachedBuffers.partial(COLLECTOR, state)
				.translate(COLLECTOR_PIVOT_X * PX, 0, COLLECTOR_PIVOT_Z * PX)
				.rotateY(angle)
				.translate(-COLLECTOR_PIVOT_X * PX, 0, -COLLECTOR_PIVOT_Z * PX)
				.light(light).renderInto(ms, buffer.getBuffer(RenderType.cutout()));

		// Belt: texture scrolls with the shaft.
		float travelled = time * BELT_PX_PER_TICK * speedFactor; // pixels moved by the belt surface
		SuperByteBuffer belt = CachedBuffers.partial(BELT, state).light(light);
		if (speed > 0) {
			float spriteSize = BELT_SHIFT.getTarget().getV1() - BELT_SHIFT.getTarget().getV0();
			double scroll = travelled / BELT_TILE_LENGTH_PX * BELT_SCROLL_SIGN;
			scroll -= Math.floor(scroll);
			belt.shiftUVScrolling(BELT_SHIFT, (float) (scroll * spriteSize / BELT_SCROLL_TILES));
		}
		belt.renderInto(ms, buffer.getBuffer(RenderType.cutout()));

		// Gauge needle by fill level.
		int maxAnimals = Math.max(1, FarmsConfig.get().maxAnimals);
		float fill = Mth.clamp(animals / (float) maxAnimals, 0, 1);
		float needle = Mth.lerp(fill, NEEDLE_MIN_DEG, NEEDLE_MAX_DEG) * Mth.DEG_TO_RAD;
		CachedBuffers.partial(NEEDLE, state)
				.translate(NEEDLE_PIVOT_X * PX, NEEDLE_PIVOT_Y * PX, NEEDLE_PIVOT_Z * PX)
				.rotateZ(needle)
				.translate(-NEEDLE_PIVOT_X * PX, (NEEDLE_MODEL_OFFSET_Y - NEEDLE_PIVOT_Y) * PX, -NEEDLE_PIVOT_Z * PX)
				.light(light).renderInto(ms, buffer.getBuffer(RenderType.cutout()));

		if (vanePresent()) {
			int upperLight = level == null ? light : LevelRenderer.getLightColor(level, lightPos.setWithOffset(pos, 0, 3, 0));
			float vane = (time * VANE_DEG_PER_TICK % 360F) * Mth.DEG_TO_RAD;
			CachedBuffers.partial(VANE, state)
					.translate(VANE_PIVOT_X * PX, UPPER_OFFSET_Y * PX, VANE_PIVOT_Z * PX)
					.rotateY(vane)
					.translate(-VANE_PIVOT_X * PX, 0, -VANE_PIVOT_Z * PX)
					.light(upperLight).renderInto(ms, buffer.getBuffer(RenderType.cutout()));
		}

		// Items last: the item renderer may switch buffers.
		if (config.renderBeltItems && be.isProducing() && animals > 0)
			renderBeltItems(be, ms, buffer, travelled, animals, maxAnimals, light, overlay);
	}

	/** Squared distance from the camera to the coop's middle; 0 in other levels (ponder scenes), where the camera is not the player's. */
	private static double cameraDistanceSqr(Level level, BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		if (level != mc.level) return 0;
		Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
		double dx = pos.getX() + 0.5 - cam.x, dy = pos.getY() + 2 - cam.y, dz = pos.getZ() + 0.5 - cam.z;
		return dx * dx + dy * dy + dz * dz;
	}

	/**
	 * Real product items lying on the belt (config renderBeltItems). Each slot keeps its item for a whole trip; which
	 * product it carries is picked per trip in proportion to the farm type's production rates.
	 */
	private void renderBeltItems(CoopBlockEntity be, PoseStack ms, MultiBufferSource buffer, float travelled, int animals,
			int maxAnimals, int light, int overlay) {
		FarmType farm = be.farm();
		if (farm == null || farm.products().isEmpty()) return;
		List<FarmType.Product> products = farm.products();
		double total = 0;
		for (int p = 0; p < products.size(); p++) total += weight(products.get(p));
		if (total <= 0) return;
		float dx = CHUTE_EXIT_X - CHUTE_START_X, dy = CHUTE_EXIT_Y - CHUTE_START_Y, dz = CHUTE_EXIT_Z - CHUTE_START_Z;
		float length = Math.max(1, Mth.sqrt(dx * dx + dy * dy + dz * dz));
		float yaw = (float) Mth.atan2(dx, dz);
		int slots = Mth.clamp(1 + animals * CHUTE_EGGS / maxAnimals, 1, CHUTE_EGGS);
		ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		int seedBase = (int) be.getBlockPos().asLong();
		for (int i = 0; i < slots; i++) {
			float progress = travelled / length + i / (float) CHUTE_EGGS;
			int trip = Mth.floor(progress);
			float t = progress - trip;
			double pick = ((Mth.murmurHash3Mixer(seedBase * 31 + trip * CHUTE_EGGS + i) & 0xFFFF) / 65536.0) * total;
			Item item = products.get(products.size() - 1).item();
			for (int p = 0; p < products.size(); p++) {
				pick -= weight(products.get(p));
				if (pick < 0) {
					item = products.get(p).item();
					break;
				}
			}
			ms.pushPose();
			ms.translate(Mth.lerp(t, CHUTE_START_X, CHUTE_EXIT_X) * PX,
					(Mth.lerp(t, CHUTE_START_Y, CHUTE_EXIT_Y) + BELT_ITEM_LIFT_PX) * PX,
					Mth.lerp(t, CHUTE_START_Z, CHUTE_EXIT_Z) * PX);
			ms.mulPose(Axis.YP.rotation(yaw));
			ms.mulPose(LIE_FLAT);
			ms.scale(BELT_ITEM_SCALE, BELT_ITEM_SCALE, BELT_ITEM_SCALE);
			items.renderStatic(BELT_STACKS.computeIfAbsent(item, ItemStack::new), ItemDisplayContext.FIXED, light, overlay, ms, buffer,
					be.getLevel(), seedBase + i);
			ms.popPose();
		}
	}

	private static double weight(FarmType.Product p) {
		return p.count() * p.chance() / p.ticksPerAnimal();
	}

	/** The real animal count on the gauge display, amber, full bright, facing north. */
	private void renderCounter(int animals, PoseStack ms, MultiBufferSource buffer) {
		CounterText counter = COUNTER_TEXT.get(animals);
		if (counter == null) {
			FormattedCharSequence text = Component.literal(String.valueOf(animals)).getVisualOrderText();
			counter = new CounterText(text, Math.max(1, font.width(text)));
			if (COUNTER_TEXT.size() > 4096) COUNTER_TEXT.clear();
			COUNTER_TEXT.put(animals, counter);
		}
		float textHeight = 7; // digits are 7 px tall in the default font
		float rectW = (DISPLAY_X1 - DISPLAY_X0) * PX, rectH = (DISPLAY_Y1 - DISPLAY_Y0) * PX;
		float scale = Math.min(rectW / (counter.width() + 1), rectH / (textHeight + 1)) * DISPLAY_FILL;
		ms.pushPose();
		// Top-left corner as seen from the north, slightly in front of the face.
		ms.translate(DISPLAY_X1 * PX, DISPLAY_Y1 * PX, DISPLAY_Z * PX - 0.002F);
		ms.mulPose(FACE_NORTH);
		ms.scale(scale, -scale, scale);
		float x = (rectW / scale - counter.width()) / 2F;
		float y = (rectH / scale - textHeight) / 2F;
		font.drawInBatch(counter.text(), x, y, DISPLAY_COLOR, false, ms.last().pose(), buffer, Font.DisplayMode.NORMAL, 0,
				LightTexture.FULL_BRIGHT);
		ms.popPose();
	}
}
