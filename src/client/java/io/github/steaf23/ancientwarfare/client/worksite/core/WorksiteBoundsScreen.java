package io.github.steaf23.ancientwarfare.client.worksite.core;

import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.farm.PlotWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.BitSet;

/**
 * A map of the area around a worksite. Farms can leave out single spots, by clicking them.
 */
public class WorksiteBoundsScreen extends WorksiteSubScreen<ExtendedContainerMenu> {

	private static final int MAP_SIZE = 130;
	private static final int SITE_COLOR = 0xffc08030;
	private static final int TARGET_COLOR = 0xff4c8c3c;
	private static final int EXCLUDED_COLOR = 0xff8b8b8b;
	private static final int GRID_COLOR = 0xff373737;

	private final BoundedWorksiteBlockEntity site;
	private BoundedArea area;
	private final BitSet excluded;

	public WorksiteBoundsScreen(Screen parent, ExtendedContainerMenu menu, BoundedWorksiteBlockEntity site) {
		super(parent, menu, Component.translatable("gui.ancientwarfare.worksite.bounds"), 246, 176);
		this.site = site;
		area = site.getBounds();
		excluded = site instanceof PlotWorksiteBlockEntity plot ? (BitSet) plot.getExcluded().clone() : new BitSet();
	}

	@Override
	protected void init() {
		super.init();
		int x = left + 150;
		addMoveButton(Direction.NORTH, x + 30, top + 22);
		addMoveButton(Direction.WEST, x + 6, top + 38);
		addMoveButton(Direction.EAST, x + 54, top + 38);
		addMoveButton(Direction.SOUTH, x + 30, top + 54);
		addSizeButton(Direction.Axis.X, -1, x + 34, top + 78);
		addSizeButton(Direction.Axis.X, 1, x + 70, top + 78);
		addSizeButton(Direction.Axis.Z, -1, x + 34, top + 96);
		addSizeButton(Direction.Axis.Z, 1, x + 70, top + 96);
	}

	private void addMoveButton(Direction direction, int x, int y) {
		Component name = Component.translatable("gui.ancientwarfare.direction." + direction.getName());
		addRenderableWidget(Button.builder(Component.literal(name.getString(1)), _ -> move(direction)).bounds(x, y, 22, 14).tooltip(Tooltip.create(name)).build());
	}

	private void addSizeButton(Direction.Axis axis, int change, int x, int y) {
		addRenderableWidget(Button.builder(Component.literal(change < 0 ? "-" : "+"), _ -> resize(axis, change)).bounds(x, y, 14, 14).build());
	}

	private void move(Direction direction) {
		BoundedArea moved = new BoundedArea(area.min().relative(direction), area.max().relative(direction));
		// Going around the worksite, skips the places where the worksite would be in the way.
		for (int i = 0; i < site.getMaxWidth() + 1 && moved.contains(site.getBlockPos()); i++) {
			moved = new BoundedArea(moved.min().relative(direction), moved.max().relative(direction));
		}
		change(moved);
	}

	private void resize(Direction.Axis axis, int change) {
		BlockPos sitePos = site.getBlockPos();
		// The side that is away from the worksite moves.
		boolean moveMin = area.min().get(axis) < sitePos.get(axis);
		BlockPos min = moveMin ? area.min().relative(axis, -change) : area.min();
		BlockPos max = moveMin ? area.max() : area.max().relative(axis, change);
		if (min.get(axis) <= max.get(axis)) {
			change(new BoundedArea(min, max));
		}
	}

	private void change(BoundedArea changed) {
		if (site.canUseBounds(changed)) {
			area = changed;
			menu.sendDataToServer(WorksiteMenu.BOUNDS, area);
		}
	}

	private int getCellSize() {
		return MAP_SIZE / (Math.max(area.xSize(), area.zSize()) + 2);
	}

	private int getMapX(int x) {
		return left + 10 + (x - area.min().getX() + 1) * getCellSize();
	}

	private int getMapY(int z) {
		return top + 22 + (z - area.min().getZ() + 1) * getCellSize();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (site.hasTargets()) {
			int x = area.min().getX() + Math.floorDiv((int) event.x() - getMapX(area.min().getX()), getCellSize());
			int z = area.min().getZ() + Math.floorDiv((int) event.y() - getMapY(area.min().getZ()), getCellSize());
			BlockPos pos = new BlockPos(x, 0, z);
			if (area.contains(pos)) {
				excluded.flip(PlotWorksiteBlockEntity.getIndex(area, pos));
				menu.sendDataToServer(WorksiteMenu.EXCLUDED, (BitSet) excluded.clone());
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.drawBackground(graphics, mouseX, mouseY, deltaTicks);
		int size = getCellSize();
		int gap = size > 4 ? 1 : 0;
		graphics.fill(getMapX(area.min().getX()) - 1, getMapY(area.min().getZ()) - 1, getMapX(area.max().getX() + 1) + 1, getMapY(area.max().getZ() + 1) + 1, GRID_COLOR);
		for (int x = area.min().getX(); x <= area.max().getX(); x++) {
			for (int z = area.min().getZ(); z <= area.max().getZ(); z++) {
				boolean target = !site.hasTargets() || !excluded.get(PlotWorksiteBlockEntity.getIndex(area, new BlockPos(x, 0, z)));
				graphics.fill(getMapX(x), getMapY(z), getMapX(x) + size - gap, getMapY(z) + size - gap, target ? TARGET_COLOR : EXCLUDED_COLOR);
			}
		}
		BlockPos sitePos = site.getBlockPos();
		graphics.fill(getMapX(sitePos.getX()), getMapY(sitePos.getZ()), getMapX(sitePos.getX()) + size - gap, getMapY(sitePos.getZ()) + size - gap, SITE_COLOR);
		label(graphics, Component.literal("X: " + area.xSize()), 81);
		label(graphics, Component.literal("Z: " + area.zSize()), 99);
		label(graphics, Component.translatable("gui.ancientwarfare.worksite.max_size", site.getMaxWidth()), 116);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int y) {
		graphics.text(font, text, left + 152, top + y, WorksiteScreen.LABEL_COLOR, false);
	}
}
