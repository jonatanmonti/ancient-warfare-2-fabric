package io.github.steaf23.ancientwarfare.client.structure.builder;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.structure.builder.BuildMaterials;
import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationMenu;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** The materials that are still needed are on the right. */
public class DraftingStationScreen extends ExtendedScreen<DraftingStationMenu> {
	private static final int LABEL_COLOR = 0xff404040;
	private static final int COLUMNS = 5;
	private static final int ROWS = 10;
	private static final int GRID_X = 178;
	private static final int GRID_Y = 30;

	private Button choose;
	private Button work;
	private int scrollRow;

	public DraftingStationScreen(DraftingStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 282, 222);
	}

	@Override
	protected void init() {
		super.init();
		choose = addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.drafting.choose"), _ -> ClientPlayNetworking.send(new StructurePayloads.RequestList()))
				.bounds(leftPos + 8, topPos + 42, 66, 20).build());
		work = addRenderableWidget(Button.builder(Component.empty(), _ -> menu.sendDataToServer(DraftingStationMenu.WORK, !menu.getStatus().started()))
				.bounds(leftPos + 78, topPos + 42, 66, 20).build());
		updateButtons();
	}

	private void updateButtons() {
		StructurePayloads.DraftingStatus status = menu.getStatus();
		choose.active = !status.started();
		work.active = !status.name().isEmpty();
		work.setMessage(Component.translatable(status.started() ? "gui.ancientwarfare.drafting.stop" : "gui.ancientwarfare.drafting.start"));
		scrollRow = Math.clamp(scrollRow, 0, getMaxScroll());
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		updateButtons();
	}

	@Override
	public void updateFromHandler() {
	}

	private int getMaxScroll() {
		return Math.max(0, (menu.getStatus().missing().size() + COLUMNS - 1) / COLUMNS - ROWS);
	}

	private BuildMaterials.@Nullable Material getMaterialAt(double x, double y) {
		if (!isHovering(GRID_X, GRID_Y, COLUMNS * 18, ROWS * 18, x, y)) {
			return null;
		}
		int index = (scrollRow + (int) (y - topPos - GRID_Y) / 18) * COLUMNS + Math.min(COLUMNS - 1, (int) (x - leftPos - GRID_X) / 18);
		List<BuildMaterials.Material> missing = menu.getStatus().missing();
		return index >= 0 && index < missing.size() ? missing.get(index) : null;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (isHovering(GRID_X, GRID_Y, COLUMNS * 18 + 8, ROWS * 18, x, y)) {
			scrollRow = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, getMaxScroll());
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		StructurePayloads.DraftingStatus status = menu.getStatus();
		graphics.text(font, title, 8, 6, LABEL_COLOR, false);
		Component name = status.name().isEmpty() ? Component.translatable("tooltip.ancientwarfare.structure.none") : Component.literal(status.name());
		graphics.text(font, name, 8, 18, LABEL_COLOR, false);
		if (status.started()) {
			int left = status.missing().stream().mapToInt(BuildMaterials.Material::count).sum();
			graphics.text(font, Component.translatable("gui.ancientwarfare.drafting.progress", status.total() - left, status.total()), 8, 30, LABEL_COLOR, false);
		}
		graphics.text(font, Component.translatable("gui.ancientwarfare.drafting.needed"), GRID_X, 18, LABEL_COLOR, false);
		graphics.text(font, playerInventoryTitle, 8, 127, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		List<BuildMaterials.Material> missing = menu.getStatus().missing();
		for (int i = 0; i < COLUMNS * ROWS; i++) {
			int x = leftPos + GRID_X + i % COLUMNS * 18;
			int y = topPos + GRID_Y + i / COLUMNS * 18;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.SLOT, x - 1, y - 1, 18, 18);
			int index = scrollRow * COLUMNS + i;
			if (index < missing.size()) {
				ItemStack stack = new ItemStack(missing.get(index).item());
				graphics.fakeItem(stack, x, y);
				int count = missing.get(index).count();
				graphics.itemDecorations(font, stack, x, y, count == 1 ? "" : count < 1000 ? String.valueOf(count) : count / 1000 + "k");
			}
		}
		if (getMaxScroll() > 0) {
			int height = ROWS * 18;
			int barHeight = Math.max(6, height * ROWS / (ROWS + getMaxScroll()));
			int x = leftPos + GRID_X + COLUMNS * 18 + 1;
			int y = topPos + GRID_Y - 1 + (height - barHeight) * scrollRow / getMaxScroll();
			graphics.fill(x, topPos + GRID_Y - 1, x + 5, topPos + GRID_Y - 1 + height, 0xff8b8b8b);
			graphics.fill(x, y, x + 5, y + barHeight, 0xff373737);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		BuildMaterials.Material material = getMaterialAt(mouseX, mouseY);
		if (material != null && menu.getCarried().isEmpty()) {
			graphics.setComponentTooltipForNextFrame(font, List.of(new ItemStack(material.item()).getHoverName(),
					Component.translatable("gui.ancientwarfare.drafting.missing", material.count())), mouseX, mouseY);
		}
	}
}
