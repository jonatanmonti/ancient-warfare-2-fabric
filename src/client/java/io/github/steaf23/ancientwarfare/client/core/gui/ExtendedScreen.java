package io.github.steaf23.ancientwarfare.client.core.gui;

import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.ScreenUpdate;
import io.github.steaf23.ancientwarfare.core.network.ExtendedScreenUpdatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

//~ if <= 1.21.11 'extractRenderState(' -> 'render(' {
//~ if <= 1.21.11 'extractTooltip(' -> 'renderTooltip(' {
public abstract class ExtendedScreen<Menu extends ExtendedContainerMenu> extends AbstractContainerScreen<Menu> {

	public ExtendedScreen(Menu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);

		// client packets can only be sent from... the client. So use the screen to register a way to send packets from the handler for easier usability
		menu.setClientSender(ClientPlayNetworking::send);
		menu.setUpdateNotifier(this::updateFromHandler);
	}

	public ExtendedScreen(Menu menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
		//? if <= 1.21.11 {
		/*super(menu, inventory, title);
		*///?} else
		super(menu, inventory, title, imageWidth, imageHeight);

		// client packets can only be sent from... the client. So use the screen to register a way to send packets from the handler for easier usability
		menu.setClientSender(ClientPlayNetworking::send);
		menu.setUpdateNotifier(this::updateFromHandler);
	}

	/** The slots of a menu are in groups, which also cover the space between them. What is drawn there gets the clicks first. */
	@Override
	public Optional<GuiEventListener> getChildAt(double x, double y) {
		for (GuiEventListener child : children()) {
			if (!(child instanceof SlotGroup) && child.isMouseOver(x, y)) {
				return Optional.of(child);
			}
		}
		return super.getChildAt(x, y);
	}

	public void sendUpdateToServer(ScreenUpdate update) {
		ClientPlayNetworking.send(new ExtendedScreenUpdatePayload(menu.containerId, update));
	}

	public abstract void updateFromHandler();
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics) {};

	@Override
	public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
	}

	//?if <=1.21.11 {
	/*@Override
	protected void renderBg(GuiGraphicsExtractor guiGraphics, float deltaTicks, int mouseX, int mouseY) {
		drawBackground(guiGraphics, mouseX, mouseY, deltaTicks);
	}
	*///?} else {
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		drawBackground(graphics);
	}
	//?}
}
//~}
//~}
