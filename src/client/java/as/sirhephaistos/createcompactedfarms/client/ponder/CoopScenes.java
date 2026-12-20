package as.sirhephaistos.createcompactedfarms.client.ponder;

import as.sirhephaistos.createcompactedfarms.coop.CoopBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import as.sirhephaistos.createcompactedfarms.coop.CoopShape;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Structure compacted_coop.nbt (7x6x7): base plate, creative motor at (3,1,3), coop controller at (3,2,3) with its 35
 * parts over x 2..4, y 2..5, z 2..4, and a depot at (5,2,3) against the east side (chute side) of the bottom layer. Lang keys
 * createcompactedfarms.ponder.compacted_coop.header / text_N follow showText order.
 */
public final class CoopScenes {
	private CoopScenes() {}

	public static void coop(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("compacted_coop", "Farming Eggs with the Compacted Coop");
		scene.configureBasePlate(0, 0, 7);
		scene.showBasePlate();

		BlockPos controller = util.grid().at(3, 2, 3);
		BlockPos motor = util.grid().at(3, 1, 3);
		BlockPos depot = util.grid().at(5, 2, 3);
		Selection coopSel = util.select().fromTo(2, 2, 2, 4, 1 + CoopShape.HEIGHT, 4);
		Selection motorSel = util.select().position(motor);
		Vec3 top = util.vector().topOf(util.grid().at(3, 1 + CoopShape.HEIGHT, 3));
		Vec3 side = util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.EAST);

		scene.idle(10);
		scene.world().setKineticSpeed(coopSel, 0);
		scene.world().setKineticSpeed(motorSel, 0);
		scene.world().showSection(coopSel, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80).attachKeyFrame()
				.text("The Compacted Coop keeps up to 1024 chickens as a simple number: no entities, no lag")
				.pointAt(top).placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(70).text("It takes a 3x3 area, " + CoopShape.HEIGHT + " blocks tall. Placing it needs all " + CoopShape.CELLS + " blocks free")
				.pointAt(top).placeNearTarget();
		scene.idle(80);

		scene.world().showSection(motorSel, Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(motorSel, 64);
		scene.world().setKineticSpeed(coopSel, 64);
		scene.effects().rotationSpeedIndicator(motor);
		scene.idle(10);
		scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.GREEN)
				.text("Power it with a shaft into the centre of the bottom, at 32 RPM or more. 64 RPM lays twice as fast")
				.pointAt(util.vector().blockSurface(controller, Direction.DOWN)).placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick().withItem(new ItemStack(Items.CHICKEN_SPAWN_EGG, 64));
		scene.overlay().showText(90).attachKeyFrame()
				.text("Use Chicken Spawn Eggs on it to add chickens, one per egg. Funnels and hoppers can feed any part too")
				.pointAt(top).placeNearTarget();
		scene.idle(50);
		scene.world().modifyBlockEntity(controller, CoopBlockEntity.class, be -> be.setAnimals(64));
		scene.idle(50);
		ResourceLocation phialId = new ResourceLocation("soulscience", "filled_arn_phial");
		ItemStack phial = BuiltInRegistries.ITEM.containsKey(phialId)
				? new ItemStack(BuiltInRegistries.ITEM.get(phialId)) : new ItemStack(Items.GLASS_BOTTLE);
		phial.getOrCreateTag().putString("Entity", "minecraft:chicken");
		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick().withItem(phial);
		scene.overlay().showText(90).colored(PonderPalette.BLUE)
				.text("With Soul Science, a Soul ARN Phial of Chicken adds 16 at once. Modpacks can change feeds with datapacks")
				.pointAt(top).placeNearTarget();
		scene.idle(50);
		scene.world().modifyBlockEntity(controller, CoopBlockEntity.class, be -> {
			be.setAnimals(1024);
			be.setPonderProducing(true);
		});
		scene.idle(50);

		scene.world().showSection(util.select().position(depot), Direction.WEST);
		scene.idle(15);
		scene.overlay().showText(90).attachKeyFrame()
				.text("Eggs and shed feathers are pushed into any inventory touching the sides of the bottom layer or below it: depots, chests, belts...")
				.pointAt(side).placeNearTarget();
		for (int i = 0; i < 4; i++) {
			scene.idle(20);
			scene.world().createItemOnBeltLike(depot, Direction.WEST, i == 2 ? new ItemStack(Items.FEATHER) : new ItemStack(Items.EGG));
		}
		scene.idle(25);
		scene.overlay().showControls(top, Pointing.DOWN, 50).rightClick();
		scene.overlay().showText(90).attachKeyFrame()
				.text("Use it with an empty hand to see its state. Sneak to take the eggs waiting inside. Breaking it keeps the chickens")
				.pointAt(top).placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}
