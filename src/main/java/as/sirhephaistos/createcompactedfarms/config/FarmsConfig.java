package as.sirhephaistos.createcompactedfarms.config;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Plain JSON config in config/createcompactedfarms.json. Missing keys fall back to defaults; the file is rewritten on load. */
public final class FarmsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("createcompactedfarms.json");

	private static Data data = new Data();

	public static final class Data {
		/** Most animals one compacted farm can hold. */
		public int maxAnimals = 1024;
		/** Minimum shaft speed. Product rates (data/<ns>/compacted_farm_types) are given at this speed; faster shafts produce faster, up to twice the base rate at twice this speed. */
		public float minRpm = 32;
		/** Stress impact per RPM (Create's Mechanical Press is 8). Read at startup. */
		public double stress = 8;
		/** Total items (all products together) held inside a farm when nothing takes them out; production stops when full. */
		public int bufferSize = 64;
		/** Client: draw the product items riding the belt (one item render per egg on the belt, per coop, per frame). */
		public boolean renderBeltItems = false;
		/** Client: draw the moving parts (collector, belt scroll, needle, vane). When false only the static model and the counter show. */
		public boolean animations = true;
		/** Client: moving parts are drawn only within this many blocks of the camera. */
		public int animationDistance = 24;
	}

	private FarmsConfig() {}

	public static Data get() {
		return data;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				try (Reader r = Files.newBufferedReader(FILE)) {
					Data read = GSON.fromJson(r, Data.class);
					if (read != null) data = read;
				}
			}
			data.maxAnimals = Math.max(1, data.maxAnimals);
			data.minRpm = Math.max(1, data.minRpm);
			data.stress = Math.max(0, data.stress);
			data.bufferSize = Math.max(1, data.bufferSize);
			data.animationDistance = Math.max(0, data.animationDistance);
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(data, w);
			}
		} catch (IOException | RuntimeException e) {
			CreateCompactedFarms.LOGGER.error("Could not read config/createcompactedfarms.json, using defaults", e);
			data = new Data();
		}
	}
}
