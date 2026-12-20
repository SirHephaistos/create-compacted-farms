package as.sirhephaistos.createcompactedfarms.farm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One feed: an item (optionally with NBT that must be contained in the stack's tag) that adds {@code animals} animals
 * to farms of type {@code farm}. {@code remainder} is handed back per item consumed (e.g. an empty phial).
 */
public record FeedEntry(ResourceLocation id, ResourceLocation farm, Item item, @Nullable CompoundTag nbt, int animals,
		@Nullable Item remainder) {

	public boolean matches(ItemStack stack) {
		return stack.is(item) && (nbt == null || NbtUtils.compareNbt(nbt, stack.getTag(), true));
	}

	/** A stack showing this feed, for tooltips and recipe viewers. */
	public ItemStack displayStack() {
		ItemStack stack = new ItemStack(item);
		if (nbt != null) stack.setTag(nbt.copy());
		return stack;
	}
}
