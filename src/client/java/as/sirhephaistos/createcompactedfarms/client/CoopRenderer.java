package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import as.sirhephaistos.createcompactedfarms.coop.CoopShape;
import as.sirhephaistos.createcompactedfarms.farm.FarmType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import static as.sirhephaistos.createcompactedfarms.coop.CoopShapeConstants.*;

/**
 * Everything of the Compacted Coop that is not the lower static model (block.json): the upper half, the shaft half below,
 * the collector turning with the shaft, the scrolling belt carrying product items while producing, hens that idle and peck while
 * there are animals (livelier when powered), the gauge needle and the live animal counter, and an optional weather
 * vane. All positions come from {@link as.sirhephaistos.createcompactedfarms.coop.CoopShapeConstants}.
 */
public class CoopRenderer extends KineticBlockEntityRenderer<CoopBlockEntity> {
	private static final float PX = 1F / 16F;
	private static PartialModel UPPER, COLLECTOR, BELT, HEN, HEN_HEAD, NEEDLE, VANE;
	private static SpriteShiftEntry BELT_SHIFT;

	private static final ResourceLocation CHICKEN_TEXTURE = new ResourceLocation("textures/entity/chicken.png");

	private final Font font;
	/** The vanilla chicken model, driven by hand (no entity): null only if its layer failed to bake, then the hen partials are used. */
	private final ChickenModel<?> chicken;

