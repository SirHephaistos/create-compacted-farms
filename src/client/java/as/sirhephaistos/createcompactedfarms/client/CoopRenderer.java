package as.sirhephaistos.createcompactedfarms.client;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

import static as.sirhephaistos.createcompactedfarms.coop.CoopShapeConstants.*;

/**
 * Moving parts of the Compacted Coop (the static structure is the block model): the shaft half below, the collector
 * turning with the shaft around a vertical axis, and eggs sliding down the chute while producing. Positions live in
 * {@link as.sirhephaistos.createcompactedfarms.coop.CoopShapeConstants}.
 */
public class CoopRenderer extends KineticBlockEntityRenderer<CoopBlockEntity> {
	private static final float PX = 1F / 16F;
	private static PartialModel COLLECTOR, EGG;

	public static void initPartials() {
		COLLECTOR = PartialModel.of(CreateCompactedFarms.id("block/compacted_coop/collector"));
		EGG = PartialModel.of(CreateCompactedFarms.id("block/compacted_coop/egg"));
	}

	public CoopRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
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
		VertexConsumer cutout = buffer.getBuffer(RenderType.cutout());

		standardKineticRotationTransform(CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN), be, light)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));

		// Idle (no animals or no power) means no animation: the collector stops with the shaft anyway.
		float angle = be.animals() > 0 ? getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y) : 0;
		CachedBuffers.partial(COLLECTOR, state)
				.translate(COLLECTOR_PIVOT_X * PX, 0, COLLECTOR_PIVOT_Z * PX)
				.rotateY(angle)
				.translate(-COLLECTOR_PIVOT_X * PX, 0, -COLLECTOR_PIVOT_Z * PX)
				.light(light).renderInto(ms, cutout);

		if (!be.isProducing() || be.animals() <= 0) return;
		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		float speedFactor = Math.min(Math.abs(be.getSpeed()) / FarmsConfig.get().minRpm, 2F);
		float phase = time * speedFactor / CHUTE_TICKS;
		// Fewer chickens show fewer eggs on the chute.
		int eggs = Mth.clamp(1 + be.animals() * CHUTE_EGGS / Math.max(1, FarmsConfig.get().maxAnimals), 1, CHUTE_EGGS);
		for (int i = 0; i < eggs; i++) {
			float t = (phase + i / (float) CHUTE_EGGS) % 1F;
			float x = Mth.lerp(t, CHUTE_START_X, CHUTE_EXIT_X) - EGG_MODEL_X;
			float y = Mth.lerp(t, CHUTE_START_Y, CHUTE_EXIT_Y) - EGG_MODEL_Y;
			float z = Mth.lerp(t, CHUTE_START_Z, CHUTE_EXIT_Z) - EGG_MODEL_Z;
			CachedBuffers.partial(EGG, state).translate(x * PX, y * PX, z * PX).light(light).renderInto(ms, cutout);
		}
	}
}
