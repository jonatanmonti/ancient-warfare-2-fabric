package io.github.steaf23.ancientwarfare.client.core.crafting;

import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Two buttons to choose between recipes that use the same items. They are only there when there is more than one. */
public class RecipeButtons {

	private final IntSupplier count;
	private final IntSupplier index;
	private final Button previous;
	private final Button next;
	private int shownCount = -1;
	private int shownIndex = -1;

	public RecipeButtons(AbstractContainerMenu menu, int x, int y, IntSupplier count, IntSupplier index, Consumer<Button> adder) {
		this.count = count;
		this.index = index;
		previous = button(menu, "<", x, y, EngineeringStationMenu.BUTTON_PREVIOUS_RECIPE);
		next = button(menu, ">", x + 14, y, EngineeringStationMenu.BUTTON_NEXT_RECIPE);
		adder.accept(previous);
		adder.accept(next);
		update();
	}

	private static Button button(AbstractContainerMenu menu, String text, int x, int y, int id) {
		return Button.builder(Component.literal(text), _ -> Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, id)).bounds(x, y, 12, 12).build();
	}

	public void update() {
		if (count.getAsInt() == shownCount && index.getAsInt() == shownIndex) {
			return;
		}
		shownCount = count.getAsInt();
		shownIndex = index.getAsInt();
		Tooltip tooltip = Tooltip.create(Component.translatable("gui.ancientwarfare.crafting.other_recipe", shownIndex + 1, shownCount));
		for (Button button : new Button[]{previous, next}) {
			button.setVisible(shownCount > 1);
			button.setTooltip(tooltip);
		}
	}
}
