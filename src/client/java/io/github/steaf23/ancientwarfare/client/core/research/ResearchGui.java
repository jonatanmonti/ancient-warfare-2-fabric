package io.github.steaf23.ancientwarfare.client.core.research;

import io.github.steaf23.ancientwarfare.core.research.CountedIngredient;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;

/**
 * Things that the research screens have in common.
 */
public final class ResearchGui {

	private ResearchGui() {
	}

	public static Registry<ResearchGoal> goals() {
		return ResearchGoal.registry(Minecraft.getInstance().level.registryAccess());
	}

	/** Every goal, sorted by name. */
	public static List<Identifier> sortedGoals() {
		return goals().keySet().stream()
				.sorted(Comparator.comparing(id -> ResearchGoal.name(id).getString()))
				.toList();
	}

	/** Shows the ingredients in rows of three, and the tooltip of the one under the mouse. */
	public static void extractResources(GuiGraphicsExtractor graphics, Font font, List<CountedIngredient> resources, int x, int y, int mouseX, int mouseY) {
		for (int i = 0; i < resources.size(); i++) {
			ItemStack stack = displayStack(resources.get(i));
			int itemX = x + i % 3 * 18;
			int itemY = y + i / 3 * 18;
			graphics.item(stack, itemX, itemY);
			graphics.itemDecorations(font, stack, itemX, itemY);
			if (!stack.isEmpty() && mouseX >= itemX && mouseX < itemX + 16 && mouseY >= itemY && mouseY < itemY + 16) {
				graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
			}
		}
	}

	/** Goes through all the items that are allowed, one each second. */
	private static ItemStack displayStack(CountedIngredient resource) {
		List<Holder<Item>> items = resource.ingredient().items().toList();
		if (items.isEmpty()) {
			return ItemStack.EMPTY;
		}
		int index = (int) (System.currentTimeMillis() / 1000 % items.size());
		return new ItemStack(items.get(index), resource.count());
	}
}
