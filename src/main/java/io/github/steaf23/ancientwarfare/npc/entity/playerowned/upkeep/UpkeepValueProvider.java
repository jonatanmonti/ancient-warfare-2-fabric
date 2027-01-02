package io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep;

import org.jetbrains.annotations.Nullable;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface UpkeepValueProvider {
	/** For how many ticks one item feeds an npc. */
	int getValue(ItemStack stack);

	class FoodProvider implements UpkeepValueProvider {
		private static @Nullable Map<Item, Integer> values;

		/** Those that the config has a value for. */
		private static Map<Item, Integer> values() {
			if (values == null) {
				values = new HashMap<>();
				for (String entry : AWConfig.foodValues.split(",")) {
					String[] parts = entry.trim().split("=");
					Identifier id = Identifier.tryParse(parts[0].trim());
					if (parts.length == 2 && id != null && parts[1].trim().matches("\\d{1,9}")) {
						BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> values.put(item, Integer.parseInt(parts[1].trim())));
					}
				}
			}
			return values;
		}

		@Override
		public int getValue(ItemStack stack) {
			Integer value = values().get(stack.getItem());
			if (value != null) {
				return value;
			}
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food == null || food.nutrition() <= 0) {
				return 0;
			}
			return (food.nutrition() + food.nutrition() * (int) (food.saturation() / food.nutrition())) * AWConfig.foodMultiplier;
		}
	}
}
