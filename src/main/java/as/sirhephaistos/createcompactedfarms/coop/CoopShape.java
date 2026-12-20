package as.sirhephaistos.createcompactedfarms.coop;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometry of the 3x3x4 multiblock. Cells are indexed by (x, y, z) with x, z in 0..2 and y in 0..3; the controller is
 * cell (1, 0, 1), the bottom centre.
 */
public final class CoopShape {
	public static final int CX = 1, CY = 0, CZ = 1;
	/** Height in blocks; the footprint is always 3x3. */
	public static final int HEIGHT = 4;
	public static final int CELLS = 9 * HEIGHT;
	private static final VoxelShape[] OUTLINES = new VoxelShape[CELLS];

	static {
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < HEIGHT; y++)
				for (int z = 0; z < 3; z++)
					OUTLINES[index(x, y, z)] = Shapes.box(-x, -y, -z, 3 - x, HEIGHT - y, 3 - z);
	}

	private CoopShape() {}

	public static int index(int x, int y, int z) {
		return (x * HEIGHT + y) * 3 + z;
	}

	/** Outline of the whole structure as seen from cell (x, y, z), so the selection box covers the whole structure. */
	public static VoxelShape outline(int x, int y, int z) {
		return OUTLINES[index(x, y, z)];
	}

	public static BlockPos cell(BlockPos controller, int x, int y, int z) {
		return controller.offset(x - CX, y - CY, z - CZ);
	}

	public static BlockPos controllerOf(BlockPos part, int x, int y, int z) {
		return part.offset(CX - x, CY - y, CZ - z);
	}

	public static boolean isController(int x, int y, int z) {
		return x == CX && y == CY && z == CZ;
	}

	/** All positions, controller included. */
	public static List<BlockPos> all(BlockPos controller) {
		List<BlockPos> list = new ArrayList<>(CELLS);
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < HEIGHT; y++)
				for (int z = 0; z < 3; z++)
					list.add(cell(controller, x, y, z));
		return list;
	}

	/** An outside face of the bottom layer: the neighbour position and the side of it that faces the coop. */
	public record Target(BlockPos pos, Direction side) {}

	/**
	 * Output targets: the 12 horizontal neighbours of the bottom ring, then the 8 positions below the non-controller
	 * bottom cells (below the controller is the shaft).
	 */
	public static List<Target> outputs(BlockPos controller) {
		List<Target> list = new ArrayList<>(20);
		for (int x = 0; x < 3; x++)
			for (int z = 0; z < 3; z++) {
				BlockPos cell = cell(controller, x, 0, z);
				for (Direction d : Direction.Plane.HORIZONTAL) {
					int nx = x + d.getStepX(), nz = z + d.getStepZ();
					if (nx < 0 || nx > 2 || nz < 0 || nz > 2) list.add(new Target(cell.relative(d), d.getOpposite()));
				}
			}
		for (int x = 0; x < 3; x++)
			for (int z = 0; z < 3; z++)
				if (!isController(x, 0, z)) list.add(new Target(cell(controller, x, 0, z).below(), Direction.UP));
		return list;
	}
}
