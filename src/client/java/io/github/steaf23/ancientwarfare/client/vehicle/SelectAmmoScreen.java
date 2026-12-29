package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehiclePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Map;

/** All the ammunition that the vehicle can shoot. */
public class SelectAmmoScreen extends Screen {
	private static final int WIDTH = 220;
	private static final int HEIGHT = 200;

	private final Map<Integer, Integer> counts;
	private int left;
	private int top;

	public SelectAmmoScreen(Map<Integer, Integer> counts) {
		super(Component.translatable("gui.ancientwarfare.vehicle.select_ammo"));
		this.counts = counts;
	}

	@Override
	protected void init() {
		super.init();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		ActionList list = addRenderableWidget(new ActionList(minecraft, left + 8, top + 20, WIDTH - 16, HEIGHT - 28, true));
		list.setLines(Ammo.all().stream().filter(ammo -> ammo.hasItem() && counts.containsKey(ammo.index())).map(ammo -> {
			int count = counts.get(ammo.index());
			Component text = Component.literal(count + " x ").append(VehicleItems.AMMO.get(ammo).getDefaultInstance().getHoverName());
			return new ActionList.Line(text, count > 0 ? 0xffffffff : 0xff808080, true, () -> choose(ammo));
		}).toList());
	}

	private void choose(Ammo ammo) {
		if (counts.get(ammo.index()) > 0) {
			ClientPlayNetworking.send(new VehiclePayloads.SelectAmmo(ammo.index()));
			onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		ScreenHelper.extractPanel(graphics, left, top, WIDTH, HEIGHT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(font, title, left + 8, top + 7, 0xff404040, false);
	}
}
