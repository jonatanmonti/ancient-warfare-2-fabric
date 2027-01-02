package io.github.steaf23.ancientwarfare.structure.loot;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Containers only remember the name of a loot table. A name that begins with rolls/ is another table that fills them several times. */
public record RolledLoot(Identifier table, int rolls) {
	private static final String PREFIX = "rolls/";
	public static final int MAX_ROLLS = 64;

	/** A table whose items are put together before they are spread over the slots, or else they would not fit. */
	public interface Merging {
		void ancientwarfare$merge();
	}

	public Identifier id() {
		return rolls <= 1 ? table : AncientWarfare.id(PREFIX + rolls + "/" + table.getNamespace() + "/" + table.getPath());
	}

	/** What the name stands for, or null when it is a normal table. */
	public static @Nullable RolledLoot parse(Identifier id) {
		if (!id.getNamespace().equals(AncientWarfare.MOD_ID) || !id.getPath().startsWith(PREFIX)) {
			return null;
		}
		String[] parts = id.getPath().split("/", 4);
		if (parts.length < 4 || !parts[1].matches("\\d{1,2}")) {
			return null;
		}
		Identifier table = Identifier.tryBuild(parts[2], parts[3]);
		return table == null ? null : new RolledLoot(table, Math.clamp(Integer.parseInt(parts[1]), 1, MAX_ROLLS));
	}

	/** Also for the name of a normal table. */
	public static RolledLoot of(Identifier id) {
		RolledLoot rolled = parse(id);
		return rolled == null ? new RolledLoot(id, 1) : rolled;
	}

	public LootTable create(LootTable once) {
		LootTable several = LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(rolls)).add(NestedLootTable.inlineLootTable(once))).build();
		((Merging) several).ancientwarfare$merge();
		return several;
	}

	public static void merge(List<ItemStack> items) {
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			for (int j = items.size() - 1; j > i && stack.getCount() < stack.getMaxStackSize(); j--) {
				ItemStack other = items.get(j);
				if (ItemStack.isSameItemSameComponents(stack, other)) {
					int moved = Math.min(other.getCount(), stack.getMaxStackSize() - stack.getCount());
					stack.grow(moved);
					other.shrink(moved);
					if (other.isEmpty()) {
						items.remove(j);
					}
				}
			}
		}
	}
}
