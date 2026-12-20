package as.sirhephaistos.createcompactedfarms.coop;

/**
 * Model-space positions shared by the renderer and the particles, in pixels relative to the controller block's origin
 * (the structure spans x/z -16..32 and y 0..64). Vanilla models only allow elements within -16..32 on each axis, so
 * anything above y 32 is modelled in the "upper frame" (y - 32) and drawn {@link #UPPER_OFFSET_Y} higher. Every
 * moving partial is modelled in place unless noted. Adjust these to match the art; nothing else needs to change.
 */
public final class CoopShapeConstants {
	// ---- static model halves ----
	/** block.json holds the lower two layers (y 0..32); upper.json is modelled in y 0..32 and drawn this much higher. */
	public static final float UPPER_OFFSET_Y = 32;

	// ---- collector (paddle wheel at the shaft entry): turns with the shaft, always ----
	public static final float COLLECTOR_PIVOT_X = 8, COLLECTOR_PIVOT_Z = 8;

	// ---- conveyor: belt.json scrolls its texture, product items ride on it while producing ----
	/** Item path on the belt surface, from where items appear to where they leave. */
	public static final float CHUTE_START_X = 30.25F, CHUTE_START_Y = 18.625F, CHUTE_START_Z = -10.5F;
	public static final float CHUTE_EXIT_X = 30.25F, CHUTE_EXIT_Y = 18.625F, CHUTE_EXIT_Z = 26.5F;
	/** Items on the belt at once (at full population), their scale, and how far above the path they lie (pixels). */
	public static final int CHUTE_EGGS = 3;
	public static final float BELT_ITEM_SCALE = 0.35F, BELT_ITEM_LIFT_PX = 0.4F;
	/** Belt surface speed in pixels per tick at the minimum RPM (scaled with speed, up to x2). Items move at this speed. */
	public static final float BELT_PX_PER_TICK = 0.5F;
	/**
	 * Belt textures: belt.json uses BELT_TEXTURE; its UVs are shifted within BELT_SCROLL_TEXTURE (here the same 128x128
	 * strip of 8 tiles of 16 texels, i.e. 2 model UV units per tile; the model maps 1 UV unit per world pixel).
	 */
	public static final String BELT_TEXTURE = "block/compacted_coop/belt_scroll";
	public static final String BELT_SCROLL_TEXTURE = "block/compacted_coop/belt_scroll";
	/** World pixels covered by one tile of the belt texture along the belt, and tiles stacked in the scroll strip. */
	public static final float BELT_TILE_LENGTH_PX = 2;
	public static final int BELT_SCROLL_TILES = 8;
	/** Travel is +Z, which subtracts from V: -1. */
	public static final float BELT_SCROLL_SIGN = -1;

	// ---- hens: hen_body.json and hen_head.json are modelled once, feet centred on HEN_MODEL, facing north ----
	public static final float HEN_MODEL_X = 0, HEN_MODEL_Y = 0, HEN_MODEL_Z = 0;
	/** Neck joint the head pecks around (model frame, rotation about the X axis). */
	public static final float HEN_HEAD_PIVOT_X = 0, HEN_HEAD_PIVOT_Y = 5.25F, HEN_HEAD_PIVOT_Z = -1.75F;
	/** Nest spots: x, y, z of the feet centre and yaw in degrees clockwise from north (90 = facing east). One hen per spot up to the animal count. */
	public static final float[][] HEN_SPOTS = {
			{-6.5F, 17, -9.5F, 0}, {-0.5F, 17, -9.5F, 340}, {16.5F, 17, -9.5F, 15}, {22.5F, 17, -9.5F, 0},
			{-3.5F, 17, 25.5F, 180}, {19.5F, 17, 25.5F, 190}, {-8.5F, 17, -3, 270}, {-8.5F, 17, 19, 280},
			{24.5F, 17, -3, 90}, {24.5F, 17, 19, 80}, {8, 34, -9.5F, 0}};
	/** Peck: max head pitch in degrees and ticks of one peck. */
	public static final float HEN_PECK_DEG = 45, HEN_PECK_TICKS = 8;
	/** Max idle bob in pixels and max turn either side of the spot's yaw, in degrees. */
	public static final float HEN_BOB_PX = 0.3F, HEN_TURN_DEG = 35;
	/** Looping walk along the window: half-amplitude in pixels and phase speed (radians per paced tick). */
	public static final float HEN_WALK_PX = 1.5F, HEN_WALK_SPEED = 0.05F;
	/** Vanilla chicken model drawn at each spot (feet on the spot): scale, and length of an occasional wing-flap burst. */
	public static final float CHICKEN_SCALE = 0.65F, CHICKEN_FLAP_TICKS = 20;

	// ---- gauge needle: rotates about the Z axis (gauge faces north) from MIN (empty) to MAX (full) ----
	/** Pivot in controller-frame pixels (y may exceed 32). */
	public static final float NEEDLE_PIVOT_X = 10.75F, NEEDLE_PIVOT_Y = 23.75F, NEEDLE_PIVOT_Z = -14.5F;
	/** needle.json is modelled this much lower than where it is drawn: UPPER_OFFSET_Y if modelled in the upper frame, else 0. */
	public static final float NEEDLE_MODEL_OFFSET_Y = 32;
	/** Degrees, positive = clockwise as seen from the front (north). */
	public static final float NEEDLE_MIN_DEG = -120, NEEDLE_MAX_DEG = 120;

	// ---- live counter: the animal count drawn on the gauge display, on a north-facing plane ----
	/** Display rectangle: x from X0 to X1, y from Y0 (bottom) to Y1 (top), on the plane z = DISPLAY_Z (front face). */
	public static final float DISPLAY_X0 = 3, DISPLAY_X1 = 7.5F, DISPLAY_Y0 = 22.75F, DISPLAY_Y1 = 25.75F, DISPLAY_Z = -14.5F;
	/** Fraction of the rectangle the text may fill, text colour and glow outline colour (ARGB). */
	public static final float DISPLAY_FILL = 0.85F;
	public static final int DISPLAY_COLOR = 0xFFFFB030, DISPLAY_GLOW = 0xFF4A1E00;

	// ---- weather vane (optional vane.json, modelled in the upper frame like upper.json): spins slowly, always ----
	public static final float VANE_PIVOT_X = 8, VANE_PIVOT_Z = 8;
	public static final float VANE_DEG_PER_TICK = 0.8F;

	private CoopShapeConstants() {}
}
