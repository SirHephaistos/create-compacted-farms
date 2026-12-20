package as.sirhephaistos.createcompactedfarms.client.compat;

import as.sirhephaistos.createcompactedfarms.CreateCompactedFarms;
import as.sirhephaistos.createcompactedfarms.config.FarmsConfig;
import as.sirhephaistos.createcompactedfarms.farm.FarmType;
import as.sirhephaistos.createcompactedfarms.farm.FeedEntry;
import as.sirhephaistos.createcompactedfarms.farm.FarmData;
import as.sirhephaistos.createcompactedfarms.registry.ModItems;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** Optional EMI support: one category listing every feed (data driven) with the animals it adds and what the farm makes. */
public class CcfEmiPlugin implements EmiPlugin {
	public static final EmiRecipeCategory FEEDING = new EmiRecipeCategory(CreateCompactedFarms.id("compacted_farm_feeding"),
			EmiStack.of(ModItems.COMPACTED_COOP));

	@Override
	public void register(EmiRegistry registry) {
		registry.addCategory(FEEDING);
		registry.addWorkstation(FEEDING, EmiStack.of(ModItems.COMPACTED_COOP));
		for (FeedEntry entry : FarmData.feeds(true)) {
			FarmType farm = FarmData.type(entry.farm(), true);
			if (farm != null) registry.addRecipe(new FeedRecipe(entry, farm));
		}
	}

	private static final class FeedRecipe extends BasicEmiRecipe {
		private final FeedEntry entry;
		private final FarmType farm;
		private EmiStack remainder;

		FeedRecipe(FeedEntry entry, FarmType farm) {
			super(FEEDING, new ResourceLocation(CreateCompactedFarms.MOD_ID, "/feed/" + entry.id().getNamespace() + "/"
					+ entry.id().getPath().replace(".json", "")), 150, 30 + 10 * Math.max(1, farm.products().size()));
			this.entry = entry;
			this.farm = farm;
			inputs.add(EmiStack.of(entry.displayStack()));
			for (FarmType.Product p : farm.products()) outputs.add(EmiStack.of(p.item(), p.count()));
			if (entry.remainder() != null) remainder = EmiStack.of(entry.remainder());
			catalysts.add(EmiStack.of(ModItems.COMPACTED_COOP));
		}

		@Override
		public void addWidgets(WidgetHolder widgets) {
			widgets.addSlot(inputs.get(0), 0, 0);
			if (remainder != null) widgets.addSlot(remainder, 0, 18).recipeContext(this);
			widgets.addTexture(EmiTexture.EMPTY_ARROW, 22, 1);
			widgets.addSlot(catalysts.get(0), 48, 0).catalyst(true);
			widgets.addTexture(EmiTexture.EMPTY_ARROW, 70, 1);
			int x = 96;
			for (EmiStack out : outputs) {
				widgets.addSlot(out, x, 0).recipeContext(this);
				x += 18;
			}
			widgets.addText(Component.translatable("emi.createcompactedfarms.feed_info", entry.animals(),
					Component.translatable(FarmType.animalsKey(farm.id())), (int) FarmsConfig.get().minRpm), 22, 20, 0xFF404040, false);
			int y = 30;
			for (FarmType.Product p : farm.products()) {
				double perHour = 72000.0 / p.ticksPerAnimal() * p.count() * p.chance();
				widgets.addText(Component.translatable("emi.createcompactedfarms.product_info", p.item().getDescription(),
						String.format(Locale.ROOT, "%.2f", perHour)), 22, y, 0xFF404040, false);
				y += 10;
			}
		}
	}
}
