package io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@FunctionalInterface
public interface UpkeepValueProvider {
	/** For how many ticks one item feeds an npc. */
	int getValue(ItemStack stack);

	class FoodProvider implements UpkeepValueProvider {
		private static final int TICKS_PER_NUTRITION = 350;

		@Override
		public int getValue(ItemStack stack) {
			if (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.SPIDER_EYE)) {
				return 0;
			}
			if (stack.is(Items.APPLE)) {
				return 3000;
			}
			if (stack.is(Items.MUSHROOM_STEW)) {
				return 4500;
			}
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food == null || food.nutrition() <= 0) {
				return 0;
			}
			return (food.nutrition() + food.nutrition() * (int) (food.saturation() / food.nutrition())) * TICKS_PER_NUTRITION;
		}
	}
}
