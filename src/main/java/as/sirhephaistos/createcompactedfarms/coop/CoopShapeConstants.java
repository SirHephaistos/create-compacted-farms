package as.sirhephaistos.createcompactedfarms.coop;

/**
 * Model-space positions (pixels, relative to the controller block's origin; the structure spans -16..32 on x and z and
 * 0..32 on y) shared by the renderer and the particles. Adjust these to match the art.
 */
public final class CoopShapeConstants {
	/** Vertical axis of the rotating collector. */
	public static final float COLLECTOR_PIVOT_X = 8, COLLECTOR_PIVOT_Z = 8;
	/** Egg path along the chute, from where eggs appear to where they leave. */
	public static final float CHUTE_START_X = 28.75F, CHUTE_START_Y = 12.5F, CHUTE_START_Z = -10;
	public static final float CHUTE_EXIT_X = 28.75F, CHUTE_EXIT_Y = 12.5F, CHUTE_EXIT_Z = 26;
	/** Where the egg partial is modelled (the chute start); it is translated by (path point - this). */
	public static final float EGG_MODEL_X = CHUTE_START_X, EGG_MODEL_Y = CHUTE_START_Y, EGG_MODEL_Z = CHUTE_START_Z;
	/** Eggs visible on the chute at once, and ticks one egg takes to travel the chute at the minimum speed. */
	public static final int CHUTE_EGGS = 3;
	public static final float CHUTE_TICKS = 60;

	private CoopShapeConstants() {}
}
