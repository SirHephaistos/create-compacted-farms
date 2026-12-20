package as.sirhephaistos.createcompactedfarms.farm;

import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * One kind of compacted farm, loaded from data/&lt;ns&gt;/compacted_farm_types/&lt;id&gt;.json: the animal it stores and
 * what each animal produces. Feeds ({@link FeedEntry}) refer to a farm type by id.
 */
public record FarmType(ResourceLocation id, EntityType<?> entity, List<Product> products) {
	/** Id of the farm type the Compacted Coop uses. */
	public static final ResourceLocation CHICKEN = new ResourceLocation("createcompactedfarms", "chicken");

	/**
	 * {@code count} items every {@code ticksPerAnimal} ticks per animal at the minimum speed, each item kept with
	 * probability {@code chance}.
	 */
	public record Product(Item item, int count, int ticksPerAnimal, float chance) {
		/** Production events per tick (before count and chance) for this many animals at this speed factor. */
		public double eventsPerTick(int animals, double speedFactor) {
			return animals / (double) ticksPerAnimal * speedFactor;
		}

		/** Average items per minute. */
		public double perMinute(int animals, double speedFactor) {
			return eventsPerTick(animals, speedFactor) * count * chance * 1200;
		}
	}

	/** Speed multiplier: 0 below the minimum speed, then speed / min, capped at 2. */
	public static double speedFactor(float speed) {
		float min = FarmsConfig.get().minRpm;
		speed = Math.abs(speed);
		return speed < min ? 0 : Math.min(speed / min, 2.0);
	}

	/** Translation key of the animal name in the plural, e.g. "Chickens". */
	public static String animalsKey(ResourceLocation farm) {
		return "farm." + farm.getNamespace() + "." + farm.getPath() + ".animals";
	}
}