	public static void initPartials() {
		UPPER = partial("upper");
		COLLECTOR = partial("collector");
		BELT = partial("belt");
		HEN = partial("hen_body");
		HEN_HEAD = partial("hen_head");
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
		ChickenModel<?> model = null;
		try {
			model = new ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN));
		} catch (RuntimeException e) {
			CreateCompactedFarms.LOGGER.warn("Chicken model unavailable, using the hen partials", e);
		}
		this.chicken = model;
	}

	@Override
	public boolean shouldRenderOffScreen(CoopBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 96;
	}

	@Override
	protected void renderSafe(CoopBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		BlockState state = be.getBlockState();
		Level level = be.getLevel();
		BlockPos pos = be.getBlockPos();
		VertexConsumer cutout = buffer.getBuffer(RenderType.cutout());
		float time = AnimationTickHolder.getRenderTime(level);
		int upperLight = level == null ? light : LevelRenderer.getLightColor(level, pos.above(2));
		float speed = Math.abs(be.getSpeed());
		float min = FarmsConfig.get().minRpm;
		float speedFactor = Math.min(speed / min, 2F);
		boolean powered = speed >= min;

		standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN), be, light)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));

		// Static upper half (structures taller than 2 blocks), always.
		if (CoopShape.HEIGHT > 2)
			CachedBuffers.partial(UPPER, state).translate(0, UPPER_OFFSET_Y * PX, 0).light(upperLight).renderInto(ms, cutout);

		// Collector: turns whenever the shaft turns.
		float angle = getAngleForBe(be, pos, Direction.Axis.Y);
		CachedBuffers.partial(COLLECTOR, state)
				.translate(COLLECTOR_PIVOT_X * PX, 0, COLLECTOR_PIVOT_Z * PX)
				.rotateY(angle)
				.translate(-COLLECTOR_PIVOT_X * PX, 0, -COLLECTOR_PIVOT_Z * PX)
				.light(light).renderInto(ms, cutout);

		// Belt: texture scrolls with the shaft; product items ride at the same surface speed while producing.
		float travelled = time * BELT_PX_PER_TICK * speedFactor; // pixels moved by the belt surface
		SuperByteBuffer belt = CachedBuffers.partial(BELT, state).light(light);
		if (speed > 0) {
			float spriteSize = BELT_SHIFT.getTarget().getV1() - BELT_SHIFT.getTarget().getV0();
			double scroll = travelled / BELT_TILE_LENGTH_PX * BELT_SCROLL_SIGN;
			scroll -= Math.floor(scroll);
			belt.shiftUVScrolling(BELT_SHIFT, (float) (scroll * spriteSize / BELT_SCROLL_TILES));
		}
		belt.renderInto(ms, cutout);

		int animals = be.animals();
		int maxAnimals = Math.max(1, FarmsConfig.get().maxAnimals);
		if (animals > 0) renderHens(be, state, ms, buffer, time, powered, animals, light, upperLight);

		// Gauge needle by fill level.
		float fill = Mth.clamp(animals / (float) maxAnimals, 0, 1);
		float needle = Mth.lerp(fill, NEEDLE_MIN_DEG, NEEDLE_MAX_DEG) * Mth.DEG_TO_RAD;
		CachedBuffers.partial(NEEDLE, state)
				.translate(NEEDLE_PIVOT_X * PX, NEEDLE_PIVOT_Y * PX, NEEDLE_PIVOT_Z * PX)
				.rotateZ(needle)
				.translate(-NEEDLE_PIVOT_X * PX, (NEEDLE_MODEL_OFFSET_Y - NEEDLE_PIVOT_Y) * PX, -NEEDLE_PIVOT_Z * PX)
				.light(light).renderInto(ms, buffer.getBuffer(RenderType.cutout()));

		if (vanePresent()) {
			float vane = (time * VANE_DEG_PER_TICK % 360F) * Mth.DEG_TO_RAD;
			CachedBuffers.partial(VANE, state)
					.translate(VANE_PIVOT_X * PX, UPPER_OFFSET_Y * PX, VANE_PIVOT_Z * PX)
					.rotateY(vane)
					.translate(-VANE_PIVOT_X * PX, 0, -VANE_PIVOT_Z * PX)
					.light(upperLight).renderInto(ms, buffer.getBuffer(RenderType.cutout()));
		}

		renderCounter(animals, ms, buffer);
		// Items last: the item renderer may switch buffers, so nothing written through a held consumer follows it.
		if (be.isProducing() && animals > 0) renderBeltItems(be, ms, buffer, travelled, animals, maxAnimals, light, overlay);
	}

	/**
	 * One hen per nest spot, up to the number of animals (so the windows are full from a handful of chickens up). Bob,
	 * pecks, slow turns and a short looping walk along the window are deterministic per spot.
	 */
	private void renderHens(CoopBlockEntity be, BlockState state, PoseStack ms, MultiBufferSource buffer, float time, boolean powered,
			int animals, int light, int upperLight) {
		int shown = Math.min(HEN_SPOTS.length, animals);
		float pace = powered ? 1F : 0.45F;
		long posSeed = be.getBlockPos().asLong();
		for (int i = 0; i < shown; i++) {
			float[] spot = HEN_SPOTS[i];
			int seed = (int) Mth.getSeed((int) posSeed, i, (int) (posSeed >> 32));
			float phase = (seed & 0xFFFF) / 65536F;
			float t = time * pace + phase * 400F;

			float bob = (0.5F + 0.5F * Mth.sin(t * 0.25F + phase * Mth.TWO_PI)) * HEN_BOB_PX * (powered ? 1F : 0.5F);

			// Slow turn: ease between pseudo-random headings, a new one every 160 paced ticks.
			float segment = t / 160F;
			int k = Mth.floor(segment);
			float f = segment - k;
			f = f * f * (3 - 2 * f);
			float turn = Mth.lerp(f, heading(seed, k), heading(seed, k + 1)) * HEN_TURN_DEG;
			float yaw = (spot[3] + turn) * Mth.DEG_TO_RAD;

			// Pecks: one every 30-90 paced ticks (faster when powered), each lasting HEN_PECK_TICKS.
			float period = (powered ? 30F : 60F) + (seed >>> 20 & 31);
			float inPeriod = (t % period + period) % period;
			float peck = inPeriod < HEN_PECK_TICKS ? Mth.sin(inPeriod / HEN_PECK_TICKS * Mth.PI) * HEN_PECK_DEG * Mth.DEG_TO_RAD : 0;

			// Walk: slide back and forth along the window (the spot's own left-right axis), pausing at each end.
			float w = Mth.sin(t * HEN_WALK_SPEED + phase * Mth.TWO_PI);
			float walk = Mth.clamp(w * 1.4F, -1F, 1F) * HEN_WALK_PX;
			float baseYaw = spot[3] * Mth.DEG_TO_RAD;
			float[] at = {spot[0] + Mth.cos(baseYaw) * walk, spot[1], spot[2] + Mth.sin(baseYaw) * walk};

			int l = spot[1] >= UPPER_OFFSET_Y ? upperLight : light;
			if (chicken != null) {
				// Legs swing while the walk moves, wings flap in a short burst now and then.
				float speed = Math.abs(Mth.cos(t * HEN_WALK_SPEED + phase * Mth.TWO_PI)) * (Math.abs(w * 1.4F) < 1F ? 1F : 0F);
				float flapPeriod = 160F + (seed >>> 8 & 127);
				float inFlap = (t + phase * 97F) % flapPeriod;
				float wings = inFlap < CHICKEN_FLAP_TICKS ? (Mth.sin(inFlap * 1.6F) + 1F) * 0.7F : 0F;
				chicken.setupAnim(null, t * 0.6F, speed, wings, 0F, peck * Mth.RAD_TO_DEG);
				ms.pushPose();
				ms.translate(at[0] * PX, (at[1] + bob) * PX, at[2] * PX);
				ms.mulPose(Axis.YP.rotation(-yaw));
				ms.scale(CHICKEN_SCALE, CHICKEN_SCALE, CHICKEN_SCALE);
				ms.scale(-1, -1, 1); // entity model space, as LivingEntityRenderer
				ms.translate(0, -1.501F, 0);
				chicken.renderToBuffer(ms, buffer.getBuffer(RenderType.entityCutoutNoCull(CHICKEN_TEXTURE)), l, OverlayTexture.NO_OVERLAY,
						1F, 1F, 1F, 1F);
				ms.popPose();
				continue;
			}
			VertexConsumer cutout = buffer.getBuffer(RenderType.cutout());
			henBase(CachedBuffers.partial(HEN, state), at, bob, yaw).light(l).renderInto(ms, cutout);
			henBase(CachedBuffers.partial(HEN_HEAD, state), at, bob, yaw)
					.translate(HEN_HEAD_PIVOT_X * PX, HEN_HEAD_PIVOT_Y * PX, HEN_HEAD_PIVOT_Z * PX)
					.rotateX(-peck)
					.translate(-HEN_HEAD_PIVOT_X * PX, -HEN_HEAD_PIVOT_Y * PX, -HEN_HEAD_PIVOT_Z * PX)
					.light(l).renderInto(ms, cutout);
		}
	}

	/**
	 * Real product items lying on the belt. Each slot keeps its item for a whole trip; which product it carries is
	 * picked per trip in proportion to the farm type's production rates, so datapack-added products show up too.
	 */
	private void renderBeltItems(CoopBlockEntity be, PoseStack ms, MultiBufferSource buffer, float travelled, int animals,
			int maxAnimals, int light, int overlay) {
		FarmType farm = be.farm();
		if (farm == null || farm.products().isEmpty()) return;
		double total = 0;
		for (FarmType.Product p : farm.products()) total += p.count() * p.chance() / p.ticksPerAnimal();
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
			Item item = farm.products().get(farm.products().size() - 1).item();
			for (FarmType.Product p : farm.products()) {
				pick -= p.count() * p.chance() / p.ticksPerAnimal();
				if (pick < 0) {
					item = p.item();
					break;
				}
			}
			ms.pushPose();
			ms.translate(Mth.lerp(t, CHUTE_START_X, CHUTE_EXIT_X) * PX,
					(Mth.lerp(t, CHUTE_START_Y, CHUTE_EXIT_Y) + BELT_ITEM_LIFT_PX) * PX,
					Mth.lerp(t, CHUTE_START_Z, CHUTE_EXIT_Z) * PX);
			ms.mulPose(Axis.YP.rotation(yaw));
			ms.mulPose(Axis.XP.rotationDegrees(90)); // lying flat on the belt
			ms.scale(BELT_ITEM_SCALE, BELT_ITEM_SCALE, BELT_ITEM_SCALE);
			items.renderStatic(new ItemStack(item), ItemDisplayContext.FIXED, light, overlay, ms, buffer, be.getLevel(), seedBase + i);
			ms.popPose();
		}
	}

	private static float heading(int seed, int k) {
		int h = Mth.murmurHash3Mixer(seed * 31 + k);
		return ((h & 0xFFFF) / 65535F) * 2F - 1F;
	}

	/** Moves a partial modelled at HEN_MODEL to the spot, lifted by bob, turned by yaw around its feet. */
	private static SuperByteBuffer henBase(SuperByteBuffer buf, float[] spot, float bob, float yaw) {
		return buf.translate(spot[0] * PX, spot[1] * PX + bob * PX, spot[2] * PX)
				.rotateY(-yaw)
				.translate(-HEN_MODEL_X * PX, -HEN_MODEL_Y * PX, -HEN_MODEL_Z * PX);
	}

	/** The real animal count on the gauge display, amber with a glow outline, full bright, facing north. */
	private void renderCounter(int animals, PoseStack ms, MultiBufferSource buffer) {
		FormattedCharSequence text = Component.literal(String.valueOf(animals)).getVisualOrderText();
		float textWidth = Math.max(1, font.width(text));
		float textHeight = 7; // digits are 7 px tall in the default font
		float rectW = (DISPLAY_X1 - DISPLAY_X0) * PX, rectH = (DISPLAY_Y1 - DISPLAY_Y0) * PX;
		float scale = Math.min(rectW / (textWidth + 2), rectH / (textHeight + 2)) * DISPLAY_FILL; // +2: room for the glow
		ms.pushPose();
		// Top-left corner as seen from the north, slightly in front of the face.
		ms.translate(DISPLAY_X1 * PX, DISPLAY_Y1 * PX, DISPLAY_Z * PX - 0.002F);
		ms.mulPose(Axis.YP.rotationDegrees(180));
		ms.scale(scale, -scale, scale);
		float x = (rectW / scale - textWidth) / 2F;
		float y = (rectH / scale - textHeight) / 2F;
		font.drawInBatch8xOutline(text, x, y, DISPLAY_COLOR, DISPLAY_GLOW, ms.last().pose(), buffer, LightTexture.FULL_BRIGHT);
		ms.popPose();
	}
}
